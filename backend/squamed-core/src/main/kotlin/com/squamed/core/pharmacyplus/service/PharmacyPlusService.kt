package com.squamed.core.pharmacyplus.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.pharmacyplus.api.PharmacyPlusCompoundingOrderDto
import com.squamed.core.pharmacyplus.api.PharmacyPlusCompoundingOrderRequest
import com.squamed.core.pharmacyplus.api.PharmacyPlusCompoundingStatusRequest
import com.squamed.core.pharmacyplus.api.PharmacyPlusInteractionDto
import com.squamed.core.pharmacyplus.api.PharmacyPlusInteractionRequest
import com.squamed.core.pharmacyplus.api.PharmacyPlusInteractionStatusRequest
import com.squamed.core.pharmacyplus.api.PharmacyPlusMedRecDto
import com.squamed.core.pharmacyplus.api.PharmacyPlusMedRecRequest
import com.squamed.core.pharmacyplus.api.PharmacyPlusMedRecStatusRequest
import com.squamed.core.pharmacyplus.api.PharmacyPlusNdpsDto
import com.squamed.core.pharmacyplus.api.PharmacyPlusNdpsRequest
import com.squamed.core.pharmacyplus.api.PharmacyPlusNdpsStatusRequest
import com.squamed.core.pharmacyplus.api.PharmacyPlusReturnDto
import com.squamed.core.pharmacyplus.api.PharmacyPlusReturnRequest
import com.squamed.core.pharmacyplus.api.PharmacyPlusReturnStatusRequest
import com.squamed.core.pharmacyplus.api.PharmacyPlusScheduleHDto
import com.squamed.core.pharmacyplus.api.PharmacyPlusScheduleHRequest
import com.squamed.core.pharmacyplus.api.PharmacyPlusScheduleHStatusRequest
import com.squamed.core.pharmacyplus.api.PharmacyPlusUnitDoseDto
import com.squamed.core.pharmacyplus.api.PharmacyPlusUnitDoseRequest
import com.squamed.core.pharmacyplus.api.PharmacyPlusUnitDoseStatusRequest
import com.squamed.core.pharmacyplus.domain.PharmacyPlusClinicalMedRec
import com.squamed.core.pharmacyplus.domain.PharmacyPlusCompoundingOrder
import com.squamed.core.pharmacyplus.domain.PharmacyPlusDrugInteractionCheck
import com.squamed.core.pharmacyplus.domain.PharmacyPlusNdpsRegister
import com.squamed.core.pharmacyplus.domain.PharmacyPlusReturn
import com.squamed.core.pharmacyplus.domain.PharmacyPlusScheduleHRegister
import com.squamed.core.pharmacyplus.domain.PharmacyPlusUnitDoseCart
import com.squamed.core.pharmacyplus.repository.PharmacyPlusClinicalMedRecRepository
import com.squamed.core.pharmacyplus.repository.PharmacyPlusCompoundingOrderRepository
import com.squamed.core.pharmacyplus.repository.PharmacyPlusDrugInteractionCheckRepository
import com.squamed.core.pharmacyplus.repository.PharmacyPlusNdpsRegisterRepository
import com.squamed.core.pharmacyplus.repository.PharmacyPlusReturnRepository
import com.squamed.core.pharmacyplus.repository.PharmacyPlusScheduleHRegisterRepository
import com.squamed.core.pharmacyplus.repository.PharmacyPlusUnitDoseCartRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class PharmacyPlusService(
  private val compoundingRepository: PharmacyPlusCompoundingOrderRepository,
  private val unitDoseRepository: PharmacyPlusUnitDoseCartRepository,
  private val ndpsRepository: PharmacyPlusNdpsRegisterRepository,
  private val scheduleHRepository: PharmacyPlusScheduleHRegisterRepository,
  private val medRecRepository: PharmacyPlusClinicalMedRecRepository,
  private val interactionRepository: PharmacyPlusDrugInteractionCheckRepository,
  private val returnRepository: PharmacyPlusReturnRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val COMPOUNDING_TYPES = setOf("IV", "CHEMO", "TPN")
    val COMPOUNDING_STATUSES = setOf("ORDERED", "PREPARED", "CHECKED", "DISPENSED", "CANCELLED")
    val UNIT_DOSE_STATUSES = setOf("PENDING", "FILLED", "VERIFIED", "DISPENSED")
    val NDPS_TRANSACTION_TYPES = setOf("RECEIPT", "ISSUE", "DESTRUCTION", "BALANCE")
    val NDPS_STATUSES = setOf("RECORDED", "VERIFIED")
    val SCHEDULE_H_CLASSES = setOf("H", "H1", "X")
    val SCHEDULE_H_STATUSES = setOf("DISPENSED", "CANCELLED")
    val MED_REC_STATUSES = setOf("PENDING", "REVIEWED", "COMPLETED")
    val INTERACTION_SEVERITIES = setOf("MINOR", "MODERATE", "MAJOR", "CONTRAINDICATED")
    val INTERACTION_STATUSES = setOf("FLAGGED", "OVERRIDDEN", "RESOLVED")
    val RETURN_STATUSES = setOf("REQUESTED", "APPROVED", "REJECTED", "CREDITED")
  }

  // --- Compounding ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun compoundingOrders(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PharmacyPlusCompoundingOrderDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in COMPOUNDING_STATUSES) { "PHARMACYPLUS_COMPOUNDING_STATUS_INVALID" }
    return compoundingRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PharmacyPlusCompoundingOrderDto.from(it) }
  }

  @Transactional
  fun createCompoundingOrder(
    hospitalId: UUID,
    req: PharmacyPlusCompoundingOrderRequest,
  ): PharmacyPlusCompoundingOrderDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PHARMACYPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val orderType =
      req.orderType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(orderType in COMPOUNDING_TYPES) { "PHARMACYPLUS_COMPOUNDING_TYPE_INVALID" }
    val formula = req.formula?.trim().orEmpty()
    require(formula.isNotEmpty()) { "PHARMACYPLUS_COMPOUNDING_FORMULA_REQUIRED" }
    val saved =
      compoundingRepository.save(
        PharmacyPlusCompoundingOrder(
          hospitalId = hospitalId,
          patientId = patientId,
          orderType = orderType,
          formula = formula,
          dose =
            req.dose
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          expiryAt = req.expiryAt,
        ),
      )
    return PharmacyPlusCompoundingOrderDto.from(saved)
  }

  @Transactional
  fun updateCompoundingStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyPlusCompoundingStatusRequest,
  ): PharmacyPlusCompoundingOrderDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in COMPOUNDING_STATUSES) { "PHARMACYPLUS_COMPOUNDING_STATUS_INVALID" }
    val order =
      compoundingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PHARMACYPLUS_COMPOUNDING_NOT_FOUND")
    val wasChecked = order.status == "CHECKED"
    order.status = status
    req.preparedBy?.let { order.preparedBy = it }
    req.checkedBy?.let { order.checkedBy = it }
    req.expiryAt?.let { order.expiryAt = it }
    if ((status == "PREPARED" || status == "CHECKED" || status == "DISPENSED") && order.preparedAt == null) {
      order.preparedAt = Instant.now()
    }
    val saved = compoundingRepository.save(order)
    if (status == "CHECKED" && !wasChecked) {
      publish(
        eventType = "pharmacyplus.compounding_checked",
        entityType = "compounding_order",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "compoundingOrderId" to saved.id,
            "patientId" to saved.patientId,
            "orderType" to saved.orderType,
            "checkedBy" to saved.checkedBy,
            "status" to saved.status,
            "location" to "PHARMACY_PLUS",
          ),
      )
    }
    return PharmacyPlusCompoundingOrderDto.from(saved)
  }

  // --- Unit-dose -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun unitDoseCarts(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PharmacyPlusUnitDoseDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in UNIT_DOSE_STATUSES) { "PHARMACYPLUS_UNIT_DOSE_STATUS_INVALID" }
    return unitDoseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PharmacyPlusUnitDoseDto.from(it) }
  }

  @Transactional
  fun createUnitDose(
    hospitalId: UUID,
    req: PharmacyPlusUnitDoseRequest,
  ): PharmacyPlusUnitDoseDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PHARMACYPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val ward = req.ward?.trim().orEmpty()
    require(ward.isNotEmpty() && ward.length <= 120) { "PHARMACYPLUS_UNIT_DOSE_WARD_INVALID" }
    val drugName = req.drugName?.trim().orEmpty()
    require(drugName.isNotEmpty() && drugName.length <= 200) { "PHARMACYPLUS_UNIT_DOSE_DRUG_INVALID" }
    val dose = req.dose?.trim().orEmpty()
    require(dose.isNotEmpty() && dose.length <= 120) { "PHARMACYPLUS_UNIT_DOSE_DOSE_INVALID" }
    val saved =
      unitDoseRepository.save(
        PharmacyPlusUnitDoseCart(
          hospitalId = hospitalId,
          ward = ward,
          patientId = patientId,
          drugName = drugName,
          dose = dose,
          frequency =
            req.frequency
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
        ),
      )
    return PharmacyPlusUnitDoseDto.from(saved)
  }

  @Transactional
  fun updateUnitDoseStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyPlusUnitDoseStatusRequest,
  ): PharmacyPlusUnitDoseDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in UNIT_DOSE_STATUSES) { "PHARMACYPLUS_UNIT_DOSE_STATUS_INVALID" }
    val cart =
      unitDoseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PHARMACYPLUS_UNIT_DOSE_NOT_FOUND")
    cart.status = status
    req.filledBy?.let { cart.filledBy = it }
    req.verifiedBy?.let { cart.verifiedBy = it }
    if ((status == "FILLED" || status == "VERIFIED" || status == "DISPENSED") && cart.filledAt == null) {
      cart.filledAt = Instant.now()
    }
    return PharmacyPlusUnitDoseDto.from(unitDoseRepository.save(cart))
  }

  // --- NDPS register -------------------------------------------------------
  @Transactional(readOnly = true)
  fun ndpsEntries(
    hospitalId: UUID,
    status: String?,
  ): List<PharmacyPlusNdpsDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in NDPS_STATUSES) { "PHARMACYPLUS_NDPS_STATUS_INVALID" }
    return ndpsRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { PharmacyPlusNdpsDto.from(it) }
  }

  @Transactional
  fun createNdpsEntry(
    hospitalId: UUID,
    req: PharmacyPlusNdpsRequest,
  ): PharmacyPlusNdpsDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val drugName = req.drugName?.trim().orEmpty()
    require(drugName.isNotEmpty() && drugName.length <= 200) { "PHARMACYPLUS_NDPS_DRUG_INVALID" }
    val quantity = req.quantity ?: throw IllegalArgumentException("PHARMACYPLUS_NDPS_QUANTITY_REQUIRED")
    require(quantity >= BigDecimal.ZERO) { "PHARMACYPLUS_NDPS_QUANTITY_INVALID" }
    val transactionType =
      req.transactionType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(transactionType in NDPS_TRANSACTION_TYPES) { "PHARMACYPLUS_NDPS_TRANSACTION_TYPE_INVALID" }
    val saved =
      ndpsRepository.save(
        PharmacyPlusNdpsRegister(
          hospitalId = hospitalId,
          drugName = drugName,
          batchNo =
            req.batchNo
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          quantity = quantity,
          transactionType = transactionType,
          patientId = req.patientId,
          witnessId = req.witnessId,
          recordedBy = req.recordedBy,
          recordedAt = Instant.now(),
          status = "RECORDED",
        ),
      )
    publish(
      eventType = "pharmacyplus.ndps_recorded",
      entityType = "ndps_register",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "ndpsEntryId" to saved.id,
          "drugName" to saved.drugName,
          "transactionType" to saved.transactionType,
          "quantity" to saved.quantity,
          "witnessId" to saved.witnessId,
          "status" to saved.status,
          "location" to "PHARMACY_PLUS",
        ),
    )
    return PharmacyPlusNdpsDto.from(saved)
  }

  @Transactional
  fun updateNdpsStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyPlusNdpsStatusRequest,
  ): PharmacyPlusNdpsDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in NDPS_STATUSES) { "PHARMACYPLUS_NDPS_STATUS_INVALID" }
    val entry =
      ndpsRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PHARMACYPLUS_NDPS_NOT_FOUND")
    req.witnessId?.let { entry.witnessId = it }
    if (status == "VERIFIED") {
      require(entry.witnessId != null) { "PHARMACYPLUS_WITNESS_REQUIRED" }
    }
    entry.status = status
    return PharmacyPlusNdpsDto.from(ndpsRepository.save(entry))
  }

  // --- Schedule H register -------------------------------------------------
  @Transactional(readOnly = true)
  fun scheduleHEntries(
    hospitalId: UUID,
    scheduleClass: String?,
  ): List<PharmacyPlusScheduleHDto> {
    val sc = scheduleClass?.trim()?.uppercase()?.ifEmpty { null }
    if (sc != null) require(sc in SCHEDULE_H_CLASSES) { "PHARMACYPLUS_SCHEDULE_CLASS_INVALID" }
    return scheduleHRepository
      .findByHospitalIdOrderByDispensedAtDesc(hospitalId)
      .filter { sc == null || it.scheduleClass == sc }
      .map { PharmacyPlusScheduleHDto.from(it) }
  }

  @Transactional
  fun createScheduleHEntry(
    hospitalId: UUID,
    req: PharmacyPlusScheduleHRequest,
  ): PharmacyPlusScheduleHDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val drugName = req.drugName?.trim().orEmpty()
    require(drugName.isNotEmpty() && drugName.length <= 200) { "PHARMACYPLUS_SCHEDULE_H_DRUG_INVALID" }
    val scheduleClass =
      req.scheduleClass
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(scheduleClass in SCHEDULE_H_CLASSES) { "PHARMACYPLUS_SCHEDULE_CLASS_INVALID" }
    val quantity = req.quantity ?: throw IllegalArgumentException("PHARMACYPLUS_SCHEDULE_H_QUANTITY_REQUIRED")
    require(quantity >= BigDecimal.ZERO) { "PHARMACYPLUS_SCHEDULE_H_QUANTITY_INVALID" }
    val saved =
      scheduleHRepository.save(
        PharmacyPlusScheduleHRegister(
          hospitalId = hospitalId,
          drugName = drugName,
          scheduleClass = scheduleClass,
          patientId = req.patientId,
          prescriberName =
            req.prescriberName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          quantity = quantity,
          dispensedBy = req.dispensedBy,
          dispensedAt = Instant.now(),
          status = "DISPENSED",
        ),
      )
    return PharmacyPlusScheduleHDto.from(saved)
  }

  @Transactional
  fun updateScheduleHStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyPlusScheduleHStatusRequest,
  ): PharmacyPlusScheduleHDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in SCHEDULE_H_STATUSES) { "PHARMACYPLUS_SCHEDULE_H_STATUS_INVALID" }
    val entry =
      scheduleHRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PHARMACYPLUS_SCHEDULE_H_NOT_FOUND")
    entry.status = status
    return PharmacyPlusScheduleHDto.from(scheduleHRepository.save(entry))
  }

  // --- Medication reconciliation -------------------------------------------
  @Transactional(readOnly = true)
  fun medRecs(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PharmacyPlusMedRecDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MED_REC_STATUSES) { "PHARMACYPLUS_MED_REC_STATUS_INVALID" }
    return medRecRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PharmacyPlusMedRecDto.from(it) }
  }

  @Transactional
  fun createMedRec(
    hospitalId: UUID,
    req: PharmacyPlusMedRecRequest,
  ): PharmacyPlusMedRecDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PHARMACYPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val saved =
      medRecRepository.save(
        PharmacyPlusClinicalMedRec(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = req.encounterId,
          medicationList = req.medicationList?.trim()?.ifEmpty { null },
          discrepancies = req.discrepancies?.trim()?.ifEmpty { null },
          recommendations = req.recommendations?.trim()?.ifEmpty { null },
        ),
      )
    return PharmacyPlusMedRecDto.from(saved)
  }

  @Transactional
  fun updateMedRecStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyPlusMedRecStatusRequest,
  ): PharmacyPlusMedRecDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in MED_REC_STATUSES) { "PHARMACYPLUS_MED_REC_STATUS_INVALID" }
    val medRec =
      medRecRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PHARMACYPLUS_MED_REC_NOT_FOUND")
    medRec.status = status
    req.reviewedBy?.let { medRec.reviewedBy = it }
    req.recommendations?.let { medRec.recommendations = it.trim().ifEmpty { null } }
    if ((status == "REVIEWED" || status == "COMPLETED") && medRec.reviewedAt == null) {
      medRec.reviewedAt = Instant.now()
    }
    return PharmacyPlusMedRecDto.from(medRecRepository.save(medRec))
  }

  // --- Drug interactions ---------------------------------------------------
  @Transactional(readOnly = true)
  fun interactions(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PharmacyPlusInteractionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in INTERACTION_STATUSES) { "PHARMACYPLUS_INTERACTION_STATUS_INVALID" }
    return interactionRepository
      .findByHospitalIdOrderByCheckedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PharmacyPlusInteractionDto.from(it) }
  }

  @Transactional
  fun createInteraction(
    hospitalId: UUID,
    req: PharmacyPlusInteractionRequest,
  ): PharmacyPlusInteractionDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PHARMACYPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val drugA = req.drugA?.trim().orEmpty()
    require(drugA.isNotEmpty() && drugA.length <= 200) { "PHARMACYPLUS_INTERACTION_DRUG_INVALID" }
    val drugB = req.drugB?.trim().orEmpty()
    require(drugB.isNotEmpty() && drugB.length <= 200) { "PHARMACYPLUS_INTERACTION_DRUG_INVALID" }
    val severity =
      req.severity
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(severity in INTERACTION_SEVERITIES) { "PHARMACYPLUS_INTERACTION_SEVERITY_INVALID" }
    val saved =
      interactionRepository.save(
        PharmacyPlusDrugInteractionCheck(
          hospitalId = hospitalId,
          patientId = patientId,
          drugA = drugA,
          drugB = drugB,
          severity = severity,
          recommendation = req.recommendation?.trim()?.ifEmpty { null },
          status = "FLAGGED",
          checkedAt = Instant.now(),
        ),
      )
    return PharmacyPlusInteractionDto.from(saved)
  }

  @Transactional
  fun updateInteractionStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyPlusInteractionStatusRequest,
  ): PharmacyPlusInteractionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in INTERACTION_STATUSES) { "PHARMACYPLUS_INTERACTION_STATUS_INVALID" }
    val check =
      interactionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PHARMACYPLUS_INTERACTION_NOT_FOUND")
    req.recommendation?.let { check.recommendation = it.trim().ifEmpty { null } }
    if (status == "OVERRIDDEN") {
      val reason = req.overrideReason?.trim()?.ifEmpty { null } ?: check.overrideReason
      require(reason != null) { "PHARMACYPLUS_OVERRIDE_REASON_REQUIRED" }
      check.overrideReason = reason
    }
    val wasOverridden = check.status == "OVERRIDDEN"
    check.status = status
    val saved = interactionRepository.save(check)
    if (status == "OVERRIDDEN" && !wasOverridden) {
      publish(
        eventType = "pharmacyplus.interaction_overridden",
        entityType = "drug_interaction_check",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "interactionId" to saved.id,
            "patientId" to saved.patientId,
            "drugA" to saved.drugA,
            "drugB" to saved.drugB,
            "severity" to saved.severity,
            "overrideReason" to saved.overrideReason,
            "status" to saved.status,
            "location" to "PHARMACY_PLUS",
          ),
      )
    }
    return PharmacyPlusInteractionDto.from(saved)
  }

  // --- Returns -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun returns(
    hospitalId: UUID,
    status: String?,
  ): List<PharmacyPlusReturnDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RETURN_STATUSES) { "PHARMACYPLUS_RETURN_STATUS_INVALID" }
    return returnRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { PharmacyPlusReturnDto.from(it) }
  }

  @Transactional
  fun createReturn(
    hospitalId: UUID,
    req: PharmacyPlusReturnRequest,
  ): PharmacyPlusReturnDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val drugName = req.drugName?.trim().orEmpty()
    require(drugName.isNotEmpty() && drugName.length <= 200) { "PHARMACYPLUS_RETURN_DRUG_INVALID" }
    val quantity = req.quantity ?: throw IllegalArgumentException("PHARMACYPLUS_RETURN_QUANTITY_REQUIRED")
    require(quantity >= BigDecimal.ZERO) { "PHARMACYPLUS_RETURN_QUANTITY_INVALID" }
    val saved =
      returnRepository.save(
        PharmacyPlusReturn(
          hospitalId = hospitalId,
          patientId = req.patientId,
          drugName = drugName,
          quantity = quantity,
          reason = req.reason?.trim()?.ifEmpty { null },
          status = "REQUESTED",
        ),
      )
    return PharmacyPlusReturnDto.from(saved)
  }

  @Transactional
  fun updateReturnStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyPlusReturnStatusRequest,
  ): PharmacyPlusReturnDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RETURN_STATUSES) { "PHARMACYPLUS_RETURN_STATUS_INVALID" }
    val ret =
      returnRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PHARMACYPLUS_RETURN_NOT_FOUND")
    val wasCredited = ret.status == "CREDITED"
    ret.status = status
    req.approvedBy?.let { ret.approvedBy = it }
    if ((status == "APPROVED" || status == "REJECTED" || status == "CREDITED") && ret.approvedAt == null) {
      ret.approvedAt = Instant.now()
    }
    val saved = returnRepository.save(ret)
    if (status == "CREDITED" && !wasCredited) {
      publish(
        eventType = "pharmacyplus.return_credited",
        entityType = "pharmacy_return",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "returnId" to saved.id,
            "patientId" to saved.patientId,
            "drugName" to saved.drugName,
            "quantity" to saved.quantity,
            "status" to saved.status,
            "location" to "PHARMACY_PLUS",
          ),
      )
    }
    return PharmacyPlusReturnDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val compounding = compoundingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val unitDose = unitDoseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val ndps = ndpsRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val scheduleH = scheduleHRepository.findByHospitalIdOrderByDispensedAtDesc(hospitalId)
    val medRecs = medRecRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val interactions = interactionRepository.findByHospitalIdOrderByCheckedAtDesc(hospitalId)
    val returns = returnRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "pendingCompounding" to compounding.count { it.status == "ORDERED" || it.status == "PREPARED" },
      "pendingUnitDose" to unitDose.count { it.status == "PENDING" || it.status == "FILLED" },
      "unverifiedNdps" to ndps.count { it.status == "RECORDED" },
      "scheduleHDispensed" to scheduleH.count { it.status == "DISPENSED" },
      "pendingMedRec" to medRecs.count { it.status == "PENDING" },
      "flaggedInteractions" to interactions.count { it.status == "FLAGGED" },
      "openReturns" to returns.count { it.status == "REQUESTED" || it.status == "APPROVED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("PHARMACYPLUS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "PHARMACYPLUS_PATIENT_NOT_FOUND" }
    return patient
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "pharmacyplus",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
