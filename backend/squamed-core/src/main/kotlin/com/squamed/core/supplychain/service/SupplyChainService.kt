package com.squamed.core.supplychain.service

import com.squamed.core.pharmacy.service.BillingLinkService
import com.squamed.core.supplychain.api.ConsumableStockAdjustDto
import com.squamed.core.supplychain.api.ConsumableStockCreateDto
import com.squamed.core.supplychain.api.ConsumableStockView
import com.squamed.core.supplychain.api.ImplantTraceUpdateDto
import com.squamed.core.supplychain.api.ImplantTraceView
import com.squamed.core.supplychain.api.OtIssueCreateDto
import com.squamed.core.supplychain.api.OtIssueView
import com.squamed.core.supplychain.domain.ConsumableStock
import com.squamed.core.supplychain.domain.ImplantTrace
import com.squamed.core.supplychain.domain.OtIssue
import com.squamed.core.supplychain.domain.OtIssueLine
import com.squamed.core.supplychain.repository.ConsumableStockRepository
import com.squamed.core.supplychain.repository.ImplantTraceRepository
import com.squamed.core.supplychain.repository.OtIssueLineRepository
import com.squamed.core.supplychain.repository.OtIssueRepository
import com.squamed.core.surgery.repository.SurgeryScheduleRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class SupplyChainService(
  private val stockRepository: ConsumableStockRepository,
  private val issueRepository: OtIssueRepository,
  private val issueLineRepository: OtIssueLineRepository,
  private val implantRepository: ImplantTraceRepository,
  private val surgeryScheduleRepository: SurgeryScheduleRepository,
  private val billingLinkService: BillingLinkService,
) {
  @Transactional(readOnly = true)
  fun consumables(
    hospitalId: UUID,
    search: String? = null,
    implantOnly: Boolean? = null,
  ): List<ConsumableStockView> {
    val needle = search?.trim()?.lowercase()?.ifEmpty { null }
    return stockRepository
      .findByHospitalIdOrderByItemNameAsc(hospitalId)
      .filter { implantOnly != true || it.isImplant }
      .filter {
        needle == null || it.itemName.lowercase().contains(needle) || it.itemCode.lowercase().contains(needle) ||
          it.barcode?.lowercase()?.contains(needle) == true || it.serialNumber?.lowercase()?.contains(needle) == true
      }.map(ConsumableStockView::from)
  }

  @Transactional
  fun createStock(
    hospitalId: UUID,
    dto: ConsumableStockCreateDto,
    actorId: UUID?,
  ): ConsumableStockView {
    if (dto.itemCode.isBlank() || dto.itemName.isBlank()) throw IllegalArgumentException("CONSUMABLE_ITEM_REQUIRED")
    if (dto.quantityOnHand < 0) throw IllegalArgumentException("QUANTITY_INVALID")
    if (dto.unitPrice.signum() < 0) throw IllegalArgumentException("UNIT_PRICE_INVALID")
    val isImplant = dto.isImplant ?: (dto.category?.trim()?.uppercase() == "IMPLANT")
    val category =
      dto.category
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: if (isImplant) "IMPLANT" else "CONSUMABLE"
    if (category !in setOf("CONSUMABLE", "IMPLANT")) throw IllegalArgumentException("CONSUMABLE_CATEGORY_INVALID")
    val batch = dto.batchNumber?.trim()?.ifEmpty { null }
    val serial = dto.serialNumber?.trim()?.ifEmpty { null }
    val existing =
      if (serial == null) {
        stockRepository
          .findByHospitalIdOrderByItemNameAsc(hospitalId)
          .firstOrNull {
            it.itemCode.equals(dto.itemCode.trim(), ignoreCase = true) && it.batchNumber == batch &&
              it.isImplant == isImplant && it.serialNumber == null
          }
      } else {
        stockRepository
          .findByHospitalIdOrderByItemNameAsc(hospitalId)
          .firstOrNull { it.itemCode.equals(dto.itemCode.trim(), ignoreCase = true) && it.serialNumber == serial }
      }
    val stock =
      existing ?: ConsumableStock(
        hospitalId = hospitalId,
        itemCode = dto.itemCode.trim(),
        itemName = dto.itemName.trim(),
        category = category,
        batchNumber = batch,
        serialNumber = serial,
        lotNumber = dto.lotNumber?.trim()?.ifEmpty { null },
        catalogNumber = dto.catalogNumber?.trim()?.ifEmpty { null },
        manufacturer = dto.manufacturer?.trim()?.ifEmpty { null },
        expiryDate = dto.expiryDate,
        quantityOnHand = 0,
        unitPrice = dto.unitPrice,
        gstRate = dto.gstRate ?: BigDecimal("5.00"),
        hsnCode = dto.hsnCode?.trim()?.ifEmpty { null } ?: if (isImplant) "9021" else "3006",
        barcode = dto.barcode?.trim()?.ifEmpty { null },
        location = dto.location?.trim()?.ifEmpty { null },
        vendorId = dto.vendorId,
        isImplant = isImplant,
        notes = dto.notes,
      ).also { it.createdBy = actorId }
    stock.quantityOnHand += dto.quantityOnHand
    if (dto.unitPrice.signum() > 0) stock.unitPrice = dto.unitPrice
    dto.expiryDate?.let { stock.expiryDate = it }
    dto.manufacturer?.let { stock.manufacturer = it }
    dto.lotNumber?.let { stock.lotNumber = it }
    dto.catalogNumber?.let { stock.catalogNumber = it }
    dto.barcode?.let { stock.barcode = it }
    dto.location?.let { stock.location = it }
    stock.updatedBy = actorId
    return ConsumableStockView.from(stockRepository.save(stock))
  }

  @Transactional
  fun adjustStock(
    id: UUID,
    hospitalId: UUID,
    dto: ConsumableStockAdjustDto,
    actorId: UUID?,
  ): ConsumableStockView {
    val stock = stockRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("CONSUMABLE_NOT_FOUND")
    if (dto.quantityDelta == 0) throw IllegalArgumentException("ADJUSTMENT_NONZERO_REQUIRED")
    if (dto.reason.isBlank()) throw IllegalArgumentException("ADJUSTMENT_REASON_REQUIRED")
    if (dto.quantityDelta < 0 && stock.quantityOnHand < -dto.quantityDelta) throw IllegalArgumentException("INSUFFICIENT_STOCK")
    stock.quantityOnHand += dto.quantityDelta
    stock.updatedBy = actorId
    return ConsumableStockView.from(stockRepository.save(stock))
  }

  private fun issueView(issue: OtIssue): OtIssueView {
    val lines = issue.id?.let { issueLineRepository.findByIssueId(it) } ?: emptyList()
    val implants = lines.mapNotNull { line -> line.id?.let { implantRepository.findByIssueLineId(it) } }
    return OtIssueView.from(issue, lines, implants)
  }

  @Transactional(readOnly = true)
  fun issues(
    hospitalId: UUID,
    surgeryScheduleId: UUID? = null,
  ): List<OtIssueView> =
    issueRepository
      .findByHospitalIdOrderByIssuedAtDesc(hospitalId)
      .filter { surgeryScheduleId == null || it.surgeryScheduleId == surgeryScheduleId }
      .map(::issueView)

  @Transactional(readOnly = true)
  fun issue(
    id: UUID,
    hospitalId: UUID,
  ): OtIssueView {
    val issue = issueRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("OT_ISSUE_NOT_FOUND")
    return issueView(issue)
  }

  @Transactional
  fun createIssue(
    hospitalId: UUID,
    dto: OtIssueCreateDto,
    actorId: UUID?,
  ): OtIssueView {
    if (dto.lines.isEmpty()) throw IllegalArgumentException("OT_ISSUE_LINES_REQUIRED")
    if (dto.lines.any { it.quantity <= 0 }) throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
    val schedule =
      surgeryScheduleRepository.findAllForHospital(hospitalId).firstOrNull { it.id == dto.surgeryScheduleId }
        ?: throw IllegalArgumentException("SURGERY_SCHEDULE_NOT_FOUND")
    val today = LocalDate.now()
    val count = issueRepository.findByHospitalIdOrderByIssuedAtDesc(hospitalId).size
    val issue =
      issueRepository.save(
        OtIssue(
          hospitalId = hospitalId,
          issueNumber = "OTI-%06d".format(count + 1),
          surgeryScheduleId = schedule.id!!,
          patientId = schedule.patientId,
          admissionId = schedule.admissionId,
          theatre = dto.theatre?.trim()?.ifEmpty { null },
          issuedBy = actorId,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    dto.lines.forEach { requestLine ->
      val stock =
        stockRepository.findByIdAndHospitalId(requestLine.consumableId, hospitalId)
          ?: throw IllegalArgumentException("CONSUMABLE_NOT_FOUND")
      if (!stock.active) throw IllegalArgumentException("CONSUMABLE_INACTIVE")
      if (stock.quantityOnHand < requestLine.quantity) throw IllegalArgumentException("INSUFFICIENT_STOCK")
      if (stock.expiryDate != null && stock.expiryDate!!.isBefore(today)) throw IllegalArgumentException("CONSUMABLE_EXPIRED")
      stock.quantityOnHand -= requestLine.quantity
      stock.updatedBy = actorId
      stockRepository.saveAndFlush(stock)
      val line =
        issueLineRepository.save(
          OtIssueLine(
            issueId = issue.id!!,
            consumableId = stock.id!!,
            itemCode = stock.itemCode,
            itemName = stock.itemName,
            category = stock.category,
            batchNumber = stock.batchNumber,
            serialNumber = stock.serialNumber,
            lotNumber = stock.lotNumber,
            catalogNumber = stock.catalogNumber,
            manufacturer = stock.manufacturer,
            expiryDate = stock.expiryDate,
            quantity = requestLine.quantity,
            unitPrice = stock.unitPrice,
            gstRate = stock.gstRate,
            hsnCode = stock.hsnCode,
            isImplant = stock.isImplant || stock.category == "IMPLANT",
          ).also { it.createdBy = actorId },
        )
      if (line.isImplant) {
        implantRepository.save(
          ImplantTrace(
            hospitalId = hospitalId,
            consumableId = stock.id,
            issueLineId = line.id,
            surgeryScheduleId = schedule.id!!,
            patientId = schedule.patientId,
            implantName = stock.itemName,
            itemCode = stock.itemCode,
            serialNumber = stock.serialNumber,
            lotNumber = stock.lotNumber,
            catalogNumber = stock.catalogNumber,
            manufacturer = stock.manufacturer,
            expiryDate = stock.expiryDate,
            quantity = requestLine.quantity,
            notes = dto.notes,
          ).also { it.createdBy = actorId },
        )
      }
      billLine(issue, line, actorId)
    }
    issue.status = "ISSUED"
    issue.updatedBy = actorId
    issueRepository.save(issue)
    return issueView(issue)
  }

  private fun billLine(
    issue: OtIssue,
    line: OtIssueLine,
    actorId: UUID?,
  ) {
    if (line.billed) return
    val patientId = issue.patientId ?: throw IllegalStateException("OT_ISSUE_PATIENT_REQUIRED")
    val taxCategory = if (line.gstRate >= BigDecimal("12")) "GOODS_GST_12" else "GOODS_GST_5"
    val result =
      billingLinkService.postCharge(
        hospitalId = issue.hospitalId,
        patientId = patientId,
        chargeCode = line.itemCode,
        chargeName = line.itemName,
        category = if (line.isImplant) "IMPLANT" else "SURGICAL_CONSUMABLE",
        quantity = line.quantity,
        unitPrice = line.unitPrice,
        taxCategory = taxCategory,
        hsnCode = line.hsnCode,
        referenceType = "ot_issue_line",
        referenceId = line.id!!,
        actorId = actorId,
        sourceEventId = line.id,
      )
    line.billed = true
    line.chargeId = result.chargeId
    line.invoiceId = result.invoiceId
    line.billedAt = Instant.now()
    line.updatedBy = actorId
    issueLineRepository.save(line)
    line.id?.let { lineId ->
      implantRepository.findByIssueLineId(lineId)?.let { trace ->
        trace.chargeId = result.chargeId
        trace.invoiceId = result.invoiceId
        trace.billingStatus = if (result.invoiceId != null) "BILLED" else "CHARGED"
        trace.updatedBy = actorId
        implantRepository.save(trace)
      }
    }
  }

  @Transactional
  fun billIssue(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): OtIssueView {
    val issue = issueRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("OT_ISSUE_NOT_FOUND")
    val lines = issueLineRepository.findByIssueId(id)
    lines.filter { !it.billed }.forEach { billLine(issue, it, actorId) }
    return issueView(issue)
  }

  @Transactional(readOnly = true)
  fun implants(
    hospitalId: UUID,
    patientId: UUID? = null,
    surgeryScheduleId: UUID? = null,
  ): List<ImplantTraceView> =
    implantRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { surgeryScheduleId == null || it.surgeryScheduleId == surgeryScheduleId }
      .map(ImplantTraceView::from)

  @Transactional
  fun updateImplantTrace(
    id: UUID,
    hospitalId: UUID,
    dto: ImplantTraceUpdateDto,
    actorId: UUID?,
  ): ImplantTraceView {
    val trace = implantRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("IMPLANT_TRACE_NOT_FOUND")
    dto.implantedBy?.let {
      trace.implantedBy = it
      trace.implantedAt = Instant.now()
    }
    dto.notes?.let { trace.notes = it }
    trace.updatedBy = actorId
    return ImplantTraceView.from(implantRepository.save(trace))
  }
}
