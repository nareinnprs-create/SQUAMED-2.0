package com.squamed.core.patient.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

/** 01.05 Patient 360: patient document metadata (bytes live in object storage via PatientDocumentStorage). */
@Entity
@Table(name = "document", schema = "patient")
class PatientDocument(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "name", nullable = false)
  var name: String,
  @Column(name = "category", nullable = false, length = 40)
  var category: String = "other",
  @Column(name = "content_type", nullable = false, length = 120)
  var contentType: String,
  @Column(name = "size_bytes", nullable = false)
  var sizeBytes: Long,
  @Column(name = "storage_key", nullable = false, length = 500)
  var storageKey: String,
  // M22: capture and OCR metadata recorded at the front desk.
  @Column(name = "document_type", length = 40)
  var documentType: String? = null,
  @Column(name = "capture_source", length = 30)
  var captureSource: String? = null,
  @Column(name = "captured_at")
  var capturedAt: Instant? = null,
  @Column(name = "ocr_status", nullable = false, length = 20)
  var ocrStatus: String = "NOT_REQUESTED",
  @Column(name = "ocr_text", columnDefinition = "text")
  var ocrText: String? = null,
  @Column(name = "ocr_confidence", precision = 5, scale = 2)
  var ocrConfidence: BigDecimal? = null,
  @Column(name = "ocr_language", length = 20)
  var ocrLanguage: String? = null,
  @Column(name = "verified", nullable = false)
  var verified: Boolean = false,
  @Column(name = "verified_by")
  var verifiedBy: UUID? = null,
  @Column(name = "verified_at")
  var verifiedAt: Instant? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()
