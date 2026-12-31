package com.squamed.core.ipd.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "admission", schema = "ipd")
class Admission(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "visit_id")
  var visitId: UUID? = null,
  @Column(name = "admission_type", nullable = false, length = 30)
  var admissionType: String = "elective",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "admitted",
  @Column(name = "bed_id")
  var bedId: UUID? = null,
  @Column(name = "ward_id")
  var wardId: UUID? = null,
  @Column(name = "room_id")
  var roomId: UUID? = null,
  @Column(name = "attending_doctor_id")
  var attendingDoctorId: UUID? = null,
  @Column(name = "admission_diagnosis")
  var admissionDiagnosis: String? = null,
  @Column(name = "source", nullable = false, length = 30)
  var source: String = "reception",
  @Column(name = "admitted_at")
  var admittedAt: Instant? = null,
  @Column(name = "admitted_by")
  var admittedBy: UUID? = null,
  @Column(name = "discharged_at")
  var dischargedAt: Instant? = null,
  @Column(name = "discharge_type", length = 30)
  var dischargeType: String? = null,
  @Column(name = "discharge_notes")
  var dischargeNotes: String? = null,
  // 04.01 expected-discharge planning + IPC isolation flag for allocation.
  @Column(name = "expected_discharge_at")
  var expectedDischargeAt: Instant? = null,
  @Column(name = "isolation_type", nullable = false, length = 10)
  var isolationType: String = "NONE",
  @Column(name = "payer_type", nullable = false, length = 30)
  var payerType: String = "cash",
  @Column(name = "payer_name", length = 200)
  var payerName: String? = null,
  @Column(name = "policy_id")
  var policyId: UUID? = null,
  @Column(name = "policy_number", length = 100)
  var policyNumber: String? = null,
  @Column(name = "member_id", length = 100)
  var memberId: String? = null,
  @Column(name = "preauth_id")
  var preauthId: UUID? = null,
  @Column(name = "preauth_number", length = 100)
  var preauthNumber: String? = null,
  @Column(name = "package_id")
  var packageId: UUID? = null,
  @Column(name = "package_version_id")
  var packageVersionId: UUID? = null,
  @Column(name = "package_code", length = 50)
  var packageCode: String? = null,
  @Column(name = "estimated_cost", nullable = false, precision = 12, scale = 2)
  var estimatedCost: BigDecimal = BigDecimal.ZERO,
  @Column(name = "advance_deposit", nullable = false, precision = 12, scale = 2)
  var advanceDeposit: BigDecimal = BigDecimal.ZERO,
  @Column(name = "credit_limit", nullable = false, precision = 12, scale = 2)
  var creditLimit: BigDecimal = BigDecimal.ZERO,
  @Column(name = "admitting_consultant_id")
  var admittingConsultantId: UUID? = null,
  @Column(name = "treating_consultant_id")
  var treatingConsultantId: UUID? = null,
  @Column(name = "room_category", length = 50)
  var roomCategory: String? = null,
  @Column(name = "admission_consent_signed", nullable = false)
  var admissionConsentSigned: Boolean = false,
  @Column(name = "admission_consent_at")
  var admissionConsentAt: Instant? = null,
  @Column(name = "admission_consent_by_name", length = 200)
  var admissionConsentByName: String? = null,
) : BaseEntity()

@Entity
@Table(name = "admission_transfer", schema = "ipd")
class AdmissionTransfer(
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "from_bed_id")
  var fromBedId: UUID? = null,
  @Column(name = "to_bed_id")
  var toBedId: UUID? = null,
  @Column(name = "reason")
  var reason: String? = null,
  @Column(name = "transferred_at", nullable = false)
  var transferredAt: Instant = Instant.now(),
  @Column(name = "transferred_by")
  var transferredBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "discharge_summary", schema = "ipd")
