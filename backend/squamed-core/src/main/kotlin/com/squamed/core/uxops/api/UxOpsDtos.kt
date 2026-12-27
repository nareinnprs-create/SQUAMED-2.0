package com.squamed.core.uxops.api

import com.squamed.core.uxops.domain.UxOpsFavoriteModule
import com.squamed.core.uxops.domain.UxOpsNavGroup
import com.squamed.core.uxops.domain.UxOpsNavGroupItem
import com.squamed.core.uxops.domain.UxOpsRecentModule
import com.squamed.core.uxops.domain.UxOpsRoleHomeConfig
import com.squamed.core.uxops.domain.UxOpsRoleHomeWidget
import com.squamed.core.uxops.domain.UxOpsUserUiPreference
import java.time.Instant
import java.util.UUID

data class UxOpsStatusRequest(
  val status: String? = null,
)

data class UxOpsNavGroupDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val groupCode: String,
  val label: String,
  val position: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: UxOpsNavGroup) =
      UxOpsNavGroupDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        groupCode = entity.groupCode,
        label = entity.label,
        position = entity.position,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class UxOpsNavGroupRequest(
  val groupCode: String? = null,
  val label: String? = null,
  val position: Int? = null,
  val status: String? = null,
)

data class UxOpsNavItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val groupId: UUID?,
  val moduleId: String,
  val label: String,
  val href: String,
  val position: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: UxOpsNavGroupItem) =
      UxOpsNavItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        groupId = entity.groupId,
        moduleId = entity.moduleId,
        label = entity.label,
        href = entity.href,
        position = entity.position,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class UxOpsNavItemRequest(
  val groupId: UUID? = null,
  val moduleId: String? = null,
  val label: String? = null,
  val href: String? = null,
  val position: Int? = null,
  val status: String? = null,
)

data class UxOpsRoleHomeDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val roleCode: String,
  val title: String,
  val subtitle: String?,
  val primaryAction: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: UxOpsRoleHomeConfig) =
      UxOpsRoleHomeDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        roleCode = entity.roleCode,
        title = entity.title,
        subtitle = entity.subtitle,
        primaryAction = entity.primaryAction,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class UxOpsRoleHomeRequest(
  val roleCode: String? = null,
  val title: String? = null,
  val subtitle: String? = null,
  val primaryAction: String? = null,
  val status: String? = null,
)

data class UxOpsWidgetDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val homeId: UUID?,
  val widgetCode: String,
  val label: String,
  val routePath: String?,
  val position: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: UxOpsRoleHomeWidget) =
      UxOpsWidgetDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        homeId = entity.homeId,
        widgetCode = entity.widgetCode,
        label = entity.label,
        routePath = entity.routePath,
        position = entity.position,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class UxOpsWidgetRequest(
  val homeId: UUID? = null,
  val widgetCode: String? = null,
  val label: String? = null,
  val routePath: String? = null,
  val position: Int? = null,
  val status: String? = null,
)

data class UxOpsPreferenceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val localeCode: String,
  val theme: String,
  val density: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: UxOpsUserUiPreference) =
      UxOpsPreferenceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        localeCode = entity.localeCode,
        theme = entity.theme,
        density = entity.density,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class UxOpsPreferenceRequest(
  val userId: UUID? = null,
  val localeCode: String? = null,
  val theme: String? = null,
  val density: String? = null,
  val status: String? = null,
)

data class UxOpsRecentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val moduleId: String,
  val href: String,
  val lastUsedAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: UxOpsRecentModule) =
      UxOpsRecentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        moduleId = entity.moduleId,
        href = entity.href,
        lastUsedAt = entity.lastUsedAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class UxOpsRecentRequest(
  val userId: UUID? = null,
  val moduleId: String? = null,
  val href: String? = null,
  val lastUsedAt: Instant? = null,
)

data class UxOpsFavoriteDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val moduleId: String,
  val href: String,
  val position: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: UxOpsFavoriteModule) =
      UxOpsFavoriteDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        moduleId = entity.moduleId,
        href = entity.href,
        position = entity.position,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class UxOpsFavoriteRequest(
  val userId: UUID? = null,
  val moduleId: String? = null,
  val href: String? = null,
  val position: Int? = null,
  val status: String? = null,
)
