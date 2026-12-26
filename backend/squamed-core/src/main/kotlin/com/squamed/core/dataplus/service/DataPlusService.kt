package com.squamed.core.dataplus.service

import com.squamed.core.dataplus.api.DataPlusDqRuleDto
import com.squamed.core.dataplus.api.DataPlusDqRuleRequest
import com.squamed.core.dataplus.api.DataPlusDqRuleStatusRequest
import com.squamed.core.dataplus.api.DataPlusDqRunDto
import com.squamed.core.dataplus.api.DataPlusDqRunRequest
import com.squamed.core.dataplus.api.DataPlusEmpiCandidateDto
import com.squamed.core.dataplus.api.DataPlusEmpiCandidateRequest
import com.squamed.core.dataplus.api.DataPlusLineageDto
import com.squamed.core.dataplus.api.DataPlusLineageRequest
import com.squamed.core.dataplus.api.DataPlusPopulationMetricDto
import com.squamed.core.dataplus.api.DataPlusPopulationMetricRequest
import com.squamed.core.dataplus.api.DataPlusRegistryExportDto
import com.squamed.core.dataplus.api.DataPlusRegistryExportRequest
import com.squamed.core.dataplus.api.DataPlusResearchExtractDto
import com.squamed.core.dataplus.api.DataPlusResearchExtractRequest
import com.squamed.core.dataplus.api.DataPlusStatusRequest
import com.squamed.core.dataplus.api.DataPlusTenantCheckDto
import com.squamed.core.dataplus.api.DataPlusTenantCheckRequest
import com.squamed.core.dataplus.domain.DataPlusDqRule
import com.squamed.core.dataplus.domain.DataPlusDqRun
import com.squamed.core.dataplus.domain.DataPlusEmpiCandidate
import com.squamed.core.dataplus.domain.DataPlusLineage
import com.squamed.core.dataplus.domain.DataPlusPopulationMetric
import com.squamed.core.dataplus.domain.DataPlusRegistryExport
import com.squamed.core.dataplus.domain.DataPlusResearchExtract
import com.squamed.core.dataplus.domain.DataPlusTenantCheck
import com.squamed.core.dataplus.repository.DataPlusDqRuleRepository
import com.squamed.core.dataplus.repository.DataPlusDqRunRepository
import com.squamed.core.dataplus.repository.DataPlusEmpiCandidateRepository
import com.squamed.core.dataplus.repository.DataPlusLineageRepository
import com.squamed.core.dataplus.repository.DataPlusPopulationMetricRepository
import com.squamed.core.dataplus.repository.DataPlusRegistryExportRepository
import com.squamed.core.dataplus.repository.DataPlusResearchExtractRepository
import com.squamed.core.dataplus.repository.DataPlusTenantCheckRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class DataPlusService(
  private val lineageRepository: DataPlusLineageRepository,
  private val dqRuleRepository: DataPlusDqRuleRepository,
  private val dqRunRepository: DataPlusDqRunRepository,
  private val metricRepository: DataPlusPopulationMetricRepository,
  private val researchRepository: DataPlusResearchExtractRepository,
  private val registryRepository: DataPlusRegistryExportRepository,
  private val empiRepository: DataPlusEmpiCandidateRepository,
  private val tenantCheckRepository: DataPlusTenantCheckRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val LINEAGE_STATUSES = setOf("ACTIVE", "DEPRECATED")
    val DQ_RULE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val DQ_SEVERITIES = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
    val DQ_RUN_STATUSES = setOf("PASS", "WARN", "FAIL")
    val METRIC_STATUSES = setOf("DRAFT", "PUBLISHED")
    val RESEARCH_STATUSES = setOf("REQUESTED", "APPROVED", "REJECTED", "COMPLETED")
    val REGISTRY_STATUSES = setOf("DRAFT", "SUBMITTED", "ACCEPTED")
    val EMPI_STATUSES = setOf("PENDING", "MATCHED", "REJECTED")
    val TENANT_CHECK_RESULTS = setOf("PASS", "FAIL")
  }

  // --- Lineage -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun lineage(
    hospitalId: UUID,
    status: String?,
  ): List<DataPlusLineageDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in LINEAGE_STATUSES) { "DATAPLUS_LINEAGE_STATUS_INVALID" }
    return lineageRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { DataPlusLineageDto.from(it) }
  }

  @Transactional
  fun createLineage(
    hospitalId: UUID,
    req: DataPlusLineageRequest,
  ): DataPlusLineageDto {
    val source = req.sourceEntity?.trim().orEmpty()
    require(source.isNotEmpty() && source.length <= 160) { "DATAPLUS_LINEAGE_SOURCE_INVALID" }
    val target = req.targetEntity?.trim().orEmpty()
    require(target.isNotEmpty() && target.length <= 160) { "DATAPLUS_LINEAGE_TARGET_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in LINEAGE_STATUSES) { "DATAPLUS_LINEAGE_STATUS_INVALID" }
    val saved =
      lineageRepository.save(
        DataPlusLineage(
          hospitalId = hospitalId,
          sourceEntity = source,
          targetEntity = target,
          transformRule = req.transformRule?.trim()?.ifEmpty { null },
          status = status,
        ),
      )
    return DataPlusLineageDto.from(saved)
  }

  // --- DQ rules ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun dqRules(
    hospitalId: UUID,
    status: String?,
  ): List<DataPlusDqRuleDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DQ_RULE_STATUSES) { "DATAPLUS_DQ_RULE_STATUS_INVALID" }
    return dqRuleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || (if (it.active) "ACTIVE" else "INACTIVE") == st }
      .map { DataPlusDqRuleDto.from(it) }
  }

  @Transactional
  fun createDqRule(
    hospitalId: UUID,
    req: DataPlusDqRuleRequest,
  ): DataPlusDqRuleDto {
    val code = req.ruleCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "DATAPLUS_DQ_RULE_CODE_INVALID" }
    val dataset = req.dataset?.trim().orEmpty()
    require(dataset.isNotEmpty() && dataset.length <= 120) { "DATAPLUS_DQ_RULE_DATASET_INVALID" }
    val severity =
      req.severity
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "MEDIUM"
    require(severity in DQ_SEVERITIES) { "DATAPLUS_DQ_RULE_SEVERITY_INVALID" }
    val saved =
      dqRuleRepository.save(
        DataPlusDqRule(
          hospitalId = hospitalId,
          ruleCode = code,
          dataset = dataset,
          ruleSql = req.ruleSql?.trim()?.ifEmpty { null },
          severity = severity,
          active = true,
        ),
      )
    return DataPlusDqRuleDto.from(saved)
  }

  @Transactional
  fun updateDqRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: DataPlusDqRuleStatusRequest,
  ): DataPlusDqRuleDto {
    val rule =
      dqRuleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DATAPLUS_DQ_RULE_NOT_FOUND")
    val active =
      req.status?.let {
        val st = it.trim().uppercase()
        require(st in DQ_RULE_STATUSES) { "DATAPLUS_DQ_RULE_STATUS_INVALID" }
        st == "ACTIVE"
      } ?: req.active ?: throw IllegalArgumentException("DATAPLUS_DQ_RULE_STATUS_INVALID")
    rule.active = active
    return DataPlusDqRuleDto.from(dqRuleRepository.save(rule))
  }

  // --- DQ runs -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun dqRuns(
    hospitalId: UUID,
    status: String?,
    dataset: String?,
  ): List<DataPlusDqRunDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DQ_RUN_STATUSES) { "DATAPLUS_DQ_RUN_STATUS_INVALID" }
    val ds = dataset?.trim()?.ifEmpty { null }
    return dqRunRepository
      .findByHospitalIdOrderByRanAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { ds == null || it.dataset == ds }
      .map { DataPlusDqRunDto.from(it) }
  }

  @Transactional
  fun createDqRun(
    hospitalId: UUID,
    req: DataPlusDqRunRequest,
  ): DataPlusDqRunDto {
    val dataset = req.dataset?.trim().orEmpty()
    require(dataset.isNotEmpty() && dataset.length <= 120) { "DATAPLUS_DQ_RUN_DATASET_INVALID" }
    val passed = req.passedRows ?: 0
    val failed = req.failedRows ?: 0
    require(passed >= 0 && failed >= 0) { "DATAPLUS_DQ_RUN_COUNTS_INVALID" }
    req.ruleId?.let {
      dqRuleRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("DATAPLUS_DQ_RULE_NOT_FOUND")
    }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: if (failed > 0) "FAIL" else "PASS"
    require(status in DQ_RUN_STATUSES) { "DATAPLUS_DQ_RUN_STATUS_INVALID" }
    val saved =
      dqRunRepository.save(
        DataPlusDqRun(
          hospitalId = hospitalId,
          ruleId = req.ruleId,
          dataset = dataset,
          passedRows = passed,
          failedRows = failed,
          status = status,
          ranAt = req.ranAt ?: Instant.now(),
        ),
      )
    if (saved.status == "FAIL") {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "dataplus.dq_failed",
          occurredAt = Instant.now(),
          source = "dataplus",
          entityType = "dq_run",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "dqRunId" to saved.id,
              "ruleId" to saved.ruleId,
              "datasetId" to saved.dataset,
              "passedRows" to saved.passedRows,
              "failedRows" to saved.failedRows,
              "status" to saved.status,
              "location" to "DATA_PLUS",
            ),
        ),
      )
    }
    return DataPlusDqRunDto.from(saved)
  }

  // --- Population metrics --------------------------------------------------
  @Transactional(readOnly = true)
  fun populationMetrics(
    hospitalId: UUID,
    status: String?,
    period: String?,
  ): List<DataPlusPopulationMetricDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in METRIC_STATUSES) { "DATAPLUS_METRIC_STATUS_INVALID" }
    val pd = period?.trim()?.ifEmpty { null }
    return metricRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { pd == null || it.period == pd }
      .map { DataPlusPopulationMetricDto.from(it) }
  }

  @Transactional
  fun createPopulationMetric(
    hospitalId: UUID,
    req: DataPlusPopulationMetricRequest,
  ): DataPlusPopulationMetricDto {
    val code = req.metricCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "DATAPLUS_METRIC_CODE_INVALID" }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 40) { "DATAPLUS_METRIC_PERIOD_INVALID" }
    val value = req.value ?: throw IllegalArgumentException("DATAPLUS_METRIC_VALUE_REQUIRED")
    require(value >= BigDecimal.ZERO) { "DATAPLUS_METRIC_VALUE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PUBLISHED"
    require(status in METRIC_STATUSES) { "DATAPLUS_METRIC_STATUS_INVALID" }
    val saved =
      metricRepository.save(
        DataPlusPopulationMetric(
          hospitalId = hospitalId,
          metricCode = code,
          district =
            req.district
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          period = period,
          value = value,
          unit =
            req.unit
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return DataPlusPopulationMetricDto.from(saved)
  }

  @Transactional
  fun updatePopulationMetricStatus(
    id: UUID,
    hospitalId: UUID,
    req: DataPlusStatusRequest,
  ): DataPlusPopulationMetricDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in METRIC_STATUSES) { "DATAPLUS_METRIC_STATUS_INVALID" }
    val metric =
      metricRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DATAPLUS_METRIC_NOT_FOUND")
    metric.status = status
    return DataPlusPopulationMetricDto.from(metricRepository.save(metric))
  }

  // --- Research extracts ---------------------------------------------------
  @Transactional(readOnly = true)
  fun researchExtracts(
    hospitalId: UUID,
    status: String?,
  ): List<DataPlusResearchExtractDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RESEARCH_STATUSES) { "DATAPLUS_RESEARCH_STATUS_INVALID" }
    return researchRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { DataPlusResearchExtractDto.from(it) }
  }

  @Transactional
  fun createResearchExtract(
    hospitalId: UUID,
    req: DataPlusResearchExtractRequest,
  ): DataPlusResearchExtractDto {
    val code = req.studyCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "DATAPLUS_RESEARCH_STUDY_CODE_INVALID" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 240) { "DATAPLUS_RESEARCH_TITLE_INVALID" }
    val saved =
      researchRepository.save(
        DataPlusResearchExtract(
          hospitalId = hospitalId,
          studyCode = code,
          title = title,
          consentRequired = req.consentRequired ?: true,
          deidentified = req.deidentified ?: true,
          status = "REQUESTED",
        ),
      )
    return DataPlusResearchExtractDto.from(saved)
  }

  @Transactional
  fun updateResearchExtractStatus(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
    req: DataPlusStatusRequest,
  ): DataPlusResearchExtractDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RESEARCH_STATUSES) { "DATAPLUS_RESEARCH_STATUS_INVALID" }
    val extract =
      researchRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DATAPLUS_RESEARCH_NOT_FOUND")
    val wasApproved = extract.status == "APPROVED"
    extract.status = status
    if (status == "APPROVED") {
      extract.approvedBy = actorId
      extract.approvedAt = Instant.now()
    } else if (status == "REQUESTED" || status == "REJECTED") {
      extract.approvedBy = null
      extract.approvedAt = null
    }
    val saved = researchRepository.save(extract)
    if (status == "APPROVED" && !wasApproved) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "dataplus.research_approved",
          occurredAt = Instant.now(),
          source = "dataplus",
          entityType = "research_extract",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "researchExtractId" to saved.id,
              "studyCode" to saved.studyCode,
              "title" to saved.title,
              "consentRequired" to saved.consentRequired,
              "deidentified" to saved.deidentified,
              "status" to saved.status,
              "approvedBy" to saved.approvedBy,
              "location" to "DATA_PLUS",
            ),
        ),
      )
    }
    return DataPlusResearchExtractDto.from(saved)
  }

  // --- Registry exports ----------------------------------------------------
  @Transactional(readOnly = true)
  fun registryExports(
    hospitalId: UUID,
    status: String?,
  ): List<DataPlusRegistryExportDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in REGISTRY_STATUSES) { "DATAPLUS_REGISTRY_STATUS_INVALID" }
    return registryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { DataPlusRegistryExportDto.from(it) }
  }

  @Transactional
  fun createRegistryExport(
    hospitalId: UUID,
    req: DataPlusRegistryExportRequest,
  ): DataPlusRegistryExportDto {
    val code = req.registryCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "DATAPLUS_REGISTRY_CODE_INVALID" }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 40) { "DATAPLUS_REGISTRY_PERIOD_INVALID" }
    val rowCount = req.rowCount ?: 0
    require(rowCount >= 0) { "DATAPLUS_REGISTRY_ROW_COUNT_INVALID" }
    val saved =
      registryRepository.save(
        DataPlusRegistryExport(
          hospitalId = hospitalId,
          registryCode = code,
          period = period,
          rowCount = rowCount,
          status = "DRAFT",
        ),
      )
    return DataPlusRegistryExportDto.from(saved)
  }

  @Transactional
  fun updateRegistryExportStatus(
    id: UUID,
    hospitalId: UUID,
    req: DataPlusStatusRequest,
  ): DataPlusRegistryExportDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in REGISTRY_STATUSES) { "DATAPLUS_REGISTRY_STATUS_INVALID" }
    val export =
      registryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DATAPLUS_REGISTRY_NOT_FOUND")
    val wasSubmitted = export.status == "SUBMITTED" || export.status == "ACCEPTED"
    export.status = status
    if (status == "SUBMITTED" || status == "ACCEPTED") {
      export.exportedAt = export.exportedAt ?: Instant.now()
    } else {
      export.exportedAt = null
    }
    val saved = registryRepository.save(export)
    if (status == "SUBMITTED" && !wasSubmitted) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "dataplus.registry_submitted",
          occurredAt = Instant.now(),
          source = "dataplus",
          entityType = "registry_export",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "registryExportId" to saved.id,
              "registryCode" to saved.registryCode,
              "period" to saved.period,
              "rowCount" to saved.rowCount,
              "status" to saved.status,
              "location" to "DATA_PLUS",
            ),
        ),
      )
    }
    return DataPlusRegistryExportDto.from(saved)
  }

  // --- EMPI candidates -----------------------------------------------------
  @Transactional(readOnly = true)
  fun empiCandidates(
    hospitalId: UUID,
    status: String?,
  ): List<DataPlusEmpiCandidateDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in EMPI_STATUSES) { "DATAPLUS_EMPI_STATUS_INVALID" }
    return empiRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { DataPlusEmpiCandidateDto.from(it) }
  }

  @Transactional
  fun createEmpiCandidate(
    hospitalId: UUID,
    req: DataPlusEmpiCandidateRequest,
  ): DataPlusEmpiCandidateDto {
    val score = req.matchScore ?: throw IllegalArgumentException("DATAPLUS_EMPI_SCORE_REQUIRED")
    require(score >= BigDecimal.ZERO && score <= BigDecimal(100)) { "DATAPLUS_EMPI_SCORE_INVALID" }
    require(req.leftPatientId != null || req.rightPatientId != null) { "DATAPLUS_EMPI_PATIENT_REQUIRED" }
    val saved =
      empiRepository.save(
        DataPlusEmpiCandidate(
          hospitalId = hospitalId,
          leftPatientId = req.leftPatientId,
          rightPatientId = req.rightPatientId,
          matchScore = score,
          status = "PENDING",
        ),
      )
    return DataPlusEmpiCandidateDto.from(saved)
  }

  @Transactional
  fun updateEmpiCandidateStatus(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
    req: DataPlusStatusRequest,
  ): DataPlusEmpiCandidateDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in EMPI_STATUSES) { "DATAPLUS_EMPI_STATUS_INVALID" }
    val candidate =
      empiRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DATAPLUS_EMPI_NOT_FOUND")
    candidate.status = status
    if (status == "MATCHED" || status == "REJECTED") {
      candidate.reviewedBy = actorId
      candidate.reviewedAt = Instant.now()
    } else {
      candidate.reviewedBy = null
      candidate.reviewedAt = null
    }
    return DataPlusEmpiCandidateDto.from(empiRepository.save(candidate))
  }

  // --- Tenant isolation checks --------------------------------------------
  @Transactional(readOnly = true)
  fun tenantChecks(
    hospitalId: UUID,
    result: String?,
  ): List<DataPlusTenantCheckDto> {
    val rs = result?.trim()?.uppercase()?.ifEmpty { null }
    if (rs != null) require(rs in TENANT_CHECK_RESULTS) { "DATAPLUS_TENANT_CHECK_RESULT_INVALID" }
    return tenantCheckRepository
      .findByHospitalIdOrderByCheckedAtDesc(hospitalId)
      .filter { rs == null || it.result == rs }
      .map { DataPlusTenantCheckDto.from(it) }
  }

  @Transactional
  fun createTenantCheck(
    hospitalId: UUID,
    req: DataPlusTenantCheckRequest,
  ): DataPlusTenantCheckDto {
    val name = req.checkName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "DATAPLUS_TENANT_CHECK_NAME_INVALID" }
    val result =
      req.result
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PASS"
    require(result in TENANT_CHECK_RESULTS) { "DATAPLUS_TENANT_CHECK_RESULT_INVALID" }
    val saved =
      tenantCheckRepository.save(
        DataPlusTenantCheck(
          hospitalId = hospitalId,
          checkName = name,
          result = result,
          details = req.details?.trim()?.ifEmpty { null },
          checkedAt = Instant.now(),
        ),
      )
    return DataPlusTenantCheckDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val lineage = lineageRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val rules = dqRuleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val runs = dqRunRepository.findByHospitalIdOrderByRanAtDesc(hospitalId)
    val metrics = metricRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val research = researchRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val registry = registryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val empi = empiRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val checks = tenantCheckRepository.findByHospitalIdOrderByCheckedAtDesc(hospitalId)
    return mapOf(
      "activeLineage" to lineage.count { it.status == "ACTIVE" },
      "activeDqRules" to rules.count { it.active },
      "failedDqRuns" to runs.count { it.status == "FAIL" },
      "publishedMetrics" to metrics.count { it.status == "PUBLISHED" },
      "pendingResearch" to research.count { it.status == "REQUESTED" },
      "draftRegistryExports" to registry.count { it.status == "DRAFT" },
      "pendingEmpiCandidates" to empi.count { it.status == "PENDING" },
      "failedTenantChecks" to checks.count { it.result == "FAIL" },
    )
  }
}
