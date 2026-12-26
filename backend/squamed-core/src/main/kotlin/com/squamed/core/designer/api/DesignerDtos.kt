package com.squamed.core.designer.api

import com.squamed.core.designer.domain.DesignerFormDesign
import com.squamed.core.designer.domain.DesignerFormField
import com.squamed.core.designer.domain.DesignerPreviewRun
import com.squamed.core.designer.domain.DesignerPrintLayout
import com.squamed.core.designer.domain.DesignerPublishHistory
import com.squamed.core.designer.domain.DesignerRollbackHistory
import com.squamed.core.designer.domain.DesignerRuleDesign
import com.squamed.core.designer.domain.DesignerVersion
import com.squamed.core.designer.domain.DesignerWorkflowGraph
import java.time.Instant
import java.util.UUID

data class DesignerStatusRequest(
  val status: String? = null,
)

data class DesignerFormDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val formCode: String,
  val name: String,
  val layoutJson: String?,
  val version: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DesignerFormDesign) =
      DesignerFormDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        formCode = entity.formCode,
        name = entity.name,
        layoutJson = entity.layoutJson,
        version = entity.version,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DesignerFormRequest(
  val formCode: String? = null,
  val name: String? = null,
  val layoutJson: String? = null,
)

data class DesignerFieldDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val formId: UUID?,
  val fieldKey: String,
  val label: String,
  val fieldType: String,
  val required: Boolean,
  val position: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DesignerFormField) =
      DesignerFieldDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        formId = entity.formId,
        fieldKey = entity.fieldKey,
        label = entity.label,
        fieldType = entity.fieldType,
        required = entity.required,
        position = entity.position,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DesignerFieldRequest(
  val formId: UUID? = null,
  val fieldKey: String? = null,
  val label: String? = null,
  val fieldType: String? = null,
  val required: Boolean? = null,
  val position: Int? = null,
)

data class DesignerRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleCode: String,
  val name: String,
  val expression: String?,
  val version: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DesignerRuleDesign) =
      DesignerRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ruleCode = entity.ruleCode,
        name = entity.name,
        expression = entity.expression,
        version = entity.version,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DesignerRuleRequest(
  val ruleCode: String? = null,
  val name: String? = null,
  val expression: String? = null,
)

data class DesignerPrintDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val layoutCode: String,
  val name: String,
  val htmlTemplate: String?,
  val paperSize: String,
  val version: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DesignerPrintLayout) =
      DesignerPrintDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        layoutCode = entity.layoutCode,
        name = entity.name,
        htmlTemplate = entity.htmlTemplate,
        paperSize = entity.paperSize,
        version = entity.version,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DesignerPrintRequest(
  val layoutCode: String? = null,
  val name: String? = null,
  val htmlTemplate: String? = null,
  val paperSize: String? = null,
)

data class DesignerWorkflowDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val graphCode: String,
  val name: String,
  val nodesJson: String?,
  val edgesJson: String?,
  val version: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DesignerWorkflowGraph) =
      DesignerWorkflowDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        graphCode = entity.graphCode,
        name = entity.name,
        nodesJson = entity.nodesJson,
        edgesJson = entity.edgesJson,
        version = entity.version,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DesignerWorkflowRequest(
  val graphCode: String? = null,
  val name: String? = null,
  val nodesJson: String? = null,
  val edgesJson: String? = null,
)

data class DesignerVersionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val artifactType: String,
  val artifactCode: String,
  val version: Int,
  val status: String,
  val publishedBy: UUID?,
  val publishedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DesignerVersion) =
      DesignerVersionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        artifactType = entity.artifactType,
        artifactCode = entity.artifactCode,
        version = entity.version,
        status = entity.status,
        publishedBy = entity.publishedBy,
        publishedAt = entity.publishedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DesignerVersionRequest(
  val artifactType: String? = null,
  val artifactCode: String? = null,
  val version: Int? = null,
)

data class DesignerPreviewDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val artifactType: String,
  val artifactCode: String,
  val inputJson: String?,
  val outputJson: String?,
  val status: String,
  val ranAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DesignerPreviewRun) =
      DesignerPreviewDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        artifactType = entity.artifactType,
        artifactCode = entity.artifactCode,
        inputJson = entity.inputJson,
        outputJson = entity.outputJson,
        status = entity.status,
        ranAt = entity.ranAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DesignerPreviewRequest(
  val artifactType: String? = null,
  val artifactCode: String? = null,
  val inputJson: String? = null,
  val outputJson: String? = null,
  val status: String? = null,
)

data class DesignerPublishHistoryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val artifactType: String,
  val artifactCode: String,
  val version: Int,
  val status: String,
  val publishedBy: UUID?,
  val publishedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DesignerPublishHistory) =
      DesignerPublishHistoryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        artifactType = entity.artifactType,
        artifactCode = entity.artifactCode,
        version = entity.version,
        status = entity.status,
        publishedBy = entity.publishedBy,
        publishedAt = entity.publishedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DesignerPublishHistoryRequest(
  val artifactType: String? = null,
  val artifactCode: String? = null,
  val version: Int? = null,
  val publishedBy: UUID? = null,
  val publishedAt: Instant? = null,
)

data class DesignerRollbackDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val artifactType: String,
  val artifactCode: String,
  val fromVersion: Int,
  val toVersion: Int,
  val status: String,
  val rolledBackBy: UUID?,
  val rolledBackAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DesignerRollbackHistory) =
      DesignerRollbackDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        artifactType = entity.artifactType,
        artifactCode = entity.artifactCode,
        fromVersion = entity.fromVersion,
        toVersion = entity.toVersion,
        status = entity.status,
        rolledBackBy = entity.rolledBackBy,
        rolledBackAt = entity.rolledBackAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DesignerRollbackRequest(
  val artifactType: String? = null,
  val artifactCode: String? = null,
  val fromVersion: Int? = null,
  val toVersion: Int? = null,
  val rolledBackBy: UUID? = null,
  val rolledBackAt: Instant? = null,
)
