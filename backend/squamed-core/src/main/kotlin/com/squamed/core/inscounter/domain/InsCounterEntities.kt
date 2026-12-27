package com.squamed.core.inscounter.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "scheme_case", schema = "inscounter")
class InsCounterSchemeCase(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "payer_code", nullable = false, length = 60)
  var payerCode: String,
  @Column(name = "scheme_package", length = 160)
  var schemePackage: String? = null,
  @Column(name = "estimated_amount_inr", nullable = false, precision = 14, scale = 2)
  var estimatedAmountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "opened_by")
  var openedBy: UUID? = null,
  @Column(name = "opened_at", nullable = false)
  var openedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "document_checklist_item", schema = "inscounter")
class InsCounterChecklistItem(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "document_name", nullable = false, length = 200)
  var documentName: String,
  @Column(name = "mandatory", nullable = false)
  var mandatory: Boolean = true,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "verified_by")
  var verifiedBy: UUID? = null,
  @Column(name = "verified_at")
  var verifiedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "preauth_workflow", schema = "inscounter")
class InsCounterPreauth(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "reference_no", length = 120)
  var referenceNo: String? = null,
  @Column(name = "requested_amount_inr", nullable = false, precision = 14, scale = 2)
  var requestedAmountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "approved_amount_inr", precision = 14, scale = 2)
  var approvedAmountInr: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
  @Column(name = "decided_at")
  var decidedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "claim_workflow", schema = "inscounter")
class InsCounterClaim(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "preauth_id")
  var preauthId: UUID? = null,
  @Column(name = "claim_no", length = 120)
  var claimNo: String? = null,
  @Column(name = "claimed_inr", nullable = false, precision = 14, scale = 2)
  var claimedInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "settled_inr", precision = 14, scale = 2)
  var settledInr: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
  @Column(name = "settled_at")
  var settledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "denial_query", schema = "inscounter")
class InsCounterDenial(
  hospitalId: UUID,
  @Column(name = "claim_id")
  var claimId: UUID? = null,
  @Column(name = "denial_code", length = 60)
  var denialCode: String? = null,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "appeal_notes", columnDefinition = "text")
  var appealNotes: String? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "settlement_recon", schema = "inscounter")
class InsCounterSettlement(
  hospitalId: UUID,
  @Column(name = "claim_id")
  var claimId: UUID? = null,
  @Column(name = "settlement_ref", length = 120)
  var settlementRef: String? = null,
  @Column(name = "settled_inr", nullable = false, precision = 14, scale = 2)
  var settledInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "tds_inr", nullable = false, precision = 14, scale = 2)
  var tdsInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "reconciled_at")
  var reconciledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
