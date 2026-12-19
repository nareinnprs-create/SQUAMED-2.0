package com.squamed.core.ai.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

// M30: model registry card carrying eval/bias/explainability/clinical validation metadata.
@Entity
@Table(name = "model_card", schema = "ai")
class ModelCard(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "model_key", nullable = false, length = 160) var modelKey: String,
  @Column(name = "name", nullable = false, length = 200) var name: String,
  @Column(name = "provider", nullable = false, length = 60) var provider: String = "ECHO",
  @Column(name = "model_version", nullable = false, length = 60) var modelVersion: String = "1.0",
  @Column(name = "purpose", length = 300) var purpose: String? = null,
  @Column(name = "risk_class", nullable = false, length = 20) var riskClass: String = "LIMITED",
  @Column(name = "validation_status", nullable = false, length = 30) var validationStatus: String = "DRAFT",
  @Column(name = "bias_assessment", columnDefinition = "TEXT") var biasAssessment: String? = null,
  @Column(name = "explainability_method", length = 300) var explainabilityMethod: String? = null,
  @Column(name = "eval_score", precision = 6, scale = 2) var evalScore: BigDecimal? = null,
  @Column(name = "clinical_validation_ref") var clinicalValidationRef: UUID? = null,
  @Column(name = "approved_by") var approvedBy: UUID? = null,
  @Column(name = "approved_at") var approvedAt: Instant? = null,
  @Column(name = "metadata", columnDefinition = "TEXT") var metadata: String? = null,
) : BaseEntity()

// M30: human-in-the-loop approval queue.
@Entity
@Table(name = "hitl_approval", schema = "ai")
class HitlApproval(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "subject_type", nullable = false, length = 40) var subjectType: String,
  @Column(name = "subject_ref", nullable = false, length = 200) var subjectRef: String,
  @Column(name = "summary", nullable = false, length = 400) var summary: String,
  @Column(name = "risk_class", nullable = false, length = 20) var riskClass: String = "MEDIUM",
  @Column(name = "status", nullable = false, length = 20) var status: String = "PENDING",
  @Column(name = "requested_by") var requestedBy: UUID? = null,
  @Column(name = "decided_by") var decidedBy: UUID? = null,
  @Column(name = "decided_at") var decidedAt: Instant? = null,
  @Column(name = "decision_reason", length = 400) var decisionReason: String? = null,
  @Column(name = "expires_at") var expiresAt: Instant? = null,
) : BaseEntity()

// M30: CDSCO / clinical validation assessment.
@Entity
@Table(name = "clinical_validation", schema = "ai")
class ClinicalValidation(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "model_key", nullable = false, length = 160) var modelKey: String,
  @Column(name = "model_version", nullable = false, length = 60) var modelVersion: String = "1.0",
  @Column(name = "device_class", nullable = false, length = 20) var deviceClass: String = "CLASS_A",
  @Column(name = "cdsco_registration_no", length = 80) var cdscoRegistrationNo: String? = null,
  @Column(name = "intended_use", nullable = false, length = 500) var intendedUse: String,
  @Column(name = "validation_summary", columnDefinition = "TEXT") var validationSummary: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "DRAFT",
  @Column(name = "reviewer_notes", length = 400) var reviewerNotes: String? = null,
  @Column(name = "approved_by") var approvedBy: UUID? = null,
  @Column(name = "approved_at") var approvedAt: Instant? = null,
) : BaseEntity()

// M30: hospital-level AI kill switch.
@Entity
@Table(name = "kill_switch", schema = "ai")
class AiKillSwitch(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "engaged", nullable = false) var engaged: Boolean = false,
  @Column(name = "reason", length = 400) var reason: String? = null,
  @Column(name = "engaged_by") var engagedBy: UUID? = null,
  @Column(name = "engaged_at") var engagedAt: Instant? = null,
) : BaseEntity()

// M30: per-capability cost budget.
@Entity
@Table(name = "cost_budget", schema = "ai")
class AiCostBudget(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "capability", nullable = false, length = 30) var capability: String,
  @Column(name = "daily_cost_cap_usd", precision = 12, scale = 4) var dailyCostCapUsd: BigDecimal? = null,
  @Column(name = "monthly_cost_cap_usd", precision = 12, scale = 4) var monthlyCostCapUsd: BigDecimal? = null,
) : BaseEntity()

