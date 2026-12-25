package com.squamed.core.licenceops.api

import com.squamed.core.licenceops.domain.ComplianceEvidence
import com.squamed.core.licenceops.domain.HospitalLicence
import com.squamed.core.licenceops.domain.InspectionAction
import com.squamed.core.licenceops.domain.InspectionRecord
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class LicenceCreateDto(
  val hospitalId: UUID? = null,
  val licenceType: String? = null,
  val licenceNumber: String? = null,
  val issuingAuthority: String? = null,
  val validFrom: LocalDate? = null,
  val validUntil: LocalDate? = null,
  val documentReference: String? = null,
  val notes: String? = null,
)

data class LicenceStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class LicenceView(
  val id: UUID?,
  val hospitalId: UUID,
  val licenceType: String,
  val licenceNumber: String,
  val issuingAuthority: String?,
  val validFrom: LocalDate?,
  val validUntil: LocalDate?,
  val status: String,
  val documentReference: String?,
  val verifiedBy: UUID?,
  val verifiedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: HospitalLicence) =
      LicenceView(
        e.id,
        e.hospitalId,
        e.licenceType,
        e.licenceNumber,
        e.issuingAuthority,
        e.validFrom,
        e.validUntil,
        e.status,
        e.documentReference,
        e.verifiedBy,
        e.verifiedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class InspectionCreateDto(
  val hospitalId: UUID? = null,
  val inspectionType: String? = null,
  val scheduledDate: LocalDate? = null,
  val conductedDate: LocalDate? = null,
  val inspectorName: String? = null,
  val status: String? = null,
  val score: BigDecimal? = null,
  val findings: String? = null,
  val notes: String? = null,
)

data class InspectionStatusDto(
  val status: String? = null,
  val conductedDate: LocalDate? = null,
  val score: BigDecimal? = null,
  val findings: String? = null,
  val notes: String? = null,
)

data class InspectionView(
  val id: UUID?,
  val hospitalId: UUID,
  val inspectionType: String,
  val scheduledDate: LocalDate?,
  val conductedDate: LocalDate?,
  val inspectorName: String?,
  val status: String,
  val score: BigDecimal?,
  val findings: String?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: InspectionRecord) =
      InspectionView(
        e.id,
        e.hospitalId,
        e.inspectionType,
        e.scheduledDate,
        e.conductedDate,
        e.inspectorName,
        e.status,
        e.score,
        e.findings,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class ActionCreateDto(
  val hospitalId: UUID? = null,
  val inspectionId: UUID? = null,
  val finding: String? = null,
  val severity: String? = null,
  val correctiveAction: String? = null,
  val dueDate: LocalDate? = null,
  val evidenceReference: String? = null,
  val notes: String? = null,
)

data class ActionStatusDto(
  val status: String? = null,
  val closedAt: Instant? = null,
  val evidenceReference: String? = null,
  val notes: String? = null,
)

data class ActionView(
  val id: UUID?,
  val hospitalId: UUID,
  val inspectionId: UUID,
  val finding: String,
  val severity: String,
  val correctiveAction: String?,
  val dueDate: LocalDate?,
  val status: String,
  val closedAt: Instant?,
  val evidenceReference: String?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: InspectionAction) =
      ActionView(
        e.id,
        e.hospitalId,
        e.inspectionId,
        e.finding,
        e.severity,
        e.correctiveAction,
        e.dueDate,
        e.status,
        e.closedAt,
        e.evidenceReference,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class EvidenceCreateDto(
  val hospitalId: UUID? = null,
  val licenceId: UUID? = null,
  val inspectionId: UUID? = null,
  val evidenceType: String? = null,
  val title: String? = null,
  val fileReference: String? = null,
  val validUntil: LocalDate? = null,
  val notes: String? = null,
)

data class EvidenceStatusDto(
  val status: String? = null,
  val validUntil: LocalDate? = null,
  val notes: String? = null,
)

data class EvidenceView(
  val id: UUID?,
  val hospitalId: UUID,
  val licenceId: UUID?,
  val inspectionId: UUID?,
  val evidenceType: String,
  val title: String,
  val fileReference: String?,
  val validUntil: LocalDate?,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ComplianceEvidence) =
      EvidenceView(
        e.id,
        e.hospitalId,
        e.licenceId,
        e.inspectionId,
        e.evidenceType,
        e.title,
        e.fileReference,
        e.validUntil,
        e.status,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class LicenceOpsSummaryView(
  val validLicences: Long,
  val expiringLicences: Long,
  val expiredLicences: Long,
  val openInspections: Long,
  val openActionsLow: Long,
  val openActionsMedium: Long,
  val openActionsHigh: Long,
  val openActionsCritical: Long,
  val expiredEvidence: Long,
)
