package com.squamed.core.setupwizard.api

import com.squamed.core.setupwizard.domain.SetupWizardChecklistItem
import com.squamed.core.setupwizard.domain.SetupWizardGoLiveReadiness
import com.squamed.core.setupwizard.domain.SetupWizardPrintTask
import com.squamed.core.setupwizard.domain.SetupWizardProject
import com.squamed.core.setupwizard.domain.SetupWizardRoleTask
import com.squamed.core.setupwizard.domain.SetupWizardStep
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class SetupWizardProjectDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val projectCode: String,
  val name: String,
  val status: String,
  val currentStep: Int,
  val startedBy: UUID?,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SetupWizardProject) =
      SetupWizardProjectDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        projectCode = entity.projectCode,
        name = entity.name,
        status = entity.status,
        currentStep = entity.currentStep,
        startedBy = entity.startedBy,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SetupWizardProjectRequest(
  val projectCode: String? = null,
  val name: String? = null,
  val startedBy: UUID? = null,
)

data class SetupWizardProjectStatusRequest(
  val status: String? = null,
  val currentStep: Int? = null,
)

data class SetupWizardStepDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val projectId: UUID?,
  val stepOrder: Int,
  val stepCode: String,
  val title: String,
  val routePath: String?,
  val mandatory: Boolean,
  val status: String,
  val completedBy: UUID?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SetupWizardStep) =
      SetupWizardStepDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        projectId = entity.projectId,
        stepOrder = entity.stepOrder,
        stepCode = entity.stepCode,
        title = entity.title,
        routePath = entity.routePath,
        mandatory = entity.mandatory,
        status = entity.status,
        completedBy = entity.completedBy,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SetupWizardStepRequest(
  val projectId: UUID? = null,
  val stepOrder: Int? = null,
  val stepCode: String? = null,
  val title: String? = null,
  val routePath: String? = null,
  val mandatory: Boolean? = null,
)

data class SetupWizardStepStatusRequest(
  val status: String? = null,
  val completedBy: UUID? = null,
)

data class SetupWizardChecklistItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val projectId: UUID?,
  val category: String,
  val itemName: String,
  val status: String,
  val evidenceRef: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SetupWizardChecklistItem) =
      SetupWizardChecklistItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        projectId = entity.projectId,
        category = entity.category,
        itemName = entity.itemName,
        status = entity.status,
        evidenceRef = entity.evidenceRef,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SetupWizardChecklistItemRequest(
  val projectId: UUID? = null,
  val category: String? = null,
  val itemName: String? = null,
  val evidenceRef: String? = null,
)

data class SetupWizardChecklistStatusRequest(
  val status: String? = null,
  val evidenceRef: String? = null,
)

data class SetupWizardRoleTaskDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val projectId: UUID?,
  val roleCode: String,
  val taskName: String,
  val status: String,
  val assignedTo: UUID?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SetupWizardRoleTask) =
      SetupWizardRoleTaskDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        projectId = entity.projectId,
        roleCode = entity.roleCode,
        taskName = entity.taskName,
        status = entity.status,
        assignedTo = entity.assignedTo,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SetupWizardRoleTaskRequest(
  val projectId: UUID? = null,
  val roleCode: String? = null,
  val taskName: String? = null,
  val assignedTo: UUID? = null,
)

data class SetupWizardRoleTaskStatusRequest(
  val status: String? = null,
  val assignedTo: UUID? = null,
)

data class SetupWizardPrintTaskDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val projectId: UUID?,
  val templateCode: String,
  val status: String,
  val configuredBy: UUID?,
  val configuredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SetupWizardPrintTask) =
      SetupWizardPrintTaskDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        projectId = entity.projectId,
        templateCode = entity.templateCode,
        status = entity.status,
        configuredBy = entity.configuredBy,
        configuredAt = entity.configuredAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SetupWizardPrintTaskRequest(
  val projectId: UUID? = null,
  val templateCode: String? = null,
)

data class SetupWizardPrintTaskStatusRequest(
  val status: String? = null,
  val configuredBy: UUID? = null,
)

data class SetupWizardReadinessDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val projectId: UUID?,
  val readinessPct: BigDecimal,
  val blockersJson: String?,
  val status: String,
  val assessedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SetupWizardGoLiveReadiness) =
      SetupWizardReadinessDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        projectId = entity.projectId,
        readinessPct = entity.readinessPct,
        blockersJson = entity.blockersJson,
        status = entity.status,
        assessedAt = entity.assessedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SetupWizardReadinessRequest(
  val projectId: UUID? = null,
  val readinessPct: BigDecimal? = null,
  val blockersJson: String? = null,
)

data class SetupWizardReadinessStatusRequest(
  val status: String? = null,
  val readinessPct: BigDecimal? = null,
  val blockersJson: String? = null,
)