// E2: coding assist suggestion.
@Entity
@Table(name = "coding_suggestion", schema = "ai")
class CodingSuggestion(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "clinical_text", columnDefinition = "TEXT") var clinicalText: String? = null,
  @Column(name = "suggested_code", nullable = false, length = 30) var suggestedCode: String,
  @Column(name = "code_system", nullable = false, length = 20) var codeSystem: String = "ICD-10",
  @Column(name = "description", nullable = false, length = 300) var description: String,
  @Column(name = "confidence", nullable = false, precision = 5, scale = 2) var confidence: BigDecimal = BigDecimal.ZERO,
  @Column(name = "rationale", length = 400) var rationale: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "SUGGESTED",
  @Column(name = "reviewed_by") var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at") var reviewedAt: Instant? = null,
) : BaseEntity()

// E2: denial prediction.
@Entity
@Table(name = "denial_prediction", schema = "ai")
class DenialPrediction(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "invoice_id") var invoiceId: UUID? = null,
  @Column(name = "claim_id") var claimId: UUID? = null,
  @Column(name = "risk_score", nullable = false) var riskScore: Int = 0,
  @Column(name = "risk_band", nullable = false, length = 20) var riskBand: String = "LOW",
  @Column(name = "factors", columnDefinition = "TEXT") var factors: String? = null,
  @Column(name = "predicted_at", nullable = false) var predictedAt: Instant = Instant.now(),
) : BaseEntity()

// E2: no-show prediction.
@Entity
@Table(name = "no_show_prediction", schema = "ai")
class NoShowPrediction(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "appointment_id", nullable = false) var appointmentId: UUID,
  @Column(name = "risk_score", nullable = false) var riskScore: Int = 0,
  @Column(name = "risk_band", nullable = false, length = 20) var riskBand: String = "LOW",
  @Column(name = "factors", columnDefinition = "TEXT") var factors: String? = null,
  @Column(name = "predicted_at", nullable = false) var predictedAt: Instant = Instant.now(),
) : BaseEntity()

// E2: bed occupancy forecast.
@Entity
@Table(name = "bed_occupancy_forecast", schema = "ai")
class BedOccupancyForecast(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "generated_at", nullable = false) var generatedAt: Instant = Instant.now(),
  @Column(name = "horizon_hours", nullable = false) var horizonHours: Int = 24,
  @Column(name = "beds_total", nullable = false) var bedsTotal: Int = 0,
  @Column(name = "beds_occupied_now", nullable = false) var bedsOccupiedNow: Int = 0,
  @Column(name = "forecast_occupied", nullable = false) var forecastOccupied: Int = 0,
  @Column(name = "forecast_occupancy_pct", nullable = false, precision = 6, scale = 2) var forecastOccupancyPct: BigDecimal = BigDecimal.ZERO,
  @Column(name = "admissions_expected", nullable = false, precision = 8, scale = 2) var admissionsExpected: BigDecimal = BigDecimal.ZERO,
  @Column(name = "discharges_expected", nullable = false, precision = 8, scale = 2) var dischargesExpected: BigDecimal = BigDecimal.ZERO,
  @Column(name = "basis", columnDefinition = "TEXT") var basis: String? = null,
) : BaseEntity()

// E2: inventory forecast.
@Entity
@Table(name = "inventory_forecast", schema = "ai")
class InventoryForecast(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "generated_at", nullable = false) var generatedAt: Instant = Instant.now(),
  @Column(name = "item_ref", nullable = false, length = 160) var itemRef: String,
  @Column(name = "item_name", nullable = false, length = 255) var itemName: String,
  @Column(name = "current_stock", nullable = false) var currentStock: Int = 0,
  @Column(name = "avg_daily_usage", nullable = false, precision = 10, scale = 2) var avgDailyUsage: BigDecimal = BigDecimal.ZERO,
  @Column(name = "days_to_stockout", precision = 10, scale = 2) var daysToStockout: BigDecimal? = null,
  @Column(name = "reorder_suggested_qty", nullable = false) var reorderSuggestedQty: Int = 0,
  @Column(name = "risk", nullable = false, length = 20) var risk: String = "LOW",
  @Column(name = "basis", columnDefinition = "TEXT") var basis: String? = null,
) : BaseEntity()

// E2: revenue leakage finding.
@Entity
@Table(name = "revenue_leakage_finding", schema = "ai")
class RevenueLeakageFinding(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "finding_type", nullable = false, length = 60) var findingType: String,
  @Column(name = "severity", nullable = false, length = 20) var severity: String = "MEDIUM",
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2) var amountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "reference_id") var referenceId: UUID? = null,
  @Column(name = "reference_ref", length = 120) var referenceRef: String? = null,
  @Column(name = "summary", nullable = false, length = 400) var summary: String,
  @Column(name = "detail", columnDefinition = "TEXT") var detail: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "detected_at", nullable = false) var detectedAt: Instant = Instant.now(),
) : BaseEntity()
