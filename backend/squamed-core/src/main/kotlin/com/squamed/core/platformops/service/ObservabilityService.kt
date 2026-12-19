package com.squamed.core.platformops.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.platform.service.DeploymentService
import com.squamed.core.platformops.api.AlertRuleRequest
import com.squamed.core.platformops.api.AlertRuleView
import com.squamed.core.platformops.api.CanaryRequest
import com.squamed.core.platformops.api.CanaryView
import com.squamed.core.platformops.api.ErrorEventRequest
import com.squamed.core.platformops.api.ErrorEventView
import com.squamed.core.platformops.api.HealthMetadataView
import com.squamed.core.platformops.api.MetricsView
import com.squamed.core.platformops.api.ReleaseRequest
import com.squamed.core.platformops.api.ReleaseView
import com.squamed.core.platformops.api.RollbackRequest
import com.squamed.core.platformops.api.SloRequest
import com.squamed.core.platformops.api.SloView
import com.squamed.core.platformops.api.TraceHookRequest
import com.squamed.core.platformops.api.TraceHookView
import com.squamed.core.platformops.domain.OpsAlertRule
import com.squamed.core.platformops.domain.OpsErrorEvent
import com.squamed.core.platformops.domain.OpsRelease
import com.squamed.core.platformops.domain.OpsSlo
import com.squamed.core.platformops.repository.OpsAlertRuleRepository
import com.squamed.core.platformops.repository.OpsErrorEventRepository
import com.squamed.core.platformops.repository.OpsReleaseRepository
import com.squamed.core.platformops.repository.OpsSloRepository
import io.micrometer.core.instrument.Counter
import io.micrometer.core.instrument.Gauge
import io.micrometer.core.instrument.MeterRegistry
import io.opentelemetry.api.OpenTelemetry
import org.springframework.beans.factory.ObjectProvider
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID
import java.util.concurrent.TimeUnit

