package com.squamed.core.uxops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "nav_group", schema = "uxops")
class UxOpsNavGroup(
  hospitalId: UUID,
  @Column(name = "group_code", nullable = false, length = 60)
  var groupCode: String,
  @Column(name = "label", nullable = false, length = 160)
  var label: String,
  @Column(name = "position", nullable = false)
  var position: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "nav_group_item", schema = "uxops")
class UxOpsNavGroupItem(
  hospitalId: UUID,
  @Column(name = "group_id")
  var groupId: UUID? = null,
  @Column(name = "module_id", nullable = false, length = 80)
  var moduleId: String,
  @Column(name = "label", nullable = false, length = 160)
  var label: String,
  @Column(name = "href", nullable = false, length = 240)
  var href: String,
  @Column(name = "position", nullable = false)
  var position: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "role_home_config", schema = "uxops")
class UxOpsRoleHomeConfig(
  hospitalId: UUID,
  @Column(name = "role_code", nullable = false, length = 60)
  var roleCode: String,
  @Column(name = "title", nullable = false, length = 160)
  var title: String,
  @Column(name = "subtitle", length = 240)
  var subtitle: String? = null,
  @Column(name = "primary_action", length = 160)
  var primaryAction: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "role_home_widget", schema = "uxops")
class UxOpsRoleHomeWidget(
  hospitalId: UUID,
  @Column(name = "home_id")
  var homeId: UUID? = null,
  @Column(name = "widget_code", nullable = false, length = 80)
  var widgetCode: String,
  @Column(name = "label", nullable = false, length = 160)
  var label: String,
  @Column(name = "route_path", length = 240)
  var routePath: String? = null,
  @Column(name = "position", nullable = false)
  var position: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "user_ui_preference", schema = "uxops")
class UxOpsUserUiPreference(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "locale_code", nullable = false, length = 12)
  var localeCode: String = "en",
  @Column(name = "theme", nullable = false, length = 20)
  var theme: String = "light",
  @Column(name = "density", nullable = false, length = 20)
  var density: String = "comfortable",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "recent_module", schema = "uxops")
class UxOpsRecentModule(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "module_id", nullable = false, length = 80)
  var moduleId: String,
  @Column(name = "href", nullable = false, length = 240)
  var href: String,
  @Column(name = "last_used_at", nullable = false)
  var lastUsedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "favorite_module", schema = "uxops")
class UxOpsFavoriteModule(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "module_id", nullable = false, length = 80)
  var moduleId: String,
  @Column(name = "href", nullable = false, length = 240)
  var href: String,
  @Column(name = "position", nullable = false)
  var position: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
