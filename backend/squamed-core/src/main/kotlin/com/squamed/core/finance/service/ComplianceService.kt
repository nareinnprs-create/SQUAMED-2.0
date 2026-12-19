package com.squamed.core.finance.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.billing.repository.EWayBillRepository
import com.squamed.core.finance.api.AccountingExportRequest
import com.squamed.core.finance.api.AdapterConfigRequest
import com.squamed.core.finance.api.StatutorySubmitRequest
import com.squamed.core.finance.api.TdsDepositRequest
import com.squamed.core.finance.api.TdsRecordRequest
import com.squamed.core.finance.domain.AccountingAdapterConfig
import com.squamed.core.finance.domain.AccountingExport
import com.squamed.core.finance.domain.TdsRecord
import com.squamed.core.finance.repository.AccountingAdapterConfigRepository
import com.squamed.core.finance.repository.AccountingExportRepository
import com.squamed.core.finance.repository.TdsRecordRepository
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
import java.time.LocalDate
import java.util.UUID

data class AccountingExportView(
  val id: UUID?,
  val hospitalId: UUID,
  val provider: String,
  val period: String,
  val format: String,
  val status: String,
  val recordCount: Int,
  val totalDebitInr: BigDecimal,
  val totalCreditInr: BigDecimal,
  val payload: JsonNode,
  val generatedBy: UUID?,
  val generatedAt: Instant,
  val exportedAt: Instant?,
  val submissionMode: String? = null,
  val externalReference: String? = null,
  val responsePayload: JsonNode? = null,
  val errorMessage: String? = null,
  val attemptedAt: Instant? = null,
) {
  companion object {
    fun from(entity: AccountingExport) =
      AccountingExportView(
        entity.id,
        entity.hospitalId,
        entity.provider,
        entity.period,
        entity.format,
        entity.status,
        entity.recordCount,
        entity.totalDebitInr,
        entity.totalCreditInr,
        entity.payload,
        entity.generatedBy,
        entity.generatedAt,
        entity.exportedAt,
        entity.submissionMode,
        entity.externalReference,
        entity.responsePayload,
        entity.errorMessage,
        entity.attemptedAt,
      )
  }
}

data class TdsRecordView(
  val id: UUID?,
  val hospitalId: UUID,
  val section: String,
  val deducteeName: String,
  val deducteePan: String?,
  val deducteeType: String,
  val grossAmountInr: BigDecimal,
  val ratePct: BigDecimal,
  val tdsAmountInr: BigDecimal,
  val period: String,
  val status: String,
  val challanNo: String?,
  val depositedOn: LocalDate?,
  val apInvoiceId: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(entity: TdsRecord) =
      TdsRecordView(
        entity.id,
        entity.hospitalId,
        entity.section,
        entity.deducteeName,
        entity.deducteePan,
        entity.deducteeType,
        entity.grossAmountInr,
        entity.ratePct,
        entity.tdsAmountInr,
        entity.period,
        entity.status,
        entity.challanNo,
        entity.depositedOn,
        entity.apInvoiceId,
        entity.notes,
      )
  }
}

