package com.squamed.core.mobileshell.api

import com.squamed.core.mobileshell.domain.MobileShellAppConfig
import com.squamed.core.mobileshell.domain.MobileShellInstallPrompt
import com.squamed.core.mobileshell.domain.MobileShellNavItem
import com.squamed.core.mobileshell.domain.MobileShellOfflineCacheManifest
import com.squamed.core.mobileshell.domain.MobileShellPushRegistration
import com.squamed.core.mobileshell.domain.MobileShellTheme
import java.time.Instant
import java.util.UUID

data class MobileShellStatusRequest(
  val status: String? = null,
)

data class MobileShellConfigDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val appName: String,
  val audience: String,
  val themeColor: String?,
  val offlineEnabled: Boolean,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileShellAppConfig) =
      MobileShellConfigDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        appName = entity.appName,
        audience = entity.audience,
        themeColor = entity.themeColor,
        offlineEnabled = entity.offlineEnabled,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileShellConfigRequest(
  val appName: String? = null,
  val audience: String? = null,
  val themeColor: String? = null,
  val offlineEnabled: Boolean? = null,
  val status: String? = null,
)

data class MobileShellNavItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val shellId: UUID?,
  val label: String,
  val routePath: String,
  val icon: String?,
  val position: Int,
  val roleScope: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileShellNavItem) =
      MobileShellNavItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        shellId = entity.shellId,
        label = entity.label,
        routePath = entity.routePath,
        icon = entity.icon,
        position = entity.position,
        roleScope = entity.roleScope,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileShellNavItemRequest(
  val shellId: UUID? = null,
  val label: String? = null,
  val routePath: String? = null,
  val icon: String? = null,
  val position: Int? = null,
  val roleScope: String? = null,
  val status: String? = null,
)

data class MobileShellCacheManifestDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val shellId: UUID?,
  val resourcePath: String,
  val cacheStrategy: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileShellOfflineCacheManifest) =
      MobileShellCacheManifestDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        shellId = entity.shellId,
        resourcePath = entity.resourcePath,
        cacheStrategy = entity.cacheStrategy,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileShellCacheManifestRequest(
  val shellId: UUID? = null,
  val resourcePath: String? = null,
  val cacheStrategy: String? = null,
  val status: String? = null,
)

data class MobileShellInstallPromptDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val platform: String,
  val promptText: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileShellInstallPrompt) =
      MobileShellInstallPromptDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        platform = entity.platform,
        promptText = entity.promptText,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileShellInstallPromptRequest(
  val platform: String? = null,
  val promptText: String? = null,
  val status: String? = null,
)

data class MobileShellPushRegistrationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val platform: String,
  val endpointRef: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileShellPushRegistration) =
      MobileShellPushRegistrationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        platform = entity.platform,
        endpointRef = entity.endpointRef,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileShellPushRegistrationRequest(
  val userId: UUID? = null,
  val platform: String? = null,
  val endpointRef: String? = null,
  val status: String? = null,
)

data class MobileShellThemeDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val themeCode: String,
  val primaryColor: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileShellTheme) =
      MobileShellThemeDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        themeCode = entity.themeCode,
        primaryColor = entity.primaryColor,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileShellThemeRequest(
  val themeCode: String? = null,
  val primaryColor: String? = null,
  val status: String? = null,
)
