package com.squamed.core.deeplinks.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "deep_link_route", schema = "deeplinks")
class DeepLinksRoute(
  hospitalId: UUID,
  @Column(name = "route_path", nullable = false, length = 300)
  var routePath: String,
  @Column(name = "target_path", nullable = false, length = 300)
  var targetPath: String,
  @Column(name = "route_group", nullable = false, length = 20)
  var routeGroup: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "specialty_page_view", schema = "deeplinks")
class DeepLinksSpecialtyPageView(
  hospitalId: UUID,
  @Column(name = "specialty_code", nullable = false, length = 80)
  var specialtyCode: String,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "viewed_by")
  var viewedBy: UUID? = null,
  @Column(name = "viewed_at", nullable = false)
  var viewedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "VIEWED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "department_shortcut", schema = "deeplinks")
class DeepLinksDepartmentShortcut(
  hospitalId: UUID,
  @Column(name = "shortcut_code", nullable = false, length = 80)
  var shortcutCode: String,
  @Column(name = "label", nullable = false, length = 160)
  var label: String,
  @Column(name = "target_path", nullable = false, length = 300)
  var targetPath: String,
  @Column(name = "role_scope", length = 80)
  var roleScope: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
