package com.squamed.core.paedplus.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.paedplus.api.PaedPlusAefiReportDto
import com.squamed.core.paedplus.api.PaedPlusAefiReportRequest
import com.squamed.core.paedplus.api.PaedPlusGrowthMeasurementDto
import com.squamed.core.paedplus.api.PaedPlusGrowthMeasurementRequest
import com.squamed.core.paedplus.api.PaedPlusImnciCaseDto
import com.squamed.core.paedplus.api.PaedPlusImnciCaseRequest
import com.squamed.core.paedplus.api.PaedPlusOrsZincRecordDto
import com.squamed.core.paedplus.api.PaedPlusOrsZincRecordRequest
import com.squamed.core.paedplus.api.PaedPlusPaediatricDoseOrderDto
import com.squamed.core.paedplus.api.PaedPlusPaediatricDoseOrderRequest
import com.squamed.core.paedplus.api.PaedPlusPicuAdmissionDto
import com.squamed.core.paedplus.api.PaedPlusPicuAdmissionRequest
import com.squamed.core.paedplus.api.PaedPlusSamMamCaseDto
import com.squamed.core.paedplus.api.PaedPlusSamMamCaseRequest
import com.squamed.core.paedplus.api.PaedPlusSchoolHealthScreeningDto
import com.squamed.core.paedplus.api.PaedPlusSchoolHealthScreeningRequest
import com.squamed.core.paedplus.api.PaedPlusStatusRequest
import com.squamed.core.paedplus.api.PaedPlusUipScheduleDto
import com.squamed.core.paedplus.api.PaedPlusUipScheduleRequest
import com.squamed.core.paedplus.api.PaedPlusVitaminADewormingDto
import com.squamed.core.paedplus.api.PaedPlusVitaminADewormingRequest
import com.squamed.core.paedplus.domain.PaedPlusAefiReport
import com.squamed.core.paedplus.domain.PaedPlusGrowthMeasurement
import com.squamed.core.paedplus.domain.PaedPlusImnciCase
import com.squamed.core.paedplus.domain.PaedPlusOrsZincRecord
import com.squamed.core.paedplus.domain.PaedPlusPaediatricDoseOrder
import com.squamed.core.paedplus.domain.PaedPlusPicuAdmission
import com.squamed.core.paedplus.domain.PaedPlusSamMamCase
import com.squamed.core.paedplus.domain.PaedPlusSchoolHealthScreening
import com.squamed.core.paedplus.domain.PaedPlusUipSchedule
import com.squamed.core.paedplus.domain.PaedPlusVitaminADeworming
import com.squamed.core.paedplus.repository.PaedPlusAefiReportRepository
import com.squamed.core.paedplus.repository.PaedPlusGrowthMeasurementRepository
import com.squamed.core.paedplus.repository.PaedPlusImnciCaseRepository
import com.squamed.core.paedplus.repository.PaedPlusOrsZincRecordRepository
import com.squamed.core.paedplus.repository.PaedPlusPaediatricDoseOrderRepository
import com.squamed.core.paedplus.repository.PaedPlusPicuAdmissionRepository
import com.squamed.core.paedplus.repository.PaedPlusSamMamCaseRepository
import com.squamed.core.paedplus.repository.PaedPlusSchoolHealthScreeningRepository
import com.squamed.core.paedplus.repository.PaedPlusUipScheduleRepository
import com.squamed.core.paedplus.repository.PaedPlusVitaminADewormingRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class PaedPlusService(
  private val picuRepository: PaedPlusPicuAdmissionRepository,
  private val imnciRepository: PaedPlusImnciCaseRepository,
  private val malnutritionRepository: PaedPlusSamMamCaseRepository,
  private val orsZincRepository: PaedPlusOrsZincRecordRepository,
  private val vitaminARepository: PaedPlusVitaminADewormingRepository,
  private val uipRepository: PaedPlusUipScheduleRepository,
  private val aefiRepository: PaedPlusAefiReportRepository,
  private val growthRepository: PaedPlusGrowthMeasurementRepository,
  private val doseOrderRepository: PaedPlusPaediatricDoseOrderRepository,
  private val schoolRepository: PaedPlusSchoolHealthScreeningRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val PICU_LEVELS = setOf("PICU", "HDU", "NICU")
    val PICU_STATUSES = setOf("ADMITTED", "DISCHARGED", "TRANSFERRED")
    val IMNCI_STATUSES = setOf("COMPLETED", "REFERRED")
    val MALNUTRITION_GRADES = setOf("SAM", "MAM")
    val MALNUTRITION_STATUSES = setOf("ENROLLED", "FOLLOW_UP", "DISCHARGED")
    val ORS_ZINC_STATUSES = setOf("GIVEN", "REFERRED")
    val VITAMIN_A_TYPES = setOf("VITAMIN_A", "ALBENDAZOLE")
    val VITAMIN_A_STATUSES = setOf("DUE", "ADMINISTERED")
    val UIP_STATUSES = setOf("DUE", "ADMINISTERED", "MISSED")
    val AEFI_STATUSES = setOf("REPORTED", "UNDER_REVIEW", "CLOSED")
    val GROWTH_STATUSES = setOf("RECORDED", "REVIEWED")
    val DOSE_ORDER_STATUSES = setOf("CHECKED", "OVERRIDDEN")
    val SCHOOL_STATUSES = setOf("SCREENED", "REFERRED")
  }

  // --- PICU ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun picuAdmissions(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PaedPlusPicuAdmissionDto> {
    val st = normalize(status)
    if (st != null) require(st in PICU_STATUSES) { "PAEDPLUS_PICU_STATUS_INVALID" }
    return picuRepository
      .findByHospitalIdOrderByAdmittedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PaedPlusPicuAdmissionDto.from(it) }
  }

  @Transactional
  fun createPicuAdmission(
    hospitalId: UUID,
    req: PaedPlusPicuAdmissionRequest,
  ): PaedPlusPicuAdmissionDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val level = normalize(req.picuLevel).orEmpty()
    require(level in PICU_LEVELS) { "PAEDPLUS_PICU_LEVEL_INVALID" }
    req.weightKg?.let { require(it >= BigDecimal.ZERO) { "PAEDPLUS_WEIGHT_INVALID" } }
    val saved =
      picuRepository.save(
        PaedPlusPicuAdmission(
          hospitalId = hospitalId,
          patientId = req.patientId,
          weightKg = req.weightKg,
          picuLevel = level,
          status = "ADMITTED",
          admittedAt = req.admittedAt ?: Instant.now(),
        ),
      )
    return PaedPlusPicuAdmissionDto.from(saved)
  }

  @Transactional
  fun updatePicuStatus(
    id: UUID,
    hospitalId: UUID,
    req: PaedPlusStatusRequest,
  ): PaedPlusPicuAdmissionDto {
    val status = normalize(req.status).orEmpty()
    require(status in PICU_STATUSES) { "PAEDPLUS_PICU_STATUS_INVALID" }
    val row =
      picuRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAEDPLUS_PICU_NOT_FOUND")
    row.status = status
    row.dischargedAt =
      when (status) {
        "ADMITTED" -> null
        else -> req.dischargedAt ?: Instant.now()
      }
    return PaedPlusPicuAdmissionDto.from(picuRepository.save(row))
  }

  // --- IMNCI ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun imnciCases(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PaedPlusImnciCaseDto> {
    val st = normalize(status)
    if (st != null) require(st in IMNCI_STATUSES) { "PAEDPLUS_IMNCI_STATUS_INVALID" }
    return imnciRepository
      .findByHospitalIdOrderByAssessedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PaedPlusImnciCaseDto.from(it) }
  }

  @Transactional
  fun createImnciCase(
    hospitalId: UUID,
    req: PaedPlusImnciCaseRequest,
  ): PaedPlusImnciCaseDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PAEDPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val ageMonths = req.ageMonths ?: throw IllegalArgumentException("PAEDPLUS_AGE_MONTHS_REQUIRED")
    require(ageMonths >= 0) { "PAEDPLUS_AGE_MONTHS_INVALID" }
    val saved =
      imnciRepository.save(
        PaedPlusImnciCase(
          hospitalId = hospitalId,
          patientId = patientId,
          ageMonths = ageMonths,
          dangerSigns = req.dangerSigns?.trim()?.ifEmpty { null },
          classification =
            req.classification
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          treatment = req.treatment?.trim()?.ifEmpty { null },
          status = "COMPLETED",
          assessedAt = req.assessedAt ?: Instant.now(),
        ),
      )
    return PaedPlusImnciCaseDto.from(saved)
  }

  @Transactional
  fun updateImnciStatus(
    id: UUID,
    hospitalId: UUID,
    req: PaedPlusStatusRequest,
  ): PaedPlusImnciCaseDto {
    val status = normalize(req.status).orEmpty()
    require(status in IMNCI_STATUSES) { "PAEDPLUS_IMNCI_STATUS_INVALID" }
    val row =
      imnciRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAEDPLUS_IMNCI_NOT_FOUND")
    row.status = status
    return PaedPlusImnciCaseDto.from(imnciRepository.save(row))
  }

  // --- SAM/MAM -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun malnutritionCases(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PaedPlusSamMamCaseDto> {
    val st = normalize(status)
    if (st != null) require(st in MALNUTRITION_STATUSES) { "PAEDPLUS_MALNUTRITION_STATUS_INVALID" }
    return malnutritionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PaedPlusSamMamCaseDto.from(it) }
  }

  @Transactional
  fun createMalnutritionCase(
    hospitalId: UUID,
    req: PaedPlusSamMamCaseRequest,
  ): PaedPlusSamMamCaseDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PAEDPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val grade = normalize(req.grade).orEmpty()
    require(grade in MALNUTRITION_GRADES) { "PAEDPLUS_MALNUTRITION_GRADE_INVALID" }
    val saved =
      malnutritionRepository.save(
        PaedPlusSamMamCase(
          hospitalId = hospitalId,
          patientId = patientId,
          weightForHeight =
            req.weightForHeight
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          grade = grade,
          appetiteTest =
            req.appetiteTest
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          status = "ENROLLED",
        ),
      )
    return PaedPlusSamMamCaseDto.from(saved)
  }

  @Transactional
  fun updateMalnutritionStatus(
    id: UUID,
    hospitalId: UUID,
    req: PaedPlusStatusRequest,
  ): PaedPlusSamMamCaseDto {
    val status = normalize(req.status).orEmpty()
    require(status in MALNUTRITION_STATUSES) { "PAEDPLUS_MALNUTRITION_STATUS_INVALID" }
    val row =
      malnutritionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAEDPLUS_MALNUTRITION_NOT_FOUND")
    row.status = status
    return PaedPlusSamMamCaseDto.from(malnutritionRepository.save(row))
  }

  // --- ORS-zinc ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun orsZincRecords(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PaedPlusOrsZincRecordDto> {
    val st = normalize(status)
    if (st != null) require(st in ORS_ZINC_STATUSES) { "PAEDPLUS_ORS_STATUS_INVALID" }
    return orsZincRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PaedPlusOrsZincRecordDto.from(it) }
  }

  @Transactional
  fun createOrsZincRecord(
    hospitalId: UUID,
    req: PaedPlusOrsZincRecordRequest,
  ): PaedPlusOrsZincRecordDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PAEDPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val saved =
      orsZincRepository.save(
        PaedPlusOrsZincRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          dehydration =
            req.dehydration
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          orsGiven = req.orsGiven ?: true,
          zincGiven = req.zincGiven ?: true,
          status = "GIVEN",
          recordedAt = req.recordedAt ?: Instant.now(),
        ),
      )
    return PaedPlusOrsZincRecordDto.from(saved)
  }

  @Transactional
  fun updateOrsZincStatus(
    id: UUID,
    hospitalId: UUID,
    req: PaedPlusStatusRequest,
  ): PaedPlusOrsZincRecordDto {
    val status = normalize(req.status).orEmpty()
    require(status in ORS_ZINC_STATUSES) { "PAEDPLUS_ORS_STATUS_INVALID" }
    val row =
      orsZincRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAEDPLUS_ORS_NOT_FOUND")
    row.status = status
    return PaedPlusOrsZincRecordDto.from(orsZincRepository.save(row))
  }

  // --- Vitamin A / deworming ----------------------------------------------
  @Transactional(readOnly = true)
  fun vitaminARecords(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PaedPlusVitaminADewormingDto> {
    val st = normalize(status)
    if (st != null) require(st in VITAMIN_A_STATUSES) { "PAEDPLUS_VITAMIN_A_STATUS_INVALID" }
    return vitaminARepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PaedPlusVitaminADewormingDto.from(it) }
  }

  @Transactional
  fun createVitaminARecord(
    hospitalId: UUID,
    req: PaedPlusVitaminADewormingRequest,
  ): PaedPlusVitaminADewormingDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PAEDPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val doseType = normalize(req.doseType).orEmpty()
    require(doseType in VITAMIN_A_TYPES) { "PAEDPLUS_VITAMIN_A_TYPE_INVALID" }
    val saved =
      vitaminARepository.save(
        PaedPlusVitaminADeworming(
          hospitalId = hospitalId,
          patientId = patientId,
          doseType = doseType,
          dose =
            req.dose
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          status = "DUE",
        ),
      )
    return PaedPlusVitaminADewormingDto.from(saved)
  }

  @Transactional
  fun updateVitaminAStatus(
    id: UUID,
    hospitalId: UUID,
    req: PaedPlusStatusRequest,
  ): PaedPlusVitaminADewormingDto {
    val status = normalize(req.status).orEmpty()
    require(status in VITAMIN_A_STATUSES) { "PAEDPLUS_VITAMIN_A_STATUS_INVALID" }
    val row =
      vitaminARepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAEDPLUS_VITAMIN_A_NOT_FOUND")
    row.status = status
    row.administeredAt =
      if (status == "ADMINISTERED") req.administeredAt ?: Instant.now() else null
    return PaedPlusVitaminADewormingDto.from(vitaminARepository.save(row))
  }

  // --- UIP -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun uipSchedules(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PaedPlusUipScheduleDto> {
    val st = normalize(status)
    if (st != null) require(st in UIP_STATUSES) { "PAEDPLUS_UIP_STATUS_INVALID" }
    return uipRepository
      .findByHospitalIdOrderByDueDateAsc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PaedPlusUipScheduleDto.from(it) }
  }

  @Transactional
  fun createUipSchedule(
    hospitalId: UUID,
    req: PaedPlusUipScheduleRequest,
  ): PaedPlusUipScheduleDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PAEDPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val vaccineCode = req.vaccineCode?.trim().orEmpty()
    require(vaccineCode.isNotEmpty() && vaccineCode.length <= 60) { "PAEDPLUS_UIP_VACCINE_INVALID" }
    val dueDate = req.dueDate ?: throw IllegalArgumentException("PAEDPLUS_UIP_DUE_DATE_REQUIRED")
    val saved =
      uipRepository.save(
        PaedPlusUipSchedule(
          hospitalId = hospitalId,
          patientId = patientId,
          vaccineCode = vaccineCode,
          dueDate = dueDate,
          status = "DUE",
        ),
      )
    return PaedPlusUipScheduleDto.from(saved)
  }

  @Transactional
  fun updateUipStatus(
    id: UUID,
    hospitalId: UUID,
    req: PaedPlusStatusRequest,
  ): PaedPlusUipScheduleDto {
    val status = normalize(req.status).orEmpty()
    require(status in UIP_STATUSES) { "PAEDPLUS_UIP_STATUS_INVALID" }
    val row =
      uipRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAEDPLUS_UIP_NOT_FOUND")
    row.status = status
    row.administeredAt =
      if (status == "ADMINISTERED") req.administeredAt ?: Instant.now() else null
    return PaedPlusUipScheduleDto.from(uipRepository.save(row))
  }

  // --- AEFI ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun aefiReports(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PaedPlusAefiReportDto> {
    val st = normalize(status)
    if (st != null) require(st in AEFI_STATUSES) { "PAEDPLUS_AEFI_STATUS_INVALID" }
    return aefiRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PaedPlusAefiReportDto.from(it) }
  }

  @Transactional
  fun createAefiReport(
    hospitalId: UUID,
    req: PaedPlusAefiReportRequest,
  ): PaedPlusAefiReportDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PAEDPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val vaccineCode = req.vaccineCode?.trim().orEmpty()
    require(vaccineCode.isNotEmpty() && vaccineCode.length <= 60) { "PAEDPLUS_AEFI_VACCINE_INVALID" }
    val severity = req.severity?.trim().orEmpty()
    require(severity.isNotEmpty() && severity.length <= 40) { "PAEDPLUS_AEFI_SEVERITY_INVALID" }
    val saved =
      aefiRepository.save(
        PaedPlusAefiReport(
          hospitalId = hospitalId,
          patientId = patientId,
          vaccineCode = vaccineCode,
          reaction = req.reaction?.trim()?.ifEmpty { null },
          severity = severity,
          status = "REPORTED",
        ),
      )
    publishAefiReported(saved)
    return PaedPlusAefiReportDto.from(saved)
  }

  @Transactional
  fun updateAefiStatus(
    id: UUID,
    hospitalId: UUID,
    req: PaedPlusStatusRequest,
  ): PaedPlusAefiReportDto {
    val status = normalize(req.status).orEmpty()
    require(status in AEFI_STATUSES) { "PAEDPLUS_AEFI_STATUS_INVALID" }
    val row =
      aefiRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAEDPLUS_AEFI_NOT_FOUND")
    val wasReported = row.status == "REPORTED"
    row.status = status
    req.reviewedBy?.let { row.reviewedBy = it }
    if (status != "REPORTED" && row.reviewedAt == null) row.reviewedAt = Instant.now()
    if (status == "REPORTED") row.reviewedAt = null
    val saved = aefiRepository.save(row)
    if (status == "REPORTED" && !wasReported) publishAefiReported(saved)
    return PaedPlusAefiReportDto.from(saved)
  }

  private fun publishAefiReported(report: PaedPlusAefiReport) {
    publish(
      eventType = "paedplus.aefi_reported",
      entityType = "aefi_report",
      entityId = report.id,
      hospitalId = report.hospitalId,
      payload =
        mapOf(
          "aefiId" to report.id,
          "patientId" to report.patientId,
          "vaccineCode" to report.vaccineCode,
          "severity" to report.severity,
          "status" to report.status,
          "location" to "PAEDPLUS",
        ),
    )
  }

  // --- Growth --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun growthMeasurements(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PaedPlusGrowthMeasurementDto> {
    val st = normalize(status)
    if (st != null) require(st in GROWTH_STATUSES) { "PAEDPLUS_GROWTH_STATUS_INVALID" }
    return growthRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PaedPlusGrowthMeasurementDto.from(it) }
  }

  @Transactional
  fun createGrowthMeasurement(
    hospitalId: UUID,
    req: PaedPlusGrowthMeasurementRequest,
  ): PaedPlusGrowthMeasurementDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PAEDPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val ageMonths = req.ageMonths ?: throw IllegalArgumentException("PAEDPLUS_AGE_MONTHS_REQUIRED")
    require(ageMonths >= 0) { "PAEDPLUS_AGE_MONTHS_INVALID" }
    val weightKg = req.weightKg ?: throw IllegalArgumentException("PAEDPLUS_WEIGHT_REQUIRED")
    require(weightKg > BigDecimal.ZERO) { "PAEDPLUS_WEIGHT_INVALID" }
    req.heightCm?.let { require(it > BigDecimal.ZERO) { "PAEDPLUS_HEIGHT_INVALID" } }
    req.muacCm?.let { require(it > BigDecimal.ZERO) { "PAEDPLUS_MUAC_INVALID" } }
    val saved =
      growthRepository.save(
        PaedPlusGrowthMeasurement(
          hospitalId = hospitalId,
          patientId = patientId,
          ageMonths = ageMonths,
          weightKg = weightKg,
          heightCm = req.heightCm,
          muacCm = req.muacCm,
          status = "RECORDED",
          recordedAt = req.recordedAt ?: Instant.now(),
        ),
      )
    publishGrowthRecorded(saved)
    return PaedPlusGrowthMeasurementDto.from(saved)
  }

  @Transactional
  fun updateGrowthStatus(
    id: UUID,
    hospitalId: UUID,
    req: PaedPlusStatusRequest,
  ): PaedPlusGrowthMeasurementDto {
    val status = normalize(req.status).orEmpty()
    require(status in GROWTH_STATUSES) { "PAEDPLUS_GROWTH_STATUS_INVALID" }
    val row =
      growthRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAEDPLUS_GROWTH_NOT_FOUND")
    val wasRecorded = row.status == "RECORDED"
    row.status = status
    val saved = growthRepository.save(row)
    if (status == "RECORDED" && !wasRecorded) publishGrowthRecorded(saved)
    return PaedPlusGrowthMeasurementDto.from(saved)
  }

  private fun publishGrowthRecorded(measurement: PaedPlusGrowthMeasurement) {
    publish(
      eventType = "paedplus.growth_recorded",
      entityType = "growth_measurement",
      entityId = measurement.id,
      hospitalId = measurement.hospitalId,
      payload =
        mapOf(
          "growthId" to measurement.id,
          "patientId" to measurement.patientId,
          "ageMonths" to measurement.ageMonths,
          "weightKg" to measurement.weightKg,
          "heightCm" to measurement.heightCm,
          "muacCm" to measurement.muacCm,
          "status" to measurement.status,
          "location" to "PAEDPLUS",
        ),
    )
  }

  // --- Paediatric dose orders ---------------------------------------------
  @Transactional(readOnly = true)
  fun doseOrders(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PaedPlusPaediatricDoseOrderDto> {
    val st = normalize(status)
    if (st != null) require(st in DOSE_ORDER_STATUSES) { "PAEDPLUS_DOSE_STATUS_INVALID" }
    return doseOrderRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PaedPlusPaediatricDoseOrderDto.from(it) }
  }

  @Transactional
  fun createDoseOrder(
    hospitalId: UUID,
    req: PaedPlusPaediatricDoseOrderRequest,
  ): PaedPlusPaediatricDoseOrderDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PAEDPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val drugName = req.drugName?.trim().orEmpty()
    require(drugName.isNotEmpty() && drugName.length <= 200) { "PAEDPLUS_DOSE_DRUG_INVALID" }
    val weightKg = req.weightKg ?: throw IllegalArgumentException("PAEDPLUS_WEIGHT_REQUIRED")
    require(weightKg > BigDecimal.ZERO) { "PAEDPLUS_WEIGHT_INVALID" }
    val saved =
      doseOrderRepository.save(
        PaedPlusPaediatricDoseOrder(
          hospitalId = hospitalId,
          patientId = patientId,
          drugName = drugName,
          weightKg = weightKg,
          calculatedDose =
            req.calculatedDose
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          maxDose =
            req.maxDose
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = "CHECKED",
          checkedBy = req.checkedBy,
          checkedAt = Instant.now(),
        ),
      )
    return PaedPlusPaediatricDoseOrderDto.from(saved)
  }

  @Transactional
  fun updateDoseOrderStatus(
    id: UUID,
    hospitalId: UUID,
    req: PaedPlusStatusRequest,
  ): PaedPlusPaediatricDoseOrderDto {
    val status = normalize(req.status).orEmpty()
    require(status in DOSE_ORDER_STATUSES) { "PAEDPLUS_DOSE_STATUS_INVALID" }
    val row =
      doseOrderRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAEDPLUS_DOSE_NOT_FOUND")
    if (status == "OVERRIDDEN") {
      val checker = req.checkedBy ?: row.checkedBy
      require(checker != null) { "PAEDPLUS_DOSE_CHECKED_BY_REQUIRED" }
      row.checkedBy = checker
    } else {
      req.checkedBy?.let { row.checkedBy = it }
    }
    row.status = status
    row.checkedAt = Instant.now()
    return PaedPlusPaediatricDoseOrderDto.from(doseOrderRepository.save(row))
  }

  // --- School screening ----------------------------------------------------
  @Transactional(readOnly = true)
  fun schoolScreenings(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PaedPlusSchoolHealthScreeningDto> {
    val st = normalize(status)
    if (st != null) require(st in SCHOOL_STATUSES) { "PAEDPLUS_SCHOOL_STATUS_INVALID" }
    return schoolRepository
      .findByHospitalIdOrderByScreenedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PaedPlusSchoolHealthScreeningDto.from(it) }
  }

  @Transactional
  fun createSchoolScreening(
    hospitalId: UUID,
    req: PaedPlusSchoolHealthScreeningRequest,
  ): PaedPlusSchoolHealthScreeningDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val screeningType = req.screeningType?.trim().orEmpty()
    require(screeningType.isNotEmpty() && screeningType.length <= 80) { "PAEDPLUS_SCHOOL_TYPE_INVALID" }
    val saved =
      schoolRepository.save(
        PaedPlusSchoolHealthScreening(
          hospitalId = hospitalId,
          patientId = req.patientId,
          schoolName =
            req.schoolName
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          screeningType = screeningType,
          result =
            req.result
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = "SCREENED",
          screenedAt = req.screenedAt ?: Instant.now(),
        ),
      )
    return PaedPlusSchoolHealthScreeningDto.from(saved)
  }

  @Transactional
  fun updateSchoolScreeningStatus(
    id: UUID,
    hospitalId: UUID,
    req: PaedPlusStatusRequest,
  ): PaedPlusSchoolHealthScreeningDto {
    val status = normalize(req.status).orEmpty()
    require(status in SCHOOL_STATUSES) { "PAEDPLUS_SCHOOL_STATUS_INVALID" }
    val row =
      schoolRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAEDPLUS_SCHOOL_NOT_FOUND")
    row.status = status
    return PaedPlusSchoolHealthScreeningDto.from(schoolRepository.save(row))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val picu = picuRepository.findByHospitalIdOrderByAdmittedAtDesc(hospitalId)
    val imnci = imnciRepository.findByHospitalIdOrderByAssessedAtDesc(hospitalId)
    val malnutrition = malnutritionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val orsZinc = orsZincRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val vitaminA = vitaminARepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val uip = uipRepository.findByHospitalIdOrderByDueDateAsc(hospitalId)
    val aefi = aefiRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val growth = growthRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val doses = doseOrderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val school = schoolRepository.findByHospitalIdOrderByScreenedAtDesc(hospitalId)
    return mapOf(
      "activePicu" to picu.count { it.status == "ADMITTED" },
      "referredImnci" to imnci.count { it.status == "REFERRED" },
      "enrolledMalnutrition" to malnutrition.count { it.status == "ENROLLED" || it.status == "FOLLOW_UP" },
      "orsZincGiven" to orsZinc.count { it.status == "GIVEN" },
      "vitaminADue" to vitaminA.count { it.status == "DUE" },
      "uipDue" to uip.count { it.status == "DUE" },
      "openAefi" to aefi.count { it.status == "REPORTED" || it.status == "UNDER_REVIEW" },
      "growthRecorded" to growth.count { it.status == "RECORDED" },
      "doseOrdersChecked" to doses.count { it.status == "CHECKED" },
      "schoolReferred" to school.count { it.status == "REFERRED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("PAEDPLUS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "PAEDPLUS_PATIENT_NOT_FOUND" }
    return patient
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
        source = "paedplus",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
