package com.squamed.core.qualityops.api

import com.squamed.core.qualityops.domain.IndicatorValue
import com.squamed.core.qualityops.domain.MockSurvey
import com.squamed.core.qualityops.domain.PatientSafetyEvent
import com.squamed.core.qualityops.domain.QualityCapaAction
import com.squamed.core.qualityops.domain.QualityClinicalAudit
import com.squamed.core.qualityops.domain.QualityIndicator
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// -- quality indicators --

data class IndicatorCreateDto(
  val hospitalId: UUID? = null,
  val indicatorCode: String? = null,
  val indicatorName: String? = null,
  val category: String? = null,
  val targetValue: Double? = null,
  val unit: String? = null,
  val frequency: String? = null,
  val isActive: Boolean? = null,
  val notes: String? = null,
)

data class IndicatorStatusDto(
  val isActive: Boolean? = null,
  val notes: String? = null,
)

data class IndicatorView(
  val id: UUID?,
  val hospitalId: UUID,
  val indicatorCode: String,
  val indicatorName: String,
  val category: String,
  val targetValue: Double?,
  val unit: String?,
  val frequency: String,
  val isActive: Boolean,
  val notes: String?,
) {
  companion object {
    fun from(e: QualityIndicator) =
      IndicatorView(
        e.id,
        e.hospitalId,
        e.indicatorCode,
        e.indicatorName,
        e.category,
        e.targetValue,
        e.unit,
        e.frequency,
        e.isActive,
        e.notes,
      )
  }
}

// -- indicator values --

data class IndicatorValueCreateDto(
  val hospitalId: UUID? = null,
  val indicatorId: UUID? = null,
  val period: String? = null,
  val numerator: Int? = null,
  val denominator: Int? = null,
  val value: Double? = null,
  val status: String? = null,
  val recordedBy: UUID? = null,
  val notes: String? = null,
)

data class IndicatorValueStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class IndicatorValueView(
  val id: UUID?,
  val hospitalId: UUID,
  val indicatorId: UUID,
  val period: String,
  val numerator: Int?,
  val denominator: Int?,
  val value: Double?,
  val status: String,
  val recordedBy: UUID?,
  val recordedAt: Instant,
  val notes: String?,
) {
  companion object {
    fun from(e: IndicatorValue) =
      IndicatorValueView(
        e.id,
        e.hospitalId,
        e.indicatorId,
        e.period,
        e.numerator,
        e.denominator,
        e.value,
        e.status,
        e.recordedBy,
        e.recordedAt,
        e.notes,
      )
  }
}

// -- clinical audits --

data class ClinicalAuditCreateDto(
  val hospitalId: UUID? = null,
  val auditType: String? = null,
  val auditDate: LocalDate? = null,
  val department: String? = null,
  val totalCases: Int? = null,
  val compliantCases: Int? = null,
  val compliancePct: Double? = null,
  val findings: String? = null,
  val recommendations: String? = null,
  val status: String? = null,
  val auditedBy: UUID? = null,
  val notes: String? = null,
)

data class ClinicalAuditStatusDto(
  val status: String? = null,
  val findings: String? = null,
  val recommendations: String? = null,
  val notes: String? = null,
)

data class ClinicalAuditView(
  val id: UUID?,
  val hospitalId: UUID,
  val auditType: String,
  val auditDate: LocalDate,
  val department: String?,
  val totalCases: Int,
  val compliantCases: Int,
  val compliancePct: Double?,
  val findings: String?,
  val recommendations: String?,
  val status: String,
  val auditedBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: QualityClinicalAudit) =
      ClinicalAuditView(
        e.id,
        e.hospitalId,
        e.auditType,
        e.auditDate,
        e.department,
        e.totalCases,
        e.compliantCases,
        e.compliancePct,
        e.findings,
        e.recommendations,
        e.status,
        e.auditedBy,
        e.notes,
      )
  }
}

// -- CAPA actions --

data class CapaCreateDto(
  val hospitalId: UUID? = null,
  val sourceType: String? = null,
  val sourceReference: String? = null,
  val rootCause: String? = null,
  val correctiveAction: String? = null,
  val preventiveAction: String? = null,
  val owner: String? = null,
  val dueDate: LocalDate? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class CapaStatusDto(
  val status: String? = null,
  val closedAt: Instant? = null,
  val evidenceReference: String? = null,
  val notes: String? = null,
)

data class CapaView(
  val id: UUID?,
  val hospitalId: UUID,
  val sourceType: String,
  val sourceReference: String?,
  val rootCause: String?,
  val correctiveAction: String?,
  val preventiveAction: String?,
  val owner: String?,
  val dueDate: LocalDate?,
  val status: String,
  val closedAt: Instant?,
  val evidenceReference: String?,
  val notes: String?,
) {
  companion object {
    fun from(e: QualityCapaAction) =
      CapaView(
        e.id,
        e.hospitalId,
        e.sourceType,
        e.sourceReference,
        e.rootCause,
        e.correctiveAction,
        e.preventiveAction,
        e.owner,
        e.dueDate,
        e.status,
        e.closedAt,
        e.evidenceReference,
        e.notes,
      )
  }
}

// -- mock surveys --

data class MockSurveyCreateDto(
  val hospitalId: UUID? = null,
  val standard: String? = null,
  val surveyDate: LocalDate? = null,
  val score: Double? = null,
  val maxScore: Double? = null,
  val status: String? = null,
  val assessor: String? = null,
  val findings: String? = null,
  val notes: String? = null,
)

data class MockSurveyStatusDto(
  val status: String? = null,
  val score: Double? = null,
  val findings: String? = null,
  val notes: String? = null,
)

data class MockSurveyView(
  val id: UUID?,
  val hospitalId: UUID,
  val standard: String,
  val surveyDate: LocalDate,
  val score: Double?,
  val maxScore: Double?,
  val status: String,
  val assessor: String?,
  val findings: String?,
  val notes: String?,
) {
  companion object {
    fun from(e: MockSurvey) =
      MockSurveyView(
        e.id,
        e.hospitalId,
        e.standard,
        e.surveyDate,
        e.score,
        e.maxScore,
        e.status,
        e.assessor,
        e.findings,
        e.notes,
      )
  }
}

// -- patient safety events --

data class SafetyEventCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val eventType: String? = null,
  val severity: String? = null,
  val description: String? = null,
  val status: String? = null,
  val reportedBy: UUID? = null,
  val notes: String? = null,
)

data class SafetyEventStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class SafetyEventView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID?,
  val eventType: String,
  val severity: String,
  val description: String,
  val status: String,
  val reportedBy: UUID?,
  val reportedAt: Instant,
  val notes: String?,
) {
  companion object {
    fun from(e: PatientSafetyEvent) =
      SafetyEventView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.eventType,
        e.severity,
        e.description,
        e.status,
        e.reportedBy,
        e.reportedAt,
        e.notes,
      )
  }
}

// -- summary --

data class QualityOpsSummaryView(
  val activeIndicators: Long,
  val offTargetValues: Long,
  val openCapa: Long,
  val followUpSurveys: Long,
  val openSafetyEvents: Long,
  val sentinelEvents: Long,
)
