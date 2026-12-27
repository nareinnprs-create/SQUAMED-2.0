package com.squamed.core.journeyops.api

import com.squamed.core.journeyops.domain.JourneyOpsBottleneck
import com.squamed.core.journeyops.domain.JourneyOpsDefinition
import com.squamed.core.journeyops.domain.JourneyOpsEvent
import com.squamed.core.journeyops.domain.JourneyOpsRun
import com.squamed.core.journeyops.domain.JourneyOpsRunStep
import com.squamed.core.journeyops.domain.JourneyOpsStep
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class JourneyOpsDefinitionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val journeyCode: String,
  val name: String,
  val journeyType: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: JourneyOpsDefinition) =
      JourneyOpsDefinitionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        journeyCode = entity.journeyCode,
        name = entity.name,
        journeyType = entity.journeyType,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class JourneyOpsDefinitionRequest(
  val journeyCode: String? = null,
  val name: String? = null,
  val journeyType: String? = null,
)

data class JourneyOpsStepDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val journeyId: UUID?,
  val stepOrder: Int,
  val stepCode: String,
  val stepName: String,
  val routePath: String?,
  val roleScope: String?,
  val slaMinutes: Int?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: JourneyOpsStep) =
      JourneyOpsStepDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        journeyId = entity.journeyId,
        stepOrder = entity.stepOrder,
        stepCode = entity.stepCode,
        stepName = entity.stepName,
        routePath = entity.routePath,
        roleScope = entity.roleScope,
        slaMinutes = entity.slaMinutes,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class JourneyOpsStepRequest(
  val journeyId: UUID? = null,
  val stepOrder: Int? = null,
  val stepCode: String? = null,
  val stepName: String? = null,
  val routePath: String? = null,
  val roleScope: String? = null,
  val slaMinutes: Int? = null,
)

data class JourneyOpsRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val journeyId: UUID?,
  val patientId: UUID?,
  val encounterId: UUID?,
  val currentStepOrder: Int,
  val status: String,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: JourneyOpsRun) =
      JourneyOpsRunDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        journeyId = entity.journeyId,
        patientId = entity.patientId,
        encounterId = entity.encounterId,
        currentStepOrder = entity.currentStepOrder,
        status = entity.status,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class JourneyOpsRunRequest(
  val journeyId: UUID? = null,
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val currentStepOrder: Int? = null,
)

data class JourneyOpsRunStepDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val runId: UUID?,
  val stepId: UUID?,
  val status: String,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val completedBy: UUID?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: JourneyOpsRunStep) =
      JourneyOpsRunStepDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        runId = entity.runId,
        stepId = entity.stepId,
        status = entity.status,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        completedBy = entity.completedBy,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class JourneyOpsRunStepRequest(
  val runId: UUID? = null,
  val stepId: UUID? = null,
)

data class JourneyOpsEventDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val runId: UUID?,
  val eventType: String,
  val detail: String?,
  val occurredAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: JourneyOpsEvent) =
      JourneyOpsEventDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        runId = entity.runId,
        eventType = entity.eventType,
        detail = entity.detail,
        occurredAt = entity.occurredAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class JourneyOpsEventRequest(
  val runId: UUID? = null,
  val eventType: String? = null,
  val detail: String? = null,
)

data class JourneyOpsBottleneckDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val journeyId: UUID?,
  val stepCode: String,
  val avgMinutes: BigDecimal,
  val breachCount: Int,
  val status: String,
  val measuredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: JourneyOpsBottleneck) =
      JourneyOpsBottleneckDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        journeyId = entity.journeyId,
        stepCode = entity.stepCode,
        avgMinutes = entity.avgMinutes,
        breachCount = entity.breachCount,
        status = entity.status,
        measuredAt = entity.measuredAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class JourneyOpsBottleneckRequest(
  val journeyId: UUID? = null,
  val stepCode: String? = null,
  val avgMinutes: BigDecimal? = null,
  val breachCount: Int? = null,
)

data class JourneyOpsStatusRequest(
  val status: String? = null,
)
