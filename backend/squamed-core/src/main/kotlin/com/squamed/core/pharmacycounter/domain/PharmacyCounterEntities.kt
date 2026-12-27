package com.squamed.core.pharmacycounter.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "dispense_queue_item", schema = "pharmacycounter")
class PharmacyCounterQueueItem(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "prescription_ref", length = 120)
  var prescriptionRef: String? = null,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "NORMAL",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "WAITING",
  @Column(name = "queued_at", nullable = false)
  var queuedAt: Instant = Instant.now(),
  @Column(name = "called_at")
  var calledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "dispense_item", schema = "pharmacycounter")
class PharmacyCounterDispenseItem(
  hospitalId: UUID,
  @Column(name = "queue_id")
  var queueId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 200)
  var drugName: String,
  @Column(name = "dose", length = 80)
  var dose: String? = null,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "batch_no", length = 80)
  var batchNo: String? = null,
  @Column(name = "expiry_date")
  var expiryDate: LocalDate? = null,
  @Column(name = "barcode", length = 120)
  var barcode: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "fefo_allocation", schema = "pharmacycounter")
class PharmacyCounterFefoAllocation(
  hospitalId: UUID,
  @Column(name = "dispense_item_id")
  var dispenseItemId: UUID? = null,
  @Column(name = "batch_no", nullable = false, length = 80)
  var batchNo: String,
  @Column(name = "expiry_date", nullable = false)
  var expiryDate: LocalDate,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ALLOCATED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "substitution_prompt", schema = "pharmacycounter")
class PharmacyCounterSubstitutionPrompt(
  hospitalId: UUID,
  @Column(name = "dispense_item_id")
  var dispenseItemId: UUID? = null,
  @Column(name = "original_drug", nullable = false, length = 200)
  var originalDrug: String,
  @Column(name = "generic_drug", nullable = false, length = 200)
  var genericDrug: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SUGGESTED",
  @Column(name = "accepted_by")
  var acceptedBy: UUID? = null,
  @Column(name = "accepted_at")
  var acceptedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "label_print_job", schema = "pharmacycounter")
class PharmacyCounterLabelPrintJob(
  hospitalId: UUID,
  @Column(name = "queue_id")
  var queueId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "label_text", columnDefinition = "text")
  var labelText: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "printed_at")
  var printedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "counter_bill_link", schema = "pharmacycounter")
class PharmacyCounterBillLink(
  hospitalId: UUID,
  @Column(name = "queue_id")
  var queueId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "invoice_ref", length = 120)
  var invoiceRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "billed_at")
  var billedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ward_indent", schema = "pharmacycounter")
class PharmacyCounterWardIndent(
  hospitalId: UUID,
  @Column(name = "ward", nullable = false, length = 120)
  var ward: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "fulfilled_at")
  var fulfilledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ndps_dispense_log", schema = "pharmacycounter")
class PharmacyCounterNdpsLog(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 200)
  var drugName: String,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "witness_name", length = 160)
  var witnessName: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "dispensed_at", nullable = false)
  var dispensedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