class DischargeSummary(
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "summary_text")
  var summaryText: String? = null,
  @Column(name = "follow_up_plan")
  var followUpPlan: String? = null,
  @Column(name = "medications_at_discharge")
  var medicationsAtDischarge: String? = null,
  @Column(name = "instructions")
  var instructions: String? = null,
  @Column(name = "prepared_by")
  var preparedBy: UUID? = null,
  @Column(name = "prepared_at", nullable = false)
  var preparedAt: Instant = Instant.now(),
  // 04.01: the summary must be signed before discharge; edits after signing are rejected.
  @Column(name = "status", nullable = false, length = 10)
  var status: String = "DRAFT",
  @Column(name = "icd_codes", length = 300)
  var icdCodes: String? = null,
  @Column(name = "signed_by")
  var signedBy: UUID? = null,
  @Column(name = "signed_at")
  var signedAt: Instant? = null,
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
  @Column(name = "submitted_by")
  var submittedBy: UUID? = null,
) : BaseEntity()

// 04.01 discharge checklist: pharmacy returns + final bill + summary signature gate the discharge.
@Entity
@Table(name = "discharge_checklist", schema = "ipd")
class DischargeChecklist(
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "pharmacy_return_done", nullable = false)
  var pharmacyReturnDone: Boolean = false,
  @Column(name = "pharmacy_return_at")
  var pharmacyReturnAt: Instant? = null,
  @Column(name = "final_bill_verified", nullable = false)
  var finalBillVerified: Boolean = false,
  // 04.08 medication-reconciliation review leg (required before signing the summary).
  @Column(name = "med_rec_done", nullable = false)
  var medRecDone: Boolean = false,
  @Column(name = "med_rec_at")
  var medRecAt: Instant? = null,
  @Column(name = "completed_by")
  var completedBy: UUID? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "preauth_closure_done", nullable = false)
  var preauthClosureDone: Boolean = false,
  @Column(name = "preauth_closure_at")
  var preauthClosureAt: Instant? = null,
  @Column(name = "summary_submitted", nullable = false)
  var summarySubmitted: Boolean = false,
  @Column(name = "summary_submitted_at")
  var summarySubmittedAt: Instant? = null,
  @Column(name = "claim_packet_assembled", nullable = false)
  var claimPacketAssembled: Boolean = false,
  @Column(name = "claim_packet_at")
  var claimPacketAt: Instant? = null,
  @Column(name = "share_split_done", nullable = false)
  var shareSplitDone: Boolean = false,
  @Column(name = "share_split_at")
  var shareSplitAt: Instant? = null,
  @Column(name = "final_bill_reconciled", nullable = false)
  var finalBillReconciled: Boolean = false,
  @Column(name = "final_bill_reconciled_at")
  var finalBillReconciledAt: Instant? = null,
  @Column(name = "risk_consent_done", nullable = false)
  var riskConsentDone: Boolean = false,
  @Column(name = "risk_consent_at")
  var riskConsentAt: Instant? = null,
  @Column(name = "death_summary_done", nullable = false)
  var deathSummaryDone: Boolean = false,
  @Column(name = "death_summary_at")
  var deathSummaryAt: Instant? = null,
  @Column(name = "body_handover_done", nullable = false)
  var bodyHandoverDone: Boolean = false,
  @Column(name = "body_handover_at")
  var bodyHandoverAt: Instant? = null,
  @Column(name = "attendant_pass_returned", nullable = false)
  var attendantPassReturned: Boolean = false,
  @Column(name = "attendant_pass_returned_at")
  var attendantPassReturnedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "attendant", schema = "ipd")
class Attendant(
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "name", nullable = false, length = 150)
  var name: String,
  @Column(name = "relationship", length = 50)
  var relationship: String? = null,
  @Column(name = "phone", length = 30)
  var phone: String? = null,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

// A doctor asks for an admission; reception or hospital administration completes it by allocating a
// bed. Keeping the request separate means an admission number is never consumed by a request and the
// admissions list only shows real admissions.
@Entity
@Table(name = "admission_request", schema = "ipd")
class AdmissionRequest(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "reason")
  var reason: String? = null,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "routine",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "requested",
  @Column(name = "requested_by", nullable = false)
  var requestedBy: UUID,
  @Column(name = "decided_by")
  var decidedBy: UUID? = null,
  @Column(name = "decided_at")
  var decidedAt: Instant? = null,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "note")
  var note: String? = null,
) : BaseEntity()
