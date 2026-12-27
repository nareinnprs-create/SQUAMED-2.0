package com.squamed.core.setupwizard.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "setup_project", schema = "setupwizard")
class SetupWizardProject(
  hospitalId: UUID,
  @Column(name = "project_code", nullable = false, length = 60)
  var projectCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "current_step", nullable = false)
  var currentStep: Int = 1,
  @Column(name = "started_by")
  var startedBy: UUID? = null,
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "setup_step", schema = "setupwizard")
class SetupWizardStep(
  hospitalId: UUID,
  @Column(name = "project_id")
  var projectId: UUID? = null,
  @Column(name = "step_order", nullable = false)
  var stepOrder: Int,
  @Column(name = "step_code", nullable = false, length = 60)
  var stepCode: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "route_path", length = 240)
  var routePath: String? = null,
  @Column(name = "mandatory", nullable = false)
  var mandatory: Boolean = true,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "completed_by")
  var completedBy: UUID? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "setup_checklist_item", schema = "setupwizard")
class SetupWizardChecklistItem(
  hospitalId: UUID,
  @Column(name = "project_id")
  var projectId: UUID? = null,
  @Column(name = "category", nullable = false, length = 20)
  var category: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "evidence_ref", length = 240)
  var evidenceRef: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "role_setup_task", schema = "setupwizard")
class SetupWizardRoleTask(
  hospitalId: UUID,
  @Column(name = "project_id")
  var projectId: UUID? = null,
  @Column(name = "role_code", nullable = false, length = 60)
  var roleCode: String,
  @Column(name = "task_name", nullable = false, length = 200)
  var taskName: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "print_setup_task", schema = "setupwizard")
class SetupWizardPrintTask(
  hospitalId: UUID,
  @Column(name = "project_id")
  var projectId: UUID? = null,
  @Column(name = "template_code", nullable = false, length = 80)
  var templateCode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "configured_by")
  var configuredBy: UUID? = null,
  @Column(name = "configured_at")
  var configuredAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "golive_readiness", schema = "setupwizard")
class SetupWizardGoLiveReadiness(
  hospitalId: UUID,
  @Column(name = "project_id")
  var projectId: UUID? = null,
  @Column(name = "readiness_pct", nullable = false, precision = 5, scale = 2)
  var readinessPct: BigDecimal = BigDecimal.ZERO,
  @Column(name = "blockers_json", columnDefinition = "text")
  var blockersJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "NOT_READY",
  @Column(name = "assessed_at", nullable = false)
  var assessedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
