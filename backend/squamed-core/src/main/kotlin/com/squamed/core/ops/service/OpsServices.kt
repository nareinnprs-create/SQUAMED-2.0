package com.squamed.core.ops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.masterdata.domain.Vendor
import com.squamed.core.masterdata.repository.DrugRepository
import com.squamed.core.masterdata.repository.VendorRepository
import com.squamed.core.ops.api.AssetCreateDto
import com.squamed.core.ops.api.AssetView
import com.squamed.core.ops.api.CycleView
import com.squamed.core.ops.api.EdBayDto
import com.squamed.core.ops.api.EdBayView
import com.squamed.core.ops.api.EdDashboardView
import com.squamed.core.ops.api.EdEncounterCreateDto
import com.squamed.core.ops.api.EdEncounterView
import com.squamed.core.ops.api.IssueView
import com.squamed.core.ops.api.MassCasualtyView
import com.squamed.core.ops.api.OrderView
import com.squamed.core.ops.api.ProcurementVendorCreateDto
import com.squamed.core.ops.api.ProcurementVendorDto
import com.squamed.core.ops.api.ReceiptCreateDto
import com.squamed.core.ops.api.ReceiptLineDto
import com.squamed.core.ops.api.ReceiptView
import com.squamed.core.ops.api.RequisitionCreateDto
import com.squamed.core.ops.api.RequisitionLineDto
import com.squamed.core.ops.api.RequisitionView
import com.squamed.core.ops.api.StockView
import com.squamed.core.ops.api.TraceabilityView
import com.squamed.core.ops.api.TrayCreateDto
import com.squamed.core.ops.api.TrayView
import com.squamed.core.ops.api.TriageScaleDto
import com.squamed.core.ops.api.TriageScaleView
import com.squamed.core.ops.api.VendorPaymentCreateDto
import com.squamed.core.ops.api.VendorPaymentView
import com.squamed.core.ops.api.VendorPerformanceView
import com.squamed.core.ops.api.WorkOrderCreateDto
import com.squamed.core.ops.api.WorkOrderView
import com.squamed.core.ops.domain.Asset
import com.squamed.core.ops.domain.BinStock
import com.squamed.core.ops.domain.CssdCycle
import com.squamed.core.ops.domain.CssdIssue
import com.squamed.core.ops.domain.CssdTray
import com.squamed.core.ops.domain.EdEncounter
import com.squamed.core.ops.domain.GoodsReceipt
import com.squamed.core.ops.domain.GoodsReceiptLine
import com.squamed.core.ops.domain.PurchaseOrder
import com.squamed.core.ops.domain.PurchaseRequisition
import com.squamed.core.ops.domain.RequisitionLine
import com.squamed.core.ops.domain.StockItem
import com.squamed.core.ops.domain.VendorPayment
import com.squamed.core.ops.domain.WorkOrder
import com.squamed.core.ops.repository.AssetRepository
import com.squamed.core.ops.repository.BinStockRepository
import com.squamed.core.ops.repository.CssdCycleRepository
import com.squamed.core.ops.repository.CssdIssueRepository
import com.squamed.core.ops.repository.CssdTrayRepository
import com.squamed.core.ops.repository.EdEncounterRepository
import com.squamed.core.ops.repository.GoodsReceiptLineRepository
import com.squamed.core.ops.repository.GoodsReceiptRepository
import com.squamed.core.ops.repository.PurchaseOrderRepository
import com.squamed.core.ops.repository.PurchaseRequisitionRepository
import com.squamed.core.ops.repository.RateContractRepository
import com.squamed.core.ops.repository.RequisitionLineRepository
import com.squamed.core.ops.repository.StockItemRepository
import com.squamed.core.ops.repository.VendorPaymentRepository
import com.squamed.core.ops.repository.WorkOrderRepository
import com.squamed.core.pharmacy.domain.PharmacyStock
import com.squamed.core.pharmacy.domain.StockLedger
import com.squamed.core.pharmacy.repository.PharmacyStockRepository
import com.squamed.core.pharmacy.repository.StockLedgerRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class ProcurementService(
  private val requisitionRepository: PurchaseRequisitionRepository,
  private val lineRepository: RequisitionLineRepository,
  private val orderRepository: PurchaseOrderRepository,
  private val receiptRepository: GoodsReceiptRepository,
  private val receiptLineRepository: GoodsReceiptLineRepository,
  private val stockRepository: StockItemRepository,
  private val vendorRepository: VendorRepository,
  private val vendorPaymentRepository: VendorPaymentRepository,
  private val drugRepository: DrugRepository,
  private val pharmacyStockRepository: PharmacyStockRepository,
  private val stockLedgerRepository: StockLedgerRepository,
  private val eventPublisher: DomainEventPublisher,
  private val rateContractRepository: RateContractRepository,
  private val binStockRepository: BinStockRepository,
) {
  private fun requireActiveDrug(drugId: UUID) {
    val drug = drugRepository.findById(drugId).orElseThrow { IllegalArgumentException("DRUG_NOT_FOUND") }
    if (!drug.isActive) throw IllegalArgumentException("DRUG_INACTIVE")
  }

  private fun recordPharmacyIntake(
    stock: PharmacyStock,
    delta: Int,
    receipt: GoodsReceipt,
    actorId: UUID?,
  ) {
    val saved = pharmacyStockRepository.saveAndFlush(stock)
    stockLedgerRepository.save(
      StockLedger(
        hospitalId = saved.hospitalId,
        stockId = saved.id ?: throw IllegalArgumentException("STOCK_NOT_PERSISTED"),
        movement = "INTAKE",
        quantityDelta = delta,
        balanceAfter = saved.quantityOnHand,
        referenceType = "goods_receipt",
        referenceId = receipt.id,
        actorId = actorId,
        note = "GRN ${receipt.number}",
        occurredAt = Instant.now(),
      ),
    )
  }

  private fun addPharmacyStockFromReceipt(
    hospitalId: UUID,
    receipt: GoodsReceipt,
    line: ReceiptLineDto,
    requisitionLine: RequisitionLine,
    actorId: UUID?,
  ) {
    val drugId = line.drugId ?: requisitionLine.drugId ?: return
    val drug = drugRepository.findById(drugId).orElseThrow { IllegalArgumentException("DRUG_NOT_FOUND") }
    if (!drug.isActive) throw IllegalArgumentException("DRUG_INACTIVE")
    val batch = line.batchNumber?.trim()?.ifEmpty { null }
    val existing =
      pharmacyStockRepository.findByDrugId(drugId).firstOrNull { it.hospitalId == hospitalId && it.batchNumber == batch }
    if (existing != null) {
      existing.quantityOnHand += line.quantity
      line.expiryDate?.let { existing.expiryDate = it }
      line.unitPrice?.let { existing.unitPrice = it }
      recordPharmacyIntake(existing, line.quantity, receipt, actorId)
      return
    }
    val stock =
      PharmacyStock(
        hospitalId = hospitalId,
        drugId = drugId,
        drugCode = drug.code,
        drugName = drug.name,
        batchNumber = batch,
        expiryDate = line.expiryDate,
        quantityOnHand = line.quantity,
        unitPrice = line.unitPrice ?: requisitionLine.unitPriceInr,
        schedule = (line.schedule ?: drug.schedule ?: "OTC").uppercase(),
      ).also { it.createdBy = actorId }
    recordPharmacyIntake(stock, line.quantity, receipt, actorId)
  }

  @Transactional
  fun createRequisition(
    hospitalId: UUID,
    dto: RequisitionCreateDto,
    actorId: UUID?,
  ): RequisitionView {
    if (dto.department.isBlank()) throw IllegalArgumentException("REQUISITION_DEPARTMENT_REQUIRED")
    if (dto.lines.isEmpty()) throw IllegalArgumentException("REQUISITION_LINES_REQUIRED")
    if (dto.lines.any { it.quantity <= 0 }) throw IllegalArgumentException("REQUISITION_QUANTITY_INVALID")
    dto.lines.forEach { line ->
      if (line.itemCode.isBlank() || line.itemName.isBlank()) throw IllegalArgumentException("REQUISITION_ITEM_REQUIRED")
      line.drugId?.let { requireActiveDrug(it) }
    }
    val saved =
      requisitionRepository.save(
        PurchaseRequisition(
          hospitalId = hospitalId,
          number = nextNumber("PR", requisitionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).size),
          department = dto.department.trim(),
          notes = dto.notes,
          requestedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    dto.lines.forEach {
      lineRepository.save(
        RequisitionLine(
          requisitionId = saved.id!!,
          itemCode = it.itemCode.trim(),
          itemName = it.itemName.trim(),
          quantity = it.quantity,
          unitPriceInr = it.unitPriceInr,
          drugId = it.drugId,
        ).also { line -> line.createdBy = actorId },
      )
    }
    return view(saved)
  }

  @Transactional
  fun transitionRequisition(
    id: UUID,
    hospitalId: UUID,
    target: String,
    actorId: UUID?,
  ): RequisitionView {
    val requisition = findRequisition(id, hospitalId)
    val next = target.trim().uppercase()
    val allowed =
      when (requisition.status) {
        "DRAFT" -> setOf("SUBMITTED", "CANCELLED")
        "SUBMITTED" -> setOf("APPROVED", "REJECTED", "CANCELLED")
        else -> emptySet()
      }
    if (next !in allowed) throw IllegalStateException("REQUISITION_TRANSITION_INVALID")
    requisition.status = next
    requisition.updatedBy = actorId
    return view(requisitionRepository.save(requisition))
  }

  @Transactional
  fun order(
    id: UUID,
    hospitalId: UUID,
    vendorId: UUID?,
    actorId: UUID?,
  ): OrderView {
    val requisition = findRequisition(id, hospitalId)
    if (requisition.status != "APPROVED") throw IllegalStateException("REQUISITION_NOT_APPROVED")
    val vendor =
      vendorId?.let {
        vendorRepository.findById(it).orElseThrow { IllegalArgumentException("VENDOR_NOT_FOUND") }
      }
    if (vendor != null && vendor.hospitalId != hospitalId) throw IllegalArgumentException("VENDOR_NOT_FOUND")
    val lines = lineRepository.findByRequisitionId(id)
    if (vendorId != null) {
      val today = LocalDate.now()
      val contracts =
        rateContractRepository
          .findByHospitalIdAndVendorId(hospitalId, vendorId)
          .filter { it.status == "ACTIVE" && !today.isBefore(it.validFrom) && !today.isAfter(it.validTo) }
      lines.forEach { line ->
        val contract = contracts.filter { it.itemCode.equals(line.itemCode, ignoreCase = true) }.maxByOrNull { it.validTo }
        if (contract != null) {
          if (line.unitPriceInr.signum() == 0) {
            line.unitPriceInr = contract.rate
            line.updatedBy = actorId
            lineRepository.save(line)
          } else if (line.unitPriceInr.subtract(contract.rate).abs() > BigDecimal("0.01")) {
            throw IllegalArgumentException("RATE_CONTRACT_MISMATCH:${line.itemCode}")
          }
        }
      }
    }
    val total = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.unitPriceInr.multiply(BigDecimal.valueOf(line.quantity.toLong()))) }
    val order =
      orderRepository.save(
        PurchaseOrder(
          hospitalId = hospitalId,
          requisitionId = id,
          vendorId = vendorId,
          number = nextNumber("PO", orderRepository.findByHospitalIdOrderByIssuedAtDesc(hospitalId).size),
          totalInr = total,
        ).also { it.createdBy = actorId },
      )
    requisition.status = "ORDERED"
    requisition.updatedBy = actorId
    requisitionRepository.save(requisition)
    publish(hospitalId, "ops.po_issued", "purchase_order", order.id, actorId, mapOf("totalInr" to total.toString(), "vendorId" to vendorId?.toString()))
    return orderView(order, lines, vendor?.name)
  }

  @Transactional
  fun receive(
    poId: UUID,
    hospitalId: UUID,
    dto: ReceiptCreateDto,
    actorId: UUID?,
  ): ReceiptView {
    val order = orderRepository.findByIdAndHospitalId(poId, hospitalId) ?: throw IllegalArgumentException("ORDER_NOT_FOUND")
    if (order.status != "ISSUED") throw IllegalStateException("ORDER_NOT_OPEN")
    if (dto.lines.isEmpty()) throw IllegalArgumentException("RECEIPT_LINES_REQUIRED")
    if (dto.lines.any { it.quantity <= 0 }) throw IllegalArgumentException("RECEIPT_QUANTITY_INVALID")
    val requisitionLines = lineRepository.findByRequisitionId(order.requisitionId).associateBy { it.itemCode }
    dto.lines.forEach {
      if (!requisitionLines.containsKey(it.itemCode)) throw IllegalArgumentException("RECEIPT_ITEM_NOT_ON_ORDER: ${it.itemCode}")
    }
    val receipt =
      receiptRepository.save(
        GoodsReceipt(
          hospitalId = hospitalId,
          poId = poId,
          number = nextNumber("GRN", receiptRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).size),
          receivedBy = actorId,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    val responseLines = mutableListOf<ReceiptLineDto>()
    dto.lines.forEach { line ->
      val requisitionLine = requisitionLines.getValue(line.itemCode)
      val drugId = line.drugId ?: requisitionLine.drugId
      val batch = line.batchNumber?.trim()?.ifEmpty { null }
      receiptLineRepository.save(
        GoodsReceiptLine(
          grnId = receipt.id!!,
          itemCode = line.itemCode,
          quantity = line.quantity,
          drugId = drugId,
          batchNumber = batch,
          expiryDate = line.expiryDate,
          unitPrice = line.unitPrice,
        ).also { it.createdBy = actorId },
      )
      val stock =
        stockRepository.findByHospitalIdAndItemCode(hospitalId, line.itemCode)
          ?: StockItem(hospitalId = hospitalId, itemCode = line.itemCode, itemName = requisitionLine.itemName).also { it.createdBy = actorId }
      stock.quantityOnHand += line.quantity
      stock.updatedBy = actorId
      stockRepository.save(stock)
      val binStock =
        binStockRepository.findByHospitalIdAndLocationAndItemCodeAndBatchNumber(hospitalId, "CENTRAL_STORE", line.itemCode, batch)
          ?: BinStock(
            hospitalId = hospitalId,
            location = "CENTRAL_STORE",
            itemCode = line.itemCode,
            itemName = requisitionLine.itemName,
            batchNumber = batch,
            expiryDate = line.expiryDate,
            unitPrice = line.unitPrice ?: requisitionLine.unitPriceInr,
          ).also { it.createdBy = actorId }
      binStock.quantityOnHand += line.quantity
      binStock.expiryDate = line.expiryDate ?: binStock.expiryDate
      binStock.unitPrice = line.unitPrice ?: binStock.unitPrice
      binStock.updatedBy = actorId
      binStockRepository.save(binStock)
      addPharmacyStockFromReceipt(hospitalId, receipt, line.copy(drugId = drugId, batchNumber = batch), requisitionLine, actorId)
      responseLines += line.copy(itemName = requisitionLine.itemName, drugId = drugId, batchNumber = batch)
    }
    order.status = "RECEIVED"
    order.updatedBy = actorId
    orderRepository.save(order)
    publish(hospitalId, "ops.goods_received", "goods_receipt", receipt.id, actorId, mapOf("poId" to poId.toString(), "lines" to dto.lines.size))
    return ReceiptView(
      id = receipt.id,
      number = receipt.number,
      poId = poId,
      lines = responseLines,
      poNumber = order.number,
      receivedBy = receipt.receivedBy,
      notes = receipt.notes,
      receivedAt = receipt.createdAt,
    )
  }

  @Transactional(readOnly = true)
  fun requisitions(hospitalId: UUID): List<RequisitionView> = requisitionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map(::view)

  @Transactional(readOnly = true)
  fun orders(hospitalId: UUID): List<OrderView> =
    orderRepository.findByHospitalIdOrderByIssuedAtDesc(hospitalId).map { order ->
      val lines = lineRepository.findByRequisitionId(order.requisitionId)
      val vendorName = order.vendorId?.let { vendorRepository.findById(it).orElse(null)?.name }
      orderView(order, lines, vendorName)
    }

  @Transactional(readOnly = true)
  fun order(
    id: UUID,
    hospitalId: UUID,
  ): OrderView {
    val order = orderRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("ORDER_NOT_FOUND")
    return orderView(order)
  }

  @Transactional(readOnly = true)
  fun receipt(
    id: UUID,
    hospitalId: UUID,
  ): ReceiptView = receipts(hospitalId).firstOrNull { it.id == id } ?: throw IllegalArgumentException("RECEIPT_NOT_FOUND")

  @Transactional(readOnly = true)
  fun receipts(hospitalId: UUID): List<ReceiptView> {
    val orders = orderRepository.findByHospitalIdOrderByIssuedAtDesc(hospitalId).associateBy { it.id }
    val itemNames =
      orderRepository
        .findByHospitalIdOrderByIssuedAtDesc(hospitalId)
        .flatMap { lineRepository.findByRequisitionId(it.requisitionId) }
        .associate { it.itemCode to it.itemName }
    return receiptRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map { receipt ->
      val lines =
        receiptLineRepository.findByGrnId(receipt.id!!).map { line ->
          ReceiptLineDto(
            itemCode = line.itemCode,
            quantity = line.quantity,
            itemName = itemNames[line.itemCode],
            drugId = line.drugId,
            batchNumber = line.batchNumber,
            expiryDate = line.expiryDate,
            unitPrice = line.unitPrice,
          )
        }
      ReceiptView(
        id = receipt.id,
        number = receipt.number,
        poId = receipt.poId,
        lines = lines,
        poNumber = orders[receipt.poId]?.number,
        receivedBy = receipt.receivedBy,
        notes = receipt.notes,
        receivedAt = receipt.createdAt,
      )
    }
  }

  @Transactional(readOnly = true)
  fun stock(hospitalId: UUID): List<StockView> =
    stockRepository.findByHospitalIdOrderByItemNameAsc(hospitalId).map { StockView(it.itemCode, it.itemName, it.quantityOnHand, it.reorderLevel) }

  @Transactional(readOnly = true)
  fun vendors(hospitalId: UUID): List<ProcurementVendorDto> = vendorRepository.findByHospitalIdOrderByNameAsc(hospitalId).map { vendorView(it) }

  @Transactional
  fun createVendor(
    hospitalId: UUID,
    dto: ProcurementVendorCreateDto,
    actorId: UUID?,
  ): ProcurementVendorDto {
    val code = dto.code.trim()
    val name = dto.name.trim()
    if (code.isEmpty() || name.isEmpty()) throw IllegalArgumentException("VENDOR_CODE_NAME_REQUIRED")
    if (vendorRepository.findByHospitalIdAndCode(hospitalId, code) != null) throw IllegalArgumentException("VENDOR_CODE_EXISTS")
    val vendor =
      vendorRepository.save(
        Vendor(
          hospitalId = hospitalId,
          code = code,
          name = name,
          contactPerson = dto.contactPerson,
          phone = dto.phone,
          email = dto.email,
          address = dto.address,
          taxId = dto.taxId,
          isActive = dto.isActive ?: true,
        ).also { it.createdBy = actorId },
      )
    return vendorView(vendor)
  }

  @Transactional
  fun updateVendor(
    id: UUID,
    hospitalId: UUID,
    dto: ProcurementVendorCreateDto,
    actorId: UUID?,
  ): ProcurementVendorDto {
    val vendor = vendorRepository.findById(id).orElseThrow { IllegalArgumentException("VENDOR_NOT_FOUND") }
    if (vendor.hospitalId != hospitalId) throw IllegalArgumentException("VENDOR_NOT_FOUND")
    if (dto.code.isNotBlank() && dto.code.trim() != vendor.code) {
      if (vendorRepository.findByHospitalIdAndCode(hospitalId, dto.code.trim()) != null) throw IllegalArgumentException("VENDOR_CODE_EXISTS")
      vendor.code = dto.code.trim()
    }
    if (dto.name.isNotBlank()) vendor.name = dto.name.trim()
    vendor.contactPerson = dto.contactPerson ?: vendor.contactPerson
    vendor.phone = dto.phone ?: vendor.phone
    vendor.email = dto.email ?: vendor.email
    vendor.address = dto.address ?: vendor.address
    vendor.taxId = dto.taxId ?: vendor.taxId
    vendor.isActive = dto.isActive ?: vendor.isActive
    vendor.updatedBy = actorId
    return vendorView(vendorRepository.save(vendor))
  }

  @Transactional
  fun createVendorPayment(
    hospitalId: UUID,
    dto: VendorPaymentCreateDto,
    actorId: UUID?,
  ): VendorPaymentView {
    if (dto.amountInr.signum() <= 0) throw IllegalArgumentException("PAYMENT_AMOUNT_INVALID")
    val vendor = vendorRepository.findById(dto.vendorId).orElseThrow { IllegalArgumentException("VENDOR_NOT_FOUND") }
    if (vendor.hospitalId != hospitalId) throw IllegalArgumentException("VENDOR_NOT_FOUND")
    dto.poId?.let { poId ->
      val order = orderRepository.findByIdAndHospitalId(poId, hospitalId) ?: throw IllegalArgumentException("ORDER_NOT_FOUND")
      if (order.vendorId != null && order.vendorId != dto.vendorId) throw IllegalArgumentException("PAYMENT_VENDOR_MISMATCH")
    }
    val payment =
      vendorPaymentRepository.save(
        VendorPayment(
          hospitalId = hospitalId,
          vendorId = dto.vendorId,
          poId = dto.poId,
          amountInr = dto.amountInr,
          method =
            dto.method
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "BANK_TRANSFER",
          reference = dto.reference?.trim()?.ifEmpty { null },
          paidAt = dto.paidAt ?: Instant.now(),
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    publish(
      hospitalId,
      "ops.vendor_payment_recorded",
      "vendor_payment",
      payment.id,
      actorId,
      mapOf("vendorId" to payment.vendorId.toString(), "amountInr" to payment.amountInr.toString(), "poId" to payment.poId?.toString()),
    )
    return vendorPaymentView(payment, vendor.name)
  }

  @Transactional(readOnly = true)
  fun vendorPayments(hospitalId: UUID): List<VendorPaymentView> {
    val vendors = vendorRepository.findByHospitalIdOrderByNameAsc(hospitalId).associateBy { it.id }
    return vendorPaymentRepository.findByHospitalIdOrderByPaidAtDesc(hospitalId).map { payment ->
      vendorPaymentView(payment, vendors[payment.vendorId]?.name)
    }
  }

  @Transactional(readOnly = true)
  fun vendorPerformance(hospitalId: UUID): List<VendorPerformanceView> {
    val orders = orderRepository.findByHospitalIdOrderByIssuedAtDesc(hospitalId)
    val receipts = receiptRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return orders
      .groupBy { it.vendorId }
      .map { (vendorId, vendorOrders) ->
        val received = vendorOrders.filter { it.status == "RECEIVED" }
        val leadDays =
          received.mapNotNull { order ->
            receipts.firstOrNull { it.poId == order.id }?.let { Duration.between(order.issuedAt, it.createdAt).toDays().toDouble() }
          }
        VendorPerformanceView(
          vendorId = vendorId,
          orders = vendorOrders.size,
          received = received.size,
          totalInr = vendorOrders.fold(BigDecimal.ZERO) { acc, order -> acc.add(order.totalInr) },
          avgLeadDays = if (leadDays.isEmpty()) null else leadDays.average(),
        )
      }
  }

  private fun findRequisition(
    id: UUID,
    hospitalId: UUID,
  ): PurchaseRequisition = requisitionRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("REQUISITION_NOT_FOUND")

  private fun view(requisition: PurchaseRequisition): RequisitionView {
    val lines = requisition.id?.let { lineRepository.findByRequisitionId(it) } ?: emptyList()
    return RequisitionView(
      id = requisition.id,
      number = requisition.number,
      department = requisition.department,
      status = requisition.status,
      notes = requisition.notes,
      lines = lines.map { RequisitionLineDto(it.itemCode, it.itemName, it.quantity, it.unitPriceInr, it.drugId) },
      totalInr = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.unitPriceInr.multiply(BigDecimal.valueOf(line.quantity.toLong()))) },
    )
  }

  private fun orderView(
    order: PurchaseOrder,
    lines: List<RequisitionLine> = lineRepository.findByRequisitionId(order.requisitionId),
    vendorName: String? = order.vendorId?.let { vendorRepository.findById(it).orElse(null)?.name },
  ) = OrderView(
    id = order.id,
    number = order.number,
    requisitionId = order.requisitionId,
    vendorId = order.vendorId,
    status = order.status,
    totalInr = order.totalInr,
    issuedAt = order.issuedAt,
    vendorName = vendorName,
    lines = lines.map { RequisitionLineDto(it.itemCode, it.itemName, it.quantity, it.unitPriceInr, it.drugId) },
  )

  private fun vendorView(vendor: Vendor) =
    ProcurementVendorDto(
      id = vendor.id,
      hospitalId = vendor.hospitalId,
      code = vendor.code,
      name = vendor.name,
      contactPerson = vendor.contactPerson,
      phone = vendor.phone,
      email = vendor.email,
      address = vendor.address,
      taxId = vendor.taxId,
      isActive = vendor.isActive,
    )

  private fun vendorPaymentView(
    payment: VendorPayment,
    vendorName: String?,
  ) = VendorPaymentView(
    id = payment.id,
    hospitalId = payment.hospitalId,
    vendorId = payment.vendorId,
    vendorName = vendorName,
    poId = payment.poId,
    amountInr = payment.amountInr,
    method = payment.method,
    reference = payment.reference,
    paidAt = payment.paidAt,
    notes = payment.notes,
  )

  private fun nextNumber(
    prefix: String,
    existing: Int,
  ) = "%s-%06d".format(prefix, existing + 1)

  private fun publish(
    hospitalId: UUID,
    eventType: String,
    entityType: String,
    entityId: UUID?,
    actorId: UUID?,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "ops-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
        actorType = "user",
        actorId = actorId,
      ),
    )
  }
}

