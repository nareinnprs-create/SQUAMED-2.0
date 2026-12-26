package com.squamed.core.workforceplus.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.workforceplus.api.WorkforcePlusCredentialAlertDto
import com.squamed.core.workforceplus.api.WorkforcePlusCredentialAlertRequestDto
import com.squamed.core.workforceplus.api.WorkforcePlusCredentialAlertStatusRequest
import com.squamed.core.workforceplus.api.WorkforcePlusFatigueDto
import com.squamed.core.workforceplus.api.WorkforcePlusFatigueRequestDto
import com.squamed.core.workforceplus.api.WorkforcePlusFatigueStatusRequest
import com.squamed.core.workforceplus.api.WorkforcePlusLeaveDto
import com.squamed.core.workforceplus.api.WorkforcePlusLeaveRequestDto
import com.squamed.core.workforceplus.api.WorkforcePlusLeaveStatusRequest
import com.squamed.core.workforceplus.api.WorkforcePlusOvertimeDto
import com.squamed.core.workforceplus.api.WorkforcePlusOvertimeRequestDto
import com.squamed.core.workforceplus.api.WorkforcePlusOvertimeStatusRequest
import com.squamed.core.workforceplus.api.WorkforcePlusRosterForecastDto
import com.squamed.core.workforceplus.api.WorkforcePlusRosterForecastRequestDto
import com.squamed.core.workforceplus.api.WorkforcePlusRosterForecastStatusRequest
import com.squamed.core.workforceplus.api.WorkforcePlusShiftSwapDto
import com.squamed.core.workforceplus.api.WorkforcePlusShiftSwapRequestDto
import com.squamed.core.workforceplus.api.WorkforcePlusShiftSwapStatusRequest
import com.squamed.core.workforceplus.api.WorkforcePlusTrainingComplianceDto
import com.squamed.core.workforceplus.api.WorkforcePlusTrainingComplianceRequestDto
import com.squamed.core.workforceplus.api.WorkforcePlusTrainingComplianceStatusRequest
import com.squamed.core.workforceplus.api.WorkforcePlusTrainingMatrixDto
import com.squamed.core.workforceplus.api.WorkforcePlusTrainingMatrixRequestDto
import com.squamed.core.workforceplus.api.WorkforcePlusTrainingMatrixStatusRequest
import com.squamed.core.workforceplus.domain.WorkforcePlusCredentialAlert
import com.squamed.core.workforceplus.domain.WorkforcePlusFatigueScore
import com.squamed.core.workforceplus.domain.WorkforcePlusLeaveRequest
import com.squamed.core.workforceplus.domain.WorkforcePlusOvertimeRecord
import com.squamed.core.workforceplus.domain.WorkforcePlusRosterForecast
import com.squamed.core.workforceplus.domain.WorkforcePlusShiftSwapRequest
import com.squamed.core.workforceplus.domain.WorkforcePlusTrainingCompliance
import com.squamed.core.workforceplus.domain.WorkforcePlusTrainingMatrix
import com.squamed.core.workforceplus.repository.WorkforcePlusCredentialAlertRepository
import com.squamed.core.workforceplus.repository.WorkforcePlusFatigueScoreRepository
import com.squamed.core.workforceplus.repository.WorkforcePlusLeaveRequestRepository
import com.squamed.core.workforceplus.repository.WorkforcePlusOvertimeRecordRepository
import com.squamed.core.workforceplus.repository.WorkforcePlusRosterForecastRepository
import com.squamed.core.workforceplus.repository.WorkforcePlusShiftSwapRequestRepository
import com.squamed.core.workforceplus.repository.WorkforcePlusTrainingComplianceRepository
import com.squamed.core.workforceplus.repository.WorkforcePlusTrainingMatrixRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class WorkforcePlusService(
  private val shiftSwapRepository: WorkforcePlusShiftSwapRequestRepository,
  private val leaveRepository: WorkforcePlusLeaveRequestRepository,
  private val overtimeRepository: WorkforcePlusOvertimeRecordRepository,
  private val fatigueRepository: WorkforcePlusFatigueScoreRepository,
  private val credentialAlertRepository: WorkforcePlusCredentialAlertRepository,
  private val trainingMatrixRepository: WorkforcePlusTrainingMatrixRepository,
  private val trainingComplianceRepository: WorkforcePlusTrainingComplianceRepository,
  private val rosterForecastRepository: WorkforcePlusRosterForecastRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val SWAP_STATUSES = setOf("REQUESTED", "APPROVED", "REJECTED")
    val LEAVE_TYPES = setOf("CASUAL", "SICK", "EARNED", "MATERNITY")
    val LEAVE_STATUSES = setOf("REQUESTED", "APPROVED", "REJECTED", "CANCELLED")
    val OVERTIME_STATUSES = setOf("PENDING", "APPROVED", "REJECTED")
    val FATIGUE_STATUSES = setOf("OK", "WARN", "HIGH")
    val CREDENTIAL_STATUSES = setOf("OPEN", "ACKNOWLEDGED", "EXPIRED")
    val MATRIX_STATUSES = setOf("ACTIVE", "INACTIVE")
    val COMPLIANCE_STATUSES = setOf("DUE", "COMPLETED", "OVERDUE")
    val FORECAST_STATUSES = setOf("BALANCED", "SHORTAGE", "SURPLUS")
  }

  // --- Shift swaps ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun shiftSwaps(
    hospitalId: UUID,
    status: String?,
  ): List<WorkforcePlusShiftSwapDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SWAP_STATUSES) { "WORKFORCEPLUS_SWAP_STATUS_INVALID" }
    return shiftSwapRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { WorkforcePlusShiftSwapDto.from(it) }
  }

  @Transactional
  fun createShiftSwap(
    hospitalId: UUID,
    req: WorkforcePlusShiftSwapRequestDto,
  ): WorkforcePlusShiftSwapDto {
    val requester = req.requesterName?.trim().orEmpty()
    require(requester.isNotEmpty() && requester.length <= 160) { "WORKFORCEPLUS_SWAP_REQUESTER_INVALID" }
    val date = req.shiftDate ?: throw IllegalArgumentException("WORKFORCEPLUS_SWAP_DATE_REQUIRED")
    val code = req.shiftCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 40) { "WORKFORCEPLUS_SWAP_SHIFT_CODE_INVALID" }
    val saved =
      shiftSwapRepository.save(
        WorkforcePlusShiftSwapRequest(
          hospitalId = hospitalId,
          requesterName = requester,
          shiftDate = date,
          shiftCode = code,
          targetStaffName =
            req.targetStaffName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = "REQUESTED",
        ),
      )
    return WorkforcePlusShiftSwapDto.from(saved)
  }

  @Transactional
  fun updateShiftSwapStatus(
    id: UUID,
    hospitalId: UUID,
    req: WorkforcePlusShiftSwapStatusRequest,
  ): WorkforcePlusShiftSwapDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in SWAP_STATUSES) { "WORKFORCEPLUS_SWAP_STATUS_INVALID" }
    val swap =
      shiftSwapRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("WORKFORCEPLUS_SWAP_NOT_FOUND")
    swap.status = status
    if (status == "APPROVED") {
      swap.approvedBy = req.approvedBy
      swap.approvedAt = Instant.now()
    } else {
      swap.approvedBy = null
      swap.approvedAt = null
    }
    return WorkforcePlusShiftSwapDto.from(shiftSwapRepository.save(swap))
  }

  // --- Leave ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun leave(
    hospitalId: UUID,
    status: String?,
  ): List<WorkforcePlusLeaveDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in LEAVE_STATUSES) { "WORKFORCEPLUS_LEAVE_STATUS_INVALID" }
    return leaveRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { WorkforcePlusLeaveDto.from(it) }
  }

  @Transactional
  fun createLeave(
    hospitalId: UUID,
    req: WorkforcePlusLeaveRequestDto,
  ): WorkforcePlusLeaveDto {
    val staff = req.staffName?.trim().orEmpty()
    require(staff.isNotEmpty() && staff.length <= 160) { "WORKFORCEPLUS_LEAVE_STAFF_INVALID" }
    val type =
      req.leaveType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in LEAVE_TYPES) { "WORKFORCEPLUS_LEAVE_TYPE_INVALID" }
    val from = req.fromDate ?: throw IllegalArgumentException("WORKFORCEPLUS_LEAVE_FROM_REQUIRED")
    val to = req.toDate ?: throw IllegalArgumentException("WORKFORCEPLUS_LEAVE_TO_REQUIRED")
    require(!to.isBefore(from)) { "WORKFORCEPLUS_LEAVE_RANGE_INVALID" }
    val saved =
      leaveRepository.save(
        WorkforcePlusLeaveRequest(
          hospitalId = hospitalId,
          staffName = staff,
          leaveType = type,
          fromDate = from,
          toDate = to,
          status = "REQUESTED",
        ),
      )
    return WorkforcePlusLeaveDto.from(saved)
  }

  @Transactional
  fun updateLeaveStatus(
    id: UUID,
    hospitalId: UUID,
    req: WorkforcePlusLeaveStatusRequest,
  ): WorkforcePlusLeaveDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in LEAVE_STATUSES) { "WORKFORCEPLUS_LEAVE_STATUS_INVALID" }
    val leave =
      leaveRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("WORKFORCEPLUS_LEAVE_NOT_FOUND")
    val wasApproved = leave.status == "APPROVED"
    leave.status = status
    if (status == "APPROVED") {
      leave.approvedBy = req.approvedBy
      leave.approvedAt = Instant.now()
    } else {
      leave.approvedBy = null
      leave.approvedAt = null
    }
    val saved = leaveRepository.save(leave)
    if (status == "APPROVED" && !wasApproved) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "workforceplus.leave_approved",
          occurredAt = Instant.now(),
          source = "workforceplus",
          entityType = "leave_request",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "leaveRequestId" to saved.id,
              "staffName" to saved.staffName,
              "leaveType" to saved.leaveType,
              "fromDate" to saved.fromDate.toString(),
              "toDate" to saved.toDate.toString(),
              "status" to saved.status,
              "location" to "WORKFORCE_PLUS",
            ),
        ),
      )
    }
    return WorkforcePlusLeaveDto.from(saved)
  }

  // --- Overtime ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun overtime(
    hospitalId: UUID,
    status: String?,
  ): List<WorkforcePlusOvertimeDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in OVERTIME_STATUSES) { "WORKFORCEPLUS_OVERTIME_STATUS_INVALID" }
    return overtimeRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { WorkforcePlusOvertimeDto.from(it) }
  }

  @Transactional
  fun createOvertime(
    hospitalId: UUID,
    req: WorkforcePlusOvertimeRequestDto,
  ): WorkforcePlusOvertimeDto {
    val staff = req.staffName?.trim().orEmpty()
    require(staff.isNotEmpty() && staff.length <= 160) { "WORKFORCEPLUS_OVERTIME_STAFF_INVALID" }
    val date = req.workDate ?: throw IllegalArgumentException("WORKFORCEPLUS_OVERTIME_DATE_REQUIRED")
    val hours = req.overtimeHours ?: throw IllegalArgumentException("WORKFORCEPLUS_OVERTIME_HOURS_REQUIRED")
    require(hours >= BigDecimal.ZERO && hours <= BigDecimal("999.99")) { "WORKFORCEPLUS_OVERTIME_HOURS_INVALID" }
    val saved =
      overtimeRepository.save(
        WorkforcePlusOvertimeRecord(
          hospitalId = hospitalId,
          staffName = staff,
          workDate = date,
          overtimeHours = hours,
          reason =
            req.reason
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
          status = "PENDING",
        ),
      )
    return WorkforcePlusOvertimeDto.from(saved)
  }

  @Transactional
  fun updateOvertimeStatus(
    id: UUID,
    hospitalId: UUID,
    req: WorkforcePlusOvertimeStatusRequest,
  ): WorkforcePlusOvertimeDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in OVERTIME_STATUSES) { "WORKFORCEPLUS_OVERTIME_STATUS_INVALID" }
    val record =
      overtimeRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("WORKFORCEPLUS_OVERTIME_NOT_FOUND")
    record.status = status
    if (status == "APPROVED") {
      record.approvedBy = req.approvedBy
      record.approvedAt = Instant.now()
    } else {
      record.approvedBy = null
      record.approvedAt = null
    }
    return WorkforcePlusOvertimeDto.from(overtimeRepository.save(record))
  }

  // --- Fatigue -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun fatigue(
    hospitalId: UUID,
    status: String?,
  ): List<WorkforcePlusFatigueDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in FATIGUE_STATUSES) { "WORKFORCEPLUS_FATIGUE_STATUS_INVALID" }
    return fatigueRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { WorkforcePlusFatigueDto.from(it) }
  }

  @Transactional
  fun createFatigue(
    hospitalId: UUID,
    req: WorkforcePlusFatigueRequestDto,
  ): WorkforcePlusFatigueDto {
    val staff = req.staffName?.trim().orEmpty()
    require(staff.isNotEmpty() && staff.length <= 160) { "WORKFORCEPLUS_FATIGUE_STAFF_INVALID" }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 40) { "WORKFORCEPLUS_FATIGUE_PERIOD_INVALID" }
    val nights = req.consecutiveNights ?: 0
    require(nights >= 0) { "WORKFORCEPLUS_FATIGUE_NIGHTS_INVALID" }
    val hours = req.hoursLast7d ?: BigDecimal.ZERO
    require(hours >= BigDecimal.ZERO) { "WORKFORCEPLUS_FATIGUE_HOURS_INVALID" }
    val score = req.score ?: throw IllegalArgumentException("WORKFORCEPLUS_FATIGUE_SCORE_REQUIRED")
    require(score >= BigDecimal.ZERO) { "WORKFORCEPLUS_FATIGUE_SCORE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "OK"
    require(status in FATIGUE_STATUSES) { "WORKFORCEPLUS_FATIGUE_STATUS_INVALID" }
    val saved =
      fatigueRepository.save(
        WorkforcePlusFatigueScore(
          hospitalId = hospitalId,
          staffName = staff,
          period = period,
          consecutiveNights = nights,
          hoursLast7d = hours,
          score = score,
          status = status,
          recordedAt = Instant.now(),
        ),
      )
    if (status == "HIGH") publishFatigueHigh(saved)
    return WorkforcePlusFatigueDto.from(saved)
  }

  @Transactional
  fun updateFatigueStatus(
    id: UUID,
    hospitalId: UUID,
    req: WorkforcePlusFatigueStatusRequest,
  ): WorkforcePlusFatigueDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in FATIGUE_STATUSES) { "WORKFORCEPLUS_FATIGUE_STATUS_INVALID" }
    val record =
      fatigueRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("WORKFORCEPLUS_FATIGUE_NOT_FOUND")
    val wasHigh = record.status == "HIGH"
    record.status = status
    val saved = fatigueRepository.save(record)
    if (status == "HIGH" && !wasHigh) publishFatigueHigh(saved)
    return WorkforcePlusFatigueDto.from(saved)
  }

  private fun publishFatigueHigh(record: WorkforcePlusFatigueScore) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "workforceplus.fatigue_high",
        occurredAt = Instant.now(),
        source = "workforceplus",
        entityType = "fatigue_score",
        entityId = record.id,
        hospitalId = record.hospitalId,
        payload =
          mapOf(
            "fatigueScoreId" to record.id,
            "staffName" to record.staffName,
            "period" to record.period,
            "score" to record.score,
            "consecutiveNights" to record.consecutiveNights,
            "hoursLast7d" to record.hoursLast7d,
            "status" to record.status,
            "location" to "WORKFORCE_PLUS",
          ),
      ),
    )
  }

  // --- Credential alerts ---------------------------------------------------
  @Transactional(readOnly = true)
  fun credentialAlerts(
    hospitalId: UUID,
    status: String?,
  ): List<WorkforcePlusCredentialAlertDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CREDENTIAL_STATUSES) { "WORKFORCEPLUS_CREDENTIAL_STATUS_INVALID" }
    return credentialAlertRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { WorkforcePlusCredentialAlertDto.from(it) }
  }

  @Transactional
  fun createCredentialAlert(
    hospitalId: UUID,
    req: WorkforcePlusCredentialAlertRequestDto,
  ): WorkforcePlusCredentialAlertDto {
    val staff = req.staffName?.trim().orEmpty()
    require(staff.isNotEmpty() && staff.length <= 160) { "WORKFORCEPLUS_CREDENTIAL_STAFF_INVALID" }
    val type = req.credentialType?.trim().orEmpty()
    require(type.isNotEmpty() && type.length <= 120) { "WORKFORCEPLUS_CREDENTIAL_TYPE_INVALID" }
    val expiry = req.expiryDate ?: throw IllegalArgumentException("WORKFORCEPLUS_CREDENTIAL_EXPIRY_REQUIRED")
    val saved =
      credentialAlertRepository.save(
        WorkforcePlusCredentialAlert(
          hospitalId = hospitalId,
          staffName = staff,
          credentialType = type,
          expiryDate = expiry,
          status = "OPEN",
        ),
      )
    return WorkforcePlusCredentialAlertDto.from(saved)
  }

  @Transactional
  fun updateCredentialAlertStatus(
    id: UUID,
    hospitalId: UUID,
    req: WorkforcePlusCredentialAlertStatusRequest,
  ): WorkforcePlusCredentialAlertDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CREDENTIAL_STATUSES) { "WORKFORCEPLUS_CREDENTIAL_STATUS_INVALID" }
    val alert =
      credentialAlertRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("WORKFORCEPLUS_CREDENTIAL_NOT_FOUND")
    alert.status = status
    if (status == "ACKNOWLEDGED") {
      alert.acknowledgedBy = req.acknowledgedBy
      alert.acknowledgedAt = Instant.now()
    } else {
      alert.acknowledgedBy = null
      alert.acknowledgedAt = null
    }
    return WorkforcePlusCredentialAlertDto.from(credentialAlertRepository.save(alert))
  }

  // --- Training matrix -----------------------------------------------------
  @Transactional(readOnly = true)
  fun trainingMatrix(
    hospitalId: UUID,
    status: String?,
  ): List<WorkforcePlusTrainingMatrixDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MATRIX_STATUSES) { "WORKFORCEPLUS_MATRIX_STATUS_INVALID" }
    return trainingMatrixRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { WorkforcePlusTrainingMatrixDto.from(it) }
  }

  @Transactional
  fun createTrainingMatrix(
    hospitalId: UUID,
    req: WorkforcePlusTrainingMatrixRequestDto,
  ): WorkforcePlusTrainingMatrixDto {
    val role = req.roleCode?.trim().orEmpty()
    require(role.isNotEmpty() && role.length <= 60) { "WORKFORCEPLUS_MATRIX_ROLE_INVALID" }
    val course = req.courseCode?.trim().orEmpty()
    require(course.isNotEmpty() && course.length <= 60) { "WORKFORCEPLUS_MATRIX_COURSE_INVALID" }
    val saved =
      trainingMatrixRepository.save(
        WorkforcePlusTrainingMatrix(
          hospitalId = hospitalId,
          roleCode = role,
          courseCode = course,
          mandatory = req.mandatory ?: true,
          status = "ACTIVE",
        ),
      )
    return WorkforcePlusTrainingMatrixDto.from(saved)
  }

  @Transactional
  fun updateTrainingMatrixStatus(
    id: UUID,
    hospitalId: UUID,
    req: WorkforcePlusTrainingMatrixStatusRequest,
  ): WorkforcePlusTrainingMatrixDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in MATRIX_STATUSES) { "WORKFORCEPLUS_MATRIX_STATUS_INVALID" }
    val row =
      trainingMatrixRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("WORKFORCEPLUS_MATRIX_NOT_FOUND")
    row.status = status
    return WorkforcePlusTrainingMatrixDto.from(trainingMatrixRepository.save(row))
  }

  // --- Training compliance -------------------------------------------------
  @Transactional(readOnly = true)
  fun trainingCompliance(
    hospitalId: UUID,
    status: String?,
  ): List<WorkforcePlusTrainingComplianceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in COMPLIANCE_STATUSES) { "WORKFORCEPLUS_COMPLIANCE_STATUS_INVALID" }
    return trainingComplianceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { WorkforcePlusTrainingComplianceDto.from(it) }
  }

  @Transactional
  fun createTrainingCompliance(
    hospitalId: UUID,
    req: WorkforcePlusTrainingComplianceRequestDto,
  ): WorkforcePlusTrainingComplianceDto {
    val staff = req.staffName?.trim().orEmpty()
    require(staff.isNotEmpty() && staff.length <= 160) { "WORKFORCEPLUS_COMPLIANCE_STAFF_INVALID" }
    val course = req.courseCode?.trim().orEmpty()
    require(course.isNotEmpty() && course.length <= 60) { "WORKFORCEPLUS_COMPLIANCE_COURSE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DUE"
    require(status in COMPLIANCE_STATUSES) { "WORKFORCEPLUS_COMPLIANCE_STATUS_INVALID" }
    val saved =
      trainingComplianceRepository.save(
        WorkforcePlusTrainingCompliance(
          hospitalId = hospitalId,
          staffName = staff,
          courseCode = course,
          dueDate = req.dueDate,
          status = status,
          completedOn = if (status == "COMPLETED") req.completedOn ?: java.time.LocalDate.now() else req.completedOn,
        ),
      )
    return WorkforcePlusTrainingComplianceDto.from(saved)
  }

  @Transactional
  fun updateTrainingComplianceStatus(
    id: UUID,
    hospitalId: UUID,
    req: WorkforcePlusTrainingComplianceStatusRequest,
  ): WorkforcePlusTrainingComplianceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in COMPLIANCE_STATUSES) { "WORKFORCEPLUS_COMPLIANCE_STATUS_INVALID" }
    val row =
      trainingComplianceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("WORKFORCEPLUS_COMPLIANCE_NOT_FOUND")
    row.status = status
    if (status == "COMPLETED") {
      row.completedOn = req.completedOn ?: row.completedOn ?: java.time.LocalDate.now()
    } else {
      row.completedOn = req.completedOn
    }
    return WorkforcePlusTrainingComplianceDto.from(trainingComplianceRepository.save(row))
  }

  // --- Roster forecast -----------------------------------------------------
  @Transactional(readOnly = true)
  fun rosterForecast(
    hospitalId: UUID,
    status: String?,
  ): List<WorkforcePlusRosterForecastDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in FORECAST_STATUSES) { "WORKFORCEPLUS_FORECAST_STATUS_INVALID" }
    return rosterForecastRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { WorkforcePlusRosterForecastDto.from(it) }
  }

  @Transactional
  fun createRosterForecast(
    hospitalId: UUID,
    req: WorkforcePlusRosterForecastRequestDto,
  ): WorkforcePlusRosterForecastDto {
    val ward = req.ward?.trim().orEmpty()
    require(ward.isNotEmpty() && ward.length <= 120) { "WORKFORCEPLUS_FORECAST_WARD_INVALID" }
    val date = req.shiftDate ?: throw IllegalArgumentException("WORKFORCEPLUS_FORECAST_DATE_REQUIRED")
    val code = req.shiftCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 40) { "WORKFORCEPLUS_FORECAST_SHIFT_CODE_INVALID" }
    val required = req.requiredStaff ?: throw IllegalArgumentException("WORKFORCEPLUS_FORECAST_REQUIRED_REQUIRED")
    val available = req.availableStaff ?: throw IllegalArgumentException("WORKFORCEPLUS_FORECAST_AVAILABLE_REQUIRED")
    require(required >= 0 && available >= 0) { "WORKFORCEPLUS_FORECAST_STAFF_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: forecastStatus(required, available)
    require(status in FORECAST_STATUSES) { "WORKFORCEPLUS_FORECAST_STATUS_INVALID" }
    val saved =
      rosterForecastRepository.save(
        WorkforcePlusRosterForecast(
          hospitalId = hospitalId,
          ward = ward,
          shiftDate = date,
          shiftCode = code,
          requiredStaff = required,
          availableStaff = available,
          status = status,
        ),
      )
    if (status == "SHORTAGE") publishRosterShortage(saved)
    return WorkforcePlusRosterForecastDto.from(saved)
  }

  @Transactional
  fun updateRosterForecastStatus(
    id: UUID,
    hospitalId: UUID,
    req: WorkforcePlusRosterForecastStatusRequest,
  ): WorkforcePlusRosterForecastDto {
    val forecast =
      rosterForecastRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("WORKFORCEPLUS_FORECAST_NOT_FOUND")
    val wasShortage = forecast.status == "SHORTAGE"
    req.requiredStaff?.let {
      require(it >= 0) { "WORKFORCEPLUS_FORECAST_STAFF_INVALID" }
      forecast.requiredStaff = it
    }
    req.availableStaff?.let {
      require(it >= 0) { "WORKFORCEPLUS_FORECAST_STAFF_INVALID" }
      forecast.availableStaff = it
    }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }
        ?: forecastStatus(forecast.requiredStaff, forecast.availableStaff)
    require(status in FORECAST_STATUSES) { "WORKFORCEPLUS_FORECAST_STATUS_INVALID" }
    forecast.status = status
    val saved = rosterForecastRepository.save(forecast)
    if (status == "SHORTAGE" && !wasShortage) publishRosterShortage(saved)
    return WorkforcePlusRosterForecastDto.from(saved)
  }

  private fun forecastStatus(
    required: Int,
    available: Int,
  ): String =
    when {
      available < required -> "SHORTAGE"
      available > required -> "SURPLUS"
      else -> "BALANCED"
    }

  private fun publishRosterShortage(forecast: WorkforcePlusRosterForecast) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "workforceplus.roster_shortage",
        occurredAt = Instant.now(),
        source = "workforceplus",
        entityType = "roster_forecast",
        entityId = forecast.id,
        hospitalId = forecast.hospitalId,
        payload =
          mapOf(
            "rosterForecastId" to forecast.id,
            "ward" to forecast.ward,
            "shiftDate" to forecast.shiftDate.toString(),
            "shiftCode" to forecast.shiftCode,
            "requiredStaff" to forecast.requiredStaff,
            "availableStaff" to forecast.availableStaff,
            "shortfall" to (forecast.requiredStaff - forecast.availableStaff),
            "status" to forecast.status,
            "location" to "WORKFORCE_PLUS",
          ),
      ),
    )
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val swaps = shiftSwapRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val leaves = leaveRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val overtime = overtimeRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val fatigue = fatigueRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val credentials = credentialAlertRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val matrix = trainingMatrixRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val compliance = trainingComplianceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val forecasts = rosterForecastRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "pendingShiftSwaps" to swaps.count { it.status == "REQUESTED" },
      "pendingLeaveRequests" to leaves.count { it.status == "REQUESTED" },
      "pendingOvertime" to overtime.count { it.status == "PENDING" },
      "highFatigueScores" to fatigue.count { it.status == "HIGH" },
      "openCredentialAlerts" to credentials.count { it.status == "OPEN" },
      "activeTrainingMatrix" to matrix.count { it.status == "ACTIVE" },
      "dueTrainingCompliance" to compliance.count { it.status == "DUE" || it.status == "OVERDUE" },
      "rosterShortages" to forecasts.count { it.status == "SHORTAGE" },
    )
  }
}
