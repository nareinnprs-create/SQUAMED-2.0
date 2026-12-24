package com.squamed.core.revenueintegrity.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "daily_reconciliation", schema = "revenue")
class DailyReconciliation(
  hospitalId: UUID,
  @Column(name = "business_date", nullable = false)
  var businessDate: LocalDate,
  @Column(name = "status", nullable = false, length = 30)
  var status: String = "OPEN",
  @Column(name = "billed_total_inr", nullable = false, precision = 14, scale = 2)
  var billedTotalInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "collected_total_inr", nullable = false, precision = 14, scale = 2)
  var collectedTotalInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "stock_consumed_value_inr", nullable = false, precision = 14, scale = 2)
  var stockConsumedValueInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "variance_inr", nullable = false, precision = 14, scale = 2)
  var varianceInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "stock_bill_variance_inr", nullable = false, precision = 14, scale = 2)
  var stockBillVarianceInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "cash_variance_inr", nullable = false, precision = 14, scale = 2)
  var cashVarianceInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "opened_by")
  var openedBy: UUID? = null,
  @Column(name = "opened_at")
  var openedAt: Instant? = null,
  @Column(name = "closed_by")
  var closedBy: UUID? = null,
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
  @Column(name = "notes", columnDefinition = "TEXT")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "waiver_request", schema = "revenue")
class WaiverRequest(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "reason_category", nullable = false, length = 20)
  var reasonCategory: String,
  @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
  var reason: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "requested_by")
  var requestedBy: UUID? = null,
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "approval_notes", columnDefinition = "TEXT")
  var approvalNotes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "leakage_alert", schema = "revenue")
class LeakageAlert(
  hospitalId: UUID,
  @Column(name = "alert_type", nullable = false, length = 30)
  var alertType: String,
  @Column(name = "severity", nullable = false, length = 10)
  var severity: String = "MEDIUM",
  @Column(name = "reference_type", nullable = false, length = 40)
  var referenceType: String,
  @Column(name = "reference_id")
  var referenceId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "detail", columnDefinition = "TEXT")
  var detail: String? = null,
  @Column(name = "detected_at", nullable = false)
  var detectedAt: Instant = Instant.now(),
  @Column(name = "resolved_by")
  var resolvedBy: UUID? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
  @Column(name = "notes", columnDefinition = "TEXT")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "scheme_deduction", schema = "revenue")
class SchemeDeduction(
  hospitalId: UUID,
  @Column(name = "invoice_id", nullable = false)
  var invoiceId: UUID,
  @Column(name = "scheme_code", nullable = false, length = 60)
  var schemeCode: String,
  @Column(name = "deduction_type", nullable = false, length = 30)
  var deductionType: String,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "reason", columnDefinition = "TEXT")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "recorded_by")
  var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
  @Column(name = "notes", columnDefinition = "TEXT")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)
