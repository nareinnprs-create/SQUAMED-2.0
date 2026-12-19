package com.squamed.core.pharmacy.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.masterdata.repository.DrugRepository
import com.squamed.core.masterdata.repository.VendorRepository
import com.squamed.core.pharmacy.api.BinTransferRequestDto
import com.squamed.core.pharmacy.api.BinTransferResultView
import com.squamed.core.pharmacy.api.DistributorCreditTermDto
import com.squamed.core.pharmacy.api.DistributorCreditTermView
import com.squamed.core.pharmacy.api.DrugLicenceDto
import com.squamed.core.pharmacy.api.DrugLicenceView
import com.squamed.core.pharmacy.api.DrugRecallCompleteDto
import com.squamed.core.pharmacy.api.DrugRecallCreateDto
import com.squamed.core.pharmacy.api.DrugRecallView
import com.squamed.core.pharmacy.api.GenericAlternativeView
import com.squamed.core.pharmacy.api.LicenceComplianceView
import com.squamed.core.pharmacy.api.PharmacyStockView
import com.squamed.core.pharmacy.api.StockStatementView
import com.squamed.core.pharmacy.api.SubstitutionApprovalRequestDto
import com.squamed.core.pharmacy.api.SubstitutionApprovalView
import com.squamed.core.pharmacy.api.SubstitutionDecisionDto
import com.squamed.core.pharmacy.api.stockToStatementRow
import com.squamed.core.pharmacy.domain.DistributorCreditTerm
import com.squamed.core.pharmacy.domain.DrugLicence
import com.squamed.core.pharmacy.domain.DrugRecall
import com.squamed.core.pharmacy.domain.PharmacyStock
import com.squamed.core.pharmacy.domain.StockLedger
import com.squamed.core.pharmacy.domain.SubstitutionApproval
import com.squamed.core.pharmacy.repository.DistributorCreditTermRepository
import com.squamed.core.pharmacy.repository.DrugLicenceRepository
import com.squamed.core.pharmacy.repository.DrugRecallRepository
import com.squamed.core.pharmacy.repository.PharmacyStockRepository
import com.squamed.core.pharmacy.repository.StockLedgerRepository
import com.squamed.core.pharmacy.repository.SubstitutionApprovalRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

