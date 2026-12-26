package com.squamed.core.opsrunner.api

import com.squamed.core.opsrunner.domain.OpsRunnerCallback
import com.squamed.core.opsrunner.domain.OpsRunnerEvidence
import com.squamed.core.opsrunner.domain.OpsRunnerJob
import com.squamed.core.opsrunner.domain.OpsRunnerSchedule
import com.squamed.core.opsrunner.domain.OpsRunnerStep
import com.squamed.core.opsrunner.domain.OpsRunnerTarget
import java.time.Instant
import java.util.UUID

data class OpsRunnerTargetDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val targetCode: String,
  val name: String,
  val targetType: String,
  val endpointUrl: String?,
  val authRef: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OpsRunnerTarget) =
      OpsRunnerTargetDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        targetCode = entity.targetCode,
        name = entity.name,
        targetType = entity.targetType,
        endpointUrl = entity.endpointUrl,
        authRef = entity.authRef,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OpsRunnerTargetRequest(
  val targetCode: String? = null,
  val name: String? = null,
  val targetType: String? = null,
  val endpointUrl: String? = null,
  val authRef: String? = null,
)

data class OpsRunnerStatusRequest(
  val status: String? = null,
)

data class OpsRunnerJobDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val jobCode: String,
  val jobName: String,
  val targetId: UUID?,
  val jobType: String,
  val payloadJson: String?,
  val status: String,
  val requestedBy: UUID?,
  val requestedAt: Instant?,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OpsRunnerJob) =
      OpsRunnerJobDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        jobCode = entity.jobCode,
        jobName = entity.jobName,
        targetId = entity.targetId,
        jobType = entity.jobType,
        payloadJson = entity.payloadJson,
        status = entity.status,
        requestedBy = entity.requestedBy,
        requestedAt = entity.requestedAt,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OpsRunnerJobRequest(
  val jobCode: String? = null,
  val jobName: String? = null,
  val targetId: UUID? = null,
  val jobType: String? = null,
  val payloadJson: String? = null,
  val requestedBy: UUID? = null,
)

data class OpsRunnerStepDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val jobId: UUID?,
  val stepOrder: Int,
  val stepName: String,
  val status: String,
  val output: String?,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OpsRunnerStep) =
      OpsRunnerStepDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        jobId = entity.jobId,
        stepOrder = entity.stepOrder,
        stepName = entity.stepName,
        status = entity.status,
        output = entity.output,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OpsRunnerStepRequest(
  val jobId: UUID? = null,
  val stepOrder: Int? = null,
  val stepName: String? = null,
  val output: String? = null,
)

data class OpsRunnerCallbackDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val jobId: UUID?,
  val callbackRef: String?,
  val payload: String?,
  val status: String,
  val receivedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OpsRunnerCallback) =
      OpsRunnerCallbackDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        jobId = entity.jobId,
        callbackRef = entity.callbackRef,
        payload = entity.payload,
        status = entity.status,
        receivedAt = entity.receivedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OpsRunnerCallbackRequest(
  val jobId: UUID? = null,
  val callbackRef: String? = null,
  val payload: String? = null,
)

data class OpsRunnerScheduleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val jobCode: String,
  val cronExpr: String?,
  val status: String,
  val lastRunAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OpsRunnerSchedule) =
      OpsRunnerScheduleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        jobCode = entity.jobCode,
        cronExpr = entity.cronExpr,
        status = entity.status,
        lastRunAt = entity.lastRunAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OpsRunnerScheduleRequest(
  val jobCode: String? = null,
  val cronExpr: String? = null,
)

data class OpsRunnerEvidenceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val jobId: UUID?,
  val evidenceType: String,
  val evidenceRef: String?,
  val status: String,
  val attachedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OpsRunnerEvidence) =
      OpsRunnerEvidenceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        jobId = entity.jobId,
        evidenceType = entity.evidenceType,
        evidenceRef = entity.evidenceRef,
        status = entity.status,
        attachedAt = entity.attachedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OpsRunnerEvidenceRequest(
  val jobId: UUID? = null,
  val evidenceType: String? = null,
  val evidenceRef: String? = null,
)
