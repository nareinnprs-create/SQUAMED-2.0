package com.squamed.core.complianceplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "nabh_evidence_pack", schema = "complianceplus")
class CompPlusNabhEvidencePack(
  hospitalId: UUID,
  @Column(name = "standard_code", nullable = false, length = 80)
  var standardCode: String,
  @Column(name = "chapter", length = 120)
  var chapter: String? = null,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "evidence_ref", length = 200)
  var evidenceRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "compliance_calendar", schema = "complianceplus")
class CompPlusComplianceCalendar(
  hospitalId: UUID,
  @Column(name = "compliance_code", nullable = false, length = 80)
  var complianceCode: String,
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "due_date", nullable = false)
  var dueDate: LocalDate,
  @Column(name = "owner", length = 160)
  var owner: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mm_case", schema = "complianceplus")
class CompPlusMmCase(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "case_date", nullable = false)
  var caseDate: LocalDate,
  @Column(name = "diagnosis", columnDefinition = "text")
  var diagnosis: String? = null,
  @Column(name = "discussion_summary", columnDefinition = "text")
  var discussionSummary: String? = null,
  @Column(name = "action_items", columnDefinition = "text")
  var actionItems: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "outcome_registry_entry", schema = "complianceplus")
class CompPlusOutcomeRegistryEntry(
  hospitalId: UUID,
  @Column(name = "registry_code", nullable = false, length = 80)
  var registryCode: String,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "procedure_or_condition", nullable = false, length = 255)
  var procedureOrCondition: String,
  @Column(name = "outcome", length = 255)
  var outcome: String? = null,
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ENROLLED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "pv_adverse_event", schema = "complianceplus")
class CompPlusPvAdverseEvent(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "drug_or_device", nullable = false, length = 255)
  var drugOrDevice: String,
  @Column(name = "event_type", nullable = false, length = 30)
  var eventType: String,
  @Column(name = "severity", nullable = false, length = 40)
  var severity: String,
  @Column(name = "description", columnDefinition = "text")
  var description: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REPORTED",
  @Column(name = "reported_to_authority", nullable = false)
  var reportedToAuthority: Boolean = false,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "regulatory_rule_version", schema = "complianceplus")
class CompPlusRegulatoryRuleVersion(
  hospitalId: UUID,
  @Column(name = "rule_code", nullable = false, length = 80)
  var ruleCode: String,
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "effective_from", nullable = false)
  var effectiveFrom: LocalDate,
  @Column(name = "effective_to")
  var effectiveTo: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "regulatory_alert", schema = "complianceplus")
class CompPlusRegulatoryAlert(
  hospitalId: UUID,
  @Column(name = "rule_code", length = 80)
  var ruleCode: String? = null,
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "impact_assessment", columnDefinition = "text")
  var impactAssessment: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "acknowledged_by")
  var acknowledgedBy: UUID? = null,
  @Column(name = "acknowledged_at")
  var acknowledgedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "statutory_submission", schema = "complianceplus")
class CompPlusStatutorySubmission(
  hospitalId: UUID,
  @Column(name = "submission_type", nullable = false, length = 30)
  var submissionType: String,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
  @Column(name = "reference_no", length = 120)
  var referenceNo: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "pcpndt_form", schema = "complianceplus")
class CompPlusPcpndtForm(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "form_type", nullable = false, length = 10)
  var formType: String,
  @Column(name = "registration_no", length = 120)
  var registrationNo: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mtp_record", schema = "complianceplus")
class CompPlusMtpRecord(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "gestation_weeks")
  var gestationWeeks: Int? = null,
  @Column(name = "approval_ref", length = 120)
  var approvalRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "birth_death_report", schema = "complianceplus")
class CompPlusBirthDeathReport(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "report_type", nullable = false, length = 10)
  var reportType: String,
  @Column(name = "municipal_ref", length = 120)
  var municipalRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "reported_at")
  var reportedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "inspection_evidence", schema = "complianceplus")
class CompPlusInspectionEvidence(
  hospitalId: UUID,
  @Column(name = "licence_type", nullable = false, length = 120)
  var licenceType: String,
  @Column(name = "evidence_ref", length = 200)
  var evidenceRef: String? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "VALID",
) : HospitalScopedEntity(hospitalId)
