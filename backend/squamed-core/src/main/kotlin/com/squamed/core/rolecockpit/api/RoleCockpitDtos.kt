package com.squamed.core.rolecockpit.api

import com.squamed.core.rolecockpit.domain.RoleCockpitDefinition
import com.squamed.core.rolecockpit.domain.RoleCockpitMetric
import com.squamed.core.rolecockpit.domain.RoleCockpitPreference
import com.squamed.core.rolecockpit.domain.RoleCockpitQueue
import com.squamed.core.rolecockpit.domain.RoleCockpitShortcut
import com.squamed.core.rolecockpit.domain.RoleCockpitTask
import java.time.Instant
import java.util.UUID

data class CockpitDefinitionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val roleCode: String,
  val name: String,
  val subtitle: String?,
  val primaryActionLabel: String?,
  val primaryActionRoute: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RoleCockpitDefinition) =
      CockpitDefinitionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        roleCode = entity.roleCode,
        name = entity.name,
        subtitle = entity.subtitle,
        primaryActionLabel = entity.primaryActionLabel,
        primaryActionRoute = entity.primaryActionRoute,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CockpitDefinitionRequest(
  val roleCode: String? = null,
  val name: String? = null,
  val subtitle: String? = null,
  val primaryActionLabel: String? = null,
  val primaryActionRoute: String? = null,
)

data class CockpitTaskDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val cockpitId: UUID?,
  val taskCode: String,
  val label: String,
  val routePath: String,
  val icon: String?,
  val position: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RoleCockpitTask) =
      CockpitTaskDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        cockpitId = entity.cockpitId,
        taskCode = entity.taskCode,
        label = entity.label,
        routePath = entity.routePath,
        icon = entity.icon,
        position = entity.position,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CockpitTaskRequest(
  val cockpitId: UUID? = null,
  val taskCode: String? = null,
  val label: String? = null,
  val routePath: String? = null,
  val icon: String? = null,
  val position: Int? = null,
)

data class CockpitQueueDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val cockpitId: UUID?,
  val queueCode: String,
  val label: String,
  val sourceUrl: String,
  val filterJson: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RoleCockpitQueue) =
      CockpitQueueDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        cockpitId = entity.cockpitId,
        queueCode = entity.queueCode,
        label = entity.label,
        sourceUrl = entity.sourceUrl,
        filterJson = entity.filterJson,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CockpitQueueRequest(
  val cockpitId: UUID? = null,
  val queueCode: String? = null,
  val label: String? = null,
  val sourceUrl: String? = null,
  val filterJson: String? = null,
)

data class CockpitMetricDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val cockpitId: UUID?,
  val metricCode: String,
  val label: String,
  val sourceUrl: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RoleCockpitMetric) =
      CockpitMetricDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        cockpitId = entity.cockpitId,
        metricCode = entity.metricCode,
        label = entity.label,
        sourceUrl = entity.sourceUrl,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CockpitMetricRequest(
  val cockpitId: UUID? = null,
  val metricCode: String? = null,
  val label: String? = null,
  val sourceUrl: String? = null,
)

data class CockpitPreferenceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val cockpitId: UUID?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RoleCockpitPreference) =
      CockpitPreferenceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        cockpitId = entity.cockpitId,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CockpitPreferenceRequest(
  val userId: UUID? = null,
  val cockpitId: UUID? = null,
)

data class RoleShortcutDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val roleCode: String,
  val shortcutCode: String,
  val label: String,
  val routePath: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RoleCockpitShortcut) =
      RoleShortcutDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        roleCode = entity.roleCode,
        shortcutCode = entity.shortcutCode,
        label = entity.label,
        routePath = entity.routePath,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RoleShortcutRequest(
  val roleCode: String? = null,
  val shortcutCode: String? = null,
  val label: String? = null,
  val routePath: String? = null,
)

data class CockpitStatusRequest(
  val status: String? = null,
)
