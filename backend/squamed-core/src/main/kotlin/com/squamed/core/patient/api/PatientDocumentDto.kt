package com.squamed.core.patient.api

import com.squamed.core.patient.domain.PatientDocument
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class PatientDocumentDto(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val name: String,
  val category: String,
  val contentType: String,
  val sizeBytes: Long,
  val createdAt: Instant?,
  val documentType: String? = null,
  val captureSource: String? = null,
  val capturedAt: Instant? = null,
  val ocrStatus: String = "NOT_REQUESTED",
  val ocrText: String? = null,
  val ocrConfidence: BigDecimal? = null,
  val ocrLanguage: String? = null,
  val verified: Boolean = false,
  val verifiedBy: UUID? = null,
  val verifiedAt: Instant? = null,
  val notes: String? = null,
) {
  companion object {
    fun from(entity: PatientDocument): PatientDocumentDto =
      PatientDocumentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        name = entity.name,
        category = entity.category,
        contentType = entity.contentType,
        sizeBytes = entity.sizeBytes,
        createdAt = entity.createdAt,
        documentType = entity.documentType,
        captureSource = entity.captureSource,
        capturedAt = entity.capturedAt,
        ocrStatus = entity.ocrStatus,
        ocrText = entity.ocrText,
        ocrConfidence = entity.ocrConfidence,
        ocrLanguage = entity.ocrLanguage,
        verified = entity.verified,
        verifiedBy = entity.verifiedBy,
        verifiedAt = entity.verifiedAt,
        notes = entity.notes,
      )
  }
}
