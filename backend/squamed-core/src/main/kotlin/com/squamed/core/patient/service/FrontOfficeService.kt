package com.squamed.core.patient.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.patient.api.DocumentCaptureDto
import com.squamed.core.patient.api.DocumentCaptureQueueView
import com.squamed.core.patient.api.DocumentOcrUpdateDto
import com.squamed.core.patient.api.PatientDocumentDto
import com.squamed.core.patient.api.VisitorPassIssueDto
import com.squamed.core.patient.api.VisitorPassRevokeDto
import com.squamed.core.patient.api.VisitorPassView
import com.squamed.core.patient.domain.PatientDocument
import com.squamed.core.patient.domain.VisitorPass
import com.squamed.core.patient.repository.PatientDocumentRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.patient.repository.VisitorPassRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

/** M22: front-office depth - visitor/attendant passes and document capture/OCR metadata. */
@Service
class FrontOfficeService(
  private val visitorPassRepository: VisitorPassRepository,
  private val documentRepository: PatientDocumentRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val jdbc: JdbcTemplate,
) {
  private val ocrStatuses = setOf("NOT_REQUESTED", "PENDING", "COMPLETED", "FAILED")

  @Transactional
  fun issueVisitorPass(
    hospitalId: UUID,
    dto: VisitorPassIssueDto,
    actorId: UUID?,
  ): VisitorPassView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("PATIENT_ID_REQUIRED")
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }
    requireSameHospital(hospitalId, patient.hospitalId)
    val visitorName =
      dto.visitorName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("VISITOR_NAME_REQUIRED")
    dto.visitId?.let { visitId ->
      val visitHospital =
        jdbc
          .queryForList(
            "SELECT hospital_id FROM reception.visit_registration WHERE id = ? LIMIT 1",
            UUID::class.java,
            visitId,
          ).firstOrNull() ?: throw IllegalArgumentException("VISIT_NOT_FOUND")
      if (visitHospital != hospitalId) throw IllegalArgumentException("TENANT_FORBIDDEN")
    }
    val minutes = dto.validMinutes ?: 480
    if (minutes <= 0 || minutes > 10080) throw IllegalArgumentException("VISITOR_PASS_VALIDITY_INVALID")
    val sequence =
      visitorPassRepository
        .findTopByHospitalIdOrderByPassNumberDesc(hospitalId)
        ?.passNumber
        ?.substringAfterLast('-')
        ?.toIntOrNull() ?: 0
    val now = Instant.now()
    val pass =
      VisitorPass(
        hospitalId = hospitalId,
        patientId = patientId,
        visitId = dto.visitId,
        passNumber = String.format("VP-%04d", sequence + 1),
        visitorName = visitorName,
        relation =
          dto.relation
            ?.trim()
            ?.lowercase()
            ?.ifEmpty { null } ?: "attendant",
        phone = dto.phone?.trim()?.ifEmpty { null },
        idReference = dto.idReference?.trim()?.ifEmpty { null },
        purpose = dto.purpose?.trim()?.ifEmpty { null },
        hostName = dto.hostName?.trim()?.ifEmpty { null },
        qrToken = UUID.randomUUID().toString(),
        status = "active",
        validFrom = now,
        validUntil = now.plusSeconds(minutes * 60L),
        issuedBy = actorId,
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    return VisitorPassView.from(visitorPassRepository.save(pass))
  }

  @Transactional(readOnly = true)
  fun visitorPasses(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
    visitId: UUID?,
  ): List<VisitorPassView> {
    val now = Instant.now()
    return visitorPassRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .asSequence()
      .filter { patientId == null || it.patientId == patientId }
      .filter { visitId == null || it.visitId == visitId }
      .map { it to effectiveStatus(it, now) }
      .filter { (_, effective) -> status.isNullOrBlank() || effective.equals(status.trim(), ignoreCase = true) }
      .map { (pass, effective) -> VisitorPassView.from(pass, effective) }
      .toList()
  }

  @Transactional(readOnly = true)
  fun visitorPass(
    hospitalId: UUID,
    id: UUID,
  ): VisitorPassView {
    val pass = findPass(hospitalId, id)
    return VisitorPassView.from(pass, effectiveStatus(pass, Instant.now()))
  }

  @Transactional
  fun returnVisitorPass(
    hospitalId: UUID,
    id: UUID,
    actorId: UUID?,
  ): VisitorPassView {
    val pass = findPass(hospitalId, id)
    if (effectiveStatus(pass, Instant.now()) != "active") throw IllegalStateException("VISITOR_PASS_NOT_ACTIVE")
    pass.status = "returned"
    pass.returnedAt = Instant.now()
    pass.updatedBy = actorId
    return VisitorPassView.from(visitorPassRepository.save(pass))
  }

  @Transactional
  fun revokeVisitorPass(
    hospitalId: UUID,
    id: UUID,
    dto: VisitorPassRevokeDto,
    actorId: UUID?,
  ): VisitorPassView {
    val pass = findPass(hospitalId, id)
    if (effectiveStatus(pass, Instant.now()) != "active") throw IllegalStateException("VISITOR_PASS_NOT_ACTIVE")
    pass.status = "revoked"
    pass.revokedAt = Instant.now()
    pass.revokeReason = dto.reason?.trim()?.ifEmpty { null }
    pass.updatedBy = actorId
    return VisitorPassView.from(visitorPassRepository.save(pass))
  }

  @Transactional(readOnly = true)
  fun documents(
    hospitalId: UUID,
    patientId: UUID?,
    ocrStatus: String?,
  ): DocumentCaptureQueueView {
    val status = ocrStatus?.trim()?.uppercase()?.ifEmpty { null }
    if (status != null && status !in ocrStatuses) throw IllegalArgumentException("OCR_STATUS_INVALID")
    val rows =
      when {
        patientId != null -> {
          documentRepository
            .findByHospitalIdAndPatientIdOrderByCreatedAtDesc(hospitalId, patientId)
            .filter { status == null || it.ocrStatus == status }
        }

        status != null -> {
          documentRepository.findByHospitalIdAndOcrStatusOrderByCreatedAtDesc(hospitalId, status)
        }

        else -> {
          documentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
        }
      }
    return DocumentCaptureQueueView.from(rows)
  }

  @Transactional
  fun captureDocument(
    hospitalId: UUID,
    documentId: UUID,
    dto: DocumentCaptureDto,
    actorId: UUID?,
  ): PatientDocumentDto {
    val document = findDocument(hospitalId, documentId)
    dto.documentType?.let { document.documentType = it.trim().ifEmpty { null } }
    dto.captureSource?.let { document.captureSource = it.trim().ifEmpty { null } }
    dto.capturedAt?.let { document.capturedAt = it }
    dto.notes?.let { document.notes = it.trim().ifEmpty { null } }
    if (document.capturedAt == null) document.capturedAt = Instant.now()
    document.updatedBy = actorId
    return PatientDocumentDto.from(documentRepository.save(document))
  }

  @Transactional
  fun requestOcr(
    hospitalId: UUID,
    documentId: UUID,
    actorId: UUID?,
  ): PatientDocumentDto {
    val document = findDocument(hospitalId, documentId)
    document.ocrStatus = "PENDING"
    document.updatedBy = actorId
    return PatientDocumentDto.from(documentRepository.save(document))
  }

  @Transactional
  fun updateOcr(
    hospitalId: UUID,
    documentId: UUID,
    dto: DocumentOcrUpdateDto,
    actorId: UUID?,
  ): PatientDocumentDto {
    val document = findDocument(hospitalId, documentId)
    val status =
      dto.ocrStatus
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }
    if (status != null) {
      if (status !in ocrStatuses) throw IllegalArgumentException("OCR_STATUS_INVALID")
      if (status == "COMPLETED" && dto.ocrText.isNullOrBlank() && document.ocrText.isNullOrBlank()) {
        throw IllegalArgumentException("OCR_TEXT_REQUIRED")
      }
      document.ocrStatus = status
    }
    dto.ocrText?.let { document.ocrText = it }
    dto.ocrConfidence?.let { confidence ->
      if (confidence < BigDecimal.ZERO || confidence > BigDecimal(100)) {
        throw IllegalArgumentException("OCR_CONFIDENCE_INVALID")
      }
      document.ocrConfidence = confidence
    }
    dto.ocrLanguage?.let { document.ocrLanguage = it.trim().ifEmpty { null } }
    document.updatedBy = actorId
    return PatientDocumentDto.from(documentRepository.save(document))
  }

  @Transactional
  fun verifyDocument(
    hospitalId: UUID,
    documentId: UUID,
    actorId: UUID?,
  ): PatientDocumentDto {
    val document = findDocument(hospitalId, documentId)
    document.verified = true
    document.verifiedBy = actorId
    document.verifiedAt = Instant.now()
    document.updatedBy = actorId
    return PatientDocumentDto.from(documentRepository.save(document))
  }

  private fun findPass(
    hospitalId: UUID,
    id: UUID,
  ): VisitorPass =
    visitorPassRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("VISITOR_PASS_NOT_FOUND")

  private fun findDocument(
    hospitalId: UUID,
    id: UUID,
  ): PatientDocument {
    val document =
      documentRepository.findById(id).orElseThrow { IllegalArgumentException("DOCUMENT_NOT_FOUND") }
    requireSameHospital(hospitalId, document.hospitalId)
    return document
  }

  private fun effectiveStatus(
    pass: VisitorPass,
    now: Instant,
  ): String = if (pass.status == "active" && pass.validUntil != null && pass.validUntil!!.isBefore(now)) "expired" else pass.status
}
