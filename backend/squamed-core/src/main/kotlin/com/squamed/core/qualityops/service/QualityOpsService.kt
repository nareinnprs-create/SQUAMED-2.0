package com.squamed.core.qualityops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.qualityops.api.CapaCreateDto
import com.squamed.core.qualityops.api.CapaStatusDto
import com.squamed.core.qualityops.api.CapaView
import com.squamed.core.qualityops.api.ClinicalAuditCreateDto
import com.squamed.core.qualityops.api.ClinicalAuditStatusDto
import com.squamed.core.qualityops.api.ClinicalAuditView
import com.squamed.core.qualityops.api.IndicatorCreateDto
import com.squamed.core.qualityops.api.IndicatorStatusDto
import com.squamed.core.qualityops.api.IndicatorValueCreateDto
import com.squamed.core.qualityops.api.IndicatorValueStatusDto
import com.squamed.core.qualityops.api.IndicatorValueView
import com.squamed.core.qualityops.api.IndicatorView
import com.squamed.core.qualityops.api.MockSurveyCreateDto
import com.squamed.core.qualityops.api.MockSurveyStatusDto
import com.squamed.core.qualityops.api.MockSurveyView
import com.squamed.core.qualityops.api.QualityOpsSummaryView
import com.squamed.core.qualityops.api.SafetyEventCreateDto
import com.squamed.core.qualityops.api.SafetyEventStatusDto
import com.squamed.core.qualityops.api.SafetyEventView
import com.squamed.core.qualityops.domain.IndicatorValue
import com.squamed.core.qualityops.domain.MockSurvey
import com.squamed.core.qualityops.domain.PatientSafetyEvent
import com.squamed.core.qualityops.domain.QualityCapaAction
import com.squamed.core.qualityops.domain.QualityClinicalAudit
import com.squamed.core.qualityops.domain.QualityIndicator
import com.squamed.core.qualityops.repository.IndicatorValueRepository
import com.squamed.core.qualityops.repository.MockSurveyRepository
import com.squamed.core.qualityops.repository.PatientSafetyEventRepository
import com.squamed.core.qualityops.repository.QualityCapaActionRepository
import com.squamed.core.qualityops.repository.QualityClinicalAuditRepository
import com.squamed.core.qualityops.repository.QualityIndicatorRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class QualityOpsService(
  private val indicatorRepository: QualityIndicatorRepository,
  private val valueRepository: IndicatorValueRepository,
  private val auditRepository: QualityClinicalAuditRepository,
  private val capaRepository: QualityCapaActionRepository,
  private val surveyRepository: MockSurveyRepository,
  private val safetyEventRepository: PatientSafetyEventRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  // -- quality indicators --

  @Transactional(readOnly = true)
  fun listIndicators(
    category: String?,
    active: Boolean?,
    hospitalId: UUID?,
  ): List<IndicatorView> {
    val normalizedCategory = norm(category)
    if (normalizedCategory != null && normalizedCategory !in INDICATOR_CATEGORIES) {
      throw IllegalArgumentException("QUALITYOPS_INDICATOR_CATEGORY_INVALID")
    }
    return indicatorRepository.search(hospitalId, normalizedCategory, active).map { IndicatorView.from(it) }
  }

  @Transactional
  fun createIndicator(
    dto: IndicatorCreateDto,
    actorId: UUID,
  ): IndicatorView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("QUALITYOPS_HOSPITAL_REQUIRED")
    val code = dto.indicatorCode?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("QUALITYOPS_INDICATOR_CODE_REQUIRED")
    val name = dto.indicatorName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("QUALITYOPS_INDICATOR_NAME_REQUIRED")
    val category = norm(dto.category) ?: throw IllegalArgumentException("QUALITYOPS_INDICATOR_CATEGORY_REQUIRED")
    if (category !in INDICATOR_CATEGORIES) throw IllegalArgumentException("QUALITYOPS_INDICATOR_CATEGORY_INVALID")
    val frequency = norm(dto.frequency) ?: "MONTHLY"
    if (frequency !in INDICATOR_FREQUENCIES) throw IllegalArgumentException("QUALITYOPS_INDICATOR_FREQUENCY_INVALID")
    dto.targetValue?.let {
      if (it < 0.0) throw IllegalArgumentException("QUALITYOPS_INDICATOR_TARGET_INVALID")
    }
    val row =
      indicatorRepository.save(
        QualityIndicator(
          hospitalId = hospitalId,
          indicatorCode = code,
          indicatorName = name,
          category = category,
          targetValue = dto.targetValue,
          unit = dto.unit?.trim()?.ifEmpty { null },
          frequency = frequency,
          isActive = dto.isActive ?: true,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return IndicatorView.from(row)
  }

  @Transactional
  fun updateIndicatorStatus(
    id: UUID,
    dto: IndicatorStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): IndicatorView {
    val row = indicatorRepository.findById(id).orElseThrow { IllegalArgumentException("QUALITYOPS_INDICATOR_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    row.isActive = dto.isActive ?: throw IllegalArgumentException("QUALITYOPS_INDICATOR_STATUS_REQUIRED")
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    return IndicatorView.from(indicatorRepository.save(row))
  }

  // -- indicator values --

  @Transactional(readOnly = true)
  fun listValues(
    indicatorId: UUID?,
    period: String?,
    status: String?,
    hospitalId: UUID?,
  ): List<IndicatorValueView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in VALUE_STATUSES) {
      throw IllegalArgumentException("QUALITYOPS_VALUE_STATUS_INVALID")
    }
    val normalizedPeriod = period?.trim()?.ifEmpty { null }
    return valueRepository.search(hospitalId, indicatorId, normalizedPeriod, normalizedStatus).map { IndicatorValueView.from(it) }
  }

  @Transactional
  fun createValue(
    dto: IndicatorValueCreateDto,
    actorId: UUID,
  ): IndicatorValueView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("QUALITYOPS_HOSPITAL_REQUIRED")
    val indicatorId = dto.indicatorId ?: throw IllegalArgumentException("QUALITYOPS_VALUE_INDICATOR_REQUIRED")
    val indicator = indicatorRepository.findById(indicatorId).orElseThrow { IllegalArgumentException("QUALITYOPS_INDICATOR_NOT_FOUND") }
    requireSameHospital(hospitalId, indicator.hospitalId)
    val period = dto.period?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("QUALITYOPS_VALUE_PERIOD_REQUIRED")
    dto.numerator?.let {
      if (it < 0) throw IllegalArgumentException("QUALITYOPS_VALUE_NUMERATOR_INVALID")
    }
    dto.denominator?.let {
      if (it < 0) throw IllegalArgumentException("QUALITYOPS_VALUE_DENOMINATOR_INVALID")
    }
    val computed =
      dto.value ?: run {
        val n = dto.numerator
        val d = dto.denominator
        if (n != null && d != null && d > 0) round2(n * 100.0 / d) else null
      }
    val requestedStatus = norm(dto.status)
    val status =
      requestedStatus ?: when {
        computed == null -> "NO_DATA"
        indicator.targetValue != null && computed < indicator.targetValue!! -> "OFF_TARGET"
        else -> "ON_TARGET"
      }
    if (status !in VALUE_STATUSES) throw IllegalArgumentException("QUALITYOPS_VALUE_STATUS_INVALID")
    val row =
      valueRepository.save(
        IndicatorValue(
          hospitalId = hospitalId,
          indicatorId = indicatorId,
          period = period,
          numerator = dto.numerator,
          denominator = dto.denominator,
          value = computed,
          status = status,
          recordedBy = dto.recordedBy ?: actorId,
          recordedAt = Instant.now(),
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    if (row.status == "OFF_TARGET") publishOffTarget(row, indicator)
    return IndicatorValueView.from(row)
  }

  @Transactional
  fun updateValueStatus(
    id: UUID,
    dto: IndicatorValueStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): IndicatorValueView {
    val row = valueRepository.findById(id).orElseThrow { IllegalArgumentException("QUALITYOPS_VALUE_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("QUALITYOPS_VALUE_STATUS_REQUIRED")
    if (status !in VALUE_STATUSES) throw IllegalArgumentException("QUALITYOPS_VALUE_STATUS_INVALID")
    val previous = row.status
    row.status = status
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    val saved = valueRepository.save(row)
    if (saved.status == "OFF_TARGET" && previous != "OFF_TARGET") {
      indicatorRepository.findById(saved.indicatorId).ifPresent { publishOffTarget(saved, it) }
    }
    return IndicatorValueView.from(saved)
  }

  private fun publishOffTarget(
    row: IndicatorValue,
    indicator: QualityIndicator,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "qualityops.indicator_off_target",
        occurredAt = Instant.now(),
        source = "quality-ops-service",
        entityType = "indicator_value",
        entityId = row.id,
        hospitalId = row.hospitalId,
        payload =
          mapOf(
            "valueId" to row.id,
            "indicatorId" to row.indicatorId,
            "indicatorCode" to indicator.indicatorCode,
            "indicatorName" to indicator.indicatorName,
            "period" to row.period,
            "value" to row.value,
            "targetValue" to indicator.targetValue,
            "location" to "QUALITY",
          ),
      ),
    )
  }

  // -- clinical audits --

  @Transactional(readOnly = true)
  fun listAudits(
    auditType: String?,
    status: String?,
    department: String?,
    hospitalId: UUID?,
  ): List<ClinicalAuditView> {
    val normalizedType = norm(auditType)
    if (normalizedType != null && normalizedType !in AUDIT_TYPES) {
      throw IllegalArgumentException("QUALITYOPS_AUDIT_TYPE_INVALID")
    }
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in AUDIT_STATUSES) {
      throw IllegalArgumentException("QUALITYOPS_AUDIT_STATUS_INVALID")
    }
    val normalizedDepartment = department?.trim()?.ifEmpty { null }
    return auditRepository.search(hospitalId, normalizedType, normalizedStatus, normalizedDepartment).map { ClinicalAuditView.from(it) }
  }

  @Transactional
  fun createAudit(
    dto: ClinicalAuditCreateDto,
    actorId: UUID,
  ): ClinicalAuditView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("QUALITYOPS_HOSPITAL_REQUIRED")
    val auditType = norm(dto.auditType) ?: throw IllegalArgumentException("QUALITYOPS_AUDIT_TYPE_REQUIRED")
    if (auditType !in AUDIT_TYPES) throw IllegalArgumentException("QUALITYOPS_AUDIT_TYPE_INVALID")
    val status = norm(dto.status) ?: "DRAFT"
    if (status !in AUDIT_STATUSES) throw IllegalArgumentException("QUALITYOPS_AUDIT_STATUS_INVALID")
    val totalCases = dto.totalCases ?: 0
    val compliantCases = dto.compliantCases ?: 0
    if (totalCases < 0 || compliantCases < 0 || compliantCases > totalCases) {
      throw IllegalArgumentException("QUALITYOPS_AUDIT_CASES_INVALID")
    }
    val compliancePct =
      dto.compliancePct ?: if (totalCases > 0) round2(compliantCases * 100.0 / totalCases) else null
    compliancePct?.let {
      if (it < 0.0 || it > 100.0) throw IllegalArgumentException("QUALITYOPS_AUDIT_PCT_INVALID")
    }
    val row =
      auditRepository.save(
        QualityClinicalAudit(
          hospitalId = hospitalId,
          auditType = auditType,
          auditDate = dto.auditDate ?: LocalDate.now(),
          department = dto.department?.trim()?.ifEmpty { null },
          totalCases = totalCases,
          compliantCases = compliantCases,
          compliancePct = compliancePct,
          findings = dto.findings?.trim()?.ifEmpty { null },
          recommendations = dto.recommendations?.trim()?.ifEmpty { null },
          status = status,
          auditedBy = dto.auditedBy ?: actorId,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ClinicalAuditView.from(row)
  }

  @Transactional
  fun updateAuditStatus(
    id: UUID,
    dto: ClinicalAuditStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ClinicalAuditView {
    val row = auditRepository.findById(id).orElseThrow { IllegalArgumentException("QUALITYOPS_AUDIT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("QUALITYOPS_AUDIT_STATUS_REQUIRED")
    if (status !in AUDIT_STATUSES) throw IllegalArgumentException("QUALITYOPS_AUDIT_STATUS_INVALID")
    row.status = status
    dto.findings
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.findings = it }
    dto.recommendations
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.recommendations = it }
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    return ClinicalAuditView.from(auditRepository.save(row))
  }

  // -- CAPA actions --

  @Transactional(readOnly = true)
  fun listCapa(
    status: String?,
    sourceType: String?,
    owner: String?,
    hospitalId: UUID?,
  ): List<CapaView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in CAPA_STATUSES) {
      throw IllegalArgumentException("QUALITYOPS_CAPA_STATUS_INVALID")
    }
    val normalizedSource = norm(sourceType)
    if (normalizedSource != null && normalizedSource !in CAPA_SOURCES) {
      throw IllegalArgumentException("QUALITYOPS_CAPA_SOURCE_INVALID")
    }
    val normalizedOwner = owner?.trim()?.ifEmpty { null }
    return capaRepository.search(hospitalId, normalizedStatus, normalizedSource, normalizedOwner).map { CapaView.from(it) }
  }

  @Transactional
  fun createCapa(
    dto: CapaCreateDto,
    actorId: UUID,
  ): CapaView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("QUALITYOPS_HOSPITAL_REQUIRED")
    val sourceType = norm(dto.sourceType) ?: throw IllegalArgumentException("QUALITYOPS_CAPA_SOURCE_REQUIRED")
    if (sourceType !in CAPA_SOURCES) throw IllegalArgumentException("QUALITYOPS_CAPA_SOURCE_INVALID")
    val status = norm(dto.status) ?: "OPEN"
    if (status !in CAPA_STATUSES) throw IllegalArgumentException("QUALITYOPS_CAPA_STATUS_INVALID")
    val row =
      capaRepository.save(
        QualityCapaAction(
          hospitalId = hospitalId,
          sourceType = sourceType,
          sourceReference = dto.sourceReference?.trim()?.ifEmpty { null },
          rootCause = dto.rootCause?.trim()?.ifEmpty { null },
          correctiveAction = dto.correctiveAction?.trim()?.ifEmpty { null },
          preventiveAction = dto.preventiveAction?.trim()?.ifEmpty { null },
          owner = dto.owner?.trim()?.ifEmpty { null },
          dueDate = dto.dueDate,
          status = status,
          closedAt = if (status == "CLOSED") Instant.now() else null,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return CapaView.from(row)
  }

  @Transactional
  fun updateCapaStatus(
    id: UUID,
    dto: CapaStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): CapaView {
    val row = capaRepository.findById(id).orElseThrow { IllegalArgumentException("QUALITYOPS_CAPA_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("QUALITYOPS_CAPA_STATUS_REQUIRED")
    if (status !in CAPA_STATUSES) throw IllegalArgumentException("QUALITYOPS_CAPA_STATUS_INVALID")
    row.status = status
    if (status == "CLOSED") {
      row.closedAt = dto.closedAt ?: row.closedAt ?: Instant.now()
    } else if (dto.closedAt != null) {
      row.closedAt = dto.closedAt
    }
    dto.evidenceReference
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.evidenceReference = it }
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    return CapaView.from(capaRepository.save(row))
  }

  // -- mock surveys --

  @Transactional(readOnly = true)
  fun listSurveys(
    standard: String?,
    status: String?,
    hospitalId: UUID?,
  ): List<MockSurveyView> {
    val normalizedStandard = norm(standard)
    if (normalizedStandard != null && normalizedStandard !in SURVEY_STANDARDS) {
      throw IllegalArgumentException("QUALITYOPS_SURVEY_STANDARD_INVALID")
    }
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in SURVEY_STATUSES) {
      throw IllegalArgumentException("QUALITYOPS_SURVEY_STATUS_INVALID")
    }
    return surveyRepository.search(hospitalId, normalizedStandard, normalizedStatus).map { MockSurveyView.from(it) }
  }

  @Transactional
  fun createSurvey(
    dto: MockSurveyCreateDto,
    actorId: UUID,
  ): MockSurveyView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("QUALITYOPS_HOSPITAL_REQUIRED")
    val standard = norm(dto.standard) ?: throw IllegalArgumentException("QUALITYOPS_SURVEY_STANDARD_REQUIRED")
    if (standard !in SURVEY_STANDARDS) throw IllegalArgumentException("QUALITYOPS_SURVEY_STANDARD_INVALID")
    val status = norm(dto.status) ?: "PLANNED"
    if (status !in SURVEY_STATUSES) throw IllegalArgumentException("QUALITYOPS_SURVEY_STATUS_INVALID")
    validateSurveyScores(dto.score, dto.maxScore)
    val row =
      surveyRepository.save(
        MockSurvey(
          hospitalId = hospitalId,
          standard = standard,
          surveyDate = dto.surveyDate ?: LocalDate.now(),
          score = dto.score,
          maxScore = dto.maxScore,
          status = status,
          assessor = dto.assessor?.trim()?.ifEmpty { null },
          findings = dto.findings?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return MockSurveyView.from(row)
  }

  @Transactional
  fun updateSurveyStatus(
    id: UUID,
    dto: MockSurveyStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): MockSurveyView {
    val row = surveyRepository.findById(id).orElseThrow { IllegalArgumentException("QUALITYOPS_SURVEY_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("QUALITYOPS_SURVEY_STATUS_REQUIRED")
    if (status !in SURVEY_STATUSES) throw IllegalArgumentException("QUALITYOPS_SURVEY_STATUS_INVALID")
    if (dto.score != null) {
      validateSurveyScores(dto.score, row.maxScore)
      row.score = dto.score
    }
    row.status = status
    dto.findings
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.findings = it }
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    return MockSurveyView.from(surveyRepository.save(row))
  }

  private fun validateSurveyScores(
    score: Double?,
    maxScore: Double?,
  ) {
    score?.let {
      if (it < 0.0) throw IllegalArgumentException("QUALITYOPS_SURVEY_SCORE_INVALID")
    }
    maxScore?.let {
      if (it <= 0.0) throw IllegalArgumentException("QUALITYOPS_SURVEY_SCORE_INVALID")
    }
    if (score != null && maxScore != null && score > maxScore) {
      throw IllegalArgumentException("QUALITYOPS_SURVEY_SCORE_INVALID")
    }
  }

  // -- patient safety events --

  @Transactional(readOnly = true)
  fun listSafetyEvents(
    eventType: String?,
    severity: String?,
    status: String?,
    hospitalId: UUID?,
  ): List<SafetyEventView> {
    val normalizedType = norm(eventType)
    if (normalizedType != null && normalizedType !in EVENT_TYPES) {
      throw IllegalArgumentException("QUALITYOPS_EVENT_TYPE_INVALID")
    }
    val normalizedSeverity = norm(severity)
    if (normalizedSeverity != null && normalizedSeverity !in EVENT_SEVERITIES) {
      throw IllegalArgumentException("QUALITYOPS_EVENT_SEVERITY_INVALID")
    }
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in EVENT_STATUSES) {
      throw IllegalArgumentException("QUALITYOPS_EVENT_STATUS_INVALID")
    }
    return safetyEventRepository.search(hospitalId, normalizedType, normalizedSeverity, normalizedStatus).map { SafetyEventView.from(it) }
  }

  @Transactional
  fun createSafetyEvent(
    dto: SafetyEventCreateDto,
    actorId: UUID,
  ): SafetyEventView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("QUALITYOPS_HOSPITAL_REQUIRED")
    val eventType = norm(dto.eventType) ?: throw IllegalArgumentException("QUALITYOPS_EVENT_TYPE_REQUIRED")
    if (eventType !in EVENT_TYPES) throw IllegalArgumentException("QUALITYOPS_EVENT_TYPE_INVALID")
    val severity = norm(dto.severity) ?: throw IllegalArgumentException("QUALITYOPS_EVENT_SEVERITY_REQUIRED")
    if (severity !in EVENT_SEVERITIES) throw IllegalArgumentException("QUALITYOPS_EVENT_SEVERITY_INVALID")
    val description = dto.description?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("QUALITYOPS_EVENT_DESCRIPTION_REQUIRED")
    val status = norm(dto.status) ?: "REPORTED"
    if (status !in EVENT_STATUSES) throw IllegalArgumentException("QUALITYOPS_EVENT_STATUS_INVALID")
    val row =
      safetyEventRepository.save(
        PatientSafetyEvent(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          eventType = eventType,
          severity = severity,
          description = description,
          status = status,
          reportedBy = dto.reportedBy ?: actorId,
          reportedAt = Instant.now(),
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    if (row.severity == "SENTINEL") publishSentinel(row)
    return SafetyEventView.from(row)
  }

  @Transactional
  fun updateSafetyEventStatus(
    id: UUID,
    dto: SafetyEventStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): SafetyEventView {
    val row = safetyEventRepository.findById(id).orElseThrow { IllegalArgumentException("QUALITYOPS_EVENT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("QUALITYOPS_EVENT_STATUS_REQUIRED")
    if (status !in EVENT_STATUSES) throw IllegalArgumentException("QUALITYOPS_EVENT_STATUS_INVALID")
    row.status = status
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    return SafetyEventView.from(safetyEventRepository.save(row))
  }

  private fun publishSentinel(row: PatientSafetyEvent) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "qualityops.sentinel_event_reported",
        occurredAt = Instant.now(),
        source = "quality-ops-service",
        entityType = "patient_safety_event",
        entityId = row.id,
        hospitalId = row.hospitalId,
        payload =
          mapOf(
            "eventId" to row.id,
            "patientId" to row.patientId,
            "eventType" to row.eventType,
            "severity" to row.severity,
            "description" to row.description,
            "location" to "QUALITY",
          ),
      ),
    )
  }

  // -- summary --

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): QualityOpsSummaryView =
    QualityOpsSummaryView(
      activeIndicators = indicatorRepository.countActive(hospitalId),
      offTargetValues = valueRepository.countOffTarget(hospitalId),
      openCapa = capaRepository.countOpen(hospitalId),
      followUpSurveys = surveyRepository.countFollowUp(hospitalId),
      openSafetyEvents = safetyEventRepository.countOpen(hospitalId),
      sentinelEvents = safetyEventRepository.countSentinel(hospitalId),
    )

  private fun norm(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun round2(value: Double): Double = Math.round(value * 100.0) / 100.0

  companion object {
    val INDICATOR_CATEGORIES = setOf("CLINICAL", "INFECTION", "SAFETY", "PATIENT_EXPERIENCE", "OPERATIONAL")
    val INDICATOR_FREQUENCIES = setOf("MONTHLY", "QUARTERLY")
    val VALUE_STATUSES = setOf("ON_TARGET", "OFF_TARGET", "NO_DATA")
    val AUDIT_TYPES = setOf("MORTALITY", "MORBIDITY", "ANTIBIOTIC", "TRANSFUSION", "PRESCRIPTION", "CASE_RECORD", "OTHER")
    val AUDIT_STATUSES = setOf("DRAFT", "COMPLETED", "CLOSED")
    val CAPA_SOURCES = setOf("AUDIT", "INCIDENT", "INSPECTION", "INDICATOR")
    val CAPA_STATUSES = setOf("OPEN", "IN_PROGRESS", "VERIFIED", "CLOSED")
    val SURVEY_STANDARDS = setOf("NABH", "JCI", "NABL")
    val SURVEY_STATUSES = setOf("PLANNED", "COMPLETED", "FOLLOW_UP", "CLOSED")
    val EVENT_TYPES = setOf("FALL", "MEDICATION_ERROR", "PRESSURE_ULCER", "SUICIDE_ATTEMPT", "WRONG_SITE", "OTHER")
    val EVENT_SEVERITIES = setOf("NEAR_MISS", "MINOR", "MODERATE", "MAJOR", "SENTINEL")
    val EVENT_STATUSES = setOf("REPORTED", "UNDER_REVIEW", "RCA_DONE", "CLOSED")
  }
}