@Service
class CssdService(
  private val trayRepository: CssdTrayRepository,
  private val cycleRepository: CssdCycleRepository,
  private val issueRepository: CssdIssueRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  @Transactional
  fun createTray(
    hospitalId: UUID,
    dto: TrayCreateDto,
    actorId: UUID?,
  ): TrayView {
    if (dto.code.isBlank() || dto.name.isBlank()) throw IllegalArgumentException("TRAY_CODE_NAME_REQUIRED")
    if (trayRepository.findByHospitalIdAndCode(hospitalId, dto.code.trim()) != null) throw IllegalArgumentException("TRAY_CODE_EXISTS")
    val tray = trayRepository.save(CssdTray(hospitalId = hospitalId, code = dto.code.trim(), name = dto.name.trim()).also { it.createdBy = actorId })
    return trayView(tray)
  }

  @Transactional
  fun startCycle(
    trayId: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): CycleView {
    val tray = findTray(trayId, hospitalId)
    if (tray.status != "AVAILABLE") throw IllegalStateException("TRAY_NOT_AVAILABLE")
    tray.status = "IN_CYCLE"
    tray.updatedBy = actorId
    trayRepository.save(tray)
    val cycleNumber = cycleRepository.findByTrayIdOrderByCycleNumberAsc(trayId).size + 1
    val cycle = cycleRepository.save(CssdCycle(hospitalId = hospitalId, trayId = trayId, cycleNumber = cycleNumber).also { it.createdBy = actorId })
    return cycleView(cycle)
  }

  @Transactional
  fun completeCycle(
    cycleId: UUID,
    hospitalId: UUID,
    result: String,
    actorId: UUID?,
  ): CycleView {
    val cycle = cycleRepository.findByIdAndHospitalId(cycleId, hospitalId) ?: throw IllegalArgumentException("CYCLE_NOT_FOUND")
    if (cycle.status != "RUNNING") throw IllegalStateException("CYCLE_NOT_RUNNING")
    val outcome = result.trim().uppercase()
    if (outcome !in setOf("PASS", "FAIL")) throw IllegalArgumentException("CYCLE_RESULT_INVALID")
    cycle.status = if (outcome == "PASS") "COMPLETED" else "FAILED"
    cycle.result = outcome
    cycle.completedAt = Instant.now()
    cycle.updatedBy = actorId
    cycleRepository.save(cycle)
    val tray = findTray(cycle.trayId, hospitalId)
    tray.status = "AVAILABLE"
    tray.updatedBy = actorId
    trayRepository.save(tray)
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "ops.sterilization_completed",
        occurredAt = Instant.now(),
        source = "ops-service",
        entityType = "cssd_cycle",
        entityId = cycle.id,
        hospitalId = hospitalId,
        payload = mapOf("trayId" to tray.id.toString(), "result" to outcome, "cycleNumber" to cycle.cycleNumber),
        actorType = "user",
        actorId = actorId,
      ),
    )
    return cycleView(cycle)
  }

  @Transactional
  fun issue(
    trayId: UUID,
    hospitalId: UUID,
    surgeryScheduleId: UUID?,
    actorId: UUID?,
  ): IssueView {
    val tray = findTray(trayId, hospitalId)
    if (tray.status != "AVAILABLE") throw IllegalStateException("TRAY_NOT_AVAILABLE")
    tray.status = "ISSUED"
    tray.updatedBy = actorId
    trayRepository.save(tray)
    val issue =
      issueRepository.save(
        CssdIssue(hospitalId = hospitalId, trayId = trayId, surgeryScheduleId = surgeryScheduleId, issuedBy = actorId).also { it.createdBy = actorId },
      )
    return issueView(issue)
  }

  @Transactional
  fun returnTray(
    trayId: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): IssueView {
    val issue = issueRepository.findByTrayIdAndReturnedAtIsNull(trayId) ?: throw IllegalStateException("TRAY_NOT_ISSUED")
    issue.returnedAt = Instant.now()
    issue.updatedBy = actorId
    issueRepository.save(issue)
    val tray = findTray(trayId, hospitalId)
    tray.status = "AVAILABLE"
    tray.updatedBy = actorId
    trayRepository.save(tray)
    return issueView(issue)
  }

  @Transactional(readOnly = true)
  fun trays(hospitalId: UUID): List<TrayView> = trayRepository.findByHospitalIdOrderByCodeAsc(hospitalId).map(::trayView)

  @Transactional(readOnly = true)
  fun traceability(
    trayId: UUID,
    hospitalId: UUID,
  ): TraceabilityView {
    val tray = findTray(trayId, hospitalId)
    return TraceabilityView(
      tray = trayView(tray),
      cycles = cycleRepository.findByTrayIdOrderByCycleNumberAsc(trayId).map(::cycleView),
      issues = issueRepository.findByTrayIdOrderByCreatedAtAsc(trayId).map(::issueView),
    )
  }

  private fun findTray(
    id: UUID,
    hospitalId: UUID,
  ): CssdTray = trayRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("TRAY_NOT_FOUND")

  private fun trayView(tray: CssdTray) = TrayView(tray.id, tray.code, tray.name, tray.status)

  private fun cycleView(cycle: CssdCycle) = CycleView(cycle.id, cycle.trayId, cycle.cycleNumber, cycle.status, cycle.result, cycle.completedAt)

  private fun issueView(issue: CssdIssue) = IssueView(issue.id, issue.trayId, issue.surgeryScheduleId, issue.createdAt, issue.returnedAt)
}

