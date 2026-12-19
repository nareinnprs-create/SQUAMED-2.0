package com.squamed.core.pharmacy.service

import com.squamed.core.billing.domain.Charge
import com.squamed.core.billing.domain.InvoiceLine
import com.squamed.core.billing.domain.TaxLine
import com.squamed.core.billing.repository.ChargeRepository
import com.squamed.core.billing.repository.InvoiceLineRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.TaxLineRepository
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

data class BillingChargeResult(
  val chargeId: UUID,
  val invoiceId: UUID?,
)

/** Posts pharmacy/OT supply charges into the billing ledger and attaches them to an open invoice when one exists. */
@Service
class BillingLinkService(
  private val chargeRepository: ChargeRepository,
  private val invoiceRepository: InvoiceRepository,
  private val invoiceLineRepository: InvoiceLineRepository,
  private val taxLineRepository: TaxLineRepository,
) {
  private fun taxRate(taxCategory: String): BigDecimal =
    when (taxCategory) {
      "GOODS_GST_5" -> BigDecimal("5")
      "GOODS_GST_12" -> BigDecimal("12")
      else -> BigDecimal.ZERO
    }

  private fun defaultHsn(taxCategory: String): String =
    when (taxCategory) {
      "GOODS_GST_12" -> "9018"
      "GOODS_GST_5" -> "3004"
      else -> "9993"
    }

  fun postCharge(
    hospitalId: UUID,
    patientId: UUID,
    visitId: UUID? = null,
    encounterId: UUID? = null,
    chargeCode: String? = null,
    chargeName: String,
    category: String,
    quantity: Int,
    unitPrice: BigDecimal,
    taxCategory: String,
    hsnCode: String?,
    referenceType: String,
    referenceId: UUID,
    actorId: UUID?,
    sourceEventId: UUID? = null,
  ): BillingChargeResult {
    val eventId = sourceEventId ?: referenceId
    val existing = chargeRepository.findBySourceEventId(eventId)
    if (existing != null) {
      return BillingChargeResult(existing.id ?: throw IllegalStateException("CHARGE_ID_MISSING"), null)
    }
    val safeQty = quantity.coerceAtLeast(1)
    val taxable = unitPrice.setScale(2, RoundingMode.HALF_UP)
    val charge =
      chargeRepository.save(
        Charge(
          hospitalId = hospitalId,
          patientId = patientId,
          visitId = visitId,
          encounterId = encounterId,
          chargeCode = chargeCode,
          chargeName = chargeName,
          category = category,
          quantity = safeQty,
          unitPriceInr = taxable,
          totalInr = taxable.multiply(BigDecimal.valueOf(safeQty.toLong())).setScale(2, RoundingMode.HALF_UP),
          status = "posted",
          postedBy = actorId,
          postedAt = Instant.now(),
          referenceType = referenceType,
          referenceId = referenceId,
          sourceEventId = eventId,
          entryMode = "MANUAL",
          entryReason = "Auto-posted from $referenceType",
          taxCategory = taxCategory,
          hsnCode = hsnCode?.trim()?.ifBlank { null } ?: defaultHsn(taxCategory),
        ),
      )
    val chargeId = charge.id ?: throw IllegalStateException("CHARGE_ID_MISSING")
    val invoice =
      invoiceRepository
        .findByPatientId(hospitalId, patientId)
        .filter { it.status == "unpaid" || it.status == "partial" }
        .maxByOrNull { it.issuedAt }
    if (invoice == null) {
      return BillingChargeResult(chargeId, null)
    }
    val invoiceId = invoice.id ?: return BillingChargeResult(chargeId, null)
    val rate = taxRate(taxCategory)
    val lineTaxable = charge.totalInr
    val tax = lineTaxable.multiply(rate).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
    invoiceLineRepository.save(
      InvoiceLine(
        invoiceId = invoiceId,
        chargeId = chargeId,
        description = charge.chargeName,
        quantity = safeQty,
        unitPriceInr = taxable,
        totalInr = lineTaxable,
        basePriceInr = taxable,
        hsnCode = charge.hsnCode,
      ),
    )
    taxLineRepository.save(
      TaxLine(
        invoiceId = invoiceId,
        hsnCode = charge.hsnCode,
        taxCategory = taxCategory,
        taxableInr = lineTaxable,
        ratePct = rate,
        taxInr = tax,
        isExempt = rate.compareTo(BigDecimal.ZERO) == 0,
      ),
    )
    invoice.subtotalInr = invoice.subtotalInr.add(lineTaxable)
    invoice.taxInr = invoice.taxInr.add(tax)
    val gross = lineTaxable.add(tax)
    invoice.totalInr = invoice.totalInr.add(gross)
    invoice.amountDueInr = invoice.amountDueInr.add(gross)
    invoiceRepository.save(invoice)
    charge.status = "invoiced"
    chargeRepository.save(charge)
    return BillingChargeResult(chargeId, invoiceId)
  }
}
