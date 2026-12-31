package com.squamed.core.insurance.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// 03.04: the platform's side of the claim lifecycle. The payer-facing file formats are external.
@Entity
@Table(name = "payer", schema = "insurance")
class Payer(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 40)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "payer_type", nullable = false, length = 20)
  var payerType: String,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
  // G6: scheme payer metadata (PM-JAY / CGHS / state scheme / ESIC / etc).
  @Column(name = "scheme_code", length = 40)
  var schemeCode: String? = null,
  @Column(name = "empanelment_id", length = 80)
  var empanelmentId: String? = null,
  @Column(name = "state_code", length = 4)
  var stateCode: String? = null,
  @Column(name = "contact_email", length = 160)
  var contactEmail: String? = null,
) : BaseEntity()

@Entity
@Table(name = "policy", schema = "insurance")
class InsurancePolicy(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "payer_id", nullable = false)
  var payerId: UUID,
  @Column(name = "policy_number", nullable = false, length = 80)
  var policyNumber: String,
  @Column(name = "valid_from", nullable = false)
  var validFrom: LocalDate,
  @Column(name = "valid_to")
  var validTo: LocalDate? = null,
  @Column(name = "coverage_limit", nullable = false, precision = 12, scale = 2)
  var coverageLimit: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : BaseEntity()

@Entity
@Table(name = "preauth", schema = "insurance")
class Preauth(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "policy_id", nullable = false)
  var policyId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "requested_amount", nullable = false, precision = 12, scale = 2)
  var requestedAmount: BigDecimal,
  @Column(name = "approved_amount", precision = 12, scale = 2)
  var approvedAmount: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "reason", length = 400)
  var reason: String? = null,
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "decided_at")
  var decidedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "claim", schema = "insurance")
class Claim(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "policy_id", nullable = false)
  var policyId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "payer_id", nullable = false)
  var payerId: UUID,
  @Column(name = "invoice_id", nullable = false)
  var invoiceId: UUID,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "claim_number", nullable = false, length = 40)
  var claimNumber: String,
  @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
  var totalAmount: BigDecimal,
  // H2.1: the coder's diagnosis codes travel with the claim.
  @Column(name = "icd_codes", length = 200)
  var icdCodes: String? = null,
  // H2.2: 0-100, computed at assembly from documentation, pre-auth and the payer's denial history.
  @Column(name = "denial_risk", nullable = false)
  var denialRisk: Int = 0,
  @Column(name = "settled_amount", precision = 12, scale = 2)
  var settledAmount: BigDecimal? = null,
  @Column(name = "gross_amount", precision = 12, scale = 2)
  var grossAmount: BigDecimal? = null,
  @Column(name = "patient_share_amount", nullable = false, precision = 12, scale = 2)
  var patientShareAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ASSEMBLED",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
  @Column(name = "settled_at")
  var settledAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "claim_line", schema = "insurance")
class ClaimLine(
  @Column(name = "claim_id", nullable = false)
  var claimId: UUID,
  @Column(name = "ordinal", nullable = false)
  var ordinal: Int,
  @Column(name = "description", nullable = false, length = 255)
  var description: String,
  @Column(name = "quantity", nullable = false)
  var quantity: Int,
  @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
  var unitPrice: BigDecimal,
  @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
  var totalAmount: BigDecimal,
) : BaseEntity()

@Entity
@Table(name = "claim_status_history", schema = "insurance")
class ClaimStatusHistory(
  @Column(name = "claim_id", nullable = false)
  var claimId: UUID,
  @Column(name = "status", nullable = false, length = 20)
  var status: String,
  @Column(name = "note", length = 400)
  var note: String? = null,
  @Column(name = "changed_at", nullable = false)
  var changedAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "denial", schema = "insurance")
class ClaimDenial(
  @Column(name = "claim_id", nullable = false)
  var claimId: UUID,
  @Column(name = "code", nullable = false, length = 40)
  var code: String,
  @Column(name = "reason", nullable = false, length = 400)
  var reason: String,
  @Column(name = "resolved", nullable = false)
  var resolved: Boolean = false,
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "MEDIUM",
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
  @Column(name = "due_date")
  var dueDate: LocalDate? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
  @Column(name = "resolution_note", length = 400)
  var resolutionNote: String? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : BaseEntity()
