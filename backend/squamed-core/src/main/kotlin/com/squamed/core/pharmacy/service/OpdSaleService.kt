package com.squamed.core.pharmacy.service

import com.squamed.core.billing.domain.ShiftCashup
import com.squamed.core.billing.repository.ShiftCashupRepository
import com.squamed.core.pharmacy.api.OpdSaleCreateDto
import com.squamed.core.pharmacy.api.OpdSaleReturnCreateDto
import com.squamed.core.pharmacy.api.OpdSaleReturnView
import com.squamed.core.pharmacy.api.OpdSaleView
import com.squamed.core.pharmacy.api.OpdShiftCloseDto
import com.squamed.core.pharmacy.api.OpdShiftOpenDto
import com.squamed.core.pharmacy.api.OpdShiftView
import com.squamed.core.pharmacy.domain.ControlledRegisterEntry
import com.squamed.core.pharmacy.domain.OpdCounterShift
import com.squamed.core.pharmacy.domain.OpdSale
import com.squamed.core.pharmacy.domain.OpdSaleLine
import com.squamed.core.pharmacy.domain.OpdSaleReturn
import com.squamed.core.pharmacy.domain.PharmacyStock
import com.squamed.core.pharmacy.domain.ScheduleHRegisterEntry
import com.squamed.core.pharmacy.domain.StockLedger
import com.squamed.core.pharmacy.repository.ControlledRegisterRepository
import com.squamed.core.pharmacy.repository.DispensationRepository
import com.squamed.core.pharmacy.repository.DrugLicenceRepository
import com.squamed.core.pharmacy.repository.OpdCounterShiftRepository
import com.squamed.core.pharmacy.repository.OpdSaleLineRepository
import com.squamed.core.pharmacy.repository.OpdSaleRepository
import com.squamed.core.pharmacy.repository.OpdSaleReturnRepository
import com.squamed.core.pharmacy.repository.PharmacyStockRepository
import com.squamed.core.pharmacy.repository.ScheduleHRegisterRepository
import com.squamed.core.pharmacy.repository.StockLedgerRepository
import com.squamed.core.statutory.domain.NdpsRegister
import com.squamed.core.statutory.repository.StatutoryNdpsRegisterRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class OpdSaleService(
  private val saleRepository: OpdSaleRepository,
  private val saleLineRepository: OpdSaleLineRepository,
  private val returnRepository: OpdSaleReturnRepository,
  private val shiftRepository: OpdCounterShiftRepository,
  private val stockRepository: PharmacyStockRepository,
  private val ledgerRepository: StockLedgerRepository,
  private val licenceRepository: DrugLicenceRepository,
  private val billingLinkService: BillingLinkService,
  private val shiftCashupRepository: ShiftCashupRepository,
  private val dispensationRepository: DispensationRepository,
  private val controlledRegisterRepository: ControlledRegisterRepository,
  private val scheduleHRegisterRepository: ScheduleHRegisterRepository,
  private val ndpsRegisterRepository: StatutoryNdpsRegisterRepository,
) {
  private val paymentMethods = setOf("CASH", "CARD", "UPI", "CHEQUE", "DD", "CREDIT", "WALLET", "OTHER")

  // FEFO batch selection with a row lock so concurrent sales cannot oversell the same batch.
  private fun pickFefoStock(
    drugId: UUID,
    hospitalId: UUID,
    quantity: Int,
  ): PharmacyStock {
    val today = LocalDate.now()
    return stockRepository
      .findByDrugIdForUpdate(drugId)
      .filter {
        val expiry = it.expiryDate
        it.isActive &&
          it.ward == null &&
          it.hospitalId == hospitalId &&
          it.quantityOnHand >= quantity &&
          (expiry == null || expiry.isAfter(today))
      }.minWithOrNull(compareBy({ it.expiryDate == null }, { it.expiryDate }))
      ?: throw IllegalArgumentException("INSUFFICIENT_STOCK")
  }

  private fun recordLedger(
    stock: PharmacyStock,
    movement: String,
    delta: Int,
    referenceType: String,
    referenceId: UUID?,
    note: String?,
    actorId: UUID?,
  ) {
    ledgerRepository.save(
      StockLedger(
        hospitalId = stock.hospitalId,
        stockId = stock.id ?: throw IllegalArgumentException("STOCK_NOT_PERSISTED"),
        movement = movement,
        quantityDelta = delta,
        balanceAfter = stock.quantityOnHand,
        referenceType = referenceType,
        referenceId = referenceId,
        actorId = actorId,
        note = note,
        occurredAt = Instant.now(),
      ),
    )
  }

  private fun requireValidLicence(hospitalId: UUID) {
    val today = LocalDate.now()
    val licences = licenceRepository.findByHospitalIdOrderByValidToDesc(hospitalId)
    if (licences.isEmpty()) throw IllegalArgumentException("DRUG_LICENCE_REQUIRED")
    if (licences.none { it.status == "ACTIVE" && !today.isBefore(it.validFrom) && !today.isAfter(it.validTo) }) {
      throw IllegalArgumentException("DRUG_LICENCE_EXPIRED")
    }
  }

  private fun openOrGetShift(
    hospitalId: UUID,
    counterName: String,
    shiftId: UUID?,
    actorId: UUID?,
  ): OpdCounterShift {
    if (shiftId != null) {
      val shift = shiftRepository.findByIdAndHospitalId(shiftId, hospitalId) ?: throw IllegalArgumentException("SHIFT_NOT_FOUND")
      if (shift.status != "OPEN") throw IllegalStateException("SHIFT_NOT_OPEN")
      return shift
    }
    val existing = shiftRepository.findByHospitalIdAndCounterNameAndStatus(hospitalId, counterName, "OPEN")
    if (existing != null) return existing
    return shiftRepository.save(
      OpdCounterShift(
        hospitalId = hospitalId,
        counterName = counterName,
        cashierId = actorId,
        openedAt = Instant.now(),
      ).also { it.createdBy = actorId },
    )
  }

  // ---- shifts ----
  @Transactional(readOnly = true)
  fun shifts(hospitalId: UUID): List<OpdShiftView> = shiftRepository.findByHospitalIdOrderByOpenedAtDesc(hospitalId).map(OpdShiftView::from)

  @Transactional
  fun openShift(
    hospitalId: UUID,
    dto: OpdShiftOpenDto,
    actorId: UUID?,
  ): OpdShiftView {
    val counter = dto.counterName?.trim()?.ifEmpty { null } ?: "MAIN"
    val opening = dto.openingFloat ?: BigDecimal.ZERO
    if (opening.signum() < 0) throw IllegalArgumentException("OPENING_FLOAT_INVALID")
    if (shiftRepository.findByHospitalIdAndCounterNameAndStatus(hospitalId, counter, "OPEN") != null) {
      throw IllegalStateException("SHIFT_ALREADY_OPEN")
    }
    val saved =
      shiftRepository.save(
        OpdCounterShift(
          hospitalId = hospitalId,
          counterName = counter,
          cashierId = actorId,
          openedAt = Instant.now(),
          openingFloat = opening,
        ).also { it.createdBy = actorId },
      )
    return OpdShiftView.from(saved)
  }

  @Transactional
  fun closeShift(
    id: UUID,
    hospitalId: UUID,
    dto: OpdShiftCloseDto,
    actorId: UUID?,
  ): OpdShiftView {
    val shift = shiftRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("SHIFT_NOT_FOUND")
    if (shift.status != "OPEN") throw IllegalStateException("SHIFT_NOT_OPEN")
    val expectedCash = shift.openingFloat.add(shift.cashCollected).subtract(shift.refunds)
    val counted = dto.countedCash
    if (counted != null && counted.signum() < 0) throw IllegalArgumentException("COUNTED_CASH_INVALID")
    val variance = counted?.subtract(expectedCash)
    val cashup =
      shiftCashupRepository.save(
        ShiftCashup(
          hospitalId = hospitalId,
          cashierId = shift.cashierId ?: actorId ?: throw IllegalArgumentException("CASHIER_REQUIRED"),
          openedAt = shift.openedAt,
          closedAt = Instant.now(),
          openingFloatInr = shift.openingFloat,
          cashCollectedInr = shift.cashCollected.subtract(shift.refunds).coerceAtLeast(BigDecimal.ZERO),
          countedCashInr = counted,
          varianceInr = variance,
          status = "CLOSED",
          note = "Pharmacy counter ${shift.counterName} shift ${shift.id}",
          counterCode = "PHARMACY",
          counterName = shift.counterName,
          totalCollectedInr = shift.totalCollected,
        ).also { it.createdBy = actorId },
      )
    shift.status = "CLOSED"
    shift.closedAt = Instant.now()
    shift.countedCash = counted
    shift.variance = variance
    shift.billingHandoffRef = "BILLING-CASHUP-${cashup.id}"
    shift.notes = dto.notes
    shift.updatedBy = actorId
    return OpdShiftView.from(shiftRepository.save(shift))
  }

  // ---- sales ----
  @Transactional(readOnly = true)
  fun sales(hospitalId: UUID): List<OpdSaleView> =
    saleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map { sale ->
      OpdSaleView.from(sale, saleLineRepository.findBySaleId(sale.id!!))
    }

  @Transactional(readOnly = true)
  fun sale(
    id: UUID,
    hospitalId: UUID,
  ): OpdSaleView {
    val sale = saleRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("OPD_SALE_NOT_FOUND")
    return OpdSaleView.from(sale, saleLineRepository.findBySaleId(id))
  }

  @Transactional(readOnly = true)
  fun returns(hospitalId: UUID): List<OpdSaleReturnView> {
    val sales = saleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).associateBy { it.id }
    return returnRepository.findByHospitalIdOrderByProcessedAtDesc(hospitalId).map { ret ->
      OpdSaleReturnView.from(ret, sales[ret.saleId]?.receiptNumber)
    }
  }

  @Transactional
  fun createSale(
    hospitalId: UUID,
    dto: OpdSaleCreateDto,
    actorId: UUID?,
  ): OpdSaleView {
    if (dto.lines.isEmpty()) throw IllegalArgumentException("SALE_LINES_REQUIRED")
    if (dto.lines.any { it.quantity <= 0 }) throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
    val saleType =
      dto.saleType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "OTC"
    if (saleType !in setOf("OTC", "PRESCRIPTION")) throw IllegalArgumentException("SALE_TYPE_INVALID")
    val method =
      dto.paymentMethod
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "CASH"
    if (method !in paymentMethods) throw IllegalArgumentException("PAYMENT_METHOD_INVALID")
    val counter = dto.counterName?.trim()?.ifEmpty { null } ?: "MAIN"
    val rxNumber = dto.prescriptionNumber?.trim()?.ifEmpty { null }
    val prescriptionId = dto.prescriptionId
    if (rxNumber != null &&
      (
        dispensationRepository
          .findByHospitalIdAndPrescriptionNumberIgnoreCase(hospitalId, rxNumber)
          .any { it.status != "returned" && it.status != "cancelled" } ||
          saleRepository
            .findByHospitalIdAndPrescriptionNumberIgnoreCase(hospitalId, rxNumber)
            .any { it.status != "RETURNED" }
      )
    ) {
      throw IllegalArgumentException("PRESCRIPTION_ALREADY_DISPENSED")
    }
    if (prescriptionId != null &&
      (
        dispensationRepository
          .findByPrescriptionId(prescriptionId)
          .any { it.status != "returned" && it.status != "cancelled" } ||
          saleRepository.findByHospitalIdAndPrescriptionId(hospitalId, prescriptionId).any { it.status != "RETURNED" }
      )
    ) {
      throw IllegalArgumentException("PRESCRIPTION_ALREADY_DISPENSED")
    }
    val resolved =
      dto.lines.map { line ->
        val requestedStockId = line.stockId
        val stock =
          if (requestedStockId != null) {
            val s =
              stockRepository.findByIdAndHospitalIdForUpdate(requestedStockId, hospitalId)
                ?: throw IllegalArgumentException("STOCK_NOT_FOUND")
            if (!line.barcode.isNullOrBlank() && !s.barcode.isNullOrBlank() && s.barcode != line.barcode.trim()) {
              throw IllegalArgumentException("BARCODE_MISMATCH")
            }
            if (s.barcode != null && !s.barcode.isNullOrBlank() && line.barcode.isNullOrBlank()) {
              throw IllegalArgumentException("BARCODE_REQUIRED")
            }
            s
          } else if (!line.barcode.isNullOrBlank()) {
            stockRepository
              .findByHospitalIdAndBarcodeForUpdate(hospitalId, line.barcode.trim())
              .firstOrNull { it.isActive && it.barcode == line.barcode.trim() }
              ?: throw IllegalArgumentException("BARCODE_NOT_FOUND")
          } else if (line.drugId != null) {
            pickFefoStock(line.drugId, hospitalId, line.quantity)
          } else {
            throw IllegalArgumentException("STOCK_OR_BARCODE_REQUIRED")
          }
        if (!stock.isActive) throw IllegalArgumentException("STOCK_INACTIVE")
        if (stock.quantityOnHand < line.quantity) throw IllegalArgumentException("INSUFFICIENT_STOCK")
        if (stock.expiryDate != null && !stock.expiryDate!!.isAfter(LocalDate.now())) throw IllegalArgumentException("NEAR_EXPIRY_BLOCK")
        val schedule = stock.schedule.uppercase()
        if (OpdSaleComplianceRules.requiresPrescription(schedule)) {
          val hasDetails =
            !dto.prescriptionNumber.isNullOrBlank() && !dto.prescriberName.isNullOrBlank() && !dto.prescriberRegNo.isNullOrBlank()
          if (!hasDetails) throw IllegalArgumentException("PRESCRIPTION_REQUIRED_FOR_SCHEDULE")
        }
        stock to line
      }
    // Aggregate demand per locked batch so repeated lines on one stock cannot oversell it.
    resolved.groupBy { it.first.id }.forEach { (_, rows) ->
      val stock = rows.first().first
      val demand = rows.sumOf { it.second.quantity }
      if (stock.quantityOnHand < demand) throw IllegalArgumentException("INSUFFICIENT_STOCK")
    }
    if (resolved.any { (stock, _) -> OpdSaleComplianceRules.requiresPrescription(stock.schedule.uppercase()) }) {
      requireValidLicence(hospitalId)
    }
    val saleSchedules = resolved.map { (stock, _) -> stock.schedule.uppercase() }
    val requiresSecondAuthorizer = OpdSaleComplianceRules.requiresSecondAuthorizer(saleSchedules)
    if (requiresSecondAuthorizer && dto.secondAuthorizerId == null) {
      throw IllegalArgumentException("SECOND_AUTHORIZER_REQUIRED")
    }
    val shift = openOrGetShift(hospitalId, counter, dto.shiftId, actorId)
    val count = saleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).size
    val receiptNumber = "OPD-R-%06d".format(count + 1)
    val sale =
      OpdSale(
        hospitalId = hospitalId,
        receiptNumber = receiptNumber,
        counterName = counter,
        shiftId = shift.id,
        patientId = dto.patientId,
        patientName = dto.patientName?.trim()?.ifEmpty { null },
        phone = dto.phone?.trim()?.ifEmpty { null },
        prescriptionNumber = dto.prescriptionNumber?.trim()?.ifEmpty { null },
        prescriptionId = prescriptionId,
        prescriberName = dto.prescriberName?.trim()?.ifEmpty { null },
        prescriberRegNo = dto.prescriberRegNo?.trim()?.ifEmpty { null },
        saleType = saleType,
        paymentMethod = method,
        notes = dto.notes,
      ).also { it.createdBy = actorId }
    val savedSale = saleRepository.saveAndFlush(sale)
    val saleId = savedSale.id ?: throw IllegalStateException("SALE_ID_MISSING")
    var subtotal = BigDecimal.ZERO
    var taxTotal = BigDecimal.ZERO
    var maxGst = BigDecimal.ZERO
    var firstHsn: String? = null
    val savedLines = mutableListOf<OpdSaleLine>()
    resolved.forEach { (stock, line) ->
      val qty = line.quantity
      val unitPrice = (line.unitPrice ?: stock.unitPrice).setScale(2, RoundingMode.HALF_UP)
      val gstRate = line.gstRate ?: stock.gstRate
      val taxable = unitPrice.multiply(BigDecimal.valueOf(qty.toLong())).setScale(2, RoundingMode.HALF_UP)
      val tax = taxable.multiply(gstRate).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
      val savedLine =
        saleLineRepository.save(
          OpdSaleLine(
            saleId = saleId,
            drugId = line.drugId ?: stock.drugId,
            stockId = stock.id,
            drugName = line.drugName?.trim()?.ifEmpty { null } ?: stock.drugName,
            batchNumber = stock.batchNumber,
            expiryDate = stock.expiryDate,
            barcode = line.barcode?.trim()?.ifEmpty { null } ?: stock.barcode,
            schedule = stock.schedule.uppercase(),
            quantity = qty,
            unitPrice = unitPrice,
            gstRate = gstRate,
            taxAmount = tax,
            lineTotal = taxable.add(tax),
          ).also { it.createdBy = actorId },
        )
      savedLines += savedLine
      subtotal = subtotal.add(taxable)
      taxTotal = taxTotal.add(tax)
      if (gstRate > maxGst) maxGst = gstRate
      if (firstHsn == null) firstHsn = stock.hsnCode
      stock.quantityOnHand -= qty
      stock.updatedBy = actorId
      val savedStock = stockRepository.saveAndFlush(stock)
      recordLedger(savedStock, "DISPENSE", -qty, "opd_sale", saleId, "OPD sale $receiptNumber", actorId)
      val lineSchedule = savedLine.schedule.uppercase()
      if (OpdSaleComplianceRules.requiresRegister(lineSchedule)) {
        val now = Instant.now()
        scheduleHRegisterRepository.save(
          ScheduleHRegisterEntry(
            hospitalId = hospitalId,
            saleId = saleId,
            saleLineId = savedLine.id,
            drugId = savedLine.drugId,
            drugName = savedLine.drugName,
            batchNumber = savedLine.batchNumber,
            schedule = lineSchedule,
            quantity = qty,
            patientId = dto.patientId,
            patientName = dto.patientName?.trim()?.ifEmpty { null },
            prescriptionNumber = rxNumber,
            prescriberName = dto.prescriberName?.trim()?.ifEmpty { null },
            prescriberRegNo = dto.prescriberRegNo?.trim()?.ifEmpty { null },
            dispensedBy = actorId,
            secondAuthorizerId = dto.secondAuthorizerId,
            dispensedAt = now,
          ).also { it.createdBy = actorId },
        )
        if (lineSchedule in OpdSaleComplianceRules.CONTROLLED_SCHEDULES) {
          controlledRegisterRepository.save(
            ControlledRegisterEntry(
              hospitalId = hospitalId,
              dispensationId = null,
              drugId = savedLine.drugId,
              drugName = savedLine.drugName,
              batchNumber = savedLine.batchNumber,
              quantity = qty,
              dispensedBy = actorId,
              secondAuthorizerId = dto.secondAuthorizerId ?: throw IllegalArgumentException("SECOND_AUTHORIZER_REQUIRED"),
              occurredAt = now,
              schedule = lineSchedule,
              patientId = dto.patientId,
            ),
          )
        }
        if (lineSchedule == "NDPS") {
          ndpsRegisterRepository.save(
            NdpsRegister(
              hospitalId = hospitalId,
              drugName = savedLine.drugName,
              batchNumber = savedLine.batchNumber,
              transactionType = "DISPENSING",
              quantityIn = BigDecimal.ZERO,
              quantityOut = BigDecimal.valueOf(qty.toLong()),
              balance = BigDecimal.ZERO,
              patientId = dto.patientId,
              prescriber = dto.prescriberName?.trim()?.ifEmpty { null },
              witnessName = dto.secondAuthorizerId?.toString(),
              recordedAt = now,
              notes = "OPD sale $receiptNumber",
              prescriptionNo = rxNumber,
              patientName = dto.patientName?.trim()?.ifEmpty { null },
            ).also { it.createdBy = actorId },
          )
        }
      }
    }
    val discount = dto.discount ?: BigDecimal.ZERO
    if (discount.signum() < 0) throw IllegalArgumentException("DISCOUNT_INVALID")
    if (discount > subtotal) throw IllegalArgumentException("DISCOUNT_EXCEEDS_SUBTOTAL")
    val total = subtotal.subtract(discount).add(taxTotal).setScale(2, RoundingMode.HALF_UP)
    val paid = (dto.paidAmount ?: total).setScale(2, RoundingMode.HALF_UP)
    if (paid < total) throw IllegalArgumentException("PAYMENT_INSUFFICIENT")
    val change = paid.subtract(total).setScale(2, RoundingMode.HALF_UP)
    savedSale.subtotal = subtotal.setScale(2, RoundingMode.HALF_UP)
    savedSale.discount = discount.setScale(2, RoundingMode.HALF_UP)
    savedSale.taxAmount = taxTotal.setScale(2, RoundingMode.HALF_UP)
    savedSale.totalAmount = total
    savedSale.paidAmount = paid
    savedSale.changeAmount = change
    if (dto.patientId != null) {
      val taxCategory = if (maxGst >= BigDecimal("12")) "GOODS_GST_12" else "GOODS_GST_5"
      val result =
        billingLinkService.postCharge(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          chargeCode = "PHARMACY_OPD",
          chargeName = "Pharmacy sale $receiptNumber",
          category = "PHARMACY",
          quantity = 1,
          unitPrice = subtotal.subtract(discount).coerceAtLeast(BigDecimal.ZERO),
          taxCategory = taxCategory,
          hsnCode = firstHsn ?: if (taxCategory == "GOODS_GST_12") "9018" else "3004",
          referenceType = "opd_pharmacy_sale",
          referenceId = saleId,
          actorId = actorId,
        )
      savedSale.chargeId = result.chargeId
      savedSale.invoiceId = result.invoiceId
      savedSale.billed = true
    }
    val saved = saleRepository.save(savedSale)
    // Counter-wise collection updates the shift hook.
    when (method) {
      "CASH" -> shift.cashCollected = shift.cashCollected.add(total)
      "CARD" -> shift.cardCollected = shift.cardCollected.add(total)
      "UPI" -> shift.upiCollected = shift.upiCollected.add(total)
      else -> shift.otherCollected = shift.otherCollected.add(total)
    }
    shift.totalCollected = shift.totalCollected.add(total)
    shift.updatedBy = actorId
    shiftRepository.save(shift)
    return OpdSaleView.from(saved, savedLines)
  }

  // ---- returns ----
  @Transactional
  fun createReturn(
    hospitalId: UUID,
    dto: OpdSaleReturnCreateDto,
    actorId: UUID?,
  ): OpdSaleReturnView {
    if (dto.reason.isBlank()) throw IllegalArgumentException("RETURN_REASON_REQUIRED")
    val sale = saleRepository.findByIdAndHospitalId(dto.saleId, hospitalId) ?: throw IllegalArgumentException("OPD_SALE_NOT_FOUND")
    if (sale.status == "RETURNED") throw IllegalStateException("SALE_ALREADY_RETURNED")
    val lines = saleLineRepository.findBySaleId(sale.id!!)
    val targets =
      if (dto.lineId != null) {
        val line = lines.firstOrNull { it.id == dto.lineId } ?: throw IllegalArgumentException("SALE_LINE_NOT_FOUND")
        listOf(line to (dto.quantity ?: (line.quantity - line.returnedQuantity)))
      } else {
        if (dto.quantity != null) throw IllegalArgumentException("LINE_ID_REQUIRED_FOR_PARTIAL_RETURN")
        lines.filter { it.quantity > it.returnedQuantity }.map { it to (it.quantity - it.returnedQuantity) }
      }
    if (targets.isEmpty()) throw IllegalStateException("SALE_NOTHING_TO_RETURN")
    val restock = dto.restock ?: true
    val refundMethod =
      dto.refundMethod
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: sale.paymentMethod
    val count = returnRepository.findByHospitalIdOrderByProcessedAtDesc(hospitalId).size
    val returnRow =
      returnRepository.save(
        OpdSaleReturn(
          hospitalId = hospitalId,
          saleId = sale.id!!,
          returnNumber = "OPD-RT-%06d".format(count + 1),
          reason = dto.reason.trim(),
          refundAmount = BigDecimal.ZERO,
          refundMethod = refundMethod,
          restocked = restock,
          shiftId = sale.shiftId,
          processedBy = actorId,
          processedAt = Instant.now(),
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    val returnId = returnRow.id ?: throw IllegalStateException("RETURN_ID_MISSING")
    var refund = BigDecimal.ZERO
    targets.forEach { (line, qty) ->
      if (qty <= 0) throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
      val remaining = line.quantity - line.returnedQuantity
      if (qty > remaining) throw IllegalArgumentException("RETURN_EXCEEDS_SOLD")
      val unitGross = line.lineTotal.divide(BigDecimal.valueOf(line.quantity.toLong()), 4, RoundingMode.HALF_UP)
      refund = refund.add(unitGross.multiply(BigDecimal.valueOf(qty.toLong())).setScale(2, RoundingMode.HALF_UP))
      line.returnedQuantity += qty
      line.updatedBy = actorId
      saleLineRepository.save(line)
      val stockId = line.stockId
      if (restock && stockId != null) {
        val stock = stockRepository.findByIdAndHospitalId(stockId, hospitalId)
        if (stock != null) {
          stock.quantityOnHand += qty
          stock.updatedBy = actorId
          val savedStock = stockRepository.saveAndFlush(stock)
          recordLedger(savedStock, "RESTOCK", qty, "opd_sale_return", returnId, dto.reason, actorId)
        }
      }
    }
    returnRow.refundAmount = refund
    val saved = returnRepository.save(returnRow)
    if (sale.chargeId != null && refund.signum() > 0) {
      billingLinkService.reverseCharge(
        chargeId = sale.chargeId,
        amountInr = refund,
        reason = dto.reason.trim(),
        actorId = actorId,
        hospitalId = hospitalId,
      )
    }
    val allReturned = lines.all { it.returnedQuantity >= it.quantity }
    sale.status = if (allReturned) "RETURNED" else "PARTIAL_RETURN"
    sale.updatedBy = actorId
    saleRepository.save(sale)
    sale.shiftId?.let { shiftId ->
      shiftRepository.findByIdAndHospitalId(shiftId, hospitalId)?.let { shift ->
        if (shift.status == "OPEN") {
          shift.refunds = shift.refunds.add(refund)
          shift.updatedBy = actorId
          shiftRepository.save(shift)
        }
      }
    }
    return OpdSaleReturnView.from(saved, sale.receiptNumber)
  }
}
