package com.squamed.core.configplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.AttributeOverride
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EntityListeners
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.MappedSuperclass
import jakarta.persistence.Table
import jakarta.persistence.Version
import org.hibernate.annotations.UuidGenerator
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Audit base for definition tables whose `version` column is both the definition version and optimistic lock. */
@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class ConfigPlusVersionedEntity(
  @Column(name = "hospital_id", nullable = false)
  open var hospitalId: UUID,
  @Version
  @Column(name = "version", nullable = false)
  open var version: Int = 1,
) {
  @Id
  @GeneratedValue
  @UuidGenerator
  @Column(name = "id", updatable = false, nullable = false)
  open var id: UUID? = null

  @CreatedDate
  @Column(name = "created_at", nullable = false, updatable = false)
  open var createdAt: Instant? = null

  @LastModifiedDate
  @Column(name = "updated_at", nullable = false)
  open var updatedAt: Instant? = null

  @CreatedBy
  @Column(name = "created_by", updatable = false)
  open var createdBy: UUID? = null

  @LastModifiedBy
  @Column(name = "updated_by")
  open var updatedBy: UUID? = null
}

@Entity
@Table(name = "form_definition", schema = "configplus")
class ConfigPlusFormDefinition(
  hospitalId: UUID,
  @Column(name = "form_code", nullable = false, length = 80)
  var formCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "schema_json", columnDefinition = "text")
  var schemaJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  version: Int = 1,
) : ConfigPlusVersionedEntity(hospitalId, version)

@Entity
@Table(name = "rule_definition", schema = "configplus")
class ConfigPlusRuleDefinition(
  hospitalId: UUID,
  @Column(name = "rule_code", nullable = false, length = 80)
  var ruleCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "expression", columnDefinition = "text")
  var expression: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  version: Int = 1,
) : ConfigPlusVersionedEntity(hospitalId, version)

@Entity
@Table(name = "print_template", schema = "configplus")
class ConfigPlusPrintTemplate(
  hospitalId: UUID,
  @Column(name = "template_code", nullable = false, length = 80)
  var templateCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "format", nullable = false, length = 20)
  var format: String = "HTML",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  version: Int = 1,
) : ConfigPlusVersionedEntity(hospitalId, version)

@Entity
@Table(name = "workflow_definition", schema = "configplus")
class ConfigPlusWorkflowDefinition(
  hospitalId: UUID,
  @Column(name = "workflow_code", nullable = false, length = 80)
  var workflowCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "states", columnDefinition = "text")
  var states: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  version: Int = 1,
) : ConfigPlusVersionedEntity(hospitalId, version)

@Entity
@Table(name = "config_version", schema = "configplus")
class ConfigPlusConfigVersion(
  hospitalId: UUID,
  @Column(name = "config_type", nullable = false, length = 40)
  var configType: String,
  @Column(name = "config_code", nullable = false, length = 80)
  var configCode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "published_by")
  var publishedBy: UUID? = null,
  @Column(name = "published_at")
  var publishedAt: Instant? = null,
  version: Int = 1,
) : ConfigPlusVersionedEntity(hospitalId, version)

@Entity
@Table(name = "sop_mapping", schema = "configplus")
class ConfigPlusSopMapping(
  hospitalId: UUID,
  @Column(name = "sop_code", nullable = false, length = 80)
  var sopCode: String,
  @Column(name = "process_name", nullable = false, length = 200)
  var processName: String,
  @Column(name = "module_code", length = 80)
  var moduleCode: String? = null,
  @Column(name = "owner", length = 160)
  var owner: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "mapped_by")
  var mappedBy: UUID? = null,
  @Column(name = "mapped_at")
  var mappedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "training_course", schema = "configplus")
class ConfigPlusTrainingCourse(
  hospitalId: UUID,
  @Column(name = "course_code", nullable = false, length = 80)
  var courseCode: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "role_code", length = 80)
  var roleCode: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "training_assignment", schema = "configplus")
class ConfigPlusTrainingAssignment(
  hospitalId: UUID,
  @Column(name = "course_id")
  var courseId: UUID? = null,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ASSIGNED",
  @Column(name = "score_pct")
  var scorePct: Int? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "super_user_certification", schema = "configplus")
class ConfigPlusSuperUserCertification(
  hospitalId: UUID,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "role_code", nullable = false, length = 80)
  var roleCode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "certified_by")
  var certifiedBy: UUID? = null,
  @Column(name = "certified_at")
  var certifiedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cutover_plan", schema = "configplus")
class ConfigPlusCutoverPlan(
  hospitalId: UUID,
  @Column(name = "plan_name", nullable = false, length = 200)
  var planName: String,
  @Column(name = "go_live_date")
  var goLiveDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cutover_task", schema = "configplus")
class ConfigPlusCutoverTask(
  hospitalId: UUID,
  @Column(name = "cutover_plan_id")
  var cutoverPlanId: UUID? = null,
  @Column(name = "task_name", nullable = false, length = 200)
  var taskName: String,
  @Column(name = "owner", length = 160)
  var owner: String? = null,
  @Column(name = "due_date")
  var dueDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "hypercare_ticket", schema = "configplus")
class ConfigPlusHypercareTicket(
  hospitalId: UUID,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String = "MEDIUM",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "raised_at", nullable = false)
  var raisedAt: Instant = Instant.now(),
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "release_note", schema = "configplus")
@AttributeOverride(name = "version", column = Column(name = "lock_version", nullable = false))
class ConfigPlusReleaseNote(
  hospitalId: UUID,
  @Column(name = "version", nullable = false, length = 60)
  var releaseVersion: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "body", columnDefinition = "text")
  var body: String? = null,
  @Column(name = "published_at")
  var publishedAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "help_article", schema = "configplus")
class ConfigPlusHelpArticle(
  hospitalId: UUID,
  @Column(name = "slug", nullable = false, length = 120)
  var slug: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "body", columnDefinition = "text")
  var body: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PUBLISHED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sla_ticket", schema = "configplus")
class ConfigPlusSlaTicket(
  hospitalId: UUID,
  @Column(name = "ticket_no", nullable = false, length = 60)
  var ticketNo: String,
  @Column(name = "subject", nullable = false, length = 200)
  var subject: String,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "MEDIUM",
  @Column(name = "sla_hours")
  var slaHours: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "due_at")
  var dueAt: Instant? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "marketplace_extension", schema = "configplus")
class ConfigPlusMarketplaceExtension(
  hospitalId: UUID,
  @Column(name = "extension_code", nullable = false, length = 80)
  var extensionCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "category", length = 80)
  var category: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "installed_at")
  var installedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "roi_metric", schema = "configplus")
class ConfigPlusRoiMetric(
  hospitalId: UUID,
  @Column(name = "metric_code", nullable = false, length = 80)
  var metricCode: String,
  @Column(name = "baseline_value", precision = 14, scale = 2)
  var baselineValue: BigDecimal? = null,
  @Column(name = "current_value", precision = 14, scale = 2)
  var currentValue: BigDecimal? = null,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PUBLISHED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "pilot_success_criterion", schema = "configplus")
class ConfigPlusPilotSuccessCriterion(
  hospitalId: UUID,
  @Column(name = "criterion", nullable = false, length = 240)
  var criterion: String,
  @Column(name = "target_value", length = 120)
  var targetValue: String? = null,
  @Column(name = "actual_value", length = 120)
  var actualValue: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
) : HospitalScopedEntity(hospitalId)
