package com.squamed.core.programops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.programops.api.FollowupCreateDto
import com.squamed.core.programops.api.FollowupStatusDto
import com.squamed.core.programops.api.FollowupView
import com.squamed.core.programops.api.ImmunizationCreateDto
import com.squamed.core.programops.api.ImmunizationStatusDto
import com.squamed.core.programops.api.ImmunizationView
import com.squamed.core.programops.api.NcdCreateDto
import com.squamed.core.programops.api.NcdStatusDto
import com.squamed.core.programops.api.NcdView
import com.squamed.core.programops.api.NtepCreateDto
import com.squamed.core.programops.api.NtepStatusDto
import com.squamed.core.programops.api.NtepView
import com.squamed.core.programops.api.ProgramOpsSummaryView
import com.squamed.core.programops.api.SickleThalCreateDto
import com.squamed.core.programops.api.SickleThalStatusDto
import com.squamed.core.programops.api.SickleThalView
import com.squamed.core.programops.api.TeleManasCreateDto
import com.squamed.core.programops.api.TeleManasStatusDto
import com.squamed.core.programops.api.TeleManasView
import com.squamed.core.programops.domain.ImmunizationRecord
import com.squamed.core.programops.domain.NcdScreening
import com.squamed.core.programops.domain.NtepTreatment
import com.squamed.core.programops.domain.ProgramFollowupTask
import com.squamed.core.programops.domain.SickleThalassemiaFollowup
import com.squamed.core.programops.domain.TeleManasReferral
import com.squamed.core.programops.repository.ImmunizationRecordRepository
import com.squamed.core.programops.repository.NcdScreeningRepository
import com.squamed.core.programops.repository.NtepTreatmentRepository
import com.squamed.core.programops.repository.ProgramFollowupTaskRepository
import com.squamed.core.programops.repository.SickleThalassemiaFollowupRepository
import com.squamed.core.programops.repository.TeleManasReferralRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class ProgramOpsService(
  private val immunizationRepository: ImmunizationRecordRepository,
  private val followupRepository: ProgramFollowupTaskRepository,
  private val ntepRepository: NtepTreatmentRepository,
  private val ncdRepository: NcdScreeningRepository,
  private val teleManasRepository: TeleManasReferralRepository,
  private val sickleThalRepository: SickleThalassemiaFollowupRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  @Transactional(readOnly = true)
  fun listImmunizations(
    patientId: UUID?,
    status: String?,
    vaccineCode: String?,
    hospitalId: UUID?,
  ): List<ImmunizationView> {
    val normalizedStatus = normalize(status)
    if (normalizedStatus != null && normalizedStatus !in IMMUNIZATION_STATUSES) {
      throw IllegalArgumentException("PROGRAMOPS_IMMUNIZATION_STATUS_INVALID")
    }
    val normalizedCode = vaccineCode?.trim()?.uppercase()?.ifEmpty { null }
    return immunizationRepository
      .search(hospitalId, patientId, normalizedStatus, normalizedCode)
      .map { ImmunizationView.from(it) }
  }

  @Transactional
  fun createImmunization(
    dto: ImmunizationCreateDto,
    actorId: UUID?,
  ): ImmunizationView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("PROGRAMOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("PROGRAMOPS_PATIENT_REQUIRED")
    val vaccineCode = requiredUpper(dto.vaccineCode, "PROGRAMOPS_VACCINE_CODE_REQUIRED")
    val vaccineName = required(dto.vaccineName, "PROGRAMOPS_VACCINE_NAME_REQUIRED")
    val doseNumber = dto.doseNumber ?: 1
    if (doseNumber < 1) throw IllegalArgumentException("PROGRAMOPS_DOSE_INVALID")
    val status = normalize(dto.status) ?: "DUE"
    if (status !in IMMUNIZATION_STATUSES) throw IllegalArgumentException("PROGRAMOPS_IMMUNIZATION_STATUS_INVALID")
    val row =
      immunizationRepository.save(
        ImmunizationRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          vaccineCode = vaccineCode,
          vaccineName = vaccineName,
          doseNumber = doseNumber,
          administeredDate = dto.administeredDate,
          batchNumber = dto.batchNumber?.trim()?.ifEmpty { null },
          administeredBy = dto.administeredBy,
          nextDueDate = dto.nextDueDate,
          status = status,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    if (status == "DUE" || status == "OVERDUE") {
      publishFollowupDue(
        hospitalId = row.hospitalId,
        entityType = "immunization_record",
        entityId = row.id,
        actorId = actorId,
        payload =
          mapOf(
            "patientId" to row.patientId.toString(),
            "vaccineCode" to row.vaccineCode,
            "doseNumber" to row.doseNumber,
            "nextDueDate" to row.nextDueDate?.toString(),
            "status" to row.status,
            "location" to "PUBLIC_HEALTH",
          ),
      )
    }
    return ImmunizationView.from(row)
  }

  @Transactional
  fun updateImmunizationStatus(
    id: UUID,
    dto: ImmunizationStatusDto,
    actorId: UUID?,
    hospitalId: UUID?,
  ): ImmunizationView {
    val row =
      immunizationRepository.findById(id).orElseThrow {
        IllegalArgumentException("PROGRAMOPS_IMMUNIZATION_NOT_FOUND")
      }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = requiredUpper(dto.status, "PROGRAMOPS_IMMUNIZATION_STATUS_REQUIRED")
    if (status !in IMMUNIZATION_STATUSES) throw IllegalArgumentException("PROGRAMOPS_IMMUNIZATION_STATUS_INVALID")
    val wasDue = row.status == "DUE" || row.status == "OVERDUE"
    row.status = status
    dto.administeredDate?.let { row.administeredDate = it }
    if (status == "ADMINISTERED" && row.administeredDate == null) row.administeredDate = LocalDate.now()
    dto.nextDueDate?.let { row.nextDueDate = it }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    immunizationRepository.save(row)
    if ((status == "DUE" || status == "OVERDUE") && (!wasDue || status == "OVERDUE")) {
      publishFollowupDue(
        hospitalId = row.hospitalId,
        entityType = "immunization_record",
        entityId = row.id,
        actorId = actorId,
        payload =
          mapOf(
            "patientId" to row.patientId.toString(),
            "vaccineCode" to row.vaccineCode,
            "doseNumber" to row.doseNumber,
            "nextDueDate" to row.nextDueDate?.toString(),
            "status" to row.status,
            "location" to "PUBLIC_HEALTH",
          ),
      )
    }
    return ImmunizationView.from(row)
  }

  @Transactional(readOnly = true)
  fun listFollowups(
    programCode: String?,
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<FollowupView> {
    val normalizedProgram = normalize(programCode)
    if (normalizedProgram != null && normalizedProgram !in PROGRAM_CODES) {
      throw IllegalArgumentException("PROGRAMOPS_PROGRAM_CODE_INVALID")
    }
    val normalizedStatus = normalize(status)
    if (normalizedStatus != null && normalizedStatus !in FOLLOWUP_STATUSES) {
      throw IllegalArgumentException("PROGRAMOPS_FOLLOWUP_STATUS_INVALID")
    }
    return followupRepository
      .search(hospitalId, normalizedProgram, normalizedStatus, patientId)
      .map { FollowupView.from(it) }
  }

  @Transactional
  fun createFollowup(
    dto: FollowupCreateDto,
    actorId: UUID?,
  ): FollowupView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("PROGRAMOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("PROGRAMOPS_PATIENT_REQUIRED")
    val programCode = requiredUpper(dto.programCode, "PROGRAMOPS_PROGRAM_CODE_REQUIRED")
    if (programCode !in PROGRAM_CODES) throw IllegalArgumentException("PROGRAMOPS_PROGRAM_CODE_INVALID")
    val taskType = requiredUpper(dto.taskType, "PROGRAMOPS_TASK_TYPE_REQUIRED")
    if (taskType !in TASK_TYPES) throw IllegalArgumentException("PROGRAMOPS_TASK_TYPE_INVALID")
    val row =
      followupRepository.save(
        ProgramFollowupTask(
          hospitalId = hospitalId,
          patientId = patientId,
          programCode = programCode,
          taskType = taskType,
          dueDate = dto.dueDate,
          status = "OPEN",
          assignedTo = dto.assignedTo,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    publishFollowupDue(
      hospitalId = row.hospitalId,
      entityType = "program_followup_task",
      entityId = row.id,
      actorId = actorId,
      payload =
        mapOf(
          "patientId" to row.patientId.toString(),
          "programCode" to row.programCode,
          "taskType" to row.taskType,
          "dueDate" to row.dueDate?.toString(),
          "status" to row.status,
          "location" to "PUBLIC_HEALTH",
        ),
    )
    return FollowupView.from(row)
  }

  @Transactional
  fun updateFollowupStatus(
    id: UUID,
    dto: FollowupStatusDto,
    actorId: UUID?,
    hospitalId: UUID?,
  ): FollowupView {
    val row =
      followupRepository.findById(id).orElseThrow {
        IllegalArgumentException("PROGRAMOPS_FOLLOWUP_NOT_FOUND")
      }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = requiredUpper(dto.status, "PROGRAMOPS_FOLLOWUP_STATUS_REQUIRED")
    if (status !in FOLLOWUP_STATUSES) throw IllegalArgumentException("PROGRAMOPS_FOLLOWUP_STATUS_INVALID")
    row.status = status
    dto.assignedTo?.let { row.assignedTo = it }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    followupRepository.save(row)
    return FollowupView.from(row)
  }

  @Transactional(readOnly = true)
  fun listNtep(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<NtepView> {
    val normalizedStatus = normalize(status)
    if (normalizedStatus != null && normalizedStatus !in NTEP_STATUSES) {
      throw IllegalArgumentException("PROGRAMOPS_NTEP_STATUS_INVALID")
    }
    return ntepRepository.search(hospitalId, normalizedStatus, patientId).map { NtepView.from(it) }
  }

  @Transactional
  fun createNtep(
    dto: NtepCreateDto,
    actorId: UUID?,
  ): NtepView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("PROGRAMOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("PROGRAMOPS_PATIENT_REQUIRED")
    val regimen = requiredUpper(dto.regimen, "PROGRAMOPS_NTEP_REGIMEN_REQUIRED")
    if (regimen !in NTEP_REGIMENS) throw IllegalArgumentException("PROGRAMOPS_NTEP_REGIMEN_INVALID")
    val phase = requiredUpper(dto.phase, "PROGRAMOPS_NTEP_PHASE_REQUIRED")
    if (phase !in NTEP_PHASES) throw IllegalArgumentException("PROGRAMOPS_NTEP_PHASE_INVALID")
    dto.adherencePct?.let { validateAdherence(it) }
    val startDate = dto.startDate ?: LocalDate.now()
    if (dto.plannedEndDate != null && dto.plannedEndDate < startDate) {
      throw IllegalArgumentException("PROGRAMOPS_NTEP_DATES_INVALID")
    }
    val row =
      ntepRepository.save(
        NtepTreatment(
          hospitalId = hospitalId,
          patientId = patientId,
          nikshayReference = dto.nikshayReference?.trim()?.ifEmpty { null },
          regimen = regimen,
          phase = phase,
          startDate = startDate,
          plannedEndDate = dto.plannedEndDate,
          status = "ON_TREATMENT",
          adherencePct = dto.adherencePct,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    publish(
      hospitalId = row.hospitalId,
      eventType = "programops.ntep_started",
      entityType = "ntep_treatment",
      entityId = row.id,
      actorId = actorId,
      payload =
        mapOf(
          "patientId" to row.patientId.toString(),
          "nikshayReference" to row.nikshayReference,
          "regimen" to row.regimen,
          "phase" to row.phase,
          "startDate" to row.startDate.toString(),
          "status" to row.status,
          "location" to "PUBLIC_HEALTH",
        ),
    )
    return NtepView.from(row)
  }

  @Transactional
  fun updateNtepStatus(
    id: UUID,
    dto: NtepStatusDto,
    actorId: UUID?,
    hospitalId: UUID?,
  ): NtepView {
    val row = ntepRepository.findById(id).orElseThrow { IllegalArgumentException("PROGRAMOPS_NTEP_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = requiredUpper(dto.status, "PROGRAMOPS_NTEP_STATUS_REQUIRED")
    if (status !in NTEP_STATUSES) throw IllegalArgumentException("PROGRAMOPS_NTEP_STATUS_INVALID")
    dto.adherencePct?.let {
      validateAdherence(it)
      row.adherencePct = it
    }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    val wasOnTreatment = row.status == "ON_TREATMENT"
    row.status = status
    row.updatedBy = actorId
    ntepRepository.save(row)
    if (status == "ON_TREATMENT" && !wasOnTreatment) {
      publish(
        hospitalId = row.hospitalId,
        eventType = "programops.ntep_started",
        entityType = "ntep_treatment",
        entityId = row.id,
        actorId = actorId,
        payload =
          mapOf(
            "patientId" to row.patientId.toString(),
            "nikshayReference" to row.nikshayReference,
            "regimen" to row.regimen,
            "phase" to row.phase,
            "startDate" to row.startDate.toString(),
            "status" to row.status,
            "location" to "PUBLIC_HEALTH",
          ),
      )
    }
    return NtepView.from(row)
  }

  @Transactional(readOnly = true)
  fun listNcd(
    condition: String?,
    riskLevel: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<NcdView> {
    val normalizedCondition = normalize(condition)
    if (normalizedCondition != null && normalizedCondition !in NCD_CONDITIONS) {
      throw IllegalArgumentException("PROGRAMOPS_NCD_CONDITION_INVALID")
    }
    val normalizedRisk = normalize(riskLevel)
    if (normalizedRisk != null && normalizedRisk !in RISK_LEVELS) {
      throw IllegalArgumentException("PROGRAMOPS_RISK_LEVEL_INVALID")
    }
    return ncdRepository
      .search(hospitalId, normalizedCondition, normalizedRisk, patientId)
      .map { NcdView.from(it) }
  }

  @Transactional
  fun createNcd(
    dto: NcdCreateDto,
    actorId: UUID?,
  ): NcdView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("PROGRAMOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("PROGRAMOPS_PATIENT_REQUIRED")
    val condition = requiredUpper(dto.condition, "PROGRAMOPS_NCD_CONDITION_REQUIRED")
    if (condition !in NCD_CONDITIONS) throw IllegalArgumentException("PROGRAMOPS_NCD_CONDITION_INVALID")
    val riskLevel = normalize(dto.riskLevel) ?: "LOW"
    if (riskLevel !in RISK_LEVELS) throw IllegalArgumentException("PROGRAMOPS_RISK_LEVEL_INVALID")
    dto.bpSys?.let { if (it <= 0) throw IllegalArgumentException("PROGRAMOPS_BP_INVALID") }
    dto.bpDia?.let { if (it <= 0) throw IllegalArgumentException("PROGRAMOPS_BP_INVALID") }
    dto.bloodSugarMgDl?.let { if (it < 0) throw IllegalArgumentException("PROGRAMOPS_BLOOD_SUGAR_INVALID") }
    val row =
      ncdRepository.save(
        NcdScreening(
          hospitalId = hospitalId,
          patientId = patientId,
          condition = condition,
          screeningDate = dto.screeningDate ?: LocalDate.now(),
          bpSys = dto.bpSys,
          bpDia = dto.bpDia,
          bloodSugarMgDl = dto.bloodSugarMgDl,
          riskLevel = riskLevel,
          referred = dto.referred ?: false,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return NcdView.from(row)
  }

  @Transactional
  fun updateNcdStatus(
    id: UUID,
    dto: NcdStatusDto,
    actorId: UUID?,
    hospitalId: UUID?,
  ): NcdView {
    val row = ncdRepository.findById(id).orElseThrow { IllegalArgumentException("PROGRAMOPS_NCD_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val referred = dto.referred ?: throw IllegalArgumentException("PROGRAMOPS_NCD_REFERRED_REQUIRED")
    row.referred = referred
    row.updatedBy = actorId
    ncdRepository.save(row)
    return NcdView.from(row)
  }

  @Transactional(readOnly = true)
  fun listTeleManas(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<TeleManasView> {
    val normalizedStatus = normalize(status)
    if (normalizedStatus != null && normalizedStatus !in TELE_STATUSES) {
      throw IllegalArgumentException("PROGRAMOPS_TELE_STATUS_INVALID")
    }
    return teleManasRepository
      .search(hospitalId, normalizedStatus, patientId)
      .map { TeleManasView.from(it) }
  }

  @Transactional
  fun createTeleManas(
    dto: TeleManasCreateDto,
    actorId: UUID?,
  ): TeleManasView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("PROGRAMOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("PROGRAMOPS_PATIENT_REQUIRED")
    val risk = normalize(dto.riskAssessment) ?: "LOW"
    if (risk !in RISK_LEVELS) throw IllegalArgumentException("PROGRAMOPS_RISK_LEVEL_INVALID")
    val row =
      teleManasRepository.save(
        TeleManasReferral(
          hospitalId = hospitalId,
          patientId = patientId,
          reason = dto.reason?.trim()?.ifEmpty { null },
          riskAssessment = risk,
          referredAt = Instant.now(),
          status = "REFERRED",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return TeleManasView.from(row)
  }

  @Transactional
  fun updateTeleManasStatus(
    id: UUID,
    dto: TeleManasStatusDto,
    actorId: UUID?,
    hospitalId: UUID?,
  ): TeleManasView {
    val row =
      teleManasRepository.findById(id).orElseThrow {
        IllegalArgumentException("PROGRAMOPS_TELE_NOT_FOUND")
      }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = requiredUpper(dto.status, "PROGRAMOPS_TELE_STATUS_REQUIRED")
    if (status !in TELE_STATUSES) throw IllegalArgumentException("PROGRAMOPS_TELE_STATUS_INVALID")
    row.status = status
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    teleManasRepository.save(row)
    return TeleManasView.from(row)
  }

  @Transactional(readOnly = true)
  fun listSickleThal(
    condition: String?,
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<SickleThalView> {
    val normalizedCondition = normalize(condition)
    if (normalizedCondition != null && normalizedCondition !in SICKLE_CONDITIONS) {
      throw IllegalArgumentException("PROGRAMOPS_SICKLE_CONDITION_INVALID")
    }
    val normalizedStatus = normalize(status)
    if (normalizedStatus != null && normalizedStatus !in SICKLE_STATUSES) {
      throw IllegalArgumentException("PROGRAMOPS_SICKLE_STATUS_INVALID")
    }
    return sickleThalRepository
      .search(hospitalId, normalizedCondition, normalizedStatus, patientId)
      .map { SickleThalView.from(it) }
  }

  @Transactional
  fun createSickleThal(
    dto: SickleThalCreateDto,
    actorId: UUID?,
  ): SickleThalView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("PROGRAMOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("PROGRAMOPS_PATIENT_REQUIRED")
    val condition = requiredUpper(dto.condition, "PROGRAMOPS_SICKLE_CONDITION_REQUIRED")
    if (condition !in SICKLE_CONDITIONS) throw IllegalArgumentException("PROGRAMOPS_SICKLE_CONDITION_INVALID")
    val status = normalize(dto.status) ?: "STABLE"
    if (status !in SICKLE_STATUSES) throw IllegalArgumentException("PROGRAMOPS_SICKLE_STATUS_INVALID")
    dto.hemoglobinGDl?.let { if (it < 0) throw IllegalArgumentException("PROGRAMOPS_HEMOGLOBIN_INVALID") }
    val row =
      sickleThalRepository.save(
        SickleThalassemiaFollowup(
          hospitalId = hospitalId,
          patientId = patientId,
          condition = condition,
          visitDate = dto.visitDate ?: LocalDate.now(),
          hemoglobinGDl = dto.hemoglobinGDl,
          transfusionRequired = dto.transfusionRequired ?: false,
          hydroxyurea = dto.hydroxyurea ?: false,
          painCrisis = dto.painCrisis ?: false,
          status = status,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return SickleThalView.from(row)
  }

  @Transactional
  fun updateSickleThalStatus(
    id: UUID,
    dto: SickleThalStatusDto,
    actorId: UUID?,
    hospitalId: UUID?,
  ): SickleThalView {
    val row =
      sickleThalRepository.findById(id).orElseThrow {
        IllegalArgumentException("PROGRAMOPS_SICKLE_NOT_FOUND")
      }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = requiredUpper(dto.status, "PROGRAMOPS_SICKLE_STATUS_REQUIRED")
    if (status !in SICKLE_STATUSES) throw IllegalArgumentException("PROGRAMOPS_SICKLE_STATUS_INVALID")
    row.status = status
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    sickleThalRepository.save(row)
    return SickleThalView.from(row)
  }

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): ProgramOpsSummaryView =
    ProgramOpsSummaryView(
      immunizationsDue = immunizationRepository.countDue(hospitalId),
      openFollowupTasks = followupRepository.countOpen(hospitalId),
      ntepOnTreatment = ntepRepository.countOnTreatment(hospitalId),
      ncdHighRisk = ncdRepository.countHighRisk(hospitalId),
      teleManasOpen = teleManasRepository.countOpen(hospitalId),
      sickleThalUnstable = sickleThalRepository.countUnstable(hospitalId),
    )

  private fun validateAdherence(value: Int) {
    if (value !in 0..100) throw IllegalArgumentException("PROGRAMOPS_ADHERENCE_INVALID")
  }

  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun required(
    value: String?,
    code: String,
  ): String = value?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException(code)

  private fun requiredUpper(
    value: String?,
    code: String,
  ): String = normalize(value) ?: throw IllegalArgumentException(code)

  private fun publishFollowupDue(
    hospitalId: UUID,
    entityType: String,
    entityId: UUID?,
    actorId: UUID?,
    payload: Map<String, Any?>,
  ) {
    publish(
      hospitalId = hospitalId,
      eventType = "programops.followup_due",
      entityType = entityType,
      entityId = entityId,
      actorId = actorId,
      payload = payload,
    )
  }

  private fun publish(
    hospitalId: UUID,
    eventType: String,
    entityType: String,
    entityId: UUID?,
    actorId: UUID?,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "program-ops-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
        actorType = "user",
        actorId = actorId,
      ),
    )
  }

  companion object {
    val IMMUNIZATION_STATUSES = setOf("DUE", "ADMINISTERED", "OVERDUE", "REFUSED")
    val PROGRAM_CODES =
      setOf(
        "NTEP",
        "HIV_ICTC",
        "NP_NCD",
        "NMHP_TELE_MANAS",
        "PMNDP_DIALYSIS",
        "SICKLE_CELL",
        "THALASSEMIA",
        "UIP",
      )
    val TASK_TYPES = setOf("SCREENING", "REVIEW", "ADHERENCE", "COUNSELLING", "LAB", "VISIT")
    val FOLLOWUP_STATUSES = setOf("OPEN", "DONE", "MISSED", "CANCELLED")
    val NTEP_REGIMENS = setOf("CATEGORY_I", "CATEGORY_II", "MDR")
    val NTEP_PHASES = setOf("INTENSIVE", "CONTINUATION")
    val NTEP_STATUSES = setOf("ON_TREATMENT", "COMPLETED", "LOST_TO_FOLLOWUP", "FAILED")
    val NCD_CONDITIONS = setOf("HYPERTENSION", "DIABETES", "ORAL_CANCER", "BREAST_CANCER", "CERVICAL_CANCER", "COPD")
    val RISK_LEVELS = setOf("LOW", "MEDIUM", "HIGH")
    val TELE_STATUSES = setOf("REFERRED", "ACCEPTED", "COMPLETED", "CLOSED")
    val SICKLE_CONDITIONS = setOf("SICKLE_CELL", "THALASSEMIA")
    val SICKLE_STATUSES = setOf("STABLE", "UNSTABLE", "FOLLOW_UP")
  }
}
