package com.squamed.core.dialysisops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.dialysisops.api.DialysisAccessCreateDto
import com.squamed.core.dialysisops.api.DialysisAccessStatusDto
import com.squamed.core.dialysisops.api.DialysisAccessView
import com.squamed.core.dialysisops.api.DialysisLabCreateDto
import com.squamed.core.dialysisops.api.DialysisLabView
import com.squamed.core.dialysisops.api.DialysisOpsSummaryView
import com.squamed.core.dialysisops.api.DialysisPrescriptionCreateDto
import com.squamed.core.dialysisops.api.DialysisPrescriptionStatusDto
import com.squamed.core.dialysisops.api.DialysisPrescriptionView
import com.squamed.core.dialysisops.api.DialysisSessionCreateDto
import com.squamed.core.dialysisops.api.DialysisSessionStatusDto
import com.squamed.core.dialysisops.api.DialysisSessionView
import com.squamed.core.dialysisops.api.DialysisWaterQualityCreateDto
import com.squamed.core.dialysisops.api.DialysisWaterQualityStatusDto
import com.squamed.core.dialysisops.api.DialysisWaterQualityView
import com.squamed.core.dialysisops.domain.DialysisAccess
import com.squamed.core.dialysisops.domain.DialysisLab
import com.squamed.core.dialysisops.domain.DialysisOpsPrescription
import com.squamed.core.dialysisops.domain.DialysisOpsSession
import com.squamed.core.dialysisops.domain.DialysisWaterQuality
import com.squamed.core.dialysisops.repository.DialysisAccessRepository
import com.squamed.core.dialysisops.repository.DialysisLabRepository
import com.squamed.core.dialysisops.repository.DialysisOpsPrescriptionRepository
import com.squamed.core.dialysisops.repository.DialysisOpsSessionRepository
import com.squamed.core.dialysisops.repository.DialysisOpsWaterQualityRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class DialysisOpsService(
  private val sessionRepository: DialysisOpsSessionRepository,
  private val prescriptionRepository: DialysisOpsPrescriptionRepository,
  private val waterQualityRepository: DialysisOpsWaterQualityRepository,
  private val accessRepository: DialysisAccessRepository,
  private val labRepository: DialysisLabRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  // -- sessions --

  @Transactional(readOnly = true)
  fun listSessions(
    patientId: UUID?,
    status: String?,
    from: LocalDate?,
    to: LocalDate?,
    hospitalId: UUID?,
  ): List<DialysisSessionView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in SESSION_STATUSES) {
      throw IllegalArgumentException("DIALYSIS_OPS_SESSION_STATUS_INVALID")
    }
    if (from != null && to != null && to.isBefore(from)) throw IllegalArgumentException("DIALYSIS_OPS_DATE_RANGE_INVALID")
    return sessionRepository.search(hospitalId, patientId, normalizedStatus, from, to).map { DialysisSessionView.from(it) }
  }

  @Transactional
  fun createSession(
    dto: DialysisSessionCreateDto,
    actorId: UUID,
  ): DialysisSessionView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIALYSIS_OPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("DIALYSIS_OPS_PATIENT_REQUIRED")
    val shift = norm(dto.shift) ?: throw IllegalArgumentException("DIALYSIS_OPS_SHIFT_REQUIRED")
    if (shift !in SHIFTS) throw IllegalArgumentException("DIALYSIS_OPS_SHIFT_INVALID")
    val accessType = norm(dto.accessType) ?: throw IllegalArgumentException("DIALYSIS_OPS_ACCESS_TYPE_REQUIRED")
    if (accessType !in ACCESS_TYPES) throw IllegalArgumentException("DIALYSIS_OPS_ACCESS_TYPE_INVALID")
    dto.preWeightKg?.let { if (it <= 0.0) throw IllegalArgumentException("DIALYSIS_OPS_PRE_WEIGHT_INVALID") }
    dto.postWeightKg?.let { if (it <= 0.0) throw IllegalArgumentException("DIALYSIS_OPS_POST_WEIGHT_INVALID") }
    validateBp(dto.preBpSys, "DIALYSIS_OPS_PRE_BP_SYS_INVALID")
    validateBp(dto.preBpDia, "DIALYSIS_OPS_PRE_BP_DIA_INVALID")
    validateBp(dto.postBpSys, "DIALYSIS_OPS_POST_BP_SYS_INVALID")
    validateBp(dto.postBpDia, "DIALYSIS_OPS_POST_BP_DIA_INVALID")
    dto.ufGoalMl?.let { if (it < 0) throw IllegalArgumentException("DIALYSIS_OPS_UF_GOAL_INVALID") }
    dto.ufAchievedMl?.let { if (it < 0) throw IllegalArgumentException("DIALYSIS_OPS_UF_ACHIEVED_INVALID") }
    dto.bloodFlowMlMin?.let { if (it !in 0..2000) throw IllegalArgumentException("DIALYSIS_OPS_BLOOD_FLOW_INVALID") }
    dto.dialysateFlowMlMin?.let { if (it !in 0..3000) throw IllegalArgumentException("DIALYSIS_OPS_DIALYSATE_FLOW_INVALID") }
    dto.durationMin?.let { if (it !in 1..1440) throw IllegalArgumentException("DIALYSIS_OPS_DURATION_INVALID") }
    dto.dialyzerReuseCount?.let { if (it < 0) throw IllegalArgumentException("DIALYSIS_OPS_REUSE_COUNT_INVALID") }
    val row =
      sessionRepository.save(
        DialysisOpsSession(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          sessionDate = dto.sessionDate ?: LocalDate.now(),
          shift = shift,
          preWeightKg = dto.preWeightKg,
          postWeightKg = dto.postWeightKg,
          preBpSys = dto.preBpSys,
          preBpDia = dto.preBpDia,
          postBpSys = dto.postBpSys,
          postBpDia = dto.postBpDia,
          ufGoalMl = dto.ufGoalMl,
          ufAchievedMl = dto.ufAchievedMl,
          bloodFlowMlMin = dto.bloodFlowMlMin,
          dialysateFlowMlMin = dto.dialysateFlowMlMin,
          durationMin = dto.durationMin,
          accessType = accessType,
          dialyzerReuseCount = dto.dialyzerReuseCount,
          status = "SCHEDULED",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return DialysisSessionView.from(row)
  }

  @Transactional
  fun updateSessionStatus(
    id: UUID,
    dto: DialysisSessionStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DialysisSessionView {
    val row = sessionRepository.findById(id).orElseThrow { IllegalArgumentException("DIALYSIS_OPS_SESSION_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("DIALYSIS_OPS_SESSION_STATUS_REQUIRED")
    if (status !in SESSION_STATUSES) throw IllegalArgumentException("DIALYSIS_OPS_SESSION_STATUS_INVALID")
    val previous = row.status
    row.status = status
    row.updatedBy = actorId
    val saved = sessionRepository.save(row)
    if (status == "COMPLETED" && previous != "COMPLETED") {
      eventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "dialysisops.session_completed",
          occurredAt = Instant.now(),
          source = "dialysis-ops-service",
          entityType = "dialysis_session",
          entityId = saved.id,
          hospitalId = saved.hospitalId,
          payload =
            mapOf(
              "sessionId" to saved.id,
              "patientId" to saved.patientId,
              "sessionDate" to saved.sessionDate.toString(),
              "shift" to saved.shift,
              "location" to "DIALYSIS",
            ),
        ),
      )
    }
    return DialysisSessionView.from(saved)
  }

  // -- prescriptions --

  @Transactional(readOnly = true)
  fun listPrescriptions(
    patientId: UUID?,
    active: Boolean?,
    hospitalId: UUID?,
  ): List<DialysisPrescriptionView> = prescriptionRepository.search(hospitalId, patientId, active).map { DialysisPrescriptionView.from(it) }

  @Transactional
  fun createPrescription(
    dto: DialysisPrescriptionCreateDto,
    actorId: UUID,
  ): DialysisPrescriptionView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIALYSIS_OPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("DIALYSIS_OPS_PATIENT_REQUIRED")
    dto.dryWeightKg?.let { if (it <= 0.0) throw IllegalArgumentException("DIALYSIS_OPS_DRY_WEIGHT_INVALID") }
    dto.dialysatePotassium?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_POTASSIUM_INVALID") }
    dto.dialysateCalcium?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_CALCIUM_INVALID") }
    dto.dialysateBicarbonate?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_BICARBONATE_INVALID") }
    dto.bloodFlowMlMin?.let { if (it !in 0..2000) throw IllegalArgumentException("DIALYSIS_OPS_BLOOD_FLOW_INVALID") }
    dto.durationMin?.let { if (it !in 1..1440) throw IllegalArgumentException("DIALYSIS_OPS_DURATION_INVALID") }
    dto.targetUfMl?.let { if (it < 0) throw IllegalArgumentException("DIALYSIS_OPS_TARGET_UF_INVALID") }
    val row =
      prescriptionRepository.save(
        DialysisOpsPrescription(
          hospitalId = hospitalId,
          patientId = patientId,
          dryWeightKg = dto.dryWeightKg,
          dialysatePotassium = dto.dialysatePotassium,
          dialysateCalcium = dto.dialysateCalcium,
          dialysateBicarbonate = dto.dialysateBicarbonate,
          bloodFlowMlMin = dto.bloodFlowMlMin,
          durationMin = dto.durationMin,
          dialyzerType = dto.dialyzerType?.trim()?.ifEmpty { null },
          targetUfMl = dto.targetUfMl,
          active = dto.active ?: true,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return DialysisPrescriptionView.from(row)
  }

  @Transactional
  fun updatePrescriptionStatus(
    id: UUID,
    dto: DialysisPrescriptionStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DialysisPrescriptionView {
    val row = prescriptionRepository.findById(id).orElseThrow { IllegalArgumentException("DIALYSIS_OPS_PRESCRIPTION_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val active =
      when {
        dto.active != null -> dto.active
        norm(dto.status) == "ACTIVE" -> true
        norm(dto.status) == "INACTIVE" -> false
        norm(dto.status) != null -> throw IllegalArgumentException("DIALYSIS_OPS_PRESCRIPTION_STATUS_INVALID")
        else -> throw IllegalArgumentException("DIALYSIS_OPS_PRESCRIPTION_STATUS_REQUIRED")
      }
    row.active = active
    row.updatedBy = actorId
    return DialysisPrescriptionView.from(prescriptionRepository.save(row))
  }

  // -- water quality --

  @Transactional(readOnly = true)
  fun listWaterQuality(
    status: String?,
    from: LocalDate?,
    to: LocalDate?,
    hospitalId: UUID?,
  ): List<DialysisWaterQualityView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in WATER_STATUSES) {
      throw IllegalArgumentException("DIALYSIS_OPS_WATER_STATUS_INVALID")
    }
    if (from != null && to != null && to.isBefore(from)) throw IllegalArgumentException("DIALYSIS_OPS_DATE_RANGE_INVALID")
    return waterQualityRepository.search(hospitalId, normalizedStatus, from, to).map { DialysisWaterQualityView.from(it) }
  }

  @Transactional
  fun createWaterQuality(
    dto: DialysisWaterQualityCreateDto,
    actorId: UUID,
  ): DialysisWaterQualityView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIALYSIS_OPS_HOSPITAL_REQUIRED")
    val samplePoint = dto.samplePoint?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("DIALYSIS_OPS_SAMPLE_POINT_REQUIRED")
    val status = norm(dto.status) ?: "PENDING"
    if (status !in WATER_STATUSES) throw IllegalArgumentException("DIALYSIS_OPS_WATER_STATUS_INVALID")
    dto.totalChlorineMgL?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_CHLORINE_INVALID") }
    dto.hardnessMgL?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_HARDNESS_INVALID") }
    dto.bacterialCfuMl?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_BACTERIAL_INVALID") }
    dto.endotoxinEuMl?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_ENDOTOXIN_INVALID") }
    val row =
      waterQualityRepository.save(
        DialysisWaterQuality(
          hospitalId = hospitalId,
          testDate = dto.testDate ?: LocalDate.now(),
          samplePoint = samplePoint,
          totalChlorineMgL = dto.totalChlorineMgL,
          hardnessMgL = dto.hardnessMgL,
          bacterialCfuMl = dto.bacterialCfuMl,
          endotoxinEuMl = dto.endotoxinEuMl,
          status = status,
          actionTaken = dto.actionTaken?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    if (status == "FAIL") publishWaterQualityFailed(row)
    return DialysisWaterQualityView.from(row)
  }

  @Transactional
  fun updateWaterQualityStatus(
    id: UUID,
    dto: DialysisWaterQualityStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DialysisWaterQualityView {
    val row = waterQualityRepository.findById(id).orElseThrow { IllegalArgumentException("DIALYSIS_OPS_WATER_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("DIALYSIS_OPS_WATER_STATUS_REQUIRED")
    if (status !in WATER_STATUSES) throw IllegalArgumentException("DIALYSIS_OPS_WATER_STATUS_INVALID")
    val previous = row.status
    row.status = status
    row.updatedBy = actorId
    val saved = waterQualityRepository.save(row)
    if (status == "FAIL" && previous != "FAIL") publishWaterQualityFailed(saved)
    return DialysisWaterQualityView.from(saved)
  }

  private fun publishWaterQualityFailed(row: DialysisWaterQuality) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "dialysisops.water_quality_failed",
        occurredAt = Instant.now(),
        source = "dialysis-ops-service",
        entityType = "dialysis_water_quality",
        entityId = row.id,
        hospitalId = row.hospitalId,
        payload =
          mapOf(
            "waterQualityId" to row.id,
            "samplePoint" to row.samplePoint,
            "testDate" to row.testDate.toString(),
            "status" to row.status,
            "location" to "DIALYSIS",
          ),
      ),
    )
  }

  // -- vascular access --

  @Transactional(readOnly = true)
  fun listAccess(
    patientId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<DialysisAccessView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in ACCESS_STATUSES) {
      throw IllegalArgumentException("DIALYSIS_OPS_ACCESS_STATUS_INVALID")
    }
    return accessRepository.search(hospitalId, patientId, normalizedStatus).map { DialysisAccessView.from(it) }
  }

  @Transactional
  fun createAccess(
    dto: DialysisAccessCreateDto,
    actorId: UUID,
  ): DialysisAccessView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIALYSIS_OPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("DIALYSIS_OPS_PATIENT_REQUIRED")
    val accessType = norm(dto.accessType) ?: throw IllegalArgumentException("DIALYSIS_OPS_ACCESS_TYPE_REQUIRED")
    if (accessType !in ACCESS_TYPES) throw IllegalArgumentException("DIALYSIS_OPS_ACCESS_TYPE_INVALID")
    val status = norm(dto.status) ?: "ACTIVE"
    if (status !in ACCESS_STATUSES) throw IllegalArgumentException("DIALYSIS_OPS_ACCESS_STATUS_INVALID")
    val row =
      accessRepository.save(
        DialysisAccess(
          hospitalId = hospitalId,
          patientId = patientId,
          accessType = accessType,
          site = dto.site?.trim()?.ifEmpty { null },
          createdDate = dto.createdDate ?: LocalDate.now(),
          status = status,
          lastCannulationDate = dto.lastCannulationDate,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return DialysisAccessView.from(row)
  }

  @Transactional
  fun updateAccessStatus(
    id: UUID,
    dto: DialysisAccessStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DialysisAccessView {
    val row = accessRepository.findById(id).orElseThrow { IllegalArgumentException("DIALYSIS_OPS_ACCESS_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("DIALYSIS_OPS_ACCESS_STATUS_REQUIRED")
    if (status !in ACCESS_STATUSES) throw IllegalArgumentException("DIALYSIS_OPS_ACCESS_STATUS_INVALID")
    row.status = status
    row.updatedBy = actorId
    return DialysisAccessView.from(accessRepository.save(row))
  }

  // -- labs --

  @Transactional(readOnly = true)
  fun listLabs(
    patientId: UUID?,
    from: LocalDate?,
    to: LocalDate?,
    hospitalId: UUID?,
  ): List<DialysisLabView> {
    if (from != null && to != null && to.isBefore(from)) throw IllegalArgumentException("DIALYSIS_OPS_DATE_RANGE_INVALID")
    return labRepository.search(hospitalId, patientId, from, to).map { DialysisLabView.from(it) }
  }

  @Transactional
  fun createLab(
    dto: DialysisLabCreateDto,
    actorId: UUID,
  ): DialysisLabView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIALYSIS_OPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("DIALYSIS_OPS_PATIENT_REQUIRED")
    dto.hemoglobinGDl?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_HEMOGLOBIN_INVALID") }
    dto.potassiumMeqL?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_LAB_POTASSIUM_INVALID") }
    dto.creatinineMgDl?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_CREATININE_INVALID") }
    dto.ureaMgDl?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_UREA_INVALID") }
    dto.albuminGDl?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_ALBUMIN_INVALID") }
    dto.calciumMgDl?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_LAB_CALCIUM_INVALID") }
    dto.phosphorusMgDl?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_PHOSPHORUS_INVALID") }
    dto.pthPgMl?.let { if (it < 0.0) throw IllegalArgumentException("DIALYSIS_OPS_PTH_INVALID") }
    val row =
      labRepository.save(
        DialysisLab(
          hospitalId = hospitalId,
          patientId = patientId,
          sessionId = dto.sessionId,
          testDate = dto.testDate ?: LocalDate.now(),
          hemoglobinGDl = dto.hemoglobinGDl,
          potassiumMeqL = dto.potassiumMeqL,
          creatinineMgDl = dto.creatinineMgDl,
          ureaMgDl = dto.ureaMgDl,
          albuminGDl = dto.albuminGDl,
          calciumMgDl = dto.calciumMgDl,
          phosphorusMgDl = dto.phosphorusMgDl,
          pthPgMl = dto.pthPgMl,
          epoDose = dto.epoDose?.trim()?.ifEmpty { null },
          ironDose = dto.ironDose?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return DialysisLabView.from(row)
  }

  // -- summary --

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): DialysisOpsSummaryView {
    val today = LocalDate.now()
    return DialysisOpsSummaryView(
      sessionsToday = sessionRepository.countOnDate(hospitalId, today),
      completedToday = sessionRepository.countCompletedOnDate(hospitalId, today),
      activePrescriptions = prescriptionRepository.countActive(hospitalId),
      waterQualityFails = waterQualityRepository.countFails(hospitalId),
      activeAccesses = accessRepository.countActive(hospitalId),
    )
  }

  private fun validateBp(
    value: Int?,
    code: String,
  ) {
    value?.let { if (it !in 0..300) throw IllegalArgumentException(code) }
  }

  private fun norm(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  companion object {
    val SHIFTS = setOf("MORNING", "EVENING", "NIGHT")
    val ACCESS_TYPES = setOf("AV_FISTULA", "AV_GRAFT", "CATHETER")
    val SESSION_STATUSES = setOf("SCHEDULED", "IN_PROGRESS", "COMPLETED", "CANCELLED")
    val WATER_STATUSES = setOf("PASS", "FAIL", "PENDING")
    val ACCESS_STATUSES = setOf("ACTIVE", "FAILED", "THROMBOSED", "REVISED")
  }
}
