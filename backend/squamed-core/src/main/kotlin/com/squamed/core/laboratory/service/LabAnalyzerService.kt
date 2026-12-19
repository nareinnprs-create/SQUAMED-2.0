package com.squamed.core.laboratory.service

import com.squamed.core.interop.analyzer.AstmFrames
import com.squamed.core.interop.hl7.Hl7Message
import com.squamed.core.interop.hl7.Hl7Messages
import com.squamed.core.laboratory.api.AnalyzerCheckView
import com.squamed.core.laboratory.api.CreateLabOrderDto
import com.squamed.core.laboratory.api.LabTestInput
import com.squamed.core.laboratory.api.LabTestResultInput
import com.squamed.core.laboratory.domain.AnalyzerCheckLog
import com.squamed.core.laboratory.repository.AnalyzerCheckLogRepository
import com.squamed.core.laboratory.repository.LabOrderRepository
import com.squamed.core.laboratory.repository.LabTestRequestRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant
import java.util.UUID

/** HL7 v2 / ASTM analyzer connector: inbound ORM/ORU/order-result messages, validation and outbound dispatch. */
@Service
class LabAnalyzerService(
  private val labService: LabService,
  private val labOrderRepository: LabOrderRepository,
  private val labTestRequestRepository: LabTestRequestRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val checkLogRepository: AnalyzerCheckLogRepository,
  @Value("\${squamed.lab.hl7-inbound.enabled:true}") private val enabled: Boolean,
  @Value("\${squamed.lab.analyzer.mode:\${LAB_ANALYZER_MODE:sandbox}}") private val mode: String,
  @Value("\${squamed.lab.analyzer.protocol:\${LAB_ANALYZER_PROTOCOL:HL7}}") private val protocol: String,
  @Value("\${squamed.lab.analyzer.endpoint:\${LAB_ANALYZER_ENDPOINT:}}") private val endpoint: String,
  @Value("\${squamed.lab.analyzer.api-key:\${LAB_ANALYZER_API_KEY:}}") private val apiKey: String,
  @Value("\${squamed.lab.analyzer.timeout-ms:\${LAB_ANALYZER_TIMEOUT_MS:3000}}") private val timeoutMs: Long,
) {
  private val liveMode: Boolean
    get() = mode.trim().equals("live", ignoreCase = true) && endpoint.isNotBlank()

  fun config(): Map<String, Any?> =
    mapOf(
      "enabled" to enabled,
      "supportedMessages" to listOf("ORM^O01", "ORU^R01", "ASTM"),
      "supportedTransports" to listOf("HL7V2", "ASTM"),
      "transport" to "HL7V2/ASTM",
      "mode" to if (liveMode) "LIVE" else "SANDBOX",
      "protocol" to protocol.trim().uppercase().ifEmpty { "HL7" },
      "endpointConfigured" to endpoint.isNotBlank(),
      "endpointHost" to endpointHost(),
      "timeoutMs" to timeoutMs,
      "sandboxFallback" to true,
      "issues" to configIssues(),
    )

  fun status(hospitalId: UUID?): Map<String, Any?> =
    config() +
      mapOf(
        "recentChecks" to checkLogRepository.findRecent(hospitalId, PageRequest.of(0, 10)).map { AnalyzerCheckView.from(it) },
      )

  private fun configIssues(): List<String> {
    val issues = mutableListOf<String>()
    if (!enabled) issues += "HL7_INBOUND_DISABLED"
    val normalizedMode = mode.trim().lowercase()
    if (normalizedMode !in setOf("live", "sandbox")) issues += "ANALYZER_MODE_INVALID"
    if (normalizedMode == "live" && endpoint.isBlank()) issues += "ANALYZER_ENDPOINT_MISSING_SANDBOX_FALLBACK"
    if (endpoint.isNotBlank()) {
      val uri = runCatching { URI.create(endpoint.trim()) }.getOrNull()
      if (uri == null || uri.scheme !in setOf("http", "https") || uri.host.isNullOrBlank()) {
        issues += "ANALYZER_ENDPOINT_INVALID_SANDBOX_FALLBACK"
      }
    }
    if (timeoutMs !in 100..60000) issues += "ANALYZER_TIMEOUT_INVALID"
    if (protocol.trim().uppercase() !in setOf("HL7", "ASTM")) issues += "ANALYZER_PROTOCOL_INVALID"
    return issues
  }

  private fun endpointHost(): String? = runCatching { URI.create(endpoint.trim()).host }.getOrNull()?.takeIf { it.isNotBlank() }

  @Transactional
  fun receiveHl7(
    raw: String,
    hospitalId: UUID?,
    actorId: UUID?,
  ): Map<String, Any?> {
    if (!enabled) throw IllegalStateException("LAB_HL7_INBOUND_DISABLED")
    val message = Hl7Messages.parse(raw)
    require(message.segment("MSH") != null) { "INVALID_HL7_MESSAGE" }
    val type = message.messageType ?: throw IllegalArgumentException("LAB_HL7_MESSAGE_TYPE_REQUIRED")
    return when {
      type.startsWith("ORM", ignoreCase = true) -> importOrder(message, hospitalId, actorId)
      type.startsWith("ORU", ignoreCase = true) -> importResults(message, hospitalId, actorId)
      else -> throw IllegalArgumentException("LAB_HL7_MESSAGE_TYPE_UNSUPPORTED")
    }
  }

  @Transactional
  fun receiveAstm(
    raw: String,
    hospitalId: UUID?,
    actorId: UUID?,
  ): Map<String, Any?> {
    if (!enabled) throw IllegalStateException("LAB_HL7_INBOUND_DISABLED")
    val frames = AstmFrames.parse(raw)

    @Suppress("UNCHECKED_CAST")
    val records = (frames["records"] as? List<Map<String, Any?>>) ?: emptyList()
    val resultRecords = records.filter { it["type"] == "R" }
    val orderRecords = records.filter { it["type"] == "O" }
    if (resultRecords.isNotEmpty()) return importAstmResults(records, orderRecords, hospitalId, actorId)
    if (orderRecords.isEmpty()) throw IllegalArgumentException("ASTM_NO_ORDER_OR_RESULT")
    return importAstmOrder(records, orderRecords, hospitalId, actorId)
  }

  @Transactional
  fun validate(
    raw: String,
    format: String?,
    hospitalId: UUID?,
    actorId: UUID?,
  ): Map<String, Any?> {
    val detected = detectFormat(raw, format)
    val issues = mutableListOf<String>()
    var messageType: String? = null
    var controlId: String? = null
    var recordCount = 0
    try {
      if (raw.isBlank()) throw IllegalArgumentException("EMPTY_MESSAGE")
      if (detected == "ASTM") {
        val frames = AstmFrames.parse(raw)
        messageType = frames["messageType"] as? String
        controlId = frames["controlId"] as? String
        recordCount = (frames["records"] as? List<*>)?.size ?: 0
      } else {
        val message = Hl7Messages.parse(raw)
        if (message.segment("MSH") == null) throw IllegalArgumentException("HL7_MISSING_MSH")
        messageType = message.messageType ?: throw IllegalArgumentException("HL7_MESSAGE_TYPE_REQUIRED")
        controlId = message.controlId
        recordCount = message.segments.size
      }
    } catch (e: Exception) {
      issues += (e.message ?: e.javaClass.simpleName).take(200)
    }
    val valid = issues.isEmpty()
    checkLogRepository.save(
      AnalyzerCheckLog(
        hospitalId = hospitalId,
        protocol = detected,
        mode = if (liveMode) "LIVE" else "SANDBOX",
        status = if (valid) "VALID" else "INVALID",
        issues = issues,
        detail = "messageType=$messageType records=$recordCount",
        checkedBy = actorId,
      ).also { it.createdBy = actorId },
    )
    return mapOf(
      "valid" to valid,
      "format" to detected,
      "messageType" to messageType,
      "controlId" to controlId,
      "recordCount" to recordCount,
      "issues" to issues,
      "mode" to if (liveMode) "LIVE" else "SANDBOX",
    )
  }

  /** Outbound analyzer dispatch (ORM order / ORU results); sandbox ACK when no live endpoint is configured. */
  @Transactional
  fun sendOutbound(
    orderId: UUID,
    messageType: String,
    hospitalId: UUID?,
    actorId: UUID?,
  ): Map<String, Any?> {
    val order = labOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("LAB_ORDER_NOT_FOUND") }
    if (hospitalId != null && order.hospitalId != hospitalId) throw IllegalArgumentException("LAB_ORDER_NOT_FOUND")
    val type = messageType.trim().uppercase().ifEmpty { "ORM" }
    if (type !in setOf("ORM", "ORU")) throw IllegalArgumentException("ANALYZER_OUTBOUND_TYPE_INVALID")
    val tests = labTestRequestRepository.findByLabOrderId(orderId)
    val patient = patientRecordRepository.findById(order.patientId).orElse(null)
    val payload = buildHl7(order.orderNumber, type, patient?.mrn ?: order.patientId.toString(), tests.map { Triple(it.testCode, it.testName, it.resultValue) })
    val issues = configIssues()
    if (!liveMode || issues.any { it.startsWith("ANALYZER_ENDPOINT") }) {
      val detail = "SANDBOX_FALLBACK: ${if (endpoint.isBlank()) "no endpoint configured" else issues.joinToString(",")}"
      checkLogRepository.save(
        AnalyzerCheckLog(
          hospitalId = order.hospitalId,
          protocol = "HL7V2",
          mode = "SANDBOX",
          status = "SANDBOX_ACK",
          issues = issues,
          detail = detail,
          checkedBy = actorId,
        ).also { it.createdBy = actorId },
      )
      return mapOf(
        "status" to "SANDBOX_ACK",
        "ackCode" to "AA",
        "messageType" to type,
        "orderNumber" to order.orderNumber,
        "sandboxFallback" to true,
        "detail" to detail,
        "payload" to payload,
      )
    }
    return try {
      val client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(timeoutMs)).build()
      val builder =
        HttpRequest
          .newBuilder(URI.create(endpoint.trim()))
          .timeout(Duration.ofMillis(timeoutMs))
          .header("Content-Type", "application/hl7-v2")
          .POST(HttpRequest.BodyPublishers.ofString(payload))
      if (apiKey.isNotBlank()) builder.header("X-API-Key", apiKey.trim())
      val response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString())
      val accepted = response.statusCode() in 200..299
      checkLogRepository.save(
        AnalyzerCheckLog(
          hospitalId = order.hospitalId,
          protocol = "HL7V2",
          mode = "LIVE",
          status = if (accepted) "SENT" else "FAILED",
          issues = if (accepted) emptyList() else listOf("HTTP_${response.statusCode()}"),
          detail = response.body().take(500),
          checkedBy = actorId,
        ).also { it.createdBy = actorId },
      )
      mapOf(
        "status" to if (accepted) "SENT" else "FAILED",
        "httpStatus" to response.statusCode(),
        "ackCode" to if (accepted) "AA" else "AE",
        "messageType" to type,
        "orderNumber" to order.orderNumber,
        "sandboxFallback" to false,
        "detail" to response.body().take(500),
      )
    } catch (e: Exception) {
      checkLogRepository.save(
        AnalyzerCheckLog(
          hospitalId = order.hospitalId,
          protocol = "HL7V2",
          mode = "LIVE",
          status = "SANDBOX_FALLBACK",
          issues = listOf("LIVE_SEND_FAILED"),
          detail = (e.message ?: e.javaClass.simpleName).take(500),
          checkedBy = actorId,
        ).also { it.createdBy = actorId },
      )
      mapOf(
        "status" to "SANDBOX_ACK",
        "ackCode" to "AA",
        "messageType" to type,
        "orderNumber" to order.orderNumber,
        "sandboxFallback" to true,
        "detail" to "LIVE_SEND_FAILED_SANDBOX_FALLBACK: ${(e.message ?: e.javaClass.simpleName).take(300)}",
        "payload" to payload,
      )
    }
  }

  private fun buildHl7(
    orderNumber: String,
    type: String,
    patientIdentifier: String,
    tests: List<Triple<String, String, String?>>,
  ): String {
    val now =
      Instant
        .now()
        .toString()
        .replace(Regex("[-:TZ.]"), "")
        .take(14)
    val trigger = if (type == "ORM") "O01" else "R01"
    val lines = mutableListOf<String>()
    lines += "MSH|^~\\&|SQUAMED|LAB|ANALYZER|LAB|$now||$type^$trigger|$orderNumber|P|2.5"
    lines += "PID|1||$patientIdentifier||"
    tests.forEachIndexed { index, (code, name, value) ->
      lines += "OBR|${index + 1}|$orderNumber||$code^$name|||$now"
      if (type == "ORU") lines += "OBX|${index + 1}|NM|$code^$name||${value ?: ""}|"
    }
    return lines.joinToString("\r")
  }

  private fun detectFormat(
    raw: String,
    format: String?,
  ): String {
    val explicit = format?.trim()?.uppercase()?.ifEmpty { null }
    if (explicit != null) return if (explicit in setOf("ASTM", "ASTM-E1381", "ASTM-E1394")) "ASTM" else "HL7V2"
    val trimmed = raw.trimStart { it.isWhitespace() || it.code == 0x02 || it.code == 0x05 }
    return if (trimmed.startsWith("H|") || raw.contains(0x02.toChar())) "ASTM" else "HL7V2"
  }

  private fun importOrder(
    message: Hl7Message,
    hospitalId: UUID?,
    actorId: UUID?,
  ): Map<String, Any?> {
    val pid = message.segment("PID") ?: throw IllegalArgumentException("LAB_HL7_PID_REQUIRED")
    val identifier = pid.component(3, 0)?.trim().orEmpty()
    if (identifier.isEmpty()) throw IllegalArgumentException("LAB_HL7_PATIENT_REQUIRED")
    val patient =
      patientRecordRepository.findByMrnIgnoreCase(identifier)
        ?: runCatching { UUID.fromString(identifier) }.getOrNull()?.let { patientRecordRepository.findById(it).orElse(null) }
        ?: throw IllegalArgumentException("LAB_HL7_PATIENT_NOT_FOUND")
    val targetHospital = hospitalId ?: patient.hospitalId ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")
    val tests =
      message.segments
        .filter { it.type == "OBR" }
        .mapNotNull { obr ->
          val code = obr.component(4, 0)?.trim().orEmpty()
          if (code.isEmpty()) return@mapNotNull null
          val name = obr.component(4, 1)?.trim()?.ifEmpty { null } ?: code
          LabTestInput(testCode = code, testName = name)
        }
    if (tests.isEmpty()) throw IllegalArgumentException("LAB_HL7_NO_ORDER_TESTS")
    val priorityRaw =
      message
        .segment("OBR")
        ?.field(5)
        ?.trim()
        ?.lowercase()
        .orEmpty()
    val priority =
      when (priorityRaw) {
        "stat", "s", "emergency" -> "emergency"
        "urgent", "u" -> "urgent"
        else -> "routine"
      }
    val detail =
      labService.createOrder(
        patientId = patient.id!!,
        encounterId = null,
        dto =
          CreateLabOrderDto(
            patientId = patient.id!!,
            tests = tests,
            priority = priority,
            orderedBy = actorId,
            hospitalId = targetHospital,
          ),
        hospitalId = targetHospital,
      )
    return mapOf(
      "status" to "ACCEPTED",
      "messageType" to message.messageType,
      "orderId" to detail.order.id,
      "orderNumber" to detail.order.orderNumber,
      "testsImported" to detail.tests.size,
    )
  }

  private fun importResults(
    message: Hl7Message,
    hospitalId: UUID?,
    actorId: UUID?,
  ): Map<String, Any?> {
    val obr = message.segment("OBR") ?: throw IllegalArgumentException("LAB_HL7_OBR_REQUIRED")
    val orderNumber =
      listOfNotNull(obr.component(2, 0), obr.component(3, 0), obr.field(2), obr.field(3))
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() }
        ?: throw IllegalArgumentException("LAB_HL7_ORDER_NUMBER_REQUIRED")
    val order = labOrderRepository.findByOrderNumber(orderNumber).orElseThrow { IllegalArgumentException("LAB_HL7_ORDER_NOT_FOUND") }
    if (hospitalId != null && order.hospitalId != hospitalId) throw IllegalArgumentException("LAB_HL7_ORDER_NOT_FOUND")
    val orderId = order.id!!
    advanceToProcessing(orderId, order.status, actorId)
    val requests = labTestRequestRepository.findByLabOrderId(orderId)
    val obxRows = message.segments.filter { it.type == "OBX" }
    if (obxRows.isEmpty()) throw IllegalArgumentException("LAB_HL7_NO_RESULTS")
    val inputs =
      obxRows.mapNotNull { obx ->
        val testCode = obx.component(3, 0)?.trim().orEmpty()
        val value = obx.field(5)?.trim().orEmpty()
        if (value.isEmpty()) return@mapNotNull null
        val request =
          requests.firstOrNull { it.testCode.equals(testCode, ignoreCase = true) }
            ?: requests.singleOrNull()
            ?: return@mapNotNull null
        LabTestResultInput(
          testRequestId = request.id!!,
          resultValue = value,
          unit = obx.component(6, 0)?.trim()?.ifEmpty { null },
          referenceRange = null,
          isAbnormal = null,
        )
      }
    if (inputs.isEmpty()) throw IllegalArgumentException("LAB_HL7_NO_RESULTS")
    val detail = labService.enterResults(orderId, inputs, enteredBy = actorId, enteredVia = "HL7")
    return mapOf(
      "status" to "ACCEPTED",
      "messageType" to message.messageType,
      "orderId" to orderId,
      "orderNumber" to detail.order.orderNumber,
      "resultsImported" to inputs.size,
    )
  }

  private fun importAstmResults(
    records: List<Map<String, Any?>>,
    orderRecords: List<Map<String, Any?>>,
    hospitalId: UUID?,
    actorId: UUID?,
  ): Map<String, Any?> {
    val specimenId = orderRecords.firstOrNull()?.let { fields(it).getOrNull(1)?.trim() }.orEmpty()
    val orderNumber =
      specimenId.ifEmpty {
        records.firstOrNull { it["type"] == "P" }?.let { fields(it).firstOrNull { f -> f.trim().isNotEmpty() && f.trim() != "1" } }.orEmpty()
      }
    if (orderNumber.isEmpty()) throw IllegalArgumentException("ASTM_ORDER_REFERENCE_REQUIRED")
    val order = labOrderRepository.findByOrderNumber(orderNumber).orElseThrow { IllegalArgumentException("ASTM_ORDER_NOT_FOUND") }
    if (hospitalId != null && order.hospitalId != hospitalId) throw IllegalArgumentException("ASTM_ORDER_NOT_FOUND")
    val orderId = order.id!!
    advanceToProcessing(orderId, order.status, actorId)
    val requests = labTestRequestRepository.findByLabOrderId(orderId)
    val inputs =
      records
        .filter { it["type"] == "R" }
        .mapNotNull { record ->
          val rFields = fields(record)
          val testCode =
            rFields
              .getOrNull(1)
              ?.split('^')
              ?.lastOrNull { it.isNotBlank() }
              ?.trim()
              .orEmpty()
          val value = rFields.getOrNull(2)?.trim().orEmpty()
          if (value.isEmpty()) return@mapNotNull null
          val request =
            requests.firstOrNull { it.testCode.equals(testCode, ignoreCase = true) }
              ?: requests.singleOrNull()
              ?: return@mapNotNull null
          LabTestResultInput(
            testRequestId = request.id!!,
            resultValue = value,
            unit = rFields.getOrNull(3)?.trim()?.ifEmpty { null },
            referenceRange = rFields.getOrNull(4)?.trim()?.ifEmpty { null },
            isAbnormal =
              rFields
                .getOrNull(5)
                ?.trim()
                ?.uppercase()
                ?.let { it.isNotEmpty() && it !in setOf("N", "F") },
          )
        }
    if (inputs.isEmpty()) throw IllegalArgumentException("ASTM_NO_RESULTS")
    val detail = labService.enterResults(orderId, inputs, enteredBy = actorId, enteredVia = "ASTM")
    return mapOf(
      "status" to "ACCEPTED",
      "messageType" to "ASTM",
      "orderId" to orderId,
      "orderNumber" to detail.order.orderNumber,
      "resultsImported" to inputs.size,
    )
  }

  private fun importAstmOrder(
    records: List<Map<String, Any?>>,
    orderRecords: List<Map<String, Any?>>,
    hospitalId: UUID?,
    actorId: UUID?,
  ): Map<String, Any?> {
    val pRecord = records.firstOrNull { it["type"] == "P" }
    val pFields = pRecord?.let { fields(it) } ?: emptyList()
    val identifier =
      pFields.getOrNull(2)?.trim()?.ifEmpty { null }
        ?: pFields.getOrNull(3)?.trim()?.ifEmpty { null }
        ?: pFields.firstOrNull { it.trim().matches(Regex("[A-Za-z0-9-]{4,}")) }?.trim()
        ?: throw IllegalArgumentException("ASTM_PATIENT_REQUIRED")
    val patient =
      patientRecordRepository.findByMrnIgnoreCase(identifier)
        ?: runCatching { UUID.fromString(identifier) }.getOrNull()?.let { patientRecordRepository.findById(it).orElse(null) }
        ?: throw IllegalArgumentException("ASTM_PATIENT_NOT_FOUND")
    val targetHospital = hospitalId ?: patient.hospitalId ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")
    val tests =
      orderRecords.mapNotNull { record ->
        val oFields = fields(record)
        val raw = oFields.getOrNull(3)?.trim().orEmpty()
        val parts = raw.split('^').filter { it.isNotBlank() }
        val code = parts.lastOrNull()?.trim().orEmpty()
        if (code.isEmpty()) return@mapNotNull null
        val name = parts.firstOrNull { it != code }?.trim()?.ifEmpty { null } ?: code
        LabTestInput(testCode = code, testName = name)
      }
    if (tests.isEmpty()) throw IllegalArgumentException("ASTM_NO_ORDER_TESTS")
    val detail =
      labService.createOrder(
        patientId = patient.id!!,
        encounterId = null,
        dto =
          CreateLabOrderDto(
            patientId = patient.id!!,
            tests = tests,
            priority = "routine",
            orderedBy = actorId,
            hospitalId = targetHospital,
          ),
        hospitalId = targetHospital,
      )
    return mapOf(
      "status" to "ACCEPTED",
      "messageType" to "ASTM",
      "orderId" to detail.order.id,
      "orderNumber" to detail.order.orderNumber,
      "testsImported" to detail.tests.size,
    )
  }

  private fun advanceToProcessing(
    orderId: UUID,
    status: String,
    actorId: UUID?,
  ) {
    when (status) {
      "ordered" -> {
        labService.collectSpecimen(orderId, actorId)
        labService.receiveSpecimen(orderId)
        labService.startProcessing(orderId)
      }

      "collected" -> {
        labService.receiveSpecimen(orderId)
        labService.startProcessing(orderId)
      }

      "received" -> {
        labService.startProcessing(orderId)
      }

      "processing" -> {
        Unit
      }

      else -> {
        throw IllegalArgumentException("LAB_ORDER_WRONG_STATUS")
      }
    }
  }

  @Suppress("UNCHECKED_CAST")
  private fun fields(record: Map<String, Any?>): List<String> =
    (record["fields"] as? List<String>) ?: (record["fields"] as? List<*>)?.map { it?.toString() ?: "" } ?: emptyList()
}
