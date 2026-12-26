package com.squamed.core.erpadapter.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "erp_connection", schema = "erpadapter")
class ErpAdapterConnection(
  hospitalId: UUID,
  @Column(name = "erp_name", nullable = false, length = 20)
  var erpName: String,
  @Column(name = "endpoint_url", length = 400)
  var endpointUrl: String? = null,
  @Column(name = "credential_ref", length = 200)
  var credentialRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "export_batch", schema = "erpadapter")
class ErpAdapterExportBatch(
  hospitalId: UUID,
  @Column(name = "connection_id")
  var connectionId: UUID? = null,
  @Column(name = "batch_code", nullable = false, length = 80)
  var batchCode: String,
  @Column(name = "export_type", nullable = false, length = 20)
  var exportType: String,
  @Column(name = "payload_json", columnDefinition = "text")
  var payloadJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "exported_at")
  var exportedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "gst_submission", schema = "erpadapter")
class ErpAdapterGstSubmission(
  hospitalId: UUID,
  @Column(name = "invoice_ref", nullable = false, length = 120)
  var invoiceRef: String,
  @Column(name = "hsn_sac", length = 20)
  var hsnSac: String? = null,
  @Column(name = "taxable_inr", nullable = false, precision = 14, scale = 2)
  var taxableInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "gst_inr", nullable = false, precision = 14, scale = 2)
  var gstInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "irn", length = 120)
  var irn: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "irp_attempt", schema = "erpadapter")
class ErpAdapterIrpAttempt(
  hospitalId: UUID,
  @Column(name = "gst_submission_id")
  var gstSubmissionId: UUID? = null,
  @Column(name = "attempt_no", nullable = false)
  var attemptNo: Int = 1,
  @Column(name = "response_json", columnDefinition = "text")
  var responseJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "attempted_at", nullable = false)
  var attemptedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "tds_submission", schema = "erpadapter")
class ErpAdapterTdsSubmission(
  hospitalId: UUID,
  @Column(name = "quarter", nullable = false, length = 12)
  var quarter: String,
  @Column(name = "deductee_count", nullable = false)
  var deducteeCount: Int = 0,
  @Column(name = "tds_inr", nullable = false, precision = 14, scale = 2)
  var tdsInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "challan_ref", length = 120)
  var challanRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "filed_at")
  var filedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "filing_attempt", schema = "erpadapter")
class ErpAdapterFilingAttempt(
  hospitalId: UUID,
  @Column(name = "filing_type", nullable = false, length = 20)
  var filingType: String,
  @Column(name = "reference_ref", length = 120)
  var referenceRef: String? = null,
  @Column(name = "response_json", columnDefinition = "text")
  var responseJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "attempted_at", nullable = false)
  var attemptedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "erp_reconciliation", schema = "erpadapter")
class ErpAdapterReconciliation(
  hospitalId: UUID,
  @Column(name = "connection_id")
  var connectionId: UUID? = null,
  @Column(name = "period", nullable = false, length = 20)
  var period: String,
  @Column(name = "sent_count", nullable = false)
  var sentCount: Int = 0,
  @Column(name = "received_count", nullable = false)
  var receivedCount: Int = 0,
  @Column(name = "mismatch_count", nullable = false)
  var mismatchCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "reconciled_at")
  var reconciledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
