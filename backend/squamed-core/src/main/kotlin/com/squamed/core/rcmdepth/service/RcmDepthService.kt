package com.squamed.core.rcmdepth.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.rcmdepth.api.RcmDepthApprovalStatusRequest
import com.squamed.core.rcmdepth.api.RcmDepthCashierShiftDto
import com.squamed.core.rcmdepth.api.RcmDepthCashierShiftRequest
import com.squamed.core.rcmdepth.api.RcmDepthCashierShiftStatusRequest
import com.squamed.core.rcmdepth.api.RcmDepthCostAllocationDto
import com.squamed.core.rcmdepth.api.RcmDepthCostAllocationRequest
import com.squamed.core.rcmdepth.api.RcmDepthDoctorPayoutDto
import com.squamed.core.rcmdepth.api.RcmDepthDoctorPayoutRequest
import com.squamed.core.rcmdepth.api.RcmDepthEstimateDto
import com.squamed.core.rcmdepth.api.RcmDepthEstimateRequest
import com.squamed.core.rcmdepth.api.RcmDepthEstimateStatusRequest
import com.squamed.core.rcmdepth.api.RcmDepthGstExportDto
import com.squamed.core.rcmdepth.api.RcmDepthGstExportRequest
import com.squamed.core.rcmdepth.api.RcmDepthGstExportStatusRequest
import com.squamed.core.rcmdepth.api.RcmDepthReconciliationDto
import com.squamed.core.rcmdepth.api.RcmDepthReconciliationRequest
import com.squamed.core.rcmdepth.api.RcmDepthReconciliationStatusRequest
import com.squamed.core.rcmdepth.api.RcmDepthRefundDto
import com.squamed.core.rcmdepth.api.RcmDepthRefundRequestDto
import com.squamed.core.rcmdepth.api.RcmDepthStatusRequest
import com.squamed.core.rcmdepth.api.RcmDepthWaiverDto
import com.squamed.core.rcmdepth.api.RcmDepthWaiverRequestDto
import com.squamed.core.rcmdepth.domain.RcmDepthCashierShift
import com.squamed.core.rcmdepth.domain.RcmDepthCostAllocation
import com.squamed.core.rcmdepth.domain.RcmDepthDailyReconciliation
import com.squamed.core.rcmdepth.domain.RcmDepthDoctorPayout
import com.squamed.core.rcmdepth.domain.RcmDepthGstInvoiceExport
import com.squamed.core.rcmdepth.domain.RcmDepthPatientEstimate
import com.squamed.core.rcmdepth.domain.RcmDepthRefundRequest
import com.squamed.core.rcmdepth.domain.RcmDepthWaiverRequest
import com.squamed.core.rcmdepth.repository.RcmDepthCashierShiftRepository
import com.squamed.core.rcmdepth.repository.RcmDepthCostAllocationRepository
import com.squamed.core.rcmdepth.repository.RcmDepthDailyReconciliationRepository
import com.squamed.core.rcmdepth.repository.RcmDepthDoctorPayoutRepository
import com.squamed.core.rcmdepth.repository.RcmDepthGstInvoiceExportRepository
import com.squamed.core.rcmdepth.repository.RcmDepthPatientEstimateRepository
import com.squamed.core.rcmdepth.repository.RcmDepthRefundRequestRepository
import com.squamed.core.rcmdepth.repository.RcmDepthWaiverRequestRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class RcmDepthService(
  private val estimateRepository: RcmDepthPatientEstimateRepository,
  private val cashierShiftRepository: RcmDepthCashierShiftRepository,
  private val refundRepository: RcmDepthRefundRequestRepository,
  private val waiverRepository: RcmDepthWaiverRequestRepository,
  private val gstExportRepository: RcmDepthGstInvoiceExportRepository,
  private val payoutRepository: RcmDepthDoctorPayoutRepository,
  private val costAllocationRepository: RcmDepthCostAllocationRepository,
  private val reconciliationRepository: RcmDepthDailyReconciliationRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ESTIMATE_STATUSES = setOf("ISSUED", "ACCEPTED", "EXPIRED")
    val CASHIER_SHIFT_STATUSES = setOf("OPEN", "CLOSED", "RECONCILED")
    val REFUND_STATUSES = setOf("REQUESTED", "APPROVED", "REJECTED", "PAID")
    val WAIVER_STATUSES = setOf("REQUESTED", "APPROVED", "REJECTED")
    val WAIVER_CATEGORIES = setOf("CHARITY", "WAIVER", "DISCOUNT")
    val GST_STATUSES = setOf("PENDING", "EXPORTED", "FAILED")
    val PAYOUT_STATUSES = setOf("DRAFT", "APPROVED", "PAID")
    val COST_STATUSES = setOf("DRAFT", "ALLOCATED")
    val RECONCILIATION_STATUSES = setOf("OPEN", "RECONCILED", "VARIANCE")
  }

  // --- Estimates -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun estimates(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<RcmDepthEstimateDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in ESTIMATE_STATUSES) { "RCMDEPTH_ESTIMATE_STATUS_INVALID" }
    return estimateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { RcmDepthEstimateDto.from(it) }
  }

  @Transactional
  fun createEstimate(
    hospitalId: UUID,
    req: RcmDepthEstimateRequest,
  ): RcmDepthEstimateDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("RCMDEPTH_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val amount = req.estimatedAmountInr ?: throw IllegalArgumentException("RCMDEPTH_AMOUNT_REQUIRED")
    require(amount >= BigDecimal.ZERO) { "RCMDEPTH_AMOUNT_INVALID" }
    val saved =
      estimateRepository.save(
        RcmDepthPatientEstimate(
          hospitalId = hospitalId,
          patientId = patientId,
          packageName =
            req.packageName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          estimatedAmountInr = amount,
          status = "ISSUED",
          validUntil = req.validUntil,
        ),
      )
    return RcmDepthEstimateDto.from(saved)
  }

  @Transactional
  fun updateEstimateStatus(
    id: UUID,
    hospitalId: UUID,
    req: RcmDepthEstimateStatusRequest,
  ): RcmDepthEstimateDto {
    val status = normalizeStatus(req.status, "RCMDEPTH_ESTIMATE_STATUS_INVALID")
    require(status in ESTIMATE_STATUSES) { "RCMDEPTH_ESTIMATE_STATUS_INVALID" }
    val estimate =
      estimateRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMDEPTH_ESTIMATE_NOT_FOUND")
    estimate.status = status
    return RcmDepthEstimateDto.from(estimateRepository.save(estimate))
  }

  // --- Cashier shifts ------------------------------------------------------
  @Transactional(readOnly = true)
  fun cashierShifts(
    hospitalId: UUID,
    status: String?,
  ): List<RcmDepthCashierShiftDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in CASHIER_SHIFT_STATUSES) { "RCMDEPTH_SHIFT_STATUS_INVALID" }
    return cashierShiftRepository
      .findByHospitalIdOrderByOpenedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { RcmDepthCashierShiftDto.from(it) }
  }

  @Transactional
  fun createCashierShift(
    hospitalId: UUID,
    req: RcmDepthCashierShiftRequest,
  ): RcmDepthCashierShiftDto {
    val cashierName = requiredText(req.cashierName, 160, "RCMDEPTH_CASHIER_NAME_INVALID")
    val shiftCode = requiredText(req.shiftCode, 40, "RCMDEPTH_SHIFT_CODE_INVALID")
    val opening = req.openingCashInr ?: throw IllegalArgumentException("RCMDEPTH_OPENING_CASH_REQUIRED")
    require(opening >= BigDecimal.ZERO) { "RCMDEPTH_AMOUNT_INVALID" }
    val saved =
      cashierShiftRepository.save(
        RcmDepthCashierShift(
          hospitalId = hospitalId,
          cashierName = cashierName,
          shiftCode = shiftCode,
          openingCashInr = opening,
          status = "OPEN",
          openedAt = Instant.now(),
        ),
      )
    return RcmDepthCashierShiftDto.from(saved)
  }

  @Transactional
  fun updateCashierShiftStatus(
    id: UUID,
    hospitalId: UUID,
    req: RcmDepthCashierShiftStatusRequest,
  ): RcmDepthCashierShiftDto {
    val status = normalizeStatus(req.status, "RCMDEPTH_SHIFT_STATUS_INVALID")
    require(status in CASHIER_SHIFT_STATUSES) { "RCMDEPTH_SHIFT_STATUS_INVALID" }
    val shift =
      cashierShiftRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMDEPTH_SHIFT_NOT_FOUND")
    req.closingCashInr?.let {
      require(it >= BigDecimal.ZERO) { "RCMDEPTH_AMOUNT_INVALID" }
      shift.closingCashInr = it
    }
    shift.status = status
    if (status != "OPEN" && shift.closedAt == null) shift.closedAt = Instant.now()
    if (status == "OPEN") shift.closedAt = null
    return RcmDepthCashierShiftDto.from(cashierShiftRepository.save(shift))
  }

  // --- Refunds -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun refunds(
    hospitalId: UUID,
    status: String?,
  ): List<RcmDepthRefundDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in REFUND_STATUSES) { "RCMDEPTH_REFUND_STATUS_INVALID" }
    return refundRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { RcmDepthRefundDto.from(it) }
  }

  @Transactional
  fun createRefund(
    hospitalId: UUID,
    req: RcmDepthRefundRequestDto,
  ): RcmDepthRefundDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val amount = req.amountInr ?: throw IllegalArgumentException("RCMDEPTH_AMOUNT_REQUIRED")
    require(amount >= BigDecimal.ZERO) { "RCMDEPTH_AMOUNT_INVALID" }
    val saved =
      refundRepository.save(
        RcmDepthRefundRequest(
          hospitalId = hospitalId,
          patientId = req.patientId,
          invoiceRef =
            req.invoiceRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          amountInr = amount,
          reason =
            req.reason
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
          status = "REQUESTED",
        ),
      )
    return RcmDepthRefundDto.from(saved)
  }

  @Transactional
  fun updateRefundStatus(
    id: UUID,
    hospitalId: UUID,
    req: RcmDepthApprovalStatusRequest,
  ): RcmDepthRefundDto {
    val status = normalizeStatus(req.status, "RCMDEPTH_REFUND_STATUS_INVALID")
    require(status in REFUND_STATUSES) { "RCMDEPTH_REFUND_STATUS_INVALID" }
    val refund =
      refundRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMDEPTH_REFUND_NOT_FOUND")
    if (status == "APPROVED" || status == "REJECTED") {
      val approvedBy = req.approvedBy ?: throw IllegalArgumentException("RCMDEPTH_APPROVER_REQUIRED")
      refund.approvedBy = approvedBy
      refund.approvedAt = Instant.now()
    }
    val wasApproved = refund.status == "APPROVED"
    refund.status = status
    val saved = refundRepository.save(refund)
    if (status == "APPROVED" && !wasApproved) {
      publish(
        "rcmdepth.refund_approved",
        "refund_request",
        saved.id,
        hospitalId,
        mapOf(
          "refundId" to saved.id,
          "patientId" to saved.patientId,
          "invoiceRef" to saved.invoiceRef,
          "amountInr" to saved.amountInr,
          "approvedBy" to saved.approvedBy,
          "status" to saved.status,
        ),
      )
    }
    return RcmDepthRefundDto.from(saved)
  }

  // --- Waivers -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun waivers(
    hospitalId: UUID,
    status: String?,
  ): List<RcmDepthWaiverDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in WAIVER_STATUSES) { "RCMDEPTH_WAIVER_STATUS_INVALID" }
    return waiverRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { RcmDepthWaiverDto.from(it) }
  }

  @Transactional
  fun createWaiver(
    hospitalId: UUID,
    req: RcmDepthWaiverRequestDto,
  ): RcmDepthWaiverDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val amount = req.amountInr ?: throw IllegalArgumentException("RCMDEPTH_AMOUNT_REQUIRED")
    require(amount >= BigDecimal.ZERO) { "RCMDEPTH_AMOUNT_INVALID" }
    val category = normalizeStatus(req.category, "RCMDEPTH_WAIVER_CATEGORY_INVALID")
    require(category in WAIVER_CATEGORIES) { "RCMDEPTH_WAIVER_CATEGORY_INVALID" }
    val saved =
      waiverRepository.save(
        RcmDepthWaiverRequest(
          hospitalId = hospitalId,
          patientId = req.patientId,
          invoiceRef =
            req.invoiceRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          amountInr = amount,
          category = category,
          reason =
            req.reason
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
          status = "REQUESTED",
        ),
      )
    return RcmDepthWaiverDto.from(saved)
  }

  @Transactional
  fun updateWaiverStatus(
    id: UUID,
    hospitalId: UUID,
    req: RcmDepthApprovalStatusRequest,
  ): RcmDepthWaiverDto {
    val status = normalizeStatus(req.status, "RCMDEPTH_WAIVER_STATUS_INVALID")
    require(status in WAIVER_STATUSES) { "RCMDEPTH_WAIVER_STATUS_INVALID" }
    val waiver =
      waiverRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMDEPTH_WAIVER_NOT_FOUND")
    if (status == "APPROVED" || status == "REJECTED") {
      val approvedBy = req.approvedBy ?: throw IllegalArgumentException("RCMDEPTH_APPROVER_REQUIRED")
      waiver.approvedBy = approvedBy
      waiver.approvedAt = Instant.now()
    }
    waiver.status = status
    return RcmDepthWaiverDto.from(waiverRepository.save(waiver))
  }

  // --- GST exports ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun gstExports(
    hospitalId: UUID,
    status: String?,
  ): List<RcmDepthGstExportDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in GST_STATUSES) { "RCMDEPTH_GST_STATUS_INVALID" }
    return gstExportRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { RcmDepthGstExportDto.from(it) }
  }

  @Transactional
  fun createGstExport(
    hospitalId: UUID,
    req: RcmDepthGstExportRequest,
  ): RcmDepthGstExportDto {
    val invoiceRef = requiredText(req.invoiceRef, 120, "RCMDEPTH_INVOICE_REF_INVALID")
    val taxable = req.taxableInr ?: throw IllegalArgumentException("RCMDEPTH_TAXABLE_REQUIRED")
    val gst = req.gstInr ?: throw IllegalArgumentException("RCMDEPTH_GST_REQUIRED")
    require(taxable >= BigDecimal.ZERO && gst >= BigDecimal.ZERO) { "RCMDEPTH_AMOUNT_INVALID" }
    val saved =
      gstExportRepository.save(
        RcmDepthGstInvoiceExport(
          hospitalId = hospitalId,
          invoiceRef = invoiceRef,
          hsnSac =
            req.hsnSac
              ?.trim()
              ?.take(20)
              ?.ifEmpty { null },
          taxableInr = taxable,
          gstInr = gst,
          status = "PENDING",
        ),
      )
    return RcmDepthGstExportDto.from(saved)
  }

  @Transactional
  fun updateGstExportStatus(
    id: UUID,
    hospitalId: UUID,
    req: RcmDepthGstExportStatusRequest,
  ): RcmDepthGstExportDto {
    val status = normalizeStatus(req.status, "RCMDEPTH_GST_STATUS_INVALID")
    require(status in GST_STATUSES) { "RCMDEPTH_GST_STATUS_INVALID" }
    val export =
      gstExportRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMDEPTH_GST_NOT_FOUND")
    if (status == "EXPORTED") {
      val irn =
        req.irn
          ?.trim()
          ?.take(120)
          ?.ifEmpty { null } ?: throw IllegalArgumentException("RCMDEPTH_GST_IRN_REQUIRED")
      export.irn = irn
      export.exportedAt = Instant.now()
    } else if (req.irn != null) {
      export.irn =
        req.irn
          .trim()
          .take(120)
          .ifEmpty { null }
    }
    export.status = status
    val saved = gstExportRepository.save(export)
    if (status == "EXPORTED") {
      publish(
        "rcmdepth.gst_exported",
        "gst_invoice_export",
        saved.id,
        hospitalId,
        mapOf(
          "gstExportId" to saved.id,
          "invoiceRef" to saved.invoiceRef,
          "hsnSac" to saved.hsnSac,
          "taxableInr" to saved.taxableInr,
          "gstInr" to saved.gstInr,
          "irn" to saved.irn,
          "status" to saved.status,
        ),
      )
    }
    return RcmDepthGstExportDto.from(saved)
  }

  // --- Doctor payouts ------------------------------------------------------
  @Transactional(readOnly = true)
  fun doctorPayouts(
    hospitalId: UUID,
    status: String?,
  ): List<RcmDepthDoctorPayoutDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in PAYOUT_STATUSES) { "RCMDEPTH_PAYOUT_STATUS_INVALID" }
    return payoutRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { RcmDepthDoctorPayoutDto.from(it) }
  }

  @Transactional
  fun createDoctorPayout(
    hospitalId: UUID,
    req: RcmDepthDoctorPayoutRequest,
  ): RcmDepthDoctorPayoutDto {
    val doctorName = requiredText(req.doctorName, 160, "RCMDEPTH_DOCTOR_NAME_INVALID")
    val period = requiredText(req.period, 40, "RCMDEPTH_PERIOD_INVALID")
    val gross = req.grossInr ?: throw IllegalArgumentException("RCMDEPTH_GROSS_REQUIRED")
    val tds = req.tdsInr ?: BigDecimal.ZERO
    require(gross >= BigDecimal.ZERO && tds >= BigDecimal.ZERO) { "RCMDEPTH_AMOUNT_INVALID" }
    val net = req.netInr ?: (gross - tds)
    require(net >= BigDecimal.ZERO) { "RCMDEPTH_AMOUNT_INVALID" }
    val saved =
      payoutRepository.save(
        RcmDepthDoctorPayout(
          hospitalId = hospitalId,
          doctorName = doctorName,
          period = period,
          grossInr = gross,
          tdsInr = tds,
          netInr = net,
          status = "DRAFT",
        ),
      )
    return RcmDepthDoctorPayoutDto.from(saved)
  }

  @Transactional
  fun updateDoctorPayoutStatus(
    id: UUID,
    hospitalId: UUID,
    req: RcmDepthApprovalStatusRequest,
  ): RcmDepthDoctorPayoutDto {
    val status = normalizeStatus(req.status, "RCMDEPTH_PAYOUT_STATUS_INVALID")
    require(status in PAYOUT_STATUSES) { "RCMDEPTH_PAYOUT_STATUS_INVALID" }
    val payout =
      payoutRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMDEPTH_PAYOUT_NOT_FOUND")
    if (status == "APPROVED") {
      val approvedBy = req.approvedBy ?: throw IllegalArgumentException("RCMDEPTH_APPROVER_REQUIRED")
      payout.approvedBy = approvedBy
      payout.approvedAt = Instant.now()
    } else if (req.approvedBy != null && payout.approvedBy == null) {
      payout.approvedBy = req.approvedBy
      payout.approvedAt = Instant.now()
    }
    val wasApproved = payout.status == "APPROVED" || payout.status == "PAID"
    payout.status = status
    val saved = payoutRepository.save(payout)
    if (status == "APPROVED" && !wasApproved) {
      publish(
        "rcmdepth.payout_approved",
        "doctor_payout",
        saved.id,
        hospitalId,
        mapOf(
          "payoutId" to saved.id,
          "doctorName" to saved.doctorName,
          "period" to saved.period,
          "grossInr" to saved.grossInr,
          "tdsInr" to saved.tdsInr,
          "netInr" to saved.netInr,
          "approvedBy" to saved.approvedBy,
          "status" to saved.status,
        ),
      )
    }
    return RcmDepthDoctorPayoutDto.from(saved)
  }

  // --- Cost allocations ----------------------------------------------------
  @Transactional(readOnly = true)
  fun costAllocations(
    hospitalId: UUID,
    status: String?,
  ): List<RcmDepthCostAllocationDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in COST_STATUSES) { "RCMDEPTH_COST_STATUS_INVALID" }
    return costAllocationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { RcmDepthCostAllocationDto.from(it) }
  }

  @Transactional
  fun createCostAllocation(
    hospitalId: UUID,
    req: RcmDepthCostAllocationRequest,
  ): RcmDepthCostAllocationDto {
    val costCenter = requiredText(req.costCenter, 160, "RCMDEPTH_COST_CENTER_INVALID")
    val period = requiredText(req.period, 40, "RCMDEPTH_PERIOD_INVALID")
    val total = req.totalCostInr ?: throw IllegalArgumentException("RCMDEPTH_TOTAL_COST_REQUIRED")
    require(total >= BigDecimal.ZERO) { "RCMDEPTH_AMOUNT_INVALID" }
    val saved =
      costAllocationRepository.save(
        RcmDepthCostAllocation(
          hospitalId = hospitalId,
          costCenter = costCenter,
          period = period,
          totalCostInr = total,
          allocationBasis =
            req.allocationBasis
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = "DRAFT",
        ),
      )
    return RcmDepthCostAllocationDto.from(saved)
  }

  @Transactional
  fun updateCostAllocationStatus(
    id: UUID,
    hospitalId: UUID,
    req: RcmDepthStatusRequest,
  ): RcmDepthCostAllocationDto {
    val status = normalizeStatus(req.status, "RCMDEPTH_COST_STATUS_INVALID")
    require(status in COST_STATUSES) { "RCMDEPTH_COST_STATUS_INVALID" }
    val allocation =
      costAllocationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMDEPTH_COST_NOT_FOUND")
    allocation.status = status
    return RcmDepthCostAllocationDto.from(costAllocationRepository.save(allocation))
  }

  // --- Daily reconciliation ------------------------------------------------
  @Transactional(readOnly = true)
  fun reconciliations(
    hospitalId: UUID,
    status: String?,
  ): List<RcmDepthReconciliationDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in RECONCILIATION_STATUSES) { "RCMDEPTH_RECONCILIATION_STATUS_INVALID" }
    return reconciliationRepository
      .findByHospitalIdOrderByBusinessDateDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { RcmDepthReconciliationDto.from(it) }
  }

  @Transactional
  fun createReconciliation(
    hospitalId: UUID,
    req: RcmDepthReconciliationRequest,
  ): RcmDepthReconciliationDto {
    val businessDate = req.businessDate ?: throw IllegalArgumentException("RCMDEPTH_BUSINESS_DATE_REQUIRED")
    val cash = req.cashCollectedInr ?: throw IllegalArgumentException("RCMDEPTH_CASH_REQUIRED")
    val stock = req.stockValueInr ?: throw IllegalArgumentException("RCMDEPTH_STOCK_REQUIRED")
    val billed = req.billedInr ?: throw IllegalArgumentException("RCMDEPTH_BILLED_REQUIRED")
    val variance = req.varianceInr ?: (billed - cash)
    require(cash >= BigDecimal.ZERO && stock >= BigDecimal.ZERO && billed >= BigDecimal.ZERO) { "RCMDEPTH_AMOUNT_INVALID" }
    val saved =
      reconciliationRepository.save(
        RcmDepthDailyReconciliation(
          hospitalId = hospitalId,
          businessDate = businessDate,
          cashCollectedInr = cash,
          stockValueInr = stock,
          billedInr = billed,
          varianceInr = variance,
          status = "OPEN",
        ),
      )
    return RcmDepthReconciliationDto.from(saved)
  }

  @Transactional
  fun updateReconciliationStatus(
    id: UUID,
    hospitalId: UUID,
    req: RcmDepthReconciliationStatusRequest,
  ): RcmDepthReconciliationDto {
    val status = normalizeStatus(req.status, "RCMDEPTH_RECONCILIATION_STATUS_INVALID")
    require(status in RECONCILIATION_STATUSES) { "RCMDEPTH_RECONCILIATION_STATUS_INVALID" }
    val reconciliation =
      reconciliationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMDEPTH_RECONCILIATION_NOT_FOUND")
    if (status == "OPEN") {
      reconciliation.closedBy = null
      reconciliation.closedAt = null
    } else {
      val closedBy = req.closedBy ?: throw IllegalArgumentException("RCMDEPTH_CLOSER_REQUIRED")
      reconciliation.closedBy = closedBy
      reconciliation.closedAt = Instant.now()
    }
    reconciliation.status = status
    val saved = reconciliationRepository.save(reconciliation)
    if (status != "OPEN") {
      publish(
        "rcmdepth.reconciliation_closed",
        "daily_reconciliation",
        saved.id,
        hospitalId,
        mapOf(
          "reconciliationId" to saved.id,
          "businessDate" to saved.businessDate,
          "cashCollectedInr" to saved.cashCollectedInr,
          "stockValueInr" to saved.stockValueInr,
          "billedInr" to saved.billedInr,
          "varianceInr" to saved.varianceInr,
          "closedBy" to saved.closedBy,
          "status" to saved.status,
        ),
      )
    }
    return RcmDepthReconciliationDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val estimates = estimateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val shifts = cashierShiftRepository.findByHospitalIdOrderByOpenedAtDesc(hospitalId)
    val refunds = refundRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val waivers = waiverRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val gstExports = gstExportRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val payouts = payoutRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val allocations = costAllocationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val reconciliations = reconciliationRepository.findByHospitalIdOrderByBusinessDateDesc(hospitalId)
    return mapOf(
      "issuedEstimates" to estimates.count { it.status == "ISSUED" },
      "openShifts" to shifts.count { it.status == "OPEN" },
      "pendingRefunds" to refunds.count { it.status == "REQUESTED" },
      "pendingWaivers" to waivers.count { it.status == "REQUESTED" },
      "pendingGstExports" to gstExports.count { it.status == "PENDING" },
      "draftPayouts" to payouts.count { it.status == "DRAFT" },
      "draftCostAllocations" to allocations.count { it.status == "DRAFT" },
      "openReconciliations" to reconciliations.count { it.status == "OPEN" || it.status == "VARIANCE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("RCMDEPTH_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "RCMDEPTH_PATIENT_NOT_FOUND" }
  }

  private fun requiredText(
    raw: String?,
    maxLength: Int,
    code: String,
  ): String {
    val text = raw?.trim().orEmpty()
    require(text.isNotEmpty() && text.length <= maxLength) { code }
    return text
  }

  private fun normalizeStatus(
    raw: String?,
    code: String,
  ): String {
    val status = raw?.trim()?.uppercase().orEmpty()
    require(status.isNotEmpty()) { code }
    return status
  }

  private fun normalizeFilter(raw: String?): String? = raw?.trim()?.uppercase()?.ifEmpty { null }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "rcmdepth",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