@Service
class FacilitiesService(
  private val assetRepository: AssetRepository,
  private val workOrderRepository: WorkOrderRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  @Transactional
  fun createAsset(
    hospitalId: UUID,
    dto: AssetCreateDto,
    actorId: UUID?,
  ): AssetView {
    if (dto.code.isBlank() || dto.name.isBlank()) throw IllegalArgumentException("ASSET_CODE_NAME_REQUIRED")
    if (assetRepository.findByHospitalIdAndCode(hospitalId, dto.code.trim()) != null) throw IllegalArgumentException("ASSET_CODE_EXISTS")
    val asset =
      assetRepository.save(
        Asset(
          hospitalId = hospitalId,
          code = dto.code.trim(),
          name = dto.name.trim(),
          category = dto.category?.trim() ?: "equipment",
          location = dto.location,
          nextPmOn = dto.nextPmOn,
        ).also { it.createdBy = actorId },
      )
    return assetView(asset)
  }

  @Transactional
  fun openWorkOrder(
    hospitalId: UUID,
    dto: WorkOrderCreateDto,
    actorId: UUID?,
  ): WorkOrderView {
    if (dto.description.isBlank()) throw IllegalArgumentException("WORK_ORDER_DESCRIPTION_REQUIRED")
    val asset = assetRepository.findByIdAndHospitalId(dto.assetId, hospitalId) ?: throw IllegalArgumentException("ASSET_NOT_FOUND")
    if (asset.status == "RETIRED") throw IllegalStateException("ASSET_RETIRED")
    asset.status = "UNDER_MAINTENANCE"
    asset.updatedBy = actorId
    assetRepository.save(asset)
    val order =
      workOrderRepository.save(
        WorkOrder(
          hospitalId = hospitalId,
          assetId = asset.id!!,
          number = "WO-%06d".format(workOrderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).size + 1),
          type = dto.type?.trim()?.uppercase() ?: "CORRECTIVE",
          description = dto.description.trim(),
          downtimeMinutes = dto.downtimeMinutes ?: 0,
        ).also { it.createdBy = actorId },
      )
    publish(hospitalId, "ops.work_order_created", "work_order", order.id, actorId, mapOf("assetId" to asset.id.toString(), "type" to order.type))
    return workOrderView(order)
  }

  @Transactional
  fun completeWorkOrder(
    id: UUID,
    hospitalId: UUID,
    downtimeMinutes: Int?,
    actorId: UUID?,
  ): WorkOrderView {
    val order = workOrderRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("WORK_ORDER_NOT_FOUND")
    if (order.status != "OPEN") throw IllegalStateException("WORK_ORDER_NOT_OPEN")
    order.status = "COMPLETED"
    order.completedAt = Instant.now()
    downtimeMinutes?.let { order.downtimeMinutes = it }
    order.updatedBy = actorId
    workOrderRepository.save(order)
    val asset = assetRepository.findByIdAndHospitalId(order.assetId, hospitalId)
    asset?.let {
      it.status = "ACTIVE"
      it.updatedBy = actorId
      assetRepository.save(it)
    }
    publish(
      hospitalId,
      "ops.work_order_completed",
      "work_order",
      order.id,
      actorId,
      mapOf(
        "assetId" to order.assetId.toString(),
        "downtimeMinutes" to order.downtimeMinutes,
      ),
    )
    return workOrderView(order)
  }

  @Transactional(readOnly = true)
  fun assets(hospitalId: UUID): List<AssetView> = assetRepository.findByHospitalIdOrderByCodeAsc(hospitalId).map(::assetView)

  @Transactional(readOnly = true)
  fun workOrders(
    hospitalId: UUID,
    status: String?,
  ): List<WorkOrderView> =
    (
      if (status.isNullOrBlank()) {
        workOrderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      } else {
        workOrderRepository.findByHospitalIdAndStatusOrderByCreatedAtDesc(hospitalId, status.uppercase())
      }
    ).map(::workOrderView)

  private fun assetView(asset: Asset) = AssetView(asset.id, asset.code, asset.name, asset.category, asset.location, asset.status, asset.nextPmOn)

  private fun workOrderView(order: WorkOrder) =
    WorkOrderView(order.id, order.number, order.assetId, order.type, order.status, order.description, order.downtimeMinutes, order.completedAt)

  private fun publish(
    hospitalId: UUID,
    eventType: String,
    entityType: String,
    entityId: UUID?,
    actorId: UUID?,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "ops-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
        actorType = "user",
        actorId = actorId,
      ),
    )
  }
}

