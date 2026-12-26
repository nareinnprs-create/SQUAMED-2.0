package com.squamed.core.adtops.service

import com.squamed.core.adtops.api.AdtAdmissionDto
import com.squamed.core.adtops.api.AdtAdmissionRequest
import com.squamed.core.adtops.api.AdtAdmissionStatusRequest
import com.squamed.core.adtops.api.AdtBedBoardRow
import com.squamed.core.adtops.api.AdtBedReservationDto
import com.squamed.core.adtops.api.AdtBedReservationRequest
import com.squamed.core.adtops.api.AdtBedReservationStatusRequest
import com.squamed.core.adtops.api.AdtBirthDeathDto
import com.squamed.core.adtops.api.AdtBirthDeathRequest
import com.squamed.core.adtops.api.AdtBirthDeathStatusRequest
import com.squamed.core.adtops.api.AdtDischargePlanDto
import com.squamed.core.adtops.api.AdtDischargePlanRequest
import com.squamed.core.adtops.api.AdtDischargePlanStatusRequest
import com.squamed.core.adtops.api.AdtDischargeSummaryDto
import com.squamed.core.adtops.api.AdtDischargeSummaryRequest
import com.squamed.core.adtops.api.AdtTransferDto
import com.squamed.core.adtops.api.AdtTransferRequestDto
import com.squamed.core.adtops.api.AdtTransferStatusRequest
import com.squamed.core.adtops.api.AdtTtoItemDto
import com.squamed.core.adtops.api.AdtTtoItemRequest
import com.squamed.core.adtops.domain.AdtAdmission
import com.squamed.core.adtops.domain.AdtBedReservation
import com.squamed.core.adtops.domain.AdtBirthDeathRecord
import com.squamed.core.adtops.domain.AdtDischargePlan
import com.squamed.core.adtops.domain.AdtDischargeSummary
import com.squamed.core.adtops.domain.AdtTransferRequest
import com.squamed.core.adtops.domain.AdtTtoItem
import com.squamed.core.adtops.repository.AdtAdmissionRepository
import com.squamed.core.adtops.repository.AdtBedReservationRepository
import com.squamed.core.adtops.repository.AdtBirthDeathRecordRepository
import com.squamed.core.adtops.repository.AdtDischargePlanRepository
import com.squamed.core.adtops.repository.AdtDischargeSummaryRepository
import com.squamed.core.adtops.repository.AdtTransferRequestRepository
import com.squamed.core.adtops.repository.AdtTtoItemRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class AdtOpsService(
  private val admissionRepository: AdtAdmissionRepository,
  private val reservationRepository: AdtBedReservationRepository,
  private val transferRepository: AdtTransferRequestRepository,
  private val dischargePlanRepository: AdtDischargePlanRepository,
  private val dischargeSummaryRepository: AdtDischargeSummaryRepository,
  private val ttoItemRepository: AdtTtoItemRepository,
  private val birthDeathRepository: AdtBirthDeathRecordRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ADMISSION_STATUSES = setOf("ADMITTED", "TRANSFERRED", "DISCHARGED", "ABSCONDED")
    val RESERVATION_STATUSES = setOf("HELD", "CONFIRMED", "RELEASED", "CANCELLED")
    val TRANSFER_STATUSES = setOf("REQUESTED", "IN_PROGRESS", "COMPLETED", "CANCELLED")
    val PLAN_STATUSES = setOf("DRAFT", "APPROVED", "COMPLETED")
    val SUMMARY_STATUSES = setOf("DRAFT", "FINALIZED")
    val BIRTH_DEATH_STATUSES = setOf("PENDING", "REPORTED", "CERTIFIED")
    val RECORD_TYPES = setOf("BIRTH", "DEATH")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- Admissions ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun admissions(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<AdtAdmissionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ADMISSION_STATUSES) { "ADTOPS_ADMISSION_STATUS_INVALID" }
    return admissionRepository
      .findByHospitalIdOrderByAdmittedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { AdtAdmissionDto.from(it) }
  }

  @Transactional
  fun createAdmission(
    hospitalId: UUID,
    req: AdtAdmissionRequest,
  ): AdtAdmissionDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ADTOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val admissionType =
      req.admissionType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(admissionType.isNotEmpty() && admissionType.length <= 30) { "ADTOPS_ADMISSION_TYPE_INVALID" }
    val saved =
      admissionRepository.save(
        AdtAdmission(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = req.encounterId,
          admissionType = admissionType,
          ward =
            req.ward
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          bedCode =
            req.bedCode
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          admittingDoctor =
            req.admittingDoctor
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          reason = req.reason?.trim()?.ifEmpty { null },
          status = "ADMITTED",
          admittedAt = Instant.now(),
          expectedDischargeAt = req.expectedDischargeAt,
        ),
      )
    publishEvent(
      "adtops.admission_created",
      "adt_admission",
      saved.id!!,
      hospitalId,
      mapOf(
        "admissionId" to saved.id,
        "patientId" to saved.patientId,
        "admissionType" to saved.admissionType,
        "ward" to saved.ward,
        "bedCode" to saved.bedCode,
        "status" to saved.status,
      ),
    )
    return AdtAdmissionDto.from(saved)
  }

  @Transactional
  fun updateAdmissionStatus(
    id: UUID,
    hospitalId: UUID,
    req: AdtAdmissionStatusRequest,
  ): AdtAdmissionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ADMISSION_STATUSES) { "ADTOPS_ADMISSION_STATUS_INVALID" }
    val admission =
      admissionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ADTOPS_ADMISSION_NOT_FOUND")
    admission.status = status
    if (status == "DISCHARGED") {
      admission.dischargedAt = admission.dischargedAt ?: Instant.now()
    } else if (status != "DISCHARGED") {
      admission.dischargedAt = null
    }
    return AdtAdmissionDto.from(admissionRepository.save(admission))
  }

  // --- Bed board & reservations -------------------------------------------
  @Transactional(readOnly = true)
  fun bedBoard(
    hospitalId: UUID,
    ward: String?,
  ): List<AdtBedBoardRow> {
    val wardFilter = ward?.trim()?.ifEmpty { null }
    val admissions =
      admissionRepository
        .findByHospitalIdOrderByAdmittedAtDesc(hospitalId)
        .filter { it.status == "ADMITTED" || it.status == "TRANSFERRED" }
        .filter { it.ward != null && it.bedCode != null }
        .filter { wardFilter == null || it.ward == wardFilter }
    val reservations =
      reservationRepository
        .findByHospitalIdOrderByStartsAtDesc(hospitalId)
        .filter { it.status == "HELD" || it.status == "CONFIRMED" }
        .filter { wardFilter == null || it.ward == wardFilter }
    val rows = linkedMapOf<Pair<String, String>, AdtBedBoardRow>()
    reservations.forEach { r ->
      rows[r.ward to r.bedCode] =
        AdtBedBoardRow(
          ward = r.ward,
          bedCode = r.bedCode,
          status = "RESERVED",
          patientId = r.patientId,
          admissionId = null,
          reservationId = r.id,
          reservedFor = r.reservedFor,
          startsAt = r.startsAt,
          endsAt = r.endsAt,
        )
    }
    admissions.forEach { a ->
      val wardName = a.ward!!
      val bed = a.bedCode!!
      val existing = rows[wardName to bed]
      rows[wardName to bed] =
        AdtBedBoardRow(
          ward = wardName,
          bedCode = bed,
          status = "OCCUPIED",
          patientId = a.patientId,
          admissionId = a.id,
          reservationId = existing?.reservationId,
          reservedFor = existing?.reservedFor,
          startsAt = existing?.startsAt,
          endsAt = existing?.endsAt,
        )
    }
    return rows.values.sortedWith(compareBy({ it.ward ?: "" }, { it.bedCode ?: "" }))
  }

  @Transactional(readOnly = true)
  fun reservations(
    hospitalId: UUID,
    ward: String?,
    status: String?,
  ): List<AdtBedReservationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RESERVATION_STATUSES) { "ADTOPS_RESERVATION_STATUS_INVALID" }
    val wardFilter = ward?.trim()?.ifEmpty { null }
    return reservationRepository
      .findByHospitalIdOrderByStartsAtDesc(hospitalId)
      .filter { wardFilter == null || it.ward == wardFilter }
      .filter { st == null || it.status == st }
      .map { AdtBedReservationDto.from(it) }
  }

  @Transactional
  fun createReservation(
    hospitalId: UUID,
    req: AdtBedReservationRequest,
  ): AdtBedReservationDto {
    val bedCode = req.bedCode?.trim().orEmpty()
    require(bedCode.isNotEmpty() && bedCode.length <= 40) { "ADTOPS_BED_CODE_REQUIRED" }
    val ward = req.ward?.trim().orEmpty()
    require(ward.isNotEmpty() && ward.length <= 80) { "ADTOPS_WARD_REQUIRED" }
    req.patientId?.let { findPatient(hospitalId, it) }
    val saved =
      reservationRepository.save(
        AdtBedReservation(
          hospitalId = hospitalId,
          bedCode = bedCode,
          ward = ward,
          patientId = req.patientId,
          reservedFor =
            req.reservedFor
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = "HELD",
          startsAt = req.startsAt ?: Instant.now(),
          endsAt = req.endsAt,
        ),
      )
    return AdtBedReservationDto.from(saved)
  }

  @Transactional
  fun updateReservationStatus(
    id: UUID,
    hospitalId: UUID,
    req: AdtBedReservationStatusRequest,
  ): AdtBedReservationDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RESERVATION_STATUSES) { "ADTOPS_RESERVATION_STATUS_INVALID" }
    val reservation =
      reservationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ADTOPS_RESERVATION_NOT_FOUND")
    reservation.status = status
    if (status == "RELEASED" || status == "CANCELLED") {
      reservation.endsAt = reservation.endsAt ?: Instant.now()
    }
    return AdtBedReservationDto.from(reservationRepository.save(reservation))
  }

  // --- Transfers -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun transfers(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<AdtTransferDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TRANSFER_STATUSES) { "ADTOPS_TRANSFER_STATUS_INVALID" }
    return transferRepository
      .findByHospitalIdOrderByRequestedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { AdtTransferDto.from(it) }
  }

  @Transactional
  fun createTransfer(
    hospitalId: UUID,
    req: AdtTransferRequestDto,
  ): AdtTransferDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ADTOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val fromWard = req.fromWard?.trim().orEmpty()
    require(fromWard.isNotEmpty() && fromWard.length <= 80) { "ADTOPS_FROM_WARD_REQUIRED" }
    val fromBed = req.fromBed?.trim().orEmpty()
    require(fromBed.isNotEmpty() && fromBed.length <= 40) { "ADTOPS_FROM_BED_REQUIRED" }
    val toWard = req.toWard?.trim().orEmpty()
    require(toWard.isNotEmpty() && toWard.length <= 80) { "ADTOPS_TO_WARD_REQUIRED" }
    val toBed = req.toBed?.trim().orEmpty()
    require(toBed.isNotEmpty() && toBed.length <= 40) { "ADTOPS_TO_BED_REQUIRED" }
    val saved =
      transferRepository.save(
        AdtTransferRequest(
          hospitalId = hospitalId,
          patientId = patientId,
          fromWard = fromWard,
          fromBed = fromBed,
          toWard = toWard,
          toBed = toBed,
          reason = req.reason?.trim()?.ifEmpty { null },
          status = "REQUESTED",
          requestedAt = Instant.now(),
        ),
      )
    return AdtTransferDto.from(saved)
  }

  @Transactional
  fun updateTransferStatus(
    id: UUID,
    hospitalId: UUID,
    req: AdtTransferStatusRequest,
  ): AdtTransferDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TRANSFER_STATUSES) { "ADTOPS_TRANSFER_STATUS_INVALID" }
    val transfer =
      transferRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ADTOPS_TRANSFER_NOT_FOUND")
    val wasCompleted = transfer.status == "COMPLETED"
    transfer.status = status
    if (status == "COMPLETED") {
      transfer.completedAt = transfer.completedAt ?: Instant.now()
    } else {
      transfer.completedAt = null
    }
    val saved = transferRepository.save(transfer)
    if (status == "COMPLETED" && !wasCompleted) {
      publishEvent(
        "adtops.transfer_completed",
        "transfer_request",
        saved.id!!,
        hospitalId,
        mapOf(
          "transferId" to saved.id,
          "patientId" to saved.patientId,
          "fromWard" to saved.fromWard,
          "fromBed" to saved.fromBed,
          "toWard" to saved.toWard,
          "toBed" to saved.toBed,
          "status" to saved.status,
        ),
      )
    }
    return AdtTransferDto.from(saved)
  }

  // --- Discharge plans -----------------------------------------------------
  @Transactional(readOnly = true)
  fun dischargePlans(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<AdtDischargePlanDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PLAN_STATUSES) { "ADTOPS_PLAN_STATUS_INVALID" }
    return dischargePlanRepository
      .findByHospitalIdOrderByPlannedDateDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { AdtDischargePlanDto.from(it) }
  }

  @Transactional
  fun createDischargePlan(
    hospitalId: UUID,
    req: AdtDischargePlanRequest,
  ): AdtDischargePlanDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ADTOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    req.admissionId?.let { findAdmission(hospitalId, it) }
    val plannedDate = req.plannedDate ?: throw IllegalArgumentException("ADTOPS_PLAN_DATE_REQUIRED")
    val dischargeType =
      req.dischargeType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(dischargeType.isNotEmpty() && dischargeType.length <= 30) { "ADTOPS_DISCHARGE_TYPE_INVALID" }
    val saved =
      dischargePlanRepository.save(
        AdtDischargePlan(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = req.admissionId,
          plannedDate = plannedDate,
          dischargeType = dischargeType,
          summary = req.summary?.trim()?.ifEmpty { null },
          medications = req.medications?.trim()?.ifEmpty { null },
          followUpDate = req.followUpDate,
          status = "DRAFT",
        ),
      )
    return AdtDischargePlanDto.from(saved)
  }

  @Transactional
  fun updateDischargePlanStatus(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
    req: AdtDischargePlanStatusRequest,
  ): AdtDischargePlanDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PLAN_STATUSES) { "ADTOPS_PLAN_STATUS_INVALID" }
    val plan =
      dischargePlanRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ADTOPS_PLAN_NOT_FOUND")
    plan.status = status
    if (status == "APPROVED" || status == "COMPLETED") {
      plan.approvedBy = actorId
      plan.approvedAt = plan.approvedAt ?: Instant.now()
    } else {
      plan.approvedBy = null
      plan.approvedAt = null
    }
    return AdtDischargePlanDto.from(dischargePlanRepository.save(plan))
  }

  // --- Discharge summaries ------------------------------------------------
  @Transactional(readOnly = true)
  fun dischargeSummaries(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<AdtDischargeSummaryDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SUMMARY_STATUSES) { "ADTOPS_SUMMARY_STATUS_INVALID" }
    return dischargeSummaryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { AdtDischargeSummaryDto.from(it) }
  }

  @Transactional
  fun createDischargeSummary(
    hospitalId: UUID,
    req: AdtDischargeSummaryRequest,
  ): AdtDischargeSummaryDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ADTOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    req.admissionId?.let { findAdmission(hospitalId, it) }
    val language =
      req.languageCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "ADTOPS_LANGUAGE_INVALID" }
    val saved =
      dischargeSummaryRepository.save(
        AdtDischargeSummary(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = req.admissionId,
          diagnosis = req.diagnosis?.trim()?.ifEmpty { null },
          course = req.course?.trim()?.ifEmpty { null },
          dischargeCondition =
            req.dischargeCondition
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          languageCode = language,
          status = "DRAFT",
        ),
      )
    return AdtDischargeSummaryDto.from(saved)
  }

  @Transactional
  fun finalizeDischargeSummary(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): AdtDischargeSummaryDto {
    val summary =
      dischargeSummaryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ADTOPS_SUMMARY_NOT_FOUND")
    val wasFinalized = summary.status == "FINALIZED"
    summary.status = "FINALIZED"
    summary.finalizedBy = actorId
    summary.finalizedAt = summary.finalizedAt ?: Instant.now()
    val saved = dischargeSummaryRepository.save(summary)
    if (!wasFinalized) {
      publishEvent(
        "adtops.discharge_finalized",
        "discharge_summary",
        saved.id!!,
        hospitalId,
        mapOf(
          "summaryId" to saved.id,
          "patientId" to saved.patientId,
          "admissionId" to saved.admissionId,
          "languageCode" to saved.languageCode,
          "status" to saved.status,
        ),
      )
    }
    return AdtDischargeSummaryDto.from(saved)
  }

  // --- TTO items -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun ttoItems(
    hospitalId: UUID,
    dischargePlanId: UUID?,
  ): List<AdtTtoItemDto> =
    ttoItemRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { dischargePlanId == null || it.dischargePlanId == dischargePlanId }
      .map { AdtTtoItemDto.from(it) }

  @Transactional
  fun createTtoItem(
    hospitalId: UUID,
    req: AdtTtoItemRequest,
  ): AdtTtoItemDto {
    val planId = req.dischargePlanId ?: throw IllegalArgumentException("ADTOPS_TTO_PLAN_REQUIRED")
    dischargePlanRepository.findByIdAndHospitalId(planId, hospitalId)
      ?: throw IllegalArgumentException("ADTOPS_TTO_PLAN_NOT_FOUND")
    val drugName = req.drugName?.trim().orEmpty()
    require(drugName.isNotEmpty() && drugName.length <= 160) { "ADTOPS_TTO_DRUG_REQUIRED" }
    val dose = req.dose?.trim().orEmpty()
    require(dose.isNotEmpty() && dose.length <= 80) { "ADTOPS_TTO_DOSE_REQUIRED" }
    val frequency = req.frequency?.trim().orEmpty()
    require(frequency.isNotEmpty() && frequency.length <= 80) { "ADTOPS_TTO_FREQUENCY_REQUIRED" }
    val duration = req.durationDays ?: throw IllegalArgumentException("ADTOPS_TTO_DURATION_INVALID")
    require(duration > 0) { "ADTOPS_TTO_DURATION_INVALID" }
    val saved =
      ttoItemRepository.save(
        AdtTtoItem(
          hospitalId = hospitalId,
          dischargePlanId = planId,
          drugName = drugName,
          dose = dose,
          frequency = frequency,
          durationDays = duration,
          instructions = req.instructions?.trim()?.ifEmpty { null },
        ),
      )
    return AdtTtoItemDto.from(saved)
  }

  // --- Birth / death records ----------------------------------------------
  @Transactional(readOnly = true)
  fun birthDeathRecords(
    hospitalId: UUID,
    recordType: String?,
    status: String?,
  ): List<AdtBirthDeathDto> {
    val type = recordType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in RECORD_TYPES) { "ADTOPS_RECORD_TYPE_INVALID" }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BIRTH_DEATH_STATUSES) { "ADTOPS_BIRTH_DEATH_STATUS_INVALID" }
    return birthDeathRepository
      .findByHospitalIdOrderByEventAtDesc(hospitalId)
      .filter { type == null || it.recordType == type }
      .filter { st == null || it.status == st }
      .map { AdtBirthDeathDto.from(it) }
  }

  @Transactional
  fun createBirthDeathRecord(
    hospitalId: UUID,
    req: AdtBirthDeathRequest,
  ): AdtBirthDeathDto {
    val recordType =
      req.recordType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(recordType in RECORD_TYPES) { "ADTOPS_RECORD_TYPE_INVALID" }
    val eventAt = req.eventAt ?: throw IllegalArgumentException("ADTOPS_EVENT_AT_REQUIRED")
    req.patientId?.let { findPatient(hospitalId, it) }
    val saved =
      birthDeathRepository.save(
        AdtBirthDeathRecord(
          hospitalId = hospitalId,
          patientId = req.patientId,
          recordType = recordType,
          eventAt = eventAt,
          certificateNo =
            req.certificateNo
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          informant =
            req.informant
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          municipalReported = req.municipalReported ?: false,
          status = "PENDING",
        ),
      )
    publishEvent(
      "adtops.birth_death_recorded",
      "birth_death_record",
      saved.id!!,
      hospitalId,
      mapOf(
        "recordId" to saved.id,
        "patientId" to saved.patientId,
        "recordType" to saved.recordType,
        "eventAt" to saved.eventAt,
        "status" to saved.status,
      ),
    )
    return AdtBirthDeathDto.from(saved)
  }

  @Transactional
  fun updateBirthDeathStatus(
    id: UUID,
    hospitalId: UUID,
    req: AdtBirthDeathStatusRequest,
  ): AdtBirthDeathDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BIRTH_DEATH_STATUSES) { "ADTOPS_BIRTH_DEATH_STATUS_INVALID" }
    val record =
      birthDeathRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ADTOPS_BIRTH_DEATH_NOT_FOUND")
    record.status = status
    req.certificateNo?.let { record.certificateNo = it.trim().take(80).ifEmpty { null } }
    req.municipalReported?.let { record.municipalReported = it }
    if (status == "REPORTED" || status == "CERTIFIED") record.municipalReported = true
    return AdtBirthDeathDto.from(birthDeathRepository.save(record))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val admissions = admissionRepository.findByHospitalIdOrderByAdmittedAtDesc(hospitalId)
    val reservations = reservationRepository.findByHospitalIdOrderByStartsAtDesc(hospitalId)
    val transfers = transferRepository.findByHospitalIdOrderByRequestedAtDesc(hospitalId)
    val plans = dischargePlanRepository.findByHospitalIdOrderByPlannedDateDesc(hospitalId)
    val summaries = dischargeSummaryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val records = birthDeathRepository.findByHospitalIdOrderByEventAtDesc(hospitalId)
    return mapOf(
      "activeAdmissions" to admissions.count { it.status == "ADMITTED" || it.status == "TRANSFERRED" },
      "activeReservations" to reservations.count { it.status == "HELD" || it.status == "CONFIRMED" },
      "pendingTransfers" to transfers.count { it.status == "REQUESTED" || it.status == "IN_PROGRESS" },
      "pendingDischargePlans" to plans.count { it.status == "DRAFT" },
      "draftSummaries" to summaries.count { it.status == "DRAFT" },
      "pendingBirthDeath" to records.count { it.status == "PENDING" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("ADTOPS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "ADTOPS_PATIENT_NOT_FOUND" }
    return patient
  }

  private fun findAdmission(
    hospitalId: UUID,
    admissionId: UUID,
  ): AdtAdmission =
    admissionRepository.findByIdAndHospitalId(admissionId, hospitalId)
      ?: throw IllegalArgumentException("ADTOPS_ADMISSION_NOT_FOUND")

  private fun publishEvent(
    eventType: String,
    entityType: String,
    entityId: UUID,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "adtops",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "ADT_OPS"),
      ),
    )
  }
}
