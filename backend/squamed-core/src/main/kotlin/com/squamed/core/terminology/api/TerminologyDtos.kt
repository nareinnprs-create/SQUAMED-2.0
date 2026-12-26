package com.squamed.core.terminology.api

import com.squamed.core.terminology.domain.TermCodeSystem
import com.squamed.core.terminology.domain.TermConceptMap
import com.squamed.core.terminology.domain.TermDicomStudy
import com.squamed.core.terminology.domain.TermFhirResourceRecord
import com.squamed.core.terminology.domain.TermHl7MessageLog
import com.squamed.core.terminology.domain.TermIheDocument
import com.squamed.core.terminology.domain.TermNamasteMapping
import java.time.Instant
import java.util.UUID

data class TermCodeSystemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val code: String,
  val name: String,
  val version: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: TermCodeSystem) =
      TermCodeSystemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        code = entity.code,
        name = entity.name,
        version = entity.codeVersion,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TermCodeSystemRequest(
  val code: String? = null,
  val name: String? = null,
  val version: String? = null,
  val status: String? = null,
)

data class TermStatusRequest(
  val status: String? = null,
)

data class TermConceptMapDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val sourceSystem: String,
  val sourceCode: String,
  val targetSystem: String,
  val targetCode: String,
  val equivalence: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: TermConceptMap) =
      TermConceptMapDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        sourceSystem = entity.sourceSystem,
        sourceCode = entity.sourceCode,
        targetSystem = entity.targetSystem,
        targetCode = entity.targetCode,
        equivalence = entity.equivalence,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TermConceptMapRequest(
  val sourceSystem: String? = null,
  val sourceCode: String? = null,
  val targetSystem: String? = null,
  val targetCode: String? = null,
  val equivalence: String? = null,
  val status: String? = null,
)

data class TermFhirResourceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val resourceType: String,
  val resourceId: String,
  val fhirVersion: String,
  val payload: String?,
  val status: String,
  val validatedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: TermFhirResourceRecord) =
      TermFhirResourceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        resourceType = entity.resourceType,
        resourceId = entity.resourceId,
        fhirVersion = entity.fhirVersion,
        payload = entity.payload,
        status = entity.status,
        validatedAt = entity.validatedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TermFhirResourceRequest(
  val patientId: UUID? = null,
  val resourceType: String? = null,
  val resourceId: String? = null,
  val fhirVersion: String? = null,
  val payload: String? = null,
  val status: String? = null,
)

data class TermHl7MessageDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val messageType: String,
  val direction: String,
  val messageControlId: String,
  val payload: String?,
  val status: String,
  val processedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: TermHl7MessageLog) =
      TermHl7MessageDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        messageType = entity.messageType,
        direction = entity.direction,
        messageControlId = entity.messageControlId,
        payload = entity.payload,
        status = entity.status,
        processedAt = entity.processedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TermHl7MessageRequest(
  val messageType: String? = null,
  val direction: String? = null,
  val messageControlId: String? = null,
  val payload: String? = null,
  val status: String? = null,
)

data class TermDicomStudyDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val studyUid: String,
  val modality: String?,
  val accessionNo: String?,
  val pacsUrl: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: TermDicomStudy) =
      TermDicomStudyDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        studyUid = entity.studyUid,
        modality = entity.modality,
        accessionNo = entity.accessionNo,
        pacsUrl = entity.pacsUrl,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TermDicomStudyRequest(
  val patientId: UUID? = null,
  val studyUid: String? = null,
  val modality: String? = null,
  val accessionNo: String? = null,
  val pacsUrl: String? = null,
  val status: String? = null,
)

data class TermIheDocumentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val documentType: String,
  val documentUid: String,
  val repositoryUrl: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: TermIheDocument) =
      TermIheDocumentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        documentType = entity.documentType,
        documentUid = entity.documentUid,
        repositoryUrl = entity.repositoryUrl,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TermIheDocumentRequest(
  val patientId: UUID? = null,
  val documentType: String? = null,
  val documentUid: String? = null,
  val repositoryUrl: String? = null,
  val status: String? = null,
)

data class TermNamasteMappingDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val diagnosisCode: String,
  val namasteCode: String,
  val description: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: TermNamasteMapping) =
      TermNamasteMappingDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        diagnosisCode = entity.diagnosisCode,
        namasteCode = entity.namasteCode,
        description = entity.description,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TermNamasteMappingRequest(
  val diagnosisCode: String? = null,
  val namasteCode: String? = null,
  val description: String? = null,
  val status: String? = null,
)
