package com.squamed.core.rolecockpit.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "cockpit_definition", schema = "rolecockpit")
class RoleCockpitDefinition(
  hospitalId: UUID,
  @Column(name = "role_code", nullable = false, length = 60)
  var roleCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "subtitle", length = 240)
  var subtitle: String? = null,
  @Column(name = "primary_action_label", length = 120)
  var primaryActionLabel: String? = null,
  @Column(name = "primary_action_route", length = 240)
  var primaryActionRoute: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cockpit_task", schema = "rolecockpit")
class RoleCockpitTask(
  hospitalId: UUID,
  @Column(name = "cockpit_id")
  var cockpitId: UUID? = null,
  @Column(name = "task_code", nullable = false, length = 80)
  var taskCode: String,
  @Column(name = "label", nullable = false, length = 160)
  var label: String,
  @Column(name = "route_path", nullable = false, length = 240)
  var routePath: String,
  @Column(name = "icon", length = 60)
  var icon: String? = null,
  @Column(name = "position", nullable = false)
  var position: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cockpit_queue", schema = "rolecockpit")
class RoleCockpitQueue(
  hospitalId: UUID,
  @Column(name = "cockpit_id")
  var cockpitId: UUID? = null,
  @Column(name = "queue_code", nullable = false, length = 80)
  var queueCode: String,
  @Column(name = "label", nullable = false, length = 160)
  var label: String,
  @Column(name = "source_url", nullable = false, length = 240)
  var sourceUrl: String,
  @Column(name = "filter_json", columnDefinition = "text")
  var filterJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cockpit_metric", schema = "rolecockpit")
class RoleCockpitMetric(
  hospitalId: UUID,
  @Column(name = "cockpit_id")
  var cockpitId: UUID? = null,
  @Column(name = "metric_code", nullable = false, length = 80)
  var metricCode: String,
  @Column(name = "label", nullable = false, length = 160)
  var label: String,
  @Column(name = "source_url", nullable = false, length = 240)
  var sourceUrl: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cockpit_preference", schema = "rolecockpit")
class RoleCockpitPreference(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "cockpit_id")
  var cockpitId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "role_shortcut", schema = "rolecockpit")
class RoleCockpitShortcut(
  hospitalId: UUID,
  @Column(name = "role_code", nullable = false, length = 60)
  var roleCode: String,
  @Column(name = "shortcut_code", nullable = false, length = 80)
  var shortcutCode: String,
  @Column(name = "label", nullable = false, length = 160)
  var label: String,
  @Column(name = "route_path", nullable = false, length = 240)
  var routePath: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
