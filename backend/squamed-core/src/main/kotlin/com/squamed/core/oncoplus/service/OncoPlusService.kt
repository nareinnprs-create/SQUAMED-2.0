package com.squamed.core.oncoplus.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.oncoplus.api.OncoPlusBrainDeathDto
import com.squamed.core.oncoplus.api.OncoPlusBrainDeathRequest
import com.squamed.core.oncoplus.api.OncoPlusBrainDeathStatusRequest
import com.squamed.core.oncoplus.api.OncoPlusCancerRegistryDto
import com.squamed.core.oncoplus.api.OncoPlusCancerRegistryRequest
import com.squamed.core.oncoplus.api.OncoPlusCathRecoveryDto
import com.squamed.core.oncoplus.api.OncoPlusCathRecoveryRequest
import com.squamed.core.oncoplus.api.OncoPlusCathRecoveryStatusRequest
import com.squamed.core.oncoplus.api.OncoPlusChemoCycleDto
import com.squamed.core.oncoplus.api.OncoPlusChemoCycleRequest
import com.squamed.core.oncoplus.api.OncoPlusClinicalTrialDto
import com.squamed.core.oncoplus.api.OncoPlusClinicalTrialRequest
import com.squamed.core.oncoplus.api.OncoPlusImmunosuppressionDto
import com.squamed.core.oncoplus.api.OncoPlusImmunosuppressionRequest
import com.squamed.core.oncoplus.api.OncoPlusImmunosuppressionStatusRequest
import com.squamed.core.oncoplus.api.OncoPlusNottoDto
import com.squamed.core.oncoplus.api.OncoPlusNottoRequest
import com.squamed.core.oncoplus.api.OncoPlusNuclearMedicineDto
import com.squamed.core.oncoplus.api.OncoPlusNuclearMedicineRequest
import com.squamed.core.oncoplus.api.OncoPlusNutritionDto
import com.squamed.core.oncoplus.api.OncoPlusNutritionRequest
import com.squamed.core.oncoplus.api.OncoPlusRadiotherapyDto
import com.squamed.core.oncoplus.api.OncoPlusRadiotherapyRequest
import com.squamed.core.oncoplus.api.OncoPlusRadiotherapyStatusRequest
import com.squamed.core.oncoplus.api.OncoPlusStatusRequest
import com.squamed.core.oncoplus.api.OncoPlusStemiDto
import com.squamed.core.oncoplus.api.OncoPlusStemiRequest
import com.squamed.core.oncoplus.api.OncoPlusStemiStatusRequest
import com.squamed.core.oncoplus.api.OncoPlusSurvivorshipDto
import com.squamed.core.oncoplus.api.OncoPlusSurvivorshipRequest
import com.squamed.core.oncoplus.api.OncoPlusSurvivorshipStatusRequest
import com.squamed.core.oncoplus.api.OncoPlusTransplantWorkupDto
import com.squamed.core.oncoplus.api.OncoPlusTransplantWorkupRequest
import com.squamed.core.oncoplus.api.OncoPlusTumourBoardDto
import com.squamed.core.oncoplus.api.OncoPlusTumourBoardRequest
import com.squamed.core.oncoplus.api.OncoPlusTumourBoardStatusRequest
import com.squamed.core.oncoplus.domain.OncoPlusBrainDeathCertification
import com.squamed.core.oncoplus.domain.OncoPlusCancerRegistrySubmission
import com.squamed.core.oncoplus.domain.OncoPlusCathPostRecovery
import com.squamed.core.oncoplus.domain.OncoPlusCathStemiCase
import com.squamed.core.oncoplus.domain.OncoPlusChemoCycle
import com.squamed.core.oncoplus.domain.OncoPlusClinicalTrialPatient
import com.squamed.core.oncoplus.domain.OncoPlusImmunosuppressionFollowup
import com.squamed.core.oncoplus.domain.OncoPlusNottoApproval
import com.squamed.core.oncoplus.domain.OncoPlusNuclearMedicineScan
import com.squamed.core.oncoplus.domain.OncoPlusNutritionPlan
import com.squamed.core.oncoplus.domain.OncoPlusRadiotherapyPlan
import com.squamed.core.oncoplus.domain.OncoPlusSurvivorshipFollowup
import com.squamed.core.oncoplus.domain.OncoPlusTransplantWorkup
import com.squamed.core.oncoplus.domain.OncoPlusTumourBoardCase
import com.squamed.core.oncoplus.repository.OncoPlusBrainDeathCertificationRepository
import com.squamed.core.oncoplus.repository.OncoPlusCancerRegistrySubmissionRepository
import com.squamed.core.oncoplus.repository.OncoPlusCathPostRecoveryRepository
import com.squamed.core.oncoplus.repository.OncoPlusCathStemiCaseRepository
import com.squamed.core.oncoplus.repository.OncoPlusChemoCycleRepository
import com.squamed.core.oncoplus.repository.OncoPlusClinicalTrialPatientRepository
import com.squamed.core.oncoplus.repository.OncoPlusImmunosuppressionFollowupRepository
import com.squamed.core.oncoplus.repository.OncoPlusNottoApprovalRepository
import com.squamed.core.oncoplus.repository.OncoPlusNuclearMedicineScanRepository
import com.squamed.core.oncoplus.repository.OncoPlusNutritionPlanRepository
import com.squamed.core.oncoplus.repository.OncoPlusRadiotherapyPlanRepository
import com.squamed.core.oncoplus.repository.OncoPlusSurvivorshipFollowupRepository
import com.squamed.core.oncoplus.repository.OncoPlusTransplantWorkupRepository
import com.squamed.core.oncoplus.repository.OncoPlusTumourBoardCaseRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class OncoPlusService(
  private val radiotherapyRepository: OncoPlusRadiotherapyPlanRepository,
  private val nuclearRepository: OncoPlusNuclearMedicineScanRepository,
  private val tumourBoardRepository: OncoPlusTumourBoardCaseRepository,
  private val registryRepository: OncoPlusCancerRegistrySubmissionRepository,
  private val survivorshipRepository: OncoPlusSurvivorshipFollowupRepository,
  private val trialRepository: OncoPlusClinicalTrialPatientRepository,
  private val nutritionRepository: OncoPlusNutritionPlanRepository,
  private val chemoRepository: OncoPlusChemoCycleRepository,
  private val workupRepository: OncoPlusTransplantWorkupRepository,
  private val nottoRepository: OncoPlusNottoApprovalRepository,
  private val brainDeathRepository: OncoPlusBrainDeathCertificationRepository,
  private val immunosuppressionRepository: OncoPlusImmunosuppressionFollowupRepository,
  private val stemiRepository: OncoPlusCathStemiCaseRepository,
  private val recoveryRepository: OncoPlusCathPostRecoveryRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val RADIOTHERAPY_STATUSES = setOf("PLANNED", "APPROVED", "IN_PROGRESS", "COMPLETED")
    val NUCLEAR_STATUSES = setOf("ORDERED", "PERFORMED", "REPORTED")
    val TUMOUR_BOARD_STATUSES = setOf("SCHEDULED", "HELD", "ADJOURNED")
    val REGISTRY_STATUSES = setOf("PENDING", "SUBMITTED", "ACCEPTED")
    val REGISTRY_TYPES = setOf("HBCR", "NCRP")
    val SURVIVORSHIP_STATUSES = setOf("PLANNED", "COMPLETED", "LOST")
    val TRIAL_STATUSES = setOf("SCREENING", "ENROLLED", "ON_TREATMENT", "COMPLETED", "WITHDRAWN")
    val NUTRITION_STATUSES = setOf("ACTIVE", "COMPLETED")
    val CHEMO_STATUSES = setOf("PLANNED", "STARTED", "COMPLETED", "DELAYED")
    val WORKUP_STATUSES = setOf("PENDING", "CLEARED", "ON_HOLD")
    val NOTTO_STATUSES = setOf("PENDING", "APPROVED", "REJECTED")
    val BRAIN_DEATH_STATUSES = setOf("PENDING", "CERTIFIED")
    val IMMUNOSUPPRESSION_STATUSES = setOf("SCHEDULED", "COMPLETED", "OVERDUE")
    val STEMI_STATUSES = setOf("ARRIVED", "ACTIVATED", "CATH_LAB", "COMPLETED")
    val RECOVERY_STATUSES = setOf("OBSERVATION", "DISCHARGED", "TRANSFERRED")
  }

  // --- Radiotherapy --------------------------------------------------------
  @Transactional(readOnly = true)
  fun radiotherapy(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OncoPlusRadiotherapyDto> {
    val st = normalize(status)
    if (st != null) require(st in RADIOTHERAPY_STATUSES) { "ONCOPLUS_RADIOTHERAPY_STATUS_INVALID" }
    return radiotherapyRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OncoPlusRadiotherapyDto.from(it) }
  }

  @Transactional
  fun createRadiotherapy(
    hospitalId: UUID,
    req: OncoPlusRadiotherapyRequest,
  ): OncoPlusRadiotherapyDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ONCOPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val site = req.site?.trim().orEmpty()
    require(site.isNotEmpty() && site.length <= 160) { "ONCOPLUS_RADIOTHERAPY_SITE_INVALID" }
    val dose = req.doseGy ?: throw IllegalArgumentException("ONCOPLUS_RADIOTHERAPY_DOSE_REQUIRED")
    require(dose >= BigDecimal.ZERO) { "ONCOPLUS_RADIOTHERAPY_DOSE_INVALID" }
    val fractions = req.fractions ?: throw IllegalArgumentException("ONCOPLUS_RADIOTHERAPY_FRACTIONS_REQUIRED")
    require(fractions > 0) { "ONCOPLUS_RADIOTHERAPY_FRACTIONS_INVALID" }
    val saved =
      radiotherapyRepository.save(
        OncoPlusRadiotherapyPlan(hospitalId, patientId, site, dose, fractions),
      )
    return OncoPlusRadiotherapyDto.from(saved)
  }

  @Transactional
  fun updateRadiotherapyStatus(
    id: UUID,
    hospitalId: UUID,
    req: OncoPlusRadiotherapyStatusRequest,
  ): OncoPlusRadiotherapyDto {
    val status = normalize(req.status).orEmpty()
    require(status in RADIOTHERAPY_STATUSES) { "ONCOPLUS_RADIOTHERAPY_STATUS_INVALID" }
    val row =
      radiotherapyRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ONCOPLUS_RADIOTHERAPY_NOT_FOUND")
    row.status = status
    if (status == "APPROVED") {
      row.approvedBy = req.approvedBy ?: row.approvedBy
      row.approvedAt = row.approvedAt ?: Instant.now()
    }
    return OncoPlusRadiotherapyDto.from(radiotherapyRepository.save(row))
  }

  // --- Nuclear medicine ----------------------------------------------------
  @Transactional(readOnly = true)
  fun nuclearMedicine(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OncoPlusNuclearMedicineDto> {
    val st = normalize(status)
    if (st != null) require(st in NUCLEAR_STATUSES) { "ONCOPLUS_NUCLEAR_STATUS_INVALID" }
    return nuclearRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OncoPlusNuclearMedicineDto.from(it) }
  }

  @Transactional
  fun createNuclearMedicine(
    hospitalId: UUID,
    req: OncoPlusNuclearMedicineRequest,
  ): OncoPlusNuclearMedicineDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ONCOPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val isotope = req.isotope?.trim().orEmpty()
    require(isotope.isNotEmpty() && isotope.length <= 60) { "ONCOPLUS_NUCLEAR_ISOTOPE_INVALID" }
    val scanType = req.scanType?.trim().orEmpty()
    require(scanType.isNotEmpty() && scanType.length <= 120) { "ONCOPLUS_NUCLEAR_SCAN_TYPE_INVALID" }
    val saved = nuclearRepository.save(OncoPlusNuclearMedicineScan(hospitalId, patientId, isotope, scanType))
    return OncoPlusNuclearMedicineDto.from(saved)
  }

  @Transactional
  fun updateNuclearStatus(
    id: UUID,
    hospitalId: UUID,
    req: OncoPlusStatusRequest,
  ): OncoPlusNuclearMedicineDto {
    val status = normalize(req.status).orEmpty()
    require(status in NUCLEAR_STATUSES) { "ONCOPLUS_NUCLEAR_STATUS_INVALID" }
    val row =
      nuclearRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ONCOPLUS_NUCLEAR_NOT_FOUND")
    row.status = status
    if (status == "REPORTED") row.reportedAt = row.reportedAt ?: Instant.now()
    return OncoPlusNuclearMedicineDto.from(nuclearRepository.save(row))
  }

  // --- Tumour board --------------------------------------------------------
  @Transactional(readOnly = true)
  fun tumourBoard(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OncoPlusTumourBoardDto> {
    val st = normalize(status)
    if (st != null) require(st in TUMOUR_BOARD_STATUSES) { "ONCOPLUS_TUMOUR_BOARD_STATUS_INVALID" }
    return tumourBoardRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OncoPlusTumourBoardDto.from(it) }
  }

  @Transactional
  fun createTumourBoard(
    hospitalId: UUID,
    req: OncoPlusTumourBoardRequest,
  ): OncoPlusTumourBoardDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ONCOPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val diagnosis = req.diagnosis?.trim().orEmpty()
    require(diagnosis.isNotEmpty() && diagnosis.length <= 240) { "ONCOPLUS_TUMOUR_BOARD_DIAGNOSIS_INVALID" }
    val saved =
      tumourBoardRepository.save(
        OncoPlusTumourBoardCase(
          hospitalId,
          patientId,
          diagnosis,
          req.recommendation?.trim()?.ifEmpty { null },
        ),
      )
    return OncoPlusTumourBoardDto.from(saved)
  }

  @Transactional
  fun updateTumourBoardStatus(
    id: UUID,
    hospitalId: UUID,
    req: OncoPlusTumourBoardStatusRequest,
  ): OncoPlusTumourBoardDto {
    val status = normalize(req.status).orEmpty()
    require(status in TUMOUR_BOARD_STATUSES) { "ONCOPLUS_TUMOUR_BOARD_STATUS_INVALID" }
    val row =
      tumourBoardRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ONCOPLUS_TUMOUR_BOARD_NOT_FOUND")
    row.status = status
    req.recommendation?.let { row.recommendation = it.trim().ifEmpty { null } }
    if (status == "HELD") row.heldAt = row.heldAt ?: Instant.now()
    return OncoPlusTumourBoardDto.from(tumourBoardRepository.save(row))
  }

  // --- Cancer registry -----------------------------------------------------
  @Transactional(readOnly = true)
  fun cancerRegistry(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OncoPlusCancerRegistryDto> {
    val st = normalize(status)
    if (st != null) require(st in REGISTRY_STATUSES) { "ONCOPLUS_REGISTRY_STATUS_INVALID" }
    return registryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OncoPlusCancerRegistryDto.from(it) }
  }

  @Transactional
  fun createCancerRegistry(
    hospitalId: UUID,
    req: OncoPlusCancerRegistryRequest,
  ): OncoPlusCancerRegistryDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val registryType = normalize(req.registryType).orEmpty()
    require(registryType in REGISTRY_TYPES) { "ONCOPLUS_REGISTRY_TYPE_INVALID" }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 20) { "ONCOPLUS_REGISTRY_PERIOD_INVALID" }
    val saved =
      registryRepository.save(
        OncoPlusCancerRegistrySubmission(hospitalId, req.patientId, registryType, period),
      )
    return OncoPlusCancerRegistryDto.from(saved)
  }

  @Transactional
  fun updateRegistryStatus(
    id: UUID,
    hospitalId: UUID,
    req: OncoPlusStatusRequest,
  ): OncoPlusCancerRegistryDto {
    val status = normalize(req.status).orEmpty()
    require(status in REGISTRY_STATUSES) { "ONCOPLUS_REGISTRY_STATUS_INVALID" }
    val row =
      registryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ONCOPLUS_REGISTRY_NOT_FOUND")
    val wasSubmitted = row.status == "SUBMITTED" || row.status == "ACCEPTED"
    row.status = status
    if (status == "SUBMITTED" || status == "ACCEPTED") row.submittedAt = row.submittedAt ?: Instant.now()
    val saved = registryRepository.save(row)
    if (status == "SUBMITTED" && !wasSubmitted) publishRegistrySubmitted(saved)
    return OncoPlusCancerRegistryDto.from(saved)
  }

  // --- Survivorship --------------------------------------------------------
  @Transactional(readOnly = true)
  fun survivorship(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OncoPlusSurvivorshipDto> {
    val st = normalize(status)
    if (st != null) require(st in SURVIVORSHIP_STATUSES) { "ONCOPLUS_SURVIVORSHIP_STATUS_INVALID" }
    return survivorshipRepository
      .findByHospitalIdOrderByVisitDateDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OncoPlusSurvivorshipDto.from(it) }
  }

  @Transactional
  fun createSurvivorship(
    hospitalId: UUID,
    req: OncoPlusSurvivorshipRequest,
  ): OncoPlusSurvivorshipDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ONCOPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val visitDate = req.visitDate ?: throw IllegalArgumentException("ONCOPLUS_SURVIVORSHIP_DATE_REQUIRED")
    val saved =
      survivorshipRepository.save(
        OncoPlusSurvivorshipFollowup(
          hospitalId,
          patientId,
          visitDate,
          notes = req.notes?.trim()?.ifEmpty { null },
        ),
      )
    return OncoPlusSurvivorshipDto.from(saved)
  }

  @Transactional
  fun updateSurvivorshipStatus(
    id: UUID,
    hospitalId: UUID,
    req: OncoPlusSurvivorshipStatusRequest,
  ): OncoPlusSurvivorshipDto {
    val status = normalize(req.status).orEmpty()
    require(status in SURVIVORSHIP_STATUSES) { "ONCOPLUS_SURVIVORSHIP_STATUS_INVALID" }
    val row =
      survivorshipRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ONCOPLUS_SURVIVORSHIP_NOT_FOUND")
    row.status = status
    req.notes?.let { row.notes = it.trim().ifEmpty { null } }
    return OncoPlusSurvivorshipDto.from(survivorshipRepository.save(row))
  }

  // --- Clinical trials -----------------------------------------------------
  @Transactional(readOnly = true)
  fun clinicalTrials(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OncoPlusClinicalTrialDto> {
    val st = normalize(status)
    if (st != null) require(st in TRIAL_STATUSES) { "ONCOPLUS_TRIAL_STATUS_INVALID" }
    return trialRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OncoPlusClinicalTrialDto.from(it) }
  }

  @Transactional
  fun createClinicalTrial(
    hospitalId: UUID,
    req: OncoPlusClinicalTrialRequest,
  ): OncoPlusClinicalTrialDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ONCOPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val trialCode = req.trialCode?.trim().orEmpty()
    require(trialCode.isNotEmpty() && trialCode.length <= 80) { "ONCOPLUS_TRIAL_CODE_INVALID" }
    val saved =
      trialRepository.save(
        OncoPlusClinicalTrialPatient(
          hospitalId,
          patientId,
          trialCode,
          req.phase
            ?.trim()
            ?.take(20)
            ?.ifEmpty { null },
        ),
      )
    return OncoPlusClinicalTrialDto.from(saved)
  }

  @Transactional
  fun updateTrialStatus(
    id: UUID,
    hospitalId: UUID,
    req: OncoPlusStatusRequest,
  ): OncoPlusClinicalTrialDto {
    val status = normalize(req.status).orEmpty()
    require(status in TRIAL_STATUSES) { "ONCOPLUS_TRIAL_STATUS_INVALID" }
    val row =
      trialRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ONCOPLUS_TRIAL_NOT_FOUND")
    row.status = status
    if (status == "ENROLLED" || status == "ON_TREATMENT") row.enrolledAt = row.enrolledAt ?: Instant.now()
    return OncoPlusClinicalTrialDto.from(trialRepository.save(row))
  }

  // --- Nutrition -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun nutrition(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OncoPlusNutritionDto> {
    val st = normalize(status)
    if (st != null) require(st in NUTRITION_STATUSES) { "ONCOPLUS_NUTRITION_STATUS_INVALID" }
    return nutritionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OncoPlusNutritionDto.from(it) }
  }

  @Transactional
  fun createNutrition(
    hospitalId: UUID,
    req: OncoPlusNutritionRequest,
  ): OncoPlusNutritionDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ONCOPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val saved =
      nutritionRepository.save(
        OncoPlusNutritionPlan(hospitalId, patientId, req.planSummary?.trim()?.ifEmpty { null }),
      )
    return OncoPlusNutritionDto.from(saved)
  }

  @Transactional
  fun updateNutritionStatus(
    id: UUID,
    hospitalId: UUID,
    req: OncoPlusStatusRequest,
  ): OncoPlusNutritionDto {
    val status = normalize(req.status).orEmpty()
    require(status in NUTRITION_STATUSES) { "ONCOPLUS_NUTRITION_STATUS_INVALID" }
    val row =
      nutritionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ONCOPLUS_NUTRITION_NOT_FOUND")
    row.status = status
    return OncoPlusNutritionDto.from(nutritionRepository.save(row))
  }

  // --- Chemo cycles --------------------------------------------------------
  @Transactional(readOnly = true)
  fun chemoCycles(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OncoPlusChemoCycleDto> {
    val st = normalize(status)
    if (st != null) require(st in CHEMO_STATUSES) { "ONCOPLUS_CHEMO_STATUS_INVALID" }
    return chemoRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OncoPlusChemoCycleDto.from(it) }
  }

  @Transactional
  fun createChemoCycle(
    hospitalId: UUID,
    req: OncoPlusChemoCycleRequest,
  ): OncoPlusChemoCycleDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ONCOPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val regimen = req.regimen?.trim().orEmpty()
    require(regimen.isNotEmpty() && regimen.length <= 160) { "ONCOPLUS_CHEMO_REGIMEN_INVALID" }
    val cycleNo = req.cycleNo ?: throw IllegalArgumentException("ONCOPLUS_CHEMO_CYCLE_REQUIRED")
    require(cycleNo > 0) { "ONCOPLUS_CHEMO_CYCLE_INVALID" }
    val saved = chemoRepository.save(OncoPlusChemoCycle(hospitalId, patientId, regimen, cycleNo))
    return OncoPlusChemoCycleDto.from(saved)
  }

  @Transactional
  fun updateChemoStatus(
    id: UUID,
    hospitalId: UUID,
    req: OncoPlusStatusRequest,
  ): OncoPlusChemoCycleDto {
    val status = normalize(req.status).orEmpty()
    require(status in CHEMO_STATUSES) { "ONCOPLUS_CHEMO_STATUS_INVALID" }
    val row =
      chemoRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ONCOPLUS_CHEMO_NOT_FOUND")
    val wasStarted = row.status == "STARTED" || row.status == "COMPLETED"
    row.status = status
    val now = Instant.now()
    if (status == "STARTED") row.startedAt = row.startedAt ?: now
    if (status == "COMPLETED") {
      if (row.startedAt == null) row.startedAt = now
      row.completedAt = row.completedAt ?: now
    }
    val saved = chemoRepository.save(row)
    if (status == "STARTED" && !wasStarted) publishChemoStarted(saved)
    return OncoPlusChemoCycleDto.from(saved)
  }

  // --- Transplant workup ---------------------------------------------------
  @Transactional(readOnly = true)
  fun transplantWorkup(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OncoPlusTransplantWorkupDto> {
    val st = normalize(status)
    if (st != null) require(st in WORKUP_STATUSES) { "ONCOPLUS_WORKUP_STATUS_INVALID" }
    return workupRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OncoPlusTransplantWorkupDto.from(it) }
  }

  @Transactional
  fun createTransplantWorkup(
    hospitalId: UUID,
    req: OncoPlusTransplantWorkupRequest,
  ): OncoPlusTransplantWorkupDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ONCOPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val organ = req.organ?.trim().orEmpty()
    require(organ.isNotEmpty() && organ.length <= 60) { "ONCOPLUS_WORKUP_ORGAN_INVALID" }
    val saved =
      workupRepository.save(
        OncoPlusTransplantWorkup(
          hospitalId,
          patientId,
          organ,
          req.donorName
            ?.trim()
            ?.take(160)
            ?.ifEmpty { null },
        ),
      )
    return OncoPlusTransplantWorkupDto.from(saved)
  }

  @Transactional
  fun updateWorkupStatus(
    id: UUID,
    hospitalId: UUID,
    req: OncoPlusStatusRequest,
  ): OncoPlusTransplantWorkupDto {
    val status = normalize(req.status).orEmpty()
    require(status in WORKUP_STATUSES) { "ONCOPLUS_WORKUP_STATUS_INVALID" }
    val row =
      workupRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ONCOPLUS_WORKUP_NOT_FOUND")
    row.status = status
    if (status == "CLEARED") row.clearedAt = row.clearedAt ?: Instant.now()
    return OncoPlusTransplantWorkupDto.from(workupRepository.save(row))
  }

  // --- NOTTO ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun notto(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OncoPlusNottoDto> {
    val st = normalize(status)
    if (st != null) require(st in NOTTO_STATUSES) { "ONCOPLUS_NOTTO_STATUS_INVALID" }
    return nottoRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OncoPlusNottoDto.from(it) }
  }

  @Transactional
  fun createNotto(
    hospitalId: UUID,
    req: OncoPlusNottoRequest,
  ): OncoPlusNottoDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val saved =
      nottoRepository.save(
        OncoPlusNottoApproval(
          hospitalId,
          req.patientId,
          req.donorRef
            ?.trim()
            ?.take(120)
            ?.ifEmpty { null },
        ),
      )
    return OncoPlusNottoDto.from(saved)
  }

  @Transactional
  fun updateNottoStatus(
    id: UUID,
    hospitalId: UUID,
    req: OncoPlusStatusRequest,
  ): OncoPlusNottoDto {
    val status = normalize(req.status).orEmpty()
    require(status in NOTTO_STATUSES) { "ONCOPLUS_NOTTO_STATUS_INVALID" }
    val row =
      nottoRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ONCOPLUS_NOTTO_NOT_FOUND")
    row.status = status
    if (status == "APPROVED") row.approvedAt = row.approvedAt ?: Instant.now()
    return OncoPlusNottoDto.from(nottoRepository.save(row))
  }

  // --- Brain death ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun brainDeath(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OncoPlusBrainDeathDto> {
    val st = normalize(status)
    if (st != null) require(st in BRAIN_DEATH_STATUSES) { "ONCOPLUS_BRAIN_DEATH_STATUS_INVALID" }
    return brainDeathRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OncoPlusBrainDeathDto.from(it) }
  }

  @Transactional
  fun createBrainDeath(
    hospitalId: UUID,
    req: OncoPlusBrainDeathRequest,
  ): OncoPlusBrainDeathDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ONCOPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val saved =
      brainDeathRepository.save(
        OncoPlusBrainDeathCertification(
          hospitalId,
          patientId,
          req.panelMembers
            ?.trim()
            ?.take(400)
            ?.ifEmpty { null },
        ),
      )
    return OncoPlusBrainDeathDto.from(saved)
  }

  @Transactional
  fun updateBrainDeathStatus(
    id: UUID,
    hospitalId: UUID,
    req: OncoPlusBrainDeathStatusRequest,
  ): OncoPlusBrainDeathDto {
    val status = normalize(req.status).orEmpty()
    require(status in BRAIN_DEATH_STATUSES) { "ONCOPLUS_BRAIN_DEATH_STATUS_INVALID" }
    val row =
      brainDeathRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ONCOPLUS_BRAIN_DEATH_NOT_FOUND")
    val wasCertified = row.status == "CERTIFIED"
    row.status = status
    req.panelMembers?.let { row.panelMembers = it.trim().take(400).ifEmpty { null } }
    if (status == "CERTIFIED") row.certifiedAt = row.certifiedAt ?: Instant.now()
    val saved = brainDeathRepository.save(row)
    if (status == "CERTIFIED" && !wasCertified) publishBrainDeathCertified(saved)
    return OncoPlusBrainDeathDto.from(saved)
  }

  // --- Immunosuppression ---------------------------------------------------
  @Transactional(readOnly = true)
  fun immunosuppression(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OncoPlusImmunosuppressionDto> {
    val st = normalize(status)
    if (st != null) require(st in IMMUNOSUPPRESSION_STATUSES) { "ONCOPLUS_IMMUNOSUPPRESSION_STATUS_INVALID" }
    return immunosuppressionRepository
      .findByHospitalIdOrderByVisitDateDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OncoPlusImmunosuppressionDto.from(it) }
  }

  @Transactional
  fun createImmunosuppression(
    hospitalId: UUID,
    req: OncoPlusImmunosuppressionRequest,
  ): OncoPlusImmunosuppressionDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ONCOPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val visitDate = req.visitDate ?: throw IllegalArgumentException("ONCOPLUS_IMMUNOSUPPRESSION_DATE_REQUIRED")
    val saved =
      immunosuppressionRepository.save(
        OncoPlusImmunosuppressionFollowup(
          hospitalId,
          patientId,
          req.drugLevel
            ?.trim()
            ?.take(80)
            ?.ifEmpty { null },
          visitDate = visitDate,
        ),
      )
    return OncoPlusImmunosuppressionDto.from(saved)
  }

  @Transactional
  fun updateImmunosuppressionStatus(
    id: UUID,
    hospitalId: UUID,
    req: OncoPlusImmunosuppressionStatusRequest,
  ): OncoPlusImmunosuppressionDto {
    val status = normalize(req.status).orEmpty()
    require(status in IMMUNOSUPPRESSION_STATUSES) { "ONCOPLUS_IMMUNOSUPPRESSION_STATUS_INVALID" }
    val row =
      immunosuppressionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ONCOPLUS_IMMUNOSUPPRESSION_NOT_FOUND")
    row.status = status
    req.drugLevel?.let { row.drugLevel = it.trim().take(80).ifEmpty { null } }
    return OncoPlusImmunosuppressionDto.from(immunosuppressionRepository.save(row))
  }

  // --- STEMI ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun stemi(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OncoPlusStemiDto> {
    val st = normalize(status)
    if (st != null) require(st in STEMI_STATUSES) { "ONCOPLUS_STEMI_STATUS_INVALID" }
    return stemiRepository
      .findByHospitalIdOrderByActivatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OncoPlusStemiDto.from(it) }
  }

  @Transactional
  fun createStemi(
    hospitalId: UUID,
    req: OncoPlusStemiRequest,
  ): OncoPlusStemiDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ONCOPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    req.doorToBalloonMin?.let { require(it >= 0) { "ONCOPLUS_STEMI_DTB_INVALID" } }
    val saved =
      stemiRepository.save(
        OncoPlusCathStemiCase(
          hospitalId,
          patientId,
          req.doorToBalloonMin,
          "ARRIVED",
          Instant.now(),
        ),
      )
    return OncoPlusStemiDto.from(saved)
  }

  @Transactional
  fun updateStemiStatus(
    id: UUID,
    hospitalId: UUID,
    req: OncoPlusStemiStatusRequest,
  ): OncoPlusStemiDto {
    val status = normalize(req.status).orEmpty()
    require(status in STEMI_STATUSES) { "ONCOPLUS_STEMI_STATUS_INVALID" }
    req.doorToBalloonMin?.let { require(it >= 0) { "ONCOPLUS_STEMI_DTB_INVALID" } }
    val row =
      stemiRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ONCOPLUS_STEMI_NOT_FOUND")
    val wasActivated = row.status != "ARRIVED"
    row.status = status
    req.doorToBalloonMin?.let { row.doorToBalloonMin = it }
    val saved = stemiRepository.save(row)
    if (status == "ACTIVATED" && !wasActivated) publishStemiActivated(saved)
    return OncoPlusStemiDto.from(saved)
  }

  // --- Cath recovery -------------------------------------------------------
  @Transactional(readOnly = true)
  fun cathRecovery(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OncoPlusCathRecoveryDto> {
    val st = normalize(status)
    if (st != null) require(st in RECOVERY_STATUSES) { "ONCOPLUS_RECOVERY_STATUS_INVALID" }
    return recoveryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OncoPlusCathRecoveryDto.from(it) }
  }

  @Transactional
  fun createCathRecovery(
    hospitalId: UUID,
    req: OncoPlusCathRecoveryRequest,
  ): OncoPlusCathRecoveryDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ONCOPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val saved =
      recoveryRepository.save(
        OncoPlusCathPostRecovery(
          hospitalId,
          patientId,
          req.sheathRemoved ?: false,
        ),
      )
    return OncoPlusCathRecoveryDto.from(saved)
  }

  @Transactional
  fun updateCathRecoveryStatus(
    id: UUID,
    hospitalId: UUID,
    req: OncoPlusCathRecoveryStatusRequest,
  ): OncoPlusCathRecoveryDto {
    val status = normalize(req.status).orEmpty()
    require(status in RECOVERY_STATUSES) { "ONCOPLUS_RECOVERY_STATUS_INVALID" }
    val row =
      recoveryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ONCOPLUS_RECOVERY_NOT_FOUND")
    row.status = status
    req.sheathRemoved?.let { row.sheathRemoved = it }
    if (status == "DISCHARGED") row.dischargedAt = row.dischargedAt ?: Instant.now()
    return OncoPlusCathRecoveryDto.from(recoveryRepository.save(row))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val rt = radiotherapyRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val nm = nuclearRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val tb = tumourBoardRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val reg = registryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val surv = survivorshipRepository.findByHospitalIdOrderByVisitDateDesc(hospitalId)
    val trials = trialRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val chemo = chemoRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val workup = workupRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val notto = nottoRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val brain = brainDeathRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val immuno = immunosuppressionRepository.findByHospitalIdOrderByVisitDateDesc(hospitalId)
    val stemi = stemiRepository.findByHospitalIdOrderByActivatedAtDesc(hospitalId)
    val recovery = recoveryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeRadiotherapy" to rt.count { it.status == "PLANNED" || it.status == "APPROVED" || it.status == "IN_PROGRESS" },
      "pendingNuclearScans" to nm.count { it.status != "REPORTED" },
      "tumourBoardScheduled" to tb.count { it.status == "SCHEDULED" },
      "pendingRegistrySubmissions" to reg.count { it.status == "PENDING" },
      "survivorshipPlanned" to surv.count { it.status == "PLANNED" },
      "activeTrials" to trials.count { it.status == "ENROLLED" || it.status == "ON_TREATMENT" },
      "activeChemoCycles" to chemo.count { it.status == "STARTED" },
      "pendingWorkups" to workup.count { it.status == "PENDING" || it.status == "ON_HOLD" },
      "pendingNotto" to notto.count { it.status == "PENDING" },
      "pendingBrainDeath" to brain.count { it.status == "PENDING" },
      "overdueImmunosuppression" to immuno.count { it.status == "OVERDUE" },
      "activeStemiCases" to stemi.count { it.status != "COMPLETED" },
      "cathRecoveryObservation" to recovery.count { it.status == "OBSERVATION" },
    )
  }

  // --- Events --------------------------------------------------------------
  private fun publishStemiActivated(row: OncoPlusCathStemiCase) {
    publish("oncoplus.stemi_activated", "cath_stemi_case", row.id!!, row.hospitalId) {
      mapOf(
        "stemiCaseId" to row.id,
        "patientId" to row.patientId,
        "status" to row.status,
        "activatedAt" to row.activatedAt,
        "location" to "CATH_LAB",
      )
    }
  }

  private fun publishBrainDeathCertified(row: OncoPlusBrainDeathCertification) {
    publish("oncoplus.brain_death_certified", "brain_death_certification", row.id!!, row.hospitalId) {
      mapOf(
        "certificationId" to row.id,
        "patientId" to row.patientId,
        "panelMembers" to row.panelMembers,
        "certifiedAt" to row.certifiedAt,
        "location" to "TRANSPLANT",
      )
    }
  }

  private fun publishChemoStarted(row: OncoPlusChemoCycle) {
    publish("oncoplus.chemo_started", "chemo_cycle", row.id!!, row.hospitalId) {
      mapOf(
        "chemoCycleId" to row.id,
        "patientId" to row.patientId,
        "regimen" to row.regimen,
        "cycleNo" to row.cycleNo,
        "startedAt" to row.startedAt,
        "location" to "ONCOLOGY",
      )
    }
  }

  private fun publishRegistrySubmitted(row: OncoPlusCancerRegistrySubmission) {
    publish("oncoplus.registry_submitted", "cancer_registry_submission", row.id!!, row.hospitalId) {
      mapOf(
        "submissionId" to row.id,
        "patientId" to row.patientId,
        "registryType" to row.registryType,
        "period" to row.period,
        "submittedAt" to row.submittedAt,
        "location" to "ONCOLOGY",
      )
    }
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID,
    hospitalId: UUID,
    payload: () -> Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "oncoplus",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload(),
      ),
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("ONCOPLUS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "ONCOPLUS_PATIENT_NOT_FOUND" }
  }
}
