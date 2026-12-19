package com.squamed.core.patient.api

import com.squamed.core.patient.domain.PatientDocument
import com.squamed.core.patient.domain.VisitorPass
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class VisitorPassIssueDto(
  val patientId: UUID? = null,
  val visitId: UUID? = null,
  val visitorName: String? = null,
  val relation: String? = null,
  val phone: String? = null,
  val idReference: String? = null,
  val purpose: String? = null,
  val hostName: String? = null,
  val validMinutes: Int? = null,
)

data class VisitorPassRevokeDto(
  val reason: String? = null,
)

data class VisitorPassView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val visitId: UUID?,
  val passNumber: String,
  val visitorName: String,
  val relation: String,
  val phone: String?,
  val idReference: String?,
  val purpose: String?,
  val hostName: String?,
  val qrToken: String,
  val status: String,
  val validFrom: Instant,
  val validUntil: Instant?,
  val issuedBy: UUID?,
  val returnedAt: Instant?,
  val revokedAt: Instant?,
  val revokeReason: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(
      entity: VisitorPass,
      effectiveStatus: String = entity.status,
    ) = VisitorPassView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      patientId = entity.patientId,
      visitId = entity.visitId,
      passNumber = entity.passNumber,
      visitorName = entity.visitorName,
      relation = entity.relation,
      phone = entity.phone,
      idReference = entity.idReference,
      purpose = entity.purpose,
      hostName = entity.hostName,
      qrToken = entity.qrToken,
      status = effectiveStatus,
      validFrom = entity.validFrom,
      validUntil = entity.validUntil,
      issuedBy = entity.issuedBy,
      returnedAt = entity.returnedAt,
      revokedAt = entity.revokedAt,
      revokeReason = entity.revokeReason,
      createdAt = entity.createdAt,
    )
  }
}

data class DocumentCaptureDto(
  val documentType: String? = null,
  val captureSource: String? = null,
  val capturedAt: Instant? = null,
  val notes: String? = null,
)

data class DocumentOcrUpdateDto(
  val ocrStatus: String? = null,
  val ocrText: String? = null,
  val ocrConfidence: BigDecimal? = null,
  val ocrLanguage: String? = null,
)

data class DocumentCaptureQueueView(
  val total: Long,
  val pendingOcr: Long,
  val failedOcr: Long,
  val unverified: Long,
  val documents: List<PatientDocumentDto>,
) {
  companion object {
    fun from(rows: List<PatientDocument>): DocumentCaptureQueueView =
      DocumentCaptureQueueView(
        total = rows.size.toLong(),
        pendingOcr = rows.count { it.ocrStatus == "PENDING" }.toLong(),
        failedOcr = rows.count { it.ocrStatus == "FAILED" }.toLong(),
        unverified = rows.count { !it.verified }.toLong(),
        documents = rows.map(PatientDocumentDto::from),
      )
  }
}
