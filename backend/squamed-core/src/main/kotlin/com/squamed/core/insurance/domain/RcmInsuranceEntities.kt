package com.squamed.core.insurance.domain

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// M17: claim scrubbing run with findings.
@Entity
@Table(name = "claim_scrub_run", schema = "insurance")
class ClaimScrubRun(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "claim_id", nullable = false)
  var claimId: UUID,
  @Column(name = "status", nullable = false, length = 20)
  var status: String,
  @Column(name = "score", nullable = false)
  var score: Int = 100,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "issues", columnDefinition = "jsonb", nullable = false)
  var issues: JsonNode,
  @Column(name = "scrubbed_by")
  var scrubbedBy: UUID? = null,
  @Column(name = "scrubbed_at", nullable = false)
  var scrubbedAt: Instant = Instant.now(),
) : BaseEntity()

// M17: AR follow-up worklist item.
@Entity
@Table(name = "ar_follow_up", schema = "insurance")
class ArFollowUp(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "claim_id")
  var claimId: UUID? = null,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "payer_id")
  var payerId: UUID? = null,
  @Column(name = "owner_id")
  var ownerId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "promised_amount_qar", precision = 12, scale = 2)
  var promisedAmountInr: BigDecimal? = null,
  @Column(name = "next_follow_up_date")
  var nextFollowUpDate: LocalDate? = null,
  @Column(name = "last_contact_at")
  var lastContactAt: Instant? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

// M17: remittance batch header.
@Entity
@Table(name = "remittance_batch", schema = "insurance")
class RemittanceBatch(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "payer_id")
  var payerId: UUID? = null,
  @Column(name = "batch_number", nullable = false, length = 50)
  var batchNumber: String,
  @Column(name = "remittance_date", nullable = false)
  var remittanceDate: LocalDate,
  @Column(name = "total_billed_qar", nullable = false, precision = 12, scale = 2)
  var totalBilledInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_allowed_qar", nullable = false, precision = 12, scale = 2)
  var totalAllowedInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_paid_qar", nullable = false, precision = 12, scale = 2)
  var totalPaidInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_patient_resp_qar", nullable = false, precision = 12, scale = 2)
  var totalPatientRespInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECEIVED",
  @Column(name = "source_reference", length = 120)
  var sourceReference: String? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

// M17: remittance EOB line.
@Entity
@Table(name = "remittance_line", schema = "insurance")
class RemittanceLine(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "batch_id", nullable = false)
  var batchId: UUID,
  @Column(name = "claim_id")
  var claimId: UUID? = null,
  @Column(name = "claim_number", length = 60)
  var claimNumber: String? = null,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "billed_amount_qar", nullable = false, precision = 12, scale = 2)
  var billedAmountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "allowed_amount_qar", nullable = false, precision = 12, scale = 2)
  var allowedAmountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "paid_amount_qar", nullable = false, precision = 12, scale = 2)
  var paidAmountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "patient_responsibility_qar", nullable = false, precision = 12, scale = 2)
  var patientResponsibilityInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "denial_code", length = 40)
  var denialCode: String? = null,
  @Column(name = "denial_reason", length = 400)
  var denialReason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "posted_at")
  var postedAt: Instant? = null,
) : BaseEntity()

// M17: settlement reconciliation run.
@Entity
@Table(name = "settlement_recon", schema = "insurance")
class SettlementRecon(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "payer_id")
  var payerId: UUID? = null,
  @Column(name = "period_start", nullable = false)
  var periodStart: LocalDate,
  @Column(name = "period_end", nullable = false)
  var periodEnd: LocalDate,
  @Column(name = "expected_amount_qar", nullable = false, precision = 12, scale = 2)
  var expectedAmountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "posted_amount_qar", nullable = false, precision = 12, scale = 2)
  var postedAmountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "variance_qar", nullable = false, precision = 12, scale = 2)
  var varianceInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "MATCHED",
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()
