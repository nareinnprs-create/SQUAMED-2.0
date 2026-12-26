package com.squamed.core.securityops.api

import com.squamed.core.securityops.domain.AccessReview
import com.squamed.core.securityops.domain.DataResidencyAttestation
import com.squamed.core.securityops.domain.DrDrill
import com.squamed.core.securityops.domain.KeyRotation
import com.squamed.core.securityops.domain.SecurityIncident
import com.squamed.core.securityops.domain.VulnerabilityFinding
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class VulnerabilityCreateDto(
  val hospitalId: UUID? = null,
  val scanType: String? = null,
  val title: String? = null,
  val severity: String? = null,
  val asset: String? = null,
  val foundAt: Instant? = null,
  val dueDate: LocalDate? = null,
  val owner: String? = null,
  val remediation: String? = null,
  val evidenceReference: String? = null,
  val notes: String? = null,
)

data class VulnerabilityStatusDto(
  val status: String? = null,
  val owner: String? = null,
  val remediation: String? = null,
  val evidenceReference: String? = null,
)

data class VulnerabilityView(
  val id: UUID?,
  val hospitalId: UUID,
  val scanType: String,
  val title: String,
  val severity: String,
  val asset: String?,
  val status: String,
  val foundAt: Instant,
  val dueDate: LocalDate?,
  val owner: String?,
  val remediation: String?,
  val evidenceReference: String?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: VulnerabilityFinding) =
      VulnerabilityView(
        e.id,
        e.hospitalId,
        e.scanType,
        e.title,
        e.severity,
        e.asset,
        e.status,
        e.foundAt,
        e.dueDate,
        e.owner,
        e.remediation,
        e.evidenceReference,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class IncidentCreateDto(
  val hospitalId: UUID? = null,
  val title: String? = null,
  val incidentType: String? = null,
  val severity: String? = null,
  val detectedAt: Instant? = null,
  val affectedRecords: Int? = null,
  val dpdpNotified: Boolean? = null,
  val notes: String? = null,
)

data class IncidentStatusDto(
  val status: String? = null,
  val containedAt: Instant? = null,
  val closedAt: Instant? = null,
  val affectedRecords: Int? = null,
  val dpdpNotified: Boolean? = null,
  val notes: String? = null,
)

data class IncidentView(
  val id: UUID?,
  val hospitalId: UUID,
  val title: String,
  val incidentType: String,
  val severity: String,
  val status: String,
  val detectedAt: Instant,
  val containedAt: Instant?,
  val closedAt: Instant?,
  val affectedRecords: Int?,
  val dpdpNotified: Boolean,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SecurityIncident) =
      IncidentView(
        e.id,
        e.hospitalId,
        e.title,
        e.incidentType,
        e.severity,
        e.status,
        e.detectedAt,
        e.containedAt,
        e.closedAt,
        e.affectedRecords,
        e.dpdpNotified,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class AccessReviewCreateDto(
  val hospitalId: UUID? = null,
  val reviewPeriod: String? = null,
  val scope: String? = null,
  val reviewer: String? = null,
  val notes: String? = null,
)

data class AccessReviewStatusDto(
  val status: String? = null,
  val findings: String? = null,
  val completedAt: Instant? = null,
)

data class AccessReviewView(
  val id: UUID?,
  val hospitalId: UUID,
  val reviewPeriod: String,
  val scope: String?,
  val reviewer: String?,
  val status: String,
  val findings: String?,
  val completedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AccessReview) =
      AccessReviewView(
        e.id,
        e.hospitalId,
        e.reviewPeriod,
        e.scope,
        e.reviewer,
        e.status,
        e.findings,
        e.completedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class KeyRotationCreateDto(
  val hospitalId: UUID? = null,
  val keyName: String? = null,
  val keyType: String? = null,
  val lastRotatedAt: Instant? = null,
  val nextRotationDue: LocalDate? = null,
  val status: String? = null,
  val owner: String? = null,
  val notes: String? = null,
)

data class KeyRotationStatusDto(
  val status: String? = null,
  val lastRotatedAt: Instant? = null,
  val nextRotationDue: LocalDate? = null,
)

data class KeyRotationView(
  val id: UUID?,
  val hospitalId: UUID,
  val keyName: String,
  val keyType: String,
  val lastRotatedAt: Instant?,
  val nextRotationDue: LocalDate?,
  val status: String,
  val owner: String?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: KeyRotation) =
      KeyRotationView(
        e.id,
        e.hospitalId,
        e.keyName,
        e.keyType,
        e.lastRotatedAt,
        e.nextRotationDue,
        e.status,
        e.owner,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class DrDrillCreateDto(
  val hospitalId: UUID? = null,
  val drillType: String? = null,
  val scheduledDate: LocalDate? = null,
  val executedDate: LocalDate? = null,
  val rpoMinutes: Int? = null,
  val rtoMinutes: Int? = null,
  val status: String? = null,
  val findings: String? = null,
  val evidenceReference: String? = null,
  val notes: String? = null,
)

data class DrDrillStatusDto(
  val status: String? = null,
  val executedDate: LocalDate? = null,
  val rpoMinutes: Int? = null,
  val rtoMinutes: Int? = null,
  val findings: String? = null,
  val evidenceReference: String? = null,
)

data class DrDrillView(
  val id: UUID?,
  val hospitalId: UUID,
  val drillType: String,
  val scheduledDate: LocalDate?,
  val executedDate: LocalDate?,
  val rpoMinutes: Int?,
  val rtoMinutes: Int?,
  val status: String,
  val findings: String?,
  val evidenceReference: String?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: DrDrill) =
      DrDrillView(
        e.id,
        e.hospitalId,
        e.drillType,
        e.scheduledDate,
        e.executedDate,
        e.rpoMinutes,
        e.rtoMinutes,
        e.status,
        e.findings,
        e.evidenceReference,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class ResidencyCreateDto(
  val hospitalId: UUID? = null,
  val region: String? = null,
  val cloudProvider: String? = null,
  val dataCategories: String? = null,
  val status: String? = null,
  val attestedBy: String? = null,
  val attestedAt: Instant? = null,
  val validUntil: LocalDate? = null,
  val evidenceReference: String? = null,
  val notes: String? = null,
)

data class ResidencyStatusDto(
  val status: String? = null,
  val attestedBy: String? = null,
  val attestedAt: Instant? = null,
  val validUntil: LocalDate? = null,
)

data class ResidencyView(
  val id: UUID?,
  val hospitalId: UUID,
  val region: String,
  val cloudProvider: String?,
  val dataCategories: String?,
  val status: String,
  val attestedBy: String?,
  val attestedAt: Instant?,
  val validUntil: LocalDate?,
  val evidenceReference: String?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: DataResidencyAttestation) =
      ResidencyView(
        e.id,
        e.hospitalId,
        e.region,
        e.cloudProvider,
        e.dataCategories,
        e.status,
        e.attestedBy,
        e.attestedAt,
        e.validUntil,
        e.evidenceReference,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class SecurityOpsSummaryView(
  val openCriticalHighVulnerabilities: Long,
  val openIncidents: Long,
  val pendingAccessReviews: Long,
  val overdueKeyRotations: Long,
  val failedDrDrills: Long,
  val compliantResidencyAttestations: Long,
)
