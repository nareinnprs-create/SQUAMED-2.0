package com.squamed.core.aigovernance.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "ai_model", schema = "aigovernance")
class GovModel(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "model_code", nullable = false, length = 60) var modelCode: String,
  @Column(name = "name", nullable = false, length = 160) var name: String,
  @Column(name = "provider", nullable = false, length = 120) var provider: String,
  @Column(name = "model_type", nullable = false, length = 20) var modelType: String,
  @Column(name = "model_version", nullable = false, length = 40) var modelVersion: String = "1.0.0",
  @Column(name = "status", nullable = false, length = 20) var status: String = "SHADOW",
  @Column(name = "data_region", length = 60) var dataRegion: String? = null,
  @Column(name = "risk_level", nullable = false, length = 20) var riskLevel: String = "MEDIUM",
  @Column(name = "approved_for_clinical", nullable = false) var approvedForClinical: Boolean = false,
  @Column(name = "approved_by") var approvedBy: UUID? = null,
  @Column(name = "approved_at") var approvedAt: Instant? = null,
  @Column(name = "notes", length = 1000) var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ai_model_eval", schema = "aigovernance")
class GovModelEval(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "model_id", nullable = false) var modelId: UUID,
  @Column(name = "eval_type", nullable = false, length = 20) var evalType: String,
  @Column(name = "dataset_reference", nullable = false, length = 200) var datasetReference: String,
  @Column(name = "score", nullable = false) var score: Double,
  @Column(name = "threshold", nullable = false) var threshold: Double,
  @Column(name = "status", nullable = false, length = 20) var status: String = "REVIEW",
  @Column(name = "evaluated_at", nullable = false) var evaluatedAt: Instant = Instant.now(),
  @Column(name = "evaluated_by") var evaluatedBy: UUID? = null,
  @Column(name = "notes", length = 1000) var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ai_bias_check", schema = "aigovernance")
class GovBiasCheck(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "model_id", nullable = false) var modelId: UUID,
  @Column(name = "attribute", nullable = false, length = 20) var attribute: String,
  @Column(name = "group_name", nullable = false, length = 120) var groupName: String,
  @Column(name = "sample_size", nullable = false) var sampleSize: Int = 0,
  @Column(name = "metric_value", nullable = false) var metricValue: Double,
  @Column(name = "disparity_ratio", nullable = false) var disparityRatio: Double,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ACCEPTABLE",
  @Column(name = "checked_at", nullable = false) var checkedAt: Instant = Instant.now(),
  @Column(name = "notes", length = 1000) var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ai_incident", schema = "aigovernance")
class GovIncident(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "model_id") var modelId: UUID? = null,
  @Column(name = "title", nullable = false, length = 200) var title: String,
  @Column(name = "incident_type", nullable = false, length = 20) var incidentType: String,
  @Column(name = "severity", nullable = false, length = 20) var severity: String = "MEDIUM",
  @Column(name = "description", nullable = false, columnDefinition = "text") var description: String,
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "reported_by") var reportedBy: UUID? = null,
  @Column(name = "reported_at", nullable = false) var reportedAt: Instant = Instant.now(),
  @Column(name = "resolved_at") var resolvedAt: Instant? = null,
  @Column(name = "notes", length = 1000) var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ai_consent_policy", schema = "aigovernance")
class GovConsentPolicy(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "policy_name", nullable = false, length = 160) var policyName: String,
  @Column(name = "purpose", nullable = false, length = 300) var purpose: String,
  @Column(name = "consent_required", nullable = false) var consentRequired: Boolean = true,
  @Column(name = "phi_redaction_required", nullable = false) var phiRedactionRequired: Boolean = true,
  @Column(name = "retention_days", nullable = false) var retentionDays: Int = 365,
  @Column(name = "status", nullable = false, length = 20) var status: String = "DRAFT",
  @Column(name = "notes", length = 1000) var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ai_kill_switch", schema = "aigovernance")
class GovKillSwitch(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "scope", nullable = false, length = 20) var scope: String,
  @Column(name = "target_code", nullable = false, length = 100) var targetCode: String,
  @Column(name = "active", nullable = false) var active: Boolean = true,
  @Column(name = "reason", length = 500) var reason: String? = null,
  @Column(name = "activated_by") var activatedBy: UUID? = null,
  @Column(name = "activated_at") var activatedAt: Instant? = null,
  @Column(name = "deactivated_at") var deactivatedAt: Instant? = null,
  @Column(name = "notes", length = 1000) var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ai_cost_cap", schema = "aigovernance")
class GovCostCap(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "period_month", nullable = false, length = 7) var periodMonth: String,
  @Column(name = "cost_cap_inr", nullable = false, precision = 14, scale = 2) var costCapInr: BigDecimal,
  @Column(name = "spent_inr", nullable = false, precision = 14, scale = 2) var spentInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20) var status: String = "OK",
  @Column(name = "notes", length = 1000) var notes: String? = null,
) : BaseEntity()
