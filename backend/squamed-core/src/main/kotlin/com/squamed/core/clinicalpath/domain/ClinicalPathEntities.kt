package com.squamed.core.clinicalpath.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.AttributeOverride
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "clinical_pathway", schema = "clinicalpath")
@AttributeOverride(name = "version", column = Column(name = "lock_version", nullable = false))
class ClinPathClinicalPathway(
  hospitalId: UUID,
  @Column(name = "pathway_code", nullable = false, length = 60)
  var pathwayCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "specialty", length = 120)
  var specialty: String? = null,
  @Column(name = "version", length = 40)
  var pathwayVersion: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "pathway_step", schema = "clinicalpath")
class ClinPathPathwayStep(
  hospitalId: UUID,
  @Column(name = "pathway_id")
  var pathwayId: UUID? = null,
  @Column(name = "step_order", nullable = false)
  var stepOrder: Int,
  @Column(name = "step_name", nullable = false, length = 200)
  var stepName: String,
  @Column(name = "description", columnDefinition = "text")
  var description: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "order_set_template", schema = "clinicalpath")
class ClinPathOrderSetTemplate(
  hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 60)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "specialty", length = 120)
  var specialty: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "order_set_line", schema = "clinicalpath")
class ClinPathOrderSetLine(
  hospitalId: UUID,
  @Column(name = "order_set_template_id")
  var orderSetTemplateId: UUID? = null,
  @Column(name = "order_type", nullable = false, length = 40)
  var orderType: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "dose", length = 120)
  var dose: String? = null,
  @Column(name = "route", length = 80)
  var route: String? = null,
  @Column(name = "frequency", length = 80)
  var frequency: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cds_rule", schema = "clinicalpath")
class ClinPathCdsRule(
  hospitalId: UUID,
  @Column(name = "rule_code", nullable = false, length = 60)
  var ruleCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "trigger_type", length = 80)
  var triggerType: String? = null,
  @Column(name = "condition_summary", columnDefinition = "text")
  var conditionSummary: String? = null,
  @Column(name = "action_summary", columnDefinition = "text")
  var actionSummary: String? = null,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String = "INFO",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cds_override_log", schema = "clinicalpath")
class ClinPathCdsOverrideLog(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "cds_rule_id")
  var cdsRuleId: UUID? = null,
  @Column(name = "override_reason", columnDefinition = "text")
  var overrideReason: String? = null,
  @Column(name = "overridden_by")
  var overriddenBy: UUID? = null,
  @Column(name = "overridden_at", nullable = false)
  var overriddenAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "LOGGED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "clinical_safety_case", schema = "clinicalpath")
class ClinPathSafetyCase(
  hospitalId: UUID,
  @Column(name = "case_code", nullable = false, length = 60)
  var caseCode: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "hazard_summary", columnDefinition = "text")
  var hazardSummary: String? = null,
  @Column(name = "mitigation", columnDefinition = "text")
  var mitigation: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "hazard_log", schema = "clinicalpath")
class ClinPathHazardLog(
  hospitalId: UUID,
  @Column(name = "hazard_code", nullable = false, length = 60)
  var hazardCode: String,
  @Column(name = "description", columnDefinition = "text")
  var description: String? = null,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String,
  @Column(name = "likelihood", length = 20)
  var likelihood: String? = null,
  @Column(name = "risk_score")
  var riskScore: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "owner", length = 160)
  var owner: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "post_market_surveillance", schema = "clinicalpath")
class ClinPathPostMarketSurveillance(
  hospitalId: UUID,
  @Column(name = "product_or_module", nullable = false, length = 200)
  var productOrModule: String,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "adverse_events", nullable = false)
  var adverseEvents: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "reviewed_by")
  var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "note_template", schema = "clinicalpath")
class ClinPathNoteTemplate(
  hospitalId: UUID,
  @Column(name = "template_code", nullable = false, length = 60)
  var templateCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "specialty", length = 120)
  var specialty: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)
