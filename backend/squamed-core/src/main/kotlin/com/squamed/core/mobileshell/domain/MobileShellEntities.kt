package com.squamed.core.mobileshell.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "app_shell_config", schema = "mobileshell")
class MobileShellAppConfig(
  hospitalId: UUID,
  @Column(name = "app_name", nullable = false, length = 160)
  var appName: String,
  @Column(name = "audience", nullable = false, length = 20)
  var audience: String,
  @Column(name = "theme_color", length = 20)
  var themeColor: String? = null,
  @Column(name = "offline_enabled", nullable = false)
  var offlineEnabled: Boolean = true,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mobile_nav_item", schema = "mobileshell")
class MobileShellNavItem(
  hospitalId: UUID,
  @Column(name = "shell_id")
  var shellId: UUID? = null,
  @Column(name = "label", nullable = false, length = 120)
  var label: String,
  @Column(name = "route_path", nullable = false, length = 240)
  var routePath: String,
  @Column(name = "icon", length = 80)
  var icon: String? = null,
  @Column(name = "position", nullable = false)
  var position: Int = 0,
  @Column(name = "role_scope", length = 80)
  var roleScope: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "offline_cache_manifest", schema = "mobileshell")
class MobileShellOfflineCacheManifest(
  hospitalId: UUID,
  @Column(name = "shell_id")
  var shellId: UUID? = null,
  @Column(name = "resource_path", nullable = false, length = 240)
  var resourcePath: String,
  @Column(name = "cache_strategy", nullable = false, length = 20)
  var cacheStrategy: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "install_prompt", schema = "mobileshell")
class MobileShellInstallPrompt(
  hospitalId: UUID,
  @Column(name = "platform", nullable = false, length = 20)
  var platform: String,
  @Column(name = "prompt_text", length = 400)
  var promptText: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "push_registration", schema = "mobileshell")
class MobileShellPushRegistration(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "platform", nullable = false, length = 20)
  var platform: String,
  @Column(name = "endpoint_ref", length = 240)
  var endpointRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REGISTERED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mobile_theme", schema = "mobileshell")
class MobileShellTheme(
  hospitalId: UUID,
  @Column(name = "theme_code", nullable = false, length = 60)
  var themeCode: String,
  @Column(name = "primary_color", nullable = false, length = 20)
  var primaryColor: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
