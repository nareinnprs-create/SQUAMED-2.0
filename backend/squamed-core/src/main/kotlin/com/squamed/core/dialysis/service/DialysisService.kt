package com.squamed.core.dialysis.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.dialysis.api.DialysisComplicationCreateDto
import com.squamed.core.dialysis.api.DialysisComplicationView
import com.squamed.core.dialysis.api.DialysisConsumableCreateDto
import com.squamed.core.dialysis.api.DialysisConsumableView
import com.squamed.core.dialysis.api.DialysisMedicationCreateDto
import com.squamed.core.dialysis.api.DialysisMedicationView
import com.squamed.core.dialysis.api.DialysisPatientCreateDto
import com.squamed.core.dialysis.api.DialysisPatientUpdateDto
import com.squamed.core.dialysis.api.DialysisPatientView
import com.squamed.core.dialysis.api.DialysisPrescriptionDto
import com.squamed.core.dialysis.api.DialysisPrescriptionView
import com.squamed.core.dialysis.api.DialysisSessionAssignDto
import com.squamed.core.dialysis.api.DialysisSessionCreateDto
import com.squamed.core.dialysis.api.DialysisSessionStatusDto
import com.squamed.core.dialysis.api.DialysisSessionView
import com.squamed.core.dialysis.api.DialysisVitalsCreateDto
import com.squamed.core.dialysis.api.DialysisVitalsView
import com.squamed.core.dialysis.domain.DialysisComplication
import com.squamed.core.dialysis.domain.DialysisConsumable
import com.squamed.core.dialysis.domain.DialysisPatientProfile
import com.squamed.core.dialysis.domain.DialysisPrescription
import com.squamed.core.dialysis.domain.DialysisSession
import com.squamed.core.dialysis.domain.DialysisSessionMedication
import com.squamed.core.dialysis.domain.DialysisSessionVitals
import com.squamed.core.dialysis.repository.DialysisComplicationRepository
import com.squamed.core.dialysis.repository.DialysisConsumableRepository
import com.squamed.core.dialysis.repository.DialysisPatientProfileRepository
import com.squamed.core.dialysis.repository.DialysisPrescriptionRepository
import com.squamed.core.dialysis.repository.DialysisSessionMedicationRepository
import com.squamed.core.dialysis.repository.DialysisSessionRepository
import com.squamed.core.dialysis.repository.DialysisSessionVitalsRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class DialysisService(
  private val profileRepository: DialysisPatientProfileRepository,
  private val sessionRepository: DialysisSessionRepository,
  private val vitalsRepository: DialysisSessionVitalsRepository,
  private val prescriptionRepository: DialysisPrescriptionRepository,
  private val medicationRepository: DialysisSessionMedicationRepository,
  private val complicationRepository: DialysisComplicationRepository,
  private val consumableRepository: DialysisConsumableRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  // -- patient registration / assessment --

  @Transactional
  fun createPatientProfile(
    dto: DialysisPatientCreateDto,
    actorId: UUID,
  ): DialysisPatientView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIALYSIS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("DIALYSIS_PATIENT_REQUIRED")
    profileRepository.findByHospitalIdAndPatientId(hospitalId, patientId)?.let {
      throw IllegalArgumentException("DIALYSIS_PROFILE_EXISTS")
    }
    val accessType = normalizeAccessType(dto.accessType)
    val hepatitisStatus = normalizeHepatitisStatus(dto.hepatitisStatus ?: "unknown")
    val dryWeight = dto.dryWeightKg?.also { if (it <= 0) throw IllegalArgumentException("DIALYSIS_DRY_WEIGHT_INVALID") }
    val targetDuration = dto.targetDurationMin?.also { if (it <= 0) throw IllegalArgumentException("DIALYSIS_DURATION_INVALID") }
    val profile =
      profileRepository.save(
        DialysisPatientProfile(
          hospitalId = hospitalId,
          patientId = patientId,
          accessType = accessType,
          dryWeightKg = dryWeight,
          hepatitisStatus = hepatitisStatus,
          bloodGroup = dto.bloodGroup?.trim()?.takeIf { it.isNotEmpty() },
          dialysisStartDate = dto.dialysisStartDate,
          frequency = dto.frequency?.trim()?.takeIf { it.isNotEmpty() },
          targetDurationMin = targetDuration,
          nephrologistName = dto.nephrologistName?.trim()?.takeIf { it.isNotEmpty() },
          notes = dto.notes?.trim()?.takeIf { it.isNotEmpty() },
        ).also { it.createdBy = actorId },
      )
    return DialysisPatientView.from(profile)
  }

  @Transactional
  fun updatePatientProfile(
    id: UUID,
    dto: DialysisPatientUpdateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DialysisPatientView {
    val profile = findProfile(id, hospitalId)
    dto.accessType?.let { profile.accessType = normalizeAccessType(it) }
    dto.dryWeightKg?.let {
      if (it <= 0) throw IllegalArgumentException("DIALYSIS_DRY_WEIGHT_INVALID")
      profile.dryWeightKg = it
    }
    dto.hepatitisStatus?.let { profile.hepatitisStatus = normalizeHepatitisStatus(it) }
    dto.bloodGroup?.let { profile.bloodGroup = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.dialysisStartDate?.let { profile.dialysisStartDate = it }
    dto.frequency?.let { profile.frequency = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.targetDurationMin?.let {
      if (it <= 0) throw IllegalArgumentException("DIALYSIS_DURATION_INVALID")
      profile.targetDurationMin = it
    }
    dto.nephrologistName?.let { profile.nephrologistName = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.status?.let {
      val status = it.trim().lowercase()
      if (status !in PROFILE_STATUSES) throw IllegalArgumentException("DIALYSIS_INVALID_PROFILE_STATUS")
      profile.status = status
    }
    dto.notes?.let { profile.notes = it.trim().takeIf { v -> v.isNotEmpty() } }
    profile.updatedBy = actorId
    return DialysisPatientView.from(profileRepository.save(profile))
  }

  @Transactional(readOnly = true)
  fun listPatientProfiles(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<DialysisPatientView> = profileRepository.search(hospitalId, patientId).map { DialysisPatientView.from(it) }

  @Transactional(readOnly = true)
  fun getPatientProfile(
    id: UUID,
    hospitalId: UUID?,
  ): DialysisPatientView = DialysisPatientView.from(findProfile(id, hospitalId))

  // -- sessions --

  @Transactional
  fun createSession(
    dto: DialysisSessionCreateDto,
    actorId: UUID,
  ): DialysisSessionView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIALYSIS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("DIALYSIS_PATIENT_REQUIRED")
    val startAt = dto.scheduledStartAt ?: throw IllegalArgumentException("DIALYSIS_SCHEDULE_START_REQUIRED")
    dto.profileId?.let { profileId ->
      val profile = findProfile(profileId, hospitalId)
      if (profile.patientId != patientId) throw IllegalArgumentException("DIALYSIS_PROFILE_PATIENT_MISMATCH")
    }
    val shift = normalizeShift(dto.shift)
    dto.ufGoalMl?.let { if (it < 0) throw IllegalArgumentException("DIALYSIS_UF_GOAL_INVALID") }
    val session =
      sessionRepository.save(
        DialysisSession(
          hospitalId = hospitalId,
          patientId = patientId,
          profileId = dto.profileId,
          scheduledStartAt = startAt,
          shift = shift,
          machineNo = dto.machineNo?.trim()?.takeIf { it.isNotEmpty() },
          dialyzerName = dto.dialyzerName?.trim()?.takeIf { it.isNotEmpty() },
          ufGoalMl = dto.ufGoalMl,
          notes = dto.notes?.trim()?.takeIf { it.isNotEmpty() },
        ).also { it.createdBy = actorId },
      )
    return DialysisSessionView.from(session)
  }

  @Transactional(readOnly = true)
  fun listSessions(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<DialysisSessionView> =
    sessionRepository
      .findAllForHospital(hospitalId)
      .filter { status == null || it.status == status.trim().lowercase() }
      .filter { patientId == null || it.patientId == patientId }
      .sortedBy { it.scheduledStartAt }
      .map { DialysisSessionView.from(it) }

  @Transactional(readOnly = true)
  fun getSession(
    id: UUID,
    hospitalId: UUID?,
  ): DialysisSessionView = DialysisSessionView.from(findSession(id, hospitalId))

  @Transactional
  fun assignSession(
    id: UUID,
    dto: DialysisSessionAssignDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DialysisSessionView {
    val session = findSession(id, hospitalId)
    if (session.status == "completed" || session.status == "cancelled") {
      throw IllegalArgumentException("DIALYSIS_SESSION_LOCKED")
    }
    dto.shift?.let { session.shift = normalizeShift(it) }
    dto.machineNo?.let { session.machineNo = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.dialyzerName?.let { session.dialyzerName = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.ufGoalMl?.let {
      if (it < 0) throw IllegalArgumentException("DIALYSIS_UF_GOAL_INVALID")
      session.ufGoalMl = it
    }
    session.updatedBy = actorId
    return DialysisSessionView.from(sessionRepository.save(session))
  }

  @Transactional
  fun updateSessionStatus(
    id: UUID,
    dto: DialysisSessionStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DialysisSessionView {
    val session = findSession(id, hospitalId)
    val target = dto.status?.trim()?.lowercase() ?: throw IllegalArgumentException("DIALYSIS_STATUS_REQUIRED")
    if (target !in SESSION_STATUSES) throw IllegalArgumentException("DIALYSIS_INVALID_STATUS")
    if (session.status == "completed" || session.status == "cancelled") throw IllegalArgumentException("DIALYSIS_SESSION_LOCKED")
    when (target) {
      "in_progress" -> {
        if (session.status != "scheduled") throw IllegalArgumentException("DIALYSIS_CANNOT_START")
        if (!vitalsRepository.existsBySessionIdAndPhase(id, "pre")) {
          throw IllegalArgumentException("DIALYSIS_PRE_VITALS_REQUIRED")
        }
        session.startedAt = Instant.now()
      }

      "completed" -> {
        if (session.status != "in_progress") throw IllegalArgumentException("DIALYSIS_CANNOT_COMPLETE")
        if (!vitalsRepository.existsBySessionIdAndPhase(id, "post")) {
          throw IllegalArgumentException("DIALYSIS_POST_VITALS_REQUIRED")
        }
        session.completedAt = Instant.now()
      }

      "cancelled" -> {
        Unit
      }

      else -> {
        throw IllegalArgumentException("DIALYSIS_CANNOT_START")
      }
    }
    session.status = target
    session.updatedBy = actorId
    return DialysisSessionView.from(sessionRepository.save(session))
  }

  // -- pre/post vitals & weight --

  @Transactional
  fun addVitals(
    sessionId: UUID,
    dto: DialysisVitalsCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DialysisVitalsView {
    val session = findSession(sessionId, hospitalId)
    val phase = dto.phase?.trim()?.lowercase() ?: throw IllegalArgumentException("DIALYSIS_VITALS_PHASE_REQUIRED")
    if (phase !in VITALS_PHASES) throw IllegalArgumentException("DIALYSIS_INVALID_VITALS_PHASE")
    dto.weightKg?.let { if (it <= 0) throw IllegalArgumentException("DIALYSIS_WEIGHT_INVALID") }
    val vitals =
      vitalsRepository.save(
        DialysisSessionVitals(
          hospitalId = session.hospitalId,
          sessionId = sessionId,
          patientId = session.patientId,
          phase = phase,
          systolic = dto.systolic,
          diastolic = dto.diastolic,
          pulse = dto.pulse,
          temperatureC = dto.temperatureC,
          spo2 = dto.spo2,
          weightKg = dto.weightKg,
          notes = dto.notes?.trim()?.takeIf { it.isNotEmpty() },
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    if (dto.weightKg != null) {
      if (phase == "pre") session.preWeightKg = dto.weightKg
      if (phase == "post") session.postWeightKg = dto.weightKg
      session.updatedBy = actorId
      sessionRepository.save(session)
    }
    return DialysisVitalsView.from(vitals)
  }

  @Transactional(readOnly = true)
  fun listVitals(
    sessionId: UUID,
    hospitalId: UUID?,
  ): List<DialysisVitalsView> {
    findSession(sessionId, hospitalId)
    return vitalsRepository.findBySessionIdOrderByRecordedAtAsc(sessionId).map { DialysisVitalsView.from(it) }
  }

  // -- dialysis prescription --

  @Transactional
  fun savePrescription(
    sessionId: UUID,
    dto: DialysisPrescriptionDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DialysisPrescriptionView {
    val session = findSession(sessionId, hospitalId)
    if (session.status == "completed" || session.status == "cancelled") {
      throw IllegalArgumentException("DIALYSIS_SESSION_LOCKED")
    }
    dto.ufGoalMl?.let { if (it < 0) throw IllegalArgumentException("DIALYSIS_UF_GOAL_INVALID") }
    dto.durationMin?.let { if (it <= 0) throw IllegalArgumentException("DIALYSIS_DURATION_INVALID") }
    val existing = prescriptionRepository.findFirstBySessionIdOrderByCreatedAtDesc(sessionId)
    val rx =
      existing
        ?: DialysisPrescription(
          hospitalId = session.hospitalId,
          sessionId = sessionId,
          patientId = session.patientId,
        ).also { it.createdBy = actorId }
    dto.bloodFlowMlMin?.let { rx.bloodFlowMlMin = it }
    dto.dialysateFlowMlMin?.let { rx.dialysateFlowMlMin = it }
    dto.dialysateTempC?.let { rx.dialysateTempC = it }
    dto.dialysateConcentration?.let { rx.dialysateConcentration = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.durationMin?.let { rx.durationMin = it }
    dto.ufGoalMl?.let { rx.ufGoalMl = it }
    dto.ufRateMlHr?.let { rx.ufRateMlHr = it }
    dto.anticoagulation?.let { rx.anticoagulation = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.heparinDoseUnits?.let { rx.heparinDoseUnits = it }
    dto.dialyzerName?.let { rx.dialyzerName = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.notes?.let { rx.notes = it.trim().takeIf { v -> v.isNotEmpty() } }
    rx.prescribedBy = actorId
    rx.prescribedAt = Instant.now()
    rx.updatedBy = actorId
    // A prescription UF goal becomes the session goal unless one was already set.
    if (rx.ufGoalMl != null && session.ufGoalMl == null) {
      session.ufGoalMl = rx.ufGoalMl
      session.updatedBy = actorId
      sessionRepository.save(session)
    }
    return DialysisPrescriptionView.from(prescriptionRepository.save(rx))
  }

  @Transactional(readOnly = true)
  fun getPrescription(
    sessionId: UUID,
    hospitalId: UUID?,
  ): DialysisPrescriptionView {
    findSession(sessionId, hospitalId)
    val rx =
      prescriptionRepository.findFirstBySessionIdOrderByCreatedAtDesc(sessionId)
        ?: throw IllegalArgumentException("DIALYSIS_PRESCRIPTION_NOT_FOUND")
    return DialysisPrescriptionView.from(rx)
  }

  // -- medications during session --

  @Transactional
  fun addMedication(
    sessionId: UUID,
    dto: DialysisMedicationCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DialysisMedicationView {
    val session = findSession(sessionId, hospitalId)
    if (session.status == "completed" || session.status == "cancelled") {
      throw IllegalArgumentException("DIALYSIS_SESSION_LOCKED")
    }
    val drugName = dto.drugName?.trim()?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("DIALYSIS_MED_DRUG_REQUIRED")
    val med =
      medicationRepository.save(
        DialysisSessionMedication(
          hospitalId = session.hospitalId,
          sessionId = sessionId,
          patientId = session.patientId,
          drugName = drugName,
          dose = dto.dose?.trim()?.takeIf { it.isNotEmpty() },
          route = dto.route?.trim()?.takeIf { it.isNotEmpty() },
          givenAt = dto.givenAt ?: Instant.now(),
          administeredBy = actorId,
          notes = dto.notes?.trim()?.takeIf { it.isNotEmpty() },
        ).also { it.createdBy = actorId },
      )
    return DialysisMedicationView.from(med)
  }

  @Transactional(readOnly = true)
  fun listMedications(
    sessionId: UUID,
    hospitalId: UUID?,
  ): List<DialysisMedicationView> {
    findSession(sessionId, hospitalId)
    return medicationRepository.findBySessionIdOrderByGivenAtAsc(sessionId).map { DialysisMedicationView.from(it) }
  }

  // -- complications --

  @Transactional
  fun addComplication(
    sessionId: UUID,
    dto: DialysisComplicationCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DialysisComplicationView {
    val session = findSession(sessionId, hospitalId)
    if (session.status == "cancelled") throw IllegalArgumentException("DIALYSIS_SESSION_LOCKED")
    val type =
      dto.complicationType
        ?.trim()
        ?.lowercase()
        ?.takeIf { it.isNotEmpty() }
        ?: throw IllegalArgumentException("DIALYSIS_COMPLICATION_TYPE_REQUIRED")
    val severity =
      (dto.severity?.trim()?.lowercase() ?: "mild").also {
        if (it !in SEVERITIES) throw IllegalArgumentException("DIALYSIS_INVALID_SEVERITY")
      }
    val complication =
      complicationRepository.save(
        DialysisComplication(
          hospitalId = session.hospitalId,
          sessionId = sessionId,
          patientId = session.patientId,
          complicationType = type,
          severity = severity,
          description = dto.description?.trim()?.takeIf { it.isNotEmpty() },
          actionTaken = dto.actionTaken?.trim()?.takeIf { it.isNotEmpty() },
          occurredAt = dto.occurredAt ?: Instant.now(),
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return DialysisComplicationView.from(complication)
  }

  @Transactional(readOnly = true)
  fun listComplications(
    sessionId: UUID,
    hospitalId: UUID?,
  ): List<DialysisComplicationView> {
    findSession(sessionId, hospitalId)
    return complicationRepository.findBySessionIdOrderByOccurredAtDesc(sessionId).map { DialysisComplicationView.from(it) }
  }

  // -- consumables -> billing charge capture --

  @Transactional
  fun addConsumable(
    sessionId: UUID,
    dto: DialysisConsumableCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DialysisConsumableView {
    val session = findSession(sessionId, hospitalId)
    if (session.status == "cancelled") throw IllegalArgumentException("DIALYSIS_SESSION_LOCKED")
    val name = dto.name?.trim()?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("DIALYSIS_CONSUMABLE_NAME_REQUIRED")
    val quantity = dto.quantity ?: 1
    if (quantity <= 0) throw IllegalArgumentException("DIALYSIS_CONSUMABLE_QUANTITY_INVALID")
    dto.unitPriceInr?.let { if (it.signum() < 0) throw IllegalArgumentException("DIALYSIS_CONSUMABLE_PRICE_INVALID") }
    val eventId = UUID.randomUUID()
    val saved =
      consumableRepository.save(
        DialysisConsumable(
          hospitalId = session.hospitalId,
          sessionId = sessionId,
          patientId = session.patientId,
          name = name,
          quantity = quantity,
          unitPriceInr = dto.unitPriceInr,
          chargeEventId = eventId,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = eventId,
        eventType = "billing.chargeable_performed",
        occurredAt = Instant.now(),
        source = "dialysis-service",
        entityType = "dialysis-session",
        entityId = sessionId,
        hospitalId = session.hospitalId,
        payload =
          mapOf(
            "orderNumber" to sessionId.toString(),
            "patientId" to session.patientId.toString(),
            "chargeCategory" to "PROCEDURE",
            "tests" to listOf(mapOf("testCode" to "DIALYSIS-CONSUMABLE", "testName" to name, "quantity" to quantity)),
          ),
        recipientIds = emptyList(),
      ),
    )
    return DialysisConsumableView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listConsumables(
    sessionId: UUID,
    hospitalId: UUID?,
  ): List<DialysisConsumableView> {
    findSession(sessionId, hospitalId)
    return consumableRepository.findBySessionIdOrderByRecordedAtDesc(sessionId).map { DialysisConsumableView.from(it) }
  }

  // -- helpers --

  private fun findProfile(
    id: UUID,
    hospitalId: UUID?,
  ): DialysisPatientProfile {
    val profile = profileRepository.findById(id).orElseThrow { IllegalArgumentException("DIALYSIS_PROFILE_NOT_FOUND") }
    requireSameHospital(hospitalId, profile.hospitalId)
    return profile
  }

  private fun findSession(
    id: UUID,
    hospitalId: UUID?,
  ): DialysisSession {
    val session = sessionRepository.findById(id).orElseThrow { IllegalArgumentException("DIALYSIS_SESSION_NOT_FOUND") }
    requireSameHospital(hospitalId, session.hospitalId)
    return session
  }

  private fun normalizeAccessType(raw: String?): String {
    val value =
      raw
        ?.trim()
        ?.lowercase()
        ?.takeIf { it.isNotEmpty() }
        ?: throw IllegalArgumentException("DIALYSIS_ACCESS_TYPE_REQUIRED")
    if (value !in ACCESS_TYPES) throw IllegalArgumentException("DIALYSIS_INVALID_ACCESS_TYPE")
    return value
  }

  private fun normalizeHepatitisStatus(raw: String): String {
    val value = raw.trim().lowercase()
    if (value !in HEPATITIS_STATUSES) throw IllegalArgumentException("DIALYSIS_INVALID_HEPATITIS_STATUS")
    return value
  }

  private fun normalizeShift(raw: String?): String? {
    val value = raw?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
    if (value !in SHIFTS) throw IllegalArgumentException("DIALYSIS_INVALID_SHIFT")
    return value
  }

  companion object {
    val ACCESS_TYPES = setOf("avf", "avg", "cvc", "permcath", "pd_catheter", "other")
    val HEPATITIS_STATUSES = setOf("negative", "hbsag_positive", "hcv_positive", "both_positive", "unknown")
    val PROFILE_STATUSES = setOf("active", "inactive", "transferred")
    val SESSION_STATUSES = setOf("scheduled", "in_progress", "completed", "cancelled")
    val VITALS_PHASES = setOf("pre", "post", "intra")
    val SHIFTS = setOf("morning", "evening", "night")
    val SEVERITIES = setOf("mild", "moderate", "severe")
  }
}
