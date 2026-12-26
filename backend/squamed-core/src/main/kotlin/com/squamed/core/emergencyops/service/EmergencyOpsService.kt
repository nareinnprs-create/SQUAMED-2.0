package com.squamed.core.emergencyops.service

import com.squamed.core.emergencyops.api.EmergencyOpsCrashCartCheckDto
import com.squamed.core.emergencyops.api.EmergencyOpsCrashCartCheckRequest
import com.squamed.core.emergencyops.api.EmergencyOpsDispositionDto
import com.squamed.core.emergencyops.api.EmergencyOpsDispositionRequest
import com.squamed.core.emergencyops.api.EmergencyOpsDispositionStatusRequest
import com.squamed.core.emergencyops.api.EmergencyOpsEmsDispatchDto
import com.squamed.core.emergencyops.api.EmergencyOpsEmsDispatchRequest
import com.squamed.core.emergencyops.api.EmergencyOpsEmsDispatchStatusRequest
import com.squamed.core.emergencyops.api.EmergencyOpsMassCasualtyDto
import com.squamed.core.emergencyops.api.EmergencyOpsMassCasualtyRequest
import com.squamed.core.emergencyops.api.EmergencyOpsMassCasualtyStatusRequest
import com.squamed.core.emergencyops.api.EmergencyOpsObservationDto
import com.squamed.core.emergencyops.api.EmergencyOpsObservationRequest
import com.squamed.core.emergencyops.api.EmergencyOpsObservationStatusRequest
import com.squamed.core.emergencyops.api.EmergencyOpsTriageDto
import com.squamed.core.emergencyops.api.EmergencyOpsTriageRequest
import com.squamed.core.emergencyops.api.EmergencyOpsTriageStatusRequest
import com.squamed.core.emergencyops.domain.EmergencyOpsCrashCartCheck
import com.squamed.core.emergencyops.domain.EmergencyOpsEdDisposition
import com.squamed.core.emergencyops.domain.EmergencyOpsEdObservation
import com.squamed.core.emergencyops.domain.EmergencyOpsEdTriageRecord
import com.squamed.core.emergencyops.domain.EmergencyOpsEmsDispatch
import com.squamed.core.emergencyops.domain.EmergencyOpsMassCasualtyActivation
import com.squamed.core.emergencyops.repository.EmergencyOpsCrashCartCheckRepository
import com.squamed.core.emergencyops.repository.EmergencyOpsEdDispositionRepository
import com.squamed.core.emergencyops.repository.EmergencyOpsEdObservationRepository
import com.squamed.core.emergencyops.repository.EmergencyOpsEdTriageRecordRepository
import com.squamed.core.emergencyops.repository.EmergencyOpsEmsDispatchRepository
import com.squamed.core.emergencyops.repository.EmergencyOpsMassCasualtyActivationRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class EmergencyOpsService(
  private val emsDispatchRepository: EmergencyOpsEmsDispatchRepository,
  private val massCasualtyRepository: EmergencyOpsMassCasualtyActivationRepository,
  private val observationRepository: EmergencyOpsEdObservationRepository,
  private val crashCartRepository: EmergencyOpsCrashCartCheckRepository,
  private val triageRepository: EmergencyOpsEdTriageRecordRepository,
  private val dispositionRepository: EmergencyOpsEdDispositionRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val EMS_STATUSES = setOf("DISPATCHED", "EN_ROUTE", "ON_SCENE", "PREARRIVAL", "HANDOVER", "CANCELLED")
    val CASUALTY_STATUSES = setOf("ACTIVE", "DEACTIVATED")
    val OBSERVATION_STATUSES = setOf("OBSERVING", "DISPOSED", "ADMITTED", "TRANSFERRED")
    val CRASH_CART_STATUSES = setOf("PASS", "FAIL", "ACTION_REQUIRED")
    val TRIAGE_STATUSES = setOf("TRIAGED", "IN_TREATMENT", "DISPOSITIONED")
    val DISPOSITION_TYPES = setOf("ADMIT", "DISCHARGE", "TRANSFER", "LAMA", "DEATH", "MLC")
    val DISPOSITION_STATUSES = setOf("PLANNED", "COMPLETED", "CANCELLED")
  }

  // --- EMS dispatch --------------------------------------------------------
  @Transactional(readOnly = true)
  fun emsDispatches(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<EmergencyOpsEmsDispatchDto> {
    val st = normalize(status)
    if (st != null) require(st in EMS_STATUSES) { "EMERGENCYOPS_EMS_STATUS_INVALID" }
    return emsDispatchRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { EmergencyOpsEmsDispatchDto.from(it) }
  }

  @Transactional
  fun createEmsDispatch(
    hospitalId: UUID,
    req: EmergencyOpsEmsDispatchRequest,
  ): EmergencyOpsEmsDispatchDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val status = normalize(req.status) ?: "DISPATCHED"
    require(status in EMS_STATUSES) { "EMERGENCYOPS_EMS_STATUS_INVALID" }
    val priority = normalize(req.priority) ?: "MEDIUM"
    require(priority.length <= 20) { "EMERGENCYOPS_EMS_PRIORITY_INVALID" }
    val now = Instant.now()
    val saved =
      emsDispatchRepository.save(
        EmergencyOpsEmsDispatch(
          hospitalId = hospitalId,
          patientName = textOrNull(req.patientName, 200),
          patientId = req.patientId,
          callerPhone = textOrNull(req.callerPhone, 40),
          location = textOrNull(req.location),
          complaint = textOrNull(req.complaint),
          priority = priority,
          ambulanceCode = textOrNull(req.ambulanceCode, 60),
          status = status,
          dispatchedAt = req.dispatchedAt ?: now,
          prearrivalAt = req.prearrivalAt ?: if (status == "PREARRIVAL") now else null,
          handoverAt = req.handoverAt ?: if (status == "HANDOVER") now else null,
        ),
      )
    publish(
      eventType = "emergencyops.ems_dispatched",
      entityType = "ems_dispatch",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "emsDispatchId" to saved.id,
          "patientId" to saved.patientId,
          "patientName" to saved.patientName,
          "priority" to saved.priority,
          "ambulanceCode" to saved.ambulanceCode,
          "status" to saved.status,
          "location" to "EMERGENCY_OPS",
        ),
    )
    return EmergencyOpsEmsDispatchDto.from(saved)
  }

  @Transactional
  fun updateEmsDispatchStatus(
    id: UUID,
    hospitalId: UUID,
    req: EmergencyOpsEmsDispatchStatusRequest,
  ): EmergencyOpsEmsDispatchDto {
    val status = normalize(req.status).orEmpty()
    require(status in EMS_STATUSES) { "EMERGENCYOPS_EMS_STATUS_INVALID" }
    val row =
      emsDispatchRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EMERGENCYOPS_EMS_NOT_FOUND")
    val now = Instant.now()
    row.status = status
    if (status == "PREARRIVAL") row.prearrivalAt = req.prearrivalAt ?: row.prearrivalAt ?: now
    if (status == "HANDOVER") row.handoverAt = req.handoverAt ?: row.handoverAt ?: now
    req.prearrivalAt?.let { row.prearrivalAt = it }
    req.handoverAt?.let { row.handoverAt = it }
    return EmergencyOpsEmsDispatchDto.from(emsDispatchRepository.save(row))
  }

  // --- Mass casualty -------------------------------------------------------
  @Transactional(readOnly = true)
  fun massCasualtyActivations(
    hospitalId: UUID,
    status: String?,
  ): List<EmergencyOpsMassCasualtyDto> {
    val st = normalize(status)
    if (st != null) require(st in CASUALTY_STATUSES) { "EMERGENCYOPS_CASUALTY_STATUS_INVALID" }
    return massCasualtyRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EmergencyOpsMassCasualtyDto.from(it) }
  }

  @Transactional
  fun createMassCasualtyActivation(
    hospitalId: UUID,
    actorId: UUID?,
    req: EmergencyOpsMassCasualtyRequest,
  ): EmergencyOpsMassCasualtyDto {
    val code = req.activationCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "EMERGENCYOPS_CASUALTY_CODE_INVALID" }
    val incidentType = req.incidentType?.trim().orEmpty()
    require(incidentType.isNotEmpty() && incidentType.length <= 80) { "EMERGENCYOPS_CASUALTY_INCIDENT_TYPE_INVALID" }
    val red = nonNegative(req.redCount ?: 0)
    val yellow = nonNegative(req.yellowCount ?: 0)
    val green = nonNegative(req.greenCount ?: 0)
    val black = nonNegative(req.blackCount ?: 0)
    val total = nonNegative(req.totalCasualties ?: (red + yellow + green + black))
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in CASUALTY_STATUSES) { "EMERGENCYOPS_CASUALTY_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      massCasualtyRepository.save(
        EmergencyOpsMassCasualtyActivation(
          hospitalId = hospitalId,
          activationCode = code,
          incidentType = incidentType,
          location = textOrNull(req.location),
          declaredBy = req.declaredBy ?: actorId,
          declaredAt = req.declaredAt ?: now,
          totalCasualties = total,
          redCount = red,
          yellowCount = yellow,
          greenCount = green,
          blackCount = black,
          status = status,
          deactivatedAt = if (status == "DEACTIVATED") now else null,
        ),
      )
    publish(
      eventType = "emergencyops.mass_casualty_activated",
      entityType = "mass_casualty_activation",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "activationId" to saved.id,
          "activationCode" to saved.activationCode,
          "incidentType" to saved.incidentType,
          "totalCasualties" to saved.totalCasualties,
          "status" to saved.status,
          "location" to "EMERGENCY_OPS",
        ),
    )
    return EmergencyOpsMassCasualtyDto.from(saved)
  }

  @Transactional
  fun updateMassCasualtyStatus(
    id: UUID,
    hospitalId: UUID,
    req: EmergencyOpsMassCasualtyStatusRequest,
  ): EmergencyOpsMassCasualtyDto {
    val status = normalize(req.status).orEmpty()
    require(status in CASUALTY_STATUSES) { "EMERGENCYOPS_CASUALTY_STATUS_INVALID" }
    val row =
      massCasualtyRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EMERGENCYOPS_CASUALTY_NOT_FOUND")
    row.status = status
    row.deactivatedAt = if (status == "DEACTIVATED") row.deactivatedAt ?: Instant.now() else null
    return EmergencyOpsMassCasualtyDto.from(massCasualtyRepository.save(row))
  }

  // --- ED observation ------------------------------------------------------
  @Transactional(readOnly = true)
  fun observations(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<EmergencyOpsObservationDto> {
    val st = normalize(status)
    if (st != null) require(st in OBSERVATION_STATUSES) { "EMERGENCYOPS_OBSERVATION_STATUS_INVALID" }
    return observationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { EmergencyOpsObservationDto.from(it) }
  }

  @Transactional
  fun createObservation(
    hospitalId: UUID,
    req: EmergencyOpsObservationRequest,
  ): EmergencyOpsObservationDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("EMERGENCYOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val saved =
      observationRepository.save(
        EmergencyOpsEdObservation(
          hospitalId = hospitalId,
          patientId = patientId,
          registrationId = req.registrationId,
          triageLevel = textOrNull(req.triageLevel, 20),
          bedCode = textOrNull(req.bedCode, 40),
          observations = textOrNull(req.observations),
          status = "OBSERVING",
          startedAt = req.startedAt ?: Instant.now(),
        ),
      )
    return EmergencyOpsObservationDto.from(saved)
  }

  @Transactional
  fun updateObservationStatus(
    id: UUID,
    hospitalId: UUID,
    req: EmergencyOpsObservationStatusRequest,
  ): EmergencyOpsObservationDto {
    val status = normalize(req.status).orEmpty()
    require(status in OBSERVATION_STATUSES) { "EMERGENCYOPS_OBSERVATION_STATUS_INVALID" }
    val row =
      observationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EMERGENCYOPS_OBSERVATION_NOT_FOUND")
    row.status = status
    req.disposition?.let { row.disposition = textOrNull(it, 120) }
    row.disposedAt = if (status == "OBSERVING") null else row.disposedAt ?: Instant.now()
    return EmergencyOpsObservationDto.from(observationRepository.save(row))
  }

  // --- Crash cart checks ---------------------------------------------------
  @Transactional(readOnly = true)
  fun crashCartChecks(
    hospitalId: UUID,
    status: String?,
  ): List<EmergencyOpsCrashCartCheckDto> {
    val st = normalize(status)
    if (st != null) require(st in CRASH_CART_STATUSES) { "EMERGENCYOPS_CRASH_CART_STATUS_INVALID" }
    return crashCartRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EmergencyOpsCrashCartCheckDto.from(it) }
  }

  @Transactional
  fun createCrashCartCheck(
    hospitalId: UUID,
    actorId: UUID?,
    req: EmergencyOpsCrashCartCheckRequest,
  ): EmergencyOpsCrashCartCheckDto {
    val cartCode = req.cartCode?.trim().orEmpty()
    require(cartCode.isNotEmpty() && cartCode.length <= 60) { "EMERGENCYOPS_CRASH_CART_CODE_INVALID" }
    val location = req.location?.trim().orEmpty()
    require(location.isNotEmpty() && location.length <= 160) { "EMERGENCYOPS_CRASH_CART_LOCATION_INVALID" }
    val sealIntact = req.sealIntact ?: true
    val defibrillatorOk = req.defibrillatorOk ?: true
    val airwayOk = req.airwayOk ?: true
    val drugsOk = req.drugsOk ?: true
    val allOk = sealIntact && defibrillatorOk && airwayOk && drugsOk
    val status = normalize(req.status) ?: if (allOk) "PASS" else "FAIL"
    require(status in CRASH_CART_STATUSES) { "EMERGENCYOPS_CRASH_CART_STATUS_INVALID" }
    val saved =
      crashCartRepository.save(
        EmergencyOpsCrashCartCheck(
          hospitalId = hospitalId,
          cartCode = cartCode,
          location = location,
          checkedBy = req.checkedBy ?: actorId,
          checkedAt = req.checkedAt ?: Instant.now(),
          sealIntact = sealIntact,
          defibrillatorOk = defibrillatorOk,
          airwayOk = airwayOk,
          drugsOk = drugsOk,
          findings = textOrNull(req.findings),
          status = status,
        ),
      )
    if (saved.status != "PASS") {
      publish(
        eventType = "emergencyops.crash_cart_failed",
        entityType = "crash_cart_check",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "crashCartCheckId" to saved.id,
            "cartCode" to saved.cartCode,
            "location" to saved.location,
            "status" to saved.status,
            "findings" to saved.findings,
          ),
      )
    }
    return EmergencyOpsCrashCartCheckDto.from(saved)
  }

  // --- ED triage -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun triageRecords(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<EmergencyOpsTriageDto> {
    val st = normalize(status)
    if (st != null) require(st in TRIAGE_STATUSES) { "EMERGENCYOPS_TRIAGE_STATUS_INVALID" }
    return triageRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { EmergencyOpsTriageDto.from(it) }
  }

  @Transactional
  fun createTriageRecord(
    hospitalId: UUID,
    actorId: UUID?,
    req: EmergencyOpsTriageRequest,
  ): EmergencyOpsTriageDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val triageLevel = req.triageLevel?.trim().orEmpty()
    require(triageLevel.isNotEmpty() && triageLevel.length <= 20) { "EMERGENCYOPS_TRIAGE_LEVEL_REQUIRED" }
    val saved =
      triageRepository.save(
        EmergencyOpsEdTriageRecord(
          hospitalId = hospitalId,
          patientId = req.patientId,
          registrationId = req.registrationId,
          chiefComplaint = textOrNull(req.chiefComplaint),
          triageLevel = triageLevel,
          vitalsSummary = textOrNull(req.vitalsSummary),
          unknownPatient = req.unknownPatient ?: false,
          status = "TRIAGED",
          triagedBy = req.triagedBy ?: actorId,
          triagedAt = req.triagedAt ?: Instant.now(),
        ),
      )
    return EmergencyOpsTriageDto.from(saved)
  }

  @Transactional
  fun updateTriageStatus(
    id: UUID,
    hospitalId: UUID,
    req: EmergencyOpsTriageStatusRequest,
  ): EmergencyOpsTriageDto {
    val status = normalize(req.status).orEmpty()
    require(status in TRIAGE_STATUSES) { "EMERGENCYOPS_TRIAGE_STATUS_INVALID" }
    val row =
      triageRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EMERGENCYOPS_TRIAGE_NOT_FOUND")
    row.status = status
    return EmergencyOpsTriageDto.from(triageRepository.save(row))
  }

  // --- ED dispositions -----------------------------------------------------
  @Transactional(readOnly = true)
  fun dispositions(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<EmergencyOpsDispositionDto> {
    val st = normalize(status)
    if (st != null) require(st in DISPOSITION_STATUSES) { "EMERGENCYOPS_DISPOSITION_STATUS_INVALID" }
    return dispositionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { EmergencyOpsDispositionDto.from(it) }
  }

  @Transactional
  fun createDisposition(
    hospitalId: UUID,
    actorId: UUID?,
    req: EmergencyOpsDispositionRequest,
  ): EmergencyOpsDispositionDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("EMERGENCYOPS_DISPOSITION_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val type = normalize(req.dispositionType).orEmpty()
    require(type in DISPOSITION_TYPES) { "EMERGENCYOPS_DISPOSITION_TYPE_INVALID" }
    val status = normalize(req.status) ?: "PLANNED"
    require(status in DISPOSITION_STATUSES) { "EMERGENCYOPS_DISPOSITION_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      dispositionRepository.save(
        EmergencyOpsEdDisposition(
          hospitalId = hospitalId,
          patientId = patientId,
          registrationId = req.registrationId,
          dispositionType = type,
          destination = textOrNull(req.destination, 160),
          notes = textOrNull(req.notes),
          status = status,
          decidedBy = if (status == "COMPLETED") req.decidedBy ?: actorId else req.decidedBy,
          decidedAt = req.decidedAt ?: if (status == "COMPLETED") now else null,
        ),
      )
    if (saved.status == "COMPLETED") publishDispositionCompleted(saved)
    return EmergencyOpsDispositionDto.from(saved)
  }

  @Transactional
  fun updateDispositionStatus(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
    req: EmergencyOpsDispositionStatusRequest,
  ): EmergencyOpsDispositionDto {
    val status = normalize(req.status).orEmpty()
    require(status in DISPOSITION_STATUSES) { "EMERGENCYOPS_DISPOSITION_STATUS_INVALID" }
    val row =
      dispositionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EMERGENCYOPS_DISPOSITION_NOT_FOUND")
    val previous = row.status
    row.status = status
    req.destination?.let { row.destination = textOrNull(it, 160) }
    req.notes?.let { row.notes = textOrNull(it) }
    if (status == "COMPLETED" || status == "CANCELLED") {
      row.decidedAt = req.decidedAt ?: row.decidedAt ?: Instant.now()
      row.decidedBy = req.decidedBy ?: row.decidedBy ?: actorId
    }
    val saved = dispositionRepository.save(row)
    if (saved.status == "COMPLETED" && previous != "COMPLETED") publishDispositionCompleted(saved)
    return EmergencyOpsDispositionDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val dispatches = emsDispatchRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val casualties = massCasualtyRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val observations = observationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val crashCarts = crashCartRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val triage = triageRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val dispositions = dispositionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeDispatches" to
        dispatches.count { it.status in setOf("DISPATCHED", "EN_ROUTE", "ON_SCENE", "PREARRIVAL") },
      "activeMassCasualty" to casualties.count { it.status == "ACTIVE" },
      "observingPatients" to observations.count { it.status == "OBSERVING" },
      "failedCrashCarts" to crashCarts.count { it.status != "PASS" },
      "activeTriage" to triage.count { it.status == "TRIAGED" || it.status == "IN_TREATMENT" },
      "plannedDispositions" to dispositions.count { it.status == "PLANNED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun textOrNull(
    value: String?,
    max: Int? = null,
  ): String? {
    val trimmed = value?.trim()?.ifEmpty { null } ?: return null
    return if (max != null) trimmed.take(max) else trimmed
  }

  private fun nonNegative(value: Int): Int {
    require(value >= 0) { "EMERGENCYOPS_CASUALTY_COUNT_INVALID" }
    return value
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("EMERGENCYOPS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "EMERGENCYOPS_PATIENT_NOT_FOUND" }
    return patient
  }

  private fun publishDispositionCompleted(disposition: EmergencyOpsEdDisposition) {
    publish(
      eventType = "emergencyops.disposition_completed",
      entityType = "ed_disposition",
      entityId = disposition.id,
      hospitalId = disposition.hospitalId,
      payload =
        mapOf(
          "dispositionId" to disposition.id,
          "patientId" to disposition.patientId,
          "dispositionType" to disposition.dispositionType,
          "destination" to disposition.destination,
          "status" to disposition.status,
          "location" to "EMERGENCY_OPS",
        ),
    )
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
        source = "emergencyops",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
