package com.squamed.core.programsplus.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.programsplus.api.ProgPlusAefiDto
import com.squamed.core.programsplus.api.ProgPlusAefiRequest
import com.squamed.core.programsplus.api.ProgPlusAefiStatusRequest
import com.squamed.core.programsplus.api.ProgPlusHepatitisDto
import com.squamed.core.programsplus.api.ProgPlusHepatitisRequest
import com.squamed.core.programsplus.api.ProgPlusHivIctcDto
import com.squamed.core.programsplus.api.ProgPlusHivIctcRequest
import com.squamed.core.programsplus.api.ProgPlusHivStatusRequest
import com.squamed.core.programsplus.api.ProgPlusHwcVisitDto
import com.squamed.core.programsplus.api.ProgPlusHwcVisitRequest
import com.squamed.core.programsplus.api.ProgPlusNikshayDto
import com.squamed.core.programsplus.api.ProgPlusNikshayRequest
import com.squamed.core.programsplus.api.ProgPlusNikshayStatusRequest
import com.squamed.core.programsplus.api.ProgPlusNppcdDto
import com.squamed.core.programsplus.api.ProgPlusNppcdRequest
import com.squamed.core.programsplus.api.ProgPlusOutbreakAlertDto
import com.squamed.core.programsplus.api.ProgPlusOutbreakAlertRequest
import com.squamed.core.programsplus.api.ProgPlusRabiesDto
import com.squamed.core.programsplus.api.ProgPlusRabiesRequest
import com.squamed.core.programsplus.api.ProgPlusRabiesStatusRequest
import com.squamed.core.programsplus.api.ProgPlusRareDiseaseDto
import com.squamed.core.programsplus.api.ProgPlusRareDiseaseRequest
import com.squamed.core.programsplus.api.ProgPlusStatusRequest
import com.squamed.core.programsplus.api.ProgPlusStiDto
import com.squamed.core.programsplus.api.ProgPlusStiRequest
import com.squamed.core.programsplus.api.ProgPlusTelemanasDto
import com.squamed.core.programsplus.api.ProgPlusTelemanasRequest
import com.squamed.core.programsplus.api.ProgPlusTelemanasStatusRequest
import com.squamed.core.programsplus.api.ProgPlusVectorDto
import com.squamed.core.programsplus.api.ProgPlusVectorRequest
import com.squamed.core.programsplus.api.ProgPlusVectorStatusRequest
import com.squamed.core.programsplus.domain.ProgPlusAefiRecord
import com.squamed.core.programsplus.domain.ProgPlusHepatitisCase
import com.squamed.core.programsplus.domain.ProgPlusHivIctcRecord
import com.squamed.core.programsplus.domain.ProgPlusHwcVisit
import com.squamed.core.programsplus.domain.ProgPlusNikshaySubmission
import com.squamed.core.programsplus.domain.ProgPlusNppcdScreening
import com.squamed.core.programsplus.domain.ProgPlusOutbreakAlert
import com.squamed.core.programsplus.domain.ProgPlusRabiesCase
import com.squamed.core.programsplus.domain.ProgPlusRareDiseaseCase
import com.squamed.core.programsplus.domain.ProgPlusStiCase
import com.squamed.core.programsplus.domain.ProgPlusTelemanasFollowup
import com.squamed.core.programsplus.domain.ProgPlusVectorBorneCase
import com.squamed.core.programsplus.repository.ProgPlusAefiRepository
import com.squamed.core.programsplus.repository.ProgPlusHepatitisRepository
import com.squamed.core.programsplus.repository.ProgPlusHivIctcRepository
import com.squamed.core.programsplus.repository.ProgPlusHwcVisitRepository
import com.squamed.core.programsplus.repository.ProgPlusNikshayRepository
import com.squamed.core.programsplus.repository.ProgPlusNppcdRepository
import com.squamed.core.programsplus.repository.ProgPlusOutbreakAlertRepository
import com.squamed.core.programsplus.repository.ProgPlusRabiesRepository
import com.squamed.core.programsplus.repository.ProgPlusRareDiseaseRepository
import com.squamed.core.programsplus.repository.ProgPlusStiRepository
import com.squamed.core.programsplus.repository.ProgPlusTelemanasRepository
import com.squamed.core.programsplus.repository.ProgPlusVectorBorneRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class ProgPlusService(
  private val hivRepository: ProgPlusHivIctcRepository,
  private val vectorRepository: ProgPlusVectorBorneRepository,
  private val rabiesRepository: ProgPlusRabiesRepository,
  private val hepatitisRepository: ProgPlusHepatitisRepository,
  private val stiRepository: ProgPlusStiRepository,
  private val aefiRepository: ProgPlusAefiRepository,
  private val nppcdRepository: ProgPlusNppcdRepository,
  private val rareDiseaseRepository: ProgPlusRareDiseaseRepository,
  private val hwcVisitRepository: ProgPlusHwcVisitRepository,
  private val nikshayRepository: ProgPlusNikshayRepository,
  private val telemanasRepository: ProgPlusTelemanasRepository,
  private val outbreakAlertRepository: ProgPlusOutbreakAlertRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val HIV_RESULTS = setOf("REACTIVE", "NON_REACTIVE")
    val HIV_STATUSES = setOf("TESTED", "REACTIVE", "LINKED_TO_CARE", "NON_REACTIVE")
    val VECTOR_DISEASES = setOf("MALARIA", "DENGUE", "CHIKUNGUNYA", "SCRUB_TYPHUS", "LEPTOSPIROSIS")
    val VECTOR_STATUSES = setOf("SUSPECTED", "CONFIRMED", "TREATED", "REPORTED")
    val RABIES_STATUSES = setOf("TREATING", "COMPLETED", "REFERRED")
    val HEPATITIS_STATUSES = setOf("CONFIRMED", "TREATED", "CLOSED")
    val STI_STATUSES = setOf("TREATED", "FOLLOW_UP", "CLOSED")
    val AEFI_STATUSES = setOf("REPORTED", "UNDER_REVIEW", "CLOSED")
    val NPPCD_STATUSES = setOf("SCREENED", "REFERRED")
    val RARE_DISEASE_STATUSES = setOf("ENROLLED", "FOLLOW_UP", "CLOSED")
    val HWC_STATUSES = setOf("COMPLETED", "REFERRED")
    val NIKSHAY_STATUSES = setOf("PENDING", "SUBMITTED", "ACCEPTED", "REJECTED")
    val TELEMANAS_STATUSES = setOf("PLANNED", "CONTACTED", "COMPLETED", "LOST")
    val OUTBREAK_STATUSES = setOf("OPEN", "CONTAINED", "CLOSED")
  }

  // --- HIV / ICTC ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun hivIctc(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ProgPlusHivIctcDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in HIV_STATUSES) { "PROGPLUS_HIV_STATUS_INVALID" }
    return hivRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ProgPlusHivIctcDto.from(it) }
  }

  @Transactional
  fun createHivIctc(
    hospitalId: UUID,
    req: ProgPlusHivIctcRequest,
  ): ProgPlusHivIctcDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val testType = req.testType?.trim().orEmpty()
    require(testType.isNotEmpty() && testType.length <= 60) { "PROGPLUS_HIV_TEST_TYPE_INVALID" }
    val result =
      req.result
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(result in HIV_RESULTS) { "PROGPLUS_HIV_RESULT_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "TESTED"
    require(status in HIV_STATUSES) { "PROGPLUS_HIV_STATUS_INVALID" }
    val saved =
      hivRepository.save(
        ProgPlusHivIctcRecord(
          hospitalId = hospitalId,
          patientId = req.patientId,
          testType = testType,
          result = result,
          linkageStatus =
            req.linkageStatus
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          status = status,
          testedAt = req.testedAt ?: Instant.now(),
        ),
      )
    return ProgPlusHivIctcDto.from(saved)
  }

  @Transactional
  fun updateHivIctcStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProgPlusHivStatusRequest,
  ): ProgPlusHivIctcDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in HIV_STATUSES) { "PROGPLUS_HIV_STATUS_INVALID" }
    val record = hivRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PROGPLUS_HIV_NOT_FOUND")
    record.status = status
    req.linkageStatus?.let { record.linkageStatus = it.trim().take(40).ifEmpty { null } }
    return ProgPlusHivIctcDto.from(hivRepository.save(record))
  }

  // --- Vector-borne --------------------------------------------------------
  @Transactional(readOnly = true)
  fun vectorBorne(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    disease: String?,
  ): List<ProgPlusVectorDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in VECTOR_STATUSES) { "PROGPLUS_VECTOR_STATUS_INVALID" }
    val dis = disease?.trim()?.uppercase()?.ifEmpty { null }
    if (dis != null) require(dis in VECTOR_DISEASES) { "PROGPLUS_VECTOR_DISEASE_INVALID" }
    return vectorRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { dis == null || it.disease == dis }
      .map { ProgPlusVectorDto.from(it) }
  }

  @Transactional
  fun createVectorBorne(
    hospitalId: UUID,
    req: ProgPlusVectorRequest,
  ): ProgPlusVectorDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val disease =
      req.disease
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(disease in VECTOR_DISEASES) { "PROGPLUS_VECTOR_DISEASE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "SUSPECTED"
    require(status in VECTOR_STATUSES) { "PROGPLUS_VECTOR_STATUS_INVALID" }
    val saved =
      vectorRepository.save(
        ProgPlusVectorBorneCase(
          hospitalId = hospitalId,
          patientId = req.patientId,
          disease = disease,
          confirmation =
            req.confirmation
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          status = status,
          reportedToIdsp = req.reportedToIdsp ?: false,
        ),
      )
    if (saved.status == "CONFIRMED" && saved.reportedToIdsp) publishIdspReported(saved)
    return ProgPlusVectorDto.from(saved)
  }

  @Transactional
  fun updateVectorBorneStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProgPlusVectorStatusRequest,
  ): ProgPlusVectorDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in VECTOR_STATUSES) { "PROGPLUS_VECTOR_STATUS_INVALID" }
    val record = vectorRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PROGPLUS_VECTOR_NOT_FOUND")
    val wasReported = record.status == "CONFIRMED" && record.reportedToIdsp
    record.status = status
    req.confirmation?.let { record.confirmation = it.trim().take(80).ifEmpty { null } }
    req.reportedToIdsp?.let { record.reportedToIdsp = it }
    val saved = vectorRepository.save(record)
    if (saved.status == "CONFIRMED" && saved.reportedToIdsp && !wasReported) publishIdspReported(saved)
    return ProgPlusVectorDto.from(saved)
  }

  private fun publishIdspReported(case: ProgPlusVectorBorneCase) {
    publish(
      "programsplus.idsp_reported",
      "vector_borne_case",
      case.id,
      case.hospitalId,
      mapOf(
        "caseId" to case.id,
        "patientId" to case.patientId,
        "disease" to case.disease,
        "status" to case.status,
        "reportedToIdsp" to case.reportedToIdsp,
        "location" to "PROGRAMS_PLUS",
      ),
    )
  }

  // --- Rabies --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun rabies(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ProgPlusRabiesDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RABIES_STATUSES) { "PROGPLUS_RABIES_STATUS_INVALID" }
    return rabiesRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ProgPlusRabiesDto.from(it) }
  }

  @Transactional
  fun createRabies(
    hospitalId: UUID,
    req: ProgPlusRabiesRequest,
  ): ProgPlusRabiesDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val category = req.exposureCategory?.trim().orEmpty()
    require(category.isNotEmpty() && category.length <= 20) { "PROGPLUS_RABIES_CATEGORY_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "TREATING"
    require(status in RABIES_STATUSES) { "PROGPLUS_RABIES_STATUS_INVALID" }
    val saved =
      rabiesRepository.save(
        ProgPlusRabiesCase(
          hospitalId = hospitalId,
          patientId = req.patientId,
          exposureCategory = category,
          asvGiven = req.asvGiven ?: false,
          arvGiven = req.arvGiven ?: false,
          status = status,
        ),
      )
    return ProgPlusRabiesDto.from(saved)
  }

  @Transactional
  fun updateRabiesStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProgPlusRabiesStatusRequest,
  ): ProgPlusRabiesDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RABIES_STATUSES) { "PROGPLUS_RABIES_STATUS_INVALID" }
    val record = rabiesRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PROGPLUS_RABIES_NOT_FOUND")
    record.status = status
    req.asvGiven?.let { record.asvGiven = it }
    req.arvGiven?.let { record.arvGiven = it }
    return ProgPlusRabiesDto.from(rabiesRepository.save(record))
  }

  // --- Hepatitis -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun hepatitis(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ProgPlusHepatitisDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in HEPATITIS_STATUSES) { "PROGPLUS_HEPATITIS_STATUS_INVALID" }
    return hepatitisRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ProgPlusHepatitisDto.from(it) }
  }

  @Transactional
  fun createHepatitis(
    hospitalId: UUID,
    req: ProgPlusHepatitisRequest,
  ): ProgPlusHepatitisDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val type =
      req.hepatitisType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type.isNotEmpty() && type.length <= 20) { "PROGPLUS_HEPATITIS_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "CONFIRMED"
    require(status in HEPATITIS_STATUSES) { "PROGPLUS_HEPATITIS_STATUS_INVALID" }
    val saved =
      hepatitisRepository.save(
        ProgPlusHepatitisCase(
          hospitalId = hospitalId,
          patientId = req.patientId,
          hepatitisType = type,
          status = status,
        ),
      )
    return ProgPlusHepatitisDto.from(saved)
  }

  @Transactional
  fun updateHepatitisStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProgPlusStatusRequest,
  ): ProgPlusHepatitisDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in HEPATITIS_STATUSES) { "PROGPLUS_HEPATITIS_STATUS_INVALID" }
    val record = hepatitisRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PROGPLUS_HEPATITIS_NOT_FOUND")
    record.status = status
    return ProgPlusHepatitisDto.from(hepatitisRepository.save(record))
  }

  // --- STI -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun sti(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ProgPlusStiDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in STI_STATUSES) { "PROGPLUS_STI_STATUS_INVALID" }
    return stiRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ProgPlusStiDto.from(it) }
  }

  @Transactional
  fun createSti(
    hospitalId: UUID,
    req: ProgPlusStiRequest,
  ): ProgPlusStiDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val syndrome = req.syndrome?.trim().orEmpty()
    require(syndrome.isNotEmpty() && syndrome.length <= 120) { "PROGPLUS_STI_SYNDROME_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "TREATED"
    require(status in STI_STATUSES) { "PROGPLUS_STI_STATUS_INVALID" }
    val saved =
      stiRepository.save(
        ProgPlusStiCase(
          hospitalId = hospitalId,
          patientId = req.patientId,
          syndrome = syndrome,
          status = status,
        ),
      )
    return ProgPlusStiDto.from(saved)
  }

  @Transactional
  fun updateStiStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProgPlusStatusRequest,
  ): ProgPlusStiDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in STI_STATUSES) { "PROGPLUS_STI_STATUS_INVALID" }
    val record = stiRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PROGPLUS_STI_NOT_FOUND")
    record.status = status
    return ProgPlusStiDto.from(stiRepository.save(record))
  }

  // --- AEFI ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun aefi(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ProgPlusAefiDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in AEFI_STATUSES) { "PROGPLUS_AEFI_STATUS_INVALID" }
    return aefiRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ProgPlusAefiDto.from(it) }
  }

  @Transactional
  fun createAefi(
    hospitalId: UUID,
    req: ProgPlusAefiRequest,
  ): ProgPlusAefiDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val vaccineCode = req.vaccineCode?.trim().orEmpty()
    require(vaccineCode.isNotEmpty() && vaccineCode.length <= 40) { "PROGPLUS_AEFI_VACCINE_INVALID" }
    val severity =
      req.severity
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(severity.isNotEmpty() && severity.length <= 20) { "PROGPLUS_AEFI_SEVERITY_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "REPORTED"
    require(status in AEFI_STATUSES) { "PROGPLUS_AEFI_STATUS_INVALID" }
    val saved =
      aefiRepository.save(
        ProgPlusAefiRecord(
          hospitalId = hospitalId,
          patientId = req.patientId,
          vaccineCode = vaccineCode,
          reaction = req.reaction?.trim()?.ifEmpty { null },
          severity = severity,
          status = status,
        ),
      )
    publish(
      "programsplus.aefi_reported",
      "aefi_record",
      saved.id,
      hospitalId,
      mapOf(
        "aefiId" to saved.id,
        "patientId" to saved.patientId,
        "vaccineCode" to saved.vaccineCode,
        "severity" to saved.severity,
        "status" to saved.status,
        "location" to "PROGRAMS_PLUS",
      ),
    )
    return ProgPlusAefiDto.from(saved)
  }

  @Transactional
  fun updateAefiStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProgPlusAefiStatusRequest,
  ): ProgPlusAefiDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in AEFI_STATUSES) { "PROGPLUS_AEFI_STATUS_INVALID" }
    val record = aefiRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PROGPLUS_AEFI_NOT_FOUND")
    record.status = status
    req.reviewedBy?.let {
      record.reviewedBy = it
      record.reviewedAt = Instant.now()
    }
    return ProgPlusAefiDto.from(aefiRepository.save(record))
  }

  // --- NPPCD ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun nppcd(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ProgPlusNppcdDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in NPPCD_STATUSES) { "PROGPLUS_NPPCD_STATUS_INVALID" }
    return nppcdRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ProgPlusNppcdDto.from(it) }
  }

  @Transactional
  fun createNppcd(
    hospitalId: UUID,
    req: ProgPlusNppcdRequest,
  ): ProgPlusNppcdDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "SCREENED"
    require(status in NPPCD_STATUSES) { "PROGPLUS_NPPCD_STATUS_INVALID" }
    val saved =
      nppcdRepository.save(
        ProgPlusNppcdScreening(
          hospitalId = hospitalId,
          patientId = req.patientId,
          hearingScreening =
            req.hearingScreening
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return ProgPlusNppcdDto.from(saved)
  }

  @Transactional
  fun updateNppcdStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProgPlusStatusRequest,
  ): ProgPlusNppcdDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in NPPCD_STATUSES) { "PROGPLUS_NPPCD_STATUS_INVALID" }
    val record = nppcdRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PROGPLUS_NPPCD_NOT_FOUND")
    record.status = status
    return ProgPlusNppcdDto.from(nppcdRepository.save(record))
  }

  // --- Rare disease --------------------------------------------------------
  @Transactional(readOnly = true)
  fun rareDisease(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ProgPlusRareDiseaseDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RARE_DISEASE_STATUSES) { "PROGPLUS_RARE_STATUS_INVALID" }
    return rareDiseaseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ProgPlusRareDiseaseDto.from(it) }
  }

  @Transactional
  fun createRareDisease(
    hospitalId: UUID,
    req: ProgPlusRareDiseaseRequest,
  ): ProgPlusRareDiseaseDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val diseaseName = req.diseaseName?.trim().orEmpty()
    require(diseaseName.isNotEmpty() && diseaseName.length <= 160) { "PROGPLUS_RARE_DISEASE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ENROLLED"
    require(status in RARE_DISEASE_STATUSES) { "PROGPLUS_RARE_STATUS_INVALID" }
    val saved =
      rareDiseaseRepository.save(
        ProgPlusRareDiseaseCase(
          hospitalId = hospitalId,
          patientId = req.patientId,
          diseaseName = diseaseName,
          status = status,
        ),
      )
    return ProgPlusRareDiseaseDto.from(saved)
  }

  @Transactional
  fun updateRareDiseaseStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProgPlusStatusRequest,
  ): ProgPlusRareDiseaseDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RARE_DISEASE_STATUSES) { "PROGPLUS_RARE_STATUS_INVALID" }
    val record = rareDiseaseRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PROGPLUS_RARE_NOT_FOUND")
    record.status = status
    return ProgPlusRareDiseaseDto.from(rareDiseaseRepository.save(record))
  }

  // --- HWC visits ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun hwcVisits(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ProgPlusHwcVisitDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in HWC_STATUSES) { "PROGPLUS_HWC_STATUS_INVALID" }
    return hwcVisitRepository
      .findByHospitalIdOrderByVisitDateDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ProgPlusHwcVisitDto.from(it) }
  }

  @Transactional
  fun createHwcVisit(
    hospitalId: UUID,
    req: ProgPlusHwcVisitRequest,
  ): ProgPlusHwcVisitDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val code = req.hwcCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "PROGPLUS_HWC_CODE_INVALID" }
    val visitDate = req.visitDate ?: throw IllegalArgumentException("PROGPLUS_HWC_VISIT_DATE_REQUIRED")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "COMPLETED"
    require(status in HWC_STATUSES) { "PROGPLUS_HWC_STATUS_INVALID" }
    val saved =
      hwcVisitRepository.save(
        ProgPlusHwcVisit(
          hospitalId = hospitalId,
          patientId = req.patientId,
          hwcCode = code,
          services = req.services?.trim()?.ifEmpty { null },
          visitDate = visitDate,
          status = status,
        ),
      )
    return ProgPlusHwcVisitDto.from(saved)
  }

  @Transactional
  fun updateHwcVisitStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProgPlusStatusRequest,
  ): ProgPlusHwcVisitDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in HWC_STATUSES) { "PROGPLUS_HWC_STATUS_INVALID" }
    val record = hwcVisitRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PROGPLUS_HWC_NOT_FOUND")
    record.status = status
    return ProgPlusHwcVisitDto.from(hwcVisitRepository.save(record))
  }

  // --- Nikshay -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun nikshay(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ProgPlusNikshayDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in NIKSHAY_STATUSES) { "PROGPLUS_NIKSHAY_STATUS_INVALID" }
    return nikshayRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ProgPlusNikshayDto.from(it) }
  }

  @Transactional
  fun createNikshay(
    hospitalId: UUID,
    req: ProgPlusNikshayRequest,
  ): ProgPlusNikshayDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 20) { "PROGPLUS_NIKSHAY_PERIOD_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in NIKSHAY_STATUSES) { "PROGPLUS_NIKSHAY_STATUS_INVALID" }
    val submittedAt =
      req.submittedAt ?: if (status == "SUBMITTED" || status == "ACCEPTED") Instant.now() else null
    val saved =
      nikshayRepository.save(
        ProgPlusNikshaySubmission(
          hospitalId = hospitalId,
          patientId = req.patientId,
          nikshayRef =
            req.nikshayRef
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          period = period,
          status = status,
          submittedAt = submittedAt,
        ),
      )
    return ProgPlusNikshayDto.from(saved)
  }

  @Transactional
  fun updateNikshayStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProgPlusNikshayStatusRequest,
  ): ProgPlusNikshayDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in NIKSHAY_STATUSES) { "PROGPLUS_NIKSHAY_STATUS_INVALID" }
    val record = nikshayRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PROGPLUS_NIKSHAY_NOT_FOUND")
    record.status = status
    req.nikshayRef?.let { record.nikshayRef = it.trim().take(80).ifEmpty { null } }
    if (req.submittedAt != null) {
      record.submittedAt = req.submittedAt
    } else if ((status == "SUBMITTED" || status == "ACCEPTED") && record.submittedAt == null) {
      record.submittedAt = Instant.now()
    }
    return ProgPlusNikshayDto.from(nikshayRepository.save(record))
  }

  // --- Tele-MANAS ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun telemanasFollowups(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ProgPlusTelemanasDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TELEMANAS_STATUSES) { "PROGPLUS_TELEMANAS_STATUS_INVALID" }
    return telemanasRepository
      .findByHospitalIdOrderByContactDateDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ProgPlusTelemanasDto.from(it) }
  }

  @Transactional
  fun createTelemanas(
    hospitalId: UUID,
    req: ProgPlusTelemanasRequest,
  ): ProgPlusTelemanasDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val contactDate = req.contactDate ?: throw IllegalArgumentException("PROGPLUS_TELEMANAS_DATE_REQUIRED")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PLANNED"
    require(status in TELEMANAS_STATUSES) { "PROGPLUS_TELEMANAS_STATUS_INVALID" }
    val saved =
      telemanasRepository.save(
        ProgPlusTelemanasFollowup(
          hospitalId = hospitalId,
          patientId = req.patientId,
          contactDate = contactDate,
          outcome =
            req.outcome
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return ProgPlusTelemanasDto.from(saved)
  }

  @Transactional
  fun updateTelemanasStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProgPlusTelemanasStatusRequest,
  ): ProgPlusTelemanasDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TELEMANAS_STATUSES) { "PROGPLUS_TELEMANAS_STATUS_INVALID" }
    val record = telemanasRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PROGPLUS_TELEMANAS_NOT_FOUND")
    record.status = status
    req.outcome?.let { record.outcome = it.trim().take(200).ifEmpty { null } }
    return ProgPlusTelemanasDto.from(telemanasRepository.save(record))
  }

  // --- Outbreak alerts -----------------------------------------------------
  @Transactional(readOnly = true)
  fun outbreakAlerts(
    hospitalId: UUID,
    status: String?,
  ): List<ProgPlusOutbreakAlertDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in OUTBREAK_STATUSES) { "PROGPLUS_OUTBREAK_STATUS_INVALID" }
    return outbreakAlertRepository
      .findByHospitalIdOrderByReportedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ProgPlusOutbreakAlertDto.from(it) }
  }

  @Transactional
  fun createOutbreakAlert(
    hospitalId: UUID,
    req: ProgPlusOutbreakAlertRequest,
  ): ProgPlusOutbreakAlertDto {
    val disease = req.disease?.trim().orEmpty()
    require(disease.isNotEmpty() && disease.length <= 80) { "PROGPLUS_OUTBREAK_DISEASE_INVALID" }
    val casesCount = req.casesCount ?: throw IllegalArgumentException("PROGPLUS_OUTBREAK_CASES_REQUIRED")
    require(casesCount >= 0) { "PROGPLUS_OUTBREAK_CASES_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "OPEN"
    require(status in OUTBREAK_STATUSES) { "PROGPLUS_OUTBREAK_STATUS_INVALID" }
    val saved =
      outbreakAlertRepository.save(
        ProgPlusOutbreakAlert(
          hospitalId = hospitalId,
          disease = disease,
          location =
            req.location
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          casesCount = casesCount,
          status = status,
          reportedAt = req.reportedAt ?: Instant.now(),
        ),
      )
    if (saved.status == "OPEN") publishOutbreakOpened(saved)
    return ProgPlusOutbreakAlertDto.from(saved)
  }

  @Transactional
  fun updateOutbreakAlertStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProgPlusStatusRequest,
  ): ProgPlusOutbreakAlertDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in OUTBREAK_STATUSES) { "PROGPLUS_OUTBREAK_STATUS_INVALID" }
    val record = outbreakAlertRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PROGPLUS_OUTBREAK_NOT_FOUND")
    val wasOpen = record.status == "OPEN"
    record.status = status
    val saved = outbreakAlertRepository.save(record)
    if (saved.status == "OPEN" && !wasOpen) publishOutbreakOpened(saved)
    return ProgPlusOutbreakAlertDto.from(saved)
  }

  private fun publishOutbreakOpened(alert: ProgPlusOutbreakAlert) {
    publish(
      "programsplus.outbreak_opened",
      "outbreak_alert",
      alert.id,
      alert.hospitalId,
      mapOf(
        "outbreakAlertId" to alert.id,
        "disease" to alert.disease,
        "location" to alert.location,
        "casesCount" to alert.casesCount,
        "status" to alert.status,
        "locationLabel" to "PROGRAMS_PLUS",
      ),
    )
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val hiv = hivRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val vector = vectorRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val rabies = rabiesRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val hepatitis = hepatitisRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val sti = stiRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val aefi = aefiRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val nppcd = nppcdRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val rare = rareDiseaseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val hwc = hwcVisitRepository.findByHospitalIdOrderByVisitDateDesc(hospitalId)
    val nikshay = nikshayRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val telemanas = telemanasRepository.findByHospitalIdOrderByContactDateDesc(hospitalId)
    val outbreaks = outbreakAlertRepository.findByHospitalIdOrderByReportedAtDesc(hospitalId)
    return mapOf(
      "hivReactive" to hiv.count { it.status == "REACTIVE" || it.status == "LINKED_TO_CARE" },
      "hivLinkedToCare" to hiv.count { it.status == "LINKED_TO_CARE" },
      "vectorConfirmed" to vector.count { it.status == "CONFIRMED" || it.status == "REPORTED" },
      "vectorReportedIdsp" to vector.count { it.reportedToIdsp },
      "rabiesTreating" to rabies.count { it.status == "TREATING" },
      "hepatitisConfirmed" to hepatitis.count { it.status == "CONFIRMED" },
      "stiFollowUp" to sti.count { it.status == "FOLLOW_UP" },
      "aefiOpen" to aefi.count { it.status == "REPORTED" || it.status == "UNDER_REVIEW" },
      "nppcdReferred" to nppcd.count { it.status == "REFERRED" },
      "rareEnrolled" to rare.count { it.status == "ENROLLED" },
      "hwcCompleted" to hwc.count { it.status == "COMPLETED" },
      "nikshayPending" to nikshay.count { it.status == "PENDING" },
      "telemanasPlanned" to telemanas.count { it.status == "PLANNED" },
      "openOutbreakAlerts" to outbreaks.count { it.status == "OPEN" },
    )
  }

  // --- Helpers -------------------------------------------------------------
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
        source = "programsplus",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("PROGPLUS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "PROGPLUS_PATIENT_NOT_FOUND" }
    return patient
  }
}
