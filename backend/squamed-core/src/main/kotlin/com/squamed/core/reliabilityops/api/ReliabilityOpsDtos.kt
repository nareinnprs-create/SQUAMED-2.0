package com.squamed.core.reliabilityops.api

import com.squamed.core.reliabilityops.domain.ReliabilityOpsBackupDrAutomation
import com.squamed.core.reliabilityops.domain.ReliabilityOpsCircuitBreaker
import com.squamed.core.reliabilityops.domain.ReliabilityOpsLoadChaosScript
import com.squamed.core.reliabilityops.domain.ReliabilityOpsOncallContact
import com.squamed.core.reliabilityops.domain.ReliabilityOpsSloAlertEvent
import com.squamed.core.reliabilityops.domain.ReliabilityOpsSloAlertRule
import com.squamed.core.reliabilityops.domain.ReliabilityOpsSloDashboard
import com.squamed.core.reliabilityops.domain.ReliabilityOpsWorkerMonitor
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class ReliabilityOpsSloDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val sloCode: String,
  val name: String,
  val serviceName: String,
  val targetPct: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ReliabilityOpsSloDashboard) =
      ReliabilityOpsSloDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        sloCode = entity.sloCode,
        name = entity.name,
        serviceName = entity.serviceName,
        targetPct = entity.targetPct,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ReliabilityOpsSloRequest(
  val sloCode: String? = null,
  val name: String? = null,
  val serviceName: String? = null,
  val targetPct: BigDecimal? = null,
  val status: String? = null,
)

data class ReliabilityOpsAlertRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val sloId: UUID?,
  val ruleName: String,
  val thresholdPct: BigDecimal,
  val severity: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ReliabilityOpsSloAlertRule) =
      ReliabilityOpsAlertRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        sloId = entity.sloId,
        ruleName = entity.ruleName,
        thresholdPct = entity.thresholdPct,
        severity = entity.severity,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ReliabilityOpsAlertRuleRequest(
  val sloId: UUID? = null,
  val ruleName: String? = null,
  val thresholdPct: BigDecimal? = null,
  val severity: String? = null,
  val status: String? = null,
)

data class ReliabilityOpsAlertEventDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleId: UUID?,
  val observedPct: BigDecimal,
  val status: String,
  val triggeredAt: Instant?,
  val acknowledgedBy: UUID?,
  val acknowledgedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ReliabilityOpsSloAlertEvent) =
      ReliabilityOpsAlertEventDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ruleId = entity.ruleId,
        observedPct = entity.observedPct,
        status = entity.status,
        triggeredAt = entity.triggeredAt,
        acknowledgedBy = entity.acknowledgedBy,
        acknowledgedAt = entity.acknowledgedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ReliabilityOpsAlertEventRequest(
  val ruleId: UUID? = null,
  val observedPct: BigDecimal? = null,
  val triggeredAt: Instant? = null,
)

data class ReliabilityOpsAlertEventStatusRequest(
  val status: String? = null,
  val acknowledgedBy: UUID? = null,
)

data class ReliabilityOpsWorkerDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val workerName: String,
  val lastHeartbeatAt: Instant?,
  val queueDepth: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ReliabilityOpsWorkerMonitor) =
      ReliabilityOpsWorkerDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        workerName = entity.workerName,
        lastHeartbeatAt = entity.lastHeartbeatAt,
        queueDepth = entity.queueDepth,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ReliabilityOpsWorkerRequest(
  val workerName: String? = null,
  val lastHeartbeatAt: Instant? = null,
  val queueDepth: Int? = null,
  val status: String? = null,
)

data class ReliabilityOpsWorkerStatusRequest(
  val status: String? = null,
  val queueDepth: Int? = null,
  val lastHeartbeatAt: Instant? = null,
)

data class ReliabilityOpsCircuitBreakerDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val dependencyName: String,
  val failureThreshold: Int,
  val state: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ReliabilityOpsCircuitBreaker) =
      ReliabilityOpsCircuitBreakerDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        dependencyName = entity.dependencyName,
        failureThreshold = entity.failureThreshold,
        state = entity.state,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ReliabilityOpsCircuitBreakerRequest(
  val dependencyName: String? = null,
  val failureThreshold: Int? = null,
  val state: String? = null,
)

data class ReliabilityOpsBackupDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val jobName: String,
  val scheduleCron: String?,
  val lastRunStatus: String?,
  val lastRunAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ReliabilityOpsBackupDrAutomation) =
      ReliabilityOpsBackupDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        jobName = entity.jobName,
        scheduleCron = entity.scheduleCron,
        lastRunStatus = entity.lastRunStatus,
        lastRunAt = entity.lastRunAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ReliabilityOpsBackupRequest(
  val jobName: String? = null,
  val scheduleCron: String? = null,
  val lastRunStatus: String? = null,
  val lastRunAt: Instant? = null,
  val status: String? = null,
)

data class ReliabilityOpsScriptDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val scriptName: String,
  val scriptType: String,
  val status: String,
  val lastRunAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ReliabilityOpsLoadChaosScript) =
      ReliabilityOpsScriptDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        scriptName = entity.scriptName,
        scriptType = entity.scriptType,
        status = entity.status,
        lastRunAt = entity.lastRunAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ReliabilityOpsScriptRequest(
  val scriptName: String? = null,
  val scriptType: String? = null,
  val status: String? = null,
)

data class ReliabilityOpsOncallDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val roleCode: String,
  val contactName: String,
  val channel: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ReliabilityOpsOncallContact) =
      ReliabilityOpsOncallDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        roleCode = entity.roleCode,
        contactName = entity.contactName,
        channel = entity.channel,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ReliabilityOpsOncallRequest(
  val roleCode: String? = null,
  val contactName: String? = null,
  val channel: String? = null,
  val status: String? = null,
)

data class ReliabilityOpsStatusRequest(
  val status: String? = null,
)
