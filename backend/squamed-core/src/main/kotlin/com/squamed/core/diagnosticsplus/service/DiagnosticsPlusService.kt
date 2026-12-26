package com.squamed.core.diagnosticsplus.service

import com.squamed.core.diagnosticsplus.api.DiagPlusContrastConsentDto
import com.squamed.core.diagnosticsplus.api.DiagPlusContrastConsentRequest
import com.squamed.core.diagnosticsplus.api.DiagPlusContrastStatusRequest
import com.squamed.core.diagnosticsplus.api.DiagPlusDicomLinkDto
import com.squamed.core.diagnosticsplus.api.DiagPlusDicomLinkRequest
import com.squamed.core.diagnosticsplus.api.DiagPlusHistopathDto
import com.squamed.core.diagnosticsplus.api.DiagPlusHistopathRequest
import com.squamed.core.diagnosticsplus.api.DiagPlusHistopathStatusRequest
import com.squamed.core.diagnosticsplus.api.DiagPlusMicroDto
import com.squamed.core.diagnosticsplus.api.DiagPlusMicroRequest
import com.squamed.core.diagnosticsplus.api.DiagPlusMicroStatusRequest
import com.squamed.core.diagnosticsplus.api.DiagPlusMolecularDto
import com.squamed.core.diagnosticsplus.api.DiagPlusMolecularRequest
import com.squamed.core.diagnosticsplus.api.DiagPlusMolecularStatusRequest
import com.squamed.core.diagnosticsplus.api.DiagPlusPhlebotomyDto
import com.squamed.core.diagnosticsplus.api.DiagPlusPhlebotomyRequest
import com.squamed.core.diagnosticsplus.api.DiagPlusPhlebotomyStatusRequest
import com.squamed.core.diagnosticsplus.api.DiagPlusRadiationDoseDto
import com.squamed.core.diagnosticsplus.api.DiagPlusRadiationDoseRequest
import com.squamed.core.diagnosticsplus.api.DiagPlusTeleradiologyDto
import com.squamed.core.diagnosticsplus.api.DiagPlusTeleradiologyRequest
import com.squamed.core.diagnosticsplus.api.DiagPlusTeleradiologyStatusRequest
import com.squamed.core.diagnosticsplus.domain.DiagPlusContrastConsent
import com.squamed.core.diagnosticsplus.domain.DiagPlusDicomStudyLink
import com.squamed.core.diagnosticsplus.domain.DiagPlusHistopathCase
import com.squamed.core.diagnosticsplus.domain.DiagPlusMicroCulture
import com.squamed.core.diagnosticsplus.domain.DiagPlusMolecularTest
import com.squamed.core.diagnosticsplus.domain.DiagPlusPhlebotomyRound
import com.squamed.core.diagnosticsplus.domain.DiagPlusRadiationDoseRecord
import com.squamed.core.diagnosticsplus.domain.DiagPlusTeleradiologyCase
import com.squamed.core.diagnosticsplus.repository.DiagPlusContrastConsentRepository
import com.squamed.core.diagnosticsplus.repository.DiagPlusDicomStudyLinkRepository
import com.squamed.core.diagnosticsplus.repository.DiagPlusHistopathCaseRepository
import com.squamed.core.diagnosticsplus.repository.DiagPlusMicroCultureRepository
import com.squamed.core.diagnosticsplus.repository.DiagPlusMolecularTestRepository
import com.squamed.core.diagnosticsplus.repository.DiagPlusPhlebotomyRoundRepository
import com.squamed.core.diagnosticsplus.repository.DiagPlusRadiationDoseRecordRepository
import com.squamed.core.diagnosticsplus.repository.DiagPlusTeleradiologyCaseRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class DiagPlusService(
  private val histopathRepository: DiagPlusHistopathCaseRepository,
  private val microRepository: DiagPlusMicroCultureRepository,
  private val molecularRepository: DiagPlusMolecularTestRepository,
  private val phlebotomyRepository: DiagPlusPhlebotomyRoundRepository,
  private val teleradiologyRepository: DiagPlusTeleradiologyCaseRepository,
  private val radiationDoseRepository: DiagPlusRadiationDoseRecordRepository,
  private val contrastConsentRepository: DiagPlusContrastConsentRepository,
  private val dicomLinkRepository: DiagPlusDicomStudyLinkRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val HISTOPATH_STATUSES = setOf("RECEIVED", "PROCESSED", "REPORTED", "AMENDED")
    val MICRO_STATUSES = setOf("COLLECTED", "INCUBATING", "POSITIVE", "NEGATIVE", "REPORTED")
    val MOLECULAR_STATUSES = setOf("ORDERED", "IN_PROGRESS", "RESULTED")
    val PHLEBOTOMY_STATUSES = setOf("SCHEDULED", "COLLECTED", "MISSED")
    val TELERADIOLOGY_STATUSES = setOf("SENT", "REPORTED", "ESCALATED")
    val TELERADIOLOGY_PRIORITIES = setOf("ROUTINE", "URGENT", "STAT")
    val CONTRAST_STATUSES = setOf("PENDING", "CONSENTED", "DECLINED")
    val DICOM_STATUSES = setOf("LINKED", "UNLINKED")
  }

  // --- Histopathology ------------------------------------------------------
  @Transactional(readOnly = true)
  fun histopath(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DiagPlusHistopathDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in HISTOPATH_STATUSES) { "DIAGPLUS_HISTOPATH_STATUS_INVALID" }
    return histopathRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DiagPlusHistopathDto.from(it) }
  }

  @Transactional
  fun createHistopath(
    hospitalId: UUID,
    req: DiagPlusHistopathRequest,
  ): DiagPlusHistopathDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DIAGPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val specimenType = req.specimenType?.trim().orEmpty()
    require(specimenType.isNotEmpty() && specimenType.length <= 120) { "DIAGPLUS_HISTOPATH_SPECIMEN_INVALID" }
    val accessionNo = req.accessionNo?.trim().orEmpty()
    require(accessionNo.isNotEmpty() && accessionNo.length <= 80) { "DIAGPLUS_HISTOPATH_ACCESSION_INVALID" }
    val saved =
      histopathRepository.save(
        DiagPlusHistopathCase(
          hospitalId = hospitalId,
          patientId = patientId,
          specimenType = specimenType,
          accessionNo = accessionNo,
          grossFinding = req.grossFinding?.trim()?.ifEmpty { null },
          microscopy = req.microscopy?.trim()?.ifEmpty { null },
          diagnosis = req.diagnosis?.trim()?.ifEmpty { null },
        ),
      )
    return DiagPlusHistopathDto.from(saved)
  }

  @Transactional
  fun updateHistopathStatus(
    id: UUID,
    hospitalId: UUID,
    req: DiagPlusHistopathStatusRequest,
  ): DiagPlusHistopathDto {
    val status = normalizeRequired(req.status, "DIAGPLUS_HISTOPATH_STATUS_INVALID")
    require(status in HISTOPATH_STATUSES) { "DIAGPLUS_HISTOPATH_STATUS_INVALID" }
    val record =
      histopathRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DIAGPLUS_HISTOPATH_NOT_FOUND")
    val previous = record.status
    record.status = status
    req.grossFinding?.let { record.grossFinding = it.trim().ifEmpty { null } }
    req.microscopy?.let { record.microscopy = it.trim().ifEmpty { null } }
    req.diagnosis?.let { record.diagnosis = it.trim().ifEmpty { null } }
    req.reportedBy?.let { record.reportedBy = it }
    if (status == "REPORTED" || status == "AMENDED") {
      record.reportedAt = record.reportedAt ?: Instant.now()
    }
    val saved = histopathRepository.save(record)
    if ((status == "REPORTED" || status == "AMENDED") && previous != status) {
      publish(
        "diagnosticsplus.histopath_reported",
        "histopath_case",
        saved.id,
        saved.hospitalId,
        mapOf(
          "histopathId" to saved.id,
          "patientId" to saved.patientId,
          "accessionNo" to saved.accessionNo,
          "status" to saved.status,
          "reportedBy" to saved.reportedBy,
        ),
      )
    }
    return DiagPlusHistopathDto.from(saved)
  }

  // --- Microbiology --------------------------------------------------------
  @Transactional(readOnly = true)
  fun micro(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DiagPlusMicroDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in MICRO_STATUSES) { "DIAGPLUS_MICRO_STATUS_INVALID" }
    return microRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DiagPlusMicroDto.from(it) }
  }

  @Transactional
  fun createMicro(
    hospitalId: UUID,
    req: DiagPlusMicroRequest,
  ): DiagPlusMicroDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DIAGPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val specimenType = req.specimenType?.trim().orEmpty()
    require(specimenType.isNotEmpty() && specimenType.length <= 120) { "DIAGPLUS_MICRO_SPECIMEN_INVALID" }
    val saved =
      microRepository.save(
        DiagPlusMicroCulture(
          hospitalId = hospitalId,
          patientId = patientId,
          specimenType = specimenType,
          organism =
            req.organism
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          sensitivity = req.sensitivity?.trim()?.ifEmpty { null },
        ),
      )
    return DiagPlusMicroDto.from(saved)
  }

  @Transactional
  fun updateMicroStatus(
    id: UUID,
    hospitalId: UUID,
    req: DiagPlusMicroStatusRequest,
  ): DiagPlusMicroDto {
    val status = normalizeRequired(req.status, "DIAGPLUS_MICRO_STATUS_INVALID")
    require(status in MICRO_STATUSES) { "DIAGPLUS_MICRO_STATUS_INVALID" }
    val record =
      microRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DIAGPLUS_MICRO_NOT_FOUND")
    val previous = record.status
    record.status = status
    req.organism?.let { record.organism = it.trim().take(200).ifEmpty { null } }
    req.sensitivity?.let { record.sensitivity = it.trim().ifEmpty { null } }
    if (status == "POSITIVE" || status == "NEGATIVE" || status == "REPORTED") {
      record.resultAt = record.resultAt ?: Instant.now()
    }
    val saved = microRepository.save(record)
    if (status == "POSITIVE" && previous != "POSITIVE") {
      publish(
        "diagnosticsplus.critical_micro_positive",
        "micro_culture",
        saved.id,
        saved.hospitalId,
        mapOf(
          "microCultureId" to saved.id,
          "patientId" to saved.patientId,
          "specimenType" to saved.specimenType,
          "organism" to saved.organism,
          "status" to saved.status,
        ),
      )
    }
    return DiagPlusMicroDto.from(saved)
  }

  // --- Molecular -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun molecular(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DiagPlusMolecularDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in MOLECULAR_STATUSES) { "DIAGPLUS_MOLECULAR_STATUS_INVALID" }
    return molecularRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DiagPlusMolecularDto.from(it) }
  }

  @Transactional
  fun createMolecular(
    hospitalId: UUID,
    req: DiagPlusMolecularRequest,
  ): DiagPlusMolecularDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DIAGPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val testCode = req.testCode?.trim().orEmpty()
    require(testCode.isNotEmpty() && testCode.length <= 60) { "DIAGPLUS_MOLECULAR_CODE_INVALID" }
    val testName = req.testName?.trim().orEmpty()
    require(testName.isNotEmpty() && testName.length <= 200) { "DIAGPLUS_MOLECULAR_NAME_INVALID" }
    val saved =
      molecularRepository.save(
        DiagPlusMolecularTest(
          hospitalId = hospitalId,
          patientId = patientId,
          testCode = testCode,
          testName = testName,
          method =
            req.method
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          result = req.result?.trim()?.ifEmpty { null },
        ),
      )
    return DiagPlusMolecularDto.from(saved)
  }

  @Transactional
  fun updateMolecularStatus(
    id: UUID,
    hospitalId: UUID,
    req: DiagPlusMolecularStatusRequest,
  ): DiagPlusMolecularDto {
    val status = normalizeRequired(req.status, "DIAGPLUS_MOLECULAR_STATUS_INVALID")
    require(status in MOLECULAR_STATUSES) { "DIAGPLUS_MOLECULAR_STATUS_INVALID" }
    val record =
      molecularRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DIAGPLUS_MOLECULAR_NOT_FOUND")
    record.status = status
    req.result?.let { record.result = it.trim().ifEmpty { null } }
    if (status == "RESULTED") record.resultedAt = record.resultedAt ?: Instant.now()
    return DiagPlusMolecularDto.from(molecularRepository.save(record))
  }

  // --- Phlebotomy ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun phlebotomy(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DiagPlusPhlebotomyDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in PHLEBOTOMY_STATUSES) { "DIAGPLUS_PHLEBOTOMY_STATUS_INVALID" }
    return phlebotomyRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DiagPlusPhlebotomyDto.from(it) }
  }

  @Transactional
  fun createPhlebotomy(
    hospitalId: UUID,
    req: DiagPlusPhlebotomyRequest,
  ): DiagPlusPhlebotomyDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DIAGPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val ward = req.ward?.trim().orEmpty()
    require(ward.isNotEmpty() && ward.length <= 120) { "DIAGPLUS_PHLEBOTOMY_WARD_INVALID" }
    val scheduledAt = req.scheduledAt ?: throw IllegalArgumentException("DIAGPLUS_PHLEBOTOMY_SCHEDULE_REQUIRED")
    val samples = req.samplesCount ?: 0
    require(samples >= 0) { "DIAGPLUS_PHLEBOTOMY_SAMPLES_INVALID" }
    val saved =
      phlebotomyRepository.save(
        DiagPlusPhlebotomyRound(
          hospitalId = hospitalId,
          ward = ward,
          patientId = patientId,
          collectorId = req.collectorId,
          scheduledAt = scheduledAt,
          samplesCount = samples,
        ),
      )
    return DiagPlusPhlebotomyDto.from(saved)
  }

  @Transactional
  fun updatePhlebotomyStatus(
    id: UUID,
    hospitalId: UUID,
    req: DiagPlusPhlebotomyStatusRequest,
  ): DiagPlusPhlebotomyDto {
    val status = normalizeRequired(req.status, "DIAGPLUS_PHLEBOTOMY_STATUS_INVALID")
    require(status in PHLEBOTOMY_STATUSES) { "DIAGPLUS_PHLEBOTOMY_STATUS_INVALID" }
    val record =
      phlebotomyRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DIAGPLUS_PHLEBOTOMY_NOT_FOUND")
    record.status = status
    if (status == "COLLECTED") record.collectedAt = req.collectedAt ?: record.collectedAt ?: Instant.now()
    if (status == "MISSED") record.collectedAt = null
    req.samplesCount?.let {
      require(it >= 0) { "DIAGPLUS_PHLEBOTOMY_SAMPLES_INVALID" }
      record.samplesCount = it
    }
    return DiagPlusPhlebotomyDto.from(phlebotomyRepository.save(record))
  }

  // --- Teleradiology -------------------------------------------------------
  @Transactional(readOnly = true)
  fun teleradiology(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DiagPlusTeleradiologyDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in TELERADIOLOGY_STATUSES) { "DIAGPLUS_TELERADIOLOGY_STATUS_INVALID" }
    return teleradiologyRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DiagPlusTeleradiologyDto.from(it) }
  }

  @Transactional
  fun createTeleradiology(
    hospitalId: UUID,
    req: DiagPlusTeleradiologyRequest,
  ): DiagPlusTeleradiologyDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DIAGPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val studyType = req.studyType?.trim().orEmpty()
    require(studyType.isNotEmpty() && studyType.length <= 120) { "DIAGPLUS_TELERADIOLOGY_STUDY_INVALID" }
    val priority = normalizeFilter(req.priority) ?: "ROUTINE"
    require(priority in TELERADIOLOGY_PRIORITIES) { "DIAGPLUS_TELERADIOLOGY_PRIORITY_INVALID" }
    val saved =
      teleradiologyRepository.save(
        DiagPlusTeleradiologyCase(
          hospitalId = hospitalId,
          patientId = patientId,
          studyType = studyType,
          remoteRadiologist =
            req.remoteRadiologist
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          priority = priority,
          sentAt = Instant.now(),
        ),
      )
    return DiagPlusTeleradiologyDto.from(saved)
  }

  @Transactional
  fun updateTeleradiologyStatus(
    id: UUID,
    hospitalId: UUID,
    req: DiagPlusTeleradiologyStatusRequest,
  ): DiagPlusTeleradiologyDto {
    val status = normalizeRequired(req.status, "DIAGPLUS_TELERADIOLOGY_STATUS_INVALID")
    require(status in TELERADIOLOGY_STATUSES) { "DIAGPLUS_TELERADIOLOGY_STATUS_INVALID" }
    val record =
      teleradiologyRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DIAGPLUS_TELERADIOLOGY_NOT_FOUND")
    val previous = record.status
    record.status = status
    req.reportSummary?.let { record.reportSummary = it.trim().ifEmpty { null } }
    if (status == "REPORTED") record.reportedAt = record.reportedAt ?: Instant.now()
    val saved = teleradiologyRepository.save(record)
    if (status == "REPORTED" && previous != "REPORTED") {
      publish(
        "diagnosticsplus.teleradiology_reported",
        "teleradiology_case",
        saved.id,
        saved.hospitalId,
        mapOf(
          "teleradiologyCaseId" to saved.id,
          "patientId" to saved.patientId,
          "studyType" to saved.studyType,
          "priority" to saved.priority,
          "status" to saved.status,
        ),
      )
    }
    return DiagPlusTeleradiologyDto.from(saved)
  }

  // --- Radiation dose ------------------------------------------------------
  @Transactional(readOnly = true)
  fun radiationDose(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DiagPlusRadiationDoseDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st == "RECORDED") { "DIAGPLUS_DOSE_STATUS_INVALID" }
    return radiationDoseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DiagPlusRadiationDoseDto.from(it) }
  }

  @Transactional
  fun createRadiationDose(
    hospitalId: UUID,
    req: DiagPlusRadiationDoseRequest,
  ): DiagPlusRadiationDoseDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DIAGPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val modality =
      req.modality
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(modality.isNotEmpty() && modality.length <= 60) { "DIAGPLUS_DOSE_MODALITY_INVALID" }
    val studyType = req.studyType?.trim().orEmpty()
    require(studyType.isNotEmpty() && studyType.length <= 120) { "DIAGPLUS_DOSE_STUDY_INVALID" }
    val dose = req.doseMsv ?: throw IllegalArgumentException("DIAGPLUS_DOSE_REQUIRED")
    require(dose >= BigDecimal.ZERO) { "DIAGPLUS_DOSE_INVALID" }
    val saved =
      radiationDoseRepository.save(
        DiagPlusRadiationDoseRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          modality = modality,
          studyType = studyType,
          doseMsv = dose,
          bodyPart =
            req.bodyPart
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          aerbReference =
            req.aerbReference
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          recordedAt = Instant.now(),
        ),
      )
    return DiagPlusRadiationDoseDto.from(saved)
  }

  // --- Contrast consent ----------------------------------------------------
  @Transactional(readOnly = true)
  fun contrastConsents(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DiagPlusContrastConsentDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in CONTRAST_STATUSES) { "DIAGPLUS_CONTRAST_STATUS_INVALID" }
    return contrastConsentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DiagPlusContrastConsentDto.from(it) }
  }

  @Transactional
  fun createContrastConsent(
    hospitalId: UUID,
    req: DiagPlusContrastConsentRequest,
  ): DiagPlusContrastConsentDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DIAGPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val studyType = req.studyType?.trim().orEmpty()
    require(studyType.isNotEmpty() && studyType.length <= 120) { "DIAGPLUS_CONTRAST_STUDY_INVALID" }
    req.egfr?.let { require(it >= BigDecimal.ZERO) { "DIAGPLUS_CONTRAST_EGFR_INVALID" } }
    val saved =
      contrastConsentRepository.save(
        DiagPlusContrastConsent(
          hospitalId = hospitalId,
          patientId = patientId,
          studyType = studyType,
          contrastAgent =
            req.contrastAgent
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          egfr = req.egfr,
          allergyScreened = req.allergyScreened ?: false,
        ),
      )
    return DiagPlusContrastConsentDto.from(saved)
  }

  @Transactional
  fun updateContrastStatus(
    id: UUID,
    hospitalId: UUID,
    req: DiagPlusContrastStatusRequest,
  ): DiagPlusContrastConsentDto {
    val status = normalizeRequired(req.status, "DIAGPLUS_CONTRAST_STATUS_INVALID")
    require(status in CONTRAST_STATUSES) { "DIAGPLUS_CONTRAST_STATUS_INVALID" }
    val record =
      contrastConsentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DIAGPLUS_CONTRAST_NOT_FOUND")
    val previous = record.status
    record.status = status
    req.consentedBy?.let { record.consentedBy = it }
    req.egfr?.let {
      require(it >= BigDecimal.ZERO) { "DIAGPLUS_CONTRAST_EGFR_INVALID" }
      record.egfr = it
    }
    req.allergyScreened?.let { record.allergyScreened = it }
    if (status == "CONSENTED") record.consentedAt = record.consentedAt ?: Instant.now()
    if (status == "DECLINED") record.consentedAt = null
    val saved = contrastConsentRepository.save(record)
    if (status == "CONSENTED" && previous != "CONSENTED") {
      publish(
        "diagnosticsplus.contrast_consented",
        "contrast_consent",
        saved.id,
        saved.hospitalId,
        mapOf(
          "contrastConsentId" to saved.id,
          "patientId" to saved.patientId,
          "studyType" to saved.studyType,
          "contrastAgent" to saved.contrastAgent,
          "status" to saved.status,
        ),
      )
    }
    return DiagPlusContrastConsentDto.from(saved)
  }

  // --- DICOM links ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun dicomLinks(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DiagPlusDicomLinkDto> {
    val st = normalizeFilter(status)
    if (st != null) require(st in DICOM_STATUSES) { "DIAGPLUS_DICOM_STATUS_INVALID" }
    return dicomLinkRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DiagPlusDicomLinkDto.from(it) }
  }

  @Transactional
  fun createDicomLink(
    hospitalId: UUID,
    req: DiagPlusDicomLinkRequest,
  ): DiagPlusDicomLinkDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DIAGPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val accessionNo = req.accessionNo?.trim().orEmpty()
    require(accessionNo.isNotEmpty() && accessionNo.length <= 80) { "DIAGPLUS_DICOM_ACCESSION_INVALID" }
    val studyUid = req.studyUid?.trim().orEmpty()
    require(studyUid.isNotEmpty() && studyUid.length <= 200) { "DIAGPLUS_DICOM_STUDY_UID_INVALID" }
    val saved =
      dicomLinkRepository.save(
        DiagPlusDicomStudyLink(
          hospitalId = hospitalId,
          patientId = patientId,
          accessionNo = accessionNo,
          studyUid = studyUid,
          pacsUrl =
            req.pacsUrl
              ?.trim()
              ?.take(400)
              ?.ifEmpty { null },
          modality =
            req.modality
              ?.trim()
              ?.uppercase()
              ?.take(40)
              ?.ifEmpty { null },
          linkedAt = Instant.now(),
        ),
      )
    return DiagPlusDicomLinkDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val histopath = histopathRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val micro = microRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val molecular = molecularRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val phlebotomy = phlebotomyRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val teleradiology = teleradiologyRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val dose = radiationDoseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val contrast = contrastConsentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val dicom = dicomLinkRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "pendingHistopath" to histopath.count { it.status == "RECEIVED" || it.status == "PROCESSED" },
      "activeMicro" to micro.count { it.status == "COLLECTED" || it.status == "INCUBATING" || it.status == "POSITIVE" },
      "pendingMolecular" to molecular.count { it.status == "ORDERED" || it.status == "IN_PROGRESS" },
      "scheduledPhlebotomy" to phlebotomy.count { it.status == "SCHEDULED" },
      "openTeleradiology" to teleradiology.count { it.status == "SENT" || it.status == "ESCALATED" },
      "radiationDoseRecords" to dose.size,
      "pendingContrastConsents" to contrast.count { it.status == "PENDING" },
      "linkedDicomStudies" to dicom.count { it.status == "LINKED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalizeFilter(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun normalizeRequired(
    value: String?,
    code: String,
  ): String {
    val normalized = normalizeFilter(value).orEmpty()
    require(normalized.isNotEmpty()) { code }
    return normalized
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "diagnosticsplus",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "DIAGNOSTICS_PLUS"),
      ),
    )
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("DIAGPLUS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "DIAGPLUS_PATIENT_NOT_FOUND" }
    return patient
  }
}
