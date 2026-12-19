package com.squamed.core.ops.service

import com.squamed.core.masterdata.repository.VendorRepository
import com.squamed.core.ops.api.RateContractCreateDto
import com.squamed.core.ops.api.RateContractView
import com.squamed.core.ops.api.StockTagCreateDto
import com.squamed.core.ops.api.StockTagStatusDto
import com.squamed.core.ops.api.StockTagView
import com.squamed.core.ops.api.StockTransferCreateDto
import com.squamed.core.ops.api.StockTransferView
import com.squamed.core.ops.api.TenderAwardDto
import com.squamed.core.ops.api.TenderBidCreateDto
import com.squamed.core.ops.api.TenderBidEvaluateDto
import com.squamed.core.ops.api.TenderBidView
import com.squamed.core.ops.api.TenderCreateDto
import com.squamed.core.ops.api.TenderView
import com.squamed.core.ops.api.VendorInvoiceCreateDto
import com.squamed.core.ops.api.VendorInvoicePayDto
import com.squamed.core.ops.api.VendorInvoiceView
import com.squamed.core.ops.api.VendorScorecardCreateDto
import com.squamed.core.ops.api.VendorScorecardView
import com.squamed.core.ops.domain.RateContract
import com.squamed.core.ops.domain.StockTag
import com.squamed.core.ops.domain.StockTransfer
import com.squamed.core.ops.domain.StockTransferLine
import com.squamed.core.ops.domain.Tender
import com.squamed.core.ops.domain.TenderBid
import com.squamed.core.ops.domain.VendorInvoice
import com.squamed.core.ops.domain.VendorPayment
import com.squamed.core.ops.domain.VendorScorecard
import com.squamed.core.ops.repository.GoodsReceiptLineRepository
import com.squamed.core.ops.repository.GoodsReceiptRepository
import com.squamed.core.ops.repository.PurchaseOrderRepository
import com.squamed.core.ops.repository.RateContractRepository
import com.squamed.core.ops.repository.RequisitionLineRepository
import com.squamed.core.ops.repository.StockTagRepository
import com.squamed.core.ops.repository.StockTransferLineRepository
import com.squamed.core.ops.repository.StockTransferRepository
import com.squamed.core.ops.repository.TenderBidRepository
import com.squamed.core.ops.repository.TenderRepository
import com.squamed.core.ops.repository.VendorInvoiceRepository
import com.squamed.core.ops.repository.VendorPaymentRepository
import com.squamed.core.ops.repository.VendorScorecardRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@Service
class ProcurementDepthService(
  private val invoiceRepository: VendorInvoiceRepository,
  private val scorecardRepository: VendorScorecardRepository,
  private val rateContractRepository: RateContractRepository,
  private val tenderRepository: TenderRepository,
  private val tenderBidRepository: TenderBidRepository,
  private val transferRepository: StockTransferRepository,
  private val transferLineRepository: StockTransferLineRepository,
  private val stockTagRepository: StockTagRepository,
  private val vendorRepository: VendorRepository,
  private val orderRepository: PurchaseOrderRepository,
  private val requisitionLineRepository: RequisitionLineRepository,
  private val receiptRepository: GoodsReceiptRepository,
  private val receiptLineRepository: GoodsReceiptLineRepository,
  private val vendorPaymentRepository: VendorPaymentRepository,
) {
  private fun requireVendor(
    hospitalId: UUID,
    vendorId: UUID,
  ) {
    val vendor = vendorRepository.findById(vendorId).orElseThrow { IllegalArgumentException("VENDOR_NOT_FOUND") }
    if (vendor.hospitalId != hospitalId) throw IllegalArgumentException("VENDOR_NOT_FOUND")
  }

  // ---- invoices + three-way match + payment ----
  @Transactional(readOnly = true)
  fun invoices(
    hospitalId: UUID,
    status: String?,
  ): List<VendorInvoiceView> =
    (
      if (status.isNullOrBlank()) {
        invoiceRepository.findByHospitalIdOrderByCreatedAtDesc(
          hospitalId,
        )
      } else {
        invoiceRepository.findByHospitalIdAndMatchStatusOrderByCreatedAtDesc(hospitalId, status.uppercase())
      }
    ).map(VendorInvoiceView::from)

  @Transactional
  fun createInvoice(
    hospitalId: UUID,
    dto: VendorInvoiceCreateDto,
    actorId: UUID?,
  ): VendorInvoiceView {
    requireVendor(hospitalId, dto.vendorId)
    if (dto.invoiceNumber.isBlank()) throw IllegalArgumentException("INVOICE_NUMBER_REQUIRED")
    if (dto.totalAmount.signum() <= 0) throw IllegalArgumentException("INVOICE_AMOUNT_INVALID")
    dto.poId?.let { poId ->
      val order = orderRepository.findByIdAndHospitalId(poId, hospitalId) ?: throw IllegalArgumentException("ORDER_NOT_FOUND")
      if (order.vendorId != null && order.vendorId != dto.vendorId) throw IllegalArgumentException("INVOICE_VENDOR_MISMATCH")
    }
    dto.grnId?.let { grnId ->
      receiptRepository.findByIdAndHospitalId(grnId, hospitalId) ?: throw IllegalArgumentException("RECEIPT_NOT_FOUND")
    }
    val saved =
      invoiceRepository.save(
        VendorInvoice(
          hospitalId = hospitalId,
          vendorId = dto.vendorId,
          poId = dto.poId,
          grnId = dto.grnId,
          invoiceNumber = dto.invoiceNumber.trim(),
          invoiceDate = dto.invoiceDate,
          subtotal = dto.subtotal,
          taxAmount = dto.taxAmount,
          totalAmount = dto.totalAmount,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return VendorInvoiceView.from(saved)
  }

  @Transactional
  fun matchInvoice(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): VendorInvoiceView {
    val invoice = invoiceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("INVOICE_NOT_FOUND")
    if (invoice.matchStatus in setOf("APPROVED", "PAID", "PARTIAL")) throw IllegalStateException("INVOICE_ALREADY_APPROVED")
    val matched: BigDecimal? =
      when {
        invoice.grnId != null -> {
          val receipt = receiptRepository.findByIdAndHospitalId(invoice.grnId!!, hospitalId) ?: throw IllegalArgumentException("RECEIPT_NOT_FOUND")
          val order = orderRepository.findByIdAndHospitalId(receipt.poId, hospitalId)
          val unitPrices =
            order?.let { requisitionLineRepository.findByRequisitionId(it.requisitionId).associate { l -> l.itemCode to l.unitPriceInr } } ?: emptyMap()
          receiptLineRepository.findByGrnId(receipt.id!!).fold(BigDecimal.ZERO) { acc, line ->
            val price = line.unitPrice ?: unitPrices[line.itemCode] ?: BigDecimal.ZERO
            acc.add(price.multiply(BigDecimal.valueOf(line.quantity.toLong())))
          }
        }

        invoice.poId != null -> {
          val order = orderRepository.findByIdAndHospitalId(invoice.poId!!, hospitalId) ?: throw IllegalArgumentException("ORDER_NOT_FOUND")
          requisitionLineRepository.findByRequisitionId(order.requisitionId).fold(BigDecimal.ZERO) { acc, line ->
            acc.add(line.unitPriceInr.multiply(BigDecimal.valueOf(line.quantity.toLong())))
          }
        }

        else -> {
          null
        }
      }
    if (matched == null) {
      invoice.matchedAmount = null
      invoice.matchStatus = "MISMATCH"
      invoice.mismatchReason = "INVOICE_NOT_LINKED_TO_PO_OR_GRN"
    } else {
      invoice.matchedAmount = matched.setScale(2, RoundingMode.HALF_UP)
      val diff = invoice.totalAmount.subtract(matched).abs()
      if (diff <= BigDecimal("0.01")) {
        invoice.matchStatus = "MATCHED"
        invoice.mismatchReason = null
      } else {
        invoice.matchStatus = "MISMATCH"
        invoice.mismatchReason = "INVOICE_TOTAL_DOES_NOT_MATCH_PO_GRN"
      }
    }
    invoice.updatedBy = actorId
    return VendorInvoiceView.from(invoiceRepository.save(invoice))
  }

  @Transactional
  fun approveInvoice(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): VendorInvoiceView {
    val invoice = invoiceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("INVOICE_NOT_FOUND")
    if (invoice.matchStatus != "MATCHED") throw IllegalStateException("INVOICE_NOT_MATCHED")
    invoice.matchStatus = "APPROVED"
    invoice.approvedBy = actorId
    invoice.approvedAt = Instant.now()
    invoice.updatedBy = actorId
    return VendorInvoiceView.from(invoiceRepository.save(invoice))
  }

  @Transactional
  fun payInvoice(
    id: UUID,
    hospitalId: UUID,
    dto: VendorInvoicePayDto,
    actorId: UUID?,
  ): VendorInvoiceView {
    val invoice = invoiceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("INVOICE_NOT_FOUND")
    if (invoice.matchStatus !in setOf("APPROVED", "PARTIAL")) throw IllegalStateException("INVOICE_NOT_APPROVED")
    if (dto.amount.signum() <= 0) throw IllegalArgumentException("PAYMENT_AMOUNT_INVALID")
    val outstanding = invoice.totalAmount.subtract(invoice.paidAmount)
    if (dto.amount > outstanding) throw IllegalArgumentException("PAYMENT_EXCEEDS_OUTSTANDING")
    vendorPaymentRepository.save(
      VendorPayment(
        hospitalId = hospitalId,
        vendorId = invoice.vendorId,
        poId = invoice.poId,
        amountInr = dto.amount,
        method =
          dto.method
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "BANK_TRANSFER",
        reference = dto.reference ?: invoice.invoiceNumber,
        paidAt = Instant.now(),
        notes = "Invoice ${invoice.invoiceNumber}",
      ).also { it.createdBy = actorId },
    )
    invoice.paidAmount = invoice.paidAmount.add(dto.amount)
    invoice.matchStatus = if (invoice.paidAmount >= invoice.totalAmount) "PAID" else "PARTIAL"
    invoice.updatedBy = actorId
    return VendorInvoiceView.from(invoiceRepository.save(invoice))
  }

  // ---- vendor scorecards ----
  @Transactional(readOnly = true)
  fun scorecards(
    hospitalId: UUID,
    vendorId: UUID?,
  ): List<VendorScorecardView> =
    (
      if (vendorId !=
        null
      ) {
        scorecardRepository.findByHospitalIdAndVendorIdOrderByPeriodEndDesc(hospitalId, vendorId)
      } else {
        scorecardRepository.findByHospitalIdOrderByPeriodEndDesc(hospitalId)
      }
    ).map(VendorScorecardView::from)

  @Transactional
  fun createScorecard(
    hospitalId: UUID,
    dto: VendorScorecardCreateDto,
    actorId: UUID?,
  ): VendorScorecardView {
    requireVendor(hospitalId, dto.vendorId)
    if (dto.periodEnd.isBefore(dto.periodStart)) throw IllegalArgumentException("SCORECARD_PERIOD_INVALID")
    val start = dto.periodStart.atStartOfDay(ZoneOffset.UTC).toInstant()
    val end =
      dto.periodEnd
        .plusDays(1)
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
    val orders =
      orderRepository.findByHospitalIdOrderByIssuedAtDesc(hospitalId).filter {
        it.vendorId == dto.vendorId && !it.issuedAt.isBefore(start) && it.issuedAt.isBefore(end)
      }
    val orderIds = orders.mapNotNull { it.id }.toSet()
    val receipts = receiptRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).filter { receipt -> receipt.poId?.let { it in orderIds } == true }
    val receivedOrders = orders.count { it.status == "RECEIVED" }
    val onTime = receipts.mapNotNull { it.createdAt }.count { !it.isAfter(end) }
    val defects =
      invoiceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count {
        it.vendorId == dto.vendorId && it.matchStatus == "MISMATCH" &&
          it.createdAt != null && !it.createdAt!!.isBefore(start) && it.createdAt!!.isBefore(end)
      }
    val deliveryDefault =
      if (orders.isEmpty()) {
        BigDecimal("5.00")
      } else {
        BigDecimal.valueOf((onTime.coerceAtMost(orders.size).toDouble() / orders.size.toDouble()) * 5.0).setScale(2, RoundingMode.HALF_UP)
      }
    val qualityDefault =
      if (orders.isEmpty()) {
        BigDecimal("5.00")
      } else {
        BigDecimal.valueOf((1.0 - defects.toDouble() / orders.size.toDouble()).coerceIn(0.0, 1.0) * 5.0).setScale(2, RoundingMode.HALF_UP)
      }
    val quality = dto.qualityScore ?: qualityDefault
    val delivery = dto.deliveryScore ?: deliveryDefault
    val price = dto.priceScore ?: BigDecimal("5.00")
    val service = dto.serviceScore ?: BigDecimal("5.00")
    val overall = listOf(quality, delivery, price, service).fold(BigDecimal.ZERO) { acc, v -> acc.add(v) }.divide(BigDecimal("4"), 2, RoundingMode.HALF_UP)
    val saved =
      scorecardRepository.save(
        VendorScorecard(
          hospitalId = hospitalId,
          vendorId = dto.vendorId,
          periodStart = dto.periodStart,
          periodEnd = dto.periodEnd,
          qualityScore = quality,
          deliveryScore = delivery,
          priceScore = price,
          serviceScore = service,
          overallScore = overall,
          ordersCount = orders.size,
          onTimeCount = onTime,
          defectCount = defects,
          notes = dto.notes,
          scoredBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return VendorScorecardView.from(saved)
  }

  // ---- rate contracts ----
  @Transactional(readOnly = true)
  fun rateContracts(hospitalId: UUID): List<RateContractView> =
    rateContractRepository.findByHospitalIdOrderByValidToDesc(hospitalId).map(RateContractView::from)

  @Transactional
  fun createRateContract(
    hospitalId: UUID,
    dto: RateContractCreateDto,
    actorId: UUID?,
  ): RateContractView {
    requireVendor(hospitalId, dto.vendorId)
    if (dto.itemCode.isBlank() || dto.itemName.isBlank()) throw IllegalArgumentException("RATE_CONTRACT_ITEM_REQUIRED")
    if (dto.rate.signum() <= 0) throw IllegalArgumentException("RATE_CONTRACT_RATE_INVALID")
    if (dto.validTo.isBefore(dto.validFrom)) throw IllegalArgumentException("RATE_CONTRACT_DATES_INVALID")
    val saved =
      rateContractRepository.save(
        RateContract(
          hospitalId = hospitalId,
          vendorId = dto.vendorId,
          contractRef = dto.contractRef,
          itemCode = dto.itemCode.trim(),
          itemName = dto.itemName.trim(),
          rate = dto.rate,
          unit =
            dto.unit
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "UNIT",
          minQuantity = dto.minQuantity.coerceAtLeast(0),
          validFrom = dto.validFrom,
          validTo = dto.validTo,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return RateContractView.from(saved)
  }

  @Transactional
  fun setRateContractStatus(
    id: UUID,
    hospitalId: UUID,
    status: String,
    actorId: UUID?,
  ): RateContractView {
    val contract = rateContractRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RATE_CONTRACT_NOT_FOUND")
    val next = status.trim().uppercase()
    if (next !in setOf("ACTIVE", "EXPIRED", "SUSPENDED")) throw IllegalArgumentException("RATE_CONTRACT_STATUS_INVALID")
    contract.status = next
    contract.updatedBy = actorId
    return RateContractView.from(rateContractRepository.save(contract))
  }

  // ---- tenders ----
  @Transactional(readOnly = true)
  fun tenders(hospitalId: UUID): List<TenderView> = tenderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map(TenderView::from)

  @Transactional
  fun createTender(
    hospitalId: UUID,
    dto: TenderCreateDto,
    actorId: UUID?,
  ): TenderView {
    if (dto.title.isBlank()) throw IllegalArgumentException("TENDER_TITLE_REQUIRED")
    val count = tenderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).size
    val number = dto.tenderNumber?.trim()?.ifEmpty { null } ?: "TND-%06d".format(count + 1)
    val saved =
      tenderRepository.save(
        Tender(
          hospitalId = hospitalId,
          tenderNumber = number,
          title = dto.title.trim(),
          description = dto.description,
          category = dto.category,
          estimatedValue = dto.estimatedValue,
          submissionDeadline = dto.submissionDeadline,
        ).also { it.createdBy = actorId },
      )
    return TenderView.from(saved)
  }

  @Transactional
  fun publishTender(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): TenderView {
    val tender = tenderRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("TENDER_NOT_FOUND")
    if (tender.status != "DRAFT") throw IllegalStateException("TENDER_NOT_DRAFT")
    tender.status = "PUBLISHED"
    tender.publishDate = LocalDate.now()
    tender.updatedBy = actorId
    return TenderView.from(tenderRepository.save(tender))
  }

  @Transactional
  fun awardTender(
    id: UUID,
    hospitalId: UUID,
    dto: TenderAwardDto,
    actorId: UUID?,
  ): TenderView {
    val tender = tenderRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("TENDER_NOT_FOUND")
    if (tender.status !in setOf("PUBLISHED", "EVALUATION")) throw IllegalStateException("TENDER_NOT_AWARDABLE")
    val bid =
      dto.bidId?.let { bidId ->
        val found = tenderBidRepository.findByIdAndHospitalId(bidId, hospitalId) ?: throw IllegalArgumentException("TENDER_BID_NOT_FOUND")
        if (found.tenderId != id) throw IllegalArgumentException("TENDER_BID_NOT_FOUND")
        found
      }
    val vendorId = bid?.vendorId ?: dto.vendorId ?: throw IllegalArgumentException("TENDER_AWARD_VENDOR_REQUIRED")
    requireVendor(hospitalId, vendorId)
    tenderBidRepository.findByTenderIdOrderByBidAmountAsc(id).forEach { row ->
      row.status =
        if (bid != null && row.id == bid.id) {
          "SELECTED"
        } else if (row.status != "DISQUALIFIED") {
          "NOT_SELECTED"
        } else {
          row.status
        }
      row.updatedBy = actorId
      tenderBidRepository.save(row)
    }
    tender.status = "AWARDED"
    tender.awardedVendorId = vendorId
    tender.awardedAmount = dto.awardedAmount ?: bid?.bidAmount
    tender.awardNotes = dto.awardNotes
    tender.updatedBy = actorId
    return TenderView.from(tenderRepository.save(tender))
  }

  @Transactional(readOnly = true)
  fun tenderBids(
    tenderId: UUID,
    hospitalId: UUID,
  ): List<TenderBidView> {
    tenderRepository.findByIdAndHospitalId(tenderId, hospitalId) ?: throw IllegalArgumentException("TENDER_NOT_FOUND")
    return tenderBidRepository.findByTenderIdOrderByBidAmountAsc(tenderId).map(TenderBidView::from)
  }

  @Transactional
  fun submitTenderBid(
    tenderId: UUID,
    hospitalId: UUID,
    dto: TenderBidCreateDto,
    actorId: UUID?,
  ): TenderBidView {
    val tender = tenderRepository.findByIdAndHospitalId(tenderId, hospitalId) ?: throw IllegalArgumentException("TENDER_NOT_FOUND")
    if (tender.status !in setOf("PUBLISHED", "EVALUATION")) throw IllegalStateException("TENDER_NOT_OPEN_FOR_BIDS")
    val deadline = tender.submissionDeadline
    if (deadline != null && deadline.isBefore(LocalDate.now())) throw IllegalStateException("TENDER_DEADLINE_PASSED")
    requireVendor(hospitalId, dto.vendorId)
    if (dto.bidAmount.signum() <= 0) throw IllegalArgumentException("TENDER_BID_AMOUNT_INVALID")
    if (tenderBidRepository.findByTenderIdAndVendorId(tenderId, dto.vendorId) != null) throw IllegalStateException("TENDER_BID_DUPLICATE")
    val saved =
      tenderBidRepository.save(
        TenderBid(
          hospitalId = hospitalId,
          tenderId = tenderId,
          vendorId = dto.vendorId,
          bidAmount = dto.bidAmount,
          technicalScore = dto.technicalScore,
          commercialScore = dto.commercialScore,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return TenderBidView.from(saved)
  }

  @Transactional
  fun evaluateTenderBid(
    bidId: UUID,
    hospitalId: UUID,
    dto: TenderBidEvaluateDto,
    actorId: UUID?,
  ): TenderBidView {
    val bid = tenderBidRepository.findByIdAndHospitalId(bidId, hospitalId) ?: throw IllegalArgumentException("TENDER_BID_NOT_FOUND")
    val tender = tenderRepository.findByIdAndHospitalId(bid.tenderId, hospitalId) ?: throw IllegalArgumentException("TENDER_NOT_FOUND")
    if (tender.status !in setOf("PUBLISHED", "EVALUATION")) throw IllegalStateException("TENDER_NOT_EVALUABLE")
    if (tender.status == "PUBLISHED") {
      tender.status = "EVALUATION"
      tender.updatedBy = actorId
      tenderRepository.save(tender)
    }
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "QUALIFIED"
    if (status !in setOf("QUALIFIED", "DISQUALIFIED")) throw IllegalArgumentException("TENDER_BID_STATUS_INVALID")
    bid.technicalScore = dto.technicalScore
    bid.commercialScore = dto.commercialScore
    bid.status = status
    dto.notes?.let { bid.notes = it }
    bid.updatedBy = actorId
    return TenderBidView.from(tenderBidRepository.save(bid))
  }

  // ---- stock transfers ----
  @Transactional(readOnly = true)
  fun stockTransfers(hospitalId: UUID): List<StockTransferView> =
    transferRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map { transfer ->
      StockTransferView.from(transfer, transferLineRepository.findByTransferId(transfer.id!!))
    }

  @Transactional
  fun createStockTransfer(
    hospitalId: UUID,
    dto: StockTransferCreateDto,
    actorId: UUID?,
  ): StockTransferView {
    val from = dto.fromLocation.trim()
    val to = dto.toLocation.trim()
    if (from.isEmpty() || to.isEmpty()) throw IllegalArgumentException("TRANSFER_LOCATIONS_REQUIRED")
    if (from.equals(to, ignoreCase = true)) throw IllegalArgumentException("TRANSFER_SAME_LOCATION")
    if (dto.lines.isEmpty()) throw IllegalArgumentException("TRANSFER_LINES_REQUIRED")
    if (dto.lines.any { it.quantity <= 0 || it.itemCode.isBlank() || it.itemName.isBlank() }) throw IllegalArgumentException("TRANSFER_LINE_INVALID")
    val count = transferRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).size
    val saved =
      transferRepository.save(
        StockTransfer(
          hospitalId = hospitalId,
          transferNumber = "TR-%06d".format(count + 1),
          fromLocation = from,
          toLocation = to,
          requestedBy = actorId,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    val lines =
      dto.lines.map { line ->
        transferLineRepository.save(
          StockTransferLine(
            transferId = saved.id!!,
            itemCode = line.itemCode.trim(),
            itemName = line.itemName.trim(),
            quantity = line.quantity,
            batchNumber = line.batchNumber,
            expiryDate = line.expiryDate,
            notes = line.notes,
          ).also { it.createdBy = actorId },
        )
      }
    return StockTransferView.from(saved, lines)
  }

  @Transactional
  fun transitionStockTransfer(
    id: UUID,
    hospitalId: UUID,
    target: String,
    actorId: UUID?,
  ): StockTransferView {
    val transfer = transferRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("TRANSFER_NOT_FOUND")
    val next = target.trim().uppercase()
    val allowed =
      when (transfer.status) {
        "REQUESTED" -> setOf("IN_TRANSIT", "CANCELLED")
        "IN_TRANSIT" -> setOf("RECEIVED", "CANCELLED")
        else -> emptySet()
      }
    if (next !in allowed) throw IllegalStateException("TRANSFER_TRANSITION_INVALID")
    val now = Instant.now()
    transfer.status = next
    if (next == "IN_TRANSIT") transfer.shippedAt = now
    if (next == "RECEIVED") transfer.receivedAt = now
    transfer.updatedBy = actorId
    val saved = transferRepository.save(transfer)
    return StockTransferView.from(saved, transferLineRepository.findByTransferId(id))
  }

  // ---- barcode / RFID tags ----
  @Transactional(readOnly = true)
  fun stockTags(hospitalId: UUID): List<StockTagView> = stockTagRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map(StockTagView::from)

  @Transactional
  fun createStockTag(
    hospitalId: UUID,
    dto: StockTagCreateDto,
    actorId: UUID?,
  ): StockTagView {
    if (dto.itemCode.isBlank() || dto.itemName.isBlank()) throw IllegalArgumentException("STOCK_TAG_ITEM_REQUIRED")
    val type =
      dto.tagType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "BARCODE"
    if (type !in setOf("BARCODE", "RFID")) throw IllegalArgumentException("STOCK_TAG_TYPE_INVALID")
    val value = dto.tagValue?.trim()?.ifEmpty { null } ?: "${if (type == "RFID") "RF" else "BC"}-${UUID.randomUUID().toString().take(8).uppercase()}"
    if (stockTagRepository.findByHospitalIdAndTagValue(hospitalId, value) != null) throw IllegalStateException("STOCK_TAG_DUPLICATE")
    val saved =
      stockTagRepository.save(
        StockTag(
          hospitalId = hospitalId,
          itemCode = dto.itemCode.trim(),
          itemName = dto.itemName.trim(),
          tagType = type,
          tagValue = value,
          batchNumber = dto.batchNumber,
          expiryDate = dto.expiryDate,
          location = dto.location,
          assignedTo = dto.assignedTo,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return StockTagView.from(saved)
  }

  @Transactional
  fun scanStockTag(
    hospitalId: UUID,
    tagValue: String,
    actorId: UUID?,
  ): StockTagView {
    val tag = stockTagRepository.findByHospitalIdAndTagValue(hospitalId, tagValue.trim()) ?: throw IllegalArgumentException("STOCK_TAG_NOT_FOUND")
    if (tag.status == "VOID") throw IllegalStateException("STOCK_TAG_VOID")
    tag.lastScannedAt = Instant.now()
    tag.updatedBy = actorId
    return StockTagView.from(stockTagRepository.save(tag))
  }

  @Transactional
  fun updateStockTagStatus(
    id: UUID,
    hospitalId: UUID,
    dto: StockTagStatusDto,
    actorId: UUID?,
  ): StockTagView {
    val tag = stockTagRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("STOCK_TAG_NOT_FOUND")
    val next = dto.status.trim().uppercase()
    if (next !in setOf("ACTIVE", "ISSUED", "RETURNED", "VOID")) throw IllegalArgumentException("STOCK_TAG_STATUS_INVALID")
    tag.status = next
    dto.assignedTo?.let { tag.assignedTo = it }
    dto.notes?.let { tag.notes = it }
    tag.updatedBy = actorId
    return StockTagView.from(stockTagRepository.save(tag))
  }
}
