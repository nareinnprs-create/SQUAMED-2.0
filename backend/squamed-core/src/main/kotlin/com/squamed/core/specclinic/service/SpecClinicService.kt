package com.squamed.core.specclinic.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.specclinic.api.SpecClinicFollowupDto
import com.squamed.core.specclinic.api.SpecClinicFollowupRequest
import com.squamed.core.specclinic.api.SpecClinicPageDto
import com.squamed.core.specclinic.api.SpecClinicPageRequest
import com.squamed.core.specclinic.api.SpecClinicProcedureDto
import com.squamed.core.specclinic.api.SpecClinicProcedureRequest
import com.squamed.core.specclinic.api.SpecClinicRegistryDto
import com.squamed.core.specclinic.api.SpecClinicRegistryRequest
import com.squamed.core.specclinic.api.SpecClinicScoreDto
import com.squamed.core.specclinic.api.SpecClinicScoreRequest
import com.squamed.core.specclinic.api.SpecClinicScreeningDto
import com.squamed.core.specclinic.api.SpecClinicScreeningRequest
import com.squamed.core.specclinic.api.SpecClinicStatusRequest
import com.squamed.core.specclinic.api.SpecClinicVisitDto
import com.squamed.core.specclinic.api.SpecClinicVisitRequest
import com.squamed.core.specclinic.domain.SpecClinicFollowup
import com.squamed.core.specclinic.domain.SpecClinicPage
import com.squamed.core.specclinic.domain.SpecClinicProcedure
import com.squamed.core.specclinic.domain.SpecClinicRegistry
import com.squamed.core.specclinic.domain.SpecClinicScore
import com.squamed.core.specclinic.domain.SpecClinicScreening
import com.squamed.core.specclinic.domain.SpecClinicVisit
import com.squamed.core.specclinic.repository.SpecClinicFollowupRepository
import com.squamed.core.specclinic.repository.SpecClinicPageRepository
import com.squamed.core.specclinic.repository.SpecClinicProcedureRepository
import com.squamed.core.specclinic.repository.SpecClinicRegistryRepository
import com.squamed.core.specclinic.repository.SpecClinicScoreRepository
import com.squamed.core.specclinic.repository.SpecClinicScreeningRepository
import com.squamed.core.specclinic.repository.SpecClinicVisitRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class SpecClinicService(
  private val visitRepository: SpecClinicVisitRepository,
  private val scoreRepository: SpecClinicScoreRepository,
  private val screeningRepository: SpecClinicScreeningRepository,
  private val procedureRepository: SpecClinicProcedureRepository,
  private val followupRepository: SpecClinicFollowupRepository,
  private val registryRepository: SpecClinicRegistryRepository,
  private val pageRepository: SpecClinicPageRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val VISIT_STATUSES = setOf("COMPLETED", "FOLLOW_UP", "REFERRED")
    val SCORE_STATUSES = setOf("RECORDED", "REVIEWED")
    val SCORE_TYPES = setOf("NIHSS", "CHA2DS2_VASC", "GRACE", "MMSE", "PHQ9", "OSA", "EDSS", "GCS", "APGAR", "BMI")
    val SCREENING_STATUSES = setOf("SCREENED", "REFERRED")
    val SCREENING_TYPES = setOf("VISION", "HEARING", "DENTAL", "DERM", "SLEEP", "NUTRITION", "WOUND", "DIABETIC_FOOT")
    val PROCEDURE_STATUSES = setOf("PLANNED", "COMPLETED", "CANCELLED")
    val FOLLOWUP_STATUSES = setOf("PLANNED", "COMPLETED", "LOST")
    val REGISTRY_STATUSES = setOf("ENROLLED", "FOLLOW_UP", "CLOSED")
    val PAGE_STATUSES = setOf("ACTIVE", "INACTIVE")
  }

  // --- Visits --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun visits(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    specialtyCode: String?,
  ): List<SpecClinicVisitDto> {
    val st = upper(status)
    if (st != null) require(st in VISIT_STATUSES) { "SPECCLINIC_VISIT_STATUS_INVALID" }
    val spec = lower(specialtyCode)
    return visitRepository
      .findByHospitalIdOrderByVisitDateDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { spec == null || it.specialtyCode == spec }
      .map { SpecClinicVisitDto.from(it) }
  }

  @Transactional
  fun createVisit(
    hospitalId: UUID,
    req: SpecClinicVisitRequest,
  ): SpecClinicVisitDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("SPECCLINIC_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val specialty = requiredCode(req.specialtyCode, "SPECCLINIC_SPECIALTY_REQUIRED", asUpper = false)
    val visitDate = req.visitDate ?: throw IllegalArgumentException("SPECCLINIC_VISIT_DATE_REQUIRED")
    val status = upper(req.status) ?: "COMPLETED"
    require(status in VISIT_STATUSES) { "SPECCLINIC_VISIT_STATUS_INVALID" }
    val saved =
      visitRepository.save(
        SpecClinicVisit(
          hospitalId = hospitalId,
          patientId = patientId,
          specialtyCode = specialty,
          clinicCode = text(req.clinicCode, 60),
          visitDate = visitDate,
          chiefComplaint = text(req.chiefComplaint, null),
          structuredNotes = text(req.structuredNotes, null),
          assessment = text(req.assessment, null),
          plan = text(req.plan, null),
          followUpDate = req.followUpDate,
          status = status,
          doctorId = req.doctorId,
        ),
      )
    if (status == "COMPLETED") publishVisitCompleted(saved)
    return SpecClinicVisitDto.from(saved)
  }

  @Transactional
  fun updateVisitStatus(
    id: UUID,
    hospitalId: UUID,
    req: SpecClinicStatusRequest,
  ): SpecClinicVisitDto {
    val status = upper(req.status).orEmpty()
    require(status in VISIT_STATUSES) { "SPECCLINIC_VISIT_STATUS_INVALID" }
    val visit =
      visitRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SPECCLINIC_VISIT_NOT_FOUND")
    val wasCompleted = visit.status == "COMPLETED"
    visit.status = status
    val saved = visitRepository.save(visit)
    if (status == "COMPLETED" && !wasCompleted) publishVisitCompleted(saved)
    return SpecClinicVisitDto.from(saved)
  }

  private fun publishVisitCompleted(visit: SpecClinicVisit) =
    publish(
      "specclinic.visit_completed",
      "specialty_clinic_visit",
      visit.id,
      visit.hospitalId,
      mapOf(
        "visitId" to visit.id,
        "patientId" to visit.patientId,
        "specialtyCode" to visit.specialtyCode,
        "status" to visit.status,
      ),
    )

  // --- Scores --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun scores(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    specialtyCode: String?,
  ): List<SpecClinicScoreDto> {
    val st = upper(status)
    if (st != null) require(st in SCORE_STATUSES) { "SPECCLINIC_SCORE_STATUS_INVALID" }
    val spec = lower(specialtyCode)
    return scoreRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { spec == null || it.specialtyCode == spec }
      .map { SpecClinicScoreDto.from(it) }
  }

  @Transactional
  fun createScore(
    hospitalId: UUID,
    req: SpecClinicScoreRequest,
  ): SpecClinicScoreDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("SPECCLINIC_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val specialty = requiredCode(req.specialtyCode, "SPECCLINIC_SPECIALTY_REQUIRED", asUpper = false)
    val scoreType = upper(req.scoreType).orEmpty()
    require(scoreType in SCORE_TYPES) { "SPECCLINIC_SCORE_TYPE_INVALID" }
    val value = req.scoreValue ?: throw IllegalArgumentException("SPECCLINIC_SCORE_VALUE_REQUIRED")
    val saved =
      scoreRepository.save(
        SpecClinicScore(
          hospitalId = hospitalId,
          patientId = patientId,
          specialtyCode = specialty,
          scoreType = scoreType,
          scoreValue = value,
          riskLevel = text(req.riskLevel, 40),
          status = "RECORDED",
          recordedBy = req.recordedBy,
          recordedAt = Instant.now(),
        ),
      )
    publish(
      "specclinic.score_recorded",
      "specialty_score",
      saved.id,
      hospitalId,
      mapOf(
        "scoreId" to saved.id,
        "patientId" to saved.patientId,
        "specialtyCode" to saved.specialtyCode,
        "scoreType" to saved.scoreType,
        "scoreValue" to saved.scoreValue,
        "riskLevel" to saved.riskLevel,
        "status" to saved.status,
      ),
    )
    return SpecClinicScoreDto.from(saved)
  }

  @Transactional
  fun updateScoreStatus(
    id: UUID,
    hospitalId: UUID,
    req: SpecClinicStatusRequest,
  ): SpecClinicScoreDto {
    val status = upper(req.status).orEmpty()
    require(status in SCORE_STATUSES) { "SPECCLINIC_SCORE_STATUS_INVALID" }
    val score =
      scoreRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SPECCLINIC_SCORE_NOT_FOUND")
    score.status = status
    return SpecClinicScoreDto.from(scoreRepository.save(score))
  }

  // --- Screenings ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun screenings(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    specialtyCode: String?,
  ): List<SpecClinicScreeningDto> {
    val st = upper(status)
    if (st != null) require(st in SCREENING_STATUSES) { "SPECCLINIC_SCREENING_STATUS_INVALID" }
    val spec = lower(specialtyCode)
    return screeningRepository
      .findByHospitalIdOrderByScreenedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { spec == null || it.specialtyCode == spec }
      .map { SpecClinicScreeningDto.from(it) }
  }

  @Transactional
  fun createScreening(
    hospitalId: UUID,
    req: SpecClinicScreeningRequest,
  ): SpecClinicScreeningDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("SPECCLINIC_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val specialty = requiredCode(req.specialtyCode, "SPECCLINIC_SPECIALTY_REQUIRED", asUpper = false)
    val type = upper(req.screeningType).orEmpty()
    require(type in SCREENING_TYPES) { "SPECCLINIC_SCREENING_TYPE_INVALID" }
    val status = upper(req.status) ?: "SCREENED"
    require(status in SCREENING_STATUSES) { "SPECCLINIC_SCREENING_STATUS_INVALID" }
    val saved =
      screeningRepository.save(
        SpecClinicScreening(
          hospitalId = hospitalId,
          patientId = patientId,
          specialtyCode = specialty,
          screeningType = type,
          result = text(req.result, 120),
          status = status,
          screenedAt = Instant.now(),
        ),
      )
    if (status == "REFERRED") publishScreeningReferred(saved)
    return SpecClinicScreeningDto.from(saved)
  }

  @Transactional
  fun updateScreeningStatus(
    id: UUID,
    hospitalId: UUID,
    req: SpecClinicStatusRequest,
  ): SpecClinicScreeningDto {
    val status = upper(req.status).orEmpty()
    require(status in SCREENING_STATUSES) { "SPECCLINIC_SCREENING_STATUS_INVALID" }
    val screening =
      screeningRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SPECCLINIC_SCREENING_NOT_FOUND")
    val wasReferred = screening.status == "REFERRED"
    screening.status = status
    val saved = screeningRepository.save(screening)
    if (status == "REFERRED" && !wasReferred) publishScreeningReferred(saved)
    return SpecClinicScreeningDto.from(saved)
  }

  private fun publishScreeningReferred(screening: SpecClinicScreening) =
    publish(
      "specclinic.screening_referred",
      "specialty_screening",
      screening.id,
      screening.hospitalId,
      mapOf(
        "screeningId" to screening.id,
        "patientId" to screening.patientId,
        "specialtyCode" to screening.specialtyCode,
        "screeningType" to screening.screeningType,
        "result" to screening.result,
        "status" to screening.status,
      ),
    )

  // --- Procedures ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun procedures(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    specialtyCode: String?,
  ): List<SpecClinicProcedureDto> {
    val st = upper(status)
    if (st != null) require(st in PROCEDURE_STATUSES) { "SPECCLINIC_PROCEDURE_STATUS_INVALID" }
    val spec = lower(specialtyCode)
    return procedureRepository
      .findByHospitalIdOrderByProcedureDateDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { spec == null || it.specialtyCode == spec }
      .map { SpecClinicProcedureDto.from(it) }
  }

  @Transactional
  fun createProcedure(
    hospitalId: UUID,
    req: SpecClinicProcedureRequest,
  ): SpecClinicProcedureDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("SPECCLINIC_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val specialty = requiredCode(req.specialtyCode, "SPECCLINIC_SPECIALTY_REQUIRED", asUpper = false)
    val name = text(req.procedureName, 200) ?: throw IllegalArgumentException("SPECCLINIC_PROCEDURE_NAME_REQUIRED")
    val date = req.procedureDate ?: throw IllegalArgumentException("SPECCLINIC_PROCEDURE_DATE_REQUIRED")
    val saved =
      procedureRepository.save(
        SpecClinicProcedure(
          hospitalId = hospitalId,
          patientId = patientId,
          specialtyCode = specialty,
          procedureName = name,
          procedureDate = date,
          status = "PLANNED",
          performedBy = req.performedBy,
        ),
      )
    return SpecClinicProcedureDto.from(saved)
  }

  @Transactional
  fun updateProcedureStatus(
    id: UUID,
    hospitalId: UUID,
    req: SpecClinicStatusRequest,
  ): SpecClinicProcedureDto {
    val status = upper(req.status).orEmpty()
    require(status in PROCEDURE_STATUSES) { "SPECCLINIC_PROCEDURE_STATUS_INVALID" }
    val procedure =
      procedureRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SPECCLINIC_PROCEDURE_NOT_FOUND")
    procedure.status = status
    return SpecClinicProcedureDto.from(procedureRepository.save(procedure))
  }

  // --- Follow-ups ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun followups(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    specialtyCode: String?,
  ): List<SpecClinicFollowupDto> {
    val st = upper(status)
    if (st != null) require(st in FOLLOWUP_STATUSES) { "SPECCLINIC_FOLLOWUP_STATUS_INVALID" }
    val spec = lower(specialtyCode)
    return followupRepository
      .findByHospitalIdOrderByDueDateAsc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { spec == null || it.specialtyCode == spec }
      .map { SpecClinicFollowupDto.from(it) }
  }

  @Transactional
  fun createFollowup(
    hospitalId: UUID,
    req: SpecClinicFollowupRequest,
  ): SpecClinicFollowupDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("SPECCLINIC_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val specialty = requiredCode(req.specialtyCode, "SPECCLINIC_SPECIALTY_REQUIRED", asUpper = false)
    val dueDate = req.dueDate ?: throw IllegalArgumentException("SPECCLINIC_FOLLOWUP_DATE_REQUIRED")
    val saved =
      followupRepository.save(
        SpecClinicFollowup(
          hospitalId = hospitalId,
          patientId = patientId,
          specialtyCode = specialty,
          dueDate = dueDate,
          status = "PLANNED",
          notes = text(req.notes, null),
        ),
      )
    return SpecClinicFollowupDto.from(saved)
  }

  @Transactional
  fun updateFollowupStatus(
    id: UUID,
    hospitalId: UUID,
    req: SpecClinicStatusRequest,
  ): SpecClinicFollowupDto {
    val status = upper(req.status).orEmpty()
    require(status in FOLLOWUP_STATUSES) { "SPECCLINIC_FOLLOWUP_STATUS_INVALID" }
    val followup =
      followupRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SPECCLINIC_FOLLOWUP_NOT_FOUND")
    followup.status = status
    return SpecClinicFollowupDto.from(followupRepository.save(followup))
  }

  // --- Registry ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun registry(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    specialtyCode: String?,
  ): List<SpecClinicRegistryDto> {
    val st = upper(status)
    if (st != null) require(st in REGISTRY_STATUSES) { "SPECCLINIC_REGISTRY_STATUS_INVALID" }
    val spec = lower(specialtyCode)
    return registryRepository
      .findByHospitalIdOrderByEnrolledOnDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { spec == null || it.specialtyCode == spec }
      .map { SpecClinicRegistryDto.from(it) }
  }

  @Transactional
  fun createRegistry(
    hospitalId: UUID,
    req: SpecClinicRegistryRequest,
  ): SpecClinicRegistryDto {
    val specialty = requiredCode(req.specialtyCode, "SPECCLINIC_SPECIALTY_REQUIRED", asUpper = false)
    val registryCode = requiredCode(req.registryCode, "SPECCLINIC_REGISTRY_CODE_REQUIRED", asUpper = true)
    req.patientId?.let { findPatient(hospitalId, it) }
    val enrolledOn = req.enrolledOn ?: LocalDate.now()
    val saved =
      registryRepository.save(
        SpecClinicRegistry(
          hospitalId = hospitalId,
          specialtyCode = specialty,
          registryCode = registryCode,
          patientId = req.patientId,
          enrolledOn = enrolledOn,
          status = "ENROLLED",
        ),
      )
    return SpecClinicRegistryDto.from(saved)
  }

  @Transactional
  fun updateRegistryStatus(
    id: UUID,
    hospitalId: UUID,
    req: SpecClinicStatusRequest,
  ): SpecClinicRegistryDto {
    val status = upper(req.status).orEmpty()
    require(status in REGISTRY_STATUSES) { "SPECCLINIC_REGISTRY_STATUS_INVALID" }
    val entry =
      registryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SPECCLINIC_REGISTRY_NOT_FOUND")
    entry.status = status
    return SpecClinicRegistryDto.from(registryRepository.save(entry))
  }

  // --- Clinic pages --------------------------------------------------------
  @Transactional(readOnly = true)
  fun pages(
    hospitalId: UUID,
    status: String?,
    specialtyCode: String?,
  ): List<SpecClinicPageDto> {
    val st = upper(status)
    if (st != null) require(st in PAGE_STATUSES) { "SPECCLINIC_PAGE_STATUS_INVALID" }
    val spec = lower(specialtyCode)
    return pageRepository
      .findByHospitalIdOrderBySpecialtyCodeAsc(hospitalId)
      .filter { st == null || (if (it.active) "ACTIVE" else "INACTIVE") == st }
      .filter { spec == null || it.specialtyCode == spec }
      .map { SpecClinicPageDto.from(it) }
  }

  @Transactional
  fun createPage(
    hospitalId: UUID,
    req: SpecClinicPageRequest,
  ): SpecClinicPageDto {
    val specialty = requiredCode(req.specialtyCode, "SPECCLINIC_SPECIALTY_REQUIRED", asUpper = false)
    val title = text(req.title, 200) ?: throw IllegalArgumentException("SPECCLINIC_PAGE_TITLE_REQUIRED")
    require(pageRepository.findByHospitalIdAndSpecialtyCode(hospitalId, specialty) == null) { "SPECCLINIC_PAGE_EXISTS" }
    val saved =
      pageRepository.save(
        SpecClinicPage(
          hospitalId = hospitalId,
          specialtyCode = specialty,
          title = title,
          description = text(req.description, null),
          sections = text(req.sections, null),
          active = true,
        ),
      )
    return SpecClinicPageDto.from(saved)
  }

  @Transactional
  fun updatePageStatus(
    id: UUID,
    hospitalId: UUID,
    req: SpecClinicStatusRequest,
  ): SpecClinicPageDto {
    val status = upper(req.status).orEmpty()
    require(status in PAGE_STATUSES) { "SPECCLINIC_PAGE_STATUS_INVALID" }
    val page =
      pageRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SPECCLINIC_PAGE_NOT_FOUND")
    page.active = status == "ACTIVE"
    return SpecClinicPageDto.from(pageRepository.save(page))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val visits = visitRepository.findByHospitalIdOrderByVisitDateDesc(hospitalId)
    val scores = scoreRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val screenings = screeningRepository.findByHospitalIdOrderByScreenedAtDesc(hospitalId)
    val procedures = procedureRepository.findByHospitalIdOrderByProcedureDateDesc(hospitalId)
    val followups = followupRepository.findByHospitalIdOrderByDueDateAsc(hospitalId)
    val registry = registryRepository.findByHospitalIdOrderByEnrolledOnDesc(hospitalId)
    val pages = pageRepository.findByHospitalIdOrderBySpecialtyCodeAsc(hospitalId)
    return mapOf(
      "completedVisits" to visits.count { it.status == "COMPLETED" },
      "recordedScores" to scores.count { it.status == "RECORDED" },
      "referredScreenings" to screenings.count { it.status == "REFERRED" },
      "plannedProcedures" to procedures.count { it.status == "PLANNED" },
      "plannedFollowups" to followups.count { it.status == "PLANNED" },
      "enrolledRegistry" to registry.count { it.status == "ENROLLED" || it.status == "FOLLOW_UP" },
      "activePages" to pages.count { it.active },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("SPECCLINIC_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "SPECCLINIC_PATIENT_NOT_FOUND" }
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
        source = "specclinic",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "SPECIALTY_CLINIC"),
      ),
    )
  }

  private fun upper(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun lower(value: String?): String? = value?.trim()?.lowercase()?.ifEmpty { null }

  private fun requiredCode(
    value: String?,
    errorCode: String,
    asUpper: Boolean = false,
  ): String {
    val code = if (asUpper) upper(value) else lower(value)
    require(code != null && code.length <= 80) { errorCode }
    return code
  }

  private fun text(
    value: String?,
    maxLength: Int?,
  ): String? {
    val trimmed = value?.trim()?.ifEmpty { null } ?: return null
    return if (maxLength == null) trimmed else trimmed.take(maxLength)
  }
}
