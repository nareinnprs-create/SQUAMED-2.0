package com.squamed.core.securityplus.api

import com.squamed.core.securityplus.domain.SecPlusBreachNotification
import com.squamed.core.securityplus.domain.SecPlusChaosExperiment
import com.squamed.core.securityplus.domain.SecPlusImmutableBackup
import com.squamed.core.securityplus.domain.SecPlusIncidentResponseCase
import com.squamed.core.securityplus.domain.SecPlusKeyCustodyRecord
import com.squamed.core.securityplus.domain.SecPlusLoadTestRun
import com.squamed.core.securityplus.domain.SecPlusPamCredential
import com.squamed.core.securityplus.domain.SecPlusRestoreDrill
import com.squamed.core.securityplus.domain.SecPlusSbomComponent
import com.squamed.core.securityplus.domain.SecPlusSiemEvent
import com.squamed.core.securityplus.domain.SecPlusSocIncident
import com.squamed.core.securityplus.domain.SecPlusVaptEngagement
import com.squamed.core.securityplus.domain.SecPlusWafRule
import com.squamed.core.securityplus.domain.SecPlusZeroTrustPolicy
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class SecPlusZeroTrustPolicyDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val policyName: String,
  val scope: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecPlusZeroTrustPolicy) =
      SecPlusZeroTrustPolicyDto(
        id = e.id,
        hospitalId = e.hospitalId,
        policyName = e.policyName,
        scope = e.scope,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class SecPlusZeroTrustPolicyRequest(
  val policyName: String? = null,
  val scope: String? = null,
  val status: String? = null,
)

data class SecPlusStatusRequest(
  val status: String? = null,
)

data class SecPlusSiemEventDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val source: String,
  val severity: String,
  val eventType: String,
  val status: String,
  val occurredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecPlusSiemEvent) =
      SecPlusSiemEventDto(
        id = e.id,
        hospitalId = e.hospitalId,
        source = e.source,
        severity = e.severity,
        eventType = e.eventType,
        status = e.status,
        occurredAt = e.occurredAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class SecPlusSiemEventRequest(
  val source: String? = null,
  val severity: String? = null,
  val eventType: String? = null,
  val occurredAt: Instant? = null,
)

data class SecPlusSocIncidentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val title: String,
  val severity: String,
  val status: String,
  val assignedTo: UUID?,
  val openedAt: Instant?,
  val closedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecPlusSocIncident) =
      SecPlusSocIncidentDto(
        id = e.id,
        hospitalId = e.hospitalId,
        title = e.title,
        severity = e.severity,
        status = e.status,
        assignedTo = e.assignedTo,
        openedAt = e.openedAt,
        closedAt = e.closedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class SecPlusSocIncidentRequest(
  val title: String? = null,
  val severity: String? = null,
  val assignedTo: UUID? = null,
  val openedAt: Instant? = null,
)

data class SecPlusSocIncidentStatusRequest(
  val status: String? = null,
  val assignedTo: UUID? = null,
)

data class SecPlusWafRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleName: String,
  val pattern: String?,
  val action: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecPlusWafRule) =
      SecPlusWafRuleDto(
        id = e.id,
        hospitalId = e.hospitalId,
        ruleName = e.ruleName,
        pattern = e.pattern,
        action = e.action,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class SecPlusWafRuleRequest(
  val ruleName: String? = null,
  val pattern: String? = null,
  val action: String? = null,
  val status: String? = null,
)

data class SecPlusPamCredentialDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val credentialName: String,
  val vaultRef: String?,
  val rotationDue: LocalDate?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecPlusPamCredential) =
      SecPlusPamCredentialDto(
        id = e.id,
        hospitalId = e.hospitalId,
        credentialName = e.credentialName,
        vaultRef = e.vaultRef,
        rotationDue = e.rotationDue,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class SecPlusPamCredentialRequest(
  val credentialName: String? = null,
  val vaultRef: String? = null,
  val rotationDue: LocalDate? = null,
  val status: String? = null,
)

data class SecPlusPamCredentialStatusRequest(
  val status: String? = null,
  val rotationDue: LocalDate? = null,
)

data class SecPlusImmutableBackupDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val backupRef: String,
  val backupType: String,
  val immutabilityUntil: Instant?,
  val status: String,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecPlusImmutableBackup) =
      SecPlusImmutableBackupDto(
        id = e.id,
        hospitalId = e.hospitalId,
        backupRef = e.backupRef,
        backupType = e.backupType,
        immutabilityUntil = e.immutabilityUntil,
        status = e.status,
        completedAt = e.completedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class SecPlusImmutableBackupRequest(
  val backupRef: String? = null,
  val backupType: String? = null,
  val immutabilityUntil: Instant? = null,
  val status: String? = null,
  val completedAt: Instant? = null,
)

data class SecPlusRestoreDrillDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val backupId: UUID?,
  val rpoMinutes: Int?,
  val rtoMinutes: Int?,
  val status: String,
  val executedAt: Instant?,
  val evidenceRef: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecPlusRestoreDrill) =
      SecPlusRestoreDrillDto(
        id = e.id,
        hospitalId = e.hospitalId,
        backupId = e.backupId,
        rpoMinutes = e.rpoMinutes,
        rtoMinutes = e.rtoMinutes,
        status = e.status,
        executedAt = e.executedAt,
        evidenceRef = e.evidenceRef,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class SecPlusRestoreDrillRequest(
  val backupId: UUID? = null,
  val rpoMinutes: Int? = null,
  val rtoMinutes: Int? = null,
  val status: String? = null,
  val executedAt: Instant? = null,
  val evidenceRef: String? = null,
)

data class SecPlusRestoreDrillStatusRequest(
  val status: String? = null,
  val rpoMinutes: Int? = null,
  val rtoMinutes: Int? = null,
  val executedAt: Instant? = null,
  val evidenceRef: String? = null,
)

data class SecPlusLoadTestRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val scenario: String,
  val virtualUsers: Int,
  val p95Ms: Int?,
  val errorPct: BigDecimal?,
  val status: String,
  val executedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecPlusLoadTestRun) =
      SecPlusLoadTestRunDto(
        id = e.id,
        hospitalId = e.hospitalId,
        scenario = e.scenario,
        virtualUsers = e.virtualUsers,
        p95Ms = e.p95Ms,
        errorPct = e.errorPct,
        status = e.status,
        executedAt = e.executedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class SecPlusLoadTestRunRequest(
  val scenario: String? = null,
  val virtualUsers: Int? = null,
  val p95Ms: Int? = null,
  val errorPct: BigDecimal? = null,
  val status: String? = null,
  val executedAt: Instant? = null,
)

data class SecPlusLoadTestStatusRequest(
  val status: String? = null,
  val p95Ms: Int? = null,
  val errorPct: BigDecimal? = null,
  val executedAt: Instant? = null,
)

data class SecPlusChaosExperimentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val experimentName: String,
  val targetComponent: String,
  val status: String,
  val result: String?,
  val executedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecPlusChaosExperiment) =
      SecPlusChaosExperimentDto(
        id = e.id,
        hospitalId = e.hospitalId,
        experimentName = e.experimentName,
        targetComponent = e.targetComponent,
        status = e.status,
        result = e.result,
        executedAt = e.executedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class SecPlusChaosExperimentRequest(
  val experimentName: String? = null,
  val targetComponent: String? = null,
  val status: String? = null,
  val result: String? = null,
  val executedAt: Instant? = null,
)

data class SecPlusChaosStatusRequest(
  val status: String? = null,
  val result: String? = null,
  val executedAt: Instant? = null,
)

data class SecPlusIncidentResponseCaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val incidentType: String,
  val severity: String,
  val status: String,
  val notifiedAt: Instant?,
  val closedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecPlusIncidentResponseCase) =
      SecPlusIncidentResponseCaseDto(
        id = e.id,
        hospitalId = e.hospitalId,
        incidentType = e.incidentType,
        severity = e.severity,
        status = e.status,
        notifiedAt = e.notifiedAt,
        closedAt = e.closedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class SecPlusIncidentResponseRequest(
  val incidentType: String? = null,
  val severity: String? = null,
  val status: String? = null,
  val notifiedAt: Instant? = null,
)

data class SecPlusIncidentResponseStatusRequest(
  val status: String? = null,
  val notifiedAt: Instant? = null,
)

data class SecPlusBreachNotificationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val authority: String?,
  val notifiedAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecPlusBreachNotification) =
      SecPlusBreachNotificationDto(
        id = e.id,
        hospitalId = e.hospitalId,
        caseId = e.caseId,
        authority = e.authority,
        notifiedAt = e.notifiedAt,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class SecPlusBreachNotificationRequest(
  val caseId: UUID? = null,
  val authority: String? = null,
  val status: String? = null,
  val notifiedAt: Instant? = null,
)

data class SecPlusBreachStatusRequest(
  val status: String? = null,
  val authority: String? = null,
  val notifiedAt: Instant? = null,
)

data class SecPlusVaptEngagementDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val vendorName: String,
  val scope: String?,
  val status: String,
  val reportRef: String?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecPlusVaptEngagement) =
      SecPlusVaptEngagementDto(
        id = e.id,
        hospitalId = e.hospitalId,
        vendorName = e.vendorName,
        scope = e.scope,
        status = e.status,
        reportRef = e.reportRef,
        completedAt = e.completedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class SecPlusVaptEngagementRequest(
  val vendorName: String? = null,
  val scope: String? = null,
  val status: String? = null,
  val reportRef: String? = null,
  val completedAt: Instant? = null,
)

data class SecPlusVaptStatusRequest(
  val status: String? = null,
  val reportRef: String? = null,
  val completedAt: Instant? = null,
)

data class SecPlusSbomComponentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val componentName: String,
  val version: String,
  val license: String?,
  val vulnerabilityStatus: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecPlusSbomComponent) =
      SecPlusSbomComponentDto(
        id = e.id,
        hospitalId = e.hospitalId,
        componentName = e.componentName,
        version = e.componentVersion,
        license = e.license,
        vulnerabilityStatus = e.vulnerabilityStatus,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class SecPlusSbomComponentRequest(
  val componentName: String? = null,
  val version: String? = null,
  val license: String? = null,
  val vulnerabilityStatus: String? = null,
)

data class SecPlusKeyCustodyRecordDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val keyAlias: String,
  val custodian: String?,
  val rotationDue: LocalDate?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecPlusKeyCustodyRecord) =
      SecPlusKeyCustodyRecordDto(
        id = e.id,
        hospitalId = e.hospitalId,
        keyAlias = e.keyAlias,
        custodian = e.custodian,
        rotationDue = e.rotationDue,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class SecPlusKeyCustodyRequest(
  val keyAlias: String? = null,
  val custodian: String? = null,
  val rotationDue: LocalDate? = null,
  val status: String? = null,
)

data class SecPlusKeyCustodyStatusRequest(
  val status: String? = null,
  val rotationDue: LocalDate? = null,
)
