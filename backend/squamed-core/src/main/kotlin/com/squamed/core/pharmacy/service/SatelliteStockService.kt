package com.squamed.core.pharmacy.service

import com.squamed.core.billing.api.CreditNoteRequestDto
import com.squamed.core.billing.service.BillingService
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.identity.service.DepartmentScopeService
import com.squamed.core.pharmacy.api.SatelliteDispenseRequestDto
import com.squamed.core.pharmacy.api.SatelliteDispenseResult
import com.squamed.core.pharmacy.api.SatelliteReturnResult
import com.squamed.core.pharmacy.api.SatelliteStockView
import com.squamed.core.pharmacy.api.SatelliteTransferRequestDto
import com.squamed.core.pharmacy.api.SatelliteTransferResult
import com.squamed.core.pharmacy.api.StockLocationView
import com.squamed.core.pharmacy.domain.Dispensation
import com.squamed.core.pharmacy.domain.PharmacyStock
import com.squamed.core.pharmacy.domain.StockLedger
import com.squamed.core.pharmacy.repository.DispensationRepository
import com.squamed.core.pharmacy.repository.PharmacyStockRepository
import com.squamed.core.pharmacy.repository.StockLedgerRepository
import com.squamed.core.pharmacy.repository.StockLocationRepository
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class SatelliteStockService(
  private val stockLocationRepository: StockLocationRepository,
  private val pharmacyStockRepository: PharmacyStockRepository,
  private val stockLedgerRepository: StockLedgerRepository,
  private val dispensationRepository: DispensationRepository,
  private val billingLinkService: BillingLinkService,
  private val billingService: BillingService,
  private val tenantResolver: TenantResolver,
  private val departmentScopeService: DepartmentScopeService,
) {
  @Transactional(readOnly = true)
  fun listLocations(): List<StockLocationView> = stockLocationRepository.findAllByOrderBySortOrderAscCodeAsc().map { StockLocationView.from(it) }

  @Transactional(readOnly = true)
  fun listStock(
    principal: SquamedPrincipal,
    hospitalId: UUID,
    location: String?,
  ): List<SatelliteStockView> {
    val code = location?.trim()?.uppercase()?.ifEmpty { null } ?: "MAIN"
    ensureLocationAccess(principal, code)
    return pharmacyStockRepository
      .findAllForHospital(hospitalId)
      .filter { it.hospitalId == hospitalId && matchesLocation(it, code) }
      .sortedBy { it.drugName }
      .map { SatelliteStockView.from(it) }
  }

  @Transactional
  fun transfer(
    principal: SquamedPrincipal,
    dto: SatelliteTransferRequestDto,
  ): SatelliteTransferResult {
    val hospitalId = tenantResolver.pinOrDefault(principal, null)
    val fromLocation = normalizeLocation(dto.fromLocation)
    val toLocation = normalizeLocation(dto.toLocation)
    ensureLocationAccess(principal, fromLocation)
    ensureLocationAccess(principal, toLocation)
    if (fromLocation == toLocation) throw IllegalArgumentException("TRANSFER_SAME_LOCATION")
    if (dto.quantity <= 0) throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
    val source = pickFefoStock(hospitalId, fromLocation, dto.drugId, dto.drugName, dto.quantity)
    source.quantityOnHand -= dto.quantity
    source.updatedBy = principal.userId
    val savedSource = pharmacyStockRepository.saveAndFlush(source)
    val dest =
      pharmacyStockRepository
        .findAllForHospital(hospitalId)
        .firstOrNull { it.id != savedSource.id && it.hospitalId == hospitalId && matchesLocation(it, toLocation) && sameDrugBatch(it, savedSource) }
        ?: PharmacyStock(
          hospitalId = hospitalId,
          drugId = savedSource.drugId,
          drugCode = savedSource.drugCode,
          drugName = savedSource.drugName,
          batchNumber = savedSource.batchNumber,
          expiryDate = savedSource.expiryDate,
          quantityOnHand = 0,
          reorderLevel = savedSource.reorderLevel,
          unitPrice = savedSource.unitPrice,
          location = toLocation,
          schedule = savedSource.schedule,
          isActive = true,
          ward = toLocation,
          binCode = savedSource.binCode,
          barcode = savedSource.barcode,
          vendorId = savedSource.vendorId,
          consignment = savedSource.consignment,
          gstRate = savedSource.gstRate,
          hsnCode = savedSource.hsnCode,
        ).also { it.createdBy = principal.userId }
    dest.quantityOnHand += dto.quantity
    dest.updatedBy = principal.userId
    val savedDest = pharmacyStockRepository.saveAndFlush(dest)
    val transferId = UUID.randomUUID()
    recordLedger(savedSource, "TRANSFER_OUT", -dto.quantity, "satellite_transfer", transferId, "Transfer to $toLocation", principal.userId)
    recordLedger(savedDest, "TRANSFER_IN", dto.quantity, "satellite_transfer", transferId, "Transfer from $fromLocation", principal.userId)
    return SatelliteTransferResult(
      fromStockId = savedSource.id ?: throw IllegalStateException("STOCK_ID_MISSING"),
      toStockId = savedDest.id ?: throw IllegalStateException("STOCK_ID_MISSING"),
      drugName = savedSource.drugName,
      quantity = dto.quantity,
      fromBalance = savedSource.quantityOnHand,
      toBalance = savedDest.quantityOnHand,
      fromLocation = fromLocation,
      toLocation = toLocation,
    )
  }

  @Transactional
  fun dispense(
    principal: SquamedPrincipal,
    dto: SatelliteDispenseRequestDto,
  ): SatelliteDispenseResult {
    val hospitalId = tenantResolver.pinOrDefault(principal, null)
    val patientId = dto.patientId ?: throw IllegalArgumentException("PATIENT_REQUIRED")
    val location = normalizeLocation(dto.location)
    ensureLocationAccess(principal, location)
    if (location != "MAIN" && dto.encounterId == null) throw IllegalArgumentException("ENCOUNTER_REQUIRED")
    if (dto.quantity <= 0) throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
    val stock = pickFefoStock(hospitalId, location, dto.drugId, dto.drugName, dto.quantity)
    val unitPrice = dto.unitPrice ?: stock.unitPrice
    val totalPrice = unitPrice.multiply(BigDecimal.valueOf(dto.quantity.toLong())).setScale(2, RoundingMode.HALF_UP)
    stock.quantityOnHand -= dto.quantity
    stock.updatedBy = principal.userId
    val savedStock = pharmacyStockRepository.saveAndFlush(stock)
    val dispensation =
      dispensationRepository.saveAndFlush(
        Dispensation(
          hospitalId = hospitalId,
          prescriptionId = dto.prescriptionId,
          patientId = patientId,
          encounterId = dto.encounterId,
          drugId = stock.drugId ?: dto.drugId,
          drugName = stock.drugName,
          quantity = dto.quantity,
          status = "dispensed",
          dispensedBy = principal.userId,
          dispensedAt = Instant.now(),
          unitPrice = unitPrice,
          totalPrice = totalPrice,
          notes = dto.notes,
          stockId = savedStock.id,
          batchNumber = savedStock.batchNumber,
          expiryDate = savedStock.expiryDate,
          schedule = savedStock.schedule.uppercase(),
          prescriptionNumber = dto.prescriptionNumber,
          prescriberName = dto.prescriberName,
          prescriberRegNo = dto.prescriberRegNo,
          patientName = dto.patientName,
          patientAddress = dto.patientAddress,
          barcode = savedStock.barcode,
        ).also { it.createdBy = principal.userId },
      )
    val dispId = dispensation.id ?: throw IllegalStateException("DISPENSATION_ID_MISSING")
    recordLedger(savedStock, "DISPENSE", -dto.quantity, "satellite_dispensation", dispId, dto.notes, principal.userId)
    val taxCategory = if (savedStock.gstRate >= BigDecimal("12")) "GOODS_GST_12" else "GOODS_GST_5"
    val charge =
      billingLinkService.postCharge(
        hospitalId = hospitalId,
        patientId = patientId,
        encounterId = dto.encounterId,
        chargeCode = savedStock.drugCode,
        chargeName = savedStock.drugName,
        category = "PHARMACY",
        quantity = dto.quantity,
        unitPrice = unitPrice,
        taxCategory = taxCategory,
        hsnCode = savedStock.hsnCode,
        referenceType = "satellite_dispensation",
        referenceId = dispId,
        actorId = principal.userId,
        sourceEventId = dispId,
      )
    dispensation.billed = true
    dispensation.chargeId = charge.chargeId
    dispensation.invoiceId = charge.invoiceId
    dispensation.billedAt = Instant.now()
    dispensation.updatedBy = principal.userId
    dispensationRepository.save(dispensation)
    return SatelliteDispenseResult(
      dispensationId = dispId,
      drugName = savedStock.drugName,
      quantity = dto.quantity,
      unitPrice = unitPrice,
      totalPrice = totalPrice,
      batchNumber = savedStock.batchNumber,
      expiryDate = savedStock.expiryDate,
      location = location,
      chargeId = charge.chargeId,
      invoiceId = charge.invoiceId,
      billed = true,
    )
  }

  @Transactional
  fun returnDispensation(
    principal: SquamedPrincipal,
    id: UUID,
    quantity: Int?,
    reason: String?,
  ): SatelliteReturnResult {
    val hospitalId = tenantResolver.pinOrDefault(principal, null)
    val dispensation =
      dispensationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DISPENSATION_NOT_FOUND")
    if (dispensation.status !in setOf("dispensed", "verified")) throw IllegalArgumentException("DISPENSATION_NOT_DISPENSED")
    val remaining = (dispensation.quantity - dispensation.returnedQuantity).coerceAtLeast(0)
    if (remaining <= 0) throw IllegalArgumentException("DISPENSATION_NOT_RETURNABLE")
    val qty = quantity ?: remaining
    if (qty <= 0) throw IllegalArgumentException("QUANTITY_POSITIVE_REQUIRED")
    if (qty > remaining) throw IllegalArgumentException("RETURN_EXCEEDS_DISPENSED")
    val stockId = dispensation.stockId ?: throw IllegalArgumentException("STOCK_NOT_FOUND")
    val stock = pharmacyStockRepository.findById(stockId).orElseThrow { IllegalArgumentException("STOCK_NOT_FOUND") }
    if (stock.hospitalId != hospitalId) throw IllegalArgumentException("STOCK_NOT_FOUND")
    ensureLocationAccess(principal, stockLocationOf(stock))
    stock.quantityOnHand += qty
    stock.updatedBy = principal.userId
    val savedStock = pharmacyStockRepository.saveAndFlush(stock)
    recordLedger(savedStock, "RETURN", qty, "satellite_dispensation", dispensation.id, reason, principal.userId)
    dispensation.returnedQuantity += qty
    if (dispensation.returnedQuantity >= dispensation.quantity) dispensation.status = "returned"
    reason?.trim()?.ifEmpty { null }?.let { dispensation.notes = listOfNotNull(dispensation.notes, it).joinToString(" | ") }
    dispensation.updatedBy = principal.userId
    val saved = dispensationRepository.save(dispensation)
    val creditNoteId = attemptCreditNote(saved, qty, reason, principal, hospitalId)
    return SatelliteReturnResult(
      dispensationId = saved.id ?: id,
      returnedQuantity = saved.returnedQuantity,
      stockBalance = savedStock.quantityOnHand,
      creditNoteId = creditNoteId,
    )
  }

  private fun attemptCreditNote(
    dispensation: Dispensation,
    quantity: Int,
    reason: String?,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): UUID? {
    val invoiceId = dispensation.invoiceId ?: return null
    if (!dispensation.billed) return null
    val amount = dispensation.unitPrice.multiply(BigDecimal.valueOf(quantity.toLong())).setScale(2, RoundingMode.HALF_UP)
    if (amount <= BigDecimal.ZERO) return null
    val note = reason?.trim()?.ifEmpty { null } ?: "Satellite pharmacy return"
    // shortcut: credit note failure (e.g. invoice cancelled or already credited) does not block restocking; surface via billing reconciliation.
    return runCatching {
      billingService.issueCreditNote(invoiceId, CreditNoteRequestDto(amountInr = amount, reason = note), principal, hospitalId).id
    }.getOrNull()
  }

  private fun normalizeLocation(location: String?): String =
    location?.trim()?.uppercase()?.ifEmpty { null } ?: throw IllegalArgumentException("LOCATION_REQUIRED")

  private fun ensureLocationAccess(
    principal: SquamedPrincipal,
    location: String,
  ) {
    if (!departmentScopeService.canAccessLocation(principal.userId, location)) {
      throw AccessDeniedException("LOCATION_ACCESS_DENIED")
    }
  }

  private fun cleanLocation(value: String?): String? {
    if (value == null) return null
    val normalized = value.trim().uppercase()
    return normalized.ifEmpty { null }
  }

  private fun stockLocationOf(stock: PharmacyStock): String = cleanLocation(stock.location) ?: cleanLocation(stock.ward) ?: "MAIN"

  private fun matchesLocation(
    stock: PharmacyStock,
    code: String,
  ): Boolean =
    if (code == "MAIN") {
      (stock.location.isNullOrBlank() || stock.location.equals("MAIN", ignoreCase = true)) &&
        (stock.ward.isNullOrBlank() || stock.ward.equals("MAIN", ignoreCase = true))
    } else {
      stock.location.equals(code, ignoreCase = true) || stock.ward.equals(code, ignoreCase = true)
    }

  private fun sameDrugBatch(
    candidate: PharmacyStock,
    source: PharmacyStock,
  ): Boolean {
    val sameDrug =
      if (source.drugId != null) {
        candidate.drugId == source.drugId
      } else {
        candidate.drugName.equals(source.drugName, ignoreCase = true)
      }
    return sameDrug && candidate.batchNumber == source.batchNumber
  }

  private fun pickFefoStock(
    hospitalId: UUID,
    location: String,
    drugId: UUID?,
    drugName: String?,
    quantity: Int,
  ): PharmacyStock {
    val name = drugName?.trim()?.ifEmpty { null }
    if (drugId == null && name == null) throw IllegalArgumentException("DRUG_REQUIRED")
    val today = LocalDate.now()
    return pharmacyStockRepository
      .findAllForHospital(hospitalId)
      .filter {
        it.hospitalId == hospitalId &&
          it.isActive &&
          matchesLocation(it, location) &&
          it.quantityOnHand >= quantity &&
          (it.expiryDate == null || it.expiryDate!!.isAfter(today)) &&
          (if (drugId != null) it.drugId == drugId else it.drugName.equals(name, ignoreCase = true))
      }.minWithOrNull(compareBy({ it.expiryDate == null }, { it.expiryDate }))
      ?: throw IllegalArgumentException("INSUFFICIENT_STOCK")
  }

  // Ledger trigger enforces balance_after == pharmacy_stock.quantity_on_hand; callers must saveAndFlush first.
  private fun recordLedger(
    stock: PharmacyStock,
    movement: String,
    delta: Int,
    referenceType: String?,
    referenceId: UUID?,
    note: String?,
    actorId: UUID?,
  ) {
    stockLedgerRepository.save(
      StockLedger(
        hospitalId = stock.hospitalId,
        stockId = stock.id ?: throw IllegalStateException("STOCK_NOT_PERSISTED"),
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
}
