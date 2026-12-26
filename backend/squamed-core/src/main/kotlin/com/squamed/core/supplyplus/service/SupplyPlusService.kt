package com.squamed.core.supplyplus.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.supplyplus.api.ColdChainLogDto
import com.squamed.core.supplyplus.api.ColdChainLogRequest
import com.squamed.core.supplyplus.api.ColdChainStatusRequest
import com.squamed.core.supplyplus.api.ConsignmentStatusRequest
import com.squamed.core.supplyplus.api.GrnRecordDto
import com.squamed.core.supplyplus.api.GrnRecordRequest
import com.squamed.core.supplyplus.api.GrnStatusRequest
import com.squamed.core.supplyplus.api.ImplantConsignmentDto
import com.squamed.core.supplyplus.api.ImplantConsignmentRequest
import com.squamed.core.supplyplus.api.ItcReconciliationDto
import com.squamed.core.supplyplus.api.ItcReconciliationRequest
import com.squamed.core.supplyplus.api.ItcStatusRequest
import com.squamed.core.supplyplus.api.PurchaseReturnDto
import com.squamed.core.supplyplus.api.PurchaseReturnRequest
import com.squamed.core.supplyplus.api.PurchaseReturnStatusRequest
import com.squamed.core.supplyplus.api.RateContractDto
import com.squamed.core.supplyplus.api.RateContractRequest
import com.squamed.core.supplyplus.api.RateContractStatusRequest
import com.squamed.core.supplyplus.api.TenderRecordDto
import com.squamed.core.supplyplus.api.TenderRecordRequest
import com.squamed.core.supplyplus.api.TenderStatusRequest
import com.squamed.core.supplyplus.api.VendorQualificationDto
import com.squamed.core.supplyplus.api.VendorQualificationRequest
import com.squamed.core.supplyplus.api.VendorStatusRequest
import com.squamed.core.supplyplus.domain.SupplyPlusColdChainLog
import com.squamed.core.supplyplus.domain.SupplyPlusGrnRecord
import com.squamed.core.supplyplus.domain.SupplyPlusImplantConsignment
import com.squamed.core.supplyplus.domain.SupplyPlusItcReconciliation
import com.squamed.core.supplyplus.domain.SupplyPlusPurchaseReturn
import com.squamed.core.supplyplus.domain.SupplyPlusRateContract
import com.squamed.core.supplyplus.domain.SupplyPlusTenderRecord
import com.squamed.core.supplyplus.domain.SupplyPlusVendorQualification
import com.squamed.core.supplyplus.repository.SupplyPlusColdChainLogRepository
import com.squamed.core.supplyplus.repository.SupplyPlusGrnRecordRepository
import com.squamed.core.supplyplus.repository.SupplyPlusImplantConsignmentRepository
import com.squamed.core.supplyplus.repository.SupplyPlusItcReconciliationRepository
import com.squamed.core.supplyplus.repository.SupplyPlusPurchaseReturnRepository
import com.squamed.core.supplyplus.repository.SupplyPlusRateContractRepository
import com.squamed.core.supplyplus.repository.SupplyPlusTenderRecordRepository
import com.squamed.core.supplyplus.repository.SupplyPlusVendorQualificationRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class SupplyPlusService(
  private val vendorRepository: SupplyPlusVendorQualificationRepository,
  private val tenderRepository: SupplyPlusTenderRecordRepository,
  private val rateContractRepository: SupplyPlusRateContractRepository,
  private val grnRepository: SupplyPlusGrnRecordRepository,
  private val returnRepository: SupplyPlusPurchaseReturnRepository,
  private val coldChainRepository: SupplyPlusColdChainLogRepository,
  private val consignmentRepository: SupplyPlusImplantConsignmentRepository,
  private val itcRepository: SupplyPlusItcReconciliationRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val VENDOR_STATUSES = setOf("PENDING", "VERIFIED", "REJECTED", "EXPIRED")
    val TENDER_STATUSES = setOf("DRAFT", "PUBLISHED", "EVALUATED", "AWARDED", "CANCELLED")
    val RATE_CONTRACT_STATUSES = setOf("ACTIVE", "EXPIRED", "TERMINATED")
    val GRN_STATUSES = setOf("RECEIVED", "VERIFIED", "DISCREPANCY")
    val RETURN_STATUSES = setOf("REQUESTED", "APPROVED", "CREDITED", "REJECTED")
    val COLD_CHAIN_STATUSES = setOf("OK", "EXCURSION", "RESOLVED")
    val CONSIGNMENT_STATUSES = setOf("CONSIGNED", "PARTIAL", "SETTLED", "RETURNED")
    val ITC_STATUSES = setOf("PENDING", "MATCHED", "MISMATCH", "RECONCILED")

    private fun String?.trimOrNull(): String? = this?.trim()?.ifEmpty { null }

    private fun String?.normalizedStatus(): String = this?.trim()?.uppercase().orEmpty()
  }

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
        source = "supply-plus-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  // --- Vendors -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun vendors(
    hospitalId: UUID,
    status: String?,
  ): List<VendorQualificationDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in VENDOR_STATUSES) { "SUPPLYPLUS_VENDOR_STATUS_INVALID" }
    return vendorRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { VendorQualificationDto.from(it) }
  }

  @Transactional
  fun createVendor(
    hospitalId: UUID,
    req: VendorQualificationRequest,
  ): VendorQualificationDto {
    val name = req.vendorName.trimOrNull() ?: throw IllegalArgumentException("SUPPLYPLUS_VENDOR_NAME_REQUIRED")
    require(name.length <= 200) { "SUPPLYPLUS_VENDOR_NAME_INVALID" }
    val gstin = req.gstin.trimOrNull()
    require(gstin == null || gstin.length <= 20) { "SUPPLYPLUS_GSTIN_INVALID" }
    val licence = req.drugLicenceNo.trimOrNull()
    require(licence == null || licence.length <= 120) { "SUPPLYPLUS_LICENCE_INVALID" }
    val saved =
      vendorRepository.save(
        SupplyPlusVendorQualification(
          hospitalId = hospitalId,
          vendorName = name,
          gstin = gstin,
          drugLicenceNo = licence,
          licenceValidUntil = req.licenceValidUntil,
        ),
      )
    return VendorQualificationDto.from(saved)
  }

  @Transactional
  fun updateVendorStatus(
    id: UUID,
    hospitalId: UUID,
    req: VendorStatusRequest,
    actorId: UUID?,
  ): VendorQualificationDto {
    val status = req.status.normalizedStatus()
    require(status in VENDOR_STATUSES) { "SUPPLYPLUS_VENDOR_STATUS_INVALID" }
    val vendor =
      vendorRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SUPPLYPLUS_VENDOR_NOT_FOUND")
    req.gstin?.let {
      val value = it.trimOrNull()
      require(value == null || value.length <= 20) { "SUPPLYPLUS_GSTIN_INVALID" }
      vendor.gstin = value
    }
    req.drugLicenceNo?.let {
      val value = it.trimOrNull()
      require(value == null || value.length <= 120) { "SUPPLYPLUS_LICENCE_INVALID" }
      vendor.drugLicenceNo = value
    }
    req.licenceValidUntil?.let { vendor.licenceValidUntil = it }
    val wasVerified = vendor.status == "VERIFIED"
    if (status == "VERIFIED") {
      require(!vendor.gstin.isNullOrBlank() && !vendor.drugLicenceNo.isNullOrBlank()) {
        "SUPPLYPLUS_LICENCE_REQUIRED"
      }
      vendor.verifiedBy = actorId
      vendor.verifiedAt = Instant.now()
    }
    vendor.status = status
    val saved = vendorRepository.save(vendor)
    if (status == "VERIFIED" && !wasVerified) {
      publish(
        eventType = "supplyplus.vendor_verified",
        entityType = "vendor_qualification",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "vendorId" to saved.id,
            "vendorName" to saved.vendorName,
            "gstin" to saved.gstin,
            "drugLicenceNo" to saved.drugLicenceNo,
            "licenceValidUntil" to saved.licenceValidUntil,
            "status" to saved.status,
          ),
      )
    }
    return VendorQualificationDto.from(saved)
  }

  // --- Tenders -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun tenders(
    hospitalId: UUID,
    status: String?,
  ): List<TenderRecordDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in TENDER_STATUSES) { "SUPPLYPLUS_TENDER_STATUS_INVALID" }
    return tenderRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { TenderRecordDto.from(it) }
  }

  @Transactional
  fun createTender(
    hospitalId: UUID,
    req: TenderRecordRequest,
  ): TenderRecordDto {
    val tenderNo = req.tenderNo.trimOrNull() ?: throw IllegalArgumentException("SUPPLYPLUS_TENDER_NO_REQUIRED")
    require(tenderNo.length <= 80) { "SUPPLYPLUS_TENDER_NO_INVALID" }
    val title = req.title.trimOrNull() ?: throw IllegalArgumentException("SUPPLYPLUS_TENDER_TITLE_REQUIRED")
    require(title.length <= 255) { "SUPPLYPLUS_TENDER_TITLE_INVALID" }
    val estimated = req.estimatedValueInr ?: BigDecimal.ZERO
    require(estimated >= BigDecimal.ZERO) { "SUPPLYPLUS_TENDER_VALUE_INVALID" }
    val saved =
      tenderRepository.save(
        SupplyPlusTenderRecord(
          hospitalId = hospitalId,
          tenderNo = tenderNo,
          title = title,
          category = req.category.trimOrNull()?.take(120),
          estimatedValueInr = estimated,
          closingDate = req.closingDate,
          awardedVendor = req.awardedVendor.trimOrNull()?.take(200),
        ),
      )
    return TenderRecordDto.from(saved)
  }

  @Transactional
  fun updateTenderStatus(
    id: UUID,
    hospitalId: UUID,
    req: TenderStatusRequest,
  ): TenderRecordDto {
    val status = req.status.normalizedStatus()
    require(status in TENDER_STATUSES) { "SUPPLYPLUS_TENDER_STATUS_INVALID" }
    val tender =
      tenderRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SUPPLYPLUS_TENDER_NOT_FOUND")
    tender.status = status
    req.awardedVendor?.let { tender.awardedVendor = it.trimOrNull()?.take(200) }
    return TenderRecordDto.from(tenderRepository.save(tender))
  }

  // --- Rate contracts ------------------------------------------------------
  @Transactional(readOnly = true)
  fun rateContracts(
    hospitalId: UUID,
    status: String?,
  ): List<RateContractDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in RATE_CONTRACT_STATUSES) { "SUPPLYPLUS_RATE_CONTRACT_STATUS_INVALID" }
    return rateContractRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { RateContractDto.from(it) }
  }

  @Transactional
  fun createRateContract(
    hospitalId: UUID,
    req: RateContractRequest,
  ): RateContractDto {
    val vendorName = req.vendorName.trimOrNull() ?: throw IllegalArgumentException("SUPPLYPLUS_VENDOR_NAME_REQUIRED")
    require(vendorName.length <= 200) { "SUPPLYPLUS_VENDOR_NAME_INVALID" }
    val itemName = req.itemName.trimOrNull() ?: throw IllegalArgumentException("SUPPLYPLUS_ITEM_NAME_REQUIRED")
    require(itemName.length <= 200) { "SUPPLYPLUS_ITEM_NAME_INVALID" }
    val rate = req.rateInr ?: throw IllegalArgumentException("SUPPLYPLUS_RATE_REQUIRED")
    require(rate >= BigDecimal.ZERO) { "SUPPLYPLUS_RATE_INVALID" }
    val validFrom = req.validFrom ?: throw IllegalArgumentException("SUPPLYPLUS_VALID_FROM_REQUIRED")
    val validUntil = req.validUntil ?: throw IllegalArgumentException("SUPPLYPLUS_VALID_UNTIL_REQUIRED")
    require(!validUntil.isBefore(validFrom)) { "SUPPLYPLUS_DATE_RANGE_INVALID" }
    val saved =
      rateContractRepository.save(
        SupplyPlusRateContract(
          hospitalId = hospitalId,
          vendorName = vendorName,
          itemName = itemName,
          rateInr = rate,
          validFrom = validFrom,
          validUntil = validUntil,
        ),
      )
    return RateContractDto.from(saved)
  }

  @Transactional
  fun updateRateContractStatus(
    id: UUID,
    hospitalId: UUID,
    req: RateContractStatusRequest,
  ): RateContractDto {
    val status = req.status.normalizedStatus()
    require(status in RATE_CONTRACT_STATUSES) { "SUPPLYPLUS_RATE_CONTRACT_STATUS_INVALID" }
    val contract =
      rateContractRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SUPPLYPLUS_RATE_CONTRACT_NOT_FOUND")
    contract.status = status
    return RateContractDto.from(rateContractRepository.save(contract))
  }

  // --- GRNs ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun grns(
    hospitalId: UUID,
    status: String?,
  ): List<GrnRecordDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in GRN_STATUSES) { "SUPPLYPLUS_GRN_STATUS_INVALID" }
    return grnRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { GrnRecordDto.from(it) }
  }

  @Transactional
  fun createGrn(
    hospitalId: UUID,
    req: GrnRecordRequest,
  ): GrnRecordDto {
    val grnNo = req.grnNo.trimOrNull() ?: throw IllegalArgumentException("SUPPLYPLUS_GRN_NO_REQUIRED")
    require(grnNo.length <= 80) { "SUPPLYPLUS_GRN_NO_INVALID" }
    val vendorName = req.vendorName.trimOrNull() ?: throw IllegalArgumentException("SUPPLYPLUS_VENDOR_NAME_REQUIRED")
    require(vendorName.length <= 200) { "SUPPLYPLUS_VENDOR_NAME_INVALID" }
    val receivedDate = req.receivedDate ?: throw IllegalArgumentException("SUPPLYPLUS_RECEIVED_DATE_REQUIRED")
    val total = req.totalValueInr ?: throw IllegalArgumentException("SUPPLYPLUS_GRN_VALUE_REQUIRED")
    require(total >= BigDecimal.ZERO) { "SUPPLYPLUS_GRN_VALUE_INVALID" }
    val gst = req.gstInr ?: BigDecimal.ZERO
    require(gst >= BigDecimal.ZERO) { "SUPPLYPLUS_GST_INVALID" }
    val saved =
      grnRepository.save(
        SupplyPlusGrnRecord(
          hospitalId = hospitalId,
          grnNo = grnNo,
          poNo = req.poNo.trimOrNull()?.take(80),
          vendorName = vendorName,
          receivedDate = receivedDate,
          totalValueInr = total,
          gstInr = gst,
        ),
      )
    return GrnRecordDto.from(saved)
  }

  @Transactional
  fun updateGrnStatus(
    id: UUID,
    hospitalId: UUID,
    req: GrnStatusRequest,
  ): GrnRecordDto {
    val status = req.status.normalizedStatus()
    require(status in GRN_STATUSES) { "SUPPLYPLUS_GRN_STATUS_INVALID" }
    val grn =
      grnRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SUPPLYPLUS_GRN_NOT_FOUND")
    val wasVerified = grn.status == "VERIFIED"
    grn.status = status
    val saved = grnRepository.save(grn)
    if (status == "VERIFIED" && !wasVerified) {
      publish(
        eventType = "supplyplus.grn_verified",
        entityType = "grn_record",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "grnId" to saved.id,
            "grnNo" to saved.grnNo,
            "poNo" to saved.poNo,
            "vendorName" to saved.vendorName,
            "totalValueInr" to saved.totalValueInr,
            "gstInr" to saved.gstInr,
            "status" to saved.status,
          ),
      )
    }
    return GrnRecordDto.from(saved)
  }

  // --- Purchase returns ----------------------------------------------------
  @Transactional(readOnly = true)
  fun returns(
    hospitalId: UUID,
    status: String?,
  ): List<PurchaseReturnDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in RETURN_STATUSES) { "SUPPLYPLUS_RETURN_STATUS_INVALID" }
    return returnRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { PurchaseReturnDto.from(it) }
  }

  @Transactional
  fun createReturn(
    hospitalId: UUID,
    req: PurchaseReturnRequest,
  ): PurchaseReturnDto {
    val itemName = req.itemName.trimOrNull() ?: throw IllegalArgumentException("SUPPLYPLUS_ITEM_NAME_REQUIRED")
    require(itemName.length <= 200) { "SUPPLYPLUS_ITEM_NAME_INVALID" }
    val quantity = req.quantity ?: throw IllegalArgumentException("SUPPLYPLUS_QUANTITY_REQUIRED")
    require(quantity > BigDecimal.ZERO) { "SUPPLYPLUS_QUANTITY_INVALID" }
    val creditNote = req.creditNoteInr
    require(creditNote == null || creditNote >= BigDecimal.ZERO) { "SUPPLYPLUS_CREDIT_NOTE_INVALID" }
    req.grnId?.let { grnId ->
      grnRepository.findByIdAndHospitalId(grnId, hospitalId)
        ?: throw IllegalArgumentException("SUPPLYPLUS_GRN_NOT_FOUND")
    }
    val saved =
      returnRepository.save(
        SupplyPlusPurchaseReturn(
          hospitalId = hospitalId,
          grnId = req.grnId,
          itemName = itemName,
          quantity = quantity,
          reason = req.reason.trimOrNull()?.take(600),
          creditNoteInr = creditNote,
        ),
      )
    return PurchaseReturnDto.from(saved)
  }

  @Transactional
  fun updateReturnStatus(
    id: UUID,
    hospitalId: UUID,
    req: PurchaseReturnStatusRequest,
  ): PurchaseReturnDto {
    val status = req.status.normalizedStatus()
    require(status in RETURN_STATUSES) { "SUPPLYPLUS_RETURN_STATUS_INVALID" }
    val purchaseReturn =
      returnRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SUPPLYPLUS_RETURN_NOT_FOUND")
    req.creditNoteInr?.let {
      require(it >= BigDecimal.ZERO) { "SUPPLYPLUS_CREDIT_NOTE_INVALID" }
      purchaseReturn.creditNoteInr = it
    }
    purchaseReturn.status = status
    return PurchaseReturnDto.from(returnRepository.save(purchaseReturn))
  }

  // --- Cold chain ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun coldChain(
    hospitalId: UUID,
    status: String?,
  ): List<ColdChainLogDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in COLD_CHAIN_STATUSES) { "SUPPLYPLUS_COLD_CHAIN_STATUS_INVALID" }
    return coldChainRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ColdChainLogDto.from(it) }
  }

  @Transactional
  fun createColdChainLog(
    hospitalId: UUID,
    req: ColdChainLogRequest,
  ): ColdChainLogDto {
    val location = req.location.trimOrNull() ?: throw IllegalArgumentException("SUPPLYPLUS_LOCATION_REQUIRED")
    require(location.length <= 160) { "SUPPLYPLUS_LOCATION_INVALID" }
    val minTemp = req.minTempC ?: throw IllegalArgumentException("SUPPLYPLUS_MIN_TEMP_REQUIRED")
    val maxTemp = req.maxTempC ?: throw IllegalArgumentException("SUPPLYPLUS_MAX_TEMP_REQUIRED")
    require(maxTemp >= minTemp) { "SUPPLYPLUS_TEMP_RANGE_INVALID" }
    val excursion = req.excursion ?: false
    val actionTaken = req.actionTaken.trimOrNull()
    val status = if (excursion) "EXCURSION" else "OK"
    val saved =
      coldChainRepository.save(
        SupplyPlusColdChainLog(
          hospitalId = hospitalId,
          location = location,
          minTempC = minTemp,
          maxTempC = maxTemp,
          recordedAt = req.recordedAt ?: Instant.now(),
          excursion = excursion,
          actionTaken = actionTaken,
          status = status,
        ),
      )
    if (excursion) publishColdChainExcursion(saved)
    return ColdChainLogDto.from(saved)
  }

  @Transactional
  fun updateColdChainStatus(
    id: UUID,
    hospitalId: UUID,
    req: ColdChainStatusRequest,
  ): ColdChainLogDto {
    val status = req.status.normalizedStatus()
    require(status in COLD_CHAIN_STATUSES) { "SUPPLYPLUS_COLD_CHAIN_STATUS_INVALID" }
    val log =
      coldChainRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SUPPLYPLUS_COLD_CHAIN_NOT_FOUND")
    val action = req.actionTaken?.trimOrNull() ?: log.actionTaken
    if (status == "RESOLVED") {
      require(!action.isNullOrBlank()) { "SUPPLYPLUS_ACTION_REQUIRED" }
    }
    req.actionTaken?.let { log.actionTaken = it.trimOrNull() }
    val wasExcursion = log.status == "EXCURSION"
    if (status == "EXCURSION") log.excursion = true
    log.status = status
    val saved = coldChainRepository.save(log)
    if (status == "EXCURSION" && !wasExcursion) publishColdChainExcursion(saved)
    return ColdChainLogDto.from(saved)
  }

  private fun publishColdChainExcursion(log: SupplyPlusColdChainLog) {
    publish(
      eventType = "supplyplus.cold_chain_excursion",
      entityType = "cold_chain_log",
      entityId = log.id,
      hospitalId = log.hospitalId,
      payload =
        mapOf(
          "logId" to log.id,
          "location" to log.location,
          "minTempC" to log.minTempC,
          "maxTempC" to log.maxTempC,
          "recordedAt" to log.recordedAt,
          "status" to log.status,
        ),
    )
  }

  // --- Implant consignments ------------------------------------------------
  @Transactional(readOnly = true)
  fun consignments(
    hospitalId: UUID,
    status: String?,
  ): List<ImplantConsignmentDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in CONSIGNMENT_STATUSES) { "SUPPLYPLUS_CONSIGNMENT_STATUS_INVALID" }
    return consignmentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ImplantConsignmentDto.from(it) }
  }

  @Transactional
  fun createConsignment(
    hospitalId: UUID,
    req: ImplantConsignmentRequest,
  ): ImplantConsignmentDto {
    val vendorName = req.vendorName.trimOrNull() ?: throw IllegalArgumentException("SUPPLYPLUS_VENDOR_NAME_REQUIRED")
    require(vendorName.length <= 200) { "SUPPLYPLUS_VENDOR_NAME_INVALID" }
    val itemName = req.itemName.trimOrNull() ?: throw IllegalArgumentException("SUPPLYPLUS_ITEM_NAME_REQUIRED")
    require(itemName.length <= 200) { "SUPPLYPLUS_ITEM_NAME_INVALID" }
    val quantity = req.quantity ?: throw IllegalArgumentException("SUPPLYPLUS_QUANTITY_REQUIRED")
    require(quantity > 0) { "SUPPLYPLUS_QUANTITY_INVALID" }
    val saved =
      consignmentRepository.save(
        SupplyPlusImplantConsignment(
          hospitalId = hospitalId,
          vendorName = vendorName,
          itemName = itemName,
          batchNo = req.batchNo.trimOrNull()?.take(100),
          quantity = quantity,
        ),
      )
    return ImplantConsignmentDto.from(saved)
  }

  @Transactional
  fun updateConsignmentStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConsignmentStatusRequest,
  ): ImplantConsignmentDto {
    val status = req.status.normalizedStatus()
    require(status in CONSIGNMENT_STATUSES) { "SUPPLYPLUS_CONSIGNMENT_STATUS_INVALID" }
    val consignment =
      consignmentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SUPPLYPLUS_CONSIGNMENT_NOT_FOUND")
    req.consumedQty?.let {
      require(it >= 0 && it <= consignment.quantity) { "SUPPLYPLUS_CONSUMED_QTY_INVALID" }
      consignment.consumedQty = it
    }
    consignment.status = status
    return ImplantConsignmentDto.from(consignmentRepository.save(consignment))
  }

  // --- ITC reconciliation --------------------------------------------------
  @Transactional(readOnly = true)
  fun itcReconciliation(
    hospitalId: UUID,
    status: String?,
  ): List<ItcReconciliationDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in ITC_STATUSES) { "SUPPLYPLUS_ITC_STATUS_INVALID" }
    return itcRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ItcReconciliationDto.from(it) }
  }

  @Transactional
  fun createItcReconciliation(
    hospitalId: UUID,
    req: ItcReconciliationRequest,
  ): ItcReconciliationDto {
    val period = req.period.trimOrNull() ?: throw IllegalArgumentException("SUPPLYPLUS_PERIOD_REQUIRED")
    require(period.length <= 20) { "SUPPLYPLUS_PERIOD_INVALID" }
    val books = req.booksTaxInr ?: throw IllegalArgumentException("SUPPLYPLUS_BOOKS_TAX_REQUIRED")
    require(books >= BigDecimal.ZERO) { "SUPPLYPLUS_BOOKS_TAX_INVALID" }
    val portal = req.portalTaxInr ?: throw IllegalArgumentException("SUPPLYPLUS_PORTAL_TAX_REQUIRED")
    require(portal >= BigDecimal.ZERO) { "SUPPLYPLUS_PORTAL_TAX_INVALID" }
    val saved =
      itcRepository.save(
        SupplyPlusItcReconciliation(
          hospitalId = hospitalId,
          period = period,
          booksTaxInr = books,
          portalTaxInr = portal,
        ),
      )
    return ItcReconciliationDto.from(saved)
  }

  @Transactional
  fun updateItcStatus(
    id: UUID,
    hospitalId: UUID,
    req: ItcStatusRequest,
  ): ItcReconciliationDto {
    val status = req.status.normalizedStatus()
    require(status in ITC_STATUSES) { "SUPPLYPLUS_ITC_STATUS_INVALID" }
    val record =
      itcRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SUPPLYPLUS_ITC_NOT_FOUND")
    record.mismatchInr = record.booksTaxInr.subtract(record.portalTaxInr)
    if (status == "RECONCILED") record.reconciledAt = Instant.now()
    val wasReconciled = record.status == "RECONCILED"
    record.status = status
    val saved = itcRepository.save(record)
    if (status == "RECONCILED" && !wasReconciled) {
      publish(
        eventType = "supplyplus.itc_reconciled",
        entityType = "itc_reconciliation",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "itcId" to saved.id,
            "period" to saved.period,
            "booksTaxInr" to saved.booksTaxInr,
            "portalTaxInr" to saved.portalTaxInr,
            "mismatchInr" to saved.mismatchInr,
            "status" to saved.status,
          ),
      )
    }
    return ItcReconciliationDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val vendors = vendorRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val tenders = tenderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val contracts = rateContractRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val grns = grnRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val returns = returnRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val coldChain = coldChainRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val consignments = consignmentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val itc = itcRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "pendingVendors" to vendors.count { it.status == "PENDING" },
      "verifiedVendors" to vendors.count { it.status == "VERIFIED" },
      "openTenders" to tenders.count { it.status == "PUBLISHED" || it.status == "EVALUATED" },
      "activeRateContracts" to contracts.count { it.status == "ACTIVE" },
      "pendingGrns" to grns.count { it.status == "RECEIVED" },
      "openReturns" to returns.count { it.status == "REQUESTED" || it.status == "APPROVED" },
      "coldChainExcursions" to coldChain.count { it.status == "EXCURSION" },
      "consignedImplants" to consignments.count { it.status == "CONSIGNED" || it.status == "PARTIAL" },
      "pendingItc" to itc.count { it.status == "PENDING" || it.status == "MISMATCH" },
    )
  }
}
