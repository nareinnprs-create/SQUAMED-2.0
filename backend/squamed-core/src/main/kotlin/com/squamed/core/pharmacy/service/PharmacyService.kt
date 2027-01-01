package com.squamed.core.pharmacy.service

import com.squamed.core.billing.service.GstRules
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.encounter.repository.PrescriptionRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.identity.domain.UserStatus
import com.squamed.core.identity.repository.UserAccountRepository
import com.squamed.core.identity.repository.UserProfileRepository
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.identity.service.DepartmentScopeService
import com.squamed.core.masterdata.domain.Drug
import com.squamed.core.masterdata.repository.DrugRepository
import com.squamed.core.medsafety.api.MedSafetyOverrideDto
import com.squamed.core.medsafety.service.MedicationSafetyService
import com.squamed.core.pharmacy.api.AuthorizerView
import com.squamed.core.pharmacy.api.ControlledRegisterView
import com.squamed.core.pharmacy.api.DispensationView
import com.squamed.core.pharmacy.api.DispenseRequestDto
import com.squamed.core.pharmacy.api.DispensingRegisterRow
import com.squamed.core.pharmacy.api.ExpiryAlertsView
import com.squamed.core.pharmacy.api.FormularyEntryView
import com.squamed.core.pharmacy.api.FormularyRequestDto
import com.squamed.core.pharmacy.api.IndentIssueRequestDto
import com.squamed.core.pharmacy.api.IndentReceiveRequestDto
import com.squamed.core.pharmacy.api.IndentRequestDto
import com.squamed.core.pharmacy.api.IndentReturnRequestDto
import com.squamed.core.pharmacy.api.IndentView
import com.squamed.core.pharmacy.api.PharmacyStockView
import com.squamed.core.pharmacy.api.ReorderApproveDto
import com.squamed.core.pharmacy.api.ReorderProposalView
import com.squamed.core.pharmacy.api.ReorderRejectDto
import com.squamed.core.pharmacy.api.StockAdjustRequestDto
import com.squamed.core.pharmacy.api.StockLedgerView
import com.squamed.core.pharmacy.api.StockRequestDto
import com.squamed.core.pharmacy.api.StockUpdateDto
import com.squamed.core.pharmacy.api.WastageRequestDto
import com.squamed.core.pharmacy.domain.ControlledRegisterEntry
import com.squamed.core.pharmacy.domain.Dispensation
import com.squamed.core.pharmacy.domain.FormularyEntry
import com.squamed.core.pharmacy.domain.Indent
import com.squamed.core.pharmacy.domain.PharmacyStock
import com.squamed.core.pharmacy.domain.ReorderProposal
import com.squamed.core.pharmacy.domain.StockLedger
import com.squamed.core.pharmacy.repository.ControlledRegisterRepository
import com.squamed.core.pharmacy.repository.DispensationRepository
import com.squamed.core.pharmacy.repository.DrugLicenceRepository
import com.squamed.core.pharmacy.repository.FormularyEntryRepository
import com.squamed.core.pharmacy.repository.IndentRepository
import com.squamed.core.pharmacy.repository.OpdSaleRepository
import com.squamed.core.pharmacy.repository.PharmacyStockRepository
import com.squamed.core.pharmacy.repository.ReorderProposalRepository
import com.squamed.core.pharmacy.repository.StockLedgerRepository
import com.squamed.core.pharmacy.repository.SubstitutionApprovalRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class PharmacyService(
  private val pharmacyStockRepository: PharmacyStockRepository,
  private val dispensationRepository: DispensationRepository,
  private val stockLedgerRepository: StockLedgerRepository,
  private val formularyEntryRepository: FormularyEntryRepository,
  private val indentRepository: IndentRepository,
  private val controlledRegisterRepository: ControlledRegisterRepository,
  private val reorderProposalRepository: ReorderProposalRepository,
  private val prescriptionRepository: PrescriptionRepository,
  private val drugRepository: DrugRepository,
  private val eventPublisher: DomainEventPublisher,
  private val tenantResolver: TenantResolver,
  private val medicationSafetyService: MedicationSafetyService, // 02.07 safety gate
  private val userAccountRepository: UserAccountRepository,
  private val userProfileRepository: UserProfileRepository,
  private val drugLicenceRepository: DrugLicenceRepository,
  private val substitutionApprovalRepository: SubstitutionApprovalRepository,
  private val billingLinkService: BillingLinkService,
  private val opdSaleRepository: OpdSaleRepository,
  private val departmentScopeService: DepartmentScopeService,
) {
  // 02.06: near-expiry BLOCK window for dispensing (days).
  private val nearExpiryDays = 30L

  // 02.06: drug-master activation gate — stock/indent/dispense may only reference active drugs.
  private fun requireActiveDrug(drugId: UUID): Drug {
    val drug = drugRepository.findById(drugId).orElseThrow { IllegalArgumentException("DRUG_NOT_FOUND") }
    if (!drug.isActive) {
      throw IllegalArgumentException("DRUG_INACTIVE")
    }
    return drug
  }

  // 02.06: every quantity mutation appends a ledger row; the DB trigger enforces
  // balance_after == pharmacy_stock.quantity_on_hand, so callers must saveAndFlush the
  // stock row before calling this.
  private fun recordLedger(
    stock: PharmacyStock,
    movement: String,
    delta: Int,
    referenceType: String?,
    referenceId: UUID?,
    note: String?,
    actorId: UUID?,
  ) {
    stockLedgerRepository.save(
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

  @Transactional
  fun addStock(
    dto: StockRequestDto,
    principal: SquamedPrincipal,
  ): PharmacyStockView {
    // 00.04 tenant sweep (D3): hospital-bound users are pinned, not free to pick dto.hospitalId.
    val hospitalId = tenantResolver.pinOrDefault(principal, dto.hospitalId)
    departmentScopeService.requireScopedLocationAccess(principal.userId, dto.location ?: dto.ward)
    val drugId = dto.drugId
    if (drugId != null) {
      requireActiveDrug(drugId) // 02.06 drug-master activation gate
    }
    val existing =
      if (drugId != null) {
        pharmacyStockRepository.findByDrugId(drugId).firstOrNull {
          it.hospitalId == hospitalId && it.batchNumber == dto.batchNumber
        }
      } else {
        null
      }
    if (existing != null) {
      val delta = dto.quantityOnHand ?: 0
      existing.quantityOnHand += delta
      val saved = pharmacyStockRepository.saveAndFlush(existing)
      recordLedger(saved, "INTAKE", delta, "stock", null, null, principal.userId)
      return PharmacyStockView.from(saved)
    }
    val stock =
      pharmacyStockRepository.saveAndFlush(
        PharmacyStock(
          hospitalId = hospitalId,
          drugId = drugId,
          drugCode = dto.drugCode,
          drugName = dto.drugName,
          batchNumber = dto.batchNumber,
          expiryDate = dto.expiryDate,
          quantityOnHand = dto.quantityOnHand ?: 0,
          reorderLevel = dto.reorderLevel ?: 10,
          unitPrice = dto.unitPrice ?: BigDecimal.ZERO,
          location = dto.location,
          schedule = (dto.schedule ?: "OTC").uppercase(),
          isActive = dto.isActive ?: true,
          ward = dto.ward?.trim()?.ifEmpty { null },
          binCode = dto.binCode?.trim()?.ifEmpty { null },
          barcode = dto.barcode?.trim()?.ifEmpty { null },
          vendorId = dto.vendorId,
          consignment = dto.consignment ?: false,
          gstRate = dto.gstRate ?: BigDecimal("5.00"),
          hsnCode = dto.hsnCode?.trim()?.ifEmpty { null },
        ),
      )
    recordLedger(stock, "INTAKE", stock.quantityOnHand, "stock", null, null, principal.userId)
    return PharmacyStockView.from(stock)
  }

  @Transactional(readOnly = true)
  fun listStock(
    search: String? = null,
    activeOnly: Boolean? = null,
    hospitalId: UUID? = null,
    actorId: UUID? = null,
  ): List<PharmacyStockView> {
    val stocks =
      when {
        search != null && activeOnly == true -> {
          pharmacyStockRepository.findByDrugNameContainingIgnoreCase(hospitalId, search).filter { it.isActive }
        }

        activeOnly == true -> {
          pharmacyStockRepository.findByIsActiveTrue(hospitalId)
        }

        search != null -> {
          pharmacyStockRepository.findByDrugNameContainingIgnoreCase(hospitalId, search)
        }

        else -> {
          pharmacyStockRepository.findAllForHospital(hospitalId)
        }
      }
    val allowed = actorId?.let { departmentScopeService.allowedScopedLocations(it) }
    return stocks
      .filter { stock -> allowed == null || stockLocation(stock)?.let { it in allowed } ?: true }
      .sortedBy { it.drugName }
      .map { PharmacyStockView.from(it) }
  }

  private fun stockLocation(stock: PharmacyStock): String? =
    stock.location
      ?.trim()
      ?.uppercase()
      ?.takeIf { it.isNotEmpty() }
      ?: stock.ward
        ?.trim()
        ?.uppercase()
        ?.takeIf { it.isNotEmpty() }

  @Transactional
  fun updateStock(
    stockId: UUID,
    dto: StockUpdateDto,
    hospitalId: UUID?,
    actorId: UUID? = null,
  ): PharmacyStockView {
    val stock =
      pharmacyStockRepository
        .findById(stockId)
        .orElseThrow { IllegalArgumentException("STOCK_NOT_FOUND") }
    requireSameHospital(hospitalId, stock.hospitalId) // 00.04 tenant sweep (D8)
    if (actorId != null) {
      departmentScopeService.requireScopedLocationAccess(actorId, stockLocation(stock))
      departmentScopeService.requireScopedLocationAccess(actorId, dto.location ?: dto.ward)
    }
    if (dto.drugId != null) {
      requireActiveDrug(dto.drugId) // 02.06 drug-master activation gate
    }
    val oldQuantity = stock.quantityOnHand
    stock.drugId = dto.drugId ?: stock.drugId
    stock.drugCode = dto.drugCode ?: stock.drugCode
    stock.drugName = dto.drugName ?: stock.drugName
    stock.batchNumber = dto.batchNumber ?: stock.batchNumber
    stock.expiryDate = dto.expiryDate ?: stock.expiryDate
    val quantity = dto.quantityOnHand
    if (quantity != null) {
      stock.quantityOnHand = quantity
    }
    stock.reorderLevel = dto.reorderLevel ?: stock.reorderLevel
    stock.unitPrice = dto.unitPrice ?: stock.unitPrice
    stock.location = dto.location ?: stock.location
    stock.schedule = dto.schedule?.uppercase() ?: stock.schedule
    stock.isActive = dto.isActive ?: stock.isActive
    stock.ward = dto.ward?.trim()?.ifEmpty { null } ?: stock.ward
    stock.binCode = dto.binCode?.trim()?.ifEmpty { null } ?: stock.binCode
    stock.barcode = dto.barcode?.trim()?.ifEmpty { null } ?: stock.barcode
    stock.vendorId = dto.vendorId ?: stock.vendorId
    stock.consignment = dto.consignment ?: stock.consignment
    stock.gstRate = dto.gstRate ?: stock.gstRate
    stock.hsnCode = dto.hsnCode?.trim()?.ifEmpty { null } ?: stock.hsnCode
    val saved = pharmacyStockRepository.saveAndFlush(stock)
    if (quantity != null && quantity != oldQuantity) {
      recordLedger(saved, "ADJUST", quantity - oldQuantity, "stock", stockId, null, null)
    }
    return PharmacyStockView.from(saved)
  }

  // 02.06 FEFO: earliest-expiry active batch of this drug at this hospital that can cover
  // the quantity; null-expiry batches sort last.
  private fun pickFefoStock(
    drugId: UUID,
    hospitalId: UUID?,
    quantity: Int,
  ): PharmacyStock {
    val cutoff = LocalDate.now().plusDays(nearExpiryDays)
    return pharmacyStockRepository
      .findByDrugIdForUpdate(drugId)
      .filter {
        val expiry = it.expiryDate
        it.isActive &&
          it.ward == null &&
          (hospitalId == null || it.hospitalId == hospitalId) &&
          it.quantityOnHand >= quantity &&
          (expiry == null || expiry.isAfter(cutoff))
      }.minWithOrNull(compareBy({ it.expiryDate == null }, { it.expiryDate }))
      ?: throw IllegalArgumentException("INSUFFICIENT_STOCK")
  }

  private fun requireValidDrugLicence(
    hospitalId: UUID?,
    schedule: String,
  ) {
    if (schedule !in setOf("H", "H1", "X")) return
    val hid = hospitalId ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")
    val today = LocalDate.now()
    val licences = drugLicenceRepository.findByHospitalIdOrderByValidToDesc(hid)
    if (licences.isEmpty()) throw IllegalArgumentException("DRUG_LICENCE_REQUIRED")
    val valid = licences.any { it.status == "ACTIVE" && !today.isBefore(it.validFrom) && !today.isAfter(it.validTo) }
    if (!valid) throw IllegalArgumentException("DRUG_LICENCE_EXPIRED")
  }

  // 02.06: dispensing a near-expiry (or expired) batch is blocked outright.
  private fun requireNotNearExpiry(stock: PharmacyStock) {
    val expiry = stock.expiryDate ?: return
    if (!expiry.isAfter(LocalDate.now().plusDays(nearExpiryDays))) {
      throw IllegalArgumentException("NEAR_EXPIRY_BLOCK")
    }
  }

  @Transactional
  fun dispense(
    dto: DispenseRequestDto,
    dispensedBy: UUID,
    hospitalId: UUID? = null,
  ): DispensationView {
    if (dto.quantity <= 0) throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
    // 02.06 audited substitution: reason is mandatory whenever a substitution is recorded.
    if ((dto.substitutedDrugId != null || dto.substitutedDrugName != null) && dto.substitutionReason.isNullOrBlank()) {
      throw IllegalArgumentException("SUBSTITUTION_REASON_REQUIRED")
    }
    val scannedCode = dto.barcode?.trim()?.ifEmpty { null }
    val scannedStock =
      scannedCode?.let { code ->
        pharmacyStockRepository
          .findByBarcodeForUpdate(hospitalId, code)
          .firstOrNull { it.isActive && it.barcode == code }
          ?: throw IllegalArgumentException("BARCODE_NOT_FOUND")
      }
    val requestedStock =
      dto.stockId?.let {
        val s = pharmacyStockRepository.findByIdForUpdate(it).orElseThrow { IllegalArgumentException("STOCK_NOT_FOUND") }
        requireSameHospital(hospitalId, s.hospitalId) // 00.04 tenant sweep (D8)
        s
      }
    if (requestedStock != null && scannedStock != null && requestedStock.id != scannedStock.id) {
      throw IllegalArgumentException("BARCODE_MISMATCH")
    }
    var resolvedStock = requestedStock ?: scannedStock
    if (!dto.barcode.isNullOrBlank() && resolvedStock?.barcode != null && !resolvedStock.barcode.isNullOrBlank() &&
      dto.barcode.trim() != resolvedStock.barcode
    ) {
      throw IllegalArgumentException("BARCODE_MISMATCH")
    }
    val effectiveDrugId = dto.drugId ?: resolvedStock?.drugId
    val drug = effectiveDrugId?.let { requireActiveDrug(it) } // 02.06 drug-master activation gate
    val schedule = (resolvedStock?.schedule ?: drug?.schedule ?: "OTC").uppercase()
    if (schedule in setOf("H", "H1", "X")) {
      val hasPrescription = dto.prescriptionId != null
      val hasPrescriptionDetails =
        !dto.prescriptionNumber.isNullOrBlank() && !dto.prescriberName.isNullOrBlank() && !dto.prescriberRegNo.isNullOrBlank()
      if (!hasPrescription && !hasPrescriptionDetails) throw IllegalArgumentException("PRESCRIPTION_REQUIRED_FOR_SCHEDULE")
    }
    requireValidDrugLicence(hospitalId, schedule)
    val controlled = drug?.isControlled == true || schedule == "X"
    // 02.06 / CS-04 pharmacist leg: controlled drugs need a second authorized user.
    if (controlled && dto.secondAuthorizerId == null) {
      throw IllegalArgumentException("SECOND_AUTHORIZER_REQUIRED")
    }
    // Indian formulary: Jan Aushadhi / generic substitution needs a doctor-approved substitution record.
    val substitutedId = dto.substitutedDrugId
    val substitutedDrug =
      substitutedId?.let { drugRepository.findById(it).orElse(null) }
        ?: dto.substitutedDrugName?.trim()?.takeIf { it.isNotEmpty() }?.let { name ->
          drugRepository.findByIsActiveTrue().firstOrNull { it.name.equals(name, ignoreCase = true) || it.brandName.equals(name, ignoreCase = true) }
        }
    val legacyFreeTextSubstitution = substitutedId == null && !dto.substitutedDrugName.isNullOrBlank() && substitutedDrug == null
    val requiresDoctorApproval =
      substitutedId != null || (substitutedDrug != null && (substitutedDrug.isJanAushadhi || !substitutedDrug.genericName.isNullOrBlank()))
    if (requiresDoctorApproval) {
      val hid = hospitalId ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")
      val approval =
        dto.doctorApprovalId?.let { substitutionApprovalRepository.findByIdAndHospitalId(it, hid) }
          ?: throw IllegalArgumentException("DOCTOR_APPROVAL_REQUIRED")
      if (approval.status != "APPROVED") throw IllegalArgumentException("DOCTOR_APPROVAL_REQUIRED")
      if (approval.patientId != dto.patientId) throw IllegalArgumentException("DOCTOR_APPROVAL_MISMATCH")
      if (approval.toDrugId != null && substitutedId != null && approval.toDrugId != substitutedId) {
        throw IllegalArgumentException("DOCTOR_APPROVAL_MISMATCH")
      }
    }
    val janAushadhi = substitutedDrug?.isJanAushadhi ?: drug?.isJanAushadhi ?: false
    // 02.07 medication safety gate: BLOCK hard-fails unless an audited override reason is recorded.
    if (drug != null) {
      val screen = medicationSafetyService.screenForDispense(dto.patientId, drug.id!!, dto.prescriptionId)
      val reason = dto.safetyOverrideReason?.trim()
      val blocking = screen.findings.any { it.severity == "BLOCK" }
      if (blocking && reason.isNullOrEmpty()) throw IllegalStateException("MEDICATION_SAFETY_BLOCK")
      val top =
        screen.findings
          .filter { it.severity == "BLOCK" || it.severity == "WARN" }
          .maxByOrNull { if (it.severity == "BLOCK") 2 else 1 }
      if (top != null && (blocking || !reason.isNullOrEmpty())) {
        medicationSafetyService.recordOverride(
          MedSafetyOverrideDto(dto.patientId, drug.code, top.type, top.severity, reason ?: top.message),
          dispensedBy,
          hospitalId,
        )
      }
    }
    // 02.08 eMAR groundwork: never dispense past the prescribed quantity (partial dispenses sum up).
    // The rx row is locked so two concurrent dispenses cannot both pass the remaining-quantity check.
    var rxEncounterId: UUID? = null
    if (dto.prescriptionId != null) {
      val rx = prescriptionRepository.findByIdForUpdate(dto.prescriptionId).orElseThrow { IllegalArgumentException("PRESCRIPTION_NOT_FOUND") }
      if (rx.patientId != dto.patientId) throw IllegalArgumentException("PRESCRIPTION_PATIENT_MISMATCH")
      rxEncounterId = rx.encounterId
      val prescribed = rx.quantity
      if (prescribed != null) {
        val already =
          dispensationRepository
            .findByPrescriptionId(dto.prescriptionId)
            .filter { it.status != "returned" && it.status != "cancelled" }
            .sumOf { (it.quantity - it.returnedQuantity).coerceAtLeast(0) }
        if (already + dto.quantity > prescribed) throw IllegalArgumentException("DISPENSE_EXCEEDS_PRESCRIBED")
      }
    }
    if (resolvedStock != null && effectiveDrugId != null && resolvedStock.ward == null && !legacyFreeTextSubstitution) {
      val fefo = runCatching { pickFefoStock(effectiveDrugId, hospitalId, dto.quantity) }.getOrNull()
      if (fefo != null && fefo.id != resolvedStock.id && dto.fefoOverrideReason.isNullOrBlank()) {
        if (!dto.barcode.isNullOrBlank()) throw IllegalArgumentException("FEFO_VIOLATION")
        resolvedStock = fefo
      }
    }
    val stock =
      if (resolvedStock != null) {
        resolvedStock
      } else if (drug != null) {
        pickFefoStock(drug.id!!, hospitalId, dto.quantity)
      } else {
        null
      }
    stock?.let {
      departmentScopeService.requireScopedLocationAccess(dispensedBy, stockLocation(it))
      requireNotNearExpiry(it)
      if (it.quantityOnHand < dto.quantity) {
        throw IllegalArgumentException("INSUFFICIENT_STOCK")
      }
    }
    val billingHospitalId = hospitalId ?: stock?.hospitalId
    val rxNumber = dto.prescriptionNumber?.trim()?.ifEmpty { null }
    if (billingHospitalId != null) {
      val soldByNumber =
        rxNumber != null &&
          opdSaleRepository
            .findByHospitalIdAndPrescriptionNumberIgnoreCase(billingHospitalId, rxNumber)
            .any { it.status != "RETURNED" }
      val soldByPrescriptionId =
        dto.prescriptionId != null &&
          opdSaleRepository
            .findByHospitalIdAndPrescriptionId(billingHospitalId, dto.prescriptionId)
            .any { it.status != "RETURNED" }
      if (soldByNumber || soldByPrescriptionId) throw IllegalArgumentException("PRESCRIPTION_ALREADY_SOLD")
    }
    val unitPrice = (dto.unitPrice ?: stock?.unitPrice ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    val dispensation =
      dispensationRepository.save(
        Dispensation(
          hospitalId = hospitalId,
          prescriptionId = dto.prescriptionId,
          patientId = dto.patientId,
          encounterId = dto.encounterId ?: rxEncounterId,
          drugId = effectiveDrugId,
          drugName = dto.drugName,
          quantity = dto.quantity,
          status = "dispensed",
          dispensedBy = dispensedBy,
          dispensedAt = Instant.now(),
          unitPrice = unitPrice,
          totalPrice = unitPrice.multiply(BigDecimal.valueOf(dto.quantity.toLong())).setScale(2, RoundingMode.HALF_UP),
          notes = dto.notes,
          stockId = stock?.id,
          batchNumber = stock?.batchNumber, // 02.06 batch/expiry traceability on dispense
          expiryDate = stock?.expiryDate, // 02.08 eMAR groundwork: expiry snapshot
          substitutedDrugId = dto.substitutedDrugId,
          substitutedDrugName = dto.substitutedDrugName,
          substitutionReason = dto.substitutionReason,
          schedule = schedule,
          prescriptionNumber = dto.prescriptionNumber,
          prescriberName = dto.prescriberName,
          prescriberRegNo = dto.prescriberRegNo,
          patientName = dto.patientName,
          patientAddress = dto.patientAddress,
          barcode = dto.barcode?.trim()?.ifEmpty { null } ?: stock?.barcode,
          fefoOverrideReason = dto.fefoOverrideReason,
          doctorApprovalId = dto.doctorApprovalId,
          isJanAushadhi = janAushadhi,
        ),
      )
    stock?.let {
      it.quantityOnHand -= dto.quantity
      val saved = pharmacyStockRepository.saveAndFlush(it)
      recordLedger(saved, "DISPENSE", -dto.quantity, "dispensation", dispensation.id, dto.notes, dispensedBy)
    }
    // Single pharmacy path: dispense posts the billing charge once (idempotent on dispensation id).
    if (billingHospitalId != null) {
      val dispensationId = dispensation.id ?: throw IllegalStateException("DISPENSATION_ID_MISSING")
      val gstRate = stock?.gstRate ?: drug?.gstRate ?: BigDecimal("5.00")
      val taxCategory = if (gstRate >= BigDecimal("12")) GstRules.GOODS_GST_12 else GstRules.GOODS_GST_5
      val hsnCode =
        stock?.hsnCode?.takeIf { it.isNotBlank() }
          ?: drug?.hsnCode?.takeIf { it.isNotBlank() }
          ?: GstRules.defaultHsn(taxCategory)
      val billed =
        billingLinkService.postCharge(
          hospitalId = billingHospitalId,
          patientId = dto.patientId,
          encounterId = dto.encounterId ?: rxEncounterId,
          chargeCode = drug?.code ?: stock?.drugCode,
          chargeName = dto.drugName,
          category = "PHARMACY",
          quantity = dto.quantity,
          unitPrice = unitPrice,
          taxCategory = taxCategory,
          hsnCode = hsnCode,
          referenceType = "dispensation",
          referenceId = dispensationId,
          actorId = dispensedBy,
          sourceEventId = dispensationId,
        )
      dispensation.chargeId = billed.chargeId
      dispensation.invoiceId = billed.invoiceId
      dispensation.billed = true
      dispensation.billedAt = Instant.now()
      dispensationRepository.save(dispensation)
    }
    if (controlled) {
      controlledRegisterRepository.save(
        ControlledRegisterEntry(
          hospitalId = hospitalId ?: throw IllegalArgumentException("HOSPITAL_REQUIRED"),
          dispensationId = dispensation.id,
          drugId = effectiveDrugId,
          drugName = dto.drugName,
          batchNumber = stock?.batchNumber,
          quantity = dto.quantity,
          dispensedBy = dispensedBy,
          secondAuthorizerId = dto.secondAuthorizerId!!,
          occurredAt = Instant.now(),
          schedule = if (schedule == "OTC") "X" else schedule,
          patientId = dto.patientId,
        ),
      )
    }
    // V164: a dispensation against a prescription moves the prescription to dispensed.
    if (dto.prescriptionId != null) {
      prescriptionRepository.findById(dto.prescriptionId).ifPresent { rx ->
        if (rx.status != "dispensed" && rx.status != "cancelled") {
          rx.status = "dispensed"
          prescriptionRepository.save(rx)
        }
      }
    }
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "prescription.dispensed",
        occurredAt = Instant.now(),
        source = "pharmacy-service",
        entityType = "dispensation",
        entityId = dispensation.id,
        hospitalId = hospitalId,
        payload = mapOf("prescriptionId" to dto.prescriptionId),
      ),
    )
    return DispensationView.from(dispensation)
  }

  @Transactional
  fun verifyDispensation(
    dispId: UUID,
    verifierId: UUID,
    hospitalId: UUID?,
  ): DispensationView {
    val dispensation =
      dispensationRepository
        .findById(dispId)
        .orElseThrow { IllegalArgumentException("DISPENSATION_NOT_FOUND") }
    requireSameHospital(hospitalId, dispensation.hospitalId) // 00.04 tenant sweep (D8)
    if (dispensation.status != "dispensed") {
      throw IllegalArgumentException("DISPENSATION_NOT_DISPENSED")
    }
    dispensation.status = "verified"
    dispensation.verifiedBy = verifierId
    dispensation.verifiedAt = Instant.now()
    return DispensationView.from(dispensationRepository.save(dispensation))
  }

  @Transactional
  fun returnOrCancel(
    dispId: UUID,
    reason: String? = null,
    hospitalId: UUID?,
    requestedQuantity: Int? = null,
  ): DispensationView {
    val dispensation =
      dispensationRepository
        .findById(dispId)
        .orElseThrow { IllegalArgumentException("DISPENSATION_NOT_FOUND") }
    requireSameHospital(hospitalId, dispensation.hospitalId) // 00.04 tenant sweep (D8)
    var restockQuantity = 0
    when (dispensation.status) {
      "pending" -> {
        dispensation.status = "cancelled"
      }

      "dispensed", "verified" -> {
        val remaining = (dispensation.quantity - dispensation.returnedQuantity).coerceAtLeast(0)
        if (remaining <= 0) throw IllegalArgumentException("DISPENSATION_NOT_RETURNABLE")
        val qty = requestedQuantity ?: remaining
        if (qty <= 0) throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
        if (qty > remaining) throw IllegalArgumentException("RETURN_EXCEEDS_DISPENSED")
        dispensation.returnedQuantity += qty
        restockQuantity = qty
        if (dispensation.returnedQuantity >= dispensation.quantity) {
          dispensation.status = "returned"
        }
      }

      else -> {
        throw IllegalArgumentException("DISPENSATION_NOT_RETURNABLE")
      }
    }
    reason?.let {
      dispensation.notes = listOfNotNull(dispensation.notes, it).joinToString(" | ")
    }
    if (restockQuantity > 0 && dispensation.chargeId != null) {
      val reversalAmount =
        dispensation.unitPrice
          .multiply(BigDecimal.valueOf(restockQuantity.toLong()))
          .setScale(2, RoundingMode.HALF_UP)
      billingLinkService.reverseCharge(
        chargeId = dispensation.chargeId,
        amountInr = reversalAmount,
        reason = reason ?: "Dispensation return",
        actorId = null,
        hospitalId = dispensation.hospitalId,
      )
    }
    if (restockQuantity > 0) {
      // 02.06: restock the dispensed batch (stock_id) when known, not an arbitrary tenant row.
      val restockStockId = dispensation.stockId
      val stock =
        if (restockStockId != null) {
          pharmacyStockRepository
            .findById(restockStockId)
            .orElseThrow { IllegalArgumentException("STOCK_NOT_FOUND") }
        } else {
          val drugId = dispensation.drugId
          if (drugId != null) {
            pharmacyStockRepository.findByDrugId(drugId).firstOrNull { it.hospitalId == dispensation.hospitalId }
              ?: throw IllegalArgumentException("STOCK_NOT_FOUND")
          } else {
            null
          }
        }
      if (stock != null) {
        stock.quantityOnHand += restockQuantity
        val saved = pharmacyStockRepository.saveAndFlush(stock)
        recordLedger(saved, "RESTOCK", restockQuantity, "dispensation", dispensation.id, reason, null)
      }
    }
    return DispensationView.from(dispensationRepository.save(dispensation))
  }

  @Transactional(readOnly = true)
  fun listDispensations(
    patientId: UUID? = null,
    status: String? = null,
    hospitalId: UUID? = null,
    actorId: UUID? = null,
  ): List<DispensationView> {
    val dispensations =
      when {
        patientId != null && status != null -> {
          dispensationRepository.findByPatientId(hospitalId, patientId).filter { it.status == status }
        }

        patientId != null -> {
          dispensationRepository.findByPatientId(hospitalId, patientId)
        }

        status != null -> {
          dispensationRepository.findByStatus(hospitalId, status)
        }

        else -> {
          dispensationRepository.findAllForHospital(hospitalId)
        }
      }
    val allowed = actorId?.let { departmentScopeService.allowedScopedLocations(it) }
    return dispensations
      .filter { dispensation ->
        if (allowed == null) return@filter true
        val location = dispensation.stockId?.let { pharmacyStockRepository.findById(it).orElse(null) }?.let(::stockLocation)
        location == null || location in allowed
      }.sortedByDescending { it.createdAt ?: Instant.EPOCH }
      .map { DispensationView.from(it) }
  }

  // 02.06 formulary: per-hospital approved-drug list backed by master_data.drug.
  @Transactional(readOnly = true)
  fun listFormulary(hospitalId: UUID?): List<FormularyEntryView> {
    val entries = formularyEntryRepository.findAllActiveForHospital(hospitalId)
    val drugs = drugRepository.findAllById(entries.map { it.drugId }).associateBy { it.id }
    return entries
      .sortedBy { drugs[it.drugId]?.name ?: "" }
      .map { FormularyEntryView.from(it, drugs[it.drugId]) }
  }

  @Transactional
  fun addToFormulary(
    dto: FormularyRequestDto,
    principal: SquamedPrincipal,
  ): FormularyEntryView {
    val drug = requireActiveDrug(dto.drugId) // 02.06 drug-master activation gate
    val hospitalId = tenantResolver.pinOrDefault(principal, null)
    if (formularyEntryRepository.findByHospitalIdAndDrugId(hospitalId, dto.drugId) != null) {
      throw IllegalArgumentException("FORMULARY_ENTRY_EXISTS")
    }
    val entry =
      formularyEntryRepository.save(
        FormularyEntry(
          hospitalId = hospitalId,
          drugId = dto.drugId,
          notes = dto.notes,
          isGenericSubstituteAllowed = dto.isGenericSubstituteAllowed ?: true,
          janAushadhiAvailable = dto.janAushadhiAvailable ?: drug.isJanAushadhi,
          substitutionRequiresDoctorApproval = dto.substitutionRequiresDoctorApproval ?: true,
          brandPreferred = dto.brandPreferred,
        ),
      )
    return FormularyEntryView.from(entry, drug)
  }

  @Transactional
  fun removeFromFormulary(
    id: UUID,
    hospitalId: UUID?,
  ): FormularyEntryView {
    val entry = formularyEntryRepository.findById(id).orElseThrow { IllegalArgumentException("FORMULARY_ENTRY_NOT_FOUND") }
    requireSameHospital(hospitalId, entry.hospitalId) // 00.04 tenant sweep (D8)
    formularyEntryRepository.delete(entry)
    return FormularyEntryView.from(entry, null)
  }

  // 02.06 indents: store requisitions; receive adds stock through the ledger.
  @Transactional(readOnly = true)
  fun listIndents(
    hospitalId: UUID?,
    actorId: UUID? = null,
  ): List<IndentView> {
    val allowed = actorId?.let { departmentScopeService.allowedScopedLocations(it) }
    return indentRepository
      .findAllForHospital(hospitalId)
      .filter { indent ->
        if (allowed == null) return@filter true
        val location =
          indent.ward
            ?.trim()
            ?.uppercase()
            ?.takeIf { it.isNotEmpty() }
            ?: indent.stockId?.let { pharmacyStockRepository.findById(it).orElse(null) }?.let(::stockLocation)
        location == null || location in allowed
      }.map { IndentView.from(it) }
  }

  @Transactional
  fun createIndent(
    dto: IndentRequestDto,
    principal: SquamedPrincipal,
  ): IndentView {
    val hospitalId = tenantResolver.pinOrDefault(principal, null)
    departmentScopeService.requireScopedLocationAccess(principal.userId, dto.ward)
    val drug = dto.drugId?.let { requireActiveDrug(it) } // 02.06 drug-master activation gate
    val drugName = drug?.name ?: dto.drugName ?: throw IllegalArgumentException("DRUG_NAME_REQUIRED")
    if (dto.quantityRequested <= 0) throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
    val indent =
      indentRepository.save(
        Indent(
          hospitalId = hospitalId,
          drugId = dto.drugId,
          drugName = drugName,
          quantityRequested = dto.quantityRequested,
          note = dto.note,
          requestedBy = principal.userId,
          ward = dto.ward?.trim()?.ifEmpty { null },
          binCode = dto.binCode?.trim()?.ifEmpty { null },
          stockId = dto.stockId,
        ),
      )
    return IndentView.from(indent)
  }

  @Transactional
  fun issueIndent(
    id: UUID,
    dto: IndentIssueRequestDto,
    hospitalId: UUID?,
    principal: SquamedPrincipal,
  ): IndentView {
    val indent = indentRepository.findById(id).orElseThrow { IllegalArgumentException("INDENT_NOT_FOUND") }
    requireSameHospital(hospitalId, indent.hospitalId)
    if (indent.status !in setOf("requested", "partially_issued")) {
      throw IllegalArgumentException("INDENT_NOT_ISSUABLE")
    }
    val remaining = indent.quantityRequested - indent.quantityIssued
    val qty = dto.quantity ?: remaining
    if (qty <= 0 || qty > remaining) throw IllegalArgumentException("INDENT_QUANTITY_INVALID")
    val drugId = indent.drugId ?: throw IllegalArgumentException("INDENT_DRUG_REQUIRED")
    val requestedStockId = dto.stockId ?: indent.stockId
    val stock =
      if (requestedStockId != null) {
        val s = pharmacyStockRepository.findById(requestedStockId).orElseThrow { IllegalArgumentException("STOCK_NOT_FOUND") }
        requireSameHospital(hospitalId, s.hospitalId)
        if (s.drugId != drugId) throw IllegalArgumentException("STOCK_DRUG_MISMATCH")
        if (s.quantityOnHand < qty) throw IllegalArgumentException("INSUFFICIENT_STOCK")
        s
      } else {
        pickFefoStock(drugId, indent.hospitalId, qty)
      }
    stock.quantityOnHand -= qty
    val savedStock = pharmacyStockRepository.saveAndFlush(stock)
    recordLedger(savedStock, "ISSUE", -qty, "indent", indent.id, dto.note ?: indent.note, principal.userId)
    val ward = indent.ward?.trim()?.ifEmpty { null }
    if (ward != null) {
      val bin = dto.binCode?.trim()?.ifEmpty { null } ?: indent.binCode?.trim()?.ifEmpty { null } ?: "BIN-1"
      val wardStock =
        pharmacyStockRepository
          .findByDrugId(drugId)
          .firstOrNull { it.hospitalId == indent.hospitalId && it.ward == ward && it.binCode == bin && it.batchNumber == stock.batchNumber }
          ?: PharmacyStock(
            hospitalId = indent.hospitalId,
            drugId = drugId,
            drugCode = stock.drugCode,
            drugName = stock.drugName,
            batchNumber = stock.batchNumber,
            expiryDate = stock.expiryDate,
            quantityOnHand = 0,
            reorderLevel = stock.reorderLevel,
            unitPrice = stock.unitPrice,
            location = ward,
            schedule = stock.schedule,
            ward = ward,
            binCode = bin,
            barcode = null,
            vendorId = stock.vendorId,
            consignment = stock.consignment,
            gstRate = stock.gstRate,
            hsnCode = stock.hsnCode,
          ).also { it.createdBy = principal.userId }
      wardStock.quantityOnHand += qty
      val savedWard = pharmacyStockRepository.saveAndFlush(wardStock)
      recordLedger(savedWard, "TRANSFER_IN", qty, "indent", indent.id, "Ward sub-store $ward/$bin", principal.userId)
    }
    indent.quantityIssued += qty
    indent.status = if (indent.quantityIssued >= indent.quantityRequested) "issued" else "partially_issued"
    indent.issuedBy = principal.userId
    indent.issuedAt = Instant.now()
    return IndentView.from(indentRepository.save(indent))
  }

  @Transactional
  fun returnIndent(
    id: UUID,
    dto: IndentReturnRequestDto,
    hospitalId: UUID?,
    principal: SquamedPrincipal,
  ): IndentView {
    val indent = indentRepository.findById(id).orElseThrow { IllegalArgumentException("INDENT_NOT_FOUND") }
    requireSameHospital(hospitalId, indent.hospitalId)
    if (indent.status !in setOf("issued", "partially_issued", "partially_returned")) {
      throw IllegalArgumentException("INDENT_NOT_RETURNABLE")
    }
    val returnable = indent.quantityIssued - indent.quantityReturned
    if (dto.quantity <= 0) throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
    if (dto.quantity > returnable) throw IllegalArgumentException("INDENT_RETURN_EXCEEDS_ISSUED")
    val drugId = indent.drugId ?: throw IllegalArgumentException("INDENT_DRUG_REQUIRED")
    val ward = indent.ward?.trim()?.ifEmpty { null }
    if (ward != null) {
      val bin = indent.binCode?.trim()?.ifEmpty { null }
      val wardStock =
        pharmacyStockRepository
          .findByDrugId(drugId)
          .filter { it.hospitalId == indent.hospitalId && it.ward == ward && (bin == null || it.binCode == bin) && it.quantityOnHand >= dto.quantity }
          .firstOrNull()
      if (wardStock != null) {
        wardStock.quantityOnHand -= dto.quantity
        val savedWard = pharmacyStockRepository.saveAndFlush(wardStock)
        recordLedger(savedWard, "TRANSFER_OUT", -dto.quantity, "indent", indent.id, "Ward return $ward", principal.userId)
      }
    }
    val stock =
      if (dto.stockId != null) {
        val s = pharmacyStockRepository.findById(dto.stockId).orElseThrow { IllegalArgumentException("STOCK_NOT_FOUND") }
        requireSameHospital(hospitalId, s.hospitalId)
        if (s.drugId != drugId) throw IllegalArgumentException("STOCK_DRUG_MISMATCH")
        s
      } else {
        pharmacyStockRepository.findByDrugId(drugId).firstOrNull { it.hospitalId == indent.hospitalId && it.ward == null }
          ?: PharmacyStock(hospitalId = indent.hospitalId, drugId = drugId, drugName = indent.drugName)
      }
    stock.quantityOnHand += dto.quantity
    val savedStock = pharmacyStockRepository.saveAndFlush(stock)
    recordLedger(savedStock, "RETURN", dto.quantity, "indent", indent.id, dto.reason, principal.userId)
    indent.quantityReturned += dto.quantity
    indent.status = if (indent.quantityReturned >= indent.quantityIssued) "returned" else "partially_returned"
    indent.returnedAt = Instant.now()
    return IndentView.from(indentRepository.save(indent))
  }

  @Transactional
  fun receiveIndent(
    id: UUID,
    dto: IndentReceiveRequestDto,
    hospitalId: UUID?,
    principal: SquamedPrincipal,
  ): IndentView {
    val indent = indentRepository.findById(id).orElseThrow { IllegalArgumentException("INDENT_NOT_FOUND") }
    requireSameHospital(hospitalId, indent.hospitalId) // 00.04 tenant sweep (D8)
    if (indent.status != "requested") {
      throw IllegalArgumentException("INDENT_NOT_RECEIVABLE")
    }
    if (dto.quantityReceived <= 0) {
      throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
    }
    var stock =
      indent.drugId?.let { drugId ->
        pharmacyStockRepository.findByDrugId(drugId).firstOrNull { it.hospitalId == indent.hospitalId }
      }
    if (stock == null) {
      stock = PharmacyStock(hospitalId = indent.hospitalId, drugId = indent.drugId, drugName = indent.drugName)
    }
    stock.quantityOnHand += dto.quantityReceived
    val saved = pharmacyStockRepository.saveAndFlush(stock)
    recordLedger(saved, "INTAKE", dto.quantityReceived, "indent", indent.id, indent.note, principal.userId)
    indent.quantityReceived = dto.quantityReceived
    indent.status = "received"
    indent.receivedAt = Instant.now()
    return IndentView.from(indentRepository.save(indent))
  }

  // 02.06 stock ledger: append-only movement history, trigger-enforced balance.
  @Transactional(readOnly = true)
  fun listLedger(
    stockId: UUID?,
    hospitalId: UUID?,
    actorId: UUID? = null,
  ): List<StockLedgerView> {
    val allowed = actorId?.let { departmentScopeService.allowedScopedLocations(it) }
    val rows =
      if (stockId != null) {
        stockLedgerRepository.findByStockIdOrderByOccurredAtDesc(stockId)
      } else {
        stockLedgerRepository.findAllForHospital(hospitalId)
      }
    if (allowed == null) return rows.map { StockLedgerView.from(it) }
    val stockLocations =
      pharmacyStockRepository.findAllForHospital(hospitalId).associate { it.id to stockLocation(it) }
    return rows
      .filter { row ->
        val location = row.stockId?.let { stockLocations[it] }
        location == null || location in allowed
      }.map { StockLedgerView.from(it) }
  }

  // 02.06 wastage: shrink stock with a reason; lands in the ledger as WASTAGE.
  @Transactional
  fun recordWastage(
    stockId: UUID,
    dto: WastageRequestDto,
    hospitalId: UUID?,
    principal: SquamedPrincipal,
  ): PharmacyStockView {
    val stock =
      pharmacyStockRepository
        .findById(stockId)
        .orElseThrow { IllegalArgumentException("STOCK_NOT_FOUND") }
    requireSameHospital(hospitalId, stock.hospitalId) // 00.04 tenant sweep (D8)
    departmentScopeService.requireScopedLocationAccess(principal.userId, stockLocation(stock))
    if (dto.quantity <= 0) {
      throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
    }
    if (stock.quantityOnHand < dto.quantity) {
      throw IllegalArgumentException("INSUFFICIENT_STOCK")
    }
    stock.quantityOnHand -= dto.quantity
    val saved = pharmacyStockRepository.saveAndFlush(stock)
    recordLedger(saved, "WASTAGE", -dto.quantity, "stock", stockId, dto.reason, principal.userId)
    return PharmacyStockView.from(saved)
  }

  // 02.06 min-level alerts: active stock at or below reorder level, evaluated on read.
  @Transactional(readOnly = true)
  fun listAlerts(
    hospitalId: UUID?,
    actorId: UUID? = null,
  ): List<PharmacyStockView> {
    val allowed = actorId?.let { departmentScopeService.allowedScopedLocations(it) }
    return pharmacyStockRepository
      .findAllForHospital(hospitalId)
      .filter { it.isActive && it.quantityOnHand <= it.reorderLevel }
      .filter { stock -> allowed == null || stockLocation(stock)?.let { it in allowed } ?: true }
      .sortedBy { it.drugName }
      .map { PharmacyStockView.from(it) }
  }

  @Transactional(readOnly = true)
  fun expiryAlerts(
    hospitalId: UUID?,
    days: Long = 30,
    actorId: UUID? = null,
  ): ExpiryAlertsView {
    val window = days.coerceIn(1, 365)
    val today = LocalDate.now()
    val cutoff = today.plusDays(window)
    val allowed = actorId?.let { departmentScopeService.allowedScopedLocations(it) }
    val active =
      pharmacyStockRepository
        .findAllForHospital(hospitalId)
        .filter { it.isActive && it.expiryDate != null }
        .filter { stock -> allowed == null || stockLocation(stock)?.let { it in allowed } ?: true }
    val expired = active.filter { it.expiryDate!!.isBefore(today) }.sortedBy { it.expiryDate }.map { PharmacyStockView.from(it) }
    val nearExpiry =
      active
        .filter { !it.expiryDate!!.isBefore(today) && !it.expiryDate!!.isAfter(cutoff) }
        .sortedBy { it.expiryDate }
        .map { PharmacyStockView.from(it) }
    return ExpiryAlertsView(windowDays = window, expired = expired, nearExpiry = nearExpiry)
  }

  @Transactional
  fun adjustStock(
    stockId: UUID,
    dto: StockAdjustRequestDto,
    hospitalId: UUID?,
    principal: SquamedPrincipal,
  ): PharmacyStockView {
    val stock = pharmacyStockRepository.findById(stockId).orElseThrow { IllegalArgumentException("STOCK_NOT_FOUND") }
    requireSameHospital(hospitalId, stock.hospitalId)
    departmentScopeService.requireScopedLocationAccess(principal.userId, stockLocation(stock))
    if (dto.quantityDelta == 0) throw IllegalArgumentException("ADJUSTMENT_NONZERO_REQUIRED")
    if (dto.reason.isBlank()) throw IllegalArgumentException("ADJUSTMENT_REASON_REQUIRED")
    if (dto.quantityDelta < 0 && stock.quantityOnHand < -dto.quantityDelta) {
      throw IllegalArgumentException("INSUFFICIENT_STOCK")
    }
    stock.quantityOnHand += dto.quantityDelta
    val saved = pharmacyStockRepository.saveAndFlush(stock)
    recordLedger(saved, "ADJUST", dto.quantityDelta, "stock", stockId, dto.reason.trim(), principal.userId)
    return PharmacyStockView.from(saved)
  }

  // 02.06 controlled register: CS-04 pharmacist leg (second authorized user recorded per dispense).
  @Transactional(readOnly = true)
  fun listControlledRegister(hospitalId: UUID?): List<ControlledRegisterView> =
    controlledRegisterRepository.findAllForHospital(hospitalId).map { ControlledRegisterView.from(it) }

  @Transactional(readOnly = true)
  fun listAuthorizers(): List<AuthorizerView> =
    userAccountRepository
      .findByStatus(UserStatus.ACTIVE)
      .mapNotNull { user ->
        val profile = userProfileRepository.findByUserId(user.id!!).orElse(null)
        AuthorizerView(
          id = user.id!!,
          displayName = profile?.effectiveDisplayName ?: user.email,
          email = user.email,
        )
      }.sortedBy { it.displayName }

  /** Statutory Schedule H / H1 / X dispensing register derived from dispensations and batch schedule snapshots. */
  @Transactional(readOnly = true)
  fun dispensingRegister(
    hospitalId: UUID?,
    schedule: String? = null,
  ): List<DispensingRegisterRow> {
    val stockScheduleById = pharmacyStockRepository.findAllForHospital(hospitalId).associate { it.id to it.schedule.uppercase() }
    val filter = schedule?.trim()?.uppercase()?.takeIf { it.isNotEmpty() && it != "ALL" }
    return dispensationRepository
      .findAllForHospital(hospitalId)
      .filter { it.status != "cancelled" }
      .mapNotNull { d ->
        val resolved =
          d.schedule?.uppercase()
            ?: d.stockId?.let { stockScheduleById[it] }
            ?: "OTC"
        if (filter != null && resolved != filter) return@mapNotNull null
        if (filter == null && resolved !in setOf("H", "H1", "X")) return@mapNotNull null
        DispensingRegisterRow(
          dispensationId = d.id,
          prescriptionId = d.prescriptionId,
          patientId = d.patientId,
          drugId = d.drugId,
          drugName = d.drugName,
          schedule = resolved,
          batchNumber = d.batchNumber,
          quantity = d.quantity,
          returnedQuantity = d.returnedQuantity,
          status = d.status,
          dispensedAt = d.dispensedAt,
          dispensedBy = d.dispensedBy,
          verifiedAt = d.verifiedAt,
          notes = d.notes,
        )
      }.sortedByDescending { it.dispensedAt ?: Instant.EPOCH }
  }

  // 02.08 reorder proposals: min-level rows become PROPOSED drafts; an open proposal per stock is not
  // duplicated (a partial unique index backs this up). Quantity tops the batch back up to twice its
  // reorder level, never below one reorder level. Writes require a hospital-scoped caller.
  @Transactional
  fun generateReorderProposals(
    hospitalId: UUID?,
    principal: SquamedPrincipal,
  ): List<ReorderProposalView> {
    val hid = hospitalId ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")
    val created = mutableListOf<ReorderProposal>()
    pharmacyStockRepository
      .findAllForHospital(hid)
      .filter { it.isActive && it.quantityOnHand <= it.reorderLevel }
      .forEach { stock ->
        if (reorderProposalRepository.findByStockIdAndStatus(stock.id!!, "PROPOSED").isEmpty()) {
          val topUp = maxOf(stock.reorderLevel * 2 - stock.quantityOnHand, stock.reorderLevel)
          created +=
            reorderProposalRepository.save(
              ReorderProposal(
                hospitalId = stock.hospitalId,
                drugId = stock.drugId,
                drugName = stock.drugName,
                stockId = stock.id,
                requestedQuantity = topUp,
                proposedBy = principal.userId,
              ),
            )
        }
      }
    return created.map { ReorderProposalView.from(it) }
  }

  @Transactional(readOnly = true)
  fun listReorderProposals(
    hospitalId: UUID?,
    status: String?,
  ): List<ReorderProposalView> = reorderProposalRepository.findAllForHospital(hospitalId, status).map { ReorderProposalView.from(it) }

  // Human approval is the PO draft: nothing is ordered automatically (procurement is chunk 6).
  @Transactional
  fun approveReorderProposal(
    id: UUID,
    dto: ReorderApproveDto,
    principal: SquamedPrincipal,
  ): ReorderProposalView {
    val proposal = reorderProposalRepository.findById(id).orElseThrow { IllegalArgumentException("REORDER_PROPOSAL_NOT_FOUND") }
    if (proposal.status != "PROPOSED") throw IllegalArgumentException("REORDER_PROPOSAL_ALREADY_DECIDED")
    if (dto.quantity != null) {
      if (dto.quantity <= 0) throw IllegalArgumentException("REORDER_QUANTITY_INVALID")
      proposal.requestedQuantity = dto.quantity
    }
    proposal.status = "APPROVED"
    proposal.note = dto.note
    proposal.decidedBy = principal.userId
    proposal.decidedAt = Instant.now()
    return ReorderProposalView.from(reorderProposalRepository.save(proposal))
  }

  @Transactional
  fun rejectReorderProposal(
    id: UUID,
    dto: ReorderRejectDto,
    principal: SquamedPrincipal,
  ): ReorderProposalView {
    val proposal = reorderProposalRepository.findById(id).orElseThrow { IllegalArgumentException("REORDER_PROPOSAL_NOT_FOUND") }
    if (proposal.status != "PROPOSED") throw IllegalArgumentException("REORDER_PROPOSAL_ALREADY_DECIDED")
    if (dto.note.isBlank()) throw IllegalArgumentException("REORDER_REJECTION_REASON_REQUIRED")
    proposal.status = "REJECTED"
    proposal.note = dto.note.trim()
    proposal.decidedBy = principal.userId
    proposal.decidedAt = Instant.now()
    return ReorderProposalView.from(reorderProposalRepository.save(proposal))
  }
}
