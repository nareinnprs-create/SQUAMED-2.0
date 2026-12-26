package com.squamed.core.terminology.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.terminology.api.TermCodeSystemDto
import com.squamed.core.terminology.api.TermCodeSystemRequest
import com.squamed.core.terminology.api.TermConceptMapDto
import com.squamed.core.terminology.api.TermConceptMapRequest
import com.squamed.core.terminology.api.TermDicomStudyDto
import com.squamed.core.terminology.api.TermDicomStudyRequest
import com.squamed.core.terminology.api.TermFhirResourceDto
import com.squamed.core.terminology.api.TermFhirResourceRequest
import com.squamed.core.terminology.api.TermHl7MessageDto
import com.squamed.core.terminology.api.TermHl7MessageRequest
import com.squamed.core.terminology.api.TermIheDocumentDto
import com.squamed.core.terminology.api.TermIheDocumentRequest
import com.squamed.core.terminology.api.TermNamasteMappingDto
import com.squamed.core.terminology.api.TermNamasteMappingRequest
import com.squamed.core.terminology.api.TermStatusRequest
import com.squamed.core.terminology.domain.TermCodeSystem
import com.squamed.core.terminology.domain.TermConceptMap
import com.squamed.core.terminology.domain.TermDicomStudy
import com.squamed.core.terminology.domain.TermFhirResourceRecord
import com.squamed.core.terminology.domain.TermHl7MessageLog
import com.squamed.core.terminology.domain.TermIheDocument
import com.squamed.core.terminology.domain.TermNamasteMapping
import com.squamed.core.terminology.repository.TermCodeSystemRepository
import com.squamed.core.terminology.repository.TermConceptMapRepository
import com.squamed.core.terminology.repository.TermDicomStudyRepository
import com.squamed.core.terminology.repository.TermFhirResourceRecordRepository
import com.squamed.core.terminology.repository.TermHl7MessageLogRepository
import com.squamed.core.terminology.repository.TermIheDocumentRepository
import com.squamed.core.terminology.repository.TermNamasteMappingRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class TerminologyRegistryService(
  private val codeSystemRepository: TermCodeSystemRepository,
  private val conceptMapRepository: TermConceptMapRepository,
  private val fhirResourceRepository: TermFhirResourceRecordRepository,
  private val hl7MessageRepository: TermHl7MessageLogRepository,
  private val dicomStudyRepository: TermDicomStudyRepository,
  private val iheDocumentRepository: TermIheDocumentRepository,
  private val namasteMappingRepository: TermNamasteMappingRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val CODE_SYSTEM_STATUSES = setOf("ACTIVE", "INACTIVE", "DEPRECATED")
    val EQUIVALENCES = setOf("EQUIVALENT", "RELATED", "NARROWER", "BROADER", "UNMATCHED")
    val MAP_STATUSES = setOf("ACTIVE", "INACTIVE")
    val FHIR_RESOURCE_TYPES = setOf("Patient", "Encounter", "Observation", "DiagnosticReport", "MedicationRequest", "Claim")
    val FHIR_STATUSES = setOf("VALID", "INVALID", "ARCHIVED")
    val HL7_MESSAGE_TYPES = setOf("ADT^A01", "ORU^R01", "ORM^O01")
    val HL7_DIRECTIONS = setOf("INBOUND", "OUTBOUND")
    val HL7_STATUSES = setOf("RECEIVED", "PROCESSED", "FAILED")
    val DICOM_STATUSES = setOf("REGISTERED", "AVAILABLE", "FAILED")
    val IHE_STATUSES = setOf("SUBMITTED", "ACCEPTED", "REJECTED")
  }

  // --- Code systems --------------------------------------------------------
  @Transactional(readOnly = true)
  fun codeSystems(
    hospitalId: UUID,
    status: String?,
  ): List<TermCodeSystemDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CODE_SYSTEM_STATUSES) { "TERM_CODE_SYSTEM_STATUS_INVALID" }
    return codeSystemRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { TermCodeSystemDto.from(it) }
  }

  @Transactional
  fun createCodeSystem(
    hospitalId: UUID,
    req: TermCodeSystemRequest,
  ): TermCodeSystemDto {
    val code =
      req.code
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 64) { "TERM_CODE_SYSTEM_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "TERM_CODE_SYSTEM_NAME_INVALID" }
    require(!codeSystemRepository.existsByHospitalIdAndCode(hospitalId, code)) { "TERM_CODE_SYSTEM_DUPLICATE" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in CODE_SYSTEM_STATUSES) { "TERM_CODE_SYSTEM_STATUS_INVALID" }
    val saved =
      codeSystemRepository.save(
        TermCodeSystem(
          hospitalId = hospitalId,
          code = code,
          name = name,
          codeVersion =
            req.version
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return TermCodeSystemDto.from(saved)
  }

  @Transactional
  fun updateCodeSystemStatus(
    id: UUID,
    hospitalId: UUID,
    req: TermStatusRequest,
  ): TermCodeSystemDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CODE_SYSTEM_STATUSES) { "TERM_CODE_SYSTEM_STATUS_INVALID" }
    val entity =
      codeSystemRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TERM_CODE_SYSTEM_NOT_FOUND")
    entity.status = status
    return TermCodeSystemDto.from(codeSystemRepository.save(entity))
  }

  // --- Concept maps --------------------------------------------------------
  @Transactional(readOnly = true)
  fun conceptMaps(
    hospitalId: UUID,
    status: String?,
    sourceSystem: String?,
  ): List<TermConceptMapDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MAP_STATUSES) { "TERM_CONCEPT_MAP_STATUS_INVALID" }
    val src = sourceSystem?.trim()?.uppercase()?.ifEmpty { null }
    return conceptMapRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { src == null || it.sourceSystem.equals(src, ignoreCase = true) }
      .map { TermConceptMapDto.from(it) }
  }

  @Transactional
  fun createConceptMap(
    hospitalId: UUID,
    req: TermConceptMapRequest,
  ): TermConceptMapDto {
    val sourceSystem =
      req.sourceSystem
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(sourceSystem.isNotEmpty() && sourceSystem.length <= 64) { "TERM_CONCEPT_MAP_SOURCE_SYSTEM_INVALID" }
    val sourceCode = req.sourceCode?.trim().orEmpty()
    require(sourceCode.isNotEmpty() && sourceCode.length <= 64) { "TERM_CONCEPT_MAP_SOURCE_CODE_INVALID" }
    val targetSystem =
      req.targetSystem
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(targetSystem.isNotEmpty() && targetSystem.length <= 64) { "TERM_CONCEPT_MAP_TARGET_SYSTEM_INVALID" }
    val targetCode = req.targetCode?.trim().orEmpty()
    require(targetCode.isNotEmpty() && targetCode.length <= 64) { "TERM_CONCEPT_MAP_TARGET_CODE_INVALID" }
    val equivalence =
      req.equivalence
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "EQUIVALENT"
    require(equivalence in EQUIVALENCES) { "TERM_CONCEPT_MAP_EQUIVALENCE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in MAP_STATUSES) { "TERM_CONCEPT_MAP_STATUS_INVALID" }
    val saved =
      conceptMapRepository.save(
        TermConceptMap(
          hospitalId = hospitalId,
          sourceSystem = sourceSystem,
          sourceCode = sourceCode,
          targetSystem = targetSystem,
          targetCode = targetCode,
          equivalence = equivalence,
          status = status,
        ),
      )
    return TermConceptMapDto.from(saved)
  }

  @Transactional
  fun updateConceptMapStatus(
    id: UUID,
    hospitalId: UUID,
    req: TermStatusRequest,
  ): TermConceptMapDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in MAP_STATUSES) { "TERM_CONCEPT_MAP_STATUS_INVALID" }
    val entity =
      conceptMapRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TERM_CONCEPT_MAP_NOT_FOUND")
    entity.status = status
    return TermConceptMapDto.from(conceptMapRepository.save(entity))
  }

  // --- FHIR resources ------------------------------------------------------
  @Transactional(readOnly = true)
  fun fhirResources(
    hospitalId: UUID,
    patientId: UUID?,
    resourceType: String?,
    status: String?,
  ): List<TermFhirResourceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in FHIR_STATUSES) { "TERM_FHIR_STATUS_INVALID" }
    val type = resourceType?.trim()?.ifEmpty { null }
    if (type != null) require(type in FHIR_RESOURCE_TYPES) { "TERM_FHIR_RESOURCE_TYPE_INVALID" }
    return fhirResourceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { type == null || it.resourceType == type }
      .filter { st == null || it.status == st }
      .map { TermFhirResourceDto.from(it) }
  }

  @Transactional
  fun createFhirResource(
    hospitalId: UUID,
    req: TermFhirResourceRequest,
  ): TermFhirResourceDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val resourceType = req.resourceType?.trim().orEmpty()
    require(resourceType in FHIR_RESOURCE_TYPES) { "TERM_FHIR_RESOURCE_TYPE_INVALID" }
    val resourceId = req.resourceId?.trim().orEmpty()
    require(resourceId.isNotEmpty() && resourceId.length <= 120) { "TERM_FHIR_RESOURCE_ID_INVALID" }
    val fhirVersion =
      req.fhirVersion
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "R4"
    require(fhirVersion.length <= 10) { "TERM_FHIR_VERSION_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "VALID"
    require(status in FHIR_STATUSES) { "TERM_FHIR_STATUS_INVALID" }
    val saved =
      fhirResourceRepository.save(
        TermFhirResourceRecord(
          hospitalId = hospitalId,
          patientId = req.patientId,
          resourceType = resourceType,
          resourceId = resourceId,
          fhirVersion = fhirVersion,
          payload = req.payload?.trim()?.ifEmpty { null },
          status = status,
          validatedAt = if (status == "VALID") Instant.now() else null,
        ),
      )
    if (saved.status == "VALID") publishFhirValidated(saved)
    return TermFhirResourceDto.from(saved)
  }

  @Transactional
  fun updateFhirResourceStatus(
    id: UUID,
    hospitalId: UUID,
    req: TermStatusRequest,
  ): TermFhirResourceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in FHIR_STATUSES) { "TERM_FHIR_STATUS_INVALID" }
    val entity =
      fhirResourceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TERM_FHIR_NOT_FOUND")
    val wasValid = entity.status == "VALID"
    entity.status = status
    if (status == "VALID" && entity.validatedAt == null) entity.validatedAt = Instant.now()
    val saved = fhirResourceRepository.save(entity)
    if (status == "VALID" && !wasValid) publishFhirValidated(saved)
    return TermFhirResourceDto.from(saved)
  }

  private fun publishFhirValidated(resource: TermFhirResourceRecord) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "terminology.fhir_validated",
        occurredAt = Instant.now(),
        source = "terminology",
        entityType = "fhir_resource_record",
        entityId = resource.id,
        hospitalId = resource.hospitalId,
        payload =
          mapOf(
            "fhirResourceId" to resource.id,
            "patientId" to resource.patientId,
            "resourceType" to resource.resourceType,
            "resourceId" to resource.resourceId,
            "fhirVersion" to resource.fhirVersion,
            "status" to resource.status,
            "location" to "TERMINOLOGY",
          ),
      ),
    )
  }

  // --- HL7 messages --------------------------------------------------------
  @Transactional(readOnly = true)
  fun hl7Messages(
    hospitalId: UUID,
    status: String?,
    messageType: String?,
  ): List<TermHl7MessageDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in HL7_STATUSES) { "TERM_HL7_STATUS_INVALID" }
    val type = messageType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in HL7_MESSAGE_TYPES) { "TERM_HL7_MESSAGE_TYPE_INVALID" }
    return hl7MessageRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.messageType == type }
      .map { TermHl7MessageDto.from(it) }
  }

  @Transactional
  fun createHl7Message(
    hospitalId: UUID,
    req: TermHl7MessageRequest,
  ): TermHl7MessageDto {
    val messageType =
      req.messageType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(messageType in HL7_MESSAGE_TYPES) { "TERM_HL7_MESSAGE_TYPE_INVALID" }
    val direction =
      req.direction
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(direction in HL7_DIRECTIONS) { "TERM_HL7_DIRECTION_INVALID" }
    val controlId = req.messageControlId?.trim().orEmpty()
    require(controlId.isNotEmpty() && controlId.length <= 120) { "TERM_HL7_CONTROL_ID_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "RECEIVED"
    require(status in HL7_STATUSES) { "TERM_HL7_STATUS_INVALID" }
    val saved =
      hl7MessageRepository.save(
        TermHl7MessageLog(
          hospitalId = hospitalId,
          messageType = messageType,
          direction = direction,
          messageControlId = controlId,
          payload = req.payload?.trim()?.ifEmpty { null },
          status = status,
          processedAt = if (status == "PROCESSED") Instant.now() else null,
        ),
      )
    if (saved.status == "PROCESSED") publishHl7Processed(saved)
    return TermHl7MessageDto.from(saved)
  }

  @Transactional
  fun updateHl7MessageStatus(
    id: UUID,
    hospitalId: UUID,
    req: TermStatusRequest,
  ): TermHl7MessageDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in HL7_STATUSES) { "TERM_HL7_STATUS_INVALID" }
    val entity =
      hl7MessageRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TERM_HL7_NOT_FOUND")
    val wasProcessed = entity.status == "PROCESSED"
    entity.status = status
    if (status == "PROCESSED") {
      entity.processedAt = Instant.now()
    } else if (status == "RECEIVED") {
      entity.processedAt = null
    }
    val saved = hl7MessageRepository.save(entity)
    if (status == "PROCESSED" && !wasProcessed) publishHl7Processed(saved)
    return TermHl7MessageDto.from(saved)
  }

  private fun publishHl7Processed(message: TermHl7MessageLog) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "terminology.hl7_processed",
        occurredAt = Instant.now(),
        source = "terminology",
        entityType = "hl7_message_log",
        entityId = message.id,
        hospitalId = message.hospitalId,
        payload =
          mapOf(
            "hl7MessageId" to message.id,
            "messageType" to message.messageType,
            "direction" to message.direction,
            "messageControlId" to message.messageControlId,
            "status" to message.status,
            "location" to "TERMINOLOGY",
          ),
      ),
    )
  }

  // --- DICOM studies -------------------------------------------------------
  @Transactional(readOnly = true)
  fun dicomStudies(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<TermDicomStudyDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DICOM_STATUSES) { "TERM_DICOM_STATUS_INVALID" }
    return dicomStudyRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { TermDicomStudyDto.from(it) }
  }

  @Transactional
  fun createDicomStudy(
    hospitalId: UUID,
    req: TermDicomStudyRequest,
  ): TermDicomStudyDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val studyUid = req.studyUid?.trim().orEmpty()
    require(studyUid.isNotEmpty() && studyUid.length <= 128) { "TERM_DICOM_STUDY_UID_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "REGISTERED"
    require(status in DICOM_STATUSES) { "TERM_DICOM_STATUS_INVALID" }
    val saved =
      dicomStudyRepository.save(
        TermDicomStudy(
          hospitalId = hospitalId,
          patientId = req.patientId,
          studyUid = studyUid,
          modality =
            req.modality
              ?.trim()
              ?.uppercase()
              ?.take(20)
              ?.ifEmpty { null },
          accessionNo =
            req.accessionNo
              ?.trim()
              ?.take(64)
              ?.ifEmpty { null },
          pacsUrl =
            req.pacsUrl
              ?.trim()
              ?.take(400)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    publishDicomRegistered(saved)
    return TermDicomStudyDto.from(saved)
  }

  @Transactional
  fun updateDicomStudyStatus(
    id: UUID,
    hospitalId: UUID,
    req: TermStatusRequest,
  ): TermDicomStudyDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DICOM_STATUSES) { "TERM_DICOM_STATUS_INVALID" }
    val entity =
      dicomStudyRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TERM_DICOM_NOT_FOUND")
    entity.status = status
    return TermDicomStudyDto.from(dicomStudyRepository.save(entity))
  }

  private fun publishDicomRegistered(study: TermDicomStudy) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "terminology.dicom_registered",
        occurredAt = Instant.now(),
        source = "terminology",
        entityType = "dicom_study",
        entityId = study.id,
        hospitalId = study.hospitalId,
        payload =
          mapOf(
            "dicomStudyId" to study.id,
            "patientId" to study.patientId,
            "studyUid" to study.studyUid,
            "modality" to study.modality,
            "status" to study.status,
            "location" to "TERMINOLOGY",
          ),
      ),
    )
  }

  // --- IHE documents -------------------------------------------------------
  @Transactional(readOnly = true)
  fun iheDocuments(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<TermIheDocumentDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in IHE_STATUSES) { "TERM_IHE_STATUS_INVALID" }
    return iheDocumentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { TermIheDocumentDto.from(it) }
  }

  @Transactional
  fun createIheDocument(
    hospitalId: UUID,
    req: TermIheDocumentRequest,
  ): TermIheDocumentDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val documentType = req.documentType?.trim().orEmpty()
    require(documentType.isNotEmpty() && documentType.length <= 60) { "TERM_IHE_DOCUMENT_TYPE_INVALID" }
    val documentUid = req.documentUid?.trim().orEmpty()
    require(documentUid.isNotEmpty() && documentUid.length <= 128) { "TERM_IHE_DOCUMENT_UID_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "SUBMITTED"
    require(status in IHE_STATUSES) { "TERM_IHE_STATUS_INVALID" }
    val saved =
      iheDocumentRepository.save(
        TermIheDocument(
          hospitalId = hospitalId,
          patientId = req.patientId,
          documentType = documentType,
          documentUid = documentUid,
          repositoryUrl =
            req.repositoryUrl
              ?.trim()
              ?.take(400)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return TermIheDocumentDto.from(saved)
  }

  @Transactional
  fun updateIheDocumentStatus(
    id: UUID,
    hospitalId: UUID,
    req: TermStatusRequest,
  ): TermIheDocumentDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in IHE_STATUSES) { "TERM_IHE_STATUS_INVALID" }
    val entity =
      iheDocumentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TERM_IHE_NOT_FOUND")
    entity.status = status
    return TermIheDocumentDto.from(iheDocumentRepository.save(entity))
  }

  // --- NAMASTE mappings ----------------------------------------------------
  @Transactional(readOnly = true)
  fun namasteMappings(
    hospitalId: UUID,
    status: String?,
  ): List<TermNamasteMappingDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MAP_STATUSES) { "TERM_NAMASTE_STATUS_INVALID" }
    return namasteMappingRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { TermNamasteMappingDto.from(it) }
  }

  @Transactional
  fun createNamasteMapping(
    hospitalId: UUID,
    req: TermNamasteMappingRequest,
  ): TermNamasteMappingDto {
    val diagnosisCode = req.diagnosisCode?.trim().orEmpty()
    require(diagnosisCode.isNotEmpty() && diagnosisCode.length <= 64) { "TERM_NAMASTE_DIAGNOSIS_CODE_INVALID" }
    val namasteCode = req.namasteCode?.trim().orEmpty()
    require(namasteCode.isNotEmpty() && namasteCode.length <= 64) { "TERM_NAMASTE_CODE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in MAP_STATUSES) { "TERM_NAMASTE_STATUS_INVALID" }
    val saved =
      namasteMappingRepository.save(
        TermNamasteMapping(
          hospitalId = hospitalId,
          diagnosisCode = diagnosisCode,
          namasteCode = namasteCode,
          description =
            req.description
              ?.trim()
              ?.take(300)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return TermNamasteMappingDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val codeSystems = codeSystemRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val conceptMaps = conceptMapRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val fhir = fhirResourceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val hl7 = hl7MessageRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val dicom = dicomStudyRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val ihe = iheDocumentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val namaste = namasteMappingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeCodeSystems" to codeSystems.count { it.status == "ACTIVE" },
      "activeConceptMaps" to conceptMaps.count { it.status == "ACTIVE" },
      "validFhirResources" to fhir.count { it.status == "VALID" },
      "processedHl7Messages" to hl7.count { it.status == "PROCESSED" },
      "availableDicomStudies" to dicom.count { it.status == "AVAILABLE" || it.status == "REGISTERED" },
      "acceptedIheDocuments" to ihe.count { it.status == "ACCEPTED" || it.status == "SUBMITTED" },
      "activeNamasteMappings" to namaste.count { it.status == "ACTIVE" },
      "totalRecords" to (codeSystems.size + conceptMaps.size + fhir.size + hl7.size + dicom.size + ihe.size + namaste.size),
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("TERM_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "TERM_PATIENT_NOT_FOUND" }
  }
}
