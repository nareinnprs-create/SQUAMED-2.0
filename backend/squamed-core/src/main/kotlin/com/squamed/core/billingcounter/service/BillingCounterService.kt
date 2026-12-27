package com.squamed.core.billingcounter.service

import com.squamed.core.billingcounter.api.BillingCounterBillDto
import com.squamed.core.billingcounter.api.BillingCounterBillRequest
import com.squamed.core.billingcounter.api.BillingCounterCashHandoverDto
import com.squamed.core.billingcounter.api.BillingCounterCashHandoverRequest
import com.squamed.core.billingcounter.api.BillingCounterEstimateDto
import com.squamed.core.billingcounter.api.BillingCounterEstimateRequest
import com.squamed.core.billingcounter.api.BillingCounterHandoverStatusRequest
import com.squamed.core.billingcounter.api.BillingCounterPrintDto
import com.squamed.core.billingcounter.api.BillingCounterPrintRequest
import com.squamed.core.billingcounter.api.BillingCounterPrintStatusRequest
import com.squamed.core.billingcounter.api.BillingCounterRefundStatusRequest
import com.squamed.core.billingcounter.api.BillingCounterRefundWaiverDto
import com.squamed.core.billingcounter.api.BillingCounterRefundWaiverRequestDto
import com.squamed.core.billingcounter.api.BillingCounterSplitPaymentDto
import com.squamed.core.billingcounter.api.BillingCounterSplitPaymentRequest
import com.squamed.core.billingcounter.api.BillingCounterStatusRequest
import com.squamed.core.billingcounter.domain.BillingCounterBill
import com.squamed.core.billingcounter.domain.BillingCounterCashHandover
import com.squamed.core.billingcounter.domain.BillingCounterEstimate
import com.squamed.core.billingcounter.domain.BillingCounterPrint
import com.squamed.core.billingcounter.domain.BillingCounterRefundWaiverRequest
import com.squamed.core.billingcounter.domain.BillingCounterSplitPayment
import com.squamed.core.billingcounter.repository.BillingCounterBillRepository
import com.squamed.core.billingcounter.repository.BillingCounterCashHandoverRepository
import com.squamed.core.billingcounter.repository.BillingCounterEstimateRepository
import com.squamed.core.billingcounter.repository.BillingCounterPrintRepository
import com.squamed.core.billingcounter.repository.BillingCounterRefundWaiverRequestRepository
import com.squamed.core.billingcounter.repository.BillingCounterSplitPaymentRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class BillingCounterService(
  private val billRepository: BillingCounterBillRepository,
  private val splitPaymentRepository: BillingCounterSplitPaymentRepository,
  private val estimateRepository: BillingCounterEstimateRepository,
  private val refundWaiverRepository: BillingCounterRefundWaiverRequestRepository,
  private val cashHandoverRepository: BillingCounterCashHandoverRepository,
  private val printRepository: BillingCounterPrintRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val BILL_STATUSES = setOf("OPEN", "PAID", "CANCELLED")
    val SPLIT_PAYMENT_STATUSES = setOf("COMPLETED", "FAILED")
    val ESTIMATE_STATUSES = setOf("ISSUED", "ACCEPTED", "EXPIRED")
    val REFUND_TYPES = setOf("REFUND", "WAIVER", "DISCOUNT")
    val REFUND_STATUSES = setOf("REQUESTED", "APPROVED", "REJECTED", "PAID")
    val HANDOVER_STATUSES = setOf("OPEN", "CLOSED", "VARIANCE")
    val PRINT_TYPES = setOf("INVOICE", "RECEIPT", "ESTIMATE")
    val PRINT_STATUSES = setOf("QUEUED", "PRINTED", "FAILED")

    private fun normalized(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }
  }

  // --- Bills ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun bills(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<BillingCounterBillDto> {
    val st = normalized(status)
    if (st != null) require(st in BILL_STATUSES) { "BILLINGCOUNTER_BILL_STATUS_INVALID" }
    return billRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { BillingCounterBillDto.from(it) }
  }

  @Transactional
  fun createBill(
    hospitalId: UUID,
    req: BillingCounterBillRequest,
  ): BillingCounterBillDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val gross = req.grossInr ?: throw IllegalArgumentException("BILLINGCOUNTER_BILL_GROSS_INVALID")
    require(gross >= BigDecimal.ZERO) { "BILLINGCOUNTER_BILL_GROSS_INVALID" }
    val discount = req.discountInr ?: BigDecimal.ZERO
    require(discount >= BigDecimal.ZERO && discount <= gross) { "BILLINGCOUNTER_BILL_DISCOUNT_INVALID" }
    val status = normalized(req.status) ?: "OPEN"
    require(status in BILL_STATUSES) { "BILLINGCOUNTER_BILL_STATUS_INVALID" }
    val saved =
      billRepository.save(
        BillingCounterBill(
          hospitalId = hospitalId,
          patientId = req.patientId,
          visitRef =
            req.visitRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          grossInr = gross,
          discountInr = discount,
          netInr = gross.subtract(discount),
          status = status,
        ),
      )
    if (saved.status == "PAID") publishBillPaid(saved)
    return BillingCounterBillDto.from(saved)
  }

  @Transactional
  fun updateBillStatus(
    id: UUID,
    hospitalId: UUID,
    req: BillingCounterStatusRequest,
  ): BillingCounterBillDto {
    val status = normalized(req.status).orEmpty()
    require(status in BILL_STATUSES) { "BILLINGCOUNTER_BILL_STATUS_INVALID" }
    val bill =
      billRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BILLINGCOUNTER_BILL_NOT_FOUND")
    val wasPaid = bill.status == "PAID"
    bill.status = status
    val saved = billRepository.save(bill)
    if (status == "PAID" && !wasPaid) publishBillPaid(saved)
    return BillingCounterBillDto.from(saved)
  }

  private fun publishBillPaid(bill: BillingCounterBill) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "billingcounter.bill_paid",
        occurredAt = Instant.now(),
        source = "billingcounter",
        entityType = "counter_bill",
        entityId = bill.id,
        hospitalId = bill.hospitalId,
        payload =
          mapOf(
            "billId" to bill.id,
            "patientId" to bill.patientId,
            "visitRef" to bill.visitRef,
            "netInr" to bill.netInr,
            "status" to bill.status,
            "location" to "BILLING_COUNTER",
          ),
      ),
    )
  }

  // --- Split payments ------------------------------------------------------
  @Transactional(readOnly = true)
  fun splitPayments(
    hospitalId: UUID,
    status: String?,
    billId: UUID?,
  ): List<BillingCounterSplitPaymentDto> {
    val st = normalized(status)
    if (st != null) require(st in SPLIT_PAYMENT_STATUSES) { "BILLINGCOUNTER_SPLIT_STATUS_INVALID" }
    return splitPaymentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { billId == null || it.billId == billId }
      .filter { st == null || it.status == st }
      .map { BillingCounterSplitPaymentDto.from(it) }
  }

  @Transactional
  fun createSplitPayment(
    hospitalId: UUID,
    req: BillingCounterSplitPaymentRequest,
  ): BillingCounterSplitPaymentDto {
    val cash = req.cashInr ?: BigDecimal.ZERO
    val upi = req.upiInr ?: BigDecimal.ZERO
    val card = req.cardInr ?: BigDecimal.ZERO
    require(cash >= BigDecimal.ZERO && upi >= BigDecimal.ZERO && card >= BigDecimal.ZERO) { "BILLINGCOUNTER_SPLIT_AMOUNT_INVALID" }
    val total = cash.add(upi).add(card)
    require(total > BigDecimal.ZERO) { "BILLINGCOUNTER_SPLIT_TOTAL_INVALID" }
    val status = normalized(req.status) ?: "COMPLETED"
    require(status in SPLIT_PAYMENT_STATUSES) { "BILLINGCOUNTER_SPLIT_STATUS_INVALID" }
    req.billId?.let { findBill(hospitalId, it) }
    val receiptRef =
      req.receiptRef
        ?.trim()
        ?.take(120)
        ?.ifEmpty { null }
        ?: if (status == "COMPLETED") "RCPT-${UUID.randomUUID().toString().take(8).uppercase()}" else null
    val saved =
      splitPaymentRepository.save(
        BillingCounterSplitPayment(
          hospitalId = hospitalId,
          billId = req.billId,
          cashInr = cash,
          upiInr = upi,
          cardInr = card,
          totalPaidInr = total,
          receiptRef = receiptRef,
          status = status,
          paidAt = if (status == "COMPLETED") Instant.now() else null,
        ),
      )
    return BillingCounterSplitPaymentDto.from(saved)
  }

  // --- Estimates -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun estimates(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<BillingCounterEstimateDto> {
    val st = normalized(status)
    if (st != null) require(st in ESTIMATE_STATUSES) { "BILLINGCOUNTER_ESTIMATE_STATUS_INVALID" }
    return estimateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { BillingCounterEstimateDto.from(it) }
  }

  @Transactional
  fun createEstimate(
    hospitalId: UUID,
    req: BillingCounterEstimateRequest,
  ): BillingCounterEstimateDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val estimated = req.estimatedInr ?: throw IllegalArgumentException("BILLINGCOUNTER_ESTIMATE_AMOUNT_INVALID")
    require(estimated >= BigDecimal.ZERO) { "BILLINGCOUNTER_ESTIMATE_AMOUNT_INVALID" }
    val status = normalized(req.status) ?: "ISSUED"
    require(status in ESTIMATE_STATUSES) { "BILLINGCOUNTER_ESTIMATE_STATUS_INVALID" }
    val saved =
      estimateRepository.save(
        BillingCounterEstimate(
          hospitalId = hospitalId,
          patientId = req.patientId,
          packageName =
            req.packageName
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          estimatedInr = estimated,
          status = status,
          validUntil = req.validUntil,
        ),
      )
    return BillingCounterEstimateDto.from(saved)
  }

  @Transactional
  fun updateEstimateStatus(
    id: UUID,
    hospitalId: UUID,
    req: BillingCounterStatusRequest,
  ): BillingCounterEstimateDto {
    val status = normalized(req.status).orEmpty()
    require(status in ESTIMATE_STATUSES) { "BILLINGCOUNTER_ESTIMATE_STATUS_INVALID" }
    val estimate =
      estimateRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BILLINGCOUNTER_ESTIMATE_NOT_FOUND")
    estimate.status = status
    return BillingCounterEstimateDto.from(estimateRepository.save(estimate))
  }

  // --- Refund & waiver requests -------------------------------------------
  @Transactional(readOnly = true)
  fun refundWaivers(
    hospitalId: UUID,
    status: String?,
    requestType: String?,
    billId: UUID?,
    patientId: UUID?,
  ): List<BillingCounterRefundWaiverDto> {
    val st = normalized(status)
    if (st != null) require(st in REFUND_STATUSES) { "BILLINGCOUNTER_REFUND_STATUS_INVALID" }
    val type = normalized(requestType)
    if (type != null) require(type in REFUND_TYPES) { "BILLINGCOUNTER_REFUND_TYPE_INVALID" }
    return refundWaiverRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { billId == null || it.billId == billId }
      .filter { patientId == null || it.patientId == patientId }
      .filter { type == null || it.requestType == type }
      .filter { st == null || it.status == st }
      .map { BillingCounterRefundWaiverDto.from(it) }
  }

  @Transactional
  fun createRefundWaiver(
    hospitalId: UUID,
    req: BillingCounterRefundWaiverRequestDto,
  ): BillingCounterRefundWaiverDto {
    req.billId?.let { findBill(hospitalId, it) }
    req.patientId?.let { findPatient(hospitalId, it) }
    val type = normalized(req.requestType).orEmpty()
    require(type in REFUND_TYPES) { "BILLINGCOUNTER_REFUND_TYPE_INVALID" }
    val amount = req.amountInr ?: throw IllegalArgumentException("BILLINGCOUNTER_REFUND_AMOUNT_INVALID")
    require(amount >= BigDecimal.ZERO) { "BILLINGCOUNTER_REFUND_AMOUNT_INVALID" }
    val saved =
      refundWaiverRepository.save(
        BillingCounterRefundWaiverRequest(
          hospitalId = hospitalId,
          billId = req.billId,
          patientId = req.patientId,
          requestType = type,
          amountInr = amount,
          reason =
            req.reason
              ?.trim()
              ?.ifEmpty { null },
          status = "REQUESTED",
        ),
      )
    return BillingCounterRefundWaiverDto.from(saved)
  }

  @Transactional
  fun updateRefundWaiverStatus(
    id: UUID,
    hospitalId: UUID,
    req: BillingCounterRefundStatusRequest,
  ): BillingCounterRefundWaiverDto {
    val status = normalized(req.status).orEmpty()
    require(status in REFUND_STATUSES) { "BILLINGCOUNTER_REFUND_STATUS_INVALID" }
    val request =
      refundWaiverRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BILLINGCOUNTER_REFUND_NOT_FOUND")
    when (status) {
      "APPROVED" -> {
        val approver = req.approvedBy ?: throw IllegalArgumentException("BILLINGCOUNTER_APPROVED_BY_REQUIRED")
        request.approvedBy = approver
        request.approvedAt = Instant.now()
      }

      "PAID" -> {
        req.approvedBy?.let { request.approvedBy = it }
        if (request.approvedAt == null && request.approvedBy != null) request.approvedAt = Instant.now()
      }

      else -> {
        request.approvedBy = null
        request.approvedAt = null
      }
    }
    request.status = status
    return BillingCounterRefundWaiverDto.from(refundWaiverRepository.save(request))
  }

  // --- Cash handovers ------------------------------------------------------
  @Transactional(readOnly = true)
  fun cashHandovers(
    hospitalId: UUID,
    status: String?,
    shiftCode: String?,
  ): List<BillingCounterCashHandoverDto> {
    val st = normalized(status)
    if (st != null) require(st in HANDOVER_STATUSES) { "BILLINGCOUNTER_HANDOVER_STATUS_INVALID" }
    val shift = shiftCode?.trim()?.ifEmpty { null }
    return cashHandoverRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { shift == null || it.shiftCode.equals(shift, ignoreCase = true) }
      .filter { st == null || it.status == st }
      .map { BillingCounterCashHandoverDto.from(it) }
  }

  @Transactional
  fun createCashHandover(
    hospitalId: UUID,
    req: BillingCounterCashHandoverRequest,
  ): BillingCounterCashHandoverDto {
    val cashierName = req.cashierName?.trim().orEmpty()
    require(cashierName.isNotEmpty() && cashierName.length <= 160) { "BILLINGCOUNTER_HANDOVER_CASHIER_REQUIRED" }
    val shiftCode = req.shiftCode?.trim().orEmpty()
    require(shiftCode.isNotEmpty() && shiftCode.length <= 40) { "BILLINGCOUNTER_HANDOVER_SHIFT_REQUIRED" }
    val expected = req.expectedCashInr ?: throw IllegalArgumentException("BILLINGCOUNTER_HANDOVER_EXPECTED_INVALID")
    require(expected >= BigDecimal.ZERO) { "BILLINGCOUNTER_HANDOVER_EXPECTED_INVALID" }
    val counted = req.countedCashInr
    if (counted != null) require(counted >= BigDecimal.ZERO) { "BILLINGCOUNTER_HANDOVER_COUNTED_INVALID" }
    val status = normalized(req.status) ?: "OPEN"
    require(status in HANDOVER_STATUSES) { "BILLINGCOUNTER_HANDOVER_STATUS_INVALID" }
    if (status == "VARIANCE") require(counted != null) { "BILLINGCOUNTER_HANDOVER_COUNTED_REQUIRED" }
    val saved =
      cashHandoverRepository.save(
        BillingCounterCashHandover(
          hospitalId = hospitalId,
          cashierName = cashierName,
          shiftCode = shiftCode,
          expectedCashInr = expected,
          countedCashInr = counted,
          varianceInr = counted?.subtract(expected),
          status = status,
          closedAt = if (status == "CLOSED" || status == "VARIANCE") Instant.now() else null,
        ),
      )
    if (saved.status == "VARIANCE") publishCashVariance(saved)
    return BillingCounterCashHandoverDto.from(saved)
  }

  @Transactional
  fun updateCashHandoverStatus(
    id: UUID,
    hospitalId: UUID,
    req: BillingCounterHandoverStatusRequest,
  ): BillingCounterCashHandoverDto {
    val status = normalized(req.status).orEmpty()
    require(status in HANDOVER_STATUSES) { "BILLINGCOUNTER_HANDOVER_STATUS_INVALID" }
    val handover =
      cashHandoverRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BILLINGCOUNTER_HANDOVER_NOT_FOUND")
    req.countedCashInr?.let {
      require(it >= BigDecimal.ZERO) { "BILLINGCOUNTER_HANDOVER_COUNTED_INVALID" }
      handover.countedCashInr = it
    }
    if (status == "VARIANCE") require(handover.countedCashInr != null) { "BILLINGCOUNTER_HANDOVER_COUNTED_REQUIRED" }
    handover.countedCashInr?.let { handover.varianceInr = it.subtract(handover.expectedCashInr) }
    val wasVariance = handover.status == "VARIANCE"
    handover.status = status
    handover.closedAt = if (status == "OPEN") null else Instant.now()
    val saved = cashHandoverRepository.save(handover)
    if (status == "VARIANCE" && !wasVariance) publishCashVariance(saved)
    return BillingCounterCashHandoverDto.from(saved)
  }

  private fun publishCashVariance(handover: BillingCounterCashHandover) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "billingcounter.cash_variance",
        occurredAt = Instant.now(),
        source = "billingcounter",
        entityType = "cash_handover",
        entityId = handover.id,
        hospitalId = handover.hospitalId,
        payload =
          mapOf(
            "handoverId" to handover.id,
            "cashierName" to handover.cashierName,
            "shiftCode" to handover.shiftCode,
            "expectedCashInr" to handover.expectedCashInr,
            "countedCashInr" to handover.countedCashInr,
            "varianceInr" to handover.varianceInr,
            "status" to handover.status,
            "location" to "BILLING_COUNTER",
          ),
      ),
    )
  }

  // --- Counter prints ------------------------------------------------------
  @Transactional(readOnly = true)
  fun prints(
    hospitalId: UUID,
    status: String?,
    printType: String?,
    billId: UUID?,
  ): List<BillingCounterPrintDto> {
    val st = normalized(status)
    if (st != null) require(st in PRINT_STATUSES) { "BILLINGCOUNTER_PRINT_STATUS_INVALID" }
    val type = normalized(printType)
    if (type != null) require(type in PRINT_TYPES) { "BILLINGCOUNTER_PRINT_TYPE_INVALID" }
    return printRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { billId == null || it.billId == billId }
      .filter { type == null || it.printType == type }
      .filter { st == null || it.status == st }
      .map { BillingCounterPrintDto.from(it) }
  }

  @Transactional
  fun createPrint(
    hospitalId: UUID,
    req: BillingCounterPrintRequest,
  ): BillingCounterPrintDto {
    req.billId?.let { findBill(hospitalId, it) }
    val type = normalized(req.printType).orEmpty()
    require(type in PRINT_TYPES) { "BILLINGCOUNTER_PRINT_TYPE_INVALID" }
    val status = normalized(req.status) ?: "QUEUED"
    require(status in PRINT_STATUSES) { "BILLINGCOUNTER_PRINT_STATUS_INVALID" }
    val saved =
      printRepository.save(
        BillingCounterPrint(
          hospitalId = hospitalId,
          billId = req.billId,
          printType = type,
          status = status,
          printedAt = if (status == "PRINTED") Instant.now() else null,
        ),
      )
    return BillingCounterPrintDto.from(saved)
  }

  @Transactional
  fun updatePrintStatus(
    id: UUID,
    hospitalId: UUID,
    req: BillingCounterPrintStatusRequest,
  ): BillingCounterPrintDto {
    val status = normalized(req.status).orEmpty()
    require(status in PRINT_STATUSES) { "BILLINGCOUNTER_PRINT_STATUS_INVALID" }
    val print =
      printRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BILLINGCOUNTER_PRINT_NOT_FOUND")
    print.status = status
    if (status == "PRINTED") {
      print.printedAt = req.printedAt ?: Instant.now()
    } else if (req.printedAt != null) {
      print.printedAt = req.printedAt
    }
    return BillingCounterPrintDto.from(printRepository.save(print))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val bills = billRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val payments = splitPaymentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val estimates = estimateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val refunds = refundWaiverRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val handovers = cashHandoverRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val prints = printRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val collectedInr =
      payments
        .filter { it.status == "COMPLETED" }
        .fold(BigDecimal.ZERO) { acc, payment -> acc.add(payment.totalPaidInr) }
    return mapOf(
      "openBills" to bills.count { it.status == "OPEN" },
      "paidBills" to bills.count { it.status == "PAID" },
      "completedSplitPayments" to payments.count { it.status == "COMPLETED" },
      "collectedInr" to collectedInr,
      "issuedEstimates" to estimates.count { it.status == "ISSUED" },
      "pendingRefundWaivers" to refunds.count { it.status == "REQUESTED" },
      "openCashHandovers" to handovers.count { it.status == "OPEN" },
      "cashVarianceHandovers" to handovers.count { it.status == "VARIANCE" },
      "queuedPrints" to prints.count { it.status == "QUEUED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("BILLINGCOUNTER_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "BILLINGCOUNTER_PATIENT_NOT_FOUND" }
    return patient
  }

  private fun findBill(
    hospitalId: UUID,
    billId: UUID,
  ): BillingCounterBill =
    billRepository.findByIdAndHospitalId(billId, hospitalId)
      ?: throw IllegalArgumentException("BILLINGCOUNTER_BILL_NOT_FOUND")
}
