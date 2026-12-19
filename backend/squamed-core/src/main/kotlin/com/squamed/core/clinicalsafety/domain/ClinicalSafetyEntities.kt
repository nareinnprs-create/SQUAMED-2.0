package com.squamed.core.clinicalsafety.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "problem_list", schema = "clinical")
class ProblemListEntry(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "code", length = 50) var code: String? = null,
  @Column(name = "system", nullable = false, length = 20) var system: String = "ICD-10",
  @Column(name = "description", nullable = false, length = 400) var description: String,
  @Column(name = "onset_date") var onsetDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "active",
  @Column(name = "priority", nullable = false, length = 20) var priority: String = "primary",
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "resolved_at") var resolvedAt: Instant? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "patient_history_entry", schema = "clinical")
class PatientHistoryEntry(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "history_type", nullable = false, length = 20) var historyType: String,
  @Column(name = "category", length = 100) var category: String? = null,
  @Column(name = "description", nullable = false, length = 800) var description: String,
  @Column(name = "onset_date") var onsetDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "active",
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "order_set_template", schema = "clinical")
class OrderSetTemplate(
  @Column(name = "hospital_id") var hospitalId: UUID? = null,
  @Column(name = "code", nullable = false, length = 60) var code: String,
  @Column(name = "name", nullable = false, length = 200) var name: String,
  @Column(name = "description", length = 800) var description: String? = null,
  @Column(name = "category", length = 80) var category: String? = null,
  @Column(name = "is_active", nullable = false) var isActive: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "order_set_item", schema = "clinical")
class OrderSetItem(
  @Column(name = "template_id", nullable = false) var templateId: UUID,
  @Column(name = "order_type", nullable = false, length = 30) var orderType: String,
  @Column(name = "order_code", length = 50) var orderCode: String? = null,
  @Column(name = "order_name", nullable = false, length = 255) var orderName: String,
  @Column(name = "default_priority", nullable = false, length = 20) var defaultPriority: String = "routine",
  @Column(name = "default_instructions") var defaultInstructions: String? = null,
  @Column(name = "sort_order", nullable = false) var sortOrder: Int = 0,
) : BaseEntity()

@Entity
@Table(name = "pathway_template", schema = "clinical")
class PathwayTemplate(
  @Column(name = "hospital_id") var hospitalId: UUID? = null,
  @Column(name = "code", nullable = false, length = 60) var code: String,
  @Column(name = "name", nullable = false, length = 200) var name: String,
  @Column(name = "description", length = 800) var description: String? = null,
  @Column(name = "condition_name", length = 200) var conditionName: String? = null,
  @Column(name = "steps_json", nullable = false, columnDefinition = "TEXT") var stepsJson: String,
  @Column(name = "is_active", nullable = false) var isActive: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "clinical_audit", schema = "clinical")
class ClinicalSafetyAudit(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "review_type", nullable = false, length = 20) var reviewType: String = "audit",
  @Column(name = "title", nullable = false, length = 255) var title: String,
  @Column(name = "criteria") var criteria: String? = null,
  @Column(name = "findings") var findings: String? = null,
  @Column(name = "recommendations") var recommendations: String? = null,
  @Column(name = "score") var score: Int? = null,
  @Column(name = "outcome", nullable = false, length = 30) var outcome: String = "open",
  @Column(name = "reviewer_id") var reviewerId: UUID? = null,
  @Column(name = "reviewed_at") var reviewedAt: Instant? = null,
  @Column(name = "due_date") var dueDate: LocalDate? = null,
) : BaseEntity()

@Entity
@Table(name = "critical_result_escalation", schema = "clinical")
class CriticalResultEscalation(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "critical_result_id", nullable = false) var criticalResultId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "level", nullable = false) var level: Int = 1,
  @Column(name = "action", nullable = false, length = 30) var action: String,
  @Column(name = "notified_to", length = 200) var notifiedTo: String? = null,
  @Column(name = "channel", length = 40) var channel: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "actor_id") var actorId: UUID? = null,
  @Column(name = "occurred_at", nullable = false) var occurredAt: Instant = Instant.now(),
) : BaseEntity()