@Service
class ObservabilityService(
  private val alertRuleRepository: OpsAlertRuleRepository,
  private val sloRepository: OpsSloRepository,
  private val errorEventRepository: OpsErrorEventRepository,
  private val releaseRepository: OpsReleaseRepository,
  private val deploymentService: DeploymentService,
  private val meterRegistry: MeterRegistry,
  private val openTelemetryProvider: ObjectProvider<OpenTelemetry>,
  private val objectMapper: ObjectMapper,
) {
  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  @Transactional(readOnly = true)
  fun alertRules(hospitalId: UUID?): List<AlertRuleView> =
    alertRuleRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::alertView)

  @Transactional
  fun upsertAlertRule(
    req: AlertRuleRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): AlertRuleView {
    val code = req.code.trim()
    val metric = req.metric.trim()
    require(code.isNotEmpty() && req.name.isNotBlank() && metric.isNotEmpty()) { "ALERT_RULE_FIELDS_REQUIRED" }
    require(req.windowMinutes > 0) { "ALERT_RULE_WINDOW_INVALID" }
    val comparison = req.comparison.uppercase()
    require(comparison in setOf("GT", "GTE", "LT", "LTE")) { "ALERT_RULE_COMPARISON_INVALID" }
    val existing =
      alertRuleRepository.findAllByOrderByCreatedAtDesc().firstOrNull {
        it.hospitalId == hospitalId && it.code.equals(code, ignoreCase = true)
      }
    val rule = existing ?: OpsAlertRule(hospitalId = hospitalId, code = code, name = req.name.trim(), metric = metric).also { it.createdBy = actorId }
    rule.code = code
    rule.name = req.name.trim()
    rule.metric = metric
    rule.comparison = comparison
    rule.threshold = req.threshold
    rule.windowMinutes = req.windowMinutes
    rule.severity = req.severity.uppercase()
    rule.enabled = req.enabled
    rule.notes = req.notes
    rule.updatedBy = actorId
    return alertView(alertRuleRepository.save(rule))
  }

  @Transactional(readOnly = true)
  fun slos(hospitalId: UUID?): List<SloView> = sloRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::sloView)

  @Transactional
  fun upsertSlo(
    req: SloRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): SloView {
    require(req.service.isNotBlank() && req.indicator.isNotBlank()) { "SLO_FIELDS_REQUIRED" }
    require(req.targetPercent > java.math.BigDecimal.ZERO && req.targetPercent <= java.math.BigDecimal("100")) { "SLO_TARGET_INVALID" }
    require(req.windowDays > 0) { "SLO_WINDOW_INVALID" }
    val existing =
      sloRepository.findAllByOrderByCreatedAtDesc().firstOrNull {
        it.hospitalId == hospitalId && it.service.equals(req.service.trim(), true) && it.indicator.equals(req.indicator.trim(), true)
      }
    val slo =
      existing
        ?: OpsSlo(hospitalId = hospitalId, service = req.service.trim(), indicator = req.indicator.trim())
          .also { it.createdBy = actorId }
    slo.service = req.service.trim()
    slo.indicator = req.indicator.trim()
    slo.targetPercent = req.targetPercent
    slo.windowDays = req.windowDays
    slo.errorBudgetMinutes = req.errorBudgetMinutes
    slo.enabled = req.enabled
    slo.notes = req.notes
    slo.updatedBy = actorId
    return sloView(sloRepository.save(slo))
  }

  @Transactional
  fun recordError(
    req: ErrorEventRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): ErrorEventView {
    require(req.source.isNotBlank() && req.message.isNotBlank()) { "ERROR_EVENT_FIELDS_REQUIRED" }
    val fingerprint = req.fingerprint?.trim()?.takeIf { it.isNotEmpty() } ?: "${req.source.trim()}:${req.message.hashCode()}"
    val saved =
      errorEventRepository.save(
        OpsErrorEvent(
          hospitalId = hospitalId,
          source = req.source.trim(),
          severity = req.severity.uppercase(),
          message = req.message.trim(),
          fingerprint = fingerprint,
          stackTrace = req.stackTrace,
          context = if (req.context.isEmpty()) null else objectMapper.writeValueAsString(req.context),
          occurredAt = req.occurredAt ?: Instant.now(),
        ).also { it.createdBy = actorId },
      )
    meterRegistry.counter("squamed.ops.error.events", "source", saved.source, "severity", saved.severity).increment()
    return errorView(saved)
  }

  @Transactional(readOnly = true)
  fun errors(
    hospitalId: UUID?,
    status: String?,
  ): List<ErrorEventView> =
    errorEventRepository
      .findAllByOrderByOccurredAtDesc()
      .filter { visible(hospitalId, it.hospitalId) }
      .filter { status.isNullOrBlank() || it.status.equals(status, true) }
      .map(::errorView)

  @Transactional
  fun updateErrorStatus(
    id: UUID,
    status: String,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): ErrorEventView {
    val row = errorEventRepository.findById(id).orElseThrow { IllegalArgumentException("ERROR_EVENT_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    val next = status.uppercase()
    require(next in setOf("OPEN", "ACKNOWLEDGED", "RESOLVED", "IGNORED")) { "ERROR_EVENT_STATUS_INVALID" }
    row.status = next
    row.updatedBy = actorId
    return errorView(errorEventRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun releases(hospitalId: UUID?): List<ReleaseView> =
    releaseRepository.findAllByOrderByDeployedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::releaseView)

  @Transactional
  fun createRelease(
    req: ReleaseRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): ReleaseView {
    require(req.version.isNotBlank()) { "RELEASE_VERSION_REQUIRED" }
    require(req.canaryPercent in 0..100) { "RELEASE_CANARY_PERCENT_INVALID" }
    val saved =
      releaseRepository.save(
        OpsRelease(
          hospitalId = hospitalId,
          releaseVersion = req.version.trim(),
          environment = req.environment.trim().ifEmpty { "production" },
          status = req.status.uppercase(),
          commitSha = req.commitSha,
          deployedAt = req.deployedAt ?: Instant.now(),
          canaryPercent = req.canaryPercent,
          rollbackVersion = req.rollbackVersion,
          notes = req.notes,
        ).also { it.createdBy = actorId },
      )
    meterRegistry.counter("squamed.ops.release.deployed", "version", saved.releaseVersion, "environment", saved.environment).increment()
    return releaseView(saved)
  }

  @Transactional
  fun updateCanary(
    id: UUID,
    req: CanaryRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): ReleaseView {
    val release = releaseRepository.findById(id).orElseThrow { IllegalArgumentException("RELEASE_NOT_FOUND") }
    requireSameHospital(boundHospitalId, release.hospitalId)
    require(req.canaryPercent in 0..100) { "RELEASE_CANARY_PERCENT_INVALID" }
    release.canaryPercent = req.canaryPercent
    req.status?.let {
      val next = it.uppercase()
      require(next in setOf("CANARY", "DEPLOYED", "ROLLED_BACK", "ROLLED_FORWARD")) { "RELEASE_STATUS_INVALID" }
      release.status = next
    }
    release.updatedBy = actorId
    return releaseView(releaseRepository.save(release))
  }

  @Transactional
  fun rollback(
    id: UUID,
    req: RollbackRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): ReleaseView {
    val release = releaseRepository.findById(id).orElseThrow { IllegalArgumentException("RELEASE_NOT_FOUND") }
    requireSameHospital(boundHospitalId, release.hospitalId)
    val previous =
      releaseRepository
        .findAllByOrderByDeployedAtDesc()
        .firstOrNull {
          it.id != release.id && it.environment == release.environment && it.releaseVersion != release.releaseVersion && it.status != "ROLLED_BACK"
        }?.releaseVersion
    release.status = "ROLLED_BACK"
    release.rollbackAt = Instant.now()
    release.rollbackVersion = req.rollbackVersion?.trim()?.takeIf { it.isNotEmpty() } ?: previous ?: release.rollbackVersion
    if (req.notes != null) release.notes = req.notes
    release.updatedBy = actorId
    meterRegistry.counter("squamed.ops.release.rollback", "version", release.releaseVersion).increment()
    return releaseView(releaseRepository.save(release))
  }

  fun traceHook(req: TraceHookRequest): TraceHookView {
    val name = req.name.trim()
    require(name.isNotEmpty()) { "TRACE_NAME_REQUIRED" }
    val tracer = openTelemetryProvider.getIfAvailable()?.getTracer("squamed-platform-ops")
    val span = tracer?.spanBuilder(name)?.startSpan()
    var traceId: String? = null
    if (span != null) {
      req.attributes.forEach { (key, value) ->
        when (value) {
          null -> Unit
          is String -> span.setAttribute(key, value)
          is Number -> span.setAttribute(key, value.toDouble())
          is Boolean -> span.setAttribute(key, value)
          else -> span.setAttribute(key, value.toString())
        }
      }
      traceId = span.spanContext.traceId
      span.end()
    }
    meterRegistry.counter("squamed.ops.trace.hook", "name", name).increment()
    if (req.durationMs != null) {
      val ms = req.durationMs.coerceAtLeast(0.0).toLong()
      meterRegistry.timer("squamed.ops.trace.duration", "name", name).record(ms, TimeUnit.MILLISECONDS)
    }
    return TraceHookView(name = name, recorded = true, traceId = traceId, metric = "squamed.ops.trace.hook")
  }

  fun metrics(): MetricsView {
    val counters =
      meterRegistry.meters
        .filterIsInstance<Counter>()
        .associate { meter -> meterKey(meter.id.name, meter.id.tags) to meter.count() }
    val gauges =
      meterRegistry.meters
        .filterIsInstance<Gauge>()
        .associate { meter -> meterKey(meter.id.name, meter.id.tags) to (meter.value()) }
    return MetricsView(counters = counters, gauges = gauges)
  }

  @Transactional(readOnly = true)
  fun healthMetadata(hospitalId: UUID?): HealthMetadataView {
    val latest = releases(hospitalId).firstOrNull()
    val version =
      ObservabilityService::class.java.`package`.implementationVersion
        ?: System.getProperty("squamed.version")
        ?: "0.1.0"
    return HealthMetadataView(
      service = "squamed-core",
      version = version,
      environment = System.getenv("SQUAMED_ENV") ?: "local",
      deploymentMode = deploymentService.mode(),
      status = "UP",
      timestamp = Instant.now(),
      latestRelease = latest,
      canary =
        latest?.let {
          CanaryView(
            releaseId = it.id,
            version = it.version,
            environment = it.environment,
            canaryPercent = it.canaryPercent,
            status = it.status,
            rollbackVersion = it.rollbackVersion,
            deployedAt = it.deployedAt,
          )
        },
    )
  }

  private fun meterKey(
    name: String,
    tags: Iterable<io.micrometer.core.instrument.Tag>,
  ): String {
    val tagText = tags.joinToString(",") { "${it.key}=${it.value}" }
    return if (tagText.isEmpty()) name else "$name{$tagText}"
  }

  private fun alertView(entity: OpsAlertRule) =
    AlertRuleView(
      entity.id,
      entity.hospitalId,
      entity.code,
      entity.name,
      entity.metric,
      entity.comparison,
      entity.threshold,
      entity.windowMinutes,
      entity.severity,
      entity.enabled,
      entity.notes,
    )

  private fun sloView(entity: OpsSlo) =
    SloView(
      entity.id,
      entity.hospitalId,
      entity.service,
      entity.indicator,
      entity.targetPercent,
      entity.windowDays,
      entity.errorBudgetMinutes,
      entity.enabled,
      entity.notes,
    )

  private fun errorView(entity: OpsErrorEvent) =
    ErrorEventView(
      entity.id,
      entity.hospitalId,
      entity.source,
      entity.severity,
      entity.message,
      entity.fingerprint,
      entity.status,
      entity.occurredAt,
      entity.createdAt,
    )

  private fun releaseView(entity: OpsRelease) =
    ReleaseView(
      entity.id,
      entity.hospitalId,
      entity.releaseVersion,
      entity.environment,
      entity.status,
      entity.commitSha,
      entity.deployedAt,
      entity.canaryPercent,
      entity.rollbackVersion,
      entity.rollbackAt,
      entity.notes,
    )
}
