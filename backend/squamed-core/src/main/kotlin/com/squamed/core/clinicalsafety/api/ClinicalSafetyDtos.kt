package com.squamed.core.clinicalsafety.api

import com.squamed.core.clinicalsafety.domain.ClinicalSafetyAudit
import com.squamed.core.clinicalsafety.domain.CriticalResultEscalation
import com.squamed.core.clinicalsafety.domain.OrderSetItem
import com.squamed.core.clinicalsafety.domain.OrderSetTemplate
import com.squamed.core.clinicalsafety.domain.PathwayTemplate
import com.squamed.core.clinicalsafety.domain.PatientHistoryEntry
import com.squamed.core.clinicalsafety.domain.ProblemListEntry
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class ProblemCreateDto(
  val code: String? = null,
  val system: String? = null,
  val description: String,
  val onsetDate: LocalDate? = null,
  val priority: String? = null,
  val notes: String? = null,
  val encounterId: UUID? = null,
)

data class ProblemStatusDto(
  val status: String,
)

data class ProblemView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val encounterId: UUID?,
  val code: String?,
  val system: String,
  val description: String,
  val onsetDate: LocalDate?,
  val status: String,
  val priority: String,
  val notes: String?,
  val resolvedAt: Instant?,
  val recordedAt: Instant?,
) {
  companion object {
    fun from(e: ProblemListEntry) =
      ProblemView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.encounterId,
        e.code,
        e.system,
        e.description,
        e.onsetDate,
        e.status,
        e.priority,
        e.notes,
        e.resolvedAt,
        e.recordedAt,
      )
  }
}

