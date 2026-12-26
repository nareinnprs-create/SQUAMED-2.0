package com.squamed.core.secconsole.api

import com.squamed.core.secconsole.domain.SecConsoleBreakGlassReview
import com.squamed.core.secconsole.domain.SecConsoleDdosEvent
import com.squamed.core.secconsole.domain.SecConsoleForensicsCase
import com.squamed.core.secconsole.domain.SecConsoleKeyRotation
import com.squamed.core.secconsole.domain.SecConsolePamApproval
import com.squamed.core.secconsole.domain.SecConsoleRedTeamFinding
import com.squamed.core.secconsole.domain.SecConsoleSbomScan
import com.squamed.core.secconsole.domain.SecConsoleSiemAlert
import com.squamed.core.secconsole.domain.SecConsoleSocTicket
import com.squamed.core.secconsole.domain.SecConsoleTenantIsolationCheck
import com.squamed.core.secconsole.domain.SecConsoleVulnerabilityScan
import com.squamed.core.secconsole.domain.SecConsoleWafPolicy
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class SecConsoleSiemAlertDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val source: String,
  val severity: String,
  val alertType: String,
  val status: String,
  val occurredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SecConsoleSiemAlert) =
      SecConsoleSiemAlertDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        source = entity.source,
        severity = entity.severity,
        alertType = entity.alertType,
        status = entity.status,
        occurredAt = entity.occurredAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SecConsoleSiemAlertRequest(
  val source: String? = null,
  val severity: String? = null,
  val alertType: String? = null,
  val occurredAt: Instant? = null,
)

data class SecConsoleSiemAlertStatusRequest(
  val status: String? = null,
)

data class SecConsoleSocTicketDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val title: String,
  val severity: String,
  val assignedTo: UUID?,
  val status: String,
  val openedAt: Instant?,
  val closedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SecConsoleSocTicket) =
      SecConsoleSocTicketDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        title = entity.title,
        severity = entity.severity,
        assignedTo = entity.assignedTo,
        status = entity.status,
        openedAt = entity.openedAt,
        closedAt = entity.closedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SecConsoleSocTicketRequest(
  val title: String? = null,
  val severity: String? = null,
  val assignedTo: UUID? = null,
  val openedAt: Instant? = null,
)

data class SecConsoleSocTicketStatusRequest(
  val status: String? = null,
  val assignedTo: UUID? = null,
)

data class SecConsoleWafPolicyDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val policyName: String,
  val ruleExpression: String?,
  val action: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SecConsoleWafPolicy) =
      SecConsoleWafPolicyDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        policyName = entity.policyName,
        ruleExpression = entity.ruleExpression,
        action = entity.action,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SecConsoleWafPolicyRequest(
  val policyName: String? = null,
  val ruleExpression: String? = null,
  val action: String? = null,
  val status: String? = null,
)

data class SecConsoleWafPolicyStatusRequest(
  val status: String? = null,
)

data class SecConsoleDdosEventDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val sourceIp: String?,
  val peakRps: Int?,
  val mitigation: String?,
  val status: String,
  val occurredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SecConsoleDdosEvent) =
      SecConsoleDdosEventDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        sourceIp = entity.sourceIp,
        peakRps = entity.peakRps,
        mitigation = entity.mitigation,
        status = entity.status,
        occurredAt = entity.occurredAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SecConsoleDdosEventRequest(
  val sourceIp: String? = null,
  val peakRps: Int? = null,
  val mitigation: String? = null,
  val status: String? = null,
  val occurredAt: Instant? = null,
)

data class SecConsoleDdosEventStatusRequest(
  val status: String? = null,
)

data class SecConsolePamApprovalDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val resourceName: String,
  val reason: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SecConsolePamApproval) =
      SecConsolePamApprovalDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        resourceName = entity.resourceName,
        reason = entity.reason,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SecConsolePamApprovalRequest(
  val userId: UUID? = null,
  val resourceName: String? = null,
  val reason: String? = null,
)

data class SecConsolePamApprovalStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
)

data class SecConsoleBreakGlassReviewDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val breakGlassRef: String,
  val reviewer: String?,
  val status: String,
  val reviewedAt: Instant?,
  val findings: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SecConsoleBreakGlassReview) =
      SecConsoleBreakGlassReviewDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        breakGlassRef = entity.breakGlassRef,
        reviewer = entity.reviewer,
        status = entity.status,
        reviewedAt = entity.reviewedAt,
        findings = entity.findings,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SecConsoleBreakGlassReviewRequest(
  val breakGlassRef: String? = null,
  val reviewer: String? = null,
  val findings: String? = null,
)

data class SecConsoleBreakGlassReviewStatusRequest(
  val status: String? = null,
  val reviewer: String? = null,
  val findings: String? = null,
)

data class SecConsoleSbomScanDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val componentCount: Int,
  val vulnerabilityCount: Int,
  val status: String,
  val scannedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SecConsoleSbomScan) =
      SecConsoleSbomScanDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        componentCount = entity.componentCount,
        vulnerabilityCount = entity.vulnerabilityCount,
        status = entity.status,
        scannedAt = entity.scannedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SecConsoleSbomScanRequest(
  val componentCount: Int? = null,
  val vulnerabilityCount: Int? = null,
  val status: String? = null,
  val scannedAt: Instant? = null,
)

data class SecConsoleVulnerabilityScanDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val scanType: String,
  val criticalCount: Int,
  val highCount: Int,
  val status: String,
  val scannedAt: Instant?,
  val reportRef: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SecConsoleVulnerabilityScan) =
      SecConsoleVulnerabilityScanDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        scanType = entity.scanType,
        criticalCount = entity.criticalCount,
        highCount = entity.highCount,
        status = entity.status,
        scannedAt = entity.scannedAt,
        reportRef = entity.reportRef,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SecConsoleVulnerabilityScanRequest(
  val scanType: String? = null,
  val criticalCount: Int? = null,
  val highCount: Int? = null,
  val status: String? = null,
  val scannedAt: Instant? = null,
  val reportRef: String? = null,
)

data class SecConsoleRedTeamFindingDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val title: String,
  val severity: String,
  val status: String,
  val remediation: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SecConsoleRedTeamFinding) =
      SecConsoleRedTeamFindingDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        title = entity.title,
        severity = entity.severity,
        status = entity.status,
        remediation = entity.remediation,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SecConsoleRedTeamFindingRequest(
  val title: String? = null,
  val severity: String? = null,
  val remediation: String? = null,
)

data class SecConsoleRedTeamFindingStatusRequest(
  val status: String? = null,
  val remediation: String? = null,
)

data class SecConsoleForensicsCaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseName: String,
  val evidenceRef: String?,
  val status: String,
  val openedAt: Instant?,
  val closedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SecConsoleForensicsCase) =
      SecConsoleForensicsCaseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseName = entity.caseName,
        evidenceRef = entity.evidenceRef,
        status = entity.status,
        openedAt = entity.openedAt,
        closedAt = entity.closedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SecConsoleForensicsCaseRequest(
  val caseName: String? = null,
  val evidenceRef: String? = null,
  val openedAt: Instant? = null,
)

data class SecConsoleForensicsCaseStatusRequest(
  val status: String? = null,
)

data class SecConsoleKeyRotationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val keyAlias: String,
  val rotationDue: LocalDate?,
  val status: String,
  val rotatedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SecConsoleKeyRotation) =
      SecConsoleKeyRotationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        keyAlias = entity.keyAlias,
        rotationDue = entity.rotationDue,
        status = entity.status,
        rotatedAt = entity.rotatedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SecConsoleKeyRotationRequest(
  val keyAlias: String? = null,
  val rotationDue: LocalDate? = null,
)

data class SecConsoleKeyRotationStatusRequest(
  val status: String? = null,
)

data class SecConsoleTenantIsolationCheckDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val checkName: String,
  val result: String,
  val details: String?,
  val checkedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SecConsoleTenantIsolationCheck) =
      SecConsoleTenantIsolationCheckDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        checkName = entity.checkName,
        result = entity.result,
        details = entity.details,
        checkedAt = entity.checkedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SecConsoleTenantIsolationCheckRequest(
  val checkName: String? = null,
  val result: String? = null,
  val details: String? = null,
  val checkedAt: Instant? = null,
)
