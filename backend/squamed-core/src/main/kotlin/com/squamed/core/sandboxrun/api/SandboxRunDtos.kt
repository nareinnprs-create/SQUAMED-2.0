package com.squamed.core.sandboxrun.api

import com.squamed.core.sandboxrun.domain.SandboxRunCertificate
import com.squamed.core.sandboxrun.domain.SandboxRunEndpoint
import com.squamed.core.sandboxrun.domain.SandboxRunEvidence
import com.squamed.core.sandboxrun.domain.SandboxRunSchedule
import com.squamed.core.sandboxrun.domain.SandboxRunTestCase
import com.squamed.core.sandboxrun.domain.SandboxRunTestRun
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class SandboxRunEndpointDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val endpointCode: String,
  val name: String,
  val baseUrl: String?,
  val authRef: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SandboxRunEndpoint) =
      SandboxRunEndpointDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        endpointCode = entity.endpointCode,
        name = entity.name,
        baseUrl = entity.baseUrl,
        authRef = entity.authRef,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SandboxRunEndpointRequest(
  val endpointCode: String? = null,
  val name: String? = null,
  val baseUrl: String? = null,
  val authRef: String? = null,
  val status: String? = null,
)

data class SandboxRunCaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseCode: String,
  val name: String,
  val endpointId: UUID?,
  val method: String,
  val path: String?,
  val requestBody: String?,
  val expectedStatus: Int?,
  val assertionsJson: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SandboxRunTestCase) =
      SandboxRunCaseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseCode = entity.caseCode,
        name = entity.name,
        endpointId = entity.endpointId,
        method = entity.method,
        path = entity.path,
        requestBody = entity.requestBody,
        expectedStatus = entity.expectedStatus,
        assertionsJson = entity.assertionsJson,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SandboxRunCaseRequest(
  val caseCode: String? = null,
  val name: String? = null,
  val endpointId: UUID? = null,
  val method: String? = null,
  val path: String? = null,
  val requestBody: String? = null,
  val expectedStatus: Int? = null,
  val assertionsJson: String? = null,
  val status: String? = null,
)

data class SandboxRunTestRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val status: String,
  val actualStatus: Int?,
  val responseBody: String?,
  val durationMs: Int?,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SandboxRunTestRun) =
      SandboxRunTestRunDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseId = entity.caseId,
        status = entity.status,
        actualStatus = entity.actualStatus,
        responseBody = entity.responseBody,
        durationMs = entity.durationMs,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SandboxRunTestRunRequest(
  val caseId: UUID? = null,
)

data class SandboxRunEvidenceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val runId: UUID?,
  val evidenceRef: String?,
  val status: String,
  val attachedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SandboxRunEvidence) =
      SandboxRunEvidenceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        runId = entity.runId,
        evidenceRef = entity.evidenceRef,
        status = entity.status,
        attachedAt = entity.attachedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SandboxRunEvidenceRequest(
  val runId: UUID? = null,
  val evidenceRef: String? = null,
  val status: String? = null,
)

data class SandboxRunScheduleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val suiteCode: String,
  val cronExpr: String?,
  val status: String,
  val lastRunAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SandboxRunSchedule) =
      SandboxRunScheduleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        suiteCode = entity.suiteCode,
        cronExpr = entity.cronExpr,
        status = entity.status,
        lastRunAt = entity.lastRunAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SandboxRunScheduleRequest(
  val suiteCode: String? = null,
  val cronExpr: String? = null,
  val status: String? = null,
)

data class SandboxRunCertificateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val suiteCode: String,
  val certificateRef: String?,
  val validUntil: LocalDate?,
  val status: String,
  val issuedBy: UUID?,
  val issuedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SandboxRunCertificate) =
      SandboxRunCertificateDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        suiteCode = entity.suiteCode,
        certificateRef = entity.certificateRef,
        validUntil = entity.validUntil,
        status = entity.status,
        issuedBy = entity.issuedBy,
        issuedAt = entity.issuedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SandboxRunCertificateRequest(
  val suiteCode: String? = null,
  val certificateRef: String? = null,
  val validUntil: LocalDate? = null,
  val status: String? = null,
  val issuedBy: UUID? = null,
)

data class SandboxRunStatusRequest(
  val status: String? = null,
)