@Service
class PharmacyComplianceService(
  private val licenceRepository: DrugLicenceRepository,
  private val recallRepository: DrugRecallRepository,
  private val creditTermRepository: DistributorCreditTermRepository,
  private val substitutionApprovalRepository: SubstitutionApprovalRepository,
  private val stockRepository: PharmacyStockRepository,
  private val ledgerRepository: StockLedgerRepository,
  private val drugRepository: DrugRepository,
  private val vendorRepository: VendorRepository,
) {
  private fun recordLedger(
    stock: PharmacyStock,
    movement: String,
    delta: Int,
    referenceType: String,
    referenceId: UUID?,
    note: String?,
    actorId: UUID?,
  ) {
    ledgerRepository.save(
      StockLedger(
        hospitalId = stock.hospitalId,
        stockId = stock.id ?: throw IllegalArgumentException("STOCK_NOT_PERSISTED"),
        movement = movement,
        quantityDelta = delta,
        balanceAfter = stock.quantityOnHand,
        referenceType = referenceType,
        referenceId = referenceId,
        actorId = actorId,
        note = note,
        occurredAt = Instant.now(),
      ),
    )
  }

  // ---- drug licences / premises compliance ----
  @Transactional(readOnly = true)
  fun licences(hospitalId: UUID): List<DrugLicenceView> = licenceRepository.findByHospitalIdOrderByValidToDesc(hospitalId).map(DrugLicenceView::from)

  @Transactional(readOnly = true)
  fun licenceCompliance(hospitalId: UUID): LicenceComplianceView {
    val rows = licenceRepository.findByHospitalIdOrderByValidToDesc(hospitalId).map(DrugLicenceView::from)
    val active = rows.filter { it.validNow }
    val expiring = active.count { it.daysToExpiry != null && it.daysToExpiry in 0..30 }
    val status =
      when {
        rows.isEmpty() -> "NOT_CONFIGURED"
        active.isEmpty() -> "EXPIRED"
        expiring > 0 -> "EXPIRING_SOON"
        else -> "COMPLIANT"
      }
    return LicenceComplianceView(hospitalId, active.isNotEmpty(), status, active.size, expiring, rows)
  }

  @Transactional
  fun createLicence(
    hospitalId: UUID,
    dto: DrugLicenceDto,
    actorId: UUID?,
  ): DrugLicenceView {
    if (dto.licenceNumber.isBlank()) throw IllegalArgumentException("LICENCE_NUMBER_REQUIRED")
    if (dto.validTo.isBefore(dto.validFrom)) throw IllegalArgumentException("LICENCE_DATES_INVALID")
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    if (status !in setOf("ACTIVE", "SUSPENDED", "CANCELLED", "EXPIRED")) throw IllegalArgumentException("LICENCE_STATUS_INVALID")
    val saved =
      licenceRepository.save(
        DrugLicence(
          hospitalId = hospitalId,
          licenceType =
            dto.licenceType
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "RETAIL_20B_20C",
          licenceNumber = dto.licenceNumber.trim(),
          issuedBy = dto.issuedBy?.trim()?.ifEmpty { null } ?: "State Drugs Controller",
          premisesAddress = dto.premisesAddress,
          premisesType =
            dto.premisesType
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "HOSPITAL_PHARMACY",
          pharmacistName = dto.pharmacistName,
          pharmacistRegNo = dto.pharmacistRegNo,
          validFrom = dto.validFrom,
          validTo = dto.validTo,
          status = status,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return DrugLicenceView.from(saved)
  }

  @Transactional
  fun setLicenceStatus(
    id: UUID,
    hospitalId: UUID,
    status: String,
    actorId: UUID?,
  ): DrugLicenceView {
    val licence = licenceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("LICENCE_NOT_FOUND")
    val next = status.trim().uppercase()
    if (next !in setOf("ACTIVE", "SUSPENDED", "CANCELLED", "EXPIRED")) throw IllegalArgumentException("LICENCE_STATUS_INVALID")
    licence.status = next
    licence.updatedBy = actorId
    return DrugLicenceView.from(licenceRepository.save(licence))
  }

  // ---- expiry returns / distributor returns / recalls ----
  @Transactional(readOnly = true)
  fun recalls(hospitalId: UUID): List<DrugRecallView> = recallRepository.findByHospitalIdOrderByInitiatedAtDesc(hospitalId).map(DrugRecallView::from)

  @Transactional
  fun createRecall(
    hospitalId: UUID,
    dto: DrugRecallCreateDto,
    actorId: UUID?,
  ): DrugRecallView {
    val type =
      dto.recallType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "EXPIRY_RETURN"
    if (type !in setOf("EXPIRY_RETURN", "DISTRIBUTOR_RETURN", "RECALL", "DAMAGED")) throw IllegalArgumentException("RECALL_TYPE_INVALID")
    val stock =
      dto.stockId?.let { stockId ->
        val s = stockRepository.findByIdAndHospitalId(stockId, hospitalId) ?: throw IllegalArgumentException("STOCK_NOT_FOUND")
        s
      }
    val quantity = dto.quantity ?: stock?.quantityOnHand ?: throw IllegalArgumentException("RECALL_QUANTITY_REQUIRED")
    if (quantity <= 0) throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
    if (stock != null && stock.quantityOnHand < quantity) throw IllegalArgumentException("INSUFFICIENT_STOCK")
    val drugName = dto.drugName?.trim()?.ifEmpty { null } ?: stock?.drugName ?: throw IllegalArgumentException("DRUG_NAME_REQUIRED")
    val unitPrice = dto.unitPrice ?: stock?.unitPrice ?: BigDecimal.ZERO
    val creditValue = unitPrice.multiply(BigDecimal.valueOf(quantity.toLong())).setScale(2, RoundingMode.HALF_UP)
    val count = recallRepository.findByHospitalIdOrderByInitiatedAtDesc(hospitalId).size
    val saved =
      recallRepository.save(
        DrugRecall(
          hospitalId = hospitalId,
          stockId = stock?.id,
          drugId = dto.drugId ?: stock?.drugId,
          drugName = drugName,
          batchNumber = dto.batchNumber ?: stock?.batchNumber,
          recallNumber = "RCL-%06d".format(count + 1),
          recallType = type,
          quantity = quantity,
          unitPrice = unitPrice,
          creditNoteValue = creditValue,
          vendorId = dto.vendorId ?: stock?.vendorId,
          reason = dto.reason,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    if (stock != null) {
      stock.quantityOnHand -= quantity
      stock.updatedBy = actorId
      val savedStock = stockRepository.saveAndFlush(stock)
      recordLedger(savedStock, "RECALL", -quantity, "drug_recall", saved.id, dto.reason ?: type, actorId)
    }
    return DrugRecallView.from(saved)
  }

  @Transactional
  fun dispatchRecall(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): DrugRecallView {
    val recall = recallRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RECALL_NOT_FOUND")
    if (recall.status != "INITIATED") throw IllegalStateException("RECALL_NOT_INITIATED")
    recall.status = "DISPATCHED"
    recall.dispatchedAt = Instant.now()
    recall.updatedBy = actorId
    return DrugRecallView.from(recallRepository.save(recall))
  }

  @Transactional
  fun completeRecall(
    id: UUID,
    hospitalId: UUID,
    dto: DrugRecallCompleteDto,
    actorId: UUID?,
  ): DrugRecallView {
    val recall = recallRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RECALL_NOT_FOUND")
    if (recall.status !in setOf("INITIATED", "DISPATCHED")) throw IllegalStateException("RECALL_ALREADY_COMPLETED")
    recall.status = "COMPLETED"
    recall.completedAt = Instant.now()
    dto.creditNoteRef
      ?.trim()
      ?.ifEmpty { null }
      ?.let { recall.creditNoteRef = it }
    dto.notes?.let { recall.notes = it }
    recall.updatedBy = actorId
    return DrugRecallView.from(recallRepository.save(recall))
  }

  // ---- distributor credit terms / consignment ----
  @Transactional(readOnly = true)
  fun creditTerms(hospitalId: UUID): List<DistributorCreditTermView> =
    creditTermRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map(DistributorCreditTermView::from)

  @Transactional
  fun upsertCreditTerm(
    hospitalId: UUID,
    dto: DistributorCreditTermDto,
    actorId: UUID?,
  ): DistributorCreditTermView {
    val vendor = vendorRepository.findById(dto.vendorId).orElseThrow { IllegalArgumentException("VENDOR_NOT_FOUND") }
    if (vendor.hospitalId != hospitalId) throw IllegalArgumentException("VENDOR_NOT_FOUND")
    if (dto.creditDays < 0 || dto.creditDays > 365) throw IllegalArgumentException("CREDIT_DAYS_INVALID")
    if (dto.creditLimit.signum() < 0) throw IllegalArgumentException("CREDIT_LIMIT_INVALID")
    val existing = creditTermRepository.findByHospitalIdAndVendorId(hospitalId, dto.vendorId)
    val term =
      existing ?: DistributorCreditTerm(hospitalId = hospitalId, vendorId = dto.vendorId).also { it.createdBy = actorId }
    term.creditDays = dto.creditDays
    term.creditLimit = dto.creditLimit
    term.consignment = dto.consignment
    term.settlementTerms = dto.settlementTerms
    term.active = dto.active ?: term.active
    term.notes = dto.notes
    term.updatedBy = actorId
    return DistributorCreditTermView.from(creditTermRepository.save(term))
  }

  // ---- Jan Aushadhi / generic substitution approvals ----
  @Transactional(readOnly = true)
  fun substitutionApprovals(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<SubstitutionApprovalView> =
    substitutionApprovalRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { status.isNullOrBlank() || it.status.equals(status, ignoreCase = true) }
      .map(SubstitutionApprovalView::from)

  @Transactional
  fun requestSubstitution(
    hospitalId: UUID,
    dto: SubstitutionApprovalRequestDto,
    actorId: UUID?,
  ): SubstitutionApprovalView {
    val fromName = dto.fromDrugName?.trim()?.ifEmpty { null } ?: dto.fromDrugId?.let { drugRepository.findById(it).orElse(null)?.name }
    val toDrug = dto.toDrugId?.let { drugRepository.findById(it).orElse(null) }
    val toName = dto.toDrugName?.trim()?.ifEmpty { null } ?: toDrug?.name
    if (fromName.isNullOrBlank() || toName.isNullOrBlank()) throw IllegalArgumentException("SUBSTITUTION_DRUGS_REQUIRED")
    if (fromName.equals(toName, ignoreCase = true)) throw IllegalArgumentException("SUBSTITUTION_SAME_DRUG")
    val saved =
      substitutionApprovalRepository.save(
        SubstitutionApproval(
          hospitalId = hospitalId,
          prescriptionId = dto.prescriptionId,
          patientId = dto.patientId,
          fromDrugId = dto.fromDrugId,
          fromDrugName = fromName,
          toDrugId = dto.toDrugId,
          toDrugName = toName,
          isJanAushadhi = toDrug?.isJanAushadhi ?: false,
          reason = dto.reason,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return SubstitutionApprovalView.from(saved)
  }

  @Transactional
  fun decideSubstitution(
    id: UUID,
    hospitalId: UUID,
    dto: SubstitutionDecisionDto,
    actorId: UUID?,
  ): SubstitutionApprovalView {
    val approval = substitutionApprovalRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("SUBSTITUTION_APPROVAL_NOT_FOUND")
    if (approval.status != "PENDING") throw IllegalStateException("SUBSTITUTION_ALREADY_DECIDED")
    val decision = dto.decision.trim().uppercase()
    if (decision !in setOf("APPROVED", "REJECTED")) throw IllegalArgumentException("SUBSTITUTION_DECISION_INVALID")
    approval.status = decision
    approval.doctorId = actorId
    approval.decidedBy = actorId
    approval.decidedAt = Instant.now()
    dto.notes?.let { approval.notes = it }
    approval.updatedBy = actorId
    return SubstitutionApprovalView.from(substitutionApprovalRepository.save(approval))
  }

  // ---- brand / salt composition / manufacturer mapping and Jan Aushadhi alternatives ----
  @Transactional(readOnly = true)
  @Suppress("UNUSED_PARAMETER")
  fun genericAlternatives(
    hospitalId: UUID,
    drugId: UUID,
  ): List<GenericAlternativeView> {
    val source = drugRepository.findById(drugId).orElseThrow { IllegalArgumentException("DRUG_NOT_FOUND") }
    val salt =
      source.saltComposition
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null }
    val generic =
      source.genericName
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null }
    if (salt == null && generic == null) return emptyList()
    return drugRepository
      .findByIsActiveTrue()
      .filter { it.id != source.id }
      .filter { drug ->
        val drugSalt = drug.saltComposition?.trim()?.lowercase()
        val drugGeneric = drug.genericName?.trim()?.lowercase()
        (salt != null && drugSalt == salt) || (salt == null && generic != null && drugGeneric == generic)
      }.sortedWith(compareByDescending<com.squamed.core.masterdata.domain.Drug> { it.isJanAushadhi }.thenBy { it.name })
      .map(GenericAlternativeView::from)
  }

  // ---- bin / ward stock transfer ----
  @Transactional
  fun transferBin(
    hospitalId: UUID,
    dto: BinTransferRequestDto,
    actorId: UUID?,
  ): BinTransferResultView {
    if (dto.quantity <= 0) throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
    val source = stockRepository.findByIdAndHospitalId(dto.stockId, hospitalId) ?: throw IllegalArgumentException("STOCK_NOT_FOUND")
    if (source.quantityOnHand < dto.quantity) throw IllegalArgumentException("INSUFFICIENT_STOCK")
    val toWard = dto.toWard?.trim()?.ifEmpty { null }
    val toBin = dto.toBinCode?.trim()?.ifEmpty { null }
    if (toWard == source.ward && toBin == source.binCode) throw IllegalArgumentException("TRANSFER_SAME_BIN")
    val destination =
      stockRepository
        .findAllForHospital(hospitalId)
        .firstOrNull {
          it.id != source.id && it.ward == toWard && it.binCode == toBin && it.batchNumber == source.batchNumber &&
            it.drugId == source.drugId && it.drugName.equals(source.drugName, ignoreCase = true)
        }
        ?: PharmacyStock(
          hospitalId = hospitalId,
          drugId = source.drugId,
          drugCode = source.drugCode,
          drugName = source.drugName,
          batchNumber = source.batchNumber,
          expiryDate = source.expiryDate,
          quantityOnHand = 0,
          reorderLevel = source.reorderLevel,
          unitPrice = source.unitPrice,
          location = toWard ?: source.location,
          schedule = source.schedule,
          ward = toWard,
          binCode = toBin,
          barcode = null,
          vendorId = source.vendorId,
          consignment = source.consignment,
          gstRate = source.gstRate,
          hsnCode = source.hsnCode,
        ).also { it.createdBy = actorId }
    source.quantityOnHand -= dto.quantity
    source.updatedBy = actorId
    val savedSource = stockRepository.saveAndFlush(source)
    recordLedger(savedSource, "TRANSFER_OUT", -dto.quantity, "bin_transfer", null, dto.reason ?: "Bin transfer", actorId)
    destination.quantityOnHand += dto.quantity
    destination.updatedBy = actorId
    val savedDest = stockRepository.saveAndFlush(destination)
    recordLedger(savedDest, "TRANSFER_IN", dto.quantity, "bin_transfer", null, dto.reason ?: "Bin transfer", actorId)
    return BinTransferResultView(PharmacyStockView.from(savedSource), PharmacyStockView.from(savedDest))
  }

  // ---- stock statement ----
  @Transactional(readOnly = true)
  fun stockStatement(
    hospitalId: UUID,
    ward: String? = null,
  ): StockStatementView {
    val rows =
      stockRepository
        .findAllForHospital(hospitalId)
        .filter { it.isActive }
        .filter { ward.isNullOrBlank() || it.ward.equals(ward.trim(), ignoreCase = true) }
        .sortedWith(compareBy({ it.ward ?: "" }, { it.drugName }, { it.expiryDate }))
        .map { stockToStatementRow(it) }
    val totalQty = rows.sumOf { it.quantityOnHand }
    val totalValue = rows.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.stockValue) }.setScale(2, RoundingMode.HALF_UP)
    return StockStatementView(hospitalId, Instant.now(), ward?.trim()?.ifEmpty { null }, rows.size, totalQty, totalValue, rows)
  }

  fun ensureStockAccess(
    hospitalId: UUID,
    stock: PharmacyStock,
  ) {
    requireSameHospital(hospitalId, stock.hospitalId)
  }
}
