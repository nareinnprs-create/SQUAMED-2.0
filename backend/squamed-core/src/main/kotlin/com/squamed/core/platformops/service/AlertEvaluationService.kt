package com.squamed.core.platformops.service

import com.squamed.core.platformops.api.AlertEvalView
import com.squamed.core.platformops.api.AlertEvaluateRequest
import com.squamed.core.platformops.domain.OpsAlertEval
import com.squamed.core.platformops.domain.OpsAlertRule
import com.squamed.core.platformops.domain.OpsErrorEvent
import com.squamed.core.platformops.repository.OpsAlertEvalRepository
import com.squamed.core.platformops.repository.OpsAlertRuleRepository
import com.squamed.core.platformops.repository.OpsErrorEventRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import io.micrometer.core.instrument.Counter
import io.micrometer.core.instrument.Gauge
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.Timer
import org.springframework.beans.factory.annotation.Value
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

private val logger = KotlinLogging.logger {}

@Service
class AlertEvaluationService(
  private val ruleRepository: OpsAlertRuleRepository,
  private val evalRepository: OpsAlertEvalRepository,
  private val errorEventRepository: OpsErrorEventRepository,
  private val meterRegistry: MeterRegistry,
  private val jdbcTemplate: JdbcTemplate,
  @Value("\${squamed.ops.alert-evaluation-enabled:true}") private val schedulerEnabled: Boolean,
) {
  companion object {
    fun matches(
      observed: BigDecimal,
      threshold: BigDecimal,
      comparison: String,
    ): Boolean =
      when (comparison.uppercase()) {
        "GT" -> observed > threshold
        "GTE" -> observed >= threshold
        "LT" -> observed < threshold
        "LTE" -> observed <= threshold
        else -> false
      }
  }

  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  @Scheduled(
    fixedDelayString = "\${squamed.ops.alert-evaluation-interval-ms:60000}",
    initialDelayString = "\${squamed.ops.alert-evaluation-initial-delay-ms:60000}",
  )
  fun scheduledEvaluation() {
    if (!schedulerEnabled) return
    try {
      val results = evaluateAll(null, null)
      if (results.any { it.status == "FIRED" }) {
        logger.warn { "Alert evaluation fired ${results.count { it.status == "FIRED" }} rule(s)" }
      }
    } catch (e: Exception) {
      logger.error(e) { "Scheduled alert evaluation failed" }
    }
  }

  @Transactional
  fun evaluate(
    req: AlertEvaluateRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): List<AlertEvalView> {
    val ruleId = req.ruleId
    if (ruleId != null) {
      val rule = ruleRepository.findById(ruleId).orElseThrow { IllegalArgumentException("ALERT_RULE_NOT_FOUND") }
      if (hospitalId != null && rule.hospitalId != null && rule.hospitalId != hospitalId) {
        throw IllegalArgumentException("ALERT_RULE_NOT_FOUND")
      }
      return listOf(evaluateRule(rule, actorId))
    }
    return evaluateAll(hospitalId, actorId)
  }

  @Transactional
  fun evaluateAll(
    hospitalId: UUID?,
    actorId: UUID?,
  ): List<AlertEvalView> =
    ruleRepository
      .findAllByOrderByCreatedAtDesc()
      .filter { it.enabled && visible(hospitalId, it.hospitalId) }
      .map { evaluateRule(it, actorId) }

  private fun evaluateRule(
    rule: OpsAlertRule,
    actorId: UUID?,
  ): AlertEvalView {
    val (observed, detail) = observe(rule)
    val fired = matches(observed, rule.threshold, rule.comparison)
    val status = if (fired) "FIRED" else "OK"
    val saved =
      evalRepository.save(
        OpsAlertEval(
          hospitalId = rule.hospitalId,
          ruleId = rule.id!!,
          ruleCode = rule.code,
          metric = rule.metric,
          observedValue = observed.setScale(4, RoundingMode.HALF_UP),
          threshold = rule.threshold,
          comparison = rule.comparison,
          status = status,
          severity = rule.severity,
          detail = detail,
          evaluatedAt = Instant.now(),
        ).also { it.createdBy = actorId },
      )
    if (fired) {
      val fingerprint = "alert:${rule.id}"
      val existing =
        errorEventRepository.findAllByOrderByOccurredAtDesc().firstOrNull {
          it.fingerprint == fingerprint && it.status == "OPEN"
        }
      if (existing == null) {
        errorEventRepository.save(
          OpsErrorEvent(
            hospitalId = rule.hospitalId,
            source = "alert-evaluator",
            severity = rule.severity,
            message = "Alert ${rule.code} fired: ${rule.metric} ${rule.comparison} ${rule.threshold.toPlainString()} (observed ${observed.toPlainString()})",
            fingerprint = fingerprint,
            context = """{"ruleId":"${rule.id}","observed":"${observed.toPlainString()}","threshold":"${rule.threshold.toPlainString()}"}""",
            status = "OPEN",
            occurredAt = Instant.now(),
          ).also { it.createdBy = actorId },
        )
      }
    }
    return view(saved)
  }

  private fun observe(rule: OpsAlertRule): Pair<BigDecimal, String> {
    val metric = rule.metric.trim()
    val since = Instant.now().minusSeconds(rule.windowMinutes.toLong() * 60)
    when (metric.lowercase()) {
      "errors.open" -> {
        val count =
          if (rule.hospitalId == null) {
            jdbcTemplate.queryForObject("SELECT COUNT(*) FROM platform_ops.ops_error_event WHERE status = 'OPEN'", Long::class.java) ?: 0L
          } else {
            jdbcTemplate.queryForObject(
              "SELECT COUNT(*) FROM platform_ops.ops_error_event WHERE status = 'OPEN' AND (hospital_id = ? OR hospital_id IS NULL)",
              Long::class.java,
              rule.hospitalId,
            ) ?: 0L
          }
        return BigDecimal.valueOf(count) to "open error events=$count"
      }

      "errors.window" -> {
        val count =
          if (rule.hospitalId == null) {
            jdbcTemplate.queryForObject(
              "SELECT COUNT(*) FROM platform_ops.ops_error_event WHERE occurred_at >= ?",
              Long::class.java,
              Timestamp.from(since),
            ) ?: 0L
          } else {
            jdbcTemplate.queryForObject(
              "SELECT COUNT(*) FROM platform_ops.ops_error_event WHERE occurred_at >= ? AND (hospital_id = ? OR hospital_id IS NULL)",
              Long::class.java,
              Timestamp.from(since),
              rule.hospitalId,
            ) ?: 0L
          }
        return BigDecimal.valueOf(count) to "errors in ${rule.windowMinutes}m=$count"
      }
    }
    val name =
      when {
        metric.startsWith("counter:") -> metric.removePrefix("counter:")
        metric.startsWith("gauge:") -> metric.removePrefix("gauge:")
        metric.startsWith("timer:") -> metric.removePrefix("timer:")
        else -> metric
      }
    val meters = meterRegistry.meters.filter { it.id.name == name }
    val counter = meters.filterIsInstance<Counter>().firstOrNull()
    if (counter != null) return BigDecimal.valueOf(counter.count()) to "counter $name=${counter.count()}"
    val gauge = meters.filterIsInstance<Gauge>().firstOrNull()
    if (gauge != null) return BigDecimal.valueOf(gauge.value()) to "gauge $name=${gauge.value()}"
    val timer = meters.filterIsInstance<Timer>().firstOrNull()
    if (timer != null) return BigDecimal.valueOf(timer.count()) to "timer $name count=${timer.count()}"
    return BigDecimal.ZERO to "metric '$metric' not registered; observed 0"
  }

  @Transactional(readOnly = true)
  fun evaluations(hospitalId: UUID?): List<AlertEvalView> =
    evalRepository
      .findAllByOrderByEvaluatedAtDesc()
      .filter { visible(hospitalId, it.hospitalId) }
      .take(200)
      .map(::view)

  private fun view(entity: OpsAlertEval) =
    AlertEvalView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      ruleId = entity.ruleId,
      ruleCode = entity.ruleCode,
      metric = entity.metric,
      observedValue = entity.observedValue,
      threshold = entity.threshold,
      comparison = entity.comparison,
      status = entity.status,
      severity = entity.severity,
      detail = entity.detail,
      evaluatedAt = entity.evaluatedAt,
    )
}
