package com.squamed.core.qualityops.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "quality_indicator", schema = "qualityops")
class QualityIndicator(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "indicator_code", nullable = false, length = 80) var indicatorCode: String,
  @Column(name = "indicator_name", nullable = false, length = 240) var indicatorName: String,
  @Column(name = "category", nullable = false, length = 30) var category: String,
  @Column(name = "target_value") var targetValue: Double? = null,
  @Column(name = "unit", length = 40) var unit: String? = null,
  @Column(name = "frequency", nullable = false, length = 20) var frequency: String = "MONTHLY",
  @Column(name = "is_active", nullable = false) var isActive: Boolean = true,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "indicator_value", schema = "qualityops")
class IndicatorValue(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "indicator_id", nullable = false) var indicatorId: UUID,
  @Column(name = "period", nullable = false, length = 20) var period: String,
  @Column(name = "numerator") var numerator: Int? = null,
  @Column(name = "denominator") var denominator: Int? = null,
  @Column(name = "value") var value: Double? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "NO_DATA",
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "clinical_audit", schema = "qualityops")
class QualityClinicalAudit(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "audit_type", nullable = false, length = 30) var auditType: String,
  @Column(name = "audit_date", nullable = false) var auditDate: LocalDate = LocalDate.now(),
  @Column(name = "department", length = 120) var department: String? = null,
  @Column(name = "total_cases", nullable = false) var totalCases: Int = 0,
  @Column(name = "compliant_cases", nullable = false) var compliantCases: Int = 0,
  @Column(name = "compliance_pct") var compliancePct: Double? = null,
  @Column(name = "findings") var findings: String? = null,
  @Column(name = "recommendations") var recommendations: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "DRAFT",
  @Column(name = "audited_by") var auditedBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "capa_action", schema = "qualityops")
class QualityCapaAction(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "source_type", nullable = false, length = 20) var sourceType: String,
  @Column(name = "source_reference", length = 240) var sourceReference: String? = null,
  @Column(name = "root_cause") var rootCause: String? = null,
  @Column(name = "corrective_action") var correctiveAction: String? = null,
  @Column(name = "preventive_action") var preventiveAction: String? = null,
  @Column(name = "owner", length = 160) var owner: String? = null,
  @Column(name = "due_date") var dueDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "closed_at") var closedAt: Instant? = null,
  @Column(name = "evidence_reference", length = 240) var evidenceReference: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "mock_survey", schema = "qualityops")
class MockSurvey(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "standard", nullable = false, length = 20) var standard: String,
  @Column(name = "survey_date", nullable = false) var surveyDate: LocalDate = LocalDate.now(),
  @Column(name = "score") var score: Double? = null,
  @Column(name = "max_score") var maxScore: Double? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "PLANNED",
  @Column(name = "assessor", length = 160) var assessor: String? = null,
  @Column(name = "findings") var findings: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "patient_safety_event", schema = "qualityops")
class PatientSafetyEvent(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "event_type", nullable = false, length = 30) var eventType: String,
  @Column(name = "severity", nullable = false, length = 20) var severity: String,
  @Column(name = "description", nullable = false) var description: String,
  @Column(name = "status", nullable = false, length = 20) var status: String = "REPORTED",
  @Column(name = "reported_by") var reportedBy: UUID? = null,
  @Column(name = "reported_at", nullable = false) var reportedAt: Instant = Instant.now(),
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
