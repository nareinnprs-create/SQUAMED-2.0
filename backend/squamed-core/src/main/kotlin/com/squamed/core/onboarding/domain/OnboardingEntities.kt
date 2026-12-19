package com.squamed.core.onboarding.domain

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "import_job", schema = "onboarding")
class OnboardingImportJob(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "entity_type", nullable = false, length = 30) var entityType: String,
  @Column(name = "source_name", length = 160) var sourceName: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "VALIDATED",
  @Column(name = "total_rows", nullable = false) var totalRows: Int = 0,
  @Column(name = "valid_rows", nullable = false) var validRows: Int = 0,
  @Column(name = "error_rows", nullable = false) var errorRows: Int = 0,
  @Column(name = "imported_rows", nullable = false) var importedRows: Int = 0,
  @Column(name = "imported_at") var importedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "import_row", schema = "onboarding")
class OnboardingImportRow(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "job_id", nullable = false) var jobId: UUID,
  @Column(name = "row_no", nullable = false) var rowNo: Int,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "payload", columnDefinition = "jsonb", nullable = false)
  var payload: JsonNode,
  @Column(name = "status", nullable = false, length = 20) var status: String = "VALID",
  @Column(name = "error_message", length = 400) var errorMessage: String? = null,
  @Column(name = "target_id") var targetId: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "wizard_state", schema = "onboarding")
class OnboardingWizardState(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "current_step", nullable = false, length = 60) var currentStep: String = "imports",
  @Column(name = "completed_steps", nullable = false, columnDefinition = "text") var completedSteps: String = "",
  @Column(name = "go_live_date") var goLiveDate: LocalDate? = null,
  @Column(name = "owner", length = 160) var owner: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "IN_PROGRESS",
  @Column(name = "notes", columnDefinition = "text") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "training_checklist", schema = "onboarding")
class OnboardingTrainingItem(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "role_name", nullable = false, length = 80) var roleName: String,
  @Column(name = "title", nullable = false, length = 200) var title: String,
  @Column(name = "description", length = 600) var description: String? = null,
  @Column(name = "required", nullable = false) var required: Boolean = true,
  @Column(name = "status", nullable = false, length = 20) var status: String = "PENDING",
  @Column(name = "completed_by") var completedBy: UUID? = null,
  @Column(name = "completed_at") var completedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "cutover_checklist", schema = "onboarding")
class OnboardingCutoverItem(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "phase", nullable = false, length = 40) var phase: String,
  @Column(name = "title", nullable = false, length = 200) var title: String,
  @Column(name = "owner", length = 160) var owner: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "PENDING",
  @Column(name = "sort_order", nullable = false) var sortOrder: Int = 0,
  @Column(name = "due_at") var dueAt: Instant? = null,
  @Column(name = "completed_at") var completedAt: Instant? = null,
  @Column(name = "notes", length = 600) var notes: String? = null,
) : BaseEntity()
