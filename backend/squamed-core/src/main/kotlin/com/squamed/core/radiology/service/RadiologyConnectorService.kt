package com.squamed.core.radiology.service

import com.squamed.core.radiology.api.ConnectorCheckView
import com.squamed.core.radiology.api.ConnectorValidateRequest
import com.squamed.core.radiology.domain.ConnectorCheckLog
import com.squamed.core.radiology.repository.ConnectorCheckLogRepository
import com.squamed.core.radiology.repository.DicomConfigRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.UUID

@Service
class RadiologyConnectorService(
  private val dicomConfigRepository: DicomConfigRepository,
  private val checkLogRepository: ConnectorCheckLogRepository,
  @Value("\${squamed.radiology.connectors.mode:\${RADIOLOGY_CONNECTOR_MODE:sandbox}}") private val mode: String,
  @Value("\${squamed.radiology.pacs.url:\${PACS_URL:}}") private val pacsUrl: String,
  @Value("\${squamed.radiology.pacs.ae-title:\${PACS_AE_TITLE:SQUAMED_PACS}}") private val pacsAe: String,
  @Value("\${squamed.radiology.pacs.host:\${PACS_HOST:}}") private val pacsHost: String,
  @Value("\${squamed.radiology.pacs.port:\${PACS_PORT:8042}}") private val pacsPort: Int,
  @Value("\${squamed.radiology.mwl.enabled:\${MWL_ENABLED:true}}") private val mwlEnabled: Boolean,
  @Value("\${squamed.radiology.mwl.ae-title:\${MWL_AE_TITLE:SQUAMED_MWL}}") private val mwlAe: String,
  @Value("\${squamed.radiology.mwl.host:\${MWL_HOST:}}") private val mwlHost: String,
  @Value("\${squamed.radiology.mwl.port:\${MWL_PORT:2762}}") private val mwlPort: Int,
  @Value("\${squamed.radiology.dicom.ae-title:\${DICOM_AE_TITLE:SQUAMED_SCP}}") private val dicomAe: String,
  @Value("\${squamed.radiology.dicom.host:\${DICOM_HOST:}}") private val dicomHost: String,
  @Value("\${squamed.radiology.dicom.port:\${DICOM_PORT:11112}}") private val dicomPort: Int,
  @Value("\${squamed.radiology.connectors.timeout-ms:\${RADIOLOGY_CONNECTOR_TIMEOUT_MS:3000}}") private val timeoutMs: Long,
) {
  private val liveMode: Boolean
    get() = mode.trim().equals("live", ignoreCase = true)

  @Transactional(readOnly = true)
  fun status(hospitalId: UUID?): Map<String, Any?> {
    val dbConfigs = dicomConfigRepository.findAllForHospital(hospitalId, null).filter { it.isActive }
    val connectors =
      listOf(
        connector("PACS", pacsUrl.isNotBlank() || pacsHost.isNotBlank(), pacsIssues()),
        connector("MWL", mwlEnabled && mwlHost.isNotBlank(), mwlIssues()),
        connector("DICOM", dicomHost.isNotBlank(), dicomIssues()),
      )
    return mapOf(
      "mode" to if (liveMode) "LIVE" else "SANDBOX",
      "liveMode" to liveMode,
      "sandboxFallback" to true,
      "timeoutMs" to timeoutMs,
      "connectors" to connectors,
      "activeConfigRecords" to dbConfigs.size,
      "issues" to connectors.flatMap { c -> (c["issues"] as? List<*>)?.map { issue -> "${c["type"]}:$issue" } ?: emptyList<String>() },
      "recentChecks" to checkLogRepository.findRecent(hospitalId, null, PageRequest.of(0, 10)).map { ConnectorCheckView.from(it) },
    )
  }

  private fun connector(
    type: String,
    configured: Boolean,
    issues: List<String>,
  ): Map<String, Any?> =
    mapOf(
      "type" to type,
      "configured" to configured,
      "status" to
        when {
          !configured && liveMode -> "SANDBOX_FALLBACK"
          issues.isNotEmpty() -> "WARNING"
          configured -> "READY"
          else -> "SANDBOX"
        },
      "issues" to issues,
      "mode" to if (liveMode) "LIVE" else "SANDBOX",
    )

  private fun pacsIssues(): List<String> {
    val issues = mutableListOf<String>()
    if (!validAe(pacsAe)) issues += "PACS_AE_TITLE_INVALID"
    if (pacsUrl.isNotBlank() && !validHttpUrl(pacsUrl)) issues += "PACS_URL_INVALID"
    if (pacsHost.isBlank() && pacsUrl.isBlank()) issues += "PACS_ENDPOINT_MISSING_SANDBOX_FALLBACK"
    if (pacsPort !in 1..65535) issues += "PACS_PORT_INVALID"
    return issues
  }

  private fun mwlIssues(): List<String> {
    val issues = mutableListOf<String>()
    if (!mwlEnabled) issues += "MWL_DISABLED"
    if (!validAe(mwlAe)) issues += "MWL_AE_TITLE_INVALID"
    if (mwlHost.isBlank()) issues += "MWL_HOST_MISSING_SANDBOX_FALLBACK"
    if (mwlPort !in 1..65535) issues += "MWL_PORT_INVALID"
    return issues
  }

  private fun dicomIssues(): List<String> {
    val issues = mutableListOf<String>()
    if (!validAe(dicomAe)) issues += "DICOM_AE_TITLE_INVALID"
    if (dicomHost.isBlank()) issues += "DICOM_HOST_MISSING_SANDBOX_FALLBACK"
    if (dicomPort !in 1..65535) issues += "DICOM_PORT_INVALID"
    return issues
  }

  private fun validAe(value: String): Boolean = value.trim().isNotEmpty() && value.trim().length <= 16

  private fun validHttpUrl(value: String): Boolean =
    runCatching {
      val uri = URI.create(value.trim())
      uri.scheme in setOf("http", "https") && !uri.host.isNullOrBlank()
    }.getOrDefault(false)

  @Transactional
  fun validate(
    hospitalId: UUID?,
    dto: ConnectorValidateRequest,
    actorId: UUID?,
  ): Map<String, Any?> {
    val type = dto.connectorType.trim().uppercase()
    if (type !in setOf("PACS", "MWL", "DICOM")) throw IllegalArgumentException("CONNECTOR_TYPE_INVALID")
    val issues = mutableListOf<String>()
    val ae =
      dto.aeTitle
        ?.trim()
        ?.uppercase()
        .orEmpty()
    if (ae.isEmpty()) {
      issues += "AE_TITLE_REQUIRED"
    } else if (ae.length > 16) {
      issues += "AE_TITLE_TOO_LONG"
    }
    val host = dto.host?.trim().orEmpty()
    if (host.isEmpty()) {
      issues += "HOST_REQUIRED"
    } else if (host.any { it.isWhitespace() }) {
      issues += "HOST_INVALID"
    }
    val port = dto.port ?: 0
    if (port !in 1..65535) issues += "PORT_INVALID"
    if (type == "PACS" && !dto.pacsUrl.isNullOrBlank() && !validHttpUrl(dto.pacsUrl)) issues += "PACS_URL_INVALID"
    val valid = issues.isEmpty()
    checkLogRepository.save(
      ConnectorCheckLog(
        hospitalId = hospitalId,
        connectorType = type,
        mode = if (liveMode) "LIVE" else "SANDBOX",
        status = if (valid) "VALID" else "INVALID",
        issues = issues,
        detail = "ae=$ae host=$host port=$port",
        checkedBy = actorId,
      ).also { it.createdBy = actorId },
    )
    return mapOf(
      "valid" to valid,
      "connectorType" to type,
      "issues" to issues,
      "mode" to if (liveMode) "LIVE" else "SANDBOX",
    )
  }

  @Transactional
  fun test(
    hospitalId: UUID?,
    connectorType: String,
    actorId: UUID?,
  ): Map<String, Any?> {
    val type = connectorType.trim().uppercase()
    if (type !in setOf("PACS", "MWL", "DICOM")) throw IllegalArgumentException("CONNECTOR_TYPE_INVALID")
    val issues = mutableListOf<String>()
    var status: String
    var detail: String
    var sandboxFallback = false
    if (!liveMode) {
      status = "SANDBOX_OK"
      detail = "Sandbox mode - $type connector responded with a simulated DICOM echo"
      issues += "SANDBOX_MODE"
    } else {
      val probe =
        when (type) {
          "PACS" -> probePacs()
          "MWL" -> probeTcp(mwlHost, mwlPort, "MWL")
          else -> probeTcp(dicomHost, dicomPort, "DICOM")
        }
      if (probe.first) {
        status = "LIVE_OK"
        detail = probe.second
      } else {
        status = "SANDBOX_FALLBACK"
        sandboxFallback = true
        detail = "Live probe failed (${probe.second}) - sandbox fallback active"
        issues += "LIVE_PROBE_FAILED"
      }
    }
    val saved =
      checkLogRepository.save(
        ConnectorCheckLog(
          hospitalId = hospitalId,
          connectorType = type,
          mode = if (liveMode) "LIVE" else "SANDBOX",
          status = status,
          issues = issues,
          detail = detail.take(1000),
          checkedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return mapOf(
      "status" to status,
      "connectorType" to type,
      "mode" to if (liveMode) "LIVE" else "SANDBOX",
      "sandboxFallback" to sandboxFallback,
      "issues" to issues,
      "detail" to detail,
      "checkedAt" to saved.checkedAt,
    )
  }

  private fun probePacs(): Pair<Boolean, String> {
    if (pacsUrl.isNotBlank()) {
      if (!validHttpUrl(pacsUrl)) return false to "PACS_URL_INVALID"
      return runCatching {
        val client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(timeoutMs)).build()
        val request =
          HttpRequest
            .newBuilder(URI.create(pacsUrl.trim()))
            .timeout(Duration.ofMillis(timeoutMs))
            .GET()
            .build()
        val response = client.send(request, HttpResponse.BodyHandlers.discarding())
        (response.statusCode() in 200..399) to "HTTP ${response.statusCode()}"
      }.getOrElse { false to (it.message ?: it.javaClass.simpleName) }
    }
    return probeTcp(pacsHost, pacsPort, "PACS")
  }

  private fun probeTcp(
    host: String,
    port: Int,
    label: String,
  ): Pair<Boolean, String> {
    if (host.isBlank()) return false to "$label host not configured"
    if (port !in 1..65535) return false to "$label port invalid"
    return runCatching {
      Socket().use { socket ->
        socket.connect(InetSocketAddress(host.trim(), port), timeoutMs.toInt().coerceAtLeast(100))
      }
      true to "TCP connect $host:$port succeeded"
    }.getOrElse { false to (it.message ?: it.javaClass.simpleName) }
  }
}
