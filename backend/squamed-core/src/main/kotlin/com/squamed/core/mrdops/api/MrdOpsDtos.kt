package com.squamed.core.mrdops.api

import com.squamed.core.mrdops.domain.ConsentRecord
import com.squamed.core.mrdops.domain.CourtSummons
import com.squamed.core.mrdops.domain.MedicalCertificate
import com.squamed.core.mrdops.domain.MedicalRecordChart
import com.squamed.core.mrdops.domain.RecordRelease
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// --- Medical record charts --------------------------------------------------

data class ChartCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val admissionId: UUID? = null,
  val mrNumber: String? = null,
  val location: String? = null,
  val receivedAt: Instant? = null,
  val notes: String? = null,
)

data class ChartStatusDto(
  val status: String? = null,
)

data class ChartView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val encounterId: UUID?,
  val admissionId: UUID?,
  val mrNumber: String,
  val status: String,
  val location: String?,
  val receivedAt: Instant,
  val archivedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MedicalRecordChart) =
      ChartView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.encounterId,
        e.admissionId,
        e.mrNumber,
        e.status,
        e.location,
        e.receivedAt,
        e.archivedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

// --- Record release ---------------------------------------------------------

data class ReleaseCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val chartId: UUID? = null,
  val requesterName: String? = null,
  val requesterRelation: String? = null,
  val purpose: String? = null,
  val copies: Int? = null,
  val feeInr: BigDecimal? = null,
  val notes: String? = null,
)

data class ReleaseStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class ReleaseView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val chartId: UUID?,
  val requesterName: String,
  val requesterRelation: String?,
  val purpose: String?,
  val status: String,
  val requestedAt: Instant,
  val approvedBy: UUID?,
  val releasedAt: Instant?,
  val copies: Int?,
  val feeInr: BigDecimal?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: RecordRelease) =
      ReleaseView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.chartId,
        e.requesterName,
        e.requesterRelation,
        e.purpose,
        e.status,
        e.requestedAt,
        e.approvedBy,
        e.releasedAt,
        e.copies,
        e.feeInr,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

// --- Medical certificates ---------------------------------------------------

data class CertificateCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val certificateType: String? = null,
  val certificateNumber: String? = null,
  val issuedAt: Instant? = null,
  val issuedBy: UUID? = null,
  val validFrom: LocalDate? = null,
  val validTo: LocalDate? = null,
  val content: String? = null,
  val notes: String? = null,
)

data class CertificateCancelDto(
  val notes: String? = null,
)

data class CertificateView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val certificateType: String,
  val certificateNumber: String,
  val issuedAt: Instant,
  val issuedBy: UUID?,
  val validFrom: LocalDate?,
  val validTo: LocalDate?,
  val content: String?,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MedicalCertificate) =
      CertificateView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.certificateType,
        e.certificateNumber,
        e.issuedAt,
        e.issuedBy,
        e.validFrom,
        e.validTo,
        e.content,
        e.status,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

// --- Court summons ----------------------------------------------------------

data class CourtSummonsCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val chartId: UUID? = null,
  val caseNumber: String? = null,
  val courtName: String? = null,
  val receivedDate: LocalDate? = null,
  val dueDate: LocalDate? = null,
  val notes: String? = null,
)

data class CourtSummonsStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class CourtSummonsView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val chartId: UUID?,
  val caseNumber: String,
  val courtName: String,
  val receivedDate: LocalDate,
  val dueDate: LocalDate?,
  val status: String,
  val submittedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CourtSummons) =
      CourtSummonsView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.chartId,
        e.caseNumber,
        e.courtName,
        e.receivedDate,
        e.dueDate,
        e.status,
        e.submittedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

// --- Consent records --------------------------------------------------------

data class ConsentCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val consentType: String? = null,
  val languageCode: String? = null,
  val consentedBy: String? = null,
  val witnessName: String? = null,
  val surrogateRelation: String? = null,
  val expiresAt: Instant? = null,
  val notes: String? = null,
)

data class ConsentSignDto(
  val consentedBy: String? = null,
  val witnessName: String? = null,
  val surrogateRelation: String? = null,
  val evidenceType: String? = null,
  val evidenceReference: String? = null,
)

data class ConsentWithdrawDto(
  val notes: String? = null,
)

data class ConsentRecordView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val encounterId: UUID?,
  val consentType: String,
  val languageCode: String,
  val status: String,
  val consentedBy: String?,
  val witnessName: String?,
  val surrogateRelation: String?,
  val evidenceType: String?,
  val evidenceReference: String?,
  val signedAt: Instant?,
  val expiresAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ConsentRecord) =
      ConsentRecordView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.encounterId,
        e.consentType,
        e.languageCode,
        e.status,
        e.consentedBy,
        e.witnessName,
        e.surrogateRelation,
        e.evidenceType,
        e.evidenceReference,
        e.signedAt,
        e.expiresAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class MrdOpsSummaryView(
  val activeCharts: Long,
  val pendingReleases: Long,
  val certificatesIssued: Long,
  val openCourtSummons: Long,
  val signedConsents: Long,
  val pendingConsents: Long,
)
