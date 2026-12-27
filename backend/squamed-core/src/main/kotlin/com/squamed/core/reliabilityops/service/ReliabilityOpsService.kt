package com.squamed.core.reliabilityops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.reliabilityops.api.ReliabilityOpsAlertEventDto
import com.squamed.core.reliabilityops.api.ReliabilityOpsAlertEventRequest
import com.squamed.core.reliabilityops.api.ReliabilityOpsAlertEventStatusRequest
import com.squamed.core.reliabilityops.api.ReliabilityOpsAlertRuleDto
import com.squamed.core.reliabilityops.api.ReliabilityOpsAlertRuleRequest
import com.squamed.core.reliabilityops.api.ReliabilityOpsBackupDto
import com.squamed.core.reliabilityops.api.ReliabilityOpsBackupRequest
import com.squamed.core.reliabilityops.api.ReliabilityOpsCircuitBreakerDto
import com.squamed.core.reliabilityops.api.ReliabilityOpsCircuitBreakerRequest
import com.squamed.core.reliabilityops.api.ReliabilityOpsOncallDto
import com.squamed.core.reliabilityops.api.ReliabilityOpsOncallRequest
import com.squamed.core.reliabilityops.api.ReliabilityOpsScriptDto
import com.squamed.core.reliabilityops.api.ReliabilityOpsScriptRequest
import com.squamed.core.reliabilityops.api.ReliabilityOpsSloDto
import com.squamed.core.reliabilityops.api.ReliabilityOpsSloRequest
import com.squamed.core.reliabilityops.api.ReliabilityOpsStatusRequest
import com.squamed.core.reliabilityops.api.ReliabilityOpsWorkerDto
import com.squamed.core.reliabilityops.api.ReliabilityOpsWorkerRequest
import com.squamed.core.reliabilityops.api.ReliabilityOpsWorkerStatusRequest
import com.squamed.core.reliabilityops.domain.ReliabilityOpsBackupDrAutomation
import com.squamed.core.reliabilityops.domain.ReliabilityOpsCircuitBreaker
import com.squamed.core.reliabilityops.domain.ReliabilityOpsLoadChaosScript
import com.squamed.core.reliabilityops.domain.ReliabilityOpsOncallContact
import com.squamed.core.reliabilityops.domain.ReliabilityOpsSloAlertEvent
import com.squamed.core.reliabilityops.domain.ReliabilityOpsSloAlertRule
import com.squamed.core.reliabilityops.domain.ReliabilityOpsSloDashboard
import com.squamed.core.reliabilityops.domain.ReliabilityOpsWorkerMonitor
import com.squamed.core.reliabilityops.repository.ReliabilityOpsBackupDrAutomationRepository
import com.squamed.core.reliabilityops.repository.ReliabilityOpsCircuitBreakerRepository
import com.squamed.core.reliabilityops.repository.ReliabilityOpsLoadChaosScriptRepository
import com.squamed.core.reliabilityops.repository.ReliabilityOpsOncallContactRepository
import com.squamed.core.reliabilityops.repository.ReliabilityOpsSloAlertEventRepository
import com.squamed.core.reliabilityops.repository.ReliabilityOpsSloAlertRuleRepository
import com.squamed.core.reliabilityops.repository.ReliabilityOpsSloDashboardRepository
import com.squamed.core.reliabilityops.repository.ReliabilityOpsWorkerMonitorRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class ReliabilityOpsService(
  private val sloRepository: ReliabilityOpsSloDashboardRepository,
  private val alertRuleRepository: ReliabilityOpsSloAlertRuleRepository,
  private val alertEventRepository: ReliabilityOpsSloAlertEventRepository,
  private val workerRepository: ReliabilityOpsWorkerMonitorRepository,
  private val circuitBreakerRepository: ReliabilityOpsCircuitBreakerRepository,
  private val backupRepository: ReliabilityOpsBackupDrAutomationRepository,
  private val scriptRepository: ReliabilityOpsLoadChaosScriptRepository,
  private val oncallRepository: ReliabilityOpsOncallContactRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val SLO_STATUSES = setOf("ACTIVE", "INACTIVE")
    val RULE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val RULE_SEVERITIES = setOf("INFO", "WARNING", "CRITICAL")
    val EVENT_STATUSES = setOf("OPEN", "ACKNOWLEDGED", "RESOLVED")
    val WORKER_STATUSES = setOf("HEALTHY", "DEGRADED", "STOPPED")
    val BREAKER_STATES = setOf("CLOSED", "OPEN", "HALF_OPEN")
    val BACKUP_STATUSES = setOf("ACTIVE", "PAUSED")
    val SCRIPT_TYPES = setOf("LOAD", "SOAK", "CHAOS", "DR")
    val SCRIPT_STATUSES = setOf("READY", "RUNNING", "PASSED", "FAILED")
    val ONCALL_STATUSES = setOf("ACTIVE", "INACTIVE")
    private val HUNDRED = BigDecimal("100")
  }

  // --- SLOs ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun slos(
    hospitalId: UUID,
    status: String?,
    serviceName: String?,
  ): List<ReliabilityOpsSloDto> {
    val st = normalize(status)
    if (st != null) require(st in SLO_STATUSES) { "RELIABILITYOPS_SLO_STATUS_INVALID" }
    val service = serviceName?.trim()?.ifEmpty { null }
    return sloRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { service == null || it.serviceName.equals(service, ignoreCase = true) }
      .map { ReliabilityOpsSloDto.from(it) }
  }

  @Transactional
  fun createSlo(
    hospitalId: UUID,
    req: ReliabilityOpsSloRequest,
  ): ReliabilityOpsSloDto {
    val sloCode = required(req.sloCode, 60, "RELIABILITYOPS_SLO_CODE_INVALID")
    val name = required(req.name, 160, "RELIABILITYOPS_SLO_NAME_INVALID")
    val serviceName = required(req.serviceName, 120, "RELIABILITYOPS_SLO_SERVICE_INVALID")
    val targetPct = pct(req.targetPct, "RELIABILITYOPS_SLO_TARGET_INVALID")
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in SLO_STATUSES) { "RELIABILITYOPS_SLO_STATUS_INVALID" }
    return ReliabilityOpsSloDto.from(
      sloRepository.save(
        ReliabilityOpsSloDashboard(
          hospitalId = hospitalId,
          sloCode = sloCode,
          name = name,
          serviceName = serviceName,
          targetPct = targetPct,
          status = status,
        ),
      ),
    )
  }

  @Transactional
  fun updateSloStatus(
    id: UUID,
    hospitalId: UUID,
    req: ReliabilityOpsStatusRequest,
  ): ReliabilityOpsSloDto {
    val status = normalize(req.status).orEmpty()
    require(status in SLO_STATUSES) { "RELIABILITYOPS_SLO_STATUS_INVALID" }
    val slo = sloRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RELIABILITYOPS_SLO_NOT_FOUND")
    slo.status = status
    return ReliabilityOpsSloDto.from(sloRepository.save(slo))
  }

  // --- Alert rules ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun alertRules(
    hospitalId: UUID,
    status: String?,
    severity: String?,
    sloId: UUID?,
  ): List<ReliabilityOpsAlertRuleDto> {
    val st = normalize(status)
    if (st != null) require(st in RULE_STATUSES) { "RELIABILITYOPS_RULE_STATUS_INVALID" }
    val sev = normalize(severity)
    if (sev != null) require(sev in RULE_SEVERITIES) { "RELIABILITYOPS_RULE_SEVERITY_INVALID" }
    return alertRuleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { sev == null || it.severity == sev }
      .filter { sloId == null || it.sloId == sloId }
      .map { ReliabilityOpsAlertRuleDto.from(it) }
  }

  @Transactional
  fun createAlertRule(
    hospitalId: UUID,
    req: ReliabilityOpsAlertRuleRequest,
  ): ReliabilityOpsAlertRuleDto {
    val ruleName = required(req.ruleName, 160, "RELIABILITYOPS_RULE_NAME_INVALID")
    val thresholdPct = pct(req.thresholdPct, "RELIABILITYOPS_RULE_THRESHOLD_INVALID")
    val severity = normalize(req.severity) ?: "WARNING"
    require(severity in RULE_SEVERITIES) { "RELIABILITYOPS_RULE_SEVERITY_INVALID" }
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in RULE_STATUSES) { "RELIABILITYOPS_RULE_STATUS_INVALID" }
    req.sloId?.let { sloId ->
      sloRepository.findByIdAndHospitalId(sloId, hospitalId) ?: throw IllegalArgumentException("RELIABILITYOPS_SLO_NOT_FOUND")
    }
    return ReliabilityOpsAlertRuleDto.from(
      alertRuleRepository.save(
        ReliabilityOpsSloAlertRule(
          hospitalId = hospitalId,
          sloId = req.sloId,
          ruleName = ruleName,
          thresholdPct = thresholdPct,
          severity = severity,
          status = status,
        ),
      ),
    )
  }

  @Transactional
  fun updateAlertRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: ReliabilityOpsStatusRequest,
  ): ReliabilityOpsAlertRuleDto {
    val status = normalize(req.status).orEmpty()
    require(status in RULE_STATUSES) { "RELIABILITYOPS_RULE_STATUS_INVALID" }
    val rule = alertRuleRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RELIABILITYOPS_RULE_NOT_FOUND")
    rule.status = status
    return ReliabilityOpsAlertRuleDto.from(alertRuleRepository.save(rule))
  }

  // --- Alert events --------------------------------------------------------
  @Transactional(readOnly = true)
  fun alertEvents(
    hospitalId: UUID,
    status: String?,
    ruleId: UUID?,
  ): List<ReliabilityOpsAlertEventDto> {
    val st = normalize(status)
    if (st != null) require(st in EVENT_STATUSES) { "RELIABILITYOPS_EVENT_STATUS_INVALID" }
    return alertEventRepository
      .findByHospitalIdOrderByTriggeredAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { ruleId == null || it.ruleId == ruleId }
      .map { ReliabilityOpsAlertEventDto.from(it) }
  }

  @Transactional
  fun createAlertEvent(
    hospitalId: UUID,
    req: ReliabilityOpsAlertEventRequest,
  ): ReliabilityOpsAlertEventDto {
    val observedPct = pct(req.observedPct, "RELIABILITYOPS_EVENT_OBSERVED_INVALID")
    req.ruleId?.let { ruleId ->
      alertRuleRepository.findByIdAndHospitalId(ruleId, hospitalId) ?: throw IllegalArgumentException("RELIABILITYOPS_RULE_NOT_FOUND")
    }
    val saved =
      alertEventRepository.save(
        ReliabilityOpsSloAlertEvent(
          hospitalId = hospitalId,
          ruleId = req.ruleId,
          observedPct = observedPct,
          status = "OPEN",
          triggeredAt = req.triggeredAt ?: Instant.now(),
        ),
      )
    publishEvent(saved)
    return ReliabilityOpsAlertEventDto.from(saved)
  }

  @Transactional
  fun updateAlertEventStatus(
    id: UUID,
    hospitalId: UUID,
    req: ReliabilityOpsAlertEventStatusRequest,
  ): ReliabilityOpsAlertEventDto {
    val status = normalize(req.status).orEmpty()
    require(status in EVENT_STATUSES) { "RELIABILITYOPS_EVENT_STATUS_INVALID" }
    val event = alertEventRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RELIABILITYOPS_EVENT_NOT_FOUND")
    val wasOpen = event.status == "OPEN"
    event.status = status
    when (status) {
      "ACKNOWLEDGED" -> {
        if (event.acknowledgedAt == null) event.acknowledgedAt = Instant.now()
        req.acknowledgedBy?.let { event.acknowledgedBy = it }
      }

      "RESOLVED" -> {
        if (event.acknowledgedAt == null) event.acknowledgedAt = Instant.now()
        req.acknowledgedBy?.let { event.acknowledgedBy = it }
      }
    }
    val saved = alertEventRepository.save(event)
    if (status == "OPEN" && !wasOpen) publishEvent(saved)
    return ReliabilityOpsAlertEventDto.from(saved)
  }

  private fun publishEvent(event: ReliabilityOpsSloAlertEvent) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "reliabilityops.alert_triggered",
        occurredAt = Instant.now(),
        source = "reliabilityops",
        entityType = "slo_alert_event",
        entityId = event.id,
        hospitalId = event.hospitalId,
        payload =
          mapOf(
            "alertEventId" to event.id,
            "ruleId" to event.ruleId,
            "observedPct" to event.observedPct,
            "status" to event.status,
            "triggeredAt" to event.triggeredAt,
          ),
      ),
    )
  }

  // --- Workers -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun workers(
    hospitalId: UUID,
    status: String?,
  ): List<ReliabilityOpsWorkerDto> {
    val st = normalize(status)
    if (st != null) require(st in WORKER_STATUSES) { "RELIABILITYOPS_WORKER_STATUS_INVALID" }
    return workerRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ReliabilityOpsWorkerDto.from(it) }
  }

  @Transactional
  fun createWorker(
    hospitalId: UUID,
    req: ReliabilityOpsWorkerRequest,
  ): ReliabilityOpsWorkerDto {
    val workerName = required(req.workerName, 160, "RELIABILITYOPS_WORKER_NAME_INVALID")
    val queueDepth = req.queueDepth ?: 0
    require(queueDepth >= 0) { "RELIABILITYOPS_WORKER_QUEUE_INVALID" }
    val status = normalize(req.status) ?: "HEALTHY"
    require(status in WORKER_STATUSES) { "RELIABILITYOPS_WORKER_STATUS_INVALID" }
    val saved =
      workerRepository.save(
        ReliabilityOpsWorkerMonitor(
          hospitalId = hospitalId,
          workerName = workerName,
          lastHeartbeatAt = req.lastHeartbeatAt,
          queueDepth = queueDepth,
          status = status,
        ),
      )
    if (status == "DEGRADED") publishWorkerDegraded(saved)
    return ReliabilityOpsWorkerDto.from(saved)
  }

  @Transactional
  fun updateWorkerStatus(
    id: UUID,
    hospitalId: UUID,
    req: ReliabilityOpsWorkerStatusRequest,
  ): ReliabilityOpsWorkerDto {
    val status = normalize(req.status).orEmpty()
    require(status in WORKER_STATUSES) { "RELIABILITYOPS_WORKER_STATUS_INVALID" }
    val worker = workerRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RELIABILITYOPS_WORKER_NOT_FOUND")
    req.queueDepth?.let {
      require(it >= 0) { "RELIABILITYOPS_WORKER_QUEUE_INVALID" }
      worker.queueDepth = it
    }
    req.lastHeartbeatAt?.let { worker.lastHeartbeatAt = it }
    val wasDegraded = worker.status == "DEGRADED"
    worker.status = status
    val saved = workerRepository.save(worker)
    if (status == "DEGRADED" && !wasDegraded) publishWorkerDegraded(saved)
    return ReliabilityOpsWorkerDto.from(saved)
  }

  private fun publishWorkerDegraded(worker: ReliabilityOpsWorkerMonitor) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "reliabilityops.worker_degraded",
        occurredAt = Instant.now(),
        source = "reliabilityops",
        entityType = "worker_monitor",
        entityId = worker.id,
        hospitalId = worker.hospitalId,
        payload =
          mapOf(
            "workerId" to worker.id,
            "workerName" to worker.workerName,
            "queueDepth" to worker.queueDepth,
            "status" to worker.status,
          ),
      ),
    )
  }

  // --- Circuit breakers ----------------------------------------------------
  @Transactional(readOnly = true)
  fun circuitBreakers(
    hospitalId: UUID,
    state: String?,
  ): List<ReliabilityOpsCircuitBreakerDto> {
    val st = normalize(state)
    if (st != null) require(st in BREAKER_STATES) { "RELIABILITYOPS_BREAKER_STATE_INVALID" }
    return circuitBreakerRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.state == st }
      .map { ReliabilityOpsCircuitBreakerDto.from(it) }
  }

  @Transactional
  fun createCircuitBreaker(
    hospitalId: UUID,
    req: ReliabilityOpsCircuitBreakerRequest,
  ): ReliabilityOpsCircuitBreakerDto {
    val dependencyName = required(req.dependencyName, 160, "RELIABILITYOPS_BREAKER_DEPENDENCY_INVALID")
    val threshold = req.failureThreshold ?: 5
    require(threshold > 0) { "RELIABILITYOPS_BREAKER_THRESHOLD_INVALID" }
    val state = normalize(req.state) ?: "CLOSED"
    require(state in BREAKER_STATES) { "RELIABILITYOPS_BREAKER_STATE_INVALID" }
    val saved =
      circuitBreakerRepository.save(
        ReliabilityOpsCircuitBreaker(
          hospitalId = hospitalId,
          dependencyName = dependencyName,
          failureThreshold = threshold,
          state = state,
        ),
      )
    if (state == "OPEN") publishBreakerOpened(saved)
    return ReliabilityOpsCircuitBreakerDto.from(saved)
  }

  @Transactional
  fun updateCircuitBreakerStatus(
    id: UUID,
    hospitalId: UUID,
    req: ReliabilityOpsStatusRequest,
  ): ReliabilityOpsCircuitBreakerDto {
    val state = normalize(req.status).orEmpty()
    require(state in BREAKER_STATES) { "RELIABILITYOPS_BREAKER_STATE_INVALID" }
    val breaker = circuitBreakerRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RELIABILITYOPS_BREAKER_NOT_FOUND")
    val wasOpen = breaker.state == "OPEN"
    breaker.state = state
    val saved = circuitBreakerRepository.save(breaker)
    if (state == "OPEN" && !wasOpen) publishBreakerOpened(saved)
    return ReliabilityOpsCircuitBreakerDto.from(saved)
  }

  private fun publishBreakerOpened(breaker: ReliabilityOpsCircuitBreaker) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "reliabilityops.breaker_opened",
        occurredAt = Instant.now(),
        source = "reliabilityops",
        entityType = "circuit_breaker",
        entityId = breaker.id,
        hospitalId = breaker.hospitalId,
        payload =
          mapOf(
            "breakerId" to breaker.id,
            "dependencyName" to breaker.dependencyName,
            "failureThreshold" to breaker.failureThreshold,
            "state" to breaker.state,
          ),
      ),
    )
  }

  // --- Backup / DR automation ----------------------------------------------
  @Transactional(readOnly = true)
  fun backupAutomation(
    hospitalId: UUID,
    status: String?,
  ): List<ReliabilityOpsBackupDto> {
    val st = normalize(status)
    if (st != null) require(st in BACKUP_STATUSES) { "RELIABILITYOPS_BACKUP_STATUS_INVALID" }
    return backupRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ReliabilityOpsBackupDto.from(it) }
  }

  @Transactional
  fun createBackupJob(
    hospitalId: UUID,
    req: ReliabilityOpsBackupRequest,
  ): ReliabilityOpsBackupDto {
    val jobName = required(req.jobName, 160, "RELIABILITYOPS_BACKUP_JOB_INVALID")
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in BACKUP_STATUSES) { "RELIABILITYOPS_BACKUP_STATUS_INVALID" }
    val scheduleCron =
      req.scheduleCron
        ?.trim()
        ?.take(80)
        ?.ifEmpty { null }
    return ReliabilityOpsBackupDto.from(
      backupRepository.save(
        ReliabilityOpsBackupDrAutomation(
          hospitalId = hospitalId,
          jobName = jobName,
          scheduleCron = scheduleCron,
          lastRunStatus =
            req.lastRunStatus
              ?.trim()
              ?.take(20)
              ?.ifEmpty { null },
          lastRunAt = req.lastRunAt,
          status = status,
        ),
      ),
    )
  }

  @Transactional
  fun updateBackupJobStatus(
    id: UUID,
    hospitalId: UUID,
    req: ReliabilityOpsStatusRequest,
  ): ReliabilityOpsBackupDto {
    val status = normalize(req.status).orEmpty()
    require(status in BACKUP_STATUSES) { "RELIABILITYOPS_BACKUP_STATUS_INVALID" }
    val job = backupRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RELIABILITYOPS_BACKUP_NOT_FOUND")
    job.status = status
    return ReliabilityOpsBackupDto.from(backupRepository.save(job))
  }

  // --- Load & chaos scripts ------------------------------------------------
  @Transactional(readOnly = true)
  fun scripts(
    hospitalId: UUID,
    scriptType: String?,
    status: String?,
  ): List<ReliabilityOpsScriptDto> {
    val type = normalize(scriptType)
    if (type != null) require(type in SCRIPT_TYPES) { "RELIABILITYOPS_SCRIPT_TYPE_INVALID" }
    val st = normalize(status)
    if (st != null) require(st in SCRIPT_STATUSES) { "RELIABILITYOPS_SCRIPT_STATUS_INVALID" }
    return scriptRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { type == null || it.scriptType == type }
      .filter { st == null || it.status == st }
      .map { ReliabilityOpsScriptDto.from(it) }
  }

  @Transactional
  fun createScript(
    hospitalId: UUID,
    req: ReliabilityOpsScriptRequest,
  ): ReliabilityOpsScriptDto {
    val scriptName = required(req.scriptName, 160, "RELIABILITYOPS_SCRIPT_NAME_INVALID")
    val scriptType = normalize(req.scriptType).orEmpty()
    require(scriptType in SCRIPT_TYPES) { "RELIABILITYOPS_SCRIPT_TYPE_INVALID" }
    val status = normalize(req.status) ?: "READY"
    require(status in SCRIPT_STATUSES) { "RELIABILITYOPS_SCRIPT_STATUS_INVALID" }
    return ReliabilityOpsScriptDto.from(
      scriptRepository.save(
        ReliabilityOpsLoadChaosScript(
          hospitalId = hospitalId,
          scriptName = scriptName,
          scriptType = scriptType,
          status = status,
        ),
      ),
    )
  }

  @Transactional
  fun updateScriptStatus(
    id: UUID,
    hospitalId: UUID,
    req: ReliabilityOpsStatusRequest,
  ): ReliabilityOpsScriptDto {
    val status = normalize(req.status).orEmpty()
    require(status in SCRIPT_STATUSES) { "RELIABILITYOPS_SCRIPT_STATUS_INVALID" }
    val script = scriptRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RELIABILITYOPS_SCRIPT_NOT_FOUND")
    script.status = status
    if (status in setOf("RUNNING", "PASSED", "FAILED")) script.lastRunAt = Instant.now()
    return ReliabilityOpsScriptDto.from(scriptRepository.save(script))
  }

  // --- On-call contacts ----------------------------------------------------
  @Transactional(readOnly = true)
  fun oncallContacts(
    hospitalId: UUID,
    status: String?,
    roleCode: String?,
  ): List<ReliabilityOpsOncallDto> {
    val st = normalize(status)
    if (st != null) require(st in ONCALL_STATUSES) { "RELIABILITYOPS_ONCALL_STATUS_INVALID" }
    val role = roleCode?.trim()?.ifEmpty { null }
    return oncallRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { role == null || it.roleCode.equals(role, ignoreCase = true) }
      .map { ReliabilityOpsOncallDto.from(it) }
  }

  @Transactional
  fun createOncallContact(
    hospitalId: UUID,
    req: ReliabilityOpsOncallRequest,
  ): ReliabilityOpsOncallDto {
    val roleCode = required(req.roleCode, 60, "RELIABILITYOPS_ONCALL_ROLE_INVALID")
    val contactName = required(req.contactName, 160, "RELIABILITYOPS_ONCALL_NAME_INVALID")
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in ONCALL_STATUSES) { "RELIABILITYOPS_ONCALL_STATUS_INVALID" }
    return ReliabilityOpsOncallDto.from(
      oncallRepository.save(
        ReliabilityOpsOncallContact(
          hospitalId = hospitalId,
          roleCode = roleCode,
          contactName = contactName,
          channel =
            req.channel
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          status = status,
        ),
      ),
    )
  }

  @Transactional
  fun updateOncallStatus(
    id: UUID,
    hospitalId: UUID,
    req: ReliabilityOpsStatusRequest,
  ): ReliabilityOpsOncallDto {
    val status = normalize(req.status).orEmpty()
    require(status in ONCALL_STATUSES) { "RELIABILITYOPS_ONCALL_STATUS_INVALID" }
    val contact = oncallRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RELIABILITYOPS_ONCALL_NOT_FOUND")
    contact.status = status
    return ReliabilityOpsOncallDto.from(oncallRepository.save(contact))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val slos = sloRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val rules = alertRuleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val events = alertEventRepository.findByHospitalIdOrderByTriggeredAtDesc(hospitalId)
    val workers = workerRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val breakers = circuitBreakerRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val backups = backupRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val scripts = scriptRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val oncall = oncallRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeSlos" to slos.count { it.status == "ACTIVE" },
      "activeAlertRules" to rules.count { it.status == "ACTIVE" },
      "openAlertEvents" to events.count { it.status == "OPEN" },
      "degradedWorkers" to workers.count { it.status == "DEGRADED" || it.status == "STOPPED" },
      "openBreakers" to breakers.count { it.state == "OPEN" || it.state == "HALF_OPEN" },
      "activeBackupJobs" to backups.count { it.status == "ACTIVE" },
      "scriptsReady" to scripts.count { it.status == "READY" || it.status == "PASSED" },
      "activeOncall" to oncall.count { it.status == "ACTIVE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun required(
    value: String?,
    maxLength: Int,
    code: String,
  ): String {
    val trimmed = value?.trim().orEmpty()
    require(trimmed.isNotEmpty() && trimmed.length <= maxLength) { code }
    return trimmed
  }

  private fun pct(
    value: BigDecimal?,
    code: String,
  ): BigDecimal {
    val pct = value ?: throw IllegalArgumentException(code)
    require(pct >= BigDecimal.ZERO && pct <= HUNDRED) { code }
    return pct
  }
}
