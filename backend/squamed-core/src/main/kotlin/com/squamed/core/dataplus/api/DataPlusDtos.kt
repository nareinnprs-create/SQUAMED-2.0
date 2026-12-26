package com.squamed.core.dataplus.api

import com.squamed.core.dataplus.domain.DataPlusDqRule
import com.squamed.core.dataplus.domain.DataPlusDqRun
import com.squamed.core.dataplus.domain.DataPlusEmpiCandidate
import com.squamed.core.dataplus.domain.DataPlusLineage
import com.squamed.core.dataplus.domain.DataPlusPopulationMetric
import com.squamed.core.dataplus.domain.DataPlusRegistryExport
import com.squamed.core.dataplus.domain.DataPlusResearchExtract
import com.squamed.core.dataplus.domain.DataPlusTenantCheck
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class DataPlusLineageDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val sourceEntity: String,
  val targetEntity: String,
  val transformRule: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DataPlusLineage) =
      DataPlusLineageDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        sourceEntity = entity.sourceEntity,
        targetEntity = entity.targetEntity,
        transformRule = entity.transformRule,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DataPlusLineageRequest(
  val sourceEntity: String? = null,
  val targetEntity: String? = null,
  val transformRule: String? = null,
  val status: String? = null,
)

data class DataPlusDqRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleCode: String,
  val dataset: String,
  val ruleSql: String?,
  val severity: String,
  val active: Boolean,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DataPlusDqRule) =
      DataPlusDqRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ruleCode = entity.ruleCode,
        dataset = entity.dataset,
        ruleSql = entity.ruleSql,
        severity = entity.severity,
        active = entity.active,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DataPlusDqRuleRequest(
  val ruleCode: String? = null,
  val dataset: String? = null,
  val ruleSql: String? = null,
  val severity: String? = null,
)

data class DataPlusDqRuleStatusRequest(
  val status: String? = null,
  val active: Boolean? = null,
)

data class DataPlusDqRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleId: UUID?,
  val dataset: String,
  val passedRows: Int,
  val failedRows: Int,
  val status: String,
  val ranAt: Instant?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: DataPlusDqRun) =
      DataPlusDqRunDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ruleId = entity.ruleId,
        dataset = entity.dataset,
        passedRows = entity.passedRows,
        failedRows = entity.failedRows,
        status = entity.status,
        ranAt = entity.ranAt,
        createdAt = entity.createdAt,
      )
  }
}

data class DataPlusDqRunRequest(
  val ruleId: UUID? = null,
  val dataset: String? = null,
  val passedRows: Int? = null,
  val failedRows: Int? = null,
  val status: String? = null,
  val ranAt: Instant? = null,
)

data class DataPlusPopulationMetricDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val metricCode: String,
  val district: String?,
  val period: String,
  val value: BigDecimal,
  val unit: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DataPlusPopulationMetric) =
      DataPlusPopulationMetricDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        metricCode = entity.metricCode,
        district = entity.district,
        period = entity.period,
        value = entity.value,
        unit = entity.unit,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DataPlusPopulationMetricRequest(
  val metricCode: String? = null,
  val district: String? = null,
  val period: String? = null,
  val value: BigDecimal? = null,
  val unit: String? = null,
  val status: String? = null,
)

data class DataPlusStatusRequest(
  val status: String? = null,
)

data class DataPlusResearchExtractDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val studyCode: String,
  val title: String,
  val consentRequired: Boolean,
  val deidentified: Boolean,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DataPlusResearchExtract) =
      DataPlusResearchExtractDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        studyCode = entity.studyCode,
        title = entity.title,
        consentRequired = entity.consentRequired,
        deidentified = entity.deidentified,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DataPlusResearchExtractRequest(
  val studyCode: String? = null,
  val title: String? = null,
  val consentRequired: Boolean? = null,
  val deidentified: Boolean? = null,
)

data class DataPlusRegistryExportDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val registryCode: String,
  val period: String,
  val rowCount: Int,
  val status: String,
  val exportedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DataPlusRegistryExport) =
      DataPlusRegistryExportDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        registryCode = entity.registryCode,
        period = entity.period,
        rowCount = entity.rowCount,
        status = entity.status,
        exportedAt = entity.exportedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DataPlusRegistryExportRequest(
  val registryCode: String? = null,
  val period: String? = null,
  val rowCount: Int? = null,
)

data class DataPlusEmpiCandidateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val leftPatientId: UUID?,
  val rightPatientId: UUID?,
  val matchScore: BigDecimal,
  val status: String,
  val reviewedBy: UUID?,
  val reviewedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DataPlusEmpiCandidate) =
      DataPlusEmpiCandidateDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        leftPatientId = entity.leftPatientId,
        rightPatientId = entity.rightPatientId,
        matchScore = entity.matchScore,
        status = entity.status,
        reviewedBy = entity.reviewedBy,
        reviewedAt = entity.reviewedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DataPlusEmpiCandidateRequest(
  val leftPatientId: UUID? = null,
  val rightPatientId: UUID? = null,
  val matchScore: BigDecimal? = null,
)

data class DataPlusTenantCheckDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val checkName: String,
  val result: String,
  val details: String?,
  val checkedAt: Instant?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: DataPlusTenantCheck) =
      DataPlusTenantCheckDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        checkName = entity.checkName,
        result = entity.result,
        details = entity.details,
        checkedAt = entity.checkedAt,
        createdAt = entity.createdAt,
      )
  }
}

data class DataPlusTenantCheckRequest(
  val checkName: String? = null,
  val result: String? = null,
  val details: String? = null,
)
