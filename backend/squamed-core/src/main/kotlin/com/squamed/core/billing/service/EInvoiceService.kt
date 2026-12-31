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
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Base64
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
        val halfTax = if (tax.signum() > 0) tax.divide(BigDecimal("2"), 2, RoundingMode.HALF_UP) else BigDecimal.ZERO
        mapOf(
          "SlNo" to (index + 1).toString(),
          "PrdDesc" to line.description,
          "IsServc" to if (hsn.startsWith("99")) "Y" else "N",
          "HsnCd" to hsn,
          "Qty" to line.quantity,
          "Unit" to if (hsn.startsWith("99")) "OTH" else "NOS",
          "UnitPrice" to line.unitPriceInr.setScale(2, RoundingMode.HALF_UP),
          "TotAmt" to taxable,
          "Discount" to BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
          "PreAssAmt" to taxable,
          "GstRt" to rate,
          "AssAmt" to taxable,
          "CgstAmt" to halfTax,
          "SgstAmt" to halfTax,
          "IgstAmt" to BigDecimal.ZERO,
          "CesAmt" to BigDecimal.ZERO,
          "TotItemVal" to taxable.add(tax),
        )
      }
    val taxableTotal = invoice.subtotalInr.subtract(invoice.discountInr).setScale(2, RoundingMode.HALF_UP)
    val taxTotal = invoice.taxInr.setScale(2, RoundingMode.HALF_UP)
    val cgst = taxTotal.divide(BigDecimal("2"), 2, RoundingMode.HALF_UP)
    val sgst = taxTotal.subtract(cgst)
    val issued = invoice.issuedAt.atZone(ZoneOffset.UTC)
    val sellerLegalName = hospital?.legalName ?: hospital?.name ?: "Hospital"
    val buyerName = patient?.let { listOfNotNull(it.firstName, it.lastName).joinToString(" ").trim() } ?: "Patient"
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
          "LglNm" to sellerLegalName,
          "TrdNm" to (hospital?.name ?: sellerLegalName),
          "Addr1" to (hospital?.addressLine1 ?: hospital?.city ?: ""),
          "Addr2" to (hospital?.addressLine2 ?: ""),
          "Loc" to (hospital?.city ?: ""),
          "Pin" to (hospital?.postalCode ?: ""),
          "Stcd" to (profile?.stateCode ?: ""),
          "Phno" to (hospital?.phone ?: ""),
          "Em" to (hospital?.email ?: ""),
        ),
      "BuyerDtls" to
        mapOf(
          "Gstin" to "URP",
          "LglNm" to buyerName,
          "Pos" to (profile?.stateCode ?: ""),
          "Addr1" to (patient?.addressLine1 ?: patient?.city ?: ""),
          "Addr2" to (patient?.addressLine2 ?: ""),
          "Loc" to (patient?.city ?: ""),
          "Pin" to (patient?.postalCode ?: ""),
          "Stcd" to (profile?.stateCode ?: ""),
        ),
      "ItemList" to items,
      "ValDtls" to
        mapOf(
          "AssVal" to taxableTotal,
          "CgstVal" to cgst,
          "SgstVal" to sgst,
          "IgstVal" to BigDecimal.ZERO,
          "CesVal" to BigDecimal.ZERO,
          "Discount" to invoice.discountInr.setScale(2, RoundingMode.HALF_UP),
          "RndOffAmt" to BigDecimal.ZERO,
          "TotInvVal" to invoice.totalInr.setScale(2, RoundingMode.HALF_UP),
          "TotInvValFc" to invoice.totalInr.setScale(2, RoundingMode.HALF_UP),
        ),
    )
  }

  /**
   * Signing hook: a live GSP/IRP integration replaces this placeholder with the IRP-signed payload
   * (JWS/QR signature). Sandbox mode keeps a deterministic unsigned marker so the request stays auditable.
   */
  fun signPayload(payload: Map<String, Any?>): Map<String, Any?> {
    val canonical = objectMapper.writeValueAsString(payload)
    val digest =
      MessageDigest
        .getInstance("SHA-256")
        .digest(canonical.toByteArray())
        .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        .uppercase()
    return payload + ("Signature" to "SANDBOX-UNSIGNED-$digest")
  }

  fun irpStatus(): Map<String, Any?> =
    mapOf(
      "configured" to !irpConfig("url").isNullOrBlank(),
      "urlConfigured" to !irpConfig("url").isNullOrBlank(),
      "usernameConfigured" to !irpConfig("username").isNullOrBlank(),
      "clientIdConfigured" to !irpConfig("client-id").isNullOrBlank(),
      "modes" to listOf("sandbox", "irp"),
      "note" to "Set SQUAMED_IRP_URL (and SQUAMED_IRP_USERNAME/SQUAMED_IRP_PASSWORD or client credentials) to submit live.",
    )

  private fun irpConfig(key: String): String? =
    System.getProperty("squamed.irp.$key")?.takeIf { it.isNotBlank() }
      ?: System.getenv("SQUAMED_IRP_${key.uppercase().replace('-', '_')}")?.takeIf { it.isNotBlank() }

  @Transactional
  fun send(
    hospitalId: UUID,
    invoiceId: UUID,
    mode: String?,
    actorId: UUID?,
  ): EInvoiceSubmissionView {
    val resolvedMode = (mode?.trim()?.lowercase() ?: "sandbox").ifBlank { "sandbox" }
    require(resolvedMode == "sandbox" || resolvedMode == "stub" || resolvedMode == "irp") { "E_INVOICE_MODE_UNSUPPORTED" }
    val invoice =
      invoiceRepository.findById(invoiceId).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
    require(invoice.hospitalId == hospitalId) { "INVOICE_NOT_FOUND" }
    val payload = generate(hospitalId, invoiceId)
    val requestJson = objectMapper.valueToTree<JsonNode>(signPayload(payload))
    val profile = taxProfileRepository.findByHospitalId(hospitalId)
    val now = Instant.now()
    if (resolvedMode == "irp") {
      return sendToIrp(hospitalId, invoiceId, invoice.invoiceNumber, requestJson, now, actorId)
    }
    val digest =
      MessageDigest
        .getInstance("SHA-256")
        .digest("${invoice.invoiceNumber}|${profile?.gstin ?: ""}|$now".toByteArray())
        .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        .uppercase()
    val irn = digest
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

  private fun sendToIrp(
    hospitalId: UUID,
    invoiceId: UUID,
    invoiceNumber: String,
    requestJson: JsonNode,
    now: Instant,
    actorId: UUID?,
  ): EInvoiceSubmissionView {
    val url = irpConfig("url") ?: throw IllegalArgumentException("IRP_NOT_CONFIGURED")
    val username = irpConfig("username")
    val password = irpConfig("password")
    val clientId = irpConfig("client-id")
    val clientSecret = irpConfig("client-secret")
    val body = objectMapper.writeValueAsString(requestJson)
    val builder =
      HttpRequest
        .newBuilder()
        .uri(URI.create(url))
        .timeout(Duration.ofSeconds(20))
        .header("Content-Type", "application/json")
        .header("Accept", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(body))
    if (username != null && password != null) {
      val token = Base64.getEncoder().encodeToString("$username:$password".toByteArray())
      builder.header("Authorization", "Basic $token")
    }
    if (clientId != null) builder.header("client_id", clientId)
    if (clientSecret != null) builder.header("client_secret", clientSecret)
    val request = builder.build()
    val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
    return try {
      val response = client.send(request, HttpResponse.BodyHandlers.ofString())
      val responseJson = parseJsonOrNull(response.body())
      val ok = response.statusCode() in 200..299
      val irn = fieldText(responseJson, "irn") ?: fieldText(responseJson, "Irn")
      val ackNo = fieldText(responseJson, "ackNo") ?: fieldText(responseJson, "AckNo")
      val status =
        when {
          !ok -> "FAILED"
          !irn.isNullOrBlank() -> "ACKNOWLEDGED"
          else -> "SUBMITTED"
        }
      val errorMessage =
        if (ok) {
          null
        } else {
          ("HTTP ${response.statusCode()}: ${response.body().take(300)}").take(400)
        }
      val saved =
        submissionRepository.save(
          EInvoiceSubmission(
            hospitalId = hospitalId,
            invoiceId = invoiceId,
            mode = "irp",
            status = status,
            irn = irn,
            ackNo = ackNo,
            requestPayload = requestJson,
            responsePayload = responseJson,
            errorMessage = errorMessage,
            submittedAt = now,
          ).also { it.createdBy = actorId },
        )
      EInvoiceSubmissionView.from(saved)
    } catch (e: Exception) {
      val failed =
        submissionRepository.save(
          EInvoiceSubmission(
            hospitalId = hospitalId,
            invoiceId = invoiceId,
            mode = "irp",
            status = "FAILED",
            requestPayload = requestJson,
            errorMessage = "IRP submission failed for $invoiceNumber: ${e.message ?: e.javaClass.simpleName}".take(400),
            submittedAt = now,
          ).also { it.createdBy = actorId },
        )
      EInvoiceSubmissionView.from(failed)
    }
  }

  private fun parseJsonOrNull(body: String): JsonNode? = runCatching { objectMapper.readTree(body) }.getOrNull()?.takeUnless { it.isNull || it.isMissingNode }

  private fun fieldText(
    node: JsonNode?,
    field: String,
  ): String? {
    if (node == null) return null
    val direct = node.get(field)
    if (direct != null && !direct.isNull) return direct.asText()
    node.fields().forEach { (_, value) ->
      if (value.isObject) {
        val nested = fieldText(value, field)
        if (nested != null) return nested
      }
    }
    return null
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
