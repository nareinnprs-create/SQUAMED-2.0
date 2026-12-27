package com.squamed.core.otflow.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.otflow.api.OtFlowBoardCaseDto
import com.squamed.core.otflow.api.OtFlowBoardCaseRequest
import com.squamed.core.otflow.api.OtFlowBoardStatusRequest
import com.squamed.core.otflow.api.OtFlowImplantDto
import com.squamed.core.otflow.api.OtFlowImplantRequest
import com.squamed.core.otflow.api.OtFlowImplantStatusRequest
import com.squamed.core.otflow.api.OtFlowPacItemDto
import com.squamed.core.otflow.api.OtFlowPacRequest
import com.squamed.core.otflow.api.OtFlowPacStatusRequest
import com.squamed.core.otflow.api.OtFlowRecoveryDto
import com.squamed.core.otflow.api.OtFlowRecoveryRequest
import com.squamed.core.otflow.api.OtFlowRecoveryStatusRequest
import com.squamed.core.otflow.api.OtFlowUtilizationDto
import com.squamed.core.otflow.api.OtFlowUtilizationRequest
import com.squamed.core.otflow.api.OtFlowWhoRequest
import com.squamed.core.otflow.api.OtFlowWhoSignoffDto
import com.squamed.core.otflow.api.OtFlowWhoStatusRequest
import com.squamed.core.otflow.domain.OtFlowImplantBilling
import com.squamed.core.otflow.domain.OtFlowPacQueueItem
import com.squamed.core.otflow.domain.OtFlowRecoveryBedLog
import com.squamed.core.otflow.domain.OtFlowTheatreBoardCase
import com.squamed.core.otflow.domain.OtFlowTheatreUtilization
import com.squamed.core.otflow.domain.OtFlowWhoSignoff
import com.squamed.core.otflow.repository.OtFlowImplantBillingRepository
import com.squamed.core.otflow.repository.OtFlowPacQueueItemRepository
import com.squamed.core.otflow.repository.OtFlowRecoveryBedLogRepository
import com.squamed.core.otflow.repository.OtFlowTheatreBoardCaseRepository
import com.squamed.core.otflow.repository.OtFlowTheatreUtilizationRepository
import com.squamed.core.otflow.repository.OtFlowWhoSignoffRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class OtFlowService(
  private val boardCaseRepository: OtFlowTheatreBoardCaseRepository,
  private val pacRepository: OtFlowPacQueueItemRepository,
  private val whoRepository: OtFlowWhoSignoffRepository,
  private val recoveryRepository: OtFlowRecoveryBedLogRepository,
  private val implantRepository: OtFlowImplantBillingRepository,
  private val utilizationRepository: OtFlowTheatreUtilizationRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val BOARD_STATUSES = setOf("SCHEDULED", "IN_THEATRE", "RECOVERY", "COMPLETED", "CANCELLED")
    val PAC_STATUSES = setOf("PENDING", "APPROVED", "HOLD")
    val WHO_STATUSES = setOf("IN_PROGRESS", "SIGNED")
    val RECOVERY_STATUSES = setOf("IN_RECOVERY", "DISCHARGED", "TRANSFERRED")
    val IMPLANT_STATUSES = setOf("RECORDED", "BILLED", "VOID")
    val UTILIZATION_STATUSES = setOf("MEASURED")
  }

  // --- Theatre board -------------------------------------------------------
  @Transactional(readOnly = true)
  fun boardCases(
    hospitalId: UUID,
    status: String?,
    theatre: String?,
  ): List<OtFlowBoardCaseDto> {
    val st = normalize(status)
    if (st != null) require(st in BOARD_STATUSES) { "OTFLOW_BOARD_STATUS_INVALID" }
    val th = theatre?.trim()?.ifEmpty { null }
    return boardCaseRepository
      .findByHospitalIdOrderByScheduledStartAsc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { th == null || it.theatre == th }
      .map { OtFlowBoardCaseDto.from(it) }
  }

  @Transactional
  fun createBoardCase(
    hospitalId: UUID,
    req: OtFlowBoardCaseRequest,
  ): OtFlowBoardCaseDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("OTFLOW_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val theatre = req.theatre?.trim().orEmpty()
    require(theatre.isNotEmpty() && theatre.length <= 120) { "OTFLOW_BOARD_THEATRE_INVALID" }
    val procedureName = req.procedureName?.trim().orEmpty()
    require(procedureName.isNotEmpty() && procedureName.length <= 200) { "OTFLOW_BOARD_PROCEDURE_INVALID" }
    val scheduledStart = req.scheduledStart ?: throw IllegalArgumentException("OTFLOW_BOARD_SCHEDULED_START_REQUIRED")
    val saved =
      boardCaseRepository.save(
        OtFlowTheatreBoardCase(
          hospitalId = hospitalId,
          patientId = patientId,
          theatre = theatre,
          procedureName = procedureName,
          surgeonName =
            req.surgeonName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          anaesthetistName =
            req.anaesthetistName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          scheduledStart = scheduledStart,
          status = "SCHEDULED",
        ),
      )
    return OtFlowBoardCaseDto.from(saved)
  }

  @Transactional
  fun updateBoardStatus(
    id: UUID,
    hospitalId: UUID,
    req: OtFlowBoardStatusRequest,
  ): OtFlowBoardCaseDto {
    val status = normalize(req.status).orEmpty()
    require(status in BOARD_STATUSES) { "OTFLOW_BOARD_STATUS_INVALID" }
    val case = boardCaseRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("OTFLOW_BOARD_NOT_FOUND")
    val wasCompleted = case.status == "COMPLETED"
    case.status = status
    val saved = boardCaseRepository.save(case)
    if (status == "COMPLETED" && !wasCompleted) publishCaseCompleted(saved)
    return OtFlowBoardCaseDto.from(saved)
  }

  private fun publishCaseCompleted(case: OtFlowTheatreBoardCase) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "otflow.case_completed",
        occurredAt = Instant.now(),
        source = "otflow",
        entityType = "theatre_board_case",
        entityId = case.id,
        hospitalId = case.hospitalId,
        payload =
          mapOf(
            "caseId" to case.id,
            "patientId" to case.patientId,
            "theatre" to case.theatre,
            "procedureName" to case.procedureName,
            "status" to case.status,
            "location" to "OT_FLOW",
          ),
      ),
    )
  }

  // --- PAC queue -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun pacItems(
    hospitalId: UUID,
    status: String?,
    caseId: UUID?,
  ): List<OtFlowPacItemDto> {
    val st = normalize(status)
    if (st != null) require(st in PAC_STATUSES) { "OTFLOW_PAC_STATUS_INVALID" }
    return pacRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { caseId == null || it.caseId == caseId }
      .map { OtFlowPacItemDto.from(it) }
  }

  @Transactional
  fun createPacItem(
    hospitalId: UUID,
    req: OtFlowPacRequest,
  ): OtFlowPacItemDto {
    require(req.caseId != null || req.patientId != null) { "OTFLOW_PAC_CASE_OR_PATIENT_REQUIRED" }
    req.caseId?.let { findCase(hospitalId, it) }
    req.patientId?.let { findPatient(hospitalId, it) }
    val asa =
      req.asaGrade
        ?.trim()
        ?.uppercase()
        ?.take(10)
        ?.ifEmpty { null }
    val saved =
      pacRepository.save(
        OtFlowPacQueueItem(
          hospitalId = hospitalId,
          caseId = req.caseId,
          patientId = req.patientId,
          asaGrade = asa,
          status = "PENDING",
        ),
      )
    return OtFlowPacItemDto.from(saved)
  }

  @Transactional
  fun updatePacStatus(
    id: UUID,
    hospitalId: UUID,
    req: OtFlowPacStatusRequest,
  ): OtFlowPacItemDto {
    val status = normalize(req.status).orEmpty()
    require(status in PAC_STATUSES) { "OTFLOW_PAC_STATUS_INVALID" }
    val item = pacRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("OTFLOW_PAC_NOT_FOUND")
    item.status = status
    req.asaGrade?.let {
      item.asaGrade =
        it
          .trim()
          .uppercase()
          .take(10)
          .ifEmpty { null }
    }
    if (status != "PENDING") {
      req.assessedBy?.let { item.assessedBy = it }
      item.assessedAt = item.assessedAt ?: Instant.now()
    }
    return OtFlowPacItemDto.from(pacRepository.save(item))
  }

  // --- WHO checklist -------------------------------------------------------
  @Transactional(readOnly = true)
  fun whoSignoffs(
    hospitalId: UUID,
    status: String?,
    caseId: UUID?,
  ): List<OtFlowWhoSignoffDto> {
    val st = normalize(status)
    if (st != null) require(st in WHO_STATUSES) { "OTFLOW_WHO_STATUS_INVALID" }
    return whoRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { caseId == null || it.caseId == caseId }
      .map { OtFlowWhoSignoffDto.from(it) }
  }

  @Transactional
  fun createWhoSignoff(
    hospitalId: UUID,
    req: OtFlowWhoRequest,
  ): OtFlowWhoSignoffDto {
    req.caseId?.let { findCase(hospitalId, it) }
    val saved =
      whoRepository.save(
        OtFlowWhoSignoff(
          hospitalId = hospitalId,
          caseId = req.caseId,
          signIn = req.signIn ?: false,
          timeOut = req.timeOut ?: false,
          signOut = req.signOut ?: false,
          status = "IN_PROGRESS",
        ),
      )
    return OtFlowWhoSignoffDto.from(saved)
  }

  @Transactional
  fun updateWhoStatus(
    id: UUID,
    hospitalId: UUID,
    req: OtFlowWhoStatusRequest,
  ): OtFlowWhoSignoffDto {
    val status = normalize(req.status).orEmpty()
    require(status in WHO_STATUSES) { "OTFLOW_WHO_STATUS_INVALID" }
    val signoff = whoRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("OTFLOW_WHO_NOT_FOUND")
    req.signIn?.let { signoff.signIn = it }
    req.timeOut?.let { signoff.timeOut = it }
    req.signOut?.let { signoff.signOut = it }
    if (status == "SIGNED") {
      require(signoff.signIn && signoff.timeOut && signoff.signOut) { "OTFLOW_WHO_SIGNOFF_INCOMPLETE" }
      signoff.completedAt = signoff.completedAt ?: Instant.now()
    } else {
      signoff.completedAt = null
    }
    signoff.status = status
    return OtFlowWhoSignoffDto.from(whoRepository.save(signoff))
  }

  // --- Recovery ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun recoveryLogs(
    hospitalId: UUID,
    status: String?,
    caseId: UUID?,
  ): List<OtFlowRecoveryDto> {
    val st = normalize(status)
    if (st != null) require(st in RECOVERY_STATUSES) { "OTFLOW_RECOVERY_STATUS_INVALID" }
    return recoveryRepository
      .findByHospitalIdOrderByAdmittedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { caseId == null || it.caseId == caseId }
      .map { OtFlowRecoveryDto.from(it) }
  }

  @Transactional
  fun createRecoveryLog(
    hospitalId: UUID,
    req: OtFlowRecoveryRequest,
  ): OtFlowRecoveryDto {
    require(req.caseId != null || req.patientId != null) { "OTFLOW_RECOVERY_CASE_OR_PATIENT_REQUIRED" }
    req.caseId?.let { findCase(hospitalId, it) }
    req.patientId?.let { findPatient(hospitalId, it) }
    validateAldrete(req.aldreteScore)
    val saved =
      recoveryRepository.save(
        OtFlowRecoveryBedLog(
          hospitalId = hospitalId,
          caseId = req.caseId,
          patientId = req.patientId,
          aldreteScore = req.aldreteScore,
          status = "IN_RECOVERY",
          admittedAt = req.admittedAt ?: Instant.now(),
        ),
      )
    return OtFlowRecoveryDto.from(saved)
  }

  @Transactional
  fun updateRecoveryStatus(
    id: UUID,
    hospitalId: UUID,
    req: OtFlowRecoveryStatusRequest,
  ): OtFlowRecoveryDto {
    val status = normalize(req.status).orEmpty()
    require(status in RECOVERY_STATUSES) { "OTFLOW_RECOVERY_STATUS_INVALID" }
    val log = recoveryRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("OTFLOW_RECOVERY_NOT_FOUND")
    req.aldreteScore?.let { validateAldrete(it) }
    req.aldreteScore?.let { log.aldreteScore = it }
    log.status = status
    log.dischargedAt =
      when (status) {
        "DISCHARGED", "TRANSFERRED" -> req.dischargedAt ?: log.dischargedAt ?: Instant.now()
        else -> null
      }
    return OtFlowRecoveryDto.from(recoveryRepository.save(log))
  }

  private fun validateAldrete(score: Int?) {
    if (score != null) require(score in 0..10) { "OTFLOW_RECOVERY_ALDRETE_INVALID" }
  }

  // --- Implants & billing --------------------------------------------------
  @Transactional(readOnly = true)
  fun implantBillings(
    hospitalId: UUID,
    status: String?,
    caseId: UUID?,
  ): List<OtFlowImplantDto> {
    val st = normalize(status)
    if (st != null) require(st in IMPLANT_STATUSES) { "OTFLOW_IMPLANT_STATUS_INVALID" }
    return implantRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { caseId == null || it.caseId == caseId }
      .map { OtFlowImplantDto.from(it) }
  }

  @Transactional
  fun createImplantBilling(
    hospitalId: UUID,
    req: OtFlowImplantRequest,
  ): OtFlowImplantDto {
    req.caseId?.let { findCase(hospitalId, it) }
    req.patientId?.let { findPatient(hospitalId, it) }
    val implantCode = req.implantCode?.trim().orEmpty()
    require(implantCode.isNotEmpty() && implantCode.length <= 80) { "OTFLOW_IMPLANT_CODE_INVALID" }
    val amount = req.amountInr ?: throw IllegalArgumentException("OTFLOW_IMPLANT_AMOUNT_REQUIRED")
    require(amount >= BigDecimal.ZERO) { "OTFLOW_IMPLANT_AMOUNT_INVALID" }
    val saved =
      implantRepository.save(
        OtFlowImplantBilling(
          hospitalId = hospitalId,
          caseId = req.caseId,
          patientId = req.patientId,
          implantCode = implantCode,
          serialNo =
            req.serialNo
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          amountInr = amount,
          status = "RECORDED",
        ),
      )
    return OtFlowImplantDto.from(saved)
  }

  @Transactional
  fun updateImplantStatus(
    id: UUID,
    hospitalId: UUID,
    req: OtFlowImplantStatusRequest,
  ): OtFlowImplantDto {
    val status = normalize(req.status).orEmpty()
    require(status in IMPLANT_STATUSES) { "OTFLOW_IMPLANT_STATUS_INVALID" }
    val implant = implantRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("OTFLOW_IMPLANT_NOT_FOUND")
    val wasBilled = implant.status == "BILLED"
    implant.status = status
    val saved = implantRepository.save(implant)
    if (status == "BILLED" && !wasBilled) publishImplantBilled(saved)
    return OtFlowImplantDto.from(saved)
  }

  private fun publishImplantBilled(implant: OtFlowImplantBilling) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "otflow.implant_billed",
        occurredAt = Instant.now(),
        source = "otflow",
        entityType = "ot_implant_billing",
        entityId = implant.id,
        hospitalId = implant.hospitalId,
        payload =
          mapOf(
            "implantBillingId" to implant.id,
            "caseId" to implant.caseId,
            "patientId" to implant.patientId,
            "implantCode" to implant.implantCode,
            "serialNo" to implant.serialNo,
            "amountInr" to implant.amountInr,
            "status" to implant.status,
            "location" to "OT_FLOW",
          ),
      ),
    )
  }

  // --- Utilization ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun utilization(
    hospitalId: UUID,
    theatre: String?,
    period: String?,
  ): List<OtFlowUtilizationDto> {
    val th = theatre?.trim()?.ifEmpty { null }
    val pd = period?.trim()?.ifEmpty { null }
    return utilizationRepository
      .findByHospitalIdOrderByMeasuredAtDesc(hospitalId)
      .filter { th == null || it.theatre == th }
      .filter { pd == null || it.period == pd }
      .map { OtFlowUtilizationDto.from(it) }
  }

  @Transactional
  fun createUtilization(
    hospitalId: UUID,
    req: OtFlowUtilizationRequest,
  ): OtFlowUtilizationDto {
    val theatre = req.theatre?.trim().orEmpty()
    require(theatre.isNotEmpty() && theatre.length <= 120) { "OTFLOW_UTILIZATION_THEATRE_INVALID" }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 40) { "OTFLOW_UTILIZATION_PERIOD_INVALID" }
    val pct = req.utilizationPct ?: throw IllegalArgumentException("OTFLOW_UTILIZATION_PCT_REQUIRED")
    require(pct >= BigDecimal.ZERO && pct <= BigDecimal(100)) { "OTFLOW_UTILIZATION_PCT_INVALID" }
    val saved =
      utilizationRepository.save(
        OtFlowTheatreUtilization(
          hospitalId = hospitalId,
          theatre = theatre,
          period = period,
          utilizationPct = pct,
          status = "MEASURED",
          measuredAt = req.measuredAt ?: Instant.now(),
        ),
      )
    return OtFlowUtilizationDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val cases = boardCaseRepository.findByHospitalIdOrderByScheduledStartAsc(hospitalId)
    val pac = pacRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val who = whoRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val recovery = recoveryRepository.findByHospitalIdOrderByAdmittedAtDesc(hospitalId)
    val implants = implantRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val utilization = utilizationRepository.findByHospitalIdOrderByMeasuredAtDesc(hospitalId)
    return mapOf(
      "scheduledCases" to cases.count { it.status == "SCHEDULED" },
      "inTheatreCases" to cases.count { it.status == "IN_THEATRE" },
      "completedCases" to cases.count { it.status == "COMPLETED" },
      "pendingPac" to pac.count { it.status == "PENDING" },
      "whoSigned" to who.count { it.status == "SIGNED" },
      "inRecovery" to recovery.count { it.status == "IN_RECOVERY" },
      "recordedImplants" to implants.count { it.status == "RECORDED" },
      "billedImplants" to implants.count { it.status == "BILLED" },
      "averageUtilizationPct" to
        if (utilization.isEmpty()) {
          BigDecimal.ZERO
        } else {
          utilization
            .map { it.utilizationPct }
            .fold(BigDecimal.ZERO, BigDecimal::add)
            .divide(BigDecimal(utilization.size), 2, java.math.RoundingMode.HALF_UP)
        },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("OTFLOW_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "OTFLOW_PATIENT_NOT_FOUND" }
    return patient
  }

  private fun findCase(
    hospitalId: UUID,
    caseId: UUID,
  ): OtFlowTheatreBoardCase =
    boardCaseRepository.findByIdAndHospitalId(caseId, hospitalId)
      ?: throw IllegalArgumentException("OTFLOW_BOARD_NOT_FOUND")
}
