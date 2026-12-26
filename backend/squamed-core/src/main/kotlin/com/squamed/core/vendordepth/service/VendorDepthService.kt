package com.squamed.core.vendordepth.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.vendordepth.api.VendorDepthColdChainDto
import com.squamed.core.vendordepth.api.VendorDepthColdChainRequest
import com.squamed.core.vendordepth.api.VendorDepthColdChainStatusRequest
import com.squamed.core.vendordepth.api.VendorDepthExpiryDto
import com.squamed.core.vendordepth.api.VendorDepthExpiryRequest
import com.squamed.core.vendordepth.api.VendorDepthExpiryStatusRequest
import com.squamed.core.vendordepth.api.VendorDepthForecastDto
import com.squamed.core.vendordepth.api.VendorDepthForecastRequest
import com.squamed.core.vendordepth.api.VendorDepthForecastStatusRequest
import com.squamed.core.vendordepth.api.VendorDepthGrnDto
import com.squamed.core.vendordepth.api.VendorDepthGrnRequest
import com.squamed.core.vendordepth.api.VendorDepthGrnStatusRequest
import com.squamed.core.vendordepth.api.VendorDepthItcDto
import com.squamed.core.vendordepth.api.VendorDepthItcRequest
import com.squamed.core.vendordepth.api.VendorDepthItcStatusRequest
import com.squamed.core.vendordepth.api.VendorDepthPurchaseOrderDto
import com.squamed.core.vendordepth.api.VendorDepthPurchaseOrderRequest
import com.squamed.core.vendordepth.api.VendorDepthPurchaseOrderStatusRequest
import com.squamed.core.vendordepth.api.VendorDepthReturnDto
import com.squamed.core.vendordepth.api.VendorDepthReturnRequest
import com.squamed.core.vendordepth.api.VendorDepthReturnStatusRequest
import com.squamed.core.vendordepth.api.VendorDepthTenderDto
import com.squamed.core.vendordepth.api.VendorDepthTenderRequest
import com.squamed.core.vendordepth.api.VendorDepthTenderStatusRequest
import com.squamed.core.vendordepth.api.VendorDepthVendorDto
import com.squamed.core.vendordepth.api.VendorDepthVendorRequest
import com.squamed.core.vendordepth.api.VendorDepthVendorStatusRequest
import com.squamed.core.vendordepth.domain.VendorDepthColdChainExcursion
import com.squamed.core.vendordepth.domain.VendorDepthExpiryAlert
import com.squamed.core.vendordepth.domain.VendorDepthGemTender
import com.squamed.core.vendordepth.domain.VendorDepthGoodsReceiptNote
import com.squamed.core.vendordepth.domain.VendorDepthItcClaim
import com.squamed.core.vendordepth.domain.VendorDepthPurchaseOrder
import com.squamed.core.vendordepth.domain.VendorDepthPurchaseReturnNote
import com.squamed.core.vendordepth.domain.VendorDepthStockForecast
import com.squamed.core.vendordepth.domain.VendorDepthVendorPortalAccount
import com.squamed.core.vendordepth.repository.VendorDepthColdChainExcursionRepository
import com.squamed.core.vendordepth.repository.VendorDepthExpiryAlertRepository
import com.squamed.core.vendordepth.repository.VendorDepthGemTenderRepository
import com.squamed.core.vendordepth.repository.VendorDepthGoodsReceiptNoteRepository
import com.squamed.core.vendordepth.repository.VendorDepthItcClaimRepository
import com.squamed.core.vendordepth.repository.VendorDepthPurchaseOrderRepository
import com.squamed.core.vendordepth.repository.VendorDepthPurchaseReturnNoteRepository
import com.squamed.core.vendordepth.repository.VendorDepthStockForecastRepository
import com.squamed.core.vendordepth.repository.VendorDepthVendorPortalAccountRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class VendorDepthService(
  private val vendorRepository: VendorDepthVendorPortalAccountRepository,
  private val tenderRepository: VendorDepthGemTenderRepository,
  private val purchaseOrderRepository: VendorDepthPurchaseOrderRepository,
  private val grnRepository: VendorDepthGoodsReceiptNoteRepository,
  private val returnRepository: VendorDepthPurchaseReturnNoteRepository,
  private val itcRepository: VendorDepthItcClaimRepository,
  private val expiryRepository: VendorDepthExpiryAlertRepository,
  private val forecastRepository: VendorDepthStockForecastRepository,
  private val coldChainRepository: VendorDepthColdChainExcursionRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val VENDOR_STATUSES = setOf("PENDING", "APPROVED", "REJECTED", "SUSPENDED")
    val TENDER_STATUSES = setOf("DRAFT", "PUBLISHED", "AWARDED", "CANCELLED")
    val PO_STATUSES = setOf("DRAFT", "APPROVED", "ISSUED", "RECEIVED", "CANCELLED")
    val GRN_STATUSES = setOf("RECEIVED", "VERIFIED", "DISCREPANCY")
    val RETURN_STATUSES = setOf("REQUESTED", "APPROVED", "CREDITED", "REJECTED")
    val ITC_STATUSES = setOf("PENDING", "MATCHED", "MISMATCH", "RECONCILED")
    val EXPIRY_STATUSES = setOf("OPEN", "ACTIONED", "DISCARDED")
    val FORECAST_STATUSES = setOf("GENERATED", "REVIEWED")
    val COLD_CHAIN_STATUSES = setOf("OPEN", "RESOLVED")
  }

  // --- Vendors -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun vendors(
    hospitalId: UUID,
    status: String?,
  ): List<VendorDepthVendorDto> {
    val st = filterStatus(status, VENDOR_STATUSES, "VENDORDEPTH_VENDOR_STATUS_INVALID")
    return vendorRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { VendorDepthVendorDto.from(it) }
  }

  @Transactional
  fun createVendor(
    hospitalId: UUID,
    req: VendorDepthVendorRequest,
  ): VendorDepthVendorDto {
    val saved =
      vendorRepository.save(
        VendorDepthVendorPortalAccount(
          hospitalId = hospitalId,
          vendorName = requireText(req.vendorName, 200, "VENDORDEPTH_VENDOR_NAME_INVALID"),
          gstin = optionalText(req.gstin, 20),
          drugLicenceNo = optionalText(req.drugLicenceNo, 80),
          email = optionalText(req.email, 160),
          status = "PENDING",
        ),
      )
    return VendorDepthVendorDto.from(saved)
  }

  @Transactional
  fun updateVendorStatus(
    id: UUID,
    hospitalId: UUID,
    req: VendorDepthVendorStatusRequest,
  ): VendorDepthVendorDto {
    val status = normalizeStatus(req.status, VENDOR_STATUSES, "VENDORDEPTH_VENDOR_STATUS_INVALID")
    val vendor =
      vendorRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("VENDORDEPTH_VENDOR_NOT_FOUND")
    val previous = vendor.status
    if (status == "APPROVED") {
      val approvedBy =
        req.approvedBy
          ?: throw IllegalArgumentException("VENDORDEPTH_VENDOR_APPROVED_BY_REQUIRED")
      vendor.approvedBy = approvedBy
      vendor.approvedAt = vendor.approvedAt ?: Instant.now()
    } else {
      req.approvedBy?.let { vendor.approvedBy = it }
    }
    vendor.status = status
    val saved = vendorRepository.save(vendor)
    if (status == "APPROVED" && previous != "APPROVED") publishVendorApproved(saved)
    return VendorDepthVendorDto.from(saved)
  }

  private fun publishVendorApproved(vendor: VendorDepthVendorPortalAccount) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "vendordepth.vendor_approved",
        occurredAt = Instant.now(),
        source = "vendordepth",
        entityType = "vendor_portal_account",
        entityId = vendor.id,
        hospitalId = vendor.hospitalId,
        payload =
          mapOf(
            "vendorId" to vendor.id,
            "vendorName" to vendor.vendorName,
            "status" to vendor.status,
            "approvedBy" to vendor.approvedBy,
            "location" to "VENDOR_DEPTH",
          ),
      ),
    )
  }

  // --- GeM Tenders ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun gemTenders(
    hospitalId: UUID,
    status: String?,
  ): List<VendorDepthTenderDto> {
    val st = filterStatus(status, TENDER_STATUSES, "VENDORDEPTH_TENDER_STATUS_INVALID")
    return tenderRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { VendorDepthTenderDto.from(it) }
  }

  @Transactional
  fun createTender(
    hospitalId: UUID,
    req: VendorDepthTenderRequest,
  ): VendorDepthTenderDto {
    val estimatedValue =
      req.estimatedValueInr ?: throw IllegalArgumentException("VENDORDEPTH_TENDER_VALUE_REQUIRED")
    require(estimatedValue >= BigDecimal.ZERO) { "VENDORDEPTH_TENDER_VALUE_INVALID" }
    val saved =
      tenderRepository.save(
        VendorDepthGemTender(
          hospitalId = hospitalId,
          gemRef = requireText(req.gemRef, 120, "VENDORDEPTH_TENDER_REF_INVALID"),
          title = requireText(req.title, 300, "VENDORDEPTH_TENDER_TITLE_INVALID"),
          category = optionalText(req.category, 120),
          estimatedValueInr = estimatedValue,
          closingDate = req.closingDate,
          status = "DRAFT",
        ),
      )
    return VendorDepthTenderDto.from(saved)
  }

  @Transactional
  fun updateTenderStatus(
    id: UUID,
    hospitalId: UUID,
    req: VendorDepthTenderStatusRequest,
  ): VendorDepthTenderDto {
    val status = normalizeStatus(req.status, TENDER_STATUSES, "VENDORDEPTH_TENDER_STATUS_INVALID")
    val tender =
      tenderRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("VENDORDEPTH_TENDER_NOT_FOUND")
    tender.status = status
    req.awardedVendor?.let { tender.awardedVendor = it.trim().take(200).ifEmpty { null } }
    return VendorDepthTenderDto.from(tenderRepository.save(tender))
  }

  // --- Purchase Orders -----------------------------------------------------
  @Transactional(readOnly = true)
  fun purchaseOrders(
    hospitalId: UUID,
    status: String?,
  ): List<VendorDepthPurchaseOrderDto> {
    val st = filterStatus(status, PO_STATUSES, "VENDORDEPTH_PO_STATUS_INVALID")
    return purchaseOrderRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { VendorDepthPurchaseOrderDto.from(it) }
  }

  @Transactional
  fun createPurchaseOrder(
    hospitalId: UUID,
    req: VendorDepthPurchaseOrderRequest,
  ): VendorDepthPurchaseOrderDto {
    val quantity = req.quantity ?: throw IllegalArgumentException("VENDORDEPTH_PO_QUANTITY_REQUIRED")
    require(quantity >= BigDecimal.ZERO) { "VENDORDEPTH_PO_QUANTITY_INVALID" }
    val rate = req.rateInr ?: throw IllegalArgumentException("VENDORDEPTH_PO_RATE_REQUIRED")
    require(rate >= BigDecimal.ZERO) { "VENDORDEPTH_PO_RATE_INVALID" }
    val total = req.totalInr ?: quantity.multiply(rate)
    require(total >= BigDecimal.ZERO) { "VENDORDEPTH_PO_TOTAL_INVALID" }
    val saved =
      purchaseOrderRepository.save(
        VendorDepthPurchaseOrder(
          hospitalId = hospitalId,
          poNo = requireText(req.poNo, 120, "VENDORDEPTH_PO_NO_INVALID"),
          vendorName = requireText(req.vendorName, 200, "VENDORDEPTH_PO_VENDOR_INVALID"),
          itemName = requireText(req.itemName, 200, "VENDORDEPTH_PO_ITEM_INVALID"),
          quantity = quantity,
          rateInr = rate,
          totalInr = total,
          status = "DRAFT",
        ),
      )
    return VendorDepthPurchaseOrderDto.from(saved)
  }

  @Transactional
  fun updatePurchaseOrderStatus(
    id: UUID,
    hospitalId: UUID,
    req: VendorDepthPurchaseOrderStatusRequest,
  ): VendorDepthPurchaseOrderDto {
    val status = normalizeStatus(req.status, PO_STATUSES, "VENDORDEPTH_PO_STATUS_INVALID")
    val po =
      purchaseOrderRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("VENDORDEPTH_PO_NOT_FOUND")
    val previous = po.status
    if (status == "APPROVED") {
      val approvedBy =
        req.approvedBy
          ?: throw IllegalArgumentException("VENDORDEPTH_PO_APPROVED_BY_REQUIRED")
      po.approvedBy = approvedBy
      po.approvedAt = po.approvedAt ?: Instant.now()
    } else {
      req.approvedBy?.let { po.approvedBy = it }
    }
    po.status = status
    val saved = purchaseOrderRepository.save(po)
    if (status == "APPROVED" && previous != "APPROVED") publishPurchaseOrderApproved(saved)
    return VendorDepthPurchaseOrderDto.from(saved)
  }

  private fun publishPurchaseOrderApproved(po: VendorDepthPurchaseOrder) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "vendordepth.po_approved",
        occurredAt = Instant.now(),
        source = "vendordepth",
        entityType = "purchase_order",
        entityId = po.id,
        hospitalId = po.hospitalId,
        payload =
          mapOf(
            "purchaseOrderId" to po.id,
            "poNo" to po.poNo,
            "vendorName" to po.vendorName,
            "totalInr" to po.totalInr,
            "status" to po.status,
            "approvedBy" to po.approvedBy,
            "location" to "VENDOR_DEPTH",
          ),
      ),
    )
  }

  // --- GRNs ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun grns(
    hospitalId: UUID,
    status: String?,
  ): List<VendorDepthGrnDto> {
    val st = filterStatus(status, GRN_STATUSES, "VENDORDEPTH_GRN_STATUS_INVALID")
    return grnRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { VendorDepthGrnDto.from(it) }
  }

  @Transactional
  fun createGrn(
    hospitalId: UUID,
    req: VendorDepthGrnRequest,
  ): VendorDepthGrnDto {
    val poId = req.poId
    if (poId != null) {
      purchaseOrderRepository.findByIdAndHospitalId(poId, hospitalId)
        ?: throw IllegalArgumentException("VENDORDEPTH_PO_NOT_FOUND")
    }
    val acceptedQty = req.acceptedQty ?: throw IllegalArgumentException("VENDORDEPTH_GRN_ACCEPTED_QTY_REQUIRED")
    require(acceptedQty >= BigDecimal.ZERO) { "VENDORDEPTH_GRN_ACCEPTED_QTY_INVALID" }
    val rejectedQty = req.rejectedQty ?: BigDecimal.ZERO
    require(rejectedQty >= BigDecimal.ZERO) { "VENDORDEPTH_GRN_REJECTED_QTY_INVALID" }
    val receivedDate = req.receivedDate ?: throw IllegalArgumentException("VENDORDEPTH_GRN_DATE_REQUIRED")
    val saved =
      grnRepository.save(
        VendorDepthGoodsReceiptNote(
          hospitalId = hospitalId,
          grnNo = requireText(req.grnNo, 120, "VENDORDEPTH_GRN_NO_INVALID"),
          poId = poId,
          receivedDate = receivedDate,
          acceptedQty = acceptedQty,
          rejectedQty = rejectedQty,
          status = "RECEIVED",
        ),
      )
    return VendorDepthGrnDto.from(saved)
  }

  @Transactional
  fun updateGrnStatus(
    id: UUID,
    hospitalId: UUID,
    req: VendorDepthGrnStatusRequest,
  ): VendorDepthGrnDto {
    val status = normalizeStatus(req.status, GRN_STATUSES, "VENDORDEPTH_GRN_STATUS_INVALID")
    val grn =
      grnRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("VENDORDEPTH_GRN_NOT_FOUND")
    grn.status = status
    req.verifiedBy?.let { grn.verifiedBy = it }
    if (status == "VERIFIED") {
      grn.verifiedAt = grn.verifiedAt ?: Instant.now()
    }
    return VendorDepthGrnDto.from(grnRepository.save(grn))
  }

  // --- Returns -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun returns(
    hospitalId: UUID,
    status: String?,
  ): List<VendorDepthReturnDto> {
    val st = filterStatus(status, RETURN_STATUSES, "VENDORDEPTH_RETURN_STATUS_INVALID")
    return returnRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { VendorDepthReturnDto.from(it) }
  }

  @Transactional
  fun createReturn(
    hospitalId: UUID,
    req: VendorDepthReturnRequest,
  ): VendorDepthReturnDto {
    val grnId = req.grnId
    if (grnId != null) {
      grnRepository.findByIdAndHospitalId(grnId, hospitalId)
        ?: throw IllegalArgumentException("VENDORDEPTH_GRN_NOT_FOUND")
    }
    val quantity = req.quantity ?: throw IllegalArgumentException("VENDORDEPTH_RETURN_QUANTITY_REQUIRED")
    require(quantity > BigDecimal.ZERO) { "VENDORDEPTH_RETURN_QUANTITY_INVALID" }
    val creditNote = req.creditNoteInr
    if (creditNote != null) require(creditNote >= BigDecimal.ZERO) { "VENDORDEPTH_RETURN_CREDIT_INVALID" }
    val saved =
      returnRepository.save(
        VendorDepthPurchaseReturnNote(
          hospitalId = hospitalId,
          grnId = grnId,
          itemName = requireText(req.itemName, 200, "VENDORDEPTH_RETURN_ITEM_INVALID"),
          quantity = quantity,
          creditNoteInr = creditNote,
          status = "REQUESTED",
        ),
      )
    return VendorDepthReturnDto.from(saved)
  }

  @Transactional
  fun updateReturnStatus(
    id: UUID,
    hospitalId: UUID,
    req: VendorDepthReturnStatusRequest,
  ): VendorDepthReturnDto {
    val status = normalizeStatus(req.status, RETURN_STATUSES, "VENDORDEPTH_RETURN_STATUS_INVALID")
    val note =
      returnRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("VENDORDEPTH_RETURN_NOT_FOUND")
    note.status = status
    req.creditNoteInr?.let {
      require(it >= BigDecimal.ZERO) { "VENDORDEPTH_RETURN_CREDIT_INVALID" }
      note.creditNoteInr = it
    }
    return VendorDepthReturnDto.from(returnRepository.save(note))
  }

  // --- ITC Claims ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun itcClaims(
    hospitalId: UUID,
    status: String?,
  ): List<VendorDepthItcDto> {
    val st = filterStatus(status, ITC_STATUSES, "VENDORDEPTH_ITC_STATUS_INVALID")
    return itcRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { VendorDepthItcDto.from(it) }
  }

  @Transactional
  fun createItcClaim(
    hospitalId: UUID,
    req: VendorDepthItcRequest,
  ): VendorDepthItcDto {
    val booksTax = req.booksTaxInr ?: throw IllegalArgumentException("VENDORDEPTH_ITC_BOOKS_TAX_REQUIRED")
    require(booksTax >= BigDecimal.ZERO) { "VENDORDEPTH_ITC_BOOKS_TAX_INVALID" }
    val portalTax = req.portalTaxInr ?: throw IllegalArgumentException("VENDORDEPTH_ITC_PORTAL_TAX_REQUIRED")
    require(portalTax >= BigDecimal.ZERO) { "VENDORDEPTH_ITC_PORTAL_TAX_INVALID" }
    val saved =
      itcRepository.save(
        VendorDepthItcClaim(
          hospitalId = hospitalId,
          period = requireText(req.period, 40, "VENDORDEPTH_ITC_PERIOD_INVALID"),
          booksTaxInr = booksTax,
          portalTaxInr = portalTax,
          status = "PENDING",
        ),
      )
    return VendorDepthItcDto.from(saved)
  }

  @Transactional
  fun updateItcStatus(
    id: UUID,
    hospitalId: UUID,
    req: VendorDepthItcStatusRequest,
  ): VendorDepthItcDto {
    val status = normalizeStatus(req.status, ITC_STATUSES, "VENDORDEPTH_ITC_STATUS_INVALID")
    val claim =
      itcRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("VENDORDEPTH_ITC_NOT_FOUND")
    claim.status = status
    if (status == "RECONCILED") {
      claim.reconciledAt = req.reconciledAt ?: claim.reconciledAt ?: Instant.now()
    } else {
      req.reconciledAt?.let { claim.reconciledAt = it }
    }
    return VendorDepthItcDto.from(itcRepository.save(claim))
  }

  // --- Expiry Alerts -------------------------------------------------------
  @Transactional(readOnly = true)
  fun expiryAlerts(
    hospitalId: UUID,
    status: String?,
  ): List<VendorDepthExpiryDto> {
    val st = filterStatus(status, EXPIRY_STATUSES, "VENDORDEPTH_EXPIRY_STATUS_INVALID")
    return expiryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { VendorDepthExpiryDto.from(it) }
  }

  @Transactional
  fun createExpiryAlert(
    hospitalId: UUID,
    req: VendorDepthExpiryRequest,
  ): VendorDepthExpiryDto {
    val expiryDate = req.expiryDate ?: throw IllegalArgumentException("VENDORDEPTH_EXPIRY_DATE_REQUIRED")
    val quantity = req.quantity ?: throw IllegalArgumentException("VENDORDEPTH_EXPIRY_QTY_REQUIRED")
    require(quantity >= BigDecimal.ZERO) { "VENDORDEPTH_EXPIRY_QTY_INVALID" }
    val saved =
      expiryRepository.save(
        VendorDepthExpiryAlert(
          hospitalId = hospitalId,
          itemName = requireText(req.itemName, 200, "VENDORDEPTH_EXPIRY_ITEM_INVALID"),
          batchNo = optionalText(req.batchNo, 80),
          expiryDate = expiryDate,
          quantity = quantity,
          status = "OPEN",
        ),
      )
    publishExpiryAlerted(saved)
    return VendorDepthExpiryDto.from(saved)
  }

  @Transactional
  fun updateExpiryStatus(
    id: UUID,
    hospitalId: UUID,
    req: VendorDepthExpiryStatusRequest,
  ): VendorDepthExpiryDto {
    val status = normalizeStatus(req.status, EXPIRY_STATUSES, "VENDORDEPTH_EXPIRY_STATUS_INVALID")
    val alert =
      expiryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("VENDORDEPTH_EXPIRY_NOT_FOUND")
    alert.status = status
    req.actionedBy?.let { alert.actionedBy = it }
    if (status != "OPEN") {
      alert.actionedAt = alert.actionedAt ?: Instant.now()
    }
    return VendorDepthExpiryDto.from(expiryRepository.save(alert))
  }

  private fun publishExpiryAlerted(alert: VendorDepthExpiryAlert) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "vendordepth.expiry_alerted",
        occurredAt = Instant.now(),
        source = "vendordepth",
        entityType = "expiry_alert",
        entityId = alert.id,
        hospitalId = alert.hospitalId,
        payload =
          mapOf(
            "expiryAlertId" to alert.id,
            "itemName" to alert.itemName,
            "batchNo" to alert.batchNo,
            "expiryDate" to alert.expiryDate,
            "quantity" to alert.quantity,
            "status" to alert.status,
            "location" to "VENDOR_DEPTH",
          ),
      ),
    )
  }

  // --- Stock Forecasts -----------------------------------------------------
  @Transactional(readOnly = true)
  fun forecasts(
    hospitalId: UUID,
    status: String?,
  ): List<VendorDepthForecastDto> {
    val st = filterStatus(status, FORECAST_STATUSES, "VENDORDEPTH_FORECAST_STATUS_INVALID")
    return forecastRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { VendorDepthForecastDto.from(it) }
  }

  @Transactional
  fun createForecast(
    hospitalId: UUID,
    req: VendorDepthForecastRequest,
  ): VendorDepthForecastDto {
    val forecastQty = req.forecastQty ?: throw IllegalArgumentException("VENDORDEPTH_FORECAST_QTY_REQUIRED")
    require(forecastQty >= BigDecimal.ZERO) { "VENDORDEPTH_FORECAST_QTY_INVALID" }
    req.actualQty?.let { require(it >= BigDecimal.ZERO) { "VENDORDEPTH_FORECAST_ACTUAL_INVALID" } }
    val saved =
      forecastRepository.save(
        VendorDepthStockForecast(
          hospitalId = hospitalId,
          itemName = requireText(req.itemName, 200, "VENDORDEPTH_FORECAST_ITEM_INVALID"),
          period = requireText(req.period, 40, "VENDORDEPTH_FORECAST_PERIOD_INVALID"),
          forecastQty = forecastQty,
          actualQty = req.actualQty,
          status = "GENERATED",
        ),
      )
    return VendorDepthForecastDto.from(saved)
  }

  @Transactional
  fun updateForecastStatus(
    id: UUID,
    hospitalId: UUID,
    req: VendorDepthForecastStatusRequest,
  ): VendorDepthForecastDto {
    val status = normalizeStatus(req.status, FORECAST_STATUSES, "VENDORDEPTH_FORECAST_STATUS_INVALID")
    val forecast =
      forecastRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("VENDORDEPTH_FORECAST_NOT_FOUND")
    forecast.status = status
    req.actualQty?.let {
      require(it >= BigDecimal.ZERO) { "VENDORDEPTH_FORECAST_ACTUAL_INVALID" }
      forecast.actualQty = it
    }
    return VendorDepthForecastDto.from(forecastRepository.save(forecast))
  }

  // --- Cold Chain ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun coldChainExcursions(
    hospitalId: UUID,
    status: String?,
  ): List<VendorDepthColdChainDto> {
    val st = filterStatus(status, COLD_CHAIN_STATUSES, "VENDORDEPTH_COLD_CHAIN_STATUS_INVALID")
    return coldChainRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { VendorDepthColdChainDto.from(it) }
  }

  @Transactional
  fun createColdChainExcursion(
    hospitalId: UUID,
    req: VendorDepthColdChainRequest,
  ): VendorDepthColdChainDto {
    val minTemp = req.minTempC ?: throw IllegalArgumentException("VENDORDEPTH_COLD_CHAIN_MIN_TEMP_REQUIRED")
    val maxTemp = req.maxTempC ?: throw IllegalArgumentException("VENDORDEPTH_COLD_CHAIN_MAX_TEMP_REQUIRED")
    require(minTemp <= maxTemp) { "VENDORDEPTH_COLD_CHAIN_TEMP_RANGE_INVALID" }
    val saved =
      coldChainRepository.save(
        VendorDepthColdChainExcursion(
          hospitalId = hospitalId,
          location = requireText(req.location, 200, "VENDORDEPTH_COLD_CHAIN_LOCATION_INVALID"),
          minTempC = minTemp,
          maxTempC = maxTemp,
          actionTaken = optionalText(req.actionTaken, 4000),
          status = "OPEN",
        ),
      )
    return VendorDepthColdChainDto.from(saved)
  }

  @Transactional
  fun updateColdChainStatus(
    id: UUID,
    hospitalId: UUID,
    req: VendorDepthColdChainStatusRequest,
  ): VendorDepthColdChainDto {
    val status = normalizeStatus(req.status, COLD_CHAIN_STATUSES, "VENDORDEPTH_COLD_CHAIN_STATUS_INVALID")
    val excursion =
      coldChainRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("VENDORDEPTH_COLD_CHAIN_NOT_FOUND")
    val previous = excursion.status
    if (status == "RESOLVED") {
      val action =
        optionalText(req.actionTaken, 4000)
          ?: optionalText(excursion.actionTaken, 4000)
          ?: throw IllegalArgumentException("VENDORDEPTH_COLD_CHAIN_ACTION_REQUIRED")
      excursion.actionTaken = action
      req.resolvedBy?.let { excursion.resolvedBy = it }
      excursion.resolvedAt = excursion.resolvedAt ?: Instant.now()
    } else {
      optionalText(req.actionTaken, 4000)?.let { excursion.actionTaken = it }
      req.resolvedBy?.let { excursion.resolvedBy = it }
    }
    excursion.status = status
    val saved = coldChainRepository.save(excursion)
    if (status == "RESOLVED" && previous != "RESOLVED") publishColdChainResolved(saved)
    return VendorDepthColdChainDto.from(saved)
  }

  private fun publishColdChainResolved(excursion: VendorDepthColdChainExcursion) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "vendordepth.cold_chain_resolved",
        occurredAt = Instant.now(),
        source = "vendordepth",
        entityType = "cold_chain_excursion",
        entityId = excursion.id,
        hospitalId = excursion.hospitalId,
        payload =
          mapOf(
            "excursionId" to excursion.id,
            "facilityLocation" to excursion.location,
            "minTempC" to excursion.minTempC,
            "maxTempC" to excursion.maxTempC,
            "actionTaken" to excursion.actionTaken,
            "status" to excursion.status,
            "resolvedBy" to excursion.resolvedBy,
            "location" to "VENDOR_DEPTH",
          ),
      ),
    )
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val vendors = vendorRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val tenders = tenderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val purchaseOrders = purchaseOrderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val grns = grnRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val returns = returnRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val itcClaims = itcRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val expiryAlerts = expiryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val forecasts = forecastRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val coldChain = coldChainRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "pendingVendors" to vendors.count { it.status == "PENDING" },
      "publishedTenders" to tenders.count { it.status == "PUBLISHED" },
      "pendingPurchaseOrders" to purchaseOrders.count { it.status == "DRAFT" },
      "pendingGrns" to grns.count { it.status == "RECEIVED" },
      "pendingReturns" to returns.count { it.status == "REQUESTED" },
      "pendingItcClaims" to itcClaims.count { it.status == "PENDING" },
      "openExpiryAlerts" to expiryAlerts.count { it.status == "OPEN" },
      "generatedForecasts" to forecasts.count { it.status == "GENERATED" },
      "openColdChain" to coldChain.count { it.status == "OPEN" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalizeStatus(
    raw: String?,
    allowed: Set<String>,
    code: String,
  ): String {
    val status = raw?.trim()?.uppercase().orEmpty()
    require(status in allowed) { code }
    return status
  }

  private fun filterStatus(
    raw: String?,
    allowed: Set<String>,
    code: String,
  ): String? {
    val status = raw?.trim()?.uppercase()?.ifEmpty { null } ?: return null
    require(status in allowed) { code }
    return status
  }

  private fun requireText(
    raw: String?,
    max: Int,
    code: String,
  ): String {
    val value = raw?.trim().orEmpty()
    require(value.isNotEmpty() && value.length <= max) { code }
    return value
  }

  private fun optionalText(
    raw: String?,
    max: Int,
  ): String? = raw?.trim()?.take(max)?.ifEmpty { null }
}
