package com.squamed.core.ops.service

import com.squamed.core.masterdata.repository.VendorRepository
import com.squamed.core.ops.api.AutoScorecardDto
import com.squamed.core.ops.api.BinStockView
import com.squamed.core.ops.api.ItcClaimDto
import com.squamed.core.ops.api.ItcEntryView
import com.squamed.core.ops.api.ItcReverseDto
import com.squamed.core.ops.api.OrderView
import com.squamed.core.ops.api.RateContractCreateDto
import com.squamed.core.ops.api.RateContractView
import com.squamed.core.ops.api.ReceiptLineDto
import com.squamed.core.ops.api.ReceiptView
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
import com.squamed.core.ops.api.VendorPortalAccessDto
import com.squamed.core.ops.api.VendorPortalAccessView
import com.squamed.core.ops.api.VendorPortalBidSubmitDto
import com.squamed.core.ops.api.VendorPortalInvoiceSubmitDto
import com.squamed.core.ops.api.VendorPortalSubmissionView
import com.squamed.core.ops.api.VendorPortalSummaryView
import com.squamed.core.ops.api.VendorScorecardCreateDto
import com.squamed.core.ops.api.VendorScorecardView
import com.squamed.core.ops.domain.BinStock
import com.squamed.core.ops.domain.GstItcEntry
import com.squamed.core.ops.domain.RateContract
import com.squamed.core.ops.domain.StockTag
import com.squamed.core.ops.domain.StockTransfer
import com.squamed.core.ops.domain.StockTransferLine
import com.squamed.core.ops.domain.Tender
import com.squamed.core.ops.domain.TenderBid
import com.squamed.core.ops.domain.TenderItem
import com.squamed.core.ops.domain.VendorInvoice
import com.squamed.core.ops.domain.VendorInvoiceLine
import com.squamed.core.ops.domain.VendorPayment
import com.squamed.core.ops.domain.VendorPortalAccess
import com.squamed.core.ops.domain.VendorPortalSubmission
import com.squamed.core.ops.domain.VendorScorecard
import com.squamed.core.ops.repository.BinStockRepository
import com.squamed.core.ops.repository.GoodsReceiptLineRepository
import com.squamed.core.ops.repository.GoodsReceiptRepository
import com.squamed.core.ops.repository.GstItcEntryRepository
import com.squamed.core.ops.repository.PurchaseOrderRepository
import com.squamed.core.ops.repository.RateContractRepository
import com.squamed.core.ops.repository.RequisitionLineRepository
import com.squamed.core.ops.repository.StockTagRepository
import com.squamed.core.ops.repository.StockTransferLineRepository
import com.squamed.core.ops.repository.StockTransferRepository
import com.squamed.core.ops.repository.TenderBidRepository
import com.squamed.core.ops.repository.TenderItemRepository
import com.squamed.core.ops.repository.TenderRepository
import com.squamed.core.ops.repository.VendorInvoiceLineRepository
import com.squamed.core.ops.repository.VendorInvoiceRepository
import com.squamed.core.ops.repository.VendorPaymentRepository
import com.squamed.core.ops.repository.VendorPortalAccessRepository
import com.squamed.core.ops.repository.VendorPortalSubmissionRepository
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
  private val invoiceLineRepository: VendorInvoiceLineRepository,
  private val itcEntryRepository: GstItcEntryRepository,
  private val scorecardRepository: VendorScorecardRepository,
  private val rateContractRepository: RateContractRepository,
  private val tenderRepository: TenderRepository,
  private val tenderBidRepository: TenderBidRepository,
  private val tenderItemRepository: TenderItemRepository,
  private val transferRepository: StockTransferRepository,
  private val transferLineRepository: StockTransferLineRepository,
  private val stockTagRepository: StockTagRepository,
  private val vendorRepository: VendorRepository,
  private val orderRepository: PurchaseOrderRepository,
  private val requisitionLineRepository: RequisitionLineRepository,
  private val receiptRepository: GoodsReceiptRepository,
  private val receiptLineRepository: GoodsReceiptLineRepository,
  private val vendorPaymentRepository: VendorPaymentRepository,
  private val vendorPortalAccessRepository: VendorPortalAccessRepository,
  private val vendorPortalSubmissionRepository: VendorPortalSubmissionRepository,
  private val binStockRepository: BinStockRepository,
) {
  private val gstinPattern = Regex("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$")

  private fun requireVendor(
    hospitalId: UUID,
    vendorId: UUID,
  ) {
    val vendor = vendorRepository.findById(vendorId).orElseThrow { IllegalArgumentException("VENDOR_NOT_FOUND") }
    if (vendor.hospitalId != hospitalId) throw IllegalArgumentException("VENDOR_NOT_FOUND")
  }

  private fun invoiceView(invoice: VendorInvoice) =
    VendorInvoiceView.from(invoice, invoice.id?.let { invoiceLineRepository.findByInvoiceId(it) } ?: emptyList())

  private fun findActiveContract(
    hospitalId: UUID,
    vendorId: UUID,
    itemCode: String,
    date: LocalDate,
  ): RateContract? =
    rateContractRepository
      .findByHospitalIdAndVendorId(hospitalId, vendorId)
      .filter { it.status == "ACTIVE" && it.itemCode.equals(itemCode, ignoreCase = true) && !date.isBefore(it.validFrom) && !date.isAfter(it.validTo) }
      .maxByOrNull { it.validTo }

  private fun validateGstin(gstin: String?): String? {
    val trimmed = gstin?.trim()?.uppercase()?.ifEmpty { null } ?: return null
    if (!gstinPattern.matches(trimmed)) throw IllegalArgumentException("GSTIN_INVALID")
    return trimmed
  }

  // ---- invoices + three-way/GST match + ITC + payment ----
  @Transactional(readOnly = true)
  fun invoices(
    hospitalId: UUID,
    status: String?,
  ): List<VendorInvoiceView> =
    (
      if (status.isNullOrBlank()) {
        invoiceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      } else {
        invoiceRepository.findByHospitalIdAndMatchStatusOrderByCreatedAtDesc(hospitalId, status.uppercase())
      }
    ).map(::invoiceView)

  @Transactional(readOnly = true)
  fun invoice(
    id: UUID,
    hospitalId: UUID,
  ): VendorInvoiceView {
    val invoice = invoiceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("INVOICE_NOT_FOUND")
    return invoiceView(invoice)
  }

  @Transactional
  fun createInvoice(
    hospitalId: UUID,
    dto: VendorInvoiceCreateDto,
    actorId: UUID?,
  ): VendorInvoiceView {
    requireVendor(hospitalId, dto.vendorId)
    if (dto.invoiceNumber.isBlank()) throw IllegalArgumentException("INVOICE_NUMBER_REQUIRED")
    if (dto.totalAmount.signum() <= 0 && dto.lines.isEmpty()) throw IllegalArgumentException("INVOICE_AMOUNT_INVALID")
    val gstin = validateGstin(dto.supplierGstin)
    dto.poId?.let { poId ->
      val order = orderRepository.findByIdAndHospitalId(poId, hospitalId) ?: throw IllegalArgumentException("ORDER_NOT_FOUND")
      if (order.vendorId != null && order.vendorId != dto.vendorId) throw IllegalArgumentException("INVOICE_VENDOR_MISMATCH")
    }
    dto.grnId?.let { grnId ->
      receiptRepository.findByIdAndHospitalId(grnId, hospitalId) ?: throw IllegalArgumentException("RECEIPT_NOT_FOUND")
    }
    val invoiceType =
      dto.invoiceType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "GST"
    if (invoiceType !in setOf("GST", "BILL_OF_SUPPLY", "DEBIT_NOTE", "CREDIT_NOTE")) throw IllegalArgumentException("INVOICE_TYPE_INVALID")
    val invoice =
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
        supplierGstin = gstin,
        placeOfSupply = dto.placeOfSupply?.trim()?.ifEmpty { null },
        invoiceType = invoiceType,
        cgstAmount = dto.cgstAmount ?: BigDecimal.ZERO,
        sgstAmount = dto.sgstAmount ?: BigDecimal.ZERO,
        igstAmount = dto.igstAmount ?: BigDecimal.ZERO,
        cessAmount = dto.cessAmount ?: BigDecimal.ZERO,
        tdsAmount = dto.tdsAmount ?: BigDecimal.ZERO,
        reverseCharge = dto.reverseCharge ?: false,
        itcEligible = dto.itcEligible ?: true,
        irn = dto.irn?.trim()?.ifEmpty { null },
        ewayBillNo = dto.ewayBillNo?.trim()?.ifEmpty { null },
        creditDays = dto.creditDays,
        dueDate = dto.creditDays?.let { dto.invoiceDate.plusDays(it.toLong()) },
      ).also { it.createdBy = actorId }
    if (dto.lines.isNotEmpty()) {
      val gstLines =
        dto.lines.map { line ->
          if (line.itemCode.isBlank()) throw IllegalArgumentException("INVOICE_LINE_ITEM_REQUIRED")
          if (line.quantity <= 0 || line.unitPrice.signum() < 0) throw IllegalArgumentException("INVOICE_LINE_INVALID")
          val taxable = line.unitPrice.multiply(BigDecimal.valueOf(line.quantity.toLong())).setScale(2, RoundingMode.HALF_UP)
          val explicitCgst = line.cgstAmount
          val explicitSgst = line.sgstAmount
          val explicitIgst = line.igstAmount
          val explicitCess = line.cessAmount
          val totalGst = taxable.multiply(line.gstRate).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
          val cgst =
            explicitCgst
              ?: if (explicitIgst != null && explicitIgst.signum() > 0) BigDecimal.ZERO else totalGst.divide(BigDecimal("2"), 2, RoundingMode.HALF_UP)
          val sgst = explicitSgst ?: if (explicitIgst != null && explicitIgst.signum() > 0) BigDecimal.ZERO else totalGst.subtract(cgst)
          val igst = explicitIgst ?: BigDecimal.ZERO
          val cess = explicitCess ?: BigDecimal.ZERO
          line to (taxable to listOf(cgst, sgst, igst, cess))
        }
      val subtotal = gstLines.fold(BigDecimal.ZERO) { acc, (_, values) -> acc.add(values.first) }
      val cgstTotal = gstLines.fold(BigDecimal.ZERO) { acc, (_, values) -> acc.add(values.second[0]) }
      val sgstTotal = gstLines.fold(BigDecimal.ZERO) { acc, (_, values) -> acc.add(values.second[1]) }
      val igstTotal = gstLines.fold(BigDecimal.ZERO) { acc, (_, values) -> acc.add(values.second[2]) }
      val cessTotal = gstLines.fold(BigDecimal.ZERO) { acc, (_, values) -> acc.add(values.second[3]) }
      val total =
        subtotal
          .add(cgstTotal)
          .add(sgstTotal)
          .add(igstTotal)
          .add(cessTotal)
      if (dto.totalAmount.signum() > 0 && dto.totalAmount.subtract(total).abs() > BigDecimal("0.01")) {
        throw IllegalArgumentException("INVOICE_TOTAL_MISMATCH")
      }
      invoice.subtotal = subtotal
      invoice.cgstAmount = cgstTotal
      invoice.sgstAmount = sgstTotal
      invoice.igstAmount = igstTotal
      invoice.cessAmount = cessTotal
      invoice.taxAmount = cgstTotal.add(sgstTotal).add(igstTotal).add(cessTotal)
      invoice.totalAmount = total
    } else if (invoice.invoiceType == "GST" && invoice.cgstAmount
        .add(invoice.sgstAmount)
        .add(invoice.igstAmount)
        .add(invoice.cessAmount)
        .signum() == 0
    ) {
      // legacy invoices carry a single tax amount; mirror it into IGST so GST reconciliation is coherent.
      invoice.igstAmount = invoice.taxAmount
    }
    val saved = invoiceRepository.save(invoice)
    if (dto.lines.isNotEmpty()) {
      val gstLines =
        dto.lines.map { line ->
          val taxable = line.unitPrice.multiply(BigDecimal.valueOf(line.quantity.toLong())).setScale(2, RoundingMode.HALF_UP)
          val totalGst = taxable.multiply(line.gstRate).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
          val explicitIgst = line.igstAmount
          val cgst =
            line.cgstAmount
              ?: if (explicitIgst != null && explicitIgst.signum() > 0) BigDecimal.ZERO else totalGst.divide(BigDecimal("2"), 2, RoundingMode.HALF_UP)
          val sgst = line.sgstAmount ?: if (explicitIgst != null && explicitIgst.signum() > 0) BigDecimal.ZERO else totalGst.subtract(cgst)
          val igst = explicitIgst ?: BigDecimal.ZERO
          val cess = line.cessAmount ?: BigDecimal.ZERO
          VendorInvoiceLine(
            invoiceId = saved.id!!,
            itemCode = line.itemCode.trim(),
            itemName = line.itemName,
            hsnCode = line.hsnCode?.trim()?.ifEmpty { null },
            quantity = line.quantity,
            unitPrice = line.unitPrice.setScale(2, RoundingMode.HALF_UP),
            taxableValue = taxable,
            gstRate = line.gstRate,
            cgstAmount = cgst,
            sgstAmount = sgst,
            igstAmount = igst,
            cessAmount = cess,
            lineTotal =
              taxable
                .add(cgst)
                .add(sgst)
                .add(igst)
                .add(cess),
          ).also { it.createdBy = actorId }
        }
      invoiceLineRepository.saveAll(gstLines)
    }
    if (saved.itcEligible && !saved.reverseCharge) {
      ensureItcEntry(saved, actorId)
    }
    return invoiceView(saved)
  }

  @Transactional
  fun matchInvoice(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): VendorInvoiceView {
    val invoice = invoiceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("INVOICE_NOT_FOUND")
    if (invoice.matchStatus in setOf("APPROVED", "PAID", "PARTIAL")) throw IllegalStateException("INVOICE_ALREADY_APPROVED")
    val reasons = mutableListOf<String>()
    val lines = invoiceLineRepository.findByInvoiceId(id)
    val grnLines =
      invoice.grnId?.let { grnId ->
        receiptLineRepository.findByGrnId(grnId).associateBy { it.itemCode }
      } ?: emptyMap()
    val order =
      invoice.poId?.let { orderRepository.findByIdAndHospitalId(it, hospitalId) }
        ?: invoice.grnId?.let { grnId ->
          receiptRepository.findByIdAndHospitalId(grnId, hospitalId)?.let { receipt -> orderRepository.findByIdAndHospitalId(receipt.poId, hospitalId) }
        }
    val reqLines = order?.let { requisitionLineRepository.findByRequisitionId(it.requisitionId).associateBy { l -> l.itemCode } } ?: emptyMap()
    if (lines.isNotEmpty()) {
      var lineSum = BigDecimal.ZERO
      lines.forEach { line ->
        val grnLine = grnLines[line.itemCode]
        val reqLine = reqLines[line.itemCode]
        val expectedQty = grnLine?.quantity ?: reqLine?.quantity ?: 0
        line.matchedQuantity = minOf(line.quantity, expectedQty)
        if (expectedQty > 0 && line.quantity > expectedQty) reasons += "LINE_QTY_MISMATCH:${line.itemCode}"
        val expectedPrice = grnLine?.unitPrice ?: reqLine?.unitPriceInr
        if (expectedPrice != null && line.unitPrice.subtract(expectedPrice).abs() > BigDecimal("0.01")) {
          reasons += "LINE_PRICE_MISMATCH:${line.itemCode}"
        }
        val contract = findActiveContract(hospitalId, invoice.vendorId, line.itemCode, invoice.invoiceDate)
        if (contract != null) {
          line.rateContractId = contract.id
          line.rateContractRate = contract.rate
          val variance = line.unitPrice.subtract(contract.rate)
          line.rateVariance = variance.abs().multiply(BigDecimal.valueOf(line.quantity.toLong())).setScale(2, RoundingMode.HALF_UP)
          if (variance.abs() > BigDecimal("0.01")) reasons += "RATE_CONTRACT_MISMATCH:${line.itemCode}"
        }
        line.updatedBy = actorId
        invoiceLineRepository.save(line)
        lineSum = lineSum.add(line.lineTotal)
      }
      if (invoice.totalAmount.subtract(lineSum).abs() > BigDecimal("0.01")) reasons += "INVOICE_TOTAL_DOES_NOT_MATCH_LINES"
    }
    // GST validation
    if (invoice.invoiceType == "GST") {
      if (invoice.supplierGstin.isNullOrBlank()) {
        reasons += "SUPPLIER_GSTIN_REQUIRED"
      } else if (!gstinPattern.matches(invoice.supplierGstin!!)) {
        reasons += "SUPPLIER_GSTIN_INVALID"
      }
    }
    val componentTax =
      invoice.cgstAmount
        .add(invoice.sgstAmount)
        .add(invoice.igstAmount)
        .add(invoice.cessAmount)
    val gstTax = if (componentTax.signum() > 0) componentTax else invoice.taxAmount
    val gstTotal = invoice.subtotal.add(gstTax).subtract(invoice.tdsAmount)
    if (gstTotal.subtract(invoice.totalAmount).abs() > BigDecimal("0.01")) reasons += "GST_TOTAL_MISMATCH"
    // existing three-way match amount
    val matched: BigDecimal? =
      when {
        invoice.grnId != null -> {
          val receipt = receiptRepository.findByIdAndHospitalId(invoice.grnId!!, hospitalId) ?: throw IllegalArgumentException("RECEIPT_NOT_FOUND")
          val unitPrices = reqLines.mapValues { it.value.unitPriceInr }
          receiptLineRepository.findByGrnId(receipt.id!!).fold(BigDecimal.ZERO) { acc, line ->
            val price = line.unitPrice ?: unitPrices[line.itemCode] ?: BigDecimal.ZERO
            acc.add(price.multiply(BigDecimal.valueOf(line.quantity.toLong())))
          }
        }

        invoice.poId != null -> {
          val po = orderRepository.findByIdAndHospitalId(invoice.poId!!, hospitalId) ?: throw IllegalArgumentException("ORDER_NOT_FOUND")
          requisitionLineRepository.findByRequisitionId(po.requisitionId).fold(BigDecimal.ZERO) { acc, line ->
            acc.add(line.unitPriceInr.multiply(BigDecimal.valueOf(line.quantity.toLong())))
          }
        }

        else -> {
          null
        }
      }
    if (matched == null) {
      invoice.matchedAmount = null
      reasons += "INVOICE_NOT_LINKED_TO_PO_OR_GRN"
    } else {
      invoice.matchedAmount = matched.setScale(2, RoundingMode.HALF_UP)
      val expectedMatched = invoice.subtotal.subtract(invoice.tdsAmount)
      if (invoice.totalAmount.subtract(matched).abs() > BigDecimal("0.01") && expectedMatched.subtract(matched).abs() > BigDecimal("0.01")) {
        reasons += "INVOICE_TOTAL_DOES_NOT_MATCH_PO_GRN"
      }
    }
    val gstReasons = reasons.filter { it.contains("GST") || it.startsWith("RATE_CONTRACT") || it.startsWith("LINE_") }
    invoice.gstMatchStatus = if (gstReasons.isEmpty()) "MATCHED" else "MISMATCH"
    invoice.gstMismatchReason = if (gstReasons.isEmpty()) null else gstReasons.joinToString("; ").take(600)
    if (reasons.isEmpty()) {
      invoice.matchStatus = "MATCHED"
      invoice.mismatchReason = null
    } else {
      invoice.matchStatus = "MISMATCH"
      invoice.mismatchReason = reasons.joinToString("; ").take(600)
    }
    invoice.updatedBy = actorId
    return invoiceView(invoiceRepository.save(invoice))
  }

  private fun ensureItcEntry(
    invoice: VendorInvoice,
    actorId: UUID?,
  ): GstItcEntry {
    val existing = itcEntryRepository.findByHospitalIdAndVendorInvoiceId(invoice.hospitalId, invoice.id!!)
    if (existing != null) return existing
    val componentTax =
      invoice.cgstAmount
        .add(invoice.sgstAmount)
        .add(invoice.igstAmount)
        .add(invoice.cessAmount)
    val totalItc = if (componentTax.signum() > 0) componentTax else invoice.taxAmount
    val entry =
      GstItcEntry(
        hospitalId = invoice.hospitalId,
        vendorInvoiceId = invoice.id!!,
        vendorId = invoice.vendorId,
        supplierGstin = invoice.supplierGstin,
        invoiceNumber = invoice.invoiceNumber,
        invoiceDate = invoice.invoiceDate,
        taxableValue = invoice.subtotal,
        cgstAmount = invoice.cgstAmount,
        sgstAmount = invoice.sgstAmount,
        igstAmount = invoice.igstAmount,
        cessAmount = invoice.cessAmount,
        totalItc = totalItc,
        eligible = invoice.itcEligible && !invoice.reverseCharge,
        status = "OPEN",
      ).also { it.createdBy = actorId }
    return itcEntryRepository.save(entry)
  }

  @Transactional
  fun approveInvoice(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): VendorInvoiceView {
    val invoice = invoiceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("INVOICE_NOT_FOUND")
    if (invoice.matchStatus != "MATCHED") throw IllegalStateException("INVOICE_NOT_MATCHED")
    if (invoice.gstMatchStatus != "MATCHED") throw IllegalStateException("INVOICE_GST_NOT_MATCHED")
    invoice.matchStatus = "APPROVED"
    invoice.approvedBy = actorId
    invoice.approvedAt = Instant.now()
    invoice.updatedBy = actorId
    val saved = invoiceRepository.save(invoice)
    if (saved.itcEligible && !saved.reverseCharge) {
      ensureItcEntry(saved, actorId)
    }
    return invoiceView(saved)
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
    return invoiceView(invoiceRepository.save(invoice))
  }

  // ---- GST ITC register ----
  @Transactional(readOnly = true)
  fun itcEntries(
    hospitalId: UUID,
    status: String? = null,
  ): List<ItcEntryView> =
    itcEntryRepository
      .findByHospitalIdOrderByInvoiceDateDesc(hospitalId)
      .filter { status.isNullOrBlank() || it.status.equals(status, ignoreCase = true) }
      .map(ItcEntryView::from)

  @Transactional
  fun claimItc(
    id: UUID,
    hospitalId: UUID,
    dto: ItcClaimDto,
    actorId: UUID?,
  ): ItcEntryView {
    val entry = itcEntryRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("ITC_ENTRY_NOT_FOUND")
    if (!entry.eligible) throw IllegalStateException("ITC_NOT_ELIGIBLE")
    if (entry.claimed) throw IllegalStateException("ITC_ALREADY_CLAIMED")
    if (entry.status == "REVERSED") throw IllegalStateException("ITC_REVERSED")
    val invoice = invoiceRepository.findByIdAndHospitalId(entry.vendorInvoiceId, hospitalId)
    if (invoice != null && invoice.matchStatus !in setOf("APPROVED", "PARTIAL", "PAID")) {
      throw IllegalStateException("INVOICE_NOT_APPROVED")
    }
    val period = dto.claimPeriod.trim()
    if (!Regex("^[0-9]{4}-[0-9]{2}$").matches(period)) throw IllegalArgumentException("ITC_CLAIM_PERIOD_INVALID")
    entry.claimed = true
    entry.claimPeriod = period
    entry.status = "CLAIMED"
    entry.claimedBy = actorId
    entry.claimedAt = Instant.now()
    dto.notes?.let { entry.notes = it }
    entry.updatedBy = actorId
    val saved = itcEntryRepository.save(entry)
    invoiceRepository.findByIdAndHospitalId(entry.vendorInvoiceId, hospitalId)?.let { invoice ->
      invoice.itcClaimed = true
      invoice.itcClaimPeriod = period
      invoice.updatedBy = actorId
      invoiceRepository.save(invoice)
    }
    return ItcEntryView.from(saved)
  }

  @Transactional
  fun reverseItc(
    id: UUID,
    hospitalId: UUID,
    dto: ItcReverseDto,
    actorId: UUID?,
  ): ItcEntryView {
    val entry = itcEntryRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("ITC_ENTRY_NOT_FOUND")
    if (dto.reason.isBlank()) throw IllegalArgumentException("ITC_REVERSAL_REASON_REQUIRED")
    if (entry.status == "REVERSED") throw IllegalStateException("ITC_ALREADY_REVERSED")
    entry.status = "REVERSED"
    entry.claimed = false
    entry.reversalReason = dto.reason.trim()
    entry.reversedAt = Instant.now()
    entry.updatedBy = actorId
    val saved = itcEntryRepository.save(entry)
    invoiceRepository.findByIdAndHospitalId(entry.vendorInvoiceId, hospitalId)?.let { invoice ->
      invoice.itcClaimed = false
      invoice.updatedBy = actorId
      invoiceRepository.save(invoice)
    }
    return ItcEntryView.from(saved)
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

  private fun computeScorecard(
    hospitalId: UUID,
    vendorId: UUID,
    dto: VendorScorecardCreateDto,
    actorId: UUID?,
  ): VendorScorecard {
    if (dto.periodEnd.isBefore(dto.periodStart)) throw IllegalArgumentException("SCORECARD_PERIOD_INVALID")
    val start = dto.periodStart.atStartOfDay(ZoneOffset.UTC).toInstant()
    val end =
      dto.periodEnd
        .plusDays(1)
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
    val orders =
      orderRepository.findByHospitalIdOrderByIssuedAtDesc(hospitalId).filter {
        it.vendorId == vendorId && !it.issuedAt.isBefore(start) && it.issuedAt.isBefore(end)
      }
    val orderIds = orders.mapNotNull { it.id }.toSet()
    val receipts = receiptRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).filter { receipt -> receipt.poId?.let { it in orderIds } == true }
    val onTime = receipts.mapNotNull { it.createdAt }.count { !it.isAfter(end) }
    val defects =
      invoiceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count {
        it.vendorId == vendorId && it.matchStatus == "MISMATCH" &&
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
    return VendorScorecard(
      hospitalId = hospitalId,
      vendorId = vendorId,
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
    ).also { it.createdBy = actorId }
  }

  @Transactional
  fun createScorecard(
    hospitalId: UUID,
    dto: VendorScorecardCreateDto,
    actorId: UUID?,
  ): VendorScorecardView {
    requireVendor(hospitalId, dto.vendorId)
    return VendorScorecardView.from(scorecardRepository.save(computeScorecard(hospitalId, dto.vendorId, dto, actorId)))
  }

  @Transactional
  fun autoGenerateScorecards(
    hospitalId: UUID,
    dto: AutoScorecardDto,
    actorId: UUID?,
  ): List<VendorScorecardView> {
    if (dto.periodEnd.isBefore(dto.periodStart)) throw IllegalArgumentException("SCORECARD_PERIOD_INVALID")
    val existing = scorecardRepository.findByHospitalIdOrderByPeriodEndDesc(hospitalId)
    val created = mutableListOf<VendorScorecard>()
    vendorRepository.findByHospitalIdOrderByNameAsc(hospitalId).filter { it.isActive }.forEach { vendor ->
      val vendorId = vendor.id ?: return@forEach
      val already = existing.any { it.vendorId == vendorId && it.periodStart == dto.periodStart && it.periodEnd == dto.periodEnd }
      if (!already) {
        val dtoForVendor = VendorScorecardCreateDto(vendorId = vendorId, periodStart = dto.periodStart, periodEnd = dto.periodEnd)
        created += scorecardRepository.save(computeScorecard(hospitalId, vendorId, dtoForVendor, actorId))
      }
    }
    return created.map(VendorScorecardView::from)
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
  private fun tenderView(tender: Tender) = TenderView.from(tender, tender.id?.let { tenderItemRepository.findByTenderIdOrderByIdAsc(it) } ?: emptyList())

  @Transactional(readOnly = true)
  fun tenders(hospitalId: UUID): List<TenderView> = tenderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map(::tenderView)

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
    val items =
      dto.items.map { item ->
        if (item.itemCode.isBlank() || item.itemName.isBlank()) throw IllegalArgumentException("TENDER_ITEM_REQUIRED")
        if (item.quantity <= 0) throw IllegalArgumentException("TENDER_ITEM_QUANTITY_INVALID")
        tenderItemRepository.save(
          TenderItem(
            hospitalId = hospitalId,
            tenderId = saved.id!!,
            itemCode = item.itemCode.trim(),
            itemName = item.itemName.trim(),
            quantity = item.quantity,
            unit =
              item.unit
                ?.trim()
                ?.uppercase()
                ?.ifEmpty { null } ?: "UNIT",
            estimatedRate = item.estimatedRate,
          ).also { it.createdBy = actorId },
        )
      }
    return TenderView.from(saved, items)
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
    return tenderView(tenderRepository.save(tender))
  }

  private fun createContractsFromTender(
    tender: Tender,
    vendorId: UUID,
    awardedAmount: BigDecimal?,
    actorId: UUID?,
  ) {
    val items = tender.id?.let { tenderItemRepository.findByTenderIdOrderByIdAsc(it) } ?: emptyList()
    if (items.isEmpty()) return
    val totalQty = items.sumOf { it.quantity }.coerceAtLeast(1)
    val today = LocalDate.now()
    items.forEach { item ->
      val rate =
        if (item.estimatedRate.signum() > 0) {
          item.estimatedRate
        } else if (awardedAmount != null && awardedAmount.signum() > 0) {
          awardedAmount.divide(BigDecimal.valueOf(totalQty.toLong()), 2, RoundingMode.HALF_UP)
        } else {
          BigDecimal.ZERO
        }
      if (rate.signum() > 0) {
        rateContractRepository.save(
          RateContract(
            hospitalId = tender.hospitalId,
            vendorId = vendorId,
            contractRef = tender.tenderNumber,
            itemCode = item.itemCode,
            itemName = item.itemName,
            rate = rate,
            unit = item.unit,
            minQuantity = 0,
            validFrom = today,
            validTo = today.plusYears(1),
            notes = "Auto-created from tender award ${tender.tenderNumber}",
          ).also { it.createdBy = actorId },
        )
      }
    }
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
    val awardedAmount = dto.awardedAmount ?: bid?.bidAmount
    tender.status = "AWARDED"
    tender.awardedVendorId = vendorId
    tender.awardedAmount = awardedAmount
    tender.awardNotes = dto.awardNotes
    tender.awardedBidId = bid?.id
    tender.awardedAt = Instant.now()
    tender.updatedBy = actorId
    val saved = tenderRepository.save(tender)
    if (dto.createRateContracts != false) {
      createContractsFromTender(saved, vendorId, awardedAmount, actorId)
    }
    return tenderView(saved)
  }

  @Transactional
  fun autoAwardTender(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): TenderView {
    val tender = tenderRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("TENDER_NOT_FOUND")
    if (tender.status !in setOf("PUBLISHED", "EVALUATION")) throw IllegalStateException("TENDER_NOT_AWARDABLE")
    val bids = tenderBidRepository.findByTenderIdOrderByBidAmountAsc(id)
    val winner =
      bids.filter { it.status == "QUALIFIED" }.minByOrNull { it.bidAmount }
        ?: bids.filter { it.status == "SUBMITTED" }.minByOrNull { it.bidAmount }
        ?: throw IllegalStateException("TENDER_NO_BIDS")
    return awardTender(
      id,
      hospitalId,
      TenderAwardDto(vendorId = winner.vendorId, bidId = winner.id, awardedAmount = winner.bidAmount, awardNotes = "Auto-awarded to lowest eligible bid"),
      actorId,
    )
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

  // ---- stock transfers + bin-level rebalance ----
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
    val lines = transferLineRepository.findByTransferId(id)
    val now = Instant.now()
    if (next == "IN_TRANSIT") {
      var anyDeducted = false
      val bins = binStockRepository.findByHospitalIdOrderByLocationAscItemNameAsc(hospitalId)
      lines.forEach { line ->
        val candidates =
          bins.filter {
            it.location.equals(transfer.fromLocation, ignoreCase = true) && it.itemCode.equals(line.itemCode, ignoreCase = true) &&
              (line.batchNumber == null || it.batchNumber == line.batchNumber)
          }
        val source = candidates.firstOrNull { it.quantityOnHand >= line.quantity } ?: candidates.firstOrNull()
        if (source != null) {
          if (source.quantityOnHand < line.quantity) throw IllegalStateException("INSUFFICIENT_BIN_STOCK")
          source.quantityOnHand -= line.quantity
          source.updatedBy = actorId
          binStockRepository.save(source)
          anyDeducted = true
        }
      }
      transfer.binRebalanced = anyDeducted
      transfer.shippedAt = now
    }
    if (next == "RECEIVED") {
      if (transfer.binRebalanced) {
        lines.forEach { line ->
          val dest =
            binStockRepository.findByHospitalIdOrderByLocationAscItemNameAsc(hospitalId).firstOrNull {
              it.location.equals(transfer.toLocation, ignoreCase = true) && it.itemCode.equals(line.itemCode, ignoreCase = true) &&
                it.batchNumber == line.batchNumber
            } ?: BinStock(
              hospitalId = hospitalId,
              location = transfer.toLocation,
              itemCode = line.itemCode,
              itemName = line.itemName,
              batchNumber = line.batchNumber,
              expiryDate = line.expiryDate,
            ).also { it.createdBy = actorId }
          dest.quantityOnHand += line.quantity
          dest.updatedBy = actorId
          binStockRepository.save(dest)
        }
      }
      transfer.receivedAt = now
    }
    transfer.status = next
    transfer.updatedBy = actorId
    val saved = transferRepository.save(transfer)
    return StockTransferView.from(saved, lines)
  }

  @Transactional(readOnly = true)
  fun binStock(hospitalId: UUID): List<BinStockView> = binStockRepository.findByHospitalIdOrderByLocationAscItemNameAsc(hospitalId).map(BinStockView::from)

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

  // ---- vendor portal ----
  @Transactional(readOnly = true)
  fun vendorPortalAccess(hospitalId: UUID): List<VendorPortalAccessView> {
    val vendors = vendorRepository.findByHospitalIdOrderByNameAsc(hospitalId).associateBy { it.id }
    return vendorPortalAccessRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map {
      VendorPortalAccessView.from(it, vendors[it.vendorId]?.name)
    }
  }

  @Transactional
  fun upsertVendorPortalAccess(
    hospitalId: UUID,
    dto: VendorPortalAccessDto,
    actorId: UUID?,
  ): VendorPortalAccessView {
    val vendor = vendorRepository.findById(dto.vendorId).orElseThrow { IllegalArgumentException("VENDOR_NOT_FOUND") }
    if (vendor.hospitalId != hospitalId) throw IllegalArgumentException("VENDOR_NOT_FOUND")
    val existing = vendorPortalAccessRepository.findByHospitalIdAndVendorId(hospitalId, dto.vendorId)
    val access =
      existing ?: VendorPortalAccess(
        hospitalId = hospitalId,
        vendorId = dto.vendorId,
        portalToken = "VP-${UUID.randomUUID().toString().replace("-", "").take(24).uppercase()}",
      ).also { it.createdBy = actorId }
    access.contactEmail = dto.contactEmail
    access.expiresAt = dto.expiresAt
    dto.notes?.let { access.notes = it }
    access.updatedBy = actorId
    return VendorPortalAccessView.from(vendorPortalAccessRepository.save(access), vendor.name)
  }

  @Transactional
  fun setVendorPortalActive(
    id: UUID,
    hospitalId: UUID,
    active: Boolean,
    actorId: UUID?,
  ): VendorPortalAccessView {
    val access = vendorPortalAccessRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("VENDOR_PORTAL_ACCESS_NOT_FOUND")
    access.active = active
    access.updatedBy = actorId
    val vendorName = vendorRepository.findById(access.vendorId).orElse(null)?.name
    return VendorPortalAccessView.from(vendorPortalAccessRepository.save(access), vendorName)
  }

  private fun requirePortalAccess(token: String): VendorPortalAccess {
    val access = vendorPortalAccessRepository.findByPortalToken(token.trim()) ?: throw IllegalArgumentException("VENDOR_PORTAL_TOKEN_INVALID")
    if (!access.active) throw IllegalStateException("VENDOR_PORTAL_INACTIVE")
    if (access.expiresAt != null && access.expiresAt!!.isBefore(Instant.now())) throw IllegalStateException("VENDOR_PORTAL_EXPIRED")
    access.lastLoginAt = Instant.now()
    vendorPortalAccessRepository.save(access)
    return access
  }

  @Transactional
  fun vendorPortalSummary(
    token: String,
    hospitalId: UUID?,
  ): VendorPortalSummaryView {
    val access = requirePortalAccess(token)
    if (hospitalId != null && access.hospitalId != hospitalId) throw IllegalArgumentException("VENDOR_PORTAL_TOKEN_INVALID")
    val vendor = vendorRepository.findById(access.vendorId).orElseThrow { IllegalArgumentException("VENDOR_NOT_FOUND") }
    val orders = orderRepository.findByHospitalIdOrderByIssuedAtDesc(access.hospitalId).filter { it.vendorId == access.vendorId }
    val openOrders =
      orders.map { order ->
        val lines = requisitionLineRepository.findByRequisitionId(order.requisitionId)
        OrderView(
          id = order.id,
          number = order.number,
          requisitionId = order.requisitionId,
          vendorId = order.vendorId,
          status = order.status,
          totalInr = order.totalInr,
          issuedAt = order.issuedAt,
          vendorName = vendor.name,
          lines =
            lines.map {
              com.squamed.core.ops.api
                .RequisitionLineDto(it.itemCode, it.itemName, it.quantity, it.unitPriceInr, it.drugId)
            },
        )
      }
    val orderIds = orders.mapNotNull { it.id }.toSet()
    val receipts =
      receiptRepository.findByHospitalIdOrderByCreatedAtDesc(access.hospitalId).filter { it.poId in orderIds }.map { receipt ->
        val lines =
          receiptLineRepository.findByGrnId(receipt.id!!).map { line ->
            ReceiptLineDto(
              line.itemCode,
              line.quantity,
              drugId = line.drugId,
              batchNumber = line.batchNumber,
              expiryDate = line.expiryDate,
              unitPrice = line.unitPrice,
            )
          }
        ReceiptView(receipt.id, receipt.number, receipt.poId, lines, receivedBy = receipt.receivedBy, notes = receipt.notes, receivedAt = receipt.createdAt)
      }
    val invoices = invoiceRepository.findByHospitalIdOrderByCreatedAtDesc(access.hospitalId).filter { it.vendorId == access.vendorId }.map(::invoiceView)
    val submissions =
      vendorPortalSubmissionRepository
        .findByHospitalIdAndVendorIdOrderBySubmittedAtDesc(
          access.hospitalId,
          access.vendorId,
        ).map(VendorPortalSubmissionView::from)
    return VendorPortalSummaryView(access.hospitalId, access.vendorId, vendor.name, openOrders, receipts, invoices, submissions)
  }

  @Transactional
  fun vendorPortalSubmitInvoice(
    token: String,
    hospitalId: UUID?,
    dto: VendorPortalInvoiceSubmitDto,
    actorId: UUID?,
  ): VendorInvoiceView {
    val access = requirePortalAccess(token)
    if (hospitalId != null && access.hospitalId != hospitalId) throw IllegalArgumentException("VENDOR_PORTAL_TOKEN_INVALID")
    val invoice =
      createInvoice(
        access.hospitalId,
        VendorInvoiceCreateDto(
          vendorId = access.vendorId,
          poId = dto.poId,
          grnId = dto.grnId,
          invoiceNumber = dto.invoiceNumber,
          invoiceDate = dto.invoiceDate,
          subtotal = dto.subtotal,
          taxAmount = dto.taxAmount,
          totalAmount = dto.totalAmount,
          notes = dto.notes,
          supplierGstin = dto.supplierGstin,
          placeOfSupply = dto.placeOfSupply,
          cgstAmount = dto.cgstAmount,
          sgstAmount = dto.sgstAmount,
          igstAmount = dto.igstAmount,
          cessAmount = dto.cessAmount,
          lines = dto.lines,
        ),
        actorId,
      )
    vendorPortalSubmissionRepository.save(
      VendorPortalSubmission(
        hospitalId = access.hospitalId,
        vendorId = access.vendorId,
        accessId = access.id,
        submissionType = "INVOICE",
        referenceId = invoice.id,
        referenceNumber = invoice.invoiceNumber,
        payload = "total=${invoice.totalAmount}",
        notes = dto.notes,
      ).also { it.createdBy = actorId },
    )
    return invoice
  }

  @Transactional
  fun vendorPortalSubmitBid(
    token: String,
    hospitalId: UUID?,
    dto: VendorPortalBidSubmitDto,
    actorId: UUID?,
  ): TenderBidView {
    val access = requirePortalAccess(token)
    if (hospitalId != null && access.hospitalId != hospitalId) throw IllegalArgumentException("VENDOR_PORTAL_TOKEN_INVALID")
    val bid =
      submitTenderBid(
        dto.tenderId,
        access.hospitalId,
        TenderBidCreateDto(
          vendorId = access.vendorId,
          bidAmount = dto.bidAmount,
          technicalScore = dto.technicalScore,
          commercialScore = dto.commercialScore,
          notes = dto.notes,
        ),
        actorId,
      )
    vendorPortalSubmissionRepository.save(
      VendorPortalSubmission(
        hospitalId = access.hospitalId,
        vendorId = access.vendorId,
        accessId = access.id,
        submissionType = "BID",
        referenceId = bid.id,
        referenceNumber = dto.tenderId.toString(),
        payload = "bidAmount=${dto.bidAmount}",
        notes = dto.notes,
      ).also { it.createdBy = actorId },
    )
    return bid
  }
}
