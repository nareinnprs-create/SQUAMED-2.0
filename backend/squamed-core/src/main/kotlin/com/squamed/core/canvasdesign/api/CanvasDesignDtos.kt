package com.squamed.core.canvasdesign.api

import com.squamed.core.canvasdesign.domain.CanvasDesignEdge
import com.squamed.core.canvasdesign.domain.CanvasDesignNode
import com.squamed.core.canvasdesign.domain.CanvasDesignProject
import com.squamed.core.canvasdesign.domain.CanvasDesignPublish
import com.squamed.core.canvasdesign.domain.CanvasDesignSnapshot
import com.squamed.core.canvasdesign.domain.CanvasDesignValidation
import java.time.Instant
import java.util.UUID

data class CanvasDesignProjectDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val projectCode: String,
  val name: String,
  val artifactType: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: CanvasDesignProject) =
      CanvasDesignProjectDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        projectCode = entity.projectCode,
        name = entity.name,
        artifactType = entity.artifactType,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CanvasDesignProjectRequest(
  val projectCode: String? = null,
  val name: String? = null,
  val artifactType: String? = null,
  val status: String? = null,
)

data class CanvasDesignProjectStatusRequest(
  val status: String? = null,
)

data class CanvasDesignNodeDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val projectId: UUID?,
  val nodeKey: String,
  val nodeType: String,
  val label: String,
  val configJson: String?,
  val x: Int,
  val y: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: CanvasDesignNode) =
      CanvasDesignNodeDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        projectId = entity.projectId,
        nodeKey = entity.nodeKey,
        nodeType = entity.nodeType,
        label = entity.label,
        configJson = entity.configJson,
        x = entity.x,
        y = entity.y,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CanvasDesignNodeRequest(
  val projectId: UUID? = null,
  val nodeKey: String? = null,
  val nodeType: String? = null,
  val label: String? = null,
  val configJson: String? = null,
  val x: Int? = null,
  val y: Int? = null,
  val status: String? = null,
)

data class CanvasDesignNodeStatusRequest(
  val status: String? = null,
)

data class CanvasDesignEdgeDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val projectId: UUID?,
  val sourceKey: String,
  val targetKey: String,
  val conditionJson: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: CanvasDesignEdge) =
      CanvasDesignEdgeDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        projectId = entity.projectId,
        sourceKey = entity.sourceKey,
        targetKey = entity.targetKey,
        conditionJson = entity.conditionJson,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CanvasDesignEdgeRequest(
  val projectId: UUID? = null,
  val sourceKey: String? = null,
  val targetKey: String? = null,
  val conditionJson: String? = null,
  val status: String? = null,
)

data class CanvasDesignEdgeStatusRequest(
  val status: String? = null,
)

data class CanvasDesignValidationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val projectId: UUID?,
  val result: String,
  val errorsJson: String?,
  val status: String,
  val ranAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: CanvasDesignValidation) =
      CanvasDesignValidationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        projectId = entity.projectId,
        result = entity.result,
        errorsJson = entity.errorsJson,
        status = entity.status,
        ranAt = entity.ranAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CanvasDesignValidationRequest(
  val projectId: UUID? = null,
  val result: String? = null,
  val errorsJson: String? = null,
)

data class CanvasDesignSnapshotDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val projectId: UUID?,
  val snapshotJson: String?,
  val version: Int,
  val status: String,
  val createdBy: UUID?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: CanvasDesignSnapshot) =
      CanvasDesignSnapshotDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        projectId = entity.projectId,
        snapshotJson = entity.snapshotJson,
        version = entity.version,
        status = entity.status,
        createdBy = entity.createdBy,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CanvasDesignSnapshotRequest(
  val projectId: UUID? = null,
  val snapshotJson: String? = null,
  val version: Int? = null,
  val status: String? = null,
)

data class CanvasDesignPublishDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val projectId: UUID?,
  val version: Int,
  val status: String,
  val publishedBy: UUID?,
  val publishedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: CanvasDesignPublish) =
      CanvasDesignPublishDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        projectId = entity.projectId,
        version = entity.version,
        status = entity.status,
        publishedBy = entity.publishedBy,
        publishedAt = entity.publishedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CanvasDesignPublishRequest(
  val projectId: UUID? = null,
  val version: Int? = null,
  val status: String? = null,
  val publishedBy: UUID? = null,
  val publishedAt: Instant? = null,
)