data class HistoryEntryCreateDto(
  val historyType: String,
  val category: String? = null,
  val description: String,
  val onsetDate: LocalDate? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class HistoryEntryView(
  val id: UUID?,
  val patientId: UUID,
  val historyType: String,
  val category: String?,
  val description: String,
  val onsetDate: LocalDate?,
  val status: String,
  val notes: String?,
  val source: String = "structured",
  val recordedAt: Instant?,
) {
  companion object {
    fun from(e: PatientHistoryEntry) =
      HistoryEntryView(e.id, e.patientId, e.historyType, e.category, e.description, e.onsetDate, e.status, e.notes, "structured", e.recordedAt)
  }
}

data class ImmunizationSummaryView(
  val id: UUID?,
  val vaccineCode: String,
  val vaccineName: String,
  val scheduleType: String,
  val doseNumber: Int,
  val dueDate: LocalDate,
  val administeredDate: LocalDate?,
  val status: String,
)

data class GrowthPointView(
  val visitDate: LocalDate,
  val ageMonths: Int?,
  val weightKg: Double?,
  val heightCm: Double?,
  val headCircumferenceCm: Double?,
  val bmi: Double?,
  val weightForAgePercentile: Double?,
  val heightForAgePercentile: Double?,
  val bmiPercentile: Double?,
  val growthStatus: String?,
)

data class ClinicalContextSummaryView(
  val patientId: UUID,
  val problems: List<ProblemView>,
  val histories: List<HistoryEntryView>,
  val immunizations: List<ImmunizationSummaryView>,
  val growth: List<GrowthPointView>,
)

data class OrderSetItemDto(
  val orderType: String,
  val orderCode: String? = null,
  val orderName: String,
  val priority: String? = null,
  val instructions: String? = null,
)

data class OrderSetCreateDto(
  val code: String,
  val name: String,
  val description: String? = null,
  val category: String? = null,
  val items: List<OrderSetItemDto> = emptyList(),
)

data class OrderSetItemView(
  val id: UUID?,
  val orderType: String,
  val orderCode: String?,
  val orderName: String,
  val defaultPriority: String,
  val defaultInstructions: String?,
  val sortOrder: Int,
) {
  companion object {
    fun from(e: OrderSetItem) = OrderSetItemView(e.id, e.orderType, e.orderCode, e.orderName, e.defaultPriority, e.defaultInstructions, e.sortOrder)
  }
}

data class OrderSetView(
  val id: UUID?,
  val hospitalId: UUID?,
  val code: String,
  val name: String,
  val description: String?,
  val category: String?,
  val isActive: Boolean,
  val items: List<OrderSetItemView>,
) {
  companion object {
    fun from(
      e: OrderSetTemplate,
      items: List<OrderSetItem>,
    ) = OrderSetView(e.id, e.hospitalId, e.code, e.name, e.description, e.category, e.isActive, items.map { OrderSetItemView.from(it) })
  }
}

data class ApplyTemplateDto(
  val encounterId: UUID,
  val patientMrn: String? = null,
)

data class PathwayCreateDto(
  val code: String,
  val name: String,
  val description: String? = null,
  val conditionName: String? = null,
  val steps: List<OrderSetItemDto> = emptyList(),
)

data class PathwayView(
  val id: UUID?,
  val hospitalId: UUID?,
  val code: String,
  val name: String,
  val description: String?,
  val conditionName: String?,
  val steps: List<OrderSetItemDto>,
  val isActive: Boolean,
) {
  companion object {
    fun from(
      e: PathwayTemplate,
      steps: List<OrderSetItemDto>,
    ) = PathwayView(e.id, e.hospitalId, e.code, e.name, e.description, e.conditionName, steps, e.isActive)
  }
}

data class SmartOrderSuggestionView(
  val source: String,
  val orderType: String,
  val orderCode: String?,
  val orderName: String,
  val priority: String,
  val instructions: String?,
  val detail: String? = null,
)

data class ClinicalAuditCreateDto(
  val reviewType: String? = null,
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val title: String,
  val criteria: String? = null,
  val dueDate: LocalDate? = null,
)

data class ClinicalAuditCompleteDto(
  val findings: String? = null,
  val recommendations: String? = null,
  val score: Int? = null,
  val outcome: String? = null,
)

data class ClinicalAuditView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val encounterId: UUID?,
  val reviewType: String,
  val title: String,
  val criteria: String?,
  val findings: String?,
  val recommendations: String?,
  val score: Int?,
  val outcome: String,
  val reviewerId: UUID?,
  val reviewedAt: Instant?,
  val dueDate: LocalDate?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: ClinicalSafetyAudit) =
      ClinicalAuditView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.encounterId,
        e.reviewType,
        e.title,
        e.criteria,
        e.findings,
        e.recommendations,
        e.score,
        e.outcome,
        e.reviewerId,
        e.reviewedAt,
        e.dueDate,
        e.createdAt,
      )
  }
}

data class CriticalResultActionDto(
  val notifiedTo: String? = null,
  val channel: String? = null,
  val notes: String? = null,
  val level: Int? = null,
)

data class CriticalResultEscalationView(
  val id: UUID?,
  val criticalResultId: UUID,
  val patientId: UUID,
  val level: Int,
  val action: String,
  val notifiedTo: String?,
  val channel: String?,
  val notes: String?,
  val actorId: UUID?,
  val occurredAt: Instant?,
) {
  companion object {
    fun from(e: CriticalResultEscalation) =
      CriticalResultEscalationView(
        e.id,
        e.criticalResultId,
        e.patientId,
        e.level,
        e.action,
        e.notifiedTo,
        e.channel,
        e.notes,
        e.actorId,
        e.occurredAt,
      )
  }
}

data class CriticalResultWorkflowView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val labOrderId: UUID,
  val labTestRequestId: UUID,
  val testCode: String,
  val testName: String,
  val resultValue: String?,
  val criticality: String,
  val status: String,
  val escalatedLevel: Int,
  val slaMinutes: Int,
  val ackedBy: UUID?,
  val ackedAt: Instant?,
  val createdAt: Instant?,
  val escalations: List<CriticalResultEscalationView> = emptyList(),
)
