package com.squamed.core.deeplinks.api

import com.squamed.core.deeplinks.domain.DeepLinksDepartmentShortcut
import com.squamed.core.deeplinks.domain.DeepLinksRoute
import com.squamed.core.deeplinks.domain.DeepLinksSpecialtyPageView
import java.time.Instant
import java.util.UUID

data class DeepLinksRouteDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val routePath: String,
  val targetPath: String,
  val routeGroup: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DeepLinksRoute) =
      DeepLinksRouteDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        routePath = entity.routePath,
        targetPath = entity.targetPath,
        routeGroup = entity.routeGroup,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DeepLinksRouteRequest(
  val routePath: String? = null,
  val targetPath: String? = null,
  val routeGroup: String? = null,
  val status: String? = null,
)

data class DeepLinksStatusRequest(
  val status: String? = null,
)

data class DeepLinksSpecialtyViewDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val specialtyCode: String,
  val patientId: UUID?,
  val viewedBy: UUID?,
  val viewedAt: Instant,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DeepLinksSpecialtyPageView) =
      DeepLinksSpecialtyViewDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        specialtyCode = entity.specialtyCode,
        patientId = entity.patientId,
        viewedBy = entity.viewedBy,
        viewedAt = entity.viewedAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DeepLinksSpecialtyViewRequest(
  val specialtyCode: String? = null,
  val patientId: UUID? = null,
  val viewedBy: UUID? = null,
)

data class DeepLinksShortcutDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val shortcutCode: String,
  val label: String,
  val targetPath: String,
  val roleScope: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DeepLinksDepartmentShortcut) =
      DeepLinksShortcutDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        shortcutCode = entity.shortcutCode,
        label = entity.label,
        targetPath = entity.targetPath,
        roleScope = entity.roleScope,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DeepLinksShortcutRequest(
  val shortcutCode: String? = null,
  val label: String? = null,
  val targetPath: String? = null,
  val roleScope: String? = null,
  val status: String? = null,
)
