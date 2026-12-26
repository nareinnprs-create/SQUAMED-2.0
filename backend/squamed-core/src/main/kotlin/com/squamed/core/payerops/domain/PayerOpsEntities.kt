package com.squamed.core.payerops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "payer_scheme", schema = "payerops")
class PayerOpsPayerScheme(
  hospitalId: UUID,
  @Column(name = "payer_code", nullable = false, length = 40)
  var payerCode: String,
  @Column(name = "payer_name", nullable = false, length = 200)
  var payerName: String,
  @Column(name = "payer_type", nullable = false, length = 20)
  var payerType: String,
  @Column(name = "empanelment_no", length = 80)
  var empanelmentNo: String? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "scheme_package", schema = "payerops")
class PayerOpsSchemePackage(
  hospitalId: UUID,
  @Column(name = "payer_scheme_id")
  var payerSchemeId: UUID? = null,
  @Column(name = "package_code", nullable = false, length = 60)
  var packageCode: String,
  @Column(name = "package_name", nullable = false, length = 200)
  var packageName: String,
  @Column(name = "ceiling_amount_inr", precision = 14, scale = 2)
  var ceilingAmountInr: BigDecimal? = null,
  @Column(name = "package_rate_inr", precision = 14, scale = 2)
  var packageRateInr: BigDecimal? = null,
  @Column(name = "preauth_required", nullable = false)
  var preauthRequired: Boolean = true,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "preauth_request", schema = "payerops")
class PayerOpsPreauthRequest(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "payer_scheme_id")
  var payerSchemeId: UUID? = null,
  @Column(name = "package_id")
  var packageId: UUID? = null,
  @Column(name = "diagnosis", columnDefinition = "text")
  var diagnosis: String? = null,
  @Column(name = "estimated_cost_inr", nullable = false, precision = 14, scale = 2)
  var estimatedCostInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "reference_no", length = 80)
  var referenceNo: String? = null,
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
  @Column(name = "decided_at")
  var decidedAt: Instant? = null,
  @Column(name = "approved_amount_inr", precision = 14, scale = 2)
  var approvedAmountInr: BigDecimal? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "claim_submission", schema = "payerops")
class PayerOpsClaimSubmission(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "payer_scheme_id")
  var payerSchemeId: UUID? = null,
  @Column(name = "preauth_id")
  var preauthId: UUID? = null,
  @Column(name = "claim_no", length = 80)
  var claimNo: String? = null,
  @Column(name = "claimed_amount_inr", nullable = false, precision = 14, scale = 2)
  var claimedAmountInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
  @Column(name = "settled_amount_inr", precision = 14, scale = 2)
  var settledAmountInr: BigDecimal? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "denial_record", schema = "payerops")
class PayerOpsDenialRecord(
  hospitalId: UUID,
  @Column(name = "claim_id")
  var claimId: UUID? = null,
  @Column(name = "denial_code", nullable = false, length = 60)
  var denialCode: String,
  @Column(name = "denial_reason", columnDefinition = "text")
  var denialReason: String? = null,
  @Column(name = "denied_amount_inr", nullable = false, precision = 14, scale = 2)
  var deniedAmountInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "appeal_notes", columnDefinition = "text")
  var appealNotes: String? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "settlement_record", schema = "payerops")
class PayerOpsSettlementRecord(
  hospitalId: UUID,
  @Column(name = "claim_id")
  var claimId: UUID? = null,
  @Column(name = "settlement_ref", length = 80)
  var settlementRef: String? = null,
  @Column(name = "settled_amount_inr", nullable = false, precision = 14, scale = 2)
  var settledAmountInr: BigDecimal,
  @Column(name = "tds_inr", nullable = false, precision = 14, scale = 2)
  var tdsInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "settled_at")
  var settledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "price_estimate", schema = "payerops")
class PayerOpsPriceEstimate(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "package_id")
  var packageId: UUID? = null,
  @Column(name = "estimate_amount_inr", nullable = false, precision = 14, scale = 2)
  var estimateAmountInr: BigDecimal,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ISSUED",
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)