@Service
class EdService(
  private val encounterRepository: EdEncounterRepository,
  private val scaleRepository: com.squamed.core.ops.repository.EdTriageScaleRepository,
  private val bayRepository: com.squamed.core.ops.repository.EdBayRepository,
  private val massCasualtyRepository: com.squamed.core.ops.repository.MassCasualtyRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  @Transactional
  fun create(
    hospitalId: UUID,
    dto: EdEncounterCreateDto,
    actorId: UUID?,
  ): EdEncounterView {
    if (dto.triageLevel !in 1..5) throw IllegalArgumentException("ED_TRIAGE_INVALID")
    if (dto.chiefComplaint.isBlank()) throw IllegalArgumentException("ED_COMPLAINT_REQUIRED")
    val resus = dto.resusActivated ?: (dto.triageLevel <= 2)
    val saved =
      encounterRepository.save(
        EdEncounter(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          triageLevel = dto.triageLevel,
          chiefComplaint = dto.chiefComplaint.trim(),
          status = if (resus) "RESUS" else "WAITING",
          resusActivated = resus,
        ).also { it.createdBy = actorId },
      )
    return view(saved)
  }

  @Transactional
  fun transition(
    id: UUID,
    hospitalId: UUID,
    target: String,
    actorId: UUID?,
  ): EdEncounterView {
    val encounter = encounterRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("ED_ENCOUNTER_NOT_FOUND")
    val next = target.trim().uppercase()
    val allowed =
      when (encounter.status) {
        "WAITING" -> setOf("IN_TREATMENT", "RESUS", "DISCHARGED")
        "RESUS" -> setOf("IN_TREATMENT", "DISCHARGED")
        "IN_TREATMENT" -> setOf("ADMITTED", "DISCHARGED")
        else -> emptySet()
      }
    if (next !in allowed) throw IllegalStateException("ED_TRANSITION_INVALID")
    encounter.status = next
    encounter.resusActivated = encounter.resusActivated || next == "RESUS"
    if (next == "DISCHARGED") encounter.closedAt = Instant.now()
    if (next == "DISCHARGED" || next == "ADMITTED") releaseBay(encounter, hospitalId, actorId)
    encounter.updatedBy = actorId
    val saved = encounterRepository.save(encounter)
    if (next == "DISCHARGED") {
      eventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "ops.ed_encounter_closed",
          occurredAt = Instant.now(),
          source = "ops-service",
          entityType = "ed_encounter",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload = mapOf("patientId" to saved.patientId.toString(), "triageLevel" to saved.triageLevel),
          actorType = "user",
          actorId = actorId,
        ),
      )
    }
    return view(saved)
  }

  @Transactional(readOnly = true)
  fun list(hospitalId: UUID): List<EdEncounterView> = encounterRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map(::view)

  @Transactional(readOnly = true)
  fun dashboard(hospitalId: UUID): EdDashboardView {
    val all = encounterRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val active = all.filter { it.status != "DISCHARGED" }
    return EdDashboardView(
      waiting = all.count { it.status == "WAITING" },
      inTreatment = all.count { it.status == "IN_TREATMENT" },
      resus = all.count { it.status == "RESUS" },
      admitted = all.count { it.status == "ADMITTED" },
      discharged = all.count { it.status == "DISCHARGED" },
      byTriage = active.groupingBy { "ESI${it.triageLevel}" }.eachCount(),
      resusAvailable = bayRepository.findByHospitalIdOrderByCodeAsc(hospitalId).count { it.type == "resus" && it.status == "AVAILABLE" },
      resusOccupied = bayRepository.findByHospitalIdOrderByCodeAsc(hospitalId).count { it.type == "resus" && it.status == "OCCUPIED" },
      traumaActive = active.count { it.traumaActivated },
      massCasualtyActive = massCasualtyRepository.findByHospitalIdAndStatus(hospitalId, "ACTIVE").isNotEmpty(),
    )
  }

  // -- 07.05 full ED: scales, bays, trauma, mass casualty --

  @Transactional
  fun createScale(
    hospitalId: UUID,
    dto: TriageScaleDto,
    actorId: UUID?,
  ): TriageScaleView {
    if (dto.code.isBlank() || dto.name.isBlank()) throw IllegalArgumentException("TRIAGE_SCALE_FIELDS_REQUIRED")
    if (dto.maxLevel !in 3..5) throw IllegalArgumentException("TRIAGE_SCALE_LEVELS_INVALID")
    if (scaleRepository.findByHospitalIdAndCode(hospitalId, dto.code.trim().uppercase()) != null) throw IllegalArgumentException("TRIAGE_SCALE_EXISTS")
    val saved =
      scaleRepository.save(
        com.squamed.core.ops.domain
          .EdTriageScale(
            hospitalId = hospitalId,
            code = dto.code.trim().uppercase(),
            name = dto.name.trim(),
            maxLevel = dto.maxLevel,
          ).also { it.createdBy = actorId },
      )
    return TriageScaleView(saved.id, saved.code, saved.name, saved.maxLevel, saved.active)
  }

  @Transactional(readOnly = true)
  fun scales(hospitalId: UUID): List<TriageScaleView> =
    scaleRepository.findByHospitalIdOrderByCodeAsc(hospitalId).map { TriageScaleView(it.id, it.code, it.name, it.maxLevel, it.active) }

  @Transactional
  fun createBay(
    hospitalId: UUID,
    dto: EdBayDto,
    actorId: UUID?,
  ): EdBayView {
    if (dto.code.isBlank() || dto.name.isBlank()) throw IllegalArgumentException("ED_BAY_FIELDS_REQUIRED")
    if (dto.type.trim().lowercase() !in setOf("resus", "acute", "minor")) throw IllegalArgumentException("ED_BAY_TYPE_INVALID")
    if (bayRepository.findByHospitalIdAndCode(hospitalId, dto.code.trim()) != null) throw IllegalArgumentException("ED_BAY_EXISTS")
    val saved =
      bayRepository.save(
        com.squamed.core.ops.domain
          .EdBay(
            hospitalId = hospitalId,
            code = dto.code.trim(),
            name = dto.name.trim(),
            type = dto.type.trim().lowercase(),
          ).also { it.createdBy = actorId },
      )
    return EdBayView(saved.id, saved.code, saved.name, saved.type, saved.status)
  }

  @Transactional(readOnly = true)
  fun bays(hospitalId: UUID): List<EdBayView> =
    bayRepository.findByHospitalIdOrderByCodeAsc(hospitalId).map { EdBayView(it.id, it.code, it.name, it.type, it.status) }

  @Transactional
  fun updateBay(
    id: UUID,
    hospitalId: UUID,
    dto: EdBayDto,
    actorId: UUID?,
  ): EdBayView {
    val bay = bayRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("ED_BAY_NOT_FOUND")
    if (dto.code.isBlank() || dto.name.isBlank()) throw IllegalArgumentException("ED_BAY_FIELDS_REQUIRED")
    val type = dto.type.trim().lowercase()
    if (type !in setOf("resus", "acute", "minor")) throw IllegalArgumentException("ED_BAY_TYPE_INVALID")
    val code = dto.code.trim()
    val duplicate = bayRepository.findByHospitalIdAndCode(hospitalId, code)
    if (duplicate != null && duplicate.id != id) throw IllegalArgumentException("ED_BAY_EXISTS")
    bay.code = code
    bay.name = dto.name.trim()
    bay.type = type
    bay.updatedBy = actorId
    val saved = bayRepository.save(bay)
    return EdBayView(saved.id, saved.code, saved.name, saved.type, saved.status)
  }

  @Transactional
  fun freeBay(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): EdBayView {
    val bay = bayRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("ED_BAY_NOT_FOUND")
    bay.status = "AVAILABLE"
    bay.updatedBy = actorId
    bayRepository.save(bay)
    encounterRepository.findByHospitalIdAndBayId(hospitalId, id).forEach { encounter ->
      if (encounter.status in ACTIVE_ED_STATUSES) {
        encounter.bayId = null
        encounter.updatedBy = actorId
        encounterRepository.save(encounter)
      }
    }
    return EdBayView(bay.id, bay.code, bay.name, bay.type, bay.status)
  }

  @Transactional
  fun syncDisposition(
    hospitalId: UUID,
    patientId: UUID,
    target: String,
    actorId: UUID?,
  ) {
    encounterRepository
      .findByHospitalIdAndPatientId(hospitalId, patientId)
      .filter { it.status in ACTIVE_ED_STATUSES }
      .forEach { encounter ->
        when (target) {
          "in_treatment" -> {
            if (encounter.status == "WAITING" || encounter.status == "RESUS") encounter.status = "IN_TREATMENT"
          }

          "admitted" -> {
            encounter.status = "ADMITTED"
            releaseBay(encounter, hospitalId, actorId)
          }

          "discharged" -> {
            encounter.status = "DISCHARGED"
            encounter.closedAt = Instant.now()
            releaseBay(encounter, hospitalId, actorId)
          }
        }
        encounter.updatedBy = actorId
        encounterRepository.save(encounter)
      }
  }

  private fun releaseBay(
    encounter: EdEncounter,
    hospitalId: UUID,
    actorId: UUID?,
  ) {
    encounter.bayId?.let { bayId ->
      bayRepository.findByIdAndHospitalId(bayId, hospitalId)?.let { bay ->
        if (bay.status == "OCCUPIED") {
          bay.status = "AVAILABLE"
          bay.updatedBy = actorId
          bayRepository.save(bay)
        }
      }
    }
  }

  @Transactional
  fun assignBay(
    encounterId: UUID,
    hospitalId: UUID,
    bayId: UUID,
    actorId: UUID?,
  ): EdEncounterView {
    val encounter = encounterRepository.findByIdAndHospitalId(encounterId, hospitalId) ?: throw IllegalArgumentException("ED_ENCOUNTER_NOT_FOUND")
    if (encounter.status == "DISCHARGED" || encounter.status == "ADMITTED") throw IllegalStateException("ED_ENCOUNTER_CLOSED")
    val bay = bayRepository.findByIdAndHospitalId(bayId, hospitalId) ?: throw IllegalArgumentException("ED_BAY_NOT_FOUND")
    if (bay.status == "OCCUPIED") throw IllegalStateException("ED_BAY_OCCUPIED")
    encounter.bayId?.let { previous ->
      bayRepository.findByIdAndHospitalId(previous, hospitalId)?.let {
        it.status = "AVAILABLE"
        bayRepository.save(it)
      }
    }
    bay.status = "OCCUPIED"
    bay.updatedBy = actorId
    bayRepository.save(bay)
    encounter.bayId = bayId
    encounter.updatedBy = actorId
    return view(encounterRepository.save(encounter))
  }

  @Transactional
  fun activateTrauma(
    encounterId: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): EdEncounterView {
    val encounter = encounterRepository.findByIdAndHospitalId(encounterId, hospitalId) ?: throw IllegalArgumentException("ED_ENCOUNTER_NOT_FOUND")
    if (encounter.traumaActivated) throw IllegalStateException("TRAUMA_ALREADY_ACTIVATED")
    encounter.traumaActivated = true
    encounter.traumaActivatedAt = Instant.now()
    encounter.updatedBy = actorId
    val saved = encounterRepository.save(encounter)
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "ops.trauma_team_activated",
        occurredAt = Instant.now(),
        source = "ops-service",
        entityType = "ed_encounter",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload = mapOf("patientId" to saved.patientId.toString(), "triageLevel" to saved.triageLevel),
        actorType = "user",
        actorId = actorId,
      ),
    )
    return view(saved)
  }

  @Transactional
  fun declareMassCasualty(
    hospitalId: UUID,
    note: String?,
    actorId: UUID?,
  ): MassCasualtyView {
    if (massCasualtyRepository.findByHospitalIdAndStatus(hospitalId, "ACTIVE").isNotEmpty()) {
      throw IllegalStateException("MASS_CASUALTY_ACTIVE")
    }
    val saved =
      massCasualtyRepository.save(
        com.squamed.core.ops.domain
          .MassCasualtyEvent(
            hospitalId = hospitalId,
            note = note,
            declaredBy = actorId,
          ).also { it.createdBy = actorId },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "ops.mass_casualty_declared",
        occurredAt = Instant.now(),
        source = "ops-service",
        entityType = "mass_casualty_event",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload = mapOf("note" to note),
        actorType = "user",
        actorId = actorId,
      ),
    )
    return massCasualtyView(saved)
  }

  @Transactional
  fun standDownMassCasualty(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): MassCasualtyView {
    val event = massCasualtyRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("MASS_CASUALTY_NOT_FOUND")
    if (event.status != "ACTIVE") throw IllegalStateException("MASS_CASUALTY_NOT_ACTIVE")
    event.status = "STOOD_DOWN"
    event.stoodDownAt = Instant.now()
    event.updatedBy = actorId
    return massCasualtyView(massCasualtyRepository.save(event))
  }

  @Transactional(readOnly = true)
  fun massCasualties(hospitalId: UUID): List<MassCasualtyView> = massCasualtyRepository.findByHospitalIdAndStatus(hospitalId, "ACTIVE").map(::massCasualtyView)

  private fun massCasualtyView(entity: com.squamed.core.ops.domain.MassCasualtyEvent) =
    MassCasualtyView(entity.id, entity.status, entity.note, entity.declaredAt, entity.stoodDownAt)

  private fun view(encounter: EdEncounter) =
    EdEncounterView(
      encounter.id,
      encounter.patientId,
      encounter.triageLevel,
      encounter.chiefComplaint,
      encounter.status,
      encounter.resusActivated,
      encounter.closedAt,
      encounter.triageScaleCode,
      encounter.bayId,
      encounter.traumaActivated,
    )

  companion object {
    private val ACTIVE_ED_STATUSES = setOf("WAITING", "RESUS", "IN_TREATMENT")
  }
}
