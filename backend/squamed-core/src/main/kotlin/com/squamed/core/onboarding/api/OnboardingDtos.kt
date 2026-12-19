package com.squamed.core.onboarding.api

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.onboarding.domain.OnboardingCutoverItem
import com.squamed.core.onboarding.domain.OnboardingImportJob
import com.squamed.core.onboarding.domain.OnboardingImportRow
import com.squamed.core.onboarding.domain.OnboardingTrainingItem
import com.squamed.core.onboarding.domain.OnboardingWizardState
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class ImportJobRequest(
  val entityType: String? = null,
  val sourceName: String? = null,
  val rows: List<Map<String, Any?>> = emptyList(),
)

data class ImportJobView(
  val id: UUID?,
  val hospitalId: UUID,
  val entityType: String,
  val sourceName: String?,
  val status: String,
  val totalRows: Int,
  val validRows: Int,
  val errorRows: Int,
  val importedRows: Int,
  val importedAt: Instant?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: OnboardingImportJob) =
      ImportJobView(
        id = e.id,
        hospitalId = e.hospitalId,
        entityType = e.entityType,
        sourceName = e.sourceName,
        status = e.status,
        totalRows = e.totalRows,
        validRows = e.validRows,
        errorRows = e.errorRows,
        importedRows = e.importedRows,
        importedAt = e.importedAt,
        createdAt = e.createdAt,
      )
  }
}

data class ImportRowView(
  val id: UUID?,
  val rowNo: Int,
  val payload: JsonNode,
  val status: String,
  val errorMessage: String?,
  val targetId: UUID?,
) {
  companion object {
    fun from(e: OnboardingImportRow) =
      ImportRowView(
        id = e.id,
        rowNo = e.rowNo,
        payload = e.payload,
        status = e.status,
        errorMessage = e.errorMessage,
        targetId = e.targetId,
      )
  }
}

data class ImportJobDetailView(
  val job: ImportJobView,
  val rows: List<ImportRowView>,
)

data class ReconciliationReport(
  val jobId: UUID?,
  val entityType: String,
  val status: String,
  val totalRows: Int,
  val validRows: Int,
  val errorRows: Int,
  val importedRows: Int,
  val targetTable: String,
  val targetCountForHospital: Long,
  val errors: List<ImportRowView>,
  val generatedAt: Instant,
)

data class ImportTemplateView(
  val entityType: String,
  val columns: List<String>,
  val sampleCsv: String,
  val notes: String,
)

data class WizardStateView(
  val hospitalId: UUID,
  val currentStep: String,
  val completedSteps: List<String>,
  val goLiveDate: LocalDate?,
  val owner: String?,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: OnboardingWizardState) =
      WizardStateView(
        hospitalId = e.hospitalId,
        currentStep = e.currentStep,
        completedSteps =
          e.completedSteps
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() },
        goLiveDate = e.goLiveDate,
        owner = e.owner,
        status = e.status,
        notes = e.notes,
      )
  }
}

data class WizardUpdateRequest(
  val currentStep: String? = null,
  val completedSteps: List<String>? = null,
  val goLiveDate: LocalDate? = null,
  val owner: String? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class TrainingItemCreateDto(
  val roleName: String? = null,
  val title: String? = null,
  val description: String? = null,
  val required: Boolean? = null,
  val status: String? = null,
)

data class TrainingItemUpdateDto(
  val status: String? = null,
)

data class TrainingItemView(
  val id: UUID?,
  val hospitalId: UUID,
  val roleName: String,
  val title: String,
  val description: String?,
  val required: Boolean,
  val status: String,
  val completedBy: UUID?,
  val completedAt: Instant?,
) {
  companion object {
    fun from(e: OnboardingTrainingItem) =
      TrainingItemView(
        id = e.id,
        hospitalId = e.hospitalId,
        roleName = e.roleName,
        title = e.title,
        description = e.description,
        required = e.required,
        status = e.status,
        completedBy = e.completedBy,
        completedAt = e.completedAt,
      )
  }
}

data class CutoverItemCreateDto(
  val phase: String? = null,
  val title: String? = null,
  val owner: String? = null,
  val status: String? = null,
  val sortOrder: Int? = null,
  val dueAt: Instant? = null,
  val notes: String? = null,
)

data class CutoverItemUpdateDto(
  val status: String? = null,
  val owner: String? = null,
  val dueAt: Instant? = null,
  val notes: String? = null,
)

data class CutoverItemView(
  val id: UUID?,
  val hospitalId: UUID,
  val phase: String,
  val title: String,
  val owner: String?,
  val status: String,
  val sortOrder: Int,
  val dueAt: Instant?,
  val completedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: OnboardingCutoverItem) =
      CutoverItemView(
        id = e.id,
        hospitalId = e.hospitalId,
        phase = e.phase,
        title = e.title,
        owner = e.owner,
        status = e.status,
        sortOrder = e.sortOrder,
        dueAt = e.dueAt,
        completedAt = e.completedAt,
        notes = e.notes,
      )
  }
}

data class ReadinessSummary(
  val hospitalId: UUID,
  val wizard: WizardStateView,
  val trainingTotal: Int,
  val trainingDone: Int,
  val requiredTrainingOpen: Int,
  val cutoverTotal: Int,
  val cutoverDone: Int,
  val blockedCutover: Int,
  val importJobs: List<ImportJobView>,
  val readyForGoLive: Boolean,
)
