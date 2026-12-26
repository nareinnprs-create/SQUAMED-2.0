package com.squamed.core.complianceplus.service

import com.squamed.core.complianceplus.api.CompPlusAlertDto
import com.squamed.core.complianceplus.api.CompPlusAlertRequest
import com.squamed.core.complianceplus.api.CompPlusAlertStatusRequest
import com.squamed.core.complianceplus.api.CompPlusBirthDeathReportDto
import com.squamed.core.complianceplus.api.CompPlusBirthDeathReportRequest
import com.squamed.core.complianceplus.api.CompPlusBirthDeathReportStatusRequest
import com.squamed.core.complianceplus.api.CompPlusCalendarDto
import com.squamed.core.complianceplus.api.CompPlusCalendarRequest
import com.squamed.core.complianceplus.api.CompPlusCalendarStatusRequest
import com.squamed.core.complianceplus.api.CompPlusInspectionEvidenceDto
import com.squamed.core.complianceplus.api.CompPlusInspectionEvidenceRequest
import com.squamed.core.complianceplus.api.CompPlusInspectionEvidenceStatusRequest
import com.squamed.core.complianceplus.api.CompPlusMmCaseDto
import com.squamed.core.complianceplus.api.CompPlusMmCaseRequest
import com.squamed.core.complianceplus.api.CompPlusMmCaseStatusRequest
import com.squamed.core.complianceplus.api.CompPlusMtpRecordDto
import com.squamed.core.complianceplus.api.CompPlusMtpRecordRequest
import com.squamed.core.complianceplus.api.CompPlusMtpRecordStatusRequest
import com.squamed.core.complianceplus.api.CompPlusNabhEvidenceDto
import com.squamed.core.complianceplus.api.CompPlusNabhEvidenceRequest
import com.squamed.core.complianceplus.api.CompPlusNabhStatusRequest
import com.squamed.core.complianceplus.api.CompPlusOutcomeRegistryDto
import com.squamed.core.complianceplus.api.CompPlusOutcomeRegistryRequest
import com.squamed.core.complianceplus.api.CompPlusPcpndtFormDto
import com.squamed.core.complianceplus.api.CompPlusPcpndtFormRequest
import com.squamed.core.complianceplus.api.CompPlusPcpndtFormStatusRequest
import com.squamed.core.complianceplus.api.CompPlusPvEventDto
import com.squamed.core.complianceplus.api.CompPlusPvEventRequest
import com.squamed.core.complianceplus.api.CompPlusPvEventStatusRequest
import com.squamed.core.complianceplus.api.CompPlusRuleVersionDto
import com.squamed.core.complianceplus.api.CompPlusRuleVersionRequest
import com.squamed.core.complianceplus.api.CompPlusRuleVersionStatusRequest
import com.squamed.core.complianceplus.api.CompPlusStatutorySubmissionDto
import com.squamed.core.complianceplus.api.CompPlusStatutorySubmissionRequest
import com.squamed.core.complianceplus.api.CompPlusStatutorySubmissionStatusRequest
import com.squamed.core.complianceplus.domain.CompPlusBirthDeathReport
import com.squamed.core.complianceplus.domain.CompPlusComplianceCalendar
import com.squamed.core.complianceplus.domain.CompPlusInspectionEvidence
import com.squamed.core.complianceplus.domain.CompPlusMmCase
import com.squamed.core.complianceplus.domain.CompPlusMtpRecord
import com.squamed.core.complianceplus.domain.CompPlusNabhEvidencePack
import com.squamed.core.complianceplus.domain.CompPlusOutcomeRegistryEntry
import com.squamed.core.complianceplus.domain.CompPlusPcpndtForm
import com.squamed.core.complianceplus.domain.CompPlusPvAdverseEvent
import com.squamed.core.complianceplus.domain.CompPlusRegulatoryAlert
import com.squamed.core.complianceplus.domain.CompPlusRegulatoryRuleVersion
import com.squamed.core.complianceplus.domain.CompPlusStatutorySubmission
import com.squamed.core.complianceplus.repository.CompPlusBirthDeathReportRepository
import com.squamed.core.complianceplus.repository.CompPlusComplianceCalendarRepository
import com.squamed.core.complianceplus.repository.CompPlusInspectionEvidenceRepository
import com.squamed.core.complianceplus.repository.CompPlusMmCaseRepository
import com.squamed.core.complianceplus.repository.CompPlusMtpRecordRepository
import com.squamed.core.complianceplus.repository.CompPlusNabhEvidencePackRepository
import com.squamed.core.complianceplus.repository.CompPlusOutcomeRegistryEntryRepository
import com.squamed.core.complianceplus.repository.CompPlusPcpndtFormRepository
import com.squamed.core.complianceplus.repository.CompPlusPvAdverseEventRepository
import com.squamed.core.complianceplus.repository.CompPlusRegulatoryAlertRepository
import com.squamed.core.complianceplus.repository.CompPlusRegulatoryRuleVersionRepository
import com.squamed.core.complianceplus.repository.CompPlusStatutorySubmissionRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class CompPlusService(
  private val nabhRepository: CompPlusNabhEvidencePackRepository,
  private val calendarRepository: CompPlusComplianceCalendarRepository,
  private val mmCaseRepository: CompPlusMmCaseRepository,
  private val registryRepository: CompPlusOutcomeRegistryEntryRepository,
  private val pvRepository: CompPlusPvAdverseEventRepository,
  private val ruleVersionRepository: CompPlusRegulatoryRuleVersionRepository,
  private val alertRepository: CompPlusRegulatoryAlertRepository,
  private val submissionRepository: CompPlusStatutorySubmissionRepository,
  private val pcpndtRepository: CompPlusPcpndtFormRepository,
  private val mtpRepository: CompPlusMtpRecordRepository,
  private val birthDeathRepository: CompPlusBirthDeathReportRepository,
  private val inspectionRepository: CompPlusInspectionEvidenceRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val NABH_STATUSES = setOf("DRAFT", "SUBMITTED", "ACCEPTED")
    val CALENDAR_STATUSES = setOf("PENDING", "COMPLETED", "OVERDUE")
    val MM_STATUSES = setOf("OPEN", "REVIEWED", "CLOSED")
    val REGISTRY_STATUSES = setOf("ENROLLED", "FOLLOW_UP", "CLOSED")
    val PV_EVENT_TYPES = setOf("ADR", "DEVICE_VIGILANCE")
    val PV_STATUSES = setOf("REPORTED", "UNDER_REVIEW", "SUBMITTED", "CLOSED")
    val RULE_STATUSES = setOf("ACTIVE", "SUPERSEDED")
    val ALERT_STATUSES = setOf("OPEN", "ACKNOWLEDGED", "CLOSED")
    val SUBMISSION_TYPES = setOf("PCPNDT", "BMW", "NDPS", "AERB", "IDSP", "BIRTH_DEATH", "NABH", "GST")
    val SUBMISSION_STATUSES = setOf("PENDING", "SUBMITTED", "ACCEPTED", "REJECTED")
    val PCPNDT_FORM_TYPES = setOf("F", "III")
    val PCPNDT_STATUSES = setOf("DRAFT", "SUBMITTED", "ACCEPTED")
    val MTP_STATUSES = setOf("PENDING", "APPROVED", "COMPLETED", "REJECTED")
    val BIRTH_DEATH_TYPES = setOf("BIRTH", "DEATH")
    val BIRTH_DEATH_STATUSES = setOf("PENDING", "REPORTED", "REGISTERED")
    val INSPECTION_STATUSES = setOf("VALID", "EXPIRING", "EXPIRED")

    private fun String?.trimOrNull(): String? = this?.trim()?.ifEmpty { null }

    private fun String?.normalizedStatus(): String = this?.trim()?.uppercase().orEmpty()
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
        source = "compliance-plus-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("COMPPLUS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "COMPPLUS_PATIENT_NOT_FOUND" }
    return patient
  }

  // --- NABH evidence -------------------------------------------------------
  @Transactional(readOnly = true)
  fun nabhEvidence(
    hospitalId: UUID,
    status: String?,
  ): List<CompPlusNabhEvidenceDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in NABH_STATUSES) { "COMPPLUS_NABH_STATUS_INVALID" }
    return nabhRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { CompPlusNabhEvidenceDto.from(it) }
  }

  @Transactional
  fun createNabhEvidence(
    hospitalId: UUID,
    req: CompPlusNabhEvidenceRequest,
  ): CompPlusNabhEvidenceDto {
    val standardCode = req.standardCode.trimOrNull() ?: throw IllegalArgumentException("COMPPLUS_NABH_STANDARD_REQUIRED")
    require(standardCode.length <= 80) { "COMPPLUS_NABH_STANDARD_INVALID" }
    val period = req.period.trimOrNull() ?: throw IllegalArgumentException("COMPPLUS_NABH_PERIOD_REQUIRED")
    require(period.length <= 40) { "COMPPLUS_NABH_PERIOD_INVALID" }
    val chapter = req.chapter.trimOrNull()
    require(chapter == null || chapter.length <= 120) { "COMPPLUS_NABH_CHAPTER_INVALID" }
    val evidenceRef = req.evidenceRef.trimOrNull()
    require(evidenceRef == null || evidenceRef.length <= 200) { "COMPPLUS_NABH_EVIDENCE_REF_INVALID" }
    val saved =
      nabhRepository.save(
        CompPlusNabhEvidencePack(
          hospitalId = hospitalId,
          standardCode = standardCode,
          chapter = chapter,
          period = period,
          evidenceRef = evidenceRef,
        ),
      )
    return CompPlusNabhEvidenceDto.from(saved)
  }

  @Transactional
  fun updateNabhStatus(
    id: UUID,
    hospitalId: UUID,
    req: CompPlusNabhStatusRequest,
  ): CompPlusNabhEvidenceDto {
    val status = req.status.normalizedStatus()
    require(status in NABH_STATUSES) { "COMPPLUS_NABH_STATUS_INVALID" }
    val row =
      nabhRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("COMPPLUS_NABH_NOT_FOUND")
    req.evidenceRef?.let {
      val ref = it.trimOrNull()
      require(ref == null || ref.length <= 200) { "COMPPLUS_NABH_EVIDENCE_REF_INVALID" }
      row.evidenceRef = ref
    }
    val wasSubmitted = row.status == "SUBMITTED"
    row.status = status
    if (status == "SUBMITTED" || status == "ACCEPTED") row.submittedAt = row.submittedAt ?: Instant.now()
    val saved = nabhRepository.save(row)
    if (status == "SUBMITTED" && !wasSubmitted) {
      publish(
        eventType = "complianceplus.nabh_submitted",
        entityType = "nabh_evidence_pack",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "nabhEvidenceId" to saved.id,
            "standardCode" to saved.standardCode,
            "chapter" to saved.chapter,
            "period" to saved.period,
            "evidenceRef" to saved.evidenceRef,
            "status" to saved.status,
          ),
      )
    }
    return CompPlusNabhEvidenceDto.from(saved)
  }

  // --- Compliance calendar -------------------------------------------------
  @Transactional(readOnly = true)
  fun calendar(
    hospitalId: UUID,
    status: String?,
  ): List<CompPlusCalendarDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in CALENDAR_STATUSES) { "COMPPLUS_CALENDAR_STATUS_INVALID" }
    return calendarRepository
      .findByHospitalIdOrderByDueDateAsc(hospitalId)
      .filter { st == null || it.status == st }
      .map { CompPlusCalendarDto.from(it) }
  }

  @Transactional
  fun createCalendar(
    hospitalId: UUID,
    req: CompPlusCalendarRequest,
  ): CompPlusCalendarDto {
    val code = req.complianceCode.trimOrNull() ?: throw IllegalArgumentException("COMPPLUS_CALENDAR_CODE_REQUIRED")
    require(code.length <= 80) { "COMPPLUS_CALENDAR_CODE_INVALID" }
    val title = req.title.trimOrNull() ?: throw IllegalArgumentException("COMPPLUS_CALENDAR_TITLE_REQUIRED")
    require(title.length <= 255) { "COMPPLUS_CALENDAR_TITLE_INVALID" }
    val dueDate = req.dueDate ?: throw IllegalArgumentException("COMPPLUS_CALENDAR_DUE_DATE_REQUIRED")
    val owner = req.owner.trimOrNull()
    require(owner == null || owner.length <= 160) { "COMPPLUS_CALENDAR_OWNER_INVALID" }
    val saved =
      calendarRepository.save(
        CompPlusComplianceCalendar(
          hospitalId = hospitalId,
          complianceCode = code,
          title = title,
          dueDate = dueDate,
          owner = owner,
        ),
      )
    return CompPlusCalendarDto.from(saved)
  }

  @Transactional
  fun updateCalendarStatus(
    id: UUID,
    hospitalId: UUID,
    req: CompPlusCalendarStatusRequest,
  ): CompPlusCalendarDto {
    val status = req.status.normalizedStatus()
    require(status in CALENDAR_STATUSES) { "COMPPLUS_CALENDAR_STATUS_INVALID" }
    val row =
      calendarRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("COMPPLUS_CALENDAR_NOT_FOUND")
    row.status = status
    row.completedAt = if (status == "COMPLETED") row.completedAt ?: Instant.now() else null
    return CompPlusCalendarDto.from(calendarRepository.save(row))
  }

  // --- M&M cases -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun mmCases(
    hospitalId: UUID,
    status: String?,
  ): List<CompPlusMmCaseDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in MM_STATUSES) { "COMPPLUS_MM_STATUS_INVALID" }
    return mmCaseRepository
      .findByHospitalIdOrderByCaseDateDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { CompPlusMmCaseDto.from(it) }
  }

  @Transactional
  fun createMmCase(
    hospitalId: UUID,
    req: CompPlusMmCaseRequest,
  ): CompPlusMmCaseDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val caseDate = req.caseDate ?: throw IllegalArgumentException("COMPPLUS_MM_CASE_DATE_REQUIRED")
    val saved =
      mmCaseRepository.save(
        CompPlusMmCase(
          hospitalId = hospitalId,
          patientId = req.patientId,
          caseDate = caseDate,
          diagnosis = req.diagnosis.trimOrNull(),
          discussionSummary = req.discussionSummary.trimOrNull(),
          actionItems = req.actionItems.trimOrNull(),
        ),
      )
    return CompPlusMmCaseDto.from(saved)
  }

  @Transactional
  fun updateMmCaseStatus(
    id: UUID,
    hospitalId: UUID,
    req: CompPlusMmCaseStatusRequest,
  ): CompPlusMmCaseDto {
    val status = req.status.normalizedStatus()
    require(status in MM_STATUSES) { "COMPPLUS_MM_STATUS_INVALID" }
    val row =
      mmCaseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("COMPPLUS_MM_NOT_FOUND")
    req.discussionSummary?.let { row.discussionSummary = it.trimOrNull() }
    req.actionItems?.let { row.actionItems = it.trimOrNull() }
    row.status = status
    row.closedAt = if (status == "CLOSED") row.closedAt ?: Instant.now() else null
    return CompPlusMmCaseDto.from(mmCaseRepository.save(row))
  }

  // --- Outcome registry ----------------------------------------------------
  @Transactional(readOnly = true)
  fun outcomeRegistry(
    hospitalId: UUID,
    status: String?,
  ): List<CompPlusOutcomeRegistryDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in REGISTRY_STATUSES) { "COMPPLUS_REGISTRY_STATUS_INVALID" }
    return registryRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { CompPlusOutcomeRegistryDto.from(it) }
  }

  @Transactional
  fun createOutcomeRegistry(
    hospitalId: UUID,
    req: CompPlusOutcomeRegistryRequest,
  ): CompPlusOutcomeRegistryDto {
    val registryCode = req.registryCode.trimOrNull() ?: throw IllegalArgumentException("COMPPLUS_REGISTRY_CODE_REQUIRED")
    require(registryCode.length <= 80) { "COMPPLUS_REGISTRY_CODE_INVALID" }
    val procedure = req.procedureOrCondition.trimOrNull() ?: throw IllegalArgumentException("COMPPLUS_REGISTRY_PROCEDURE_REQUIRED")
    require(procedure.length <= 255) { "COMPPLUS_REGISTRY_PROCEDURE_INVALID" }
    val outcome = req.outcome.trimOrNull()
    require(outcome == null || outcome.length <= 255) { "COMPPLUS_REGISTRY_OUTCOME_INVALID" }
    req.patientId?.let { findPatient(hospitalId, it) }
    val status = req.status.trimOrNull()?.uppercase() ?: "ENROLLED"
    require(status in REGISTRY_STATUSES) { "COMPPLUS_REGISTRY_STATUS_INVALID" }
    val saved =
      registryRepository.save(
        CompPlusOutcomeRegistryEntry(
          hospitalId = hospitalId,
          registryCode = registryCode,
          patientId = req.patientId,
          procedureOrCondition = procedure,
          outcome = outcome,
          recordedAt = req.recordedAt ?: Instant.now(),
          status = status,
        ),
      )
    return CompPlusOutcomeRegistryDto.from(saved)
  }

  // --- PV & device vigilance -----------------------------------------------
  @Transactional(readOnly = true)
  fun pvEvents(
    hospitalId: UUID,
    status: String?,
  ): List<CompPlusPvEventDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in PV_STATUSES) { "COMPPLUS_PV_STATUS_INVALID" }
    return pvRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { CompPlusPvEventDto.from(it) }
  }

  @Transactional
  fun createPvEvent(
    hospitalId: UUID,
    req: CompPlusPvEventRequest,
  ): CompPlusPvEventDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val drugOrDevice = req.drugOrDevice.trimOrNull() ?: throw IllegalArgumentException("COMPPLUS_PV_DRUG_REQUIRED")
    require(drugOrDevice.length <= 255) { "COMPPLUS_PV_DRUG_INVALID" }
    val eventType = req.eventType.normalizedStatus()
    require(eventType in PV_EVENT_TYPES) { "COMPPLUS_PV_EVENT_TYPE_INVALID" }
    val severity = req.severity.trimOrNull() ?: throw IllegalArgumentException("COMPPLUS_PV_SEVERITY_REQUIRED")
    require(severity.length <= 40) { "COMPPLUS_PV_SEVERITY_INVALID" }
    val saved =
      pvRepository.save(
        CompPlusPvAdverseEvent(
          hospitalId = hospitalId,
          patientId = req.patientId,
          drugOrDevice = drugOrDevice,
          eventType = eventType,
          severity = severity,
          description = req.description.trimOrNull(),
        ),
      )
    return CompPlusPvEventDto.from(saved)
  }

  @Transactional
  fun updatePvEventStatus(
    id: UUID,
    hospitalId: UUID,
    req: CompPlusPvEventStatusRequest,
  ): CompPlusPvEventDto {
    val status = req.status.normalizedStatus()
    require(status in PV_STATUSES) { "COMPPLUS_PV_STATUS_INVALID" }
    val row =
      pvRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("COMPPLUS_PV_NOT_FOUND")
    val wasSubmitted = row.status == "SUBMITTED"
    row.status = status
    if (status == "SUBMITTED") {
      row.reportedToAuthority = req.reportedToAuthority ?: true
    } else if (req.reportedToAuthority != null) {
      row.reportedToAuthority = req.reportedToAuthority
    }
    val saved = pvRepository.save(row)
    if (status == "SUBMITTED" && !wasSubmitted) {
      publish(
        eventType = "complianceplus.pv_submitted",
        entityType = "pv_adverse_event",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "pvEventId" to saved.id,
            "patientId" to saved.patientId,
            "drugOrDevice" to saved.drugOrDevice,
            "eventType" to saved.eventType,
            "severity" to saved.severity,
            "reportedToAuthority" to saved.reportedToAuthority,
            "status" to saved.status,
          ),
      )
    }
    return CompPlusPvEventDto.from(saved)
  }

  // --- Regulatory rule versions -------------------------------------------
  @Transactional(readOnly = true)
  fun ruleVersions(
    hospitalId: UUID,
    status: String?,
  ): List<CompPlusRuleVersionDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in RULE_STATUSES) { "COMPPLUS_RULE_STATUS_INVALID" }
    return ruleVersionRepository
      .findByHospitalIdOrderByEffectiveFromDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { CompPlusRuleVersionDto.from(it) }
  }

  @Transactional
  fun createRuleVersion(
    hospitalId: UUID,
    req: CompPlusRuleVersionRequest,
  ): CompPlusRuleVersionDto {
    val ruleCode = req.ruleCode.trimOrNull() ?: throw IllegalArgumentException("COMPPLUS_RULE_CODE_REQUIRED")
    require(ruleCode.length <= 80) { "COMPPLUS_RULE_CODE_INVALID" }
    val title = req.title.trimOrNull() ?: throw IllegalArgumentException("COMPPLUS_RULE_TITLE_REQUIRED")
    require(title.length <= 255) { "COMPPLUS_RULE_TITLE_INVALID" }
    val effectiveFrom = req.effectiveFrom ?: throw IllegalArgumentException("COMPPLUS_RULE_EFFECTIVE_FROM_REQUIRED")
    req.effectiveTo?.let { require(!it.isBefore(effectiveFrom)) { "COMPPLUS_RULE_DATE_RANGE_INVALID" } }
    val saved =
      ruleVersionRepository.save(
        CompPlusRegulatoryRuleVersion(
          hospitalId = hospitalId,
          ruleCode = ruleCode,
          title = title,
          effectiveFrom = effectiveFrom,
          effectiveTo = req.effectiveTo,
        ),
      )
    return CompPlusRuleVersionDto.from(saved)
  }

  @Transactional
  fun updateRuleVersionStatus(
    id: UUID,
    hospitalId: UUID,
    req: CompPlusRuleVersionStatusRequest,
  ): CompPlusRuleVersionDto {
    val status = req.status.normalizedStatus()
    require(status in RULE_STATUSES) { "COMPPLUS_RULE_STATUS_INVALID" }
    val row =
      ruleVersionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("COMPPLUS_RULE_NOT_FOUND")
    req.effectiveTo?.let {
      require(!it.isBefore(row.effectiveFrom)) { "COMPPLUS_RULE_DATE_RANGE_INVALID" }
      row.effectiveTo = it
    }
    row.status = status
    return CompPlusRuleVersionDto.from(ruleVersionRepository.save(row))
  }

  // --- Regulatory alerts ---------------------------------------------------
  @Transactional(readOnly = true)
  fun alerts(
    hospitalId: UUID,
    status: String?,
  ): List<CompPlusAlertDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in ALERT_STATUSES) { "COMPPLUS_ALERT_STATUS_INVALID" }
    return alertRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { CompPlusAlertDto.from(it) }
  }

  @Transactional
  fun createAlert(
    hospitalId: UUID,
    req: CompPlusAlertRequest,
  ): CompPlusAlertDto {
    val ruleCode = req.ruleCode.trimOrNull()
    require(ruleCode == null || ruleCode.length <= 80) { "COMPPLUS_ALERT_RULE_CODE_INVALID" }
    val title = req.title.trimOrNull() ?: throw IllegalArgumentException("COMPPLUS_ALERT_TITLE_REQUIRED")
    require(title.length <= 255) { "COMPPLUS_ALERT_TITLE_INVALID" }
    val saved =
      alertRepository.save(
        CompPlusRegulatoryAlert(
          hospitalId = hospitalId,
          ruleCode = ruleCode,
          title = title,
          impactAssessment = req.impactAssessment.trimOrNull(),
        ),
      )
    return CompPlusAlertDto.from(saved)
  }

  @Transactional
  fun updateAlertStatus(
    id: UUID,
    hospitalId: UUID,
    req: CompPlusAlertStatusRequest,
    actorId: UUID?,
  ): CompPlusAlertDto {
    val status = req.status.normalizedStatus()
    require(status in ALERT_STATUSES) { "COMPPLUS_ALERT_STATUS_INVALID" }
    val row =
      alertRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("COMPPLUS_ALERT_NOT_FOUND")
    req.impactAssessment?.let { row.impactAssessment = it.trimOrNull() }
    row.status = status
    if (status == "ACKNOWLEDGED") {
      if (row.acknowledgedAt == null) {
        row.acknowledgedAt = Instant.now()
        row.acknowledgedBy = actorId
      }
    } else if (status == "OPEN") {
      row.acknowledgedAt = null
      row.acknowledgedBy = null
    }
    return CompPlusAlertDto.from(alertRepository.save(row))
  }

  // --- Statutory submissions ----------------------------------------------
  @Transactional(readOnly = true)
  fun statutorySubmissions(
    hospitalId: UUID,
    status: String?,
  ): List<CompPlusStatutorySubmissionDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in SUBMISSION_STATUSES) { "COMPPLUS_SUBMISSION_STATUS_INVALID" }
    return submissionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { CompPlusStatutorySubmissionDto.from(it) }
  }

  @Transactional
  fun createStatutorySubmission(
    hospitalId: UUID,
    req: CompPlusStatutorySubmissionRequest,
  ): CompPlusStatutorySubmissionDto {
    val type = req.submissionType.normalizedStatus()
    require(type in SUBMISSION_TYPES) { "COMPPLUS_SUBMISSION_TYPE_INVALID" }
    val period = req.period.trimOrNull() ?: throw IllegalArgumentException("COMPPLUS_SUBMISSION_PERIOD_REQUIRED")
    require(period.length <= 40) { "COMPPLUS_SUBMISSION_PERIOD_INVALID" }
    val referenceNo = req.referenceNo.trimOrNull()
    require(referenceNo == null || referenceNo.length <= 120) { "COMPPLUS_SUBMISSION_REFERENCE_INVALID" }
    val saved =
      submissionRepository.save(
        CompPlusStatutorySubmission(
          hospitalId = hospitalId,
          submissionType = type,
          period = period,
          referenceNo = referenceNo,
        ),
      )
    return CompPlusStatutorySubmissionDto.from(saved)
  }

  @Transactional
  fun updateStatutorySubmissionStatus(
    id: UUID,
    hospitalId: UUID,
    req: CompPlusStatutorySubmissionStatusRequest,
  ): CompPlusStatutorySubmissionDto {
    val status = req.status.normalizedStatus()
    require(status in SUBMISSION_STATUSES) { "COMPPLUS_SUBMISSION_STATUS_INVALID" }
    val row =
      submissionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("COMPPLUS_SUBMISSION_NOT_FOUND")
    req.referenceNo?.let {
      val ref = it.trimOrNull()
      require(ref == null || ref.length <= 120) { "COMPPLUS_SUBMISSION_REFERENCE_INVALID" }
      row.referenceNo = ref
    }
    val wasSubmitted = row.status == "SUBMITTED"
    row.status = status
    if (status == "SUBMITTED" || status == "ACCEPTED") row.submittedAt = row.submittedAt ?: Instant.now()
    val saved = submissionRepository.save(row)
    if (status == "SUBMITTED" && !wasSubmitted) {
      publish(
        eventType = "complianceplus.statutory_submitted",
        entityType = "statutory_submission",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "statutorySubmissionId" to saved.id,
            "submissionType" to saved.submissionType,
            "period" to saved.period,
            "referenceNo" to saved.referenceNo,
            "status" to saved.status,
          ),
      )
    }
    return CompPlusStatutorySubmissionDto.from(saved)
  }

  // --- PCPNDT forms --------------------------------------------------------
  @Transactional(readOnly = true)
  fun pcpndtForms(
    hospitalId: UUID,
    status: String?,
  ): List<CompPlusPcpndtFormDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in PCPNDT_STATUSES) { "COMPPLUS_PCPNDT_STATUS_INVALID" }
    return pcpndtRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { CompPlusPcpndtFormDto.from(it) }
  }

  @Transactional
  fun createPcpndtForm(
    hospitalId: UUID,
    req: CompPlusPcpndtFormRequest,
  ): CompPlusPcpndtFormDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val formType = req.formType.normalizedStatus()
    require(formType in PCPNDT_FORM_TYPES) { "COMPPLUS_PCPNDT_FORM_TYPE_INVALID" }
    val registrationNo = req.registrationNo.trimOrNull()
    require(registrationNo == null || registrationNo.length <= 120) { "COMPPLUS_PCPNDT_REGISTRATION_INVALID" }
    val saved =
      pcpndtRepository.save(
        CompPlusPcpndtForm(
          hospitalId = hospitalId,
          patientId = req.patientId,
          formType = formType,
          registrationNo = registrationNo,
        ),
      )
    return CompPlusPcpndtFormDto.from(saved)
  }

  @Transactional
  fun updatePcpndtFormStatus(
    id: UUID,
    hospitalId: UUID,
    req: CompPlusPcpndtFormStatusRequest,
  ): CompPlusPcpndtFormDto {
    val status = req.status.normalizedStatus()
    require(status in PCPNDT_STATUSES) { "COMPPLUS_PCPNDT_STATUS_INVALID" }
    val row =
      pcpndtRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("COMPPLUS_PCPNDT_NOT_FOUND")
    req.registrationNo?.let {
      val value = it.trimOrNull()
      require(value == null || value.length <= 120) { "COMPPLUS_PCPNDT_REGISTRATION_INVALID" }
      row.registrationNo = value
    }
    row.status = status
    if (status == "SUBMITTED" || status == "ACCEPTED") row.submittedAt = row.submittedAt ?: Instant.now()
    return CompPlusPcpndtFormDto.from(pcpndtRepository.save(row))
  }

  // --- MTP records ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun mtpRecords(
    hospitalId: UUID,
    status: String?,
  ): List<CompPlusMtpRecordDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in MTP_STATUSES) { "COMPPLUS_MTP_STATUS_INVALID" }
    return mtpRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { CompPlusMtpRecordDto.from(it) }
  }

  @Transactional
  fun createMtpRecord(
    hospitalId: UUID,
    req: CompPlusMtpRecordRequest,
  ): CompPlusMtpRecordDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    req.gestationWeeks?.let { require(it >= 0) { "COMPPLUS_MTP_GESTATION_INVALID" } }
    val approvalRef = req.approvalRef.trimOrNull()
    require(approvalRef == null || approvalRef.length <= 120) { "COMPPLUS_MTP_APPROVAL_REF_INVALID" }
    val saved =
      mtpRepository.save(
        CompPlusMtpRecord(
          hospitalId = hospitalId,
          patientId = req.patientId,
          gestationWeeks = req.gestationWeeks,
          approvalRef = approvalRef,
        ),
      )
    return CompPlusMtpRecordDto.from(saved)
  }

  @Transactional
  fun updateMtpRecordStatus(
    id: UUID,
    hospitalId: UUID,
    req: CompPlusMtpRecordStatusRequest,
    actorId: UUID?,
  ): CompPlusMtpRecordDto {
    val status = req.status.normalizedStatus()
    require(status in MTP_STATUSES) { "COMPPLUS_MTP_STATUS_INVALID" }
    val row =
      mtpRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("COMPPLUS_MTP_NOT_FOUND")
    req.approvalRef?.let {
      val value = it.trimOrNull()
      require(value == null || value.length <= 120) { "COMPPLUS_MTP_APPROVAL_REF_INVALID" }
      row.approvalRef = value
    }
    val wasApproved = row.status == "APPROVED"
    row.status = status
    if (status == "APPROVED") {
      if (row.approvedAt == null) {
        row.approvedAt = Instant.now()
        row.approvedBy = actorId
      }
    }
    val saved = mtpRepository.save(row)
    if (status == "APPROVED" && !wasApproved) {
      publish(
        eventType = "complianceplus.mtp_approved",
        entityType = "mtp_record",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "mtpRecordId" to saved.id,
            "patientId" to saved.patientId,
            "gestationWeeks" to saved.gestationWeeks,
            "approvalRef" to saved.approvalRef,
            "approvedBy" to saved.approvedBy,
            "status" to saved.status,
          ),
      )
    }
    return CompPlusMtpRecordDto.from(saved)
  }

  // --- Birth/death reports -------------------------------------------------
  @Transactional(readOnly = true)
  fun birthDeathReports(
    hospitalId: UUID,
    status: String?,
  ): List<CompPlusBirthDeathReportDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in BIRTH_DEATH_STATUSES) { "COMPPLUS_BIRTH_DEATH_STATUS_INVALID" }
    return birthDeathRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { CompPlusBirthDeathReportDto.from(it) }
  }

  @Transactional
  fun createBirthDeathReport(
    hospitalId: UUID,
    req: CompPlusBirthDeathReportRequest,
  ): CompPlusBirthDeathReportDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val reportType = req.reportType.normalizedStatus()
    require(reportType in BIRTH_DEATH_TYPES) { "COMPPLUS_BIRTH_DEATH_TYPE_INVALID" }
    val municipalRef = req.municipalRef.trimOrNull()
    require(municipalRef == null || municipalRef.length <= 120) { "COMPPLUS_BIRTH_DEATH_REF_INVALID" }
    val saved =
      birthDeathRepository.save(
        CompPlusBirthDeathReport(
          hospitalId = hospitalId,
          patientId = req.patientId,
          reportType = reportType,
          municipalRef = municipalRef,
        ),
      )
    return CompPlusBirthDeathReportDto.from(saved)
  }

  @Transactional
  fun updateBirthDeathReportStatus(
    id: UUID,
    hospitalId: UUID,
    req: CompPlusBirthDeathReportStatusRequest,
  ): CompPlusBirthDeathReportDto {
    val status = req.status.normalizedStatus()
    require(status in BIRTH_DEATH_STATUSES) { "COMPPLUS_BIRTH_DEATH_STATUS_INVALID" }
    val row =
      birthDeathRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("COMPPLUS_BIRTH_DEATH_NOT_FOUND")
    req.municipalRef?.let {
      val value = it.trimOrNull()
      require(value == null || value.length <= 120) { "COMPPLUS_BIRTH_DEATH_REF_INVALID" }
      row.municipalRef = value
    }
    row.status = status
    if (status == "REPORTED" || status == "REGISTERED") row.reportedAt = row.reportedAt ?: Instant.now()
    return CompPlusBirthDeathReportDto.from(birthDeathRepository.save(row))
  }

  // --- Inspection evidence -------------------------------------------------
  @Transactional(readOnly = true)
  fun inspectionEvidence(
    hospitalId: UUID,
    status: String?,
  ): List<CompPlusInspectionEvidenceDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in INSPECTION_STATUSES) { "COMPPLUS_INSPECTION_STATUS_INVALID" }
    return inspectionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { CompPlusInspectionEvidenceDto.from(it) }
  }

  @Transactional
  fun createInspectionEvidence(
    hospitalId: UUID,
    req: CompPlusInspectionEvidenceRequest,
  ): CompPlusInspectionEvidenceDto {
    val licenceType = req.licenceType.trimOrNull() ?: throw IllegalArgumentException("COMPPLUS_INSPECTION_LICENCE_REQUIRED")
    require(licenceType.length <= 120) { "COMPPLUS_INSPECTION_LICENCE_INVALID" }
    val evidenceRef = req.evidenceRef.trimOrNull()
    require(evidenceRef == null || evidenceRef.length <= 200) { "COMPPLUS_INSPECTION_EVIDENCE_REF_INVALID" }
    val saved =
      inspectionRepository.save(
        CompPlusInspectionEvidence(
          hospitalId = hospitalId,
          licenceType = licenceType,
          evidenceRef = evidenceRef,
          validUntil = req.validUntil,
        ),
      )
    return CompPlusInspectionEvidenceDto.from(saved)
  }

  @Transactional
  fun updateInspectionEvidenceStatus(
    id: UUID,
    hospitalId: UUID,
    req: CompPlusInspectionEvidenceStatusRequest,
  ): CompPlusInspectionEvidenceDto {
    val status = req.status.normalizedStatus()
    require(status in INSPECTION_STATUSES) { "COMPPLUS_INSPECTION_STATUS_INVALID" }
    val row =
      inspectionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("COMPPLUS_INSPECTION_NOT_FOUND")
    req.evidenceRef?.let {
      val value = it.trimOrNull()
      require(value == null || value.length <= 200) { "COMPPLUS_INSPECTION_EVIDENCE_REF_INVALID" }
      row.evidenceRef = value
    }
    req.validUntil?.let { row.validUntil = it }
    row.status = status
    return CompPlusInspectionEvidenceDto.from(inspectionRepository.save(row))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val nabh = nabhRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val calendar = calendarRepository.findByHospitalIdOrderByDueDateAsc(hospitalId)
    val mm = mmCaseRepository.findByHospitalIdOrderByCaseDateDesc(hospitalId)
    val registry = registryRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val pv = pvRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val rules = ruleVersionRepository.findByHospitalIdOrderByEffectiveFromDesc(hospitalId)
    val alerts = alertRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val submissions = submissionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val pcpndt = pcpndtRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val mtp = mtpRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val birthDeath = birthDeathRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val inspections = inspectionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "pendingNabhEvidence" to nabh.count { it.status != "ACCEPTED" },
      "openCalendarItems" to calendar.count { it.status == "PENDING" || it.status == "OVERDUE" },
      "openMmCases" to mm.count { it.status != "CLOSED" },
      "activeRegistryEntries" to registry.count { it.status == "ENROLLED" || it.status == "FOLLOW_UP" },
      "openPvEvents" to pv.count { it.status != "CLOSED" },
      "activeRuleVersions" to rules.count { it.status == "ACTIVE" },
      "openAlerts" to alerts.count { it.status == "OPEN" },
      "pendingSubmissions" to submissions.count { it.status == "PENDING" },
      "pendingPcpndtForms" to pcpndt.count { it.status == "DRAFT" },
      "pendingMtpRecords" to mtp.count { it.status == "PENDING" },
      "pendingBirthDeathReports" to birthDeath.count { it.status == "PENDING" },
      "expiringLicences" to inspections.count { it.status == "EXPIRING" || it.status == "EXPIRED" },
    )
  }
}
