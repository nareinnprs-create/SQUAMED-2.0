package com.squamed.core.emergproto.service

import com.squamed.core.emergproto.api.EmergProtoAntivenomDto
import com.squamed.core.emergproto.api.EmergProtoAntivenomRequest
import com.squamed.core.emergproto.api.EmergProtoAntivenomStatusRequest
import com.squamed.core.emergproto.api.EmergProtoCaseDto
import com.squamed.core.emergproto.api.EmergProtoCaseRequest
import com.squamed.core.emergproto.api.EmergProtoCaseStatusRequest
import com.squamed.core.emergproto.api.EmergProtoDisasterDto
import com.squamed.core.emergproto.api.EmergProtoDisasterRequest
import com.squamed.core.emergproto.api.EmergProtoDisasterStatusRequest
import com.squamed.core.emergproto.api.EmergProtoMlcDto
import com.squamed.core.emergproto.api.EmergProtoMlcRequest
import com.squamed.core.emergproto.api.EmergProtoMlcStatusRequest
import com.squamed.core.emergproto.api.EmergProtoObservationDto
import com.squamed.core.emergproto.api.EmergProtoObservationRequest
import com.squamed.core.emergproto.api.EmergProtoObservationStatusRequest
import com.squamed.core.emergproto.api.EmergProtoStepDto
import com.squamed.core.emergproto.api.EmergProtoStepRequest
import com.squamed.core.emergproto.api.EmergProtoStepStatusRequest
import com.squamed.core.emergproto.api.EmergProtoTriageDto
import com.squamed.core.emergproto.api.EmergProtoTriageRequest
import com.squamed.core.emergproto.api.EmergProtoTriageStatusRequest
import com.squamed.core.emergproto.domain.EmergProtoAntivenomRecord
import com.squamed.core.emergproto.domain.EmergProtoCase
import com.squamed.core.emergproto.domain.EmergProtoDisasterActivation
import com.squamed.core.emergproto.domain.EmergProtoMlcRecord
import com.squamed.core.emergproto.domain.EmergProtoObservationChart
import com.squamed.core.emergproto.domain.EmergProtoStepLog
import com.squamed.core.emergproto.domain.EmergProtoTriageRecord
import com.squamed.core.emergproto.repository.EmergProtoAntivenomRepository
import com.squamed.core.emergproto.repository.EmergProtoCaseRepository
import com.squamed.core.emergproto.repository.EmergProtoDisasterRepository
import com.squamed.core.emergproto.repository.EmergProtoMlcRepository
import com.squamed.core.emergproto.repository.EmergProtoObservationRepository
import com.squamed.core.emergproto.repository.EmergProtoStepLogRepository
import com.squamed.core.emergproto.repository.EmergProtoTriageRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class EmergProtoService(
  private val caseRepository: EmergProtoCaseRepository,
  private val stepRepository: EmergProtoStepLogRepository,
  private val antivenomRepository: EmergProtoAntivenomRepository,
  private val triageRepository: EmergProtoTriageRepository,
  private val observationRepository: EmergProtoObservationRepository,
  private val disasterRepository: EmergProtoDisasterRepository,
  private val mlcRepository: EmergProtoMlcRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val PROTOCOL_CODES =
      setOf(
        "SNAKE_BITE",
        "RABIES",
        "POISONING",
        "HEATSTROKE",
        "DROWNING",
        "ELECTROCUTION",
        "TRAUMA",
        "STROKE",
        "STEMI",
        "OBSTETRIC_EMERGENCY",
        "NEONATAL_EMERGENCY",
      )
    val EVENT_PROTOCOL_CODES = setOf("STEMI", "SNAKE_BITE", "RABIES")
    val CASE_STATUSES = setOf("ACTIVE", "CLOSED", "REFERRED")
    val STEP_STATUSES = setOf("PENDING", "COMPLETED", "SKIPPED")
    val PRODUCT_TYPES = setOf("ASV", "ARV", "ANTIDOTE")
    val ANTIVENOM_STATUSES = setOf("GIVEN", "HELD", "ADVERSE_REACTION")
    val TRIAGE_STATUSES = setOf("TRIAGED", "IN_TREATMENT", "DISPOSITIONED")
    val OBSERVATION_STATUSES = setOf("OBSERVING", "ADMITTED", "DISCHARGED", "TRANSFERRED")
    val DISASTER_STATUSES = setOf("ACTIVE", "DEACTIVATED")
    val MLC_STATUSES = setOf("REGISTERED", "REPORTED", "CLOSED")
  }

  // --- Protocol cases ------------------------------------------------------
  @Transactional(readOnly = true)
  fun cases(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    protocolCode: String?,
  ): List<EmergProtoCaseDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CASE_STATUSES) { "EMERPROTO_CASE_STATUS_INVALID" }
    val code = protocolCode?.trim()?.uppercase()?.ifEmpty { null }
    if (code != null) require(code in PROTOCOL_CODES) { "EMERPROTO_PROTOCOL_CODE_INVALID" }
    return caseRepository
      .findByHospitalIdOrderByStartedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { code == null || it.protocolCode == code }
      .map { EmergProtoCaseDto.from(it) }
  }

  @Transactional
  fun createCase(
    hospitalId: UUID,
    req: EmergProtoCaseRequest,
  ): EmergProtoCaseDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val code =
      req.protocolCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code in PROTOCOL_CODES) { "EMERPROTO_PROTOCOL_CODE_INVALID" }
    val saved =
      caseRepository.save(
        EmergProtoCase(
          hospitalId = hospitalId,
          patientId = req.patientId,
          protocolCode = code,
          severity =
            req.severity
              ?.trim()
              ?.take(20)
              ?.ifEmpty { null },
          status = "ACTIVE",
          startedAt = req.startedAt ?: Instant.now(),
        ),
      )
    if (code in EVENT_PROTOCOL_CODES) {
      publish(
        eventType = "emergproto.protocol_started",
        entityType = "protocol_case",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "protocolCaseId" to saved.id,
            "patientId" to saved.patientId,
            "protocolCode" to saved.protocolCode,
            "severity" to saved.severity,
            "status" to saved.status,
          ),
      )
    }
    return EmergProtoCaseDto.from(saved)
  }

  @Transactional
  fun updateCaseStatus(
    id: UUID,
    hospitalId: UUID,
    req: EmergProtoCaseStatusRequest,
  ): EmergProtoCaseDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CASE_STATUSES) { "EMERPROTO_CASE_STATUS_INVALID" }
    val entity =
      caseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EMERPROTO_CASE_NOT_FOUND")
    entity.status = status
    req.severity?.let { entity.severity = it.trim().take(20).ifEmpty { null } }
    entity.closedAt = if (status == "ACTIVE") null else (entity.closedAt ?: Instant.now())
    return EmergProtoCaseDto.from(caseRepository.save(entity))
  }

  // --- Step logs -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun steps(
    hospitalId: UUID,
    protocolCaseId: UUID?,
    status: String?,
  ): List<EmergProtoStepDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in STEP_STATUSES) { "EMERPROTO_STEP_STATUS_INVALID" }
    return stepRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { protocolCaseId == null || it.protocolCaseId == protocolCaseId }
      .filter { st == null || it.status == st }
      .map { EmergProtoStepDto.from(it) }
  }

  @Transactional
  fun createStep(
    hospitalId: UUID,
    req: EmergProtoStepRequest,
  ): EmergProtoStepDto {
    req.protocolCaseId?.let { findCase(hospitalId, it) }
    val stepCode = req.stepCode?.trim().orEmpty()
    require(stepCode.isNotEmpty() && stepCode.length <= 60) { "EMERPROTO_STEP_CODE_INVALID" }
    val stepName = req.stepName?.trim().orEmpty()
    require(stepName.isNotEmpty() && stepName.length <= 200) { "EMERPROTO_STEP_NAME_INVALID" }
    val saved =
      stepRepository.save(
        EmergProtoStepLog(
          hospitalId = hospitalId,
          protocolCaseId = req.protocolCaseId,
          stepCode = stepCode,
          stepName = stepName,
          status = "PENDING",
          performedBy = req.performedBy,
          notes = req.notes?.trim()?.ifEmpty { null },
        ),
      )
    return EmergProtoStepDto.from(saved)
  }

  @Transactional
  fun updateStepStatus(
    id: UUID,
    hospitalId: UUID,
    req: EmergProtoStepStatusRequest,
  ): EmergProtoStepDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in STEP_STATUSES) { "EMERPROTO_STEP_STATUS_INVALID" }
    val entity =
      stepRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EMERPROTO_STEP_NOT_FOUND")
    entity.status = status
    req.performedBy?.let { entity.performedBy = it }
    req.notes?.let { entity.notes = it.trim().ifEmpty { null } }
    entity.performedAt = if (status == "PENDING") null else (entity.performedAt ?: Instant.now())
    return EmergProtoStepDto.from(stepRepository.save(entity))
  }

  // --- Antivenom / ARV -----------------------------------------------------
  @Transactional(readOnly = true)
  fun antivenom(
    hospitalId: UUID,
    protocolCaseId: UUID?,
    status: String?,
  ): List<EmergProtoAntivenomDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ANTIVENOM_STATUSES) { "EMERPROTO_ANTIVENOM_STATUS_INVALID" }
    return antivenomRepository
      .findByHospitalIdOrderByAdministeredAtDesc(hospitalId)
      .filter { protocolCaseId == null || it.protocolCaseId == protocolCaseId }
      .filter { st == null || it.status == st }
      .map { EmergProtoAntivenomDto.from(it) }
  }

  @Transactional
  fun createAntivenom(
    hospitalId: UUID,
    req: EmergProtoAntivenomRequest,
  ): EmergProtoAntivenomDto {
    req.protocolCaseId?.let { findCase(hospitalId, it) }
    req.patientId?.let { findPatient(hospitalId, it) }
    val productType =
      req.productType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(productType in PRODUCT_TYPES) { "EMERPROTO_ANTIVENOM_PRODUCT_INVALID" }
    val saved =
      antivenomRepository.save(
        EmergProtoAntivenomRecord(
          hospitalId = hospitalId,
          protocolCaseId = req.protocolCaseId,
          patientId = req.patientId,
          productType = productType,
          dose =
            req.dose
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          batchNo =
            req.batchNo
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          administeredBy = req.administeredBy,
          administeredAt = req.administeredAt ?: Instant.now(),
          status = "GIVEN",
        ),
      )
    publishAntivenomGiven(saved)
    return EmergProtoAntivenomDto.from(saved)
  }

  @Transactional
  fun updateAntivenomStatus(
    id: UUID,
    hospitalId: UUID,
    req: EmergProtoAntivenomStatusRequest,
  ): EmergProtoAntivenomDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ANTIVENOM_STATUSES) { "EMERPROTO_ANTIVENOM_STATUS_INVALID" }
    val entity =
      antivenomRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EMERPROTO_ANTIVENOM_NOT_FOUND")
    val wasGiven = entity.status == "GIVEN"
    entity.status = status
    val saved = antivenomRepository.save(entity)
    if (status == "GIVEN" && !wasGiven) publishAntivenomGiven(saved)
    return EmergProtoAntivenomDto.from(saved)
  }

  private fun publishAntivenomGiven(record: EmergProtoAntivenomRecord) {
    publish(
      eventType = "emergproto.antivenom_given",
      entityType = "antivenom_arv_record",
      entityId = record.id,
      hospitalId = record.hospitalId,
      payload =
        mapOf(
          "antivenomRecordId" to record.id,
          "protocolCaseId" to record.protocolCaseId,
          "patientId" to record.patientId,
          "productType" to record.productType,
          "dose" to record.dose,
          "batchNo" to record.batchNo,
          "status" to record.status,
        ),
    )
  }

  // --- Triage --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun triage(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<EmergProtoTriageDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TRIAGE_STATUSES) { "EMERPROTO_TRIAGE_STATUS_INVALID" }
    return triageRepository
      .findByHospitalIdOrderByTriagedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { EmergProtoTriageDto.from(it) }
  }

  @Transactional
  fun createTriage(
    hospitalId: UUID,
    req: EmergProtoTriageRequest,
  ): EmergProtoTriageDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val esiLevel = req.esiLevel ?: throw IllegalArgumentException("EMERPROTO_TRIAGE_ESI_INVALID")
    require(esiLevel in 1..5) { "EMERPROTO_TRIAGE_ESI_INVALID" }
    val saved =
      triageRepository.save(
        EmergProtoTriageRecord(
          hospitalId = hospitalId,
          patientId = req.patientId,
          esiLevel = esiLevel,
          chiefComplaint = req.chiefComplaint?.trim()?.ifEmpty { null },
          status = "TRIAGED",
          triagedBy = req.triagedBy,
          triagedAt = req.triagedAt ?: Instant.now(),
        ),
      )
    return EmergProtoTriageDto.from(saved)
  }

  @Transactional
  fun updateTriageStatus(
    id: UUID,
    hospitalId: UUID,
    req: EmergProtoTriageStatusRequest,
  ): EmergProtoTriageDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TRIAGE_STATUSES) { "EMERPROTO_TRIAGE_STATUS_INVALID" }
    val entity =
      triageRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EMERPROTO_TRIAGE_NOT_FOUND")
    entity.status = status
    return EmergProtoTriageDto.from(triageRepository.save(entity))
  }

  // --- ED observation ------------------------------------------------------
  @Transactional(readOnly = true)
  fun observations(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<EmergProtoObservationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in OBSERVATION_STATUSES) { "EMERPROTO_OBSERVATION_STATUS_INVALID" }
    return observationRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { EmergProtoObservationDto.from(it) }
  }

  @Transactional
  fun createObservation(
    hospitalId: UUID,
    req: EmergProtoObservationRequest,
  ): EmergProtoObservationDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    req.protocolCaseId?.let { findCase(hospitalId, it) }
    req.gcs?.let { require(it in 3..15) { "EMERPROTO_OBSERVATION_GCS_INVALID" } }
    val saved =
      observationRepository.save(
        EmergProtoObservationChart(
          hospitalId = hospitalId,
          patientId = req.patientId,
          protocolCaseId = req.protocolCaseId,
          vitalsSummary = req.vitalsSummary?.trim()?.ifEmpty { null },
          gcs = req.gcs,
          status = "OBSERVING",
          recordedAt = req.recordedAt ?: Instant.now(),
        ),
      )
    return EmergProtoObservationDto.from(saved)
  }

  @Transactional
  fun updateObservationStatus(
    id: UUID,
    hospitalId: UUID,
    req: EmergProtoObservationStatusRequest,
  ): EmergProtoObservationDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in OBSERVATION_STATUSES) { "EMERPROTO_OBSERVATION_STATUS_INVALID" }
    val entity =
      observationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EMERPROTO_OBSERVATION_NOT_FOUND")
    entity.status = status
    req.gcs?.let {
      require(it in 3..15) { "EMERPROTO_OBSERVATION_GCS_INVALID" }
      entity.gcs = it
    }
    req.vitalsSummary?.let { entity.vitalsSummary = it.trim().ifEmpty { null } }
    return EmergProtoObservationDto.from(observationRepository.save(entity))
  }

  // --- Disaster activation -------------------------------------------------
  @Transactional(readOnly = true)
  fun disasters(
    hospitalId: UUID,
    status: String?,
  ): List<EmergProtoDisasterDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DISASTER_STATUSES) { "EMERPROTO_DISASTER_STATUS_INVALID" }
    return disasterRepository
      .findByHospitalIdOrderByDeclaredAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EmergProtoDisasterDto.from(it) }
  }

  @Transactional
  fun createDisaster(
    hospitalId: UUID,
    req: EmergProtoDisasterRequest,
  ): EmergProtoDisasterDto {
    val code = req.activationCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "EMERPROTO_DISASTER_CODE_INVALID" }
    val incidentType = req.incidentType?.trim().orEmpty()
    require(incidentType.isNotEmpty() && incidentType.length <= 120) { "EMERPROTO_DISASTER_INCIDENT_INVALID" }
    val saved =
      disasterRepository.save(
        EmergProtoDisasterActivation(
          hospitalId = hospitalId,
          activationCode = code,
          incidentType = incidentType,
          declaredBy = req.declaredBy,
          declaredAt = req.declaredAt ?: Instant.now(),
          status = "ACTIVE",
        ),
      )
    publish(
      eventType = "emergproto.disaster_activated",
      entityType = "disaster_activation",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "disasterActivationId" to saved.id,
          "activationCode" to saved.activationCode,
          "incidentType" to saved.incidentType,
          "declaredBy" to saved.declaredBy,
          "status" to saved.status,
        ),
    )
    return EmergProtoDisasterDto.from(saved)
  }

  @Transactional
  fun updateDisasterStatus(
    id: UUID,
    hospitalId: UUID,
    req: EmergProtoDisasterStatusRequest,
  ): EmergProtoDisasterDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DISASTER_STATUSES) { "EMERPROTO_DISASTER_STATUS_INVALID" }
    val entity =
      disasterRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EMERPROTO_DISASTER_NOT_FOUND")
    entity.status = status
    entity.deactivatedAt = if (status == "DEACTIVATED") (entity.deactivatedAt ?: Instant.now()) else null
    return EmergProtoDisasterDto.from(disasterRepository.save(entity))
  }

  // --- Medico-legal cases --------------------------------------------------
  @Transactional(readOnly = true)
  fun mlc(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<EmergProtoMlcDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MLC_STATUSES) { "EMERPROTO_MLC_STATUS_INVALID" }
    return mlcRepository
      .findByHospitalIdOrderByReportedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { EmergProtoMlcDto.from(it) }
  }

  @Transactional
  fun createMlc(
    hospitalId: UUID,
    req: EmergProtoMlcRequest,
  ): EmergProtoMlcDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val mlcNo = req.mlcNo?.trim().orEmpty()
    require(mlcNo.isNotEmpty() && mlcNo.length <= 80) { "EMERPROTO_MLC_NO_INVALID" }
    val saved =
      mlcRepository.save(
        EmergProtoMlcRecord(
          hospitalId = hospitalId,
          patientId = req.patientId,
          mlcNo = mlcNo,
          policeStation =
            req.policeStation
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          firNo =
            req.firNo
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          injuryType =
            req.injuryType
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = "REGISTERED",
          reportedAt = req.reportedAt ?: Instant.now(),
        ),
      )
    publish(
      eventType = "emergproto.mlc_registered",
      entityType = "mlc_record",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "mlcRecordId" to saved.id,
          "patientId" to saved.patientId,
          "mlcNo" to saved.mlcNo,
          "policeStation" to saved.policeStation,
          "firNo" to saved.firNo,
          "status" to saved.status,
        ),
    )
    return EmergProtoMlcDto.from(saved)
  }

  @Transactional
  fun updateMlcStatus(
    id: UUID,
    hospitalId: UUID,
    req: EmergProtoMlcStatusRequest,
  ): EmergProtoMlcDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in MLC_STATUSES) { "EMERPROTO_MLC_STATUS_INVALID" }
    val entity =
      mlcRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EMERPROTO_MLC_NOT_FOUND")
    entity.status = status
    req.policeStation?.let { entity.policeStation = it.trim().take(160).ifEmpty { null } }
    req.firNo?.let { entity.firNo = it.trim().take(80).ifEmpty { null } }
    req.reportedAt?.let { entity.reportedAt = it }
    return EmergProtoMlcDto.from(mlcRepository.save(entity))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val cases = caseRepository.findByHospitalIdOrderByStartedAtDesc(hospitalId)
    val steps = stepRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val antivenom = antivenomRepository.findByHospitalIdOrderByAdministeredAtDesc(hospitalId)
    val triage = triageRepository.findByHospitalIdOrderByTriagedAtDesc(hospitalId)
    val observations = observationRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val disasters = disasterRepository.findByHospitalIdOrderByDeclaredAtDesc(hospitalId)
    val mlc = mlcRepository.findByHospitalIdOrderByReportedAtDesc(hospitalId)
    return mapOf(
      "activeCases" to cases.count { it.status == "ACTIVE" },
      "pendingSteps" to steps.count { it.status == "PENDING" },
      "antivenomGiven" to antivenom.count { it.status == "GIVEN" },
      "triagedPatients" to triage.count { it.status == "TRIAGED" || it.status == "IN_TREATMENT" },
      "observingPatients" to observations.count { it.status == "OBSERVING" },
      "activeDisasters" to disasters.count { it.status == "ACTIVE" },
      "openMlc" to mlc.count { it.status == "REGISTERED" || it.status == "REPORTED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findCase(
    hospitalId: UUID,
    caseId: UUID,
  ): EmergProtoCase =
    caseRepository.findByIdAndHospitalId(caseId, hospitalId)
      ?: throw IllegalArgumentException("EMERPROTO_CASE_NOT_FOUND")

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("EMERPROTO_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "EMERPROTO_PATIENT_NOT_FOUND" }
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
        source = "emergproto",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "EMERGENCY_PROTOCOL"),
      ),
    )
  }
}
