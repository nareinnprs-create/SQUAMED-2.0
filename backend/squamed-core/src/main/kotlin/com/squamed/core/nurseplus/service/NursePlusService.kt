package com.squamed.core.nurseplus.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.nurseplus.api.NursePlusAcuityScoreDto
import com.squamed.core.nurseplus.api.NursePlusAcuityScoreRequest
import com.squamed.core.nurseplus.api.NursePlusAcuityScoreStatusRequest
import com.squamed.core.nurseplus.api.NursePlusBedTurnoverTaskDto
import com.squamed.core.nurseplus.api.NursePlusBedTurnoverTaskRequest
import com.squamed.core.nurseplus.api.NursePlusBedTurnoverTaskStatusRequest
import com.squamed.core.nurseplus.api.NursePlusHandoverItemDto
import com.squamed.core.nurseplus.api.NursePlusHandoverItemRequest
import com.squamed.core.nurseplus.api.NursePlusHandoverItemStatusRequest
import com.squamed.core.nurseplus.api.NursePlusNursingQualityCheckDto
import com.squamed.core.nurseplus.api.NursePlusNursingQualityCheckRequest
import com.squamed.core.nurseplus.api.NursePlusNursingQualityCheckStatusRequest
import com.squamed.core.nurseplus.api.NursePlusNursingTaskDto
import com.squamed.core.nurseplus.api.NursePlusNursingTaskRequest
import com.squamed.core.nurseplus.api.NursePlusNursingTaskStatusRequest
import com.squamed.core.nurseplus.api.NursePlusPatientAssignmentDto
import com.squamed.core.nurseplus.api.NursePlusPatientAssignmentRequest
import com.squamed.core.nurseplus.api.NursePlusPatientAssignmentStatusRequest
import com.squamed.core.nurseplus.api.NursePlusShiftCensusDto
import com.squamed.core.nurseplus.api.NursePlusShiftCensusRequest
import com.squamed.core.nurseplus.api.NursePlusShiftCensusStatusRequest
import com.squamed.core.nurseplus.domain.NursePlusAcuityScore
import com.squamed.core.nurseplus.domain.NursePlusBedTurnoverTask
import com.squamed.core.nurseplus.domain.NursePlusHandoverItem
import com.squamed.core.nurseplus.domain.NursePlusNursingQualityCheck
import com.squamed.core.nurseplus.domain.NursePlusNursingTask
import com.squamed.core.nurseplus.domain.NursePlusPatientAssignment
import com.squamed.core.nurseplus.domain.NursePlusShiftCensus
import com.squamed.core.nurseplus.repository.NursePlusAcuityScoreRepository
import com.squamed.core.nurseplus.repository.NursePlusBedTurnoverTaskRepository
import com.squamed.core.nurseplus.repository.NursePlusHandoverItemRepository
import com.squamed.core.nurseplus.repository.NursePlusNursingQualityCheckRepository
import com.squamed.core.nurseplus.repository.NursePlusNursingTaskRepository
import com.squamed.core.nurseplus.repository.NursePlusPatientAssignmentRepository
import com.squamed.core.nurseplus.repository.NursePlusShiftCensusRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class NursePlusService(
  private val censusRepository: NursePlusShiftCensusRepository,
  private val taskRepository: NursePlusNursingTaskRepository,
  private val assignmentRepository: NursePlusPatientAssignmentRepository,
  private val acuityRepository: NursePlusAcuityScoreRepository,
  private val handoverRepository: NursePlusHandoverItemRepository,
  private val bedTurnoverRepository: NursePlusBedTurnoverTaskRepository,
  private val qualityCheckRepository: NursePlusNursingQualityCheckRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val SHIFTS = setOf("MORNING", "EVENING", "NIGHT")
    val CENSUS_STATUSES = setOf("DRAFT", "SUBMITTED", "APPROVED")
    val TASK_TYPES = setOf("MEDICATION", "VITALS", "DRESSING", "ASSESSMENT", "COLLECTION", "OTHER")
    val TASK_PRIORITIES = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
    val TASK_STATUSES = setOf("OPEN", "IN_PROGRESS", "DONE", "ESCALATED")
    val ACUITY_LEVELS = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
    val ASSIGNMENT_STATUSES = setOf("ACTIVE", "RELEASED")
    val ACUITY_STATUSES = setOf("RECORDED", "REVIEWED")
    val HANDOVER_STATUSES = setOf("PENDING", "ACCEPTED", "REJECTED")
    val BED_TURNOVER_STATUSES = setOf("PENDING", "IN_PROGRESS", "COMPLETED")
    val QUALITY_CHECK_RESULTS = setOf("PASS", "FAIL")
    val QUALITY_CHECK_STATUSES = setOf("RECORDED", "ACTION_REQUIRED")
  }

  // --- Shift census ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun census(
    hospitalId: UUID,
    ward: String?,
    shift: String?,
    status: String?,
    from: LocalDate?,
    to: LocalDate?,
  ): List<NursePlusShiftCensusDto> {
    val sh = shift?.trim()?.uppercase()?.ifEmpty { null }
    if (sh != null) require(sh in SHIFTS) { "NURSEPLUS_SHIFT_INVALID" }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CENSUS_STATUSES) { "NURSEPLUS_CENSUS_STATUS_INVALID" }
    return censusRepository
      .findByHospitalIdOrderByCensusDateDescCreatedAtDesc(hospitalId)
      .filter { ward == null || it.ward.equals(ward.trim(), ignoreCase = true) }
      .filter { sh == null || it.shift == sh }
      .filter { st == null || it.status == st }
      .filter { from == null || !it.censusDate.isBefore(from) }
      .filter { to == null || !it.censusDate.isAfter(to) }
      .map { NursePlusShiftCensusDto.from(it) }
  }

  @Transactional
  fun createCensus(
    hospitalId: UUID,
    req: NursePlusShiftCensusRequest,
  ): NursePlusShiftCensusDto {
    val ward = req.ward?.trim().orEmpty()
    require(ward.isNotEmpty() && ward.length <= 120) { "NURSEPLUS_CENSUS_WARD_INVALID" }
    val shift =
      req.shift
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(shift in SHIFTS) { "NURSEPLUS_SHIFT_INVALID" }
    val date = req.censusDate ?: throw IllegalArgumentException("NURSEPLUS_CENSUS_DATE_REQUIRED")
    val totalBeds = req.totalBeds ?: throw IllegalArgumentException("NURSEPLUS_CENSUS_BEDS_REQUIRED")
    val occupiedBeds = req.occupiedBeds ?: throw IllegalArgumentException("NURSEPLUS_CENSUS_BEDS_REQUIRED")
    require(totalBeds >= 0 && occupiedBeds >= 0) { "NURSEPLUS_CENSUS_BEDS_INVALID" }
    require(occupiedBeds <= totalBeds) { "NURSEPLUS_CENSUS_OCCUPANCY_INVALID" }
    val admissions = req.admissions ?: 0
    val discharges = req.discharges ?: 0
    val transfers = req.transfers ?: 0
    require(admissions >= 0 && discharges >= 0 && transfers >= 0) { "NURSEPLUS_CENSUS_MOVEMENT_INVALID" }
    val saved =
      censusRepository.save(
        NursePlusShiftCensus(
          hospitalId = hospitalId,
          ward = ward,
          shift = shift,
          censusDate = date,
          totalBeds = totalBeds,
          occupiedBeds = occupiedBeds,
          admissions = admissions,
          discharges = discharges,
          transfers = transfers,
          status = "DRAFT",
        ),
      )
    return NursePlusShiftCensusDto.from(saved)
  }

  @Transactional
  fun updateCensusStatus(
    id: UUID,
    hospitalId: UUID,
    req: NursePlusShiftCensusStatusRequest,
  ): NursePlusShiftCensusDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CENSUS_STATUSES) { "NURSEPLUS_CENSUS_STATUS_INVALID" }
    val census =
      censusRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("NURSEPLUS_CENSUS_NOT_FOUND")
    val wasSubmitted = census.status == "SUBMITTED" || census.status == "APPROVED"
    census.status = status
    if (status == "SUBMITTED" || status == "APPROVED") {
      req.submittedBy?.let { census.submittedBy = it }
      census.submittedAt = census.submittedAt ?: Instant.now()
    }
    val saved = censusRepository.save(census)
    if (status == "SUBMITTED" && !wasSubmitted) {
      publishEvent(
        eventType = "nurseplus.census_submitted",
        entityType = "shift_census",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "censusId" to saved.id,
            "ward" to saved.ward,
            "shift" to saved.shift,
            "censusDate" to saved.censusDate.toString(),
            "occupiedBeds" to saved.occupiedBeds,
            "totalBeds" to saved.totalBeds,
            "status" to saved.status,
            "location" to "NURSING_PLUS",
          ),
      )
    }
    return NursePlusShiftCensusDto.from(saved)
  }

  // --- Nursing tasks --------------------------------------------------------
  @Transactional(readOnly = true)
  fun tasks(
    hospitalId: UUID,
    patientId: UUID?,
    ward: String?,
    status: String?,
    priority: String?,
  ): List<NursePlusNursingTaskDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TASK_STATUSES) { "NURSEPLUS_TASK_STATUS_INVALID" }
    val pr = priority?.trim()?.uppercase()?.ifEmpty { null }
    if (pr != null) require(pr in TASK_PRIORITIES) { "NURSEPLUS_TASK_PRIORITY_INVALID" }
    return taskRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { ward == null || it.ward.equals(ward.trim(), ignoreCase = true) }
      .filter { st == null || it.status == st }
      .filter { pr == null || it.priority == pr }
      .map { NursePlusNursingTaskDto.from(it) }
  }

  @Transactional
  fun createTask(
    hospitalId: UUID,
    req: NursePlusNursingTaskRequest,
  ): NursePlusNursingTaskDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val taskType =
      req.taskType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(taskType in TASK_TYPES) { "NURSEPLUS_TASK_TYPE_INVALID" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "NURSEPLUS_TASK_TITLE_INVALID" }
    val priority =
      req.priority
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "MEDIUM"
    require(priority in TASK_PRIORITIES) { "NURSEPLUS_TASK_PRIORITY_INVALID" }
    val saved =
      taskRepository.save(
        NursePlusNursingTask(
          hospitalId = hospitalId,
          patientId = req.patientId,
          ward =
            req.ward
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          taskType = taskType,
          title = title,
          dueAt = req.dueAt,
          priority = priority,
          status = "OPEN",
          assignedTo = req.assignedTo,
        ),
      )
    return NursePlusNursingTaskDto.from(saved)
  }

  @Transactional
  fun updateTaskStatus(
    id: UUID,
    hospitalId: UUID,
    req: NursePlusNursingTaskStatusRequest,
  ): NursePlusNursingTaskDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TASK_STATUSES) { "NURSEPLUS_TASK_STATUS_INVALID" }
    val task =
      taskRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("NURSEPLUS_TASK_NOT_FOUND")
    val wasEscalated = task.status == "ESCALATED"
    task.status = status
    req.assignedTo?.let { task.assignedTo = it }
    task.completedAt =
      when (status) {
        "DONE" -> task.completedAt ?: Instant.now()
        else -> null
      }
    val saved = taskRepository.save(task)
    if (status == "ESCALATED" && !wasEscalated) {
      publishEvent(
        eventType = "nurseplus.task_escalated",
        entityType = "nursing_task",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "taskId" to saved.id,
            "patientId" to saved.patientId,
            "ward" to saved.ward,
            "taskType" to saved.taskType,
            "title" to saved.title,
            "priority" to saved.priority,
            "assignedTo" to saved.assignedTo,
            "status" to saved.status,
            "location" to "NURSING_PLUS",
          ),
      )
    }
    return NursePlusNursingTaskDto.from(saved)
  }

  // --- Patient assignments --------------------------------------------------
  @Transactional(readOnly = true)
  fun assignments(
    hospitalId: UUID,
    patientId: UUID?,
    ward: String?,
    shift: String?,
    status: String?,
  ): List<NursePlusPatientAssignmentDto> {
    val sh = shift?.trim()?.uppercase()?.ifEmpty { null }
    if (sh != null) require(sh in SHIFTS) { "NURSEPLUS_SHIFT_INVALID" }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ASSIGNMENT_STATUSES) { "NURSEPLUS_ASSIGNMENT_STATUS_INVALID" }
    return assignmentRepository
      .findByHospitalIdOrderByAssignedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { ward == null || it.ward.equals(ward.trim(), ignoreCase = true) }
      .filter { sh == null || it.shift == sh }
      .filter { st == null || it.status == st }
      .map { NursePlusPatientAssignmentDto.from(it) }
  }

  @Transactional
  fun createAssignment(
    hospitalId: UUID,
    req: NursePlusPatientAssignmentRequest,
  ): NursePlusPatientAssignmentDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("NURSEPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val ward = req.ward?.trim().orEmpty()
    require(ward.isNotEmpty() && ward.length <= 120) { "NURSEPLUS_ASSIGNMENT_WARD_INVALID" }
    val nurseName = req.nurseName?.trim().orEmpty()
    require(nurseName.isNotEmpty() && nurseName.length <= 160) { "NURSEPLUS_NURSE_NAME_INVALID" }
    val shift =
      req.shift
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(shift in SHIFTS) { "NURSEPLUS_SHIFT_INVALID" }
    val acuity =
      req.acuity
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(acuity in ACUITY_LEVELS) { "NURSEPLUS_ACUITY_LEVEL_INVALID" }
    val saved =
      assignmentRepository.save(
        NursePlusPatientAssignment(
          hospitalId = hospitalId,
          patientId = patientId,
          ward = ward,
          bedCode =
            req.bedCode
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          nurseName = nurseName,
          shift = shift,
          acuity = acuity,
          status = "ACTIVE",
          assignedAt = Instant.now(),
        ),
      )
    return NursePlusPatientAssignmentDto.from(saved)
  }

  @Transactional
  fun updateAssignmentStatus(
    id: UUID,
    hospitalId: UUID,
    req: NursePlusPatientAssignmentStatusRequest,
  ): NursePlusPatientAssignmentDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ASSIGNMENT_STATUSES) { "NURSEPLUS_ASSIGNMENT_STATUS_INVALID" }
    val assignment =
      assignmentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("NURSEPLUS_ASSIGNMENT_NOT_FOUND")
    assignment.status = status
    return NursePlusPatientAssignmentDto.from(assignmentRepository.save(assignment))
  }

  // --- Acuity scores --------------------------------------------------------
  @Transactional(readOnly = true)
  fun acuity(
    hospitalId: UUID,
    patientId: UUID?,
    ward: String?,
    level: String?,
    status: String?,
  ): List<NursePlusAcuityScoreDto> {
    val lv = level?.trim()?.uppercase()?.ifEmpty { null }
    if (lv != null) require(lv in ACUITY_LEVELS) { "NURSEPLUS_ACUITY_LEVEL_INVALID" }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ACUITY_STATUSES) { "NURSEPLUS_ACUITY_STATUS_INVALID" }
    return acuityRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { ward == null || it.ward.equals(ward.trim(), ignoreCase = true) }
      .filter { lv == null || it.level == lv }
      .filter { st == null || it.status == st }
      .map { NursePlusAcuityScoreDto.from(it) }
  }

  @Transactional
  fun createAcuity(
    hospitalId: UUID,
    req: NursePlusAcuityScoreRequest,
  ): NursePlusAcuityScoreDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("NURSEPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val score = req.score ?: throw IllegalArgumentException("NURSEPLUS_ACUITY_SCORE_REQUIRED")
    require(score >= 0) { "NURSEPLUS_ACUITY_SCORE_INVALID" }
    val level =
      req.level
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(level in ACUITY_LEVELS) { "NURSEPLUS_ACUITY_LEVEL_INVALID" }
    val saved =
      acuityRepository.save(
        NursePlusAcuityScore(
          hospitalId = hospitalId,
          patientId = patientId,
          ward =
            req.ward
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          score = score,
          level = level,
          status = "RECORDED",
          recordedBy = req.recordedBy,
          recordedAt = Instant.now(),
        ),
      )
    return NursePlusAcuityScoreDto.from(saved)
  }

  @Transactional
  fun updateAcuityStatus(
    id: UUID,
    hospitalId: UUID,
    req: NursePlusAcuityScoreStatusRequest,
  ): NursePlusAcuityScoreDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ACUITY_STATUSES) { "NURSEPLUS_ACUITY_STATUS_INVALID" }
    val acuity =
      acuityRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("NURSEPLUS_ACUITY_NOT_FOUND")
    acuity.status = status
    req.recordedBy?.let { acuity.recordedBy = it }
    return NursePlusAcuityScoreDto.from(acuityRepository.save(acuity))
  }

  // --- Handovers ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun handovers(
    hospitalId: UUID,
    patientId: UUID?,
    ward: String?,
    shift: String?,
    status: String?,
  ): List<NursePlusHandoverItemDto> {
    val sh = shift?.trim()?.uppercase()?.ifEmpty { null }
    if (sh != null) require(sh in SHIFTS) { "NURSEPLUS_SHIFT_INVALID" }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in HANDOVER_STATUSES) { "NURSEPLUS_HANDOVER_STATUS_INVALID" }
    return handoverRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { ward == null || it.ward.equals(ward.trim(), ignoreCase = true) }
      .filter { sh == null || it.shift == sh }
      .filter { st == null || it.status == st }
      .map { NursePlusHandoverItemDto.from(it) }
  }

  @Transactional
  fun createHandover(
    hospitalId: UUID,
    req: NursePlusHandoverItemRequest,
  ): NursePlusHandoverItemDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val ward = req.ward?.trim().orEmpty()
    require(ward.isNotEmpty() && ward.length <= 120) { "NURSEPLUS_HANDOVER_WARD_INVALID" }
    val shift =
      req.shift
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(shift in SHIFTS) { "NURSEPLUS_SHIFT_INVALID" }
    val saved =
      handoverRepository.save(
        NursePlusHandoverItem(
          hospitalId = hospitalId,
          patientId = req.patientId,
          ward = ward,
          shift = shift,
          summary = req.summary?.trim()?.ifEmpty { null },
          status = "PENDING",
        ),
      )
    return NursePlusHandoverItemDto.from(saved)
  }

  @Transactional
  fun updateHandoverStatus(
    id: UUID,
    hospitalId: UUID,
    req: NursePlusHandoverItemStatusRequest,
  ): NursePlusHandoverItemDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in HANDOVER_STATUSES) { "NURSEPLUS_HANDOVER_STATUS_INVALID" }
    val handover =
      handoverRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("NURSEPLUS_HANDOVER_NOT_FOUND")
    val wasAccepted = handover.status == "ACCEPTED"
    handover.status = status
    if (status == "ACCEPTED") {
      req.acceptedBy?.let { handover.acceptedBy = it }
      handover.acceptedAt = handover.acceptedAt ?: Instant.now()
    } else {
      handover.acceptedAt = null
    }
    val saved = handoverRepository.save(handover)
    if (status == "ACCEPTED" && !wasAccepted) {
      publishEvent(
        eventType = "nurseplus.handover_accepted",
        entityType = "handover_item",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "handoverId" to saved.id,
            "patientId" to saved.patientId,
            "ward" to saved.ward,
            "shift" to saved.shift,
            "acceptedBy" to saved.acceptedBy,
            "status" to saved.status,
            "location" to "NURSING_PLUS",
          ),
      )
    }
    return NursePlusHandoverItemDto.from(saved)
  }

  // --- Bed turnover ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun bedTurnover(
    hospitalId: UUID,
    ward: String?,
    status: String?,
  ): List<NursePlusBedTurnoverTaskDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BED_TURNOVER_STATUSES) { "NURSEPLUS_TURNOVER_STATUS_INVALID" }
    return bedTurnoverRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { ward == null || it.ward.equals(ward.trim(), ignoreCase = true) }
      .filter { st == null || it.status == st }
      .map { NursePlusBedTurnoverTaskDto.from(it) }
  }

  @Transactional
  fun createBedTurnover(
    hospitalId: UUID,
    req: NursePlusBedTurnoverTaskRequest,
  ): NursePlusBedTurnoverTaskDto {
    val ward = req.ward?.trim().orEmpty()
    require(ward.isNotEmpty() && ward.length <= 120) { "NURSEPLUS_TURNOVER_WARD_INVALID" }
    val bedCode = req.bedCode?.trim().orEmpty()
    require(bedCode.isNotEmpty() && bedCode.length <= 40) { "NURSEPLUS_BED_CODE_INVALID" }
    val priority =
      req.priority
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "HIGH"
    require(priority in TASK_PRIORITIES) { "NURSEPLUS_TURNOVER_PRIORITY_INVALID" }
    val saved =
      bedTurnoverRepository.save(
        NursePlusBedTurnoverTask(
          hospitalId = hospitalId,
          ward = ward,
          bedCode = bedCode,
          priority = priority,
          status = "PENDING",
          assignedTo = req.assignedTo,
        ),
      )
    return NursePlusBedTurnoverTaskDto.from(saved)
  }

  @Transactional
  fun updateBedTurnoverStatus(
    id: UUID,
    hospitalId: UUID,
    req: NursePlusBedTurnoverTaskStatusRequest,
  ): NursePlusBedTurnoverTaskDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BED_TURNOVER_STATUSES) { "NURSEPLUS_TURNOVER_STATUS_INVALID" }
    val task =
      bedTurnoverRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("NURSEPLUS_TURNOVER_NOT_FOUND")
    task.status = status
    req.assignedTo?.let { task.assignedTo = it }
    task.completedAt =
      when (status) {
        "COMPLETED" -> task.completedAt ?: Instant.now()
        else -> null
      }
    return NursePlusBedTurnoverTaskDto.from(bedTurnoverRepository.save(task))
  }

  // --- Quality checks -------------------------------------------------------
  @Transactional(readOnly = true)
  fun qualityChecks(
    hospitalId: UUID,
    ward: String?,
    status: String?,
  ): List<NursePlusNursingQualityCheckDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in QUALITY_CHECK_STATUSES) { "NURSEPLUS_QUALITY_STATUS_INVALID" }
    return qualityCheckRepository
      .findByHospitalIdOrderByCheckedAtDesc(hospitalId)
      .filter { ward == null || it.ward.equals(ward.trim(), ignoreCase = true) }
      .filter { st == null || it.status == st }
      .map { NursePlusNursingQualityCheckDto.from(it) }
  }

  @Transactional
  fun createQualityCheck(
    hospitalId: UUID,
    req: NursePlusNursingQualityCheckRequest,
  ): NursePlusNursingQualityCheckDto {
    val ward = req.ward?.trim().orEmpty()
    require(ward.isNotEmpty() && ward.length <= 120) { "NURSEPLUS_QUALITY_WARD_INVALID" }
    val checkType = req.checkType?.trim().orEmpty()
    require(checkType.isNotEmpty() && checkType.length <= 120) { "NURSEPLUS_QUALITY_CHECK_TYPE_INVALID" }
    val result =
      req.result
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PASS"
    require(result in QUALITY_CHECK_RESULTS) { "NURSEPLUS_QUALITY_RESULT_INVALID" }
    val saved =
      qualityCheckRepository.save(
        NursePlusNursingQualityCheck(
          hospitalId = hospitalId,
          ward = ward,
          checkType = checkType,
          result = result,
          status = if (result == "FAIL") "ACTION_REQUIRED" else "RECORDED",
          checkedBy = req.checkedBy,
          checkedAt = Instant.now(),
        ),
      )
    return NursePlusNursingQualityCheckDto.from(saved)
  }

  @Transactional
  fun updateQualityCheckStatus(
    id: UUID,
    hospitalId: UUID,
    req: NursePlusNursingQualityCheckStatusRequest,
  ): NursePlusNursingQualityCheckDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in QUALITY_CHECK_STATUSES) { "NURSEPLUS_QUALITY_STATUS_INVALID" }
    val check =
      qualityCheckRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("NURSEPLUS_QUALITY_NOT_FOUND")
    check.status = status
    req.checkedBy?.let { check.checkedBy = it }
    return NursePlusNursingQualityCheckDto.from(qualityCheckRepository.save(check))
  }

  // --- Summary --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val census = censusRepository.findByHospitalIdOrderByCensusDateDescCreatedAtDesc(hospitalId)
    val tasks = taskRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val assignments = assignmentRepository.findByHospitalIdOrderByAssignedAtDesc(hospitalId)
    val acuity = acuityRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val handovers = handoverRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val turnover = bedTurnoverRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val quality = qualityCheckRepository.findByHospitalIdOrderByCheckedAtDesc(hospitalId)
    return mapOf(
      "submittedCensus" to census.count { it.status == "SUBMITTED" || it.status == "APPROVED" },
      "openTasks" to tasks.count { it.status == "OPEN" || it.status == "IN_PROGRESS" },
      "escalatedTasks" to tasks.count { it.status == "ESCALATED" },
      "activeAssignments" to assignments.count { it.status == "ACTIVE" },
      "highAcuityPatients" to acuity.count { it.level == "HIGH" || it.level == "CRITICAL" },
      "pendingHandovers" to handovers.count { it.status == "PENDING" },
      "pendingBedTurnover" to turnover.count { it.status == "PENDING" || it.status == "IN_PROGRESS" },
      "qualityActions" to quality.count { it.status == "ACTION_REQUIRED" },
    )
  }

  // --- Helpers --------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("NURSEPLUS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "NURSEPLUS_PATIENT_NOT_FOUND" }
    return patient
  }

  private fun publishEvent(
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
        source = "nurseplus",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
