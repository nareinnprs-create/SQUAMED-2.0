package com.squamed.core.pharmacy.service

import com.squamed.core.masterdata.repository.DrugRepository
import com.squamed.core.pharmacy.api.AutoReorderRuleDto
import com.squamed.core.pharmacy.api.AutoReorderRuleView
import com.squamed.core.pharmacy.api.ColdChainCreateDto
import com.squamed.core.pharmacy.api.ColdChainView
import com.squamed.core.pharmacy.api.IpdMedicationOrderCreateDto
import com.squamed.core.pharmacy.api.IpdMedicationOrderView
import com.squamed.core.pharmacy.api.IvAdmixtureCreateDto
import com.squamed.core.pharmacy.api.IvAdmixtureView
import com.squamed.core.pharmacy.api.NdpsEntryCreateDto
import com.squamed.core.pharmacy.api.NdpsRegisterView
import com.squamed.core.pharmacy.api.PrescriptionAuditCreateDto
import com.squamed.core.pharmacy.api.PrescriptionAuditResolveDto
import com.squamed.core.pharmacy.api.PrescriptionAuditView
import com.squamed.core.pharmacy.api.ReorderProposalView
import com.squamed.core.pharmacy.api.SubstitutionRuleDto
import com.squamed.core.pharmacy.api.SubstitutionRuleView
import com.squamed.core.pharmacy.domain.AutoReorderRule
import com.squamed.core.pharmacy.domain.ColdChainLog
import com.squamed.core.pharmacy.domain.Dispensation
import com.squamed.core.pharmacy.domain.IpdMedicationOrder
import com.squamed.core.pharmacy.domain.IvAdmixture
import com.squamed.core.pharmacy.domain.NdpsRegisterEntry
import com.squamed.core.pharmacy.domain.PrescriptionAudit
import com.squamed.core.pharmacy.domain.ReorderProposal
import com.squamed.core.pharmacy.domain.StockLedger
import com.squamed.core.pharmacy.domain.SubstitutionRule
import com.squamed.core.pharmacy.repository.AutoReorderRuleRepository
import com.squamed.core.pharmacy.repository.ColdChainLogRepository
import com.squamed.core.pharmacy.repository.DispensationRepository
import com.squamed.core.pharmacy.repository.IpdMedicationOrderRepository
import com.squamed.core.pharmacy.repository.IvAdmixtureRepository
import com.squamed.core.pharmacy.repository.NdpsRegisterRepository
import com.squamed.core.pharmacy.repository.PharmacyStockRepository
import com.squamed.core.pharmacy.repository.PrescriptionAuditRepository
import com.squamed.core.pharmacy.repository.ReorderProposalRepository
import com.squamed.core.pharmacy.repository.StockLedgerRepository
import com.squamed.core.pharmacy.repository.SubstitutionRuleRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class PharmacyDepthService(
  private val ipdOrderRepository: IpdMedicationOrderRepository,
  private val ivAdmixtureRepository: IvAdmixtureRepository,
  private val ndpsRepository: NdpsRegisterRepository,
  private val coldChainRepository: ColdChainLogRepository,
  private val autoReorderRuleRepository: AutoReorderRuleRepository,
  private val substitutionRuleRepository: SubstitutionRuleRepository,
  private val prescriptionAuditRepository: PrescriptionAuditRepository,
  private val pharmacyStockRepository: PharmacyStockRepository,
  private val dispensationRepository: DispensationRepository,
  private val stockLedgerRepository: StockLedgerRepository,
  private val reorderProposalRepository: ReorderProposalRepository,
  private val billingLinkService: BillingLinkService,
  private val drugRepository: DrugRepository,
) {
  // ---- IPD medication orders ----
  @Transactional(readOnly = true)
  fun ipdOrders(
    hospitalId: UUID,
    status: String?,
    admissionId: UUID?,
  ): List<IpdMedicationOrderView> {
    val rows =
      when {
        admissionId != null -> ipdOrderRepository.findByHospitalIdAndAdmissionIdOrderByCreatedAtDesc(hospitalId, admissionId)
        !status.isNullOrBlank() -> ipdOrderRepository.findByHospitalIdAndStatusOrderByCreatedAtDesc(hospitalId, status.uppercase())
        else -> ipdOrderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      }
    return rows.map(IpdMedicationOrderView::from)
  }

  @Transactional
  fun createIpdOrder(
    hospitalId: UUID,
    dto: IpdMedicationOrderCreateDto,
    actorId: UUID?,
  ): IpdMedicationOrderView {
    if (dto.drugName.isBlank()) throw IllegalArgumentException("DRUG_NAME_REQUIRED")
    if (dto.quantity <= 0) throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
    val saved =
      ipdOrderRepository.save(
        IpdMedicationOrder(
          hospitalId = hospitalId,
          admissionId = dto.admissionId,
          patientId = dto.patientId,
          drugId = dto.drugId,
          drugName = dto.drugName.trim(),
          dose = dto.dose,
          route = dto.route,
          frequency = dto.frequency,
          quantity = dto.quantity,
          prescribedBy = actorId,
          notes = dto.notes,
          ward = dto.ward?.trim()?.ifEmpty { null },
          binCode = dto.binCode?.trim()?.ifEmpty { null },
          prescriptionNumber = dto.prescriptionNumber,
          prescriberName = dto.prescriberName,
          prescriberRegNo = dto.prescriberRegNo,
        ).also { it.createdBy = actorId },
      )
    return IpdMedicationOrderView.from(saved)
  }

  @Transactional
  fun verifyIpdOrder(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): IpdMedicationOrderView {
    val order = ipdOrderRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("IPD_ORDER_NOT_FOUND")
    if (order.status != "PRESCRIBED") throw IllegalStateException("IPD_ORDER_NOT_PRESCRIBED")
    order.status = "VERIFIED"
    order.verifiedBy = actorId
    order.verifiedAt = Instant.now()
    order.updatedBy = actorId
    return IpdMedicationOrderView.from(ipdOrderRepository.save(order))
  }

  @Transactional
  fun dispenseIpdOrder(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): IpdMedicationOrderView {
    val order = ipdOrderRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("IPD_ORDER_NOT_FOUND")
    if (order.status != "VERIFIED") throw IllegalStateException("IPD_ORDER_NOT_VERIFIED")
    val drugId = order.drugId ?: throw IllegalArgumentException("IPD_ORDER_DRUG_REQUIRED")
    val today = java.time.LocalDate.now()
    val allCandidates =
      pharmacyStockRepository.findByDrugId(drugId).filter {
        it.hospitalId == hospitalId && it.isActive && it.quantityOnHand >= order.quantity &&
          (it.expiryDate == null || it.expiryDate!!.isAfter(today))
      }
    val wardCandidates =
      if (order.ward != null) {
        allCandidates.filter { it.ward == order.ward && (order.binCode == null || it.binCode == order.binCode) }
      } else {
        allCandidates.filter { it.ward == null }
      }
    val candidates = if (wardCandidates.isNotEmpty()) wardCandidates else allCandidates
    val stock = candidates.minByOrNull { it.expiryDate ?: java.time.LocalDate.MAX } ?: throw IllegalStateException("INSUFFICIENT_STOCK")
    stock.quantityOnHand -= order.quantity
    stock.updatedBy = actorId
    val savedStock = pharmacyStockRepository.saveAndFlush(stock)
    val lineTotal = savedStock.unitPrice.multiply(BigDecimal.valueOf(order.quantity.toLong())).setScale(2, java.math.RoundingMode.HALF_UP)
    val dispensation =
      dispensationRepository.save(
        Dispensation(
          hospitalId = hospitalId,
          patientId = order.patientId,
          drugId = drugId,
          drugName = order.drugName,
          quantity = order.quantity,
          status = "dispensed",
          dispensedBy = actorId,
          dispensedAt = Instant.now(),
          unitPrice = savedStock.unitPrice,
          totalPrice = lineTotal,
          notes = "IPD order ${order.id}",
          stockId = savedStock.id,
          batchNumber = savedStock.batchNumber,
          expiryDate = savedStock.expiryDate,
          schedule = savedStock.schedule,
          prescriptionNumber = order.prescriptionNumber,
          prescriberName = order.prescriberName,
          prescriberRegNo = order.prescriberRegNo,
          barcode = savedStock.barcode,
          isJanAushadhi = order.drugId?.let { drugRepository.findById(it).orElse(null)?.isJanAushadhi } ?: false,
        ).also { it.createdBy = actorId },
      )
    stockLedgerRepository.save(
      StockLedger(
        hospitalId = hospitalId,
        stockId = savedStock.id!!,
        movement = "DISPENSE",
        quantityDelta = -order.quantity,
        balanceAfter = savedStock.quantityOnHand,
        referenceType = "ipd_order",
        referenceId = order.id,
        actorId = actorId,
        note = "IPD order ${order.id}",
        occurredAt = Instant.now(),
      ),
    )
    order.status = "DISPENSED"
    order.dispensedBy = actorId
    order.dispensedAt = Instant.now()
    order.unitPrice = savedStock.unitPrice
    order.totalPrice = lineTotal
    order.updatedBy = actorId
    dispensation.id?.let { order.notes = listOfNotNull(order.notes, "dispensation=$it").joinToString("; ") }
    postIpdOrderCharge(order, savedStock, hospitalId, actorId)
    val saved = ipdOrderRepository.save(order)
    return IpdMedicationOrderView.from(saved)
  }

  private fun postIpdOrderCharge(
    order: IpdMedicationOrder,
    stock: com.squamed.core.pharmacy.domain.PharmacyStock,
    hospitalId: UUID,
    actorId: UUID?,
  ) {
    if (order.billed) return
    val orderId = order.id ?: return
    val unitPrice = if (order.unitPrice.signum() > 0) order.unitPrice else stock.unitPrice
    val taxCategory = if (stock.gstRate >= BigDecimal("12")) "GOODS_GST_12" else "GOODS_GST_5"
    val result =
      billingLinkService.postCharge(
        hospitalId = hospitalId,
        patientId = order.patientId,
        chargeCode = stock.drugCode,
        chargeName = order.drugName,
        category = "PHARMACY",
        quantity = order.quantity,
        unitPrice = unitPrice,
        taxCategory = taxCategory,
        hsnCode = stock.hsnCode,
        referenceType = "ipd_medication_order",
        referenceId = orderId,
        actorId = actorId,
      )
    order.billed = true
    order.chargeId = result.chargeId
    order.invoiceId = result.invoiceId
    order.billedAt = Instant.now()
  }

  @Transactional
  fun billIpdOrder(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): IpdMedicationOrderView {
    val order = ipdOrderRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("IPD_ORDER_NOT_FOUND")
    if (order.status != "DISPENSED") throw IllegalStateException("IPD_ORDER_NOT_DISPENSED")
    if (order.billed) throw IllegalStateException("IPD_ORDER_ALREADY_BILLED")
    val stock =
      order.drugId?.let { drugId -> pharmacyStockRepository.findByDrugId(drugId).firstOrNull { it.hospitalId == hospitalId } }
        ?: com.squamed.core.pharmacy.domain
          .PharmacyStock(hospitalId = hospitalId, drugName = order.drugName)
    postIpdOrderCharge(order, stock, hospitalId, actorId)
    order.updatedBy = actorId
    return IpdMedicationOrderView.from(ipdOrderRepository.save(order))
  }

  @Transactional
  fun cancelIpdOrder(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): IpdMedicationOrderView {
    val order = ipdOrderRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("IPD_ORDER_NOT_FOUND")
    if (order.status == "DISPENSED") throw IllegalStateException("IPD_ORDER_ALREADY_DISPENSED")
    order.status = "CANCELLED"
    order.updatedBy = actorId
    return IpdMedicationOrderView.from(ipdOrderRepository.save(order))
  }

  // ---- IV admixtures ----
  @Transactional(readOnly = true)
  fun ivAdmixtures(
    hospitalId: UUID,
    status: String?,
  ): List<IvAdmixtureView> =
    (
      if (status.isNullOrBlank()) {
        ivAdmixtureRepository.findByHospitalIdOrderByPreparedAtDesc(
          hospitalId,
        )
      } else {
        ivAdmixtureRepository.findByHospitalIdAndStatusOrderByPreparedAtDesc(hospitalId, status.uppercase())
      }
    ).map(IvAdmixtureView::from)

  @Transactional
  fun createIvAdmixture(
    hospitalId: UUID,
    dto: IvAdmixtureCreateDto,
    actorId: UUID?,
  ): IvAdmixtureView {
    if (dto.baseFluid.isBlank()) throw IllegalArgumentException("IV_BASE_FLUID_REQUIRED")
    if (dto.volumeMl <= 0) throw IllegalArgumentException("IV_VOLUME_INVALID")
    if (dto.beyondUseAt != null && !dto.beyondUseAt.isAfter(Instant.now())) throw IllegalArgumentException("IV_BEYOND_USE_INVALID")
    val saved =
      ivAdmixtureRepository.save(
        IvAdmixture(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          admissionId = dto.admissionId,
          orderId = dto.orderId,
          baseFluid = dto.baseFluid.trim(),
          volumeMl = dto.volumeMl,
          additives = dto.additives,
          diluent = dto.diluent,
          rateMlHr = dto.rateMlHr,
          preparedBy = actorId,
          beyondUseAt = dto.beyondUseAt,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return IvAdmixtureView.from(saved)
  }

  @Transactional
  fun checkIvAdmixture(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): IvAdmixtureView {
    val admixture = ivAdmixtureRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("IV_ADMIXTURE_NOT_FOUND")
    if (admixture.status != "PREPARED") throw IllegalStateException("IV_ADMIXTURE_NOT_PREPARED")
    if (admixture.preparedBy != null && admixture.preparedBy == actorId) throw IllegalStateException("IV_DUAL_CHECK_REQUIRED")
    admixture.status = "CHECKED"
    admixture.checkedBy = actorId
    admixture.checkedAt = Instant.now()
    admixture.updatedBy = actorId
    return IvAdmixtureView.from(ivAdmixtureRepository.save(admixture))
  }

  @Transactional
  fun dispenseIvAdmixture(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): IvAdmixtureView {
    val admixture = ivAdmixtureRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("IV_ADMIXTURE_NOT_FOUND")
    if (admixture.status != "CHECKED") throw IllegalStateException("IV_ADMIXTURE_NOT_CHECKED")
    val beyondUseAt = admixture.beyondUseAt
    if (beyondUseAt != null && beyondUseAt.isBefore(Instant.now())) throw IllegalStateException("IV_ADMIXTURE_EXPIRED")
    admixture.status = "DISPENSED"
    admixture.updatedBy = actorId
    return IvAdmixtureView.from(ivAdmixtureRepository.save(admixture))
  }

  // ---- NDPS / narcotics register ----
  @Transactional(readOnly = true)
  fun ndpsEntries(
    hospitalId: UUID,
    drugName: String?,
  ): List<NdpsRegisterView> =
    (
      if (drugName.isNullOrBlank()) {
        ndpsRepository.findByHospitalIdOrderByOccurredAtDesc(
          hospitalId,
        )
      } else {
        ndpsRepository.findByHospitalIdAndDrugNameIgnoreCaseOrderByOccurredAtDesc(hospitalId, drugName.trim())
      }
    ).map(NdpsRegisterView::from)

  @Transactional
  fun addNdpsEntry(
    hospitalId: UUID,
    dto: NdpsEntryCreateDto,
    actorId: UUID?,
  ): NdpsRegisterView {
    val drugName = dto.drugName.trim()
    if (drugName.isEmpty()) throw IllegalArgumentException("DRUG_NAME_REQUIRED")
    if (dto.quantity <= 0) throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
    val type = dto.transactionType.trim().uppercase()
    if (type !in setOf("RECEIPT", "ISSUE", "RETURN", "WASTAGE", "ADJUSTMENT")) throw IllegalArgumentException("NDPS_TRANSACTION_INVALID")
    if ((type == "ISSUE" || type == "WASTAGE") && dto.witnessName.isNullOrBlank()) throw IllegalArgumentException("NDPS_WITNESS_REQUIRED")
    if (type == "ISSUE" && dto.patientId == null) throw IllegalArgumentException("NDPS_PATIENT_REQUIRED")
    val previous = ndpsRepository.findFirstByHospitalIdAndDrugNameIgnoreCaseOrderByOccurredAtDescIdDesc(hospitalId, drugName)?.balanceAfter ?: 0
    val qtyIn = if (type == "RECEIPT" || type == "RETURN") dto.quantity else 0
    val qtyOut = if (type == "ISSUE" || type == "WASTAGE") dto.quantity else 0
    val nextBalance = if (type == "ADJUSTMENT") dto.quantity else previous + qtyIn - qtyOut
    if (nextBalance < 0) throw IllegalStateException("NDPS_INSUFFICIENT_BALANCE")
    val saved =
      ndpsRepository.save(
        NdpsRegisterEntry(
          hospitalId = hospitalId,
          drugId = dto.drugId,
          drugName = drugName,
          batchNumber = dto.batchNumber,
          transactionType = type,
          quantityIn = qtyIn,
          quantityOut = qtyOut,
          balanceAfter = nextBalance,
          patientId = dto.patientId,
          prescriber = dto.prescriber,
          witnessName = dto.witnessName,
          referenceNumber = dto.referenceNumber,
          occurredAt = dto.occurredAt ?: Instant.now(),
          recordedBy = actorId,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return NdpsRegisterView.from(saved)
  }

  // ---- cold chain ----
  @Transactional(readOnly = true)
  fun coldChainLogs(
    hospitalId: UUID,
    status: String?,
  ): List<ColdChainView> =
    (
      if (status.isNullOrBlank()) {
        coldChainRepository.findByHospitalIdOrderByRecordedAtDesc(
          hospitalId,
        )
      } else {
        coldChainRepository.findByHospitalIdAndStatusOrderByRecordedAtDesc(hospitalId, status.uppercase())
      }
    ).map(ColdChainView::from)

  @Transactional
  fun addColdChainLog(
    hospitalId: UUID,
    dto: ColdChainCreateDto,
    actorId: UUID?,
  ): ColdChainView {
    if (dto.location.isBlank()) throw IllegalArgumentException("COLD_CHAIN_LOCATION_REQUIRED")
    val min = dto.minC ?: BigDecimal("2.00")
    val max = dto.maxC ?: BigDecimal("8.00")
    if (max < min) throw IllegalArgumentException("COLD_CHAIN_RANGE_INVALID")
    val status = if (dto.temperatureC < min || dto.temperatureC > max) "ALERT" else "OK"
    if (status == "ALERT" && dto.correctiveAction.isNullOrBlank()) throw IllegalArgumentException("COLD_CHAIN_CORRECTIVE_ACTION_REQUIRED")
    val saved =
      coldChainRepository.save(
        ColdChainLog(
          hospitalId = hospitalId,
          location = dto.location.trim(),
          equipmentName = dto.equipmentName,
          temperatureC = dto.temperatureC,
          minC = min,
          maxC = max,
          humidityPct = dto.humidityPct,
          status = status,
          recordedAt = dto.recordedAt ?: Instant.now(),
          recordedBy = actorId,
          correctiveAction = dto.correctiveAction,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return ColdChainView.from(saved)
  }

  // ---- auto reorder rules ----
  @Transactional(readOnly = true)
  fun autoReorderRules(hospitalId: UUID): List<AutoReorderRuleView> =
    autoReorderRuleRepository.findByHospitalIdOrderByDrugNameAsc(hospitalId).map(AutoReorderRuleView::from)

  @Transactional
  fun createAutoReorderRule(
    hospitalId: UUID,
    dto: AutoReorderRuleDto,
    actorId: UUID?,
  ): AutoReorderRuleView {
    if (dto.drugName.isBlank()) throw IllegalArgumentException("DRUG_NAME_REQUIRED")
    if (dto.thresholdQty < 0 || dto.reorderQty <= 0) throw IllegalArgumentException("AUTO_REORDER_QUANTITY_INVALID")
    val saved =
      autoReorderRuleRepository.save(
        AutoReorderRule(
          hospitalId = hospitalId,
          drugId = dto.drugId,
          drugName = dto.drugName.trim(),
          stockId = dto.stockId,
          thresholdQty = dto.thresholdQty,
          reorderQty = dto.reorderQty,
          enabled = dto.enabled ?: true,
          leadDays = dto.leadDays ?: 3,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return AutoReorderRuleView.from(saved)
  }

  @Transactional
  fun setAutoReorderRuleEnabled(
    id: UUID,
    hospitalId: UUID,
    enabled: Boolean,
    actorId: UUID?,
  ): AutoReorderRuleView {
    val rule = autoReorderRuleRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("AUTO_REORDER_RULE_NOT_FOUND")
    rule.enabled = enabled
    rule.updatedBy = actorId
    return AutoReorderRuleView.from(autoReorderRuleRepository.save(rule))
  }

  @Transactional
  fun runAutoReorder(
    hospitalId: UUID,
    actorId: UUID?,
  ): List<ReorderProposalView> {
    val created = mutableListOf<ReorderProposal>()
    autoReorderRuleRepository.findByHospitalIdAndEnabledTrue(hospitalId).forEach { rule ->
      val stocks =
        when {
          rule.stockId != null -> {
            pharmacyStockRepository.findAllForHospital(hospitalId).filter { it.id == rule.stockId && it.isActive }
          }

          rule.drugId != null -> {
            pharmacyStockRepository.findByDrugId(rule.drugId!!).filter { it.hospitalId == hospitalId && it.isActive }
          }

          else -> {
            pharmacyStockRepository.findAllForHospital(hospitalId).filter { it.isActive && it.drugName.equals(rule.drugName, ignoreCase = true) }
          }
        }
      val total = stocks.sumOf { it.quantityOnHand }
      if (stocks.isNotEmpty() && total <= rule.thresholdQty) {
        val target = stocks.firstOrNull { reorderProposalRepository.findByStockIdAndStatus(it.id!!, "PROPOSED").isEmpty() }
        if (target != null) {
          created +=
            reorderProposalRepository.save(
              ReorderProposal(
                hospitalId = hospitalId,
                drugId = target.drugId ?: rule.drugId,
                drugName = target.drugName,
                stockId = target.id,
                requestedQuantity = rule.reorderQty,
                note = "Auto-reorder rule ${rule.id}",
                proposedBy = actorId,
              ),
            )
          rule.lastTriggeredAt = Instant.now()
          rule.updatedBy = actorId
          autoReorderRuleRepository.save(rule)
        }
      }
    }
    return created.map { ReorderProposalView.from(it) }
  }

  // ---- therapeutic substitution ----
  @Transactional(readOnly = true)
  fun substitutionRules(hospitalId: UUID): List<SubstitutionRuleView> =
    substitutionRuleRepository.findByHospitalIdOrderByFromDrugNameAsc(hospitalId).map(SubstitutionRuleView::from)

  @Transactional
  fun createSubstitutionRule(
    hospitalId: UUID,
    dto: SubstitutionRuleDto,
    actorId: UUID?,
  ): SubstitutionRuleView {
    if (dto.fromDrugName.isBlank() || dto.toDrugName.isBlank()) throw IllegalArgumentException("SUBSTITUTION_DRUGS_REQUIRED")
    if (dto.fromDrugName.equals(dto.toDrugName, ignoreCase = true)) throw IllegalArgumentException("SUBSTITUTION_SAME_DRUG")
    val saved =
      substitutionRuleRepository.save(
        SubstitutionRule(
          hospitalId = hospitalId,
          fromDrugId = dto.fromDrugId,
          fromDrugName = dto.fromDrugName.trim(),
          toDrugId = dto.toDrugId,
          toDrugName = dto.toDrugName.trim(),
          reason = dto.reason,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return SubstitutionRuleView.from(saved)
  }

  @Transactional
  fun approveSubstitutionRule(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): SubstitutionRuleView {
    val rule = substitutionRuleRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("SUBSTITUTION_RULE_NOT_FOUND")
    rule.approved = true
    rule.approvedBy = actorId
    rule.approvedAt = Instant.now()
    rule.updatedBy = actorId
    return SubstitutionRuleView.from(substitutionRuleRepository.save(rule))
  }

  @Transactional
  fun setSubstitutionRuleActive(
    id: UUID,
    hospitalId: UUID,
    active: Boolean,
    actorId: UUID?,
  ): SubstitutionRuleView {
    val rule = substitutionRuleRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("SUBSTITUTION_RULE_NOT_FOUND")
    rule.active = active
    rule.updatedBy = actorId
    return SubstitutionRuleView.from(substitutionRuleRepository.save(rule))
  }

  // ---- prescription audit ----
  @Transactional(readOnly = true)
  fun audits(
    hospitalId: UUID,
    status: String?,
  ): List<PrescriptionAuditView> =
    (
      if (status.isNullOrBlank()) {
        prescriptionAuditRepository.findByHospitalIdOrderByAuditedAtDesc(
          hospitalId,
        )
      } else {
        prescriptionAuditRepository.findByHospitalIdAndStatusOrderByAuditedAtDesc(hospitalId, status.uppercase())
      }
    ).map(PrescriptionAuditView::from)

  @Transactional
  fun createAudit(
    hospitalId: UUID,
    dto: PrescriptionAuditCreateDto,
    actorId: UUID?,
  ): PrescriptionAuditView {
    if (dto.finding.isBlank()) throw IllegalArgumentException("AUDIT_FINDING_REQUIRED")
    val type =
      dto.auditType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "CLINICAL"
    val severity =
      dto.severity
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "MEDIUM"
    if (severity !in setOf("LOW", "MEDIUM", "HIGH")) throw IllegalArgumentException("AUDIT_SEVERITY_INVALID")
    val saved =
      prescriptionAuditRepository.save(
        PrescriptionAudit(
          hospitalId = hospitalId,
          prescriptionId = dto.prescriptionId,
          dispensationId = dto.dispensationId,
          patientId = dto.patientId,
          auditType = type,
          severity = severity,
          finding = dto.finding.trim(),
          recommendation = dto.recommendation,
          auditorId = actorId,
        ).also { it.createdBy = actorId },
      )
    return PrescriptionAuditView.from(saved)
  }

  @Transactional
  fun resolveAudit(
    id: UUID,
    hospitalId: UUID,
    dto: PrescriptionAuditResolveDto,
    actorId: UUID?,
  ): PrescriptionAuditView {
    val audit = prescriptionAuditRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("AUDIT_NOT_FOUND")
    if (audit.status != "OPEN") throw IllegalStateException("AUDIT_NOT_OPEN")
    if (dto.resolutionNotes.isBlank()) throw IllegalArgumentException("AUDIT_RESOLUTION_REQUIRED")
    val next =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "RESOLVED"
    if (next !in setOf("RESOLVED", "ESCALATED")) throw IllegalArgumentException("AUDIT_STATUS_INVALID")
    audit.status = next
    audit.resolutionNotes = dto.resolutionNotes.trim()
    audit.resolvedAt = Instant.now()
    audit.updatedBy = actorId
    return PrescriptionAuditView.from(prescriptionAuditRepository.save(audit))
  }
}
