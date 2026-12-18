package com.squamed.core.billing.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.billing.api.EInvoiceSubmissionView
import com.squamed.core.billing.domain.EInvoiceSubmission
import com.squamed.core.billing.repository.EInvoiceSubmissionRepository
import com.squamed.core.billing.repository.HospitalTaxProfileRepository
import com.squamed.core.billing.repository.InvoiceLineRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.TaxLineRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * India e-invoicing: build the IRP schema payload from the invoice/tax lines and log a sandbox
 * submission. The real IRP client (GSP credentials, signing) is external; `mode = sandbox` returns
 * a deterministic stub acknowledgement and records it so the desk can verify what would be sent.
 */
@Service
class EInvoiceService(
  private val invoiceRepository: InvoiceRepository,
  private val invoiceLineRepository: InvoiceLineRepository,
  private val taxLineRepository: TaxLineRepository,
  private val taxProfileRepository: HospitalTaxProfileRepository,
  private val hospitalRepository: HospitalRepository,
  private val patientRepository: PatientRecordRepository,
  private val submissionRepository: EInvoiceSubmissionRepository,
  private val objectMapper: ObjectMapper,
) {
  @Transactional(readOnly = true)
  fun generate(
    hospitalId: UUID,
    invoiceId: UUID,
  ): Map<String, Any?> {
    val invoice =
      invoiceRepository.findById(invoiceId).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
    require(invoice.hospitalId == hospitalId) { "INVOICE_NOT_FOUND" }
    val profile = taxProfileRepository.findByHospitalId(hospitalId)
    val hospital = hospitalRepository.findById(hospitalId).orElse(null)
    val patient = patientRepository.findById(invoice.patientId).orElse(null)
    val lines = invoiceLineRepository.findByInvoiceId(invoiceId)
    val taxLines = taxLineRepository.findByInvoiceId(invoiceId)
    val rateByHsn = taxLines.associate { (it.hsnCode ?: "") to it.ratePct }
    val items =
      lines.mapIndexed { index, line ->
        val hsn = line.hsnCode ?: "9993"
        val rate = rateByHsn[hsn] ?: BigDecimal.ZERO
        val taxable = line.totalInr.setScale(2, RoundingMode.HALF_UP)
        val tax = taxable.multiply(rate).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
        mapOf(
          "SlNo" to (index + 1).toString(),
          "PrdDesc" to line.description,
          "IsServc" to if (hsn.startsWith("99")) "Y" else "N",
          "HsnCd" to hsn,
          "Qty" to line.quantity,
          "UnitPrice" to line.unitPriceInr,
          "TotAmt" to taxable,
          "GstRt" to rate,
          "AssAmt" to taxable,
          "CgstAmt" to if (tax.signum() > 0) tax.divide(BigDecimal("2"), 2, RoundingMode.HALF_UP) else BigDecimal.ZERO,
          "SgstAmt" to if (tax.signum() > 0) tax.divide(BigDecimal("2"), 2, RoundingMode.HALF_UP) else BigDecimal.ZERO,
          "IgstAmt" to BigDecimal.ZERO,
          "TotItemVal" to taxable.add(tax),
        )
      }
    val taxableTotal = invoice.subtotalInr.subtract(invoice.discountInr).setScale(2, RoundingMode.HALF_UP)
    val taxTotal = invoice.taxInr.setScale(2, RoundingMode.HALF_UP)
    val cgst = taxTotal.divide(BigDecimal("2"), 2, RoundingMode.HALF_UP)
    val sgst = taxTotal.subtract(cgst)
    val issued = invoice.issuedAt.atZone(ZoneOffset.UTC)
    return mapOf(
      "Version" to "1.1",
      "TranDtls" to mapOf("TaxSch" to "GST", "SupTyp" to "B2C", "RegRev" to "N", "IgstOnIntra" to "N"),
      "DocDtls" to
        mapOf(
          "Typ" to "INV",
          "No" to invoice.invoiceNumber,
          "Dt" to issued.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
        ),
      "SellerDtls" to
        mapOf(
          "Gstin" to (profile?.gstin ?: ""),
          "LglNm" to (hospital?.legalName ?: hospital?.name ?: "Hospital"),
          "Addr1" to (hospital?.addressLine1 ?: hospital?.city ?: ""),
          "Loc" to (hospital?.city ?: ""),
          "Pin" to (hospital?.postalCode ?: ""),
          "Stcd" to (profile?.stateCode ?: ""),
        ),
      "BuyerDtls" to
        mapOf(
          "Nm" to (patient?.let { listOfNotNull(it.firstName, it.lastName).joinToString(" ") } ?: "Patient"),
          "Pos" to (profile?.stateCode ?: ""),
          "Addr1" to (patient?.addressLine1 ?: patient?.city ?: ""),
          "Loc" to (patient?.city ?: ""),
          "Pin" to (patient?.postalCode ?: ""),
        ),
      "ItemList" to items,
      "ValDtls" to
        mapOf(
          "AssVal" to taxableTotal,
          "CgstVal" to cgst,
          "SgstVal" to sgst,
          "IgstVal" to BigDecimal.ZERO,
          "TotInvVal" to invoice.totalInr.setScale(2, RoundingMode.HALF_UP),
        ),
    )
  }

  @Transactional
  fun send(
    hospitalId: UUID,
    invoiceId: UUID,
    mode: String?,
    actorId: UUID?,
  ): EInvoiceSubmissionView {
    val resolvedMode = (mode?.trim()?.lowercase() ?: "sandbox").ifBlank { "sandbox" }
    require(resolvedMode == "sandbox" || resolvedMode == "stub") { "E_INVOICE_MODE_UNSUPPORTED" }
    val invoice =
      invoiceRepository.findById(invoiceId).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
    require(invoice.hospitalId == hospitalId) { "INVOICE_NOT_FOUND" }
    val payload = generate(hospitalId, invoiceId)
    val requestJson = objectMapper.valueToTree<JsonNode>(payload)
    val profile = taxProfileRepository.findByHospitalId(hospitalId)
    val now = Instant.now()
    val digest =
      MessageDigest
        .getInstance("SHA-256")
        .digest("${invoice.invoiceNumber}|${profile?.gstin ?: ""}|$now".toByteArray())
        .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        .uppercase()
    val irn = digest + digest.take(32)
    val ackNo = "SANDBOX-" + digest.take(12)
    val responseJson =
      objectMapper.valueToTree<JsonNode>(
        mapOf(
          "status" to "SANDBOX_ACKNOWLEDGED",
          "irn" to irn,
          "ackNo" to ackNo,
          "ackDt" to now.toString(),
          "message" to "Sandbox stub acknowledgement; no live IRP submission was made.",
        ),
      )
    val saved =
      submissionRepository.save(
        EInvoiceSubmission(
          hospitalId = hospitalId,
          invoiceId = invoiceId,
          mode = "sandbox",
          status = "SANDBOX_ACKNOWLEDGED",
          irn = irn,
          ackNo = ackNo,
          requestPayload = requestJson,
          responsePayload = responseJson,
          submittedAt = now,
        ).also { it.createdBy = actorId },
      )
    return EInvoiceSubmissionView.from(saved)
  }

  @Transactional(readOnly = true)
  fun submissions(
    hospitalId: UUID,
    invoiceId: UUID,
  ): List<EInvoiceSubmissionView> {
    val invoice =
      invoiceRepository.findById(invoiceId).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
    require(invoice.hospitalId == hospitalId) { "INVOICE_NOT_FOUND" }
    return submissionRepository.findByInvoiceIdOrderBySubmittedAtDesc(invoiceId).map { EInvoiceSubmissionView.from(it) }
  }
}