@Service
class ComplianceService(
  private val financeService: FinanceService,
  private val accountingExportRepository: AccountingExportRepository,
  private val tdsRecordRepository: TdsRecordRepository,
  private val ewayBillRepository: EWayBillRepository,
  private val adapterConfigRepository: AccountingAdapterConfigRepository,
  private val statutorySubmissionService: StatutorySubmissionService,
  private val objectMapper: ObjectMapper,
) {
  private val periodRegex = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
  private val providers = setOf("TALLY", "ZOHO", "SAP")
  private val tdsSections =
    setOf("192", "192A", "193", "194A", "194B", "194C", "194D", "194DA", "194H", "194I", "194IA", "194IB", "194J", "194Q", "195", "206C")
  private val deducteeTypes = setOf("VENDOR", "DOCTOR", "CONTRACTOR", "LANDLORD", "OTHER")
  private val panRegex = Regex("^[A-Z]{5}[0-9]{4}[A-Z]$")

  @Transactional
  fun generateAccountingExport(
    hospitalId: UUID,
    request: AccountingExportRequest,
    actorId: UUID?,
  ): AccountingExportView {
    val provider = request.provider.trim().uppercase()
    if (provider !in providers) throw IllegalArgumentException("ACCOUNTING_PROVIDER_INVALID")
    val period = request.period.trim()
    if (!periodRegex.matches(period)) throw IllegalArgumentException("FINANCE_PERIOD_INVALID")
    val entries = financeService.journalEntries(hospitalId, period)
    var totalDebit = BigDecimal.ZERO
    var totalCredit = BigDecimal.ZERO
    for (entry in entries) {
      val lines = (entry["lines"] as? List<*>) ?: emptyList<Any?>()
      for (raw in lines) {
        val line = raw as? Map<*, *> ?: continue
        totalDebit += (line["debitInr"] as? BigDecimal) ?: BigDecimal.ZERO
        totalCredit += (line["creditInr"] as? BigDecimal) ?: BigDecimal.ZERO
      }
    }
    val payloadMap: Map<String, Any?> =
      when (provider) {
        "TALLY" -> {
          mapOf(
            "provider" to "TALLY",
            "period" to period,
            "format" to "TALLY_XML",
            "voucherCount" to entries.size,
            "tallyXml" to buildTallyXml(period, entries),
            "entries" to entries,
          )
        }

        "ZOHO" -> {
          mapOf(
            "provider" to "ZOHO",
            "period" to period,
            "format" to "ZOHO_BOOKS_JOURNALS",
            "journalCount" to entries.size,
            "journals" to entries,
          )
        }

        else -> {
          mapOf(
            "provider" to "SAP",
            "period" to period,
            "format" to "SAP_FI_DOCUMENT",
            "documentType" to "SA",
            "documentCount" to entries.size,
            "documents" to entries,
          )
        }
      }
    val format =
      request.format
        ?.trim()
        ?.uppercase()
        ?.ifBlank { null } ?: if (provider == "TALLY") "XML" else "JSON"
    val saved =
      accountingExportRepository.save(
        AccountingExport(
          hospitalId = hospitalId,
          provider = provider,
          period = period,
          format = format,
          status = "GENERATED",
          recordCount = entries.size,
          totalDebitInr = totalDebit.setScale(2, RoundingMode.HALF_UP),
          totalCreditInr = totalCredit.setScale(2, RoundingMode.HALF_UP),
          payload = objectMapper.valueToTree<JsonNode>(payloadMap),
          generatedBy = actorId,
          generatedAt = Instant.now(),
        ).also { it.createdBy = actorId },
      )
    return AccountingExportView.from(saved)
  }

  private fun buildTallyXml(
    period: String,
    entries: List<Map<String, Any?>>,
  ): String {
    val vouchers =
      entries.joinToString("\n") { entry ->
        val lines = (entry["lines"] as? List<*>) ?: emptyList<Any?>()
        val ledgerEntries =
          lines.joinToString("\n") { raw ->
            if (raw !is Map<*, *>) {
              ""
            } else {
              val account = escapeXml(raw["accountCode"]?.toString() ?: "")
              val debit = raw["debitInr"]?.toString() ?: "0"
              val credit = raw["creditInr"]?.toString() ?: "0"
              val amount = if ((raw["debitInr"] as? BigDecimal)?.signum() == 1) debit else "-$credit"
              val positive = if (amount.startsWith("-")) "Yes" else "No"
              "<LEDGERENTRIES.LIST><LEDGERNAME>$account</LEDGERNAME>" +
                "<ISDEEMEDPOSITIVE>$positive</ISDEEMEDPOSITIVE><AMOUNT>$amount</AMOUNT></LEDGERENTRIES.LIST>"
            }
          }
        val date = escapeXml(entry["entryDate"]?.toString() ?: "")
        val number = escapeXml(entry["entryNo"]?.toString() ?: "")
        val narration = escapeXml(entry["description"]?.toString() ?: "")
        "<VOUCHER VCHTYPE=\"Journal\" ACTION=\"Create\"><DATE>$date</DATE>" +
          "<VOUCHERNUMBER>$number</VOUCHERNUMBER><NARRATION>$narration</NARRATION>$ledgerEntries</VOUCHER>"
      }
    return "<ENVELOPE><HEADER><TALLYREQUEST>Import Data</TALLYREQUEST></HEADER><BODY><IMPORTDATA>" +
      "<REQUESTDESC><REPORTNAME>Vouchers</REPORTNAME><STATICVARIABLES><SVFROMDATE>$period-01</SVFROMDATE></STATICVARIABLES></REQUESTDESC>" +
      "<REQUESTDATA><TALLYMESSAGE>$vouchers</TALLYMESSAGE></REQUESTDATA></IMPORTDATA></BODY></ENVELOPE>"
  }

  private fun escapeXml(value: String): String =
    value
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
      .replace("'", "&apos;")

  @Transactional(readOnly = true)
  fun listAccountingExports(
    hospitalId: UUID,
    period: String?,
  ): List<AccountingExportView> {
    val rows =
      if (!period.isNullOrBlank()) {
        if (!periodRegex.matches(period)) throw IllegalArgumentException("FINANCE_PERIOD_INVALID")
        accountingExportRepository.findByHospitalIdAndPeriodOrderByGeneratedAtDesc(hospitalId, period)
      } else {
        accountingExportRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId)
      }
    return rows.map { AccountingExportView.from(it) }
  }

  @Transactional(readOnly = true)
  fun accountingExport(
    hospitalId: UUID,
    id: UUID,
  ): AccountingExportView =
    AccountingExportView.from(
      accountingExportRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ACCOUNTING_EXPORT_NOT_FOUND"),
    )

  @Transactional
  fun markAccountingExportExported(
    hospitalId: UUID,
    id: UUID,
    actorId: UUID?,
  ): AccountingExportView {
    val export =
      accountingExportRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ACCOUNTING_EXPORT_NOT_FOUND")
    if (export.status == "EXPORTED") return AccountingExportView.from(export)
    export.status = "EXPORTED"
    export.exportedAt = Instant.now()
    export.updatedBy = actorId
    return AccountingExportView.from(accountingExportRepository.save(export))
  }

  // -- V274 accounting adapter config + live push with sandbox fallback ------------------------

  private fun adapterConfigValue(
    provider: String,
    key: String,
  ): String? =
    System.getProperty("squamed.accounting.${provider.lowercase()}.${key.lowercase()}")?.takeIf { it.isNotBlank() }
      ?: System.getenv("SQUAMED_ACCOUNTING_${provider.uppercase()}_${key.uppercase().replace('-', '_')}")?.takeIf { it.isNotBlank() }

  @Transactional(readOnly = true)
  fun adapterStatus(hospitalId: UUID): List<Map<String, Any?>> {
    val configs = adapterConfigRepository.findByHospitalIdOrderByProviderAsc(hospitalId).associateBy { it.provider }
    val exports = accountingExportRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId)
    return providers.sorted().map { provider ->
      val config = configs[provider]
      val envUrl = adapterConfigValue(provider, "url")
      val url = envUrl ?: config?.endpointUrl
      val configured = !url.isNullOrBlank()
      val mode = if (envUrl != null || config?.mode == "LIVE") "LIVE" else "SANDBOX"
      val lastExport = exports.firstOrNull { it.provider == provider }
      mapOf(
        "provider" to provider,
        "mode" to mode,
        "configured" to configured,
        "urlConfigured" to !url.isNullOrBlank(),
        "endpointUrl" to url,
        "envOverride" to (envUrl != null),
        "tokenConfigured" to !adapterConfigValue(provider, "token").isNullOrBlank(),
        "clientId" to (config?.clientId ?: adapterConfigValue(provider, "client-id")),
        "companyCode" to (config?.companyCode ?: adapterConfigValue(provider, "company-code")),
        "enabled" to (config?.enabled ?: true),
        "notes" to config?.notes,
        "lastExportStatus" to lastExport?.status,
        "lastExportAt" to lastExport?.generatedAt,
        "sandboxFallback" to true,
      )
    }
  }

  @Transactional
  fun upsertAdapter(
    hospitalId: UUID,
    request: AdapterConfigRequest,
    actorId: UUID?,
  ): Map<String, Any?> {
    val provider = request.provider.trim().uppercase()
    if (provider !in providers) throw IllegalArgumentException("ACCOUNTING_PROVIDER_INVALID")
    val mode = request.mode.trim().uppercase()
    if (mode !in setOf("SANDBOX", "LIVE")) throw IllegalArgumentException("ACCOUNTING_ADAPTER_MODE_INVALID")
    val endpoint = request.endpointUrl?.trim()?.ifBlank { null }
    if (endpoint != null && !endpoint.startsWith("http://") && !endpoint.startsWith("https://")) {
      throw IllegalArgumentException("ACCOUNTING_ADAPTER_URL_INVALID")
    }
    val existing = adapterConfigRepository.findByHospitalIdAndProvider(hospitalId, provider)
    val row =
      existing ?: AccountingAdapterConfig(hospitalId = hospitalId, provider = provider).also { it.createdBy = actorId }
    row.mode = mode
    row.endpointUrl = endpoint
    row.clientId =
      request.clientId
        ?.trim()
        ?.ifBlank { null }
        ?.take(200)
    row.companyCode =
      request.companyCode
        ?.trim()
        ?.ifBlank { null }
        ?.take(80)
    row.enabled = request.enabled
    row.notes =
      request.notes
        ?.trim()
        ?.ifBlank { null }
        ?.take(400)
    row.updatedBy = actorId
    adapterConfigRepository.save(row)
    return adapterStatus(hospitalId).first { it["provider"] == provider }
  }

  private fun fieldText(
    node: JsonNode?,
    vararg fields: String,
  ): String? {
    if (node == null) return null
    for (field in fields) {
      val direct = node.get(field)
      if (direct != null && !direct.isNull) return direct.asText()
    }
    node.fields().forEach { (_, value) ->
      if (value.isObject) {
        val nested = fieldText(value, *fields)
        if (nested != null) return nested
      }
    }
    return null
  }

  @Transactional
  fun pushAccountingExport(
    hospitalId: UUID,
    exportId: UUID,
    mode: String?,
    actorId: UUID?,
  ): AccountingExportView {
    val export =
      accountingExportRepository.findByIdAndHospitalId(exportId, hospitalId)
        ?: throw IllegalArgumentException("ACCOUNTING_EXPORT_NOT_FOUND")
    if (export.status == "EXPORTED") return AccountingExportView.from(export)
    val provider = export.provider.uppercase()
    val config = adapterConfigRepository.findByHospitalIdAndProvider(hospitalId, provider)
    val envUrl = adapterConfigValue(provider, "url")
    val url = envUrl ?: config?.endpointUrl
    val requested = mode?.trim()?.uppercase()?.ifBlank { null }
    if (requested != null && requested !in setOf("LIVE", "SANDBOX", "STUB")) {
      throw IllegalArgumentException("ACCOUNTING_ADAPTER_MODE_INVALID")
    }
    val wantsLive = requested == "LIVE" || (requested == null && (config?.mode == "LIVE" || envUrl != null))
    val useLive = wantsLive && !url.isNullOrBlank() && (config?.enabled != false)
    val now = Instant.now()
    export.attemptedAt = now
    if (useLive) {
      val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
      try {
        val tallyXml = export.payload.get("tallyXml")?.asText()
        val sendXml = provider == "TALLY" && !tallyXml.isNullOrBlank()
        val body = if (sendXml) tallyXml!! else objectMapper.writeValueAsString(export.payload)
        val builder =
          HttpRequest
            .newBuilder()
            .uri(URI.create(url!!))
            .timeout(Duration.ofSeconds(20))
            .header("Content-Type", if (sendXml) "application/xml" else "application/json")
            .header("Accept", "application/json, text/plain, */*")
            .POST(HttpRequest.BodyPublishers.ofString(body))
        val token = adapterConfigValue(provider, "token")
        if (!token.isNullOrBlank()) builder.header("Authorization", "Bearer $token")
        val clientId = config?.clientId ?: adapterConfigValue(provider, "client-id")
        if (!clientId.isNullOrBlank()) builder.header("X-Client-Id", clientId)
        val response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString())
        val responseJson =
          runCatching { objectMapper.readTree(response.body()) }.getOrNull()
            ?: objectMapper.valueToTree<JsonNode>(mapOf("raw" to response.body().take(2000)))
        val ok = response.statusCode() in 200..299
        export.submissionMode = "LIVE"
        export.externalReference =
          (fieldText(responseJson, "reference", "externalReference", "id", "ackNo") ?: "HTTP-${response.statusCode()}").take(120)
        export.responsePayload = responseJson
        export.errorMessage = if (ok) null else "HTTP ${response.statusCode()}: ${response.body().take(300)}".take(400)
        export.status = if (ok) "EXPORTED" else "FAILED"
        export.exportedAt = if (ok) now else export.exportedAt
      } catch (e: Exception) {
        export.submissionMode = "LIVE"
        export.status = "FAILED"
        export.errorMessage = "Accounting push failed: ${e.message ?: e.javaClass.simpleName}".take(400)
      }
    } else {
      val digest =
        MessageDigest
          .getInstance("SHA-256")
          .digest("$provider|${export.period}|${export.id}|$now".toByteArray())
          .joinToString("") { "%02x".format(it.toInt() and 0xff) }
          .uppercase()
      val ref = "SBX-$provider-${digest.take(10)}"
      val message =
        if (wantsLive) {
          "Live $provider endpoint is not configured or disabled; recorded sandbox export."
        } else {
          "Sandbox export acknowledgement; no live accounting system was called."
        }
      export.submissionMode = "SANDBOX"
      export.externalReference = ref
      export.responsePayload = objectMapper.valueToTree<JsonNode>(mapOf("status" to "SANDBOX_EXPORTED", "reference" to ref, "message" to message))
      export.errorMessage = null
      export.status = "SANDBOX_EXPORTED"
      export.exportedAt = now
    }
    export.updatedBy = actorId
    return AccountingExportView.from(accountingExportRepository.save(export))
  }

  @Transactional
  fun submitGstPortal(
    hospitalId: UUID,
    period: String,
    mode: String?,
    actorId: UUID?,
  ): StatutorySubmissionView {
    if (!periodRegex.matches(period.trim())) throw IllegalArgumentException("FINANCE_PERIOD_INVALID")
    val resolved = period.trim()
    val summary = financeService.gstSummary(hospitalId, resolved)
    return statutorySubmissionService.submit(
      hospitalId,
      StatutorySubmitRequest(
        submissionType = "GST",
        referenceType = "GST_RETURN",
        period = resolved,
        mode = mode,
        payload = mapOf("period" to resolved, "gstSummary" to summary),
      ),
      actorId,
    )
  }

  @Transactional
  fun submitTdsPortal(
    hospitalId: UUID,
    period: String,
    mode: String?,
    actorId: UUID?,
  ): StatutorySubmissionView {
    if (!periodRegex.matches(period.trim())) throw IllegalArgumentException("FINANCE_PERIOD_INVALID")
    val resolved = period.trim()
    val rows = tdsRecordRepository.findByHospitalIdAndPeriodOrderByCreatedAtDesc(hospitalId, resolved)
    val totalGross = rows.fold(BigDecimal.ZERO) { acc, row -> acc + row.grossAmountInr }.setScale(2, RoundingMode.HALF_UP)
    val totalTds = rows.fold(BigDecimal.ZERO) { acc, row -> acc + row.tdsAmountInr }.setScale(2, RoundingMode.HALF_UP)
    return statutorySubmissionService.submit(
      hospitalId,
      StatutorySubmitRequest(
        submissionType = "TDS",
        referenceType = "TDS_RETURN",
        period = resolved,
        mode = mode,
        payload =
          mapOf(
            "period" to resolved,
            "recordCount" to rows.size,
            "totalGrossInr" to totalGross,
            "totalTdsInr" to totalTds,
            "sections" to rows.map { it.section }.distinct(),
            "records" to
              rows.map {
                mapOf(
                  "id" to it.id,
                  "section" to it.section,
                  "deducteeName" to it.deducteeName,
                  "deducteePan" to it.deducteePan,
                  "grossAmountInr" to it.grossAmountInr,
                  "tdsAmountInr" to it.tdsAmountInr,
                  "status" to it.status,
                )
              },
          ),
      ),
      actorId,
    )
  }

  @Transactional
  fun createTdsRecord(
    hospitalId: UUID,
    request: TdsRecordRequest,
    actorId: UUID?,
  ): TdsRecordView {
    val section = request.section.trim().uppercase()
    if (section !in tdsSections) throw IllegalArgumentException("TDS_SECTION_INVALID")
    if (request.deducteeName.isBlank()) throw IllegalArgumentException("TDS_DEDUCTEE_REQUIRED")
    val period = request.period.trim()
    if (!periodRegex.matches(period)) throw IllegalArgumentException("TDS_PERIOD_INVALID")
    if (request.grossAmountInr.signum() <= 0) throw IllegalArgumentException("TDS_GROSS_INVALID")
    if (request.ratePct.signum() < 0 || request.ratePct > BigDecimal("100")) throw IllegalArgumentException("TDS_RATE_INVALID")
    val deducteeType = (request.deducteeType ?: "VENDOR").trim().uppercase()
    if (deducteeType !in deducteeTypes) throw IllegalArgumentException("TDS_DEDUCTEE_TYPE_INVALID")
    val pan =
      request.deducteePan
        ?.trim()
        ?.uppercase()
        ?.ifBlank { null }
    if (pan != null && !panRegex.matches(pan)) throw IllegalArgumentException("TDS_PAN_INVALID")
    val gross = request.grossAmountInr.setScale(2, RoundingMode.HALF_UP)
    val rate = request.ratePct.setScale(2, RoundingMode.HALF_UP)
    val tds =
      (request.tdsAmountInr ?: gross.multiply(rate).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP))
        .setScale(2, RoundingMode.HALF_UP)
    if (tds.signum() < 0 || tds > gross) throw IllegalArgumentException("TDS_AMOUNT_INVALID")
    val saved =
      tdsRecordRepository.save(
        TdsRecord(
          hospitalId = hospitalId,
          section = section,
          deducteeName = request.deducteeName.trim(),
          deducteePan = pan,
          deducteeType = deducteeType,
          grossAmountInr = gross,
          ratePct = rate,
          tdsAmountInr = tds,
          period = period,
          apInvoiceId = request.apInvoiceId,
          notes =
            request.notes
              ?.trim()
              ?.ifBlank { null }
              ?.take(400),
        ).also { it.createdBy = actorId },
      )
    return TdsRecordView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listTdsRecords(
    hospitalId: UUID,
    period: String?,
  ): List<TdsRecordView> {
    val rows =
      if (!period.isNullOrBlank()) {
        if (!periodRegex.matches(period)) throw IllegalArgumentException("FINANCE_PERIOD_INVALID")
        tdsRecordRepository.findByHospitalIdAndPeriodOrderByCreatedAtDesc(hospitalId, period)
      } else {
        tdsRecordRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      }
    return rows.map { TdsRecordView.from(it) }
  }

  @Transactional
  fun depositTds(
    hospitalId: UUID,
    id: UUID,
    request: TdsDepositRequest,
    actorId: UUID?,
  ): TdsRecordView {
    val record =
      tdsRecordRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TDS_RECORD_NOT_FOUND")
    if (record.status == "DEPOSITED") throw IllegalStateException("TDS_ALREADY_DEPOSITED")
    val challan = request.challanNo.trim()
    if (challan.isEmpty()) throw IllegalArgumentException("TDS_CHALLAN_REQUIRED")
    record.status = "DEPOSITED"
    record.challanNo = challan.take(60)
    record.depositedOn = request.depositedOn ?: LocalDate.now()
    record.updatedBy = actorId
    return TdsRecordView.from(tdsRecordRepository.save(record))
  }

  @Transactional(readOnly = true)
  fun complianceSummary(
    hospitalId: UUID,
    period: String,
  ): Map<String, Any?> {
    if (!periodRegex.matches(period)) throw IllegalArgumentException("FINANCE_PERIOD_INVALID")
    val gst = financeService.gstSummary(hospitalId, period)
    val tdsRows = tdsRecordRepository.findByHospitalIdAndPeriodOrderByCreatedAtDesc(hospitalId, period)
    val tdsGross = tdsRows.fold(BigDecimal.ZERO) { acc, row -> acc + row.grossAmountInr }
    val tdsTotal = tdsRows.fold(BigDecimal.ZERO) { acc, row -> acc + row.tdsAmountInr }
    val tdsDeposited = tdsRows.filter { it.status == "DEPOSITED" }.fold(BigDecimal.ZERO) { acc, row -> acc + row.tdsAmountInr }
    val ewayBills =
      ewayBillRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId).filter {
        it.documentDate.toString().startsWith(period)
      }
    val exports = accountingExportRepository.findByHospitalIdAndPeriodOrderByGeneratedAtDesc(hospitalId, period)
    return mapOf(
      "period" to period,
      "gst" to gst,
      "tds" to
        mapOf(
          "records" to tdsRows.size,
          "grossAmountInr" to tdsGross.setScale(2, RoundingMode.HALF_UP),
          "tdsAmountInr" to tdsTotal.setScale(2, RoundingMode.HALF_UP),
          "depositedAmountInr" to tdsDeposited.setScale(2, RoundingMode.HALF_UP),
        ),
      "ewayBills" to mapOf("count" to ewayBills.size, "generated" to ewayBills.count { it.status == "GENERATED" }),
      "accountingExports" to mapOf("count" to exports.size, "providers" to exports.map { it.provider }.distinct()),
      "statutorySubmissions" to
        statutorySubmissionService
          .list(hospitalId, null, null)
          .groupBy { it.submissionType }
          .mapValues { (_, rows) -> mapOf("count" to rows.size, "lastStatus" to rows.firstOrNull()?.status) },
      "portalStatus" to statutorySubmissionService.portalStatus(),
    )
  }
}
