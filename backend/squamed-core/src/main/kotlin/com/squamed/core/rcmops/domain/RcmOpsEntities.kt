package com.squamed.core.rcmops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "scheme_program", schema = "rcmops")
class SchemeProgram(
  @Id
  @Column(name = "code", length = 40, nullable = false)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "authority", length = 200)
  var authority: String? = null,
  @Column(name = "package_code", length = 80)
  var packageCode: String? = null,
  @Column(name = "package_name", length = 200)
  var packageName: String? = null,
  @Column(name = "ceiling_inr", precision = 14, scale = 2)
  var ceilingInr: BigDecimal? = null,
  @Column(name = "preauth_required", nullable = false)
  var preauthRequired: Boolean = false,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
  @Column(name = "sort_order", nullable = false)
  var sortOrder: Int = 0,
)

@Entity
@Table(name = "preauth_request", schema = "rcmops")
class PreauthRequest(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "scheme_code", nullable = false, length = 40)
  var schemeCode: String,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "package_code", length = 80)
  var packageCode: String? = null,
  @Column(name = "diagnosis", columnDefinition = "TEXT")
  var diagnosis: String? = null,
  @Column(name = "estimated_cost_inr", precision = 14, scale = 2)
  var estimatedCostInr: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "reference_number", length = 120)
  var referenceNumber: String? = null,
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
  @Column(name = "decided_at")
  var decidedAt: Instant? = null,
  @Column(name = "query_notes", columnDefinition = "TEXT")
  var queryNotes: String? = null,
  @Column(name = "decision_notes", columnDefinition = "TEXT")
  var decisionNotes: String? = null,
  @Column(name = "approved_amount_inr", precision = 14, scale = 2)
  var approvedAmountInr: BigDecimal? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "claim_submission", schema = "rcmops")
class ClaimSubmission(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "scheme_code", nullable = false, length = 40)
  var schemeCode: String,
  @Column(name = "claim_number", nullable = false, length = 80)
  var claimNumber: String,
  @Column(name = "claim_amount_inr", nullable = false, precision = 14, scale = 2)
  var claimAmountInr: BigDecimal,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "approved_amount_inr", precision = 14, scale = 2)
  var approvedAmountInr: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 24)
  var status: String = "DRAFT",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
  @Column(name = "settled_at")
  var settledAt: Instant? = null,
  @Column(name = "denial_reason", columnDefinition = "TEXT")
  var denialReason: String? = null,
  @Column(name = "shortfall_inr", precision = 14, scale = 2)
  var shortfallInr: BigDecimal? = null,
  @Column(name = "notes", columnDefinition = "TEXT")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "denial_appeal", schema = "rcmops")
class DenialAppeal(
  hospitalId: UUID,
  @Column(name = "claim_id", nullable = false)
  var claimId: UUID,
  @Column(name = "appeal_number", nullable = false, length = 80)
  var appealNumber: String,
  @Column(name = "reason_code", nullable = false, length = 40)
  var reasonCode: String,
  @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
  var reason: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "filed_at")
  var filedAt: Instant? = null,
  @Column(name = "decided_at")
  var decidedAt: Instant? = null,
  @Column(name = "recovered_amount_inr", precision = 14, scale = 2)
  var recoveredAmountInr: BigDecimal? = null,
  @Column(name = "notes", columnDefinition = "TEXT")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ar_followup", schema = "rcmops")
class RcmArFollowup(
  hospitalId: UUID,
  @Column(name = "payer_name", nullable = false, length = 200)
  var payerName: String,
  @Column(name = "outstanding_inr", nullable = false, precision = 14, scale = 2)
  var outstandingInr: BigDecimal,
  @Column(name = "aging_bucket", nullable = false, length = 10)
  var agingBucket: String = "0_30",
  @Column(name = "claim_id")
  var claimId: UUID? = null,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "next_action_date")
  var nextActionDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "notes", columnDefinition = "TEXT")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)
