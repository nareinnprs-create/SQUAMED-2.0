package com.squamed.core.hrplus.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.hrplus.api.HrPlusBiometricDto
import com.squamed.core.hrplus.api.HrPlusBiometricRequest
import com.squamed.core.hrplus.api.HrPlusCredentialingDto
import com.squamed.core.hrplus.api.HrPlusCredentialingRequest
import com.squamed.core.hrplus.api.HrPlusCredentialingStatusRequest
import com.squamed.core.hrplus.api.HrPlusDutyHoursDto
import com.squamed.core.hrplus.api.HrPlusDutyHoursRequest
import com.squamed.core.hrplus.api.HrPlusEmployeeHealthDto
import com.squamed.core.hrplus.api.HrPlusEmployeeHealthRequest
import com.squamed.core.hrplus.api.HrPlusEmployeeHealthStatusRequest
import com.squamed.core.hrplus.api.HrPlusPayrollRunDto
import com.squamed.core.hrplus.api.HrPlusPayrollRunRequest
import com.squamed.core.hrplus.api.HrPlusPayrollStatusRequest
import com.squamed.core.hrplus.api.HrPlusRosterDto
import com.squamed.core.hrplus.api.HrPlusRosterRequest
import com.squamed.core.hrplus.api.HrPlusStatusRequest
import com.squamed.core.hrplus.api.HrPlusTrainingDto
import com.squamed.core.hrplus.api.HrPlusTrainingRequest
import com.squamed.core.hrplus.domain.HrPlusBiometricAttendance
import com.squamed.core.hrplus.domain.HrPlusCredentialingRecord
import com.squamed.core.hrplus.domain.HrPlusDutyHoursLog
import com.squamed.core.hrplus.domain.HrPlusDutyRoster
import com.squamed.core.hrplus.domain.HrPlusEmployeeHealthRecord
import com.squamed.core.hrplus.domain.HrPlusPayrollRun
import com.squamed.core.hrplus.domain.HrPlusTrainingRecord
import com.squamed.core.hrplus.repository.HrPlusBiometricAttendanceRepository
import com.squamed.core.hrplus.repository.HrPlusCredentialingRecordRepository
import com.squamed.core.hrplus.repository.HrPlusDutyHoursLogRepository
import com.squamed.core.hrplus.repository.HrPlusDutyRosterRepository
import com.squamed.core.hrplus.repository.HrPlusEmployeeHealthRecordRepository
import com.squamed.core.hrplus.repository.HrPlusPayrollRunRepository
import com.squamed.core.hrplus.repository.HrPlusTrainingRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class HrPlusService(
  private val rosterRepository: HrPlusDutyRosterRepository,
  private val dutyHoursRepository: HrPlusDutyHoursLogRepository,
  private val credentialingRepository: HrPlusCredentialingRecordRepository,
  private val trainingRepository: HrPlusTrainingRecordRepository,
  private val employeeHealthRepository: HrPlusEmployeeHealthRecordRepository,
  private val biometricRepository: HrPlusBiometricAttendanceRepository,
  private val payrollRunRepository: HrPlusPayrollRunRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ROSTER_STATUSES = setOf("PLANNED", "PUBLISHED", "COVERED", "ABSENT")
    val SHIFT_CODES = setOf("MORNING", "EVENING", "NIGHT", "GENERAL")
    val DUTY_HOURS_STATUSES = setOf("RECORDED", "APPROVED", "FLAGGED")
    val CREDENTIALING_STATUSES = setOf("PENDING", "VERIFIED", "SUSPENDED", "EXPIRED")
    val TRAINING_STATUSES = setOf("ENROLLED", "COMPLETED", "FAILED")
    val EMPLOYEE_HEALTH_STATUSES = setOf("OPEN", "CLEARED", "FOLLOW_UP")
    val EMPLOYEE_HEALTH_TYPES = setOf("IMMUNISATION", "NEEDLE_STICK", "FITNESS")
    val BIOMETRIC_STATUSES = setOf("PRESENT", "ABSENT", "HALF_DAY")
    val PAYROLL_STATUSES = setOf("DRAFT", "APPROVED", "PAID")
    private val PERIOD_MONTH_PATTERN = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
    private val MAX_STANDARD_DUTY_HOURS = BigDecimal("12")
  }

  // --- Roster --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun roster(
    hospitalId: UUID,
    status: String?,
    department: String?,
    from: LocalDate?,
    to: LocalDate?,
  ): List<HrPlusRosterDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ROSTER_STATUSES) { "HRPLUS_ROSTER_STATUS_INVALID" }
    val dept = department?.trim()?.ifEmpty { null }
    return rosterRepository
      .findByHospitalIdOrderByShiftDateDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { dept == null || it.department.equals(dept, ignoreCase = true) }
      .filter { from == null || !it.shiftDate.isBefore(from) }
      .filter { to == null || !it.shiftDate.isAfter(to) }
      .map { HrPlusRosterDto.from(it) }
  }

  @Transactional
  fun createRoster(
    hospitalId: UUID,
    req: HrPlusRosterRequest,
  ): HrPlusRosterDto {
    val staffName = req.staffName?.trim().orEmpty()
    require(staffName.isNotEmpty() && staffName.length <= 160) { "HRPLUS_STAFF_NAME_INVALID" }
    val department = req.department?.trim().orEmpty()
    require(department.isNotEmpty() && department.length <= 120) { "HRPLUS_DEPARTMENT_INVALID" }
    val shiftDate = req.shiftDate ?: throw IllegalArgumentException("HRPLUS_SHIFT_DATE_REQUIRED")
    val shiftCode =
      req.shiftCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(shiftCode in SHIFT_CODES) { "HRPLUS_SHIFT_CODE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PLANNED"
    require(status in ROSTER_STATUSES) { "HRPLUS_ROSTER_STATUS_INVALID" }
    val saved =
      rosterRepository.save(
        HrPlusDutyRoster(
          hospitalId = hospitalId,
          staffId = req.staffId,
          staffName = staffName,
          department = department,
          roleCode =
            req.roleCode
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          shiftDate = shiftDate,
          shiftCode = shiftCode,
          status = status,
        ),
      )
    if (status == "PUBLISHED") publishRosterPublished(saved)
    return HrPlusRosterDto.from(saved)
  }

  @Transactional
  fun updateRosterStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPlusStatusRequest,
  ): HrPlusRosterDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ROSTER_STATUSES) { "HRPLUS_ROSTER_STATUS_INVALID" }
    val roster =
      rosterRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPLUS_ROSTER_NOT_FOUND")
    val wasPublished = roster.status == "PUBLISHED"
    roster.status = status
    val saved = rosterRepository.save(roster)
    if (status == "PUBLISHED" && !wasPublished) publishRosterPublished(saved)
    return HrPlusRosterDto.from(saved)
  }

  private fun publishRosterPublished(roster: HrPlusDutyRoster) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "hrplus.roster_published",
        occurredAt = Instant.now(),
        source = "hrplus",
        entityType = "duty_roster",
        entityId = roster.id,
        hospitalId = roster.hospitalId,
        payload =
          mapOf(
            "rosterId" to roster.id,
            "staffId" to roster.staffId,
            "staffName" to roster.staffName,
            "department" to roster.department,
            "shiftDate" to roster.shiftDate.toString(),
            "shiftCode" to roster.shiftCode,
            "status" to roster.status,
          ),
      ),
    )
  }

  // --- Duty hours ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun dutyHours(
    hospitalId: UUID,
    status: String?,
    staffId: UUID?,
    from: LocalDate?,
    to: LocalDate?,
  ): List<HrPlusDutyHoursDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DUTY_HOURS_STATUSES) { "HRPLUS_DUTY_HOURS_STATUS_INVALID" }
    return dutyHoursRepository
      .findByHospitalIdOrderByWorkDateDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { staffId == null || it.staffId == staffId }
      .filter { from == null || !it.workDate.isBefore(from) }
      .filter { to == null || !it.workDate.isAfter(to) }
      .map { HrPlusDutyHoursDto.from(it) }
  }

  @Transactional
  fun createDutyHours(
    hospitalId: UUID,
    req: HrPlusDutyHoursRequest,
  ): HrPlusDutyHoursDto {
    val staffName = req.staffName?.trim().orEmpty()
    require(staffName.isNotEmpty() && staffName.length <= 160) { "HRPLUS_STAFF_NAME_INVALID" }
    val workDate = req.workDate ?: throw IllegalArgumentException("HRPLUS_WORK_DATE_REQUIRED")
    val hoursWorked = req.hoursWorked ?: throw IllegalArgumentException("HRPLUS_HOURS_REQUIRED")
    require(hoursWorked >= BigDecimal.ZERO) { "HRPLUS_HOURS_INVALID" }
    val overtime = req.overtimeHours ?: BigDecimal.ZERO
    require(overtime >= BigDecimal.ZERO) { "HRPLUS_OVERTIME_INVALID" }
    val exceedsLimit = hoursWorked > MAX_STANDARD_DUTY_HOURS
    val status =
      if (exceedsLimit) {
        "FLAGGED"
      } else {
        val requested =
          req.status
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "RECORDED"
        require(requested in DUTY_HOURS_STATUSES) { "HRPLUS_DUTY_HOURS_STATUS_INVALID" }
        requested
      }
    val saved =
      dutyHoursRepository.save(
        HrPlusDutyHoursLog(
          hospitalId = hospitalId,
          staffId = req.staffId,
          staffName = staffName,
          workDate = workDate,
          hoursWorked = hoursWorked,
          overtimeHours = overtime,
          nightShift = req.nightShift ?: false,
          status = status,
        ),
      )
    if (exceedsLimit) publishDutyHoursFlagged(saved)
    return HrPlusDutyHoursDto.from(saved)
  }

  @Transactional
  fun updateDutyHoursStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPlusStatusRequest,
  ): HrPlusDutyHoursDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DUTY_HOURS_STATUSES) { "HRPLUS_DUTY_HOURS_STATUS_INVALID" }
    val log =
      dutyHoursRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPLUS_DUTY_HOURS_NOT_FOUND")
    val wasFlagged = log.status == "FLAGGED"
    log.status = status
    val saved = dutyHoursRepository.save(log)
    if (status == "FLAGGED" && !wasFlagged) publishDutyHoursFlagged(saved)
    return HrPlusDutyHoursDto.from(saved)
  }

  private fun publishDutyHoursFlagged(log: HrPlusDutyHoursLog) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "hrplus.duty_hours_flagged",
        occurredAt = Instant.now(),
        source = "hrplus",
        entityType = "duty_hours_log",
        entityId = log.id,
        hospitalId = log.hospitalId,
        payload =
          mapOf(
            "dutyHoursLogId" to log.id,
            "staffId" to log.staffId,
            "staffName" to log.staffName,
            "workDate" to log.workDate.toString(),
            "hoursWorked" to log.hoursWorked,
            "overtimeHours" to log.overtimeHours,
            "nightShift" to log.nightShift,
            "status" to log.status,
          ),
      ),
    )
  }

  // --- Credentialing -------------------------------------------------------
  @Transactional(readOnly = true)
  fun credentialing(
    hospitalId: UUID,
    status: String?,
    staffId: UUID?,
  ): List<HrPlusCredentialingDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CREDENTIALING_STATUSES) { "HRPLUS_CREDENTIALING_STATUS_INVALID" }
    return credentialingRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { staffId == null || it.staffId == staffId }
      .map { HrPlusCredentialingDto.from(it) }
  }

  @Transactional
  fun createCredentialing(
    hospitalId: UUID,
    req: HrPlusCredentialingRequest,
  ): HrPlusCredentialingDto {
    val staffName = req.staffName?.trim().orEmpty()
    require(staffName.isNotEmpty() && staffName.length <= 160) { "HRPLUS_STAFF_NAME_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in CREDENTIALING_STATUSES) { "HRPLUS_CREDENTIALING_STATUS_INVALID" }
    val saved =
      credentialingRepository.save(
        HrPlusCredentialingRecord(
          hospitalId = hospitalId,
          staffId = req.staffId,
          staffName = staffName,
          councilRegNo =
            req.councilRegNo
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          qualification =
            req.qualification
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          specialty =
            req.specialty
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          privileges = req.privileges?.trim()?.ifEmpty { null },
          validUntil = req.validUntil,
          status = status,
          verifiedAt = if (status == "VERIFIED") Instant.now() else null,
        ),
      )
    if (status == "VERIFIED") publishCredentialVerified(saved)
    return HrPlusCredentialingDto.from(saved)
  }

  @Transactional
  fun updateCredentialingStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPlusCredentialingStatusRequest,
  ): HrPlusCredentialingDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CREDENTIALING_STATUSES) { "HRPLUS_CREDENTIALING_STATUS_INVALID" }
    val record =
      credentialingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPLUS_CREDENTIALING_NOT_FOUND")
    val wasVerified = record.status == "VERIFIED"
    record.status = status
    if (status == "VERIFIED") {
      req.verifiedBy?.let { record.verifiedBy = it }
      record.verifiedAt = record.verifiedAt ?: Instant.now()
    } else {
      record.verifiedAt = null
    }
    val saved = credentialingRepository.save(record)
    if (status == "VERIFIED" && !wasVerified) publishCredentialVerified(saved)
    return HrPlusCredentialingDto.from(saved)
  }

  private fun publishCredentialVerified(record: HrPlusCredentialingRecord) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "hrplus.credential_verified",
        occurredAt = Instant.now(),
        source = "hrplus",
        entityType = "credentialing_record",
        entityId = record.id,
        hospitalId = record.hospitalId,
        payload =
          mapOf(
            "credentialingRecordId" to record.id,
            "staffId" to record.staffId,
            "staffName" to record.staffName,
            "councilRegNo" to record.councilRegNo,
            "specialty" to record.specialty,
            "validUntil" to record.validUntil?.toString(),
            "verifiedBy" to record.verifiedBy,
            "status" to record.status,
          ),
      ),
    )
  }

  // --- Training ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun training(
    hospitalId: UUID,
    status: String?,
    category: String?,
  ): List<HrPlusTrainingDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TRAINING_STATUSES) { "HRPLUS_TRAINING_STATUS_INVALID" }
    val cat = category?.trim()?.ifEmpty { null }
    return trainingRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { cat == null || it.category.equals(cat, ignoreCase = true) }
      .map { HrPlusTrainingDto.from(it) }
  }

  @Transactional
  fun createTraining(
    hospitalId: UUID,
    req: HrPlusTrainingRequest,
  ): HrPlusTrainingDto {
    val staffName = req.staffName?.trim().orEmpty()
    require(staffName.isNotEmpty() && staffName.length <= 160) { "HRPLUS_STAFF_NAME_INVALID" }
    val courseName = req.courseName?.trim().orEmpty()
    require(courseName.isNotEmpty() && courseName.length <= 200) { "HRPLUS_COURSE_NAME_INVALID" }
    req.scorePct?.let { require(it in 0..100) { "HRPLUS_SCORE_INVALID" } }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ENROLLED"
    require(status in TRAINING_STATUSES) { "HRPLUS_TRAINING_STATUS_INVALID" }
    val saved =
      trainingRepository.save(
        HrPlusTrainingRecord(
          hospitalId = hospitalId,
          staffId = req.staffId,
          staffName = staffName,
          courseName = courseName,
          category =
            req.category
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          completedOn = req.completedOn,
          scorePct = req.scorePct,
          status = status,
        ),
      )
    return HrPlusTrainingDto.from(saved)
  }

  @Transactional
  fun updateTrainingStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPlusStatusRequest,
  ): HrPlusTrainingDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TRAINING_STATUSES) { "HRPLUS_TRAINING_STATUS_INVALID" }
    val record =
      trainingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPLUS_TRAINING_NOT_FOUND")
    record.status = status
    if (status == "COMPLETED" && record.completedOn == null) record.completedOn = LocalDate.now()
    return HrPlusTrainingDto.from(trainingRepository.save(record))
  }

  // --- Employee health -----------------------------------------------------
  @Transactional(readOnly = true)
  fun employeeHealth(
    hospitalId: UUID,
    status: String?,
    recordType: String?,
  ): List<HrPlusEmployeeHealthDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in EMPLOYEE_HEALTH_STATUSES) { "HRPLUS_EMPLOYEE_HEALTH_STATUS_INVALID" }
    val type = recordType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in EMPLOYEE_HEALTH_TYPES) { "HRPLUS_EMPLOYEE_HEALTH_TYPE_INVALID" }
    return employeeHealthRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.recordType == type }
      .map { HrPlusEmployeeHealthDto.from(it) }
  }

  @Transactional
  fun createEmployeeHealth(
    hospitalId: UUID,
    req: HrPlusEmployeeHealthRequest,
  ): HrPlusEmployeeHealthDto {
    val staffName = req.staffName?.trim().orEmpty()
    require(staffName.isNotEmpty() && staffName.length <= 160) { "HRPLUS_STAFF_NAME_INVALID" }
    val recordType =
      req.recordType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(recordType in EMPLOYEE_HEALTH_TYPES) { "HRPLUS_EMPLOYEE_HEALTH_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "OPEN"
    require(status in EMPLOYEE_HEALTH_STATUSES) { "HRPLUS_EMPLOYEE_HEALTH_STATUS_INVALID" }
    val saved =
      employeeHealthRepository.save(
        HrPlusEmployeeHealthRecord(
          hospitalId = hospitalId,
          staffId = req.staffId,
          staffName = staffName,
          recordType = recordType,
          details = req.details?.trim()?.ifEmpty { null },
          dueDate = req.dueDate,
          status = status,
          clearedAt = if (status == "CLEARED") Instant.now() else null,
        ),
      )
    return HrPlusEmployeeHealthDto.from(saved)
  }

  @Transactional
  fun updateEmployeeHealthStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPlusEmployeeHealthStatusRequest,
  ): HrPlusEmployeeHealthDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in EMPLOYEE_HEALTH_STATUSES) { "HRPLUS_EMPLOYEE_HEALTH_STATUS_INVALID" }
    val record =
      employeeHealthRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPLUS_EMPLOYEE_HEALTH_NOT_FOUND")
    record.status = status
    if (status == "CLEARED") {
      req.clearedBy?.let { record.clearedBy = it }
      record.clearedAt = record.clearedAt ?: Instant.now()
    } else {
      record.clearedAt = null
    }
    return HrPlusEmployeeHealthDto.from(employeeHealthRepository.save(record))
  }

  // --- Biometric attendance ------------------------------------------------
  @Transactional(readOnly = true)
  fun biometric(
    hospitalId: UUID,
    status: String?,
    staffId: UUID?,
  ): List<HrPlusBiometricDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BIOMETRIC_STATUSES) { "HRPLUS_BIOMETRIC_STATUS_INVALID" }
    return biometricRepository
      .findByHospitalIdOrderByPunchInDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { staffId == null || it.staffId == staffId }
      .map { HrPlusBiometricDto.from(it) }
  }

  @Transactional
  fun createBiometric(
    hospitalId: UUID,
    req: HrPlusBiometricRequest,
  ): HrPlusBiometricDto {
    val staffName = req.staffName?.trim().orEmpty()
    require(staffName.isNotEmpty() && staffName.length <= 160) { "HRPLUS_STAFF_NAME_INVALID" }
    val punchIn = req.punchIn ?: throw IllegalArgumentException("HRPLUS_PUNCH_IN_REQUIRED")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PRESENT"
    require(status in BIOMETRIC_STATUSES) { "HRPLUS_BIOMETRIC_STATUS_INVALID" }
    val saved =
      biometricRepository.save(
        HrPlusBiometricAttendance(
          hospitalId = hospitalId,
          staffId = req.staffId,
          staffName = staffName,
          punchIn = punchIn,
          punchOut = req.punchOut,
          deviceCode =
            req.deviceCode
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return HrPlusBiometricDto.from(saved)
  }

  @Transactional
  fun updateBiometricStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPlusStatusRequest,
  ): HrPlusBiometricDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BIOMETRIC_STATUSES) { "HRPLUS_BIOMETRIC_STATUS_INVALID" }
    val record =
      biometricRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPLUS_BIOMETRIC_NOT_FOUND")
    record.status = status
    return HrPlusBiometricDto.from(biometricRepository.save(record))
  }

  // --- Payroll runs --------------------------------------------------------
  @Transactional(readOnly = true)
  fun payrollRuns(
    hospitalId: UUID,
    status: String?,
    periodMonth: String?,
  ): List<HrPlusPayrollRunDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PAYROLL_STATUSES) { "HRPLUS_PAYROLL_STATUS_INVALID" }
    val period = periodMonth?.trim()?.ifEmpty { null }
    return payrollRunRepository
      .findByHospitalIdOrderByPeriodMonthDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { period == null || it.periodMonth == period }
      .map { HrPlusPayrollRunDto.from(it) }
  }

  @Transactional
  fun createPayrollRun(
    hospitalId: UUID,
    req: HrPlusPayrollRunRequest,
  ): HrPlusPayrollRunDto {
    val periodMonth = req.periodMonth?.trim().orEmpty()
    require(PERIOD_MONTH_PATTERN.matches(periodMonth)) { "HRPLUS_PERIOD_MONTH_INVALID" }
    val gross = req.totalGrossInr ?: throw IllegalArgumentException("HRPLUS_GROSS_REQUIRED")
    require(gross >= BigDecimal.ZERO) { "HRPLUS_AMOUNT_INVALID" }
    val pf = req.totalPfInr ?: BigDecimal.ZERO
    val esi = req.totalEsiInr ?: BigDecimal.ZERO
    val pt = req.totalPtInr ?: BigDecimal.ZERO
    val tds = req.totalTdsInr ?: BigDecimal.ZERO
    require(listOf(pf, esi, pt, tds).all { it >= BigDecimal.ZERO }) { "HRPLUS_AMOUNT_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DRAFT"
    require(status == "DRAFT") { "HRPLUS_PAYROLL_INITIAL_STATUS_INVALID" }
    val saved =
      payrollRunRepository.save(
        HrPlusPayrollRun(
          hospitalId = hospitalId,
          periodMonth = periodMonth,
          totalGrossInr = gross,
          totalPfInr = pf,
          totalEsiInr = esi,
          totalPtInr = pt,
          totalTdsInr = tds,
          status = status,
        ),
      )
    return HrPlusPayrollRunDto.from(saved)
  }

  @Transactional
  fun updatePayrollStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPlusPayrollStatusRequest,
  ): HrPlusPayrollRunDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PAYROLL_STATUSES) { "HRPLUS_PAYROLL_STATUS_INVALID" }
    val run =
      payrollRunRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPLUS_PAYROLL_NOT_FOUND")
    val wasApproved = run.status == "APPROVED"
    if (status == "APPROVED") {
      val approver = req.approvedBy ?: run.approvedBy
      require(approver != null) { "HRPLUS_PAYROLL_APPROVER_REQUIRED" }
      run.approvedBy = approver
      run.approvedAt = run.approvedAt ?: Instant.now()
    }
    if (status == "PAID") {
      require(run.approvedBy != null) { "HRPLUS_PAYROLL_NOT_APPROVED" }
    }
    run.status = status
    val saved = payrollRunRepository.save(run)
    if (status == "APPROVED" && !wasApproved) publishPayrollApproved(saved)
    return HrPlusPayrollRunDto.from(saved)
  }

  private fun publishPayrollApproved(run: HrPlusPayrollRun) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "hrplus.payroll_approved",
        occurredAt = Instant.now(),
        source = "hrplus",
        entityType = "payroll_run",
        entityId = run.id,
        hospitalId = run.hospitalId,
        payload =
          mapOf(
            "payrollRunId" to run.id,
            "periodMonth" to run.periodMonth,
            "totalGrossInr" to run.totalGrossInr,
            "totalPfInr" to run.totalPfInr,
            "totalEsiInr" to run.totalEsiInr,
            "totalPtInr" to run.totalPtInr,
            "totalTdsInr" to run.totalTdsInr,
            "approvedBy" to run.approvedBy,
            "status" to run.status,
          ),
      ),
    )
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val roster = rosterRepository.findByHospitalIdOrderByShiftDateDesc(hospitalId)
    val dutyHours = dutyHoursRepository.findByHospitalIdOrderByWorkDateDesc(hospitalId)
    val credentials = credentialingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val training = trainingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val health = employeeHealthRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val biometric = biometricRepository.findByHospitalIdOrderByPunchInDesc(hospitalId)
    val payroll = payrollRunRepository.findByHospitalIdOrderByPeriodMonthDesc(hospitalId)
    return mapOf(
      "publishedShifts" to roster.count { it.status == "PUBLISHED" || it.status == "COVERED" },
      "plannedShifts" to roster.count { it.status == "PLANNED" },
      "flaggedDutyHours" to dutyHours.count { it.status == "FLAGGED" },
      "pendingCredentialing" to credentials.count { it.status == "PENDING" },
      "verifiedCredentials" to credentials.count { it.status == "VERIFIED" },
      "enrolledTrainings" to training.count { it.status == "ENROLLED" },
      "completedTrainings" to training.count { it.status == "COMPLETED" },
      "openHealthRecords" to health.count { it.status == "OPEN" || it.status == "FOLLOW_UP" },
      "clearedHealthRecords" to health.count { it.status == "CLEARED" },
      "presentAttendance" to biometric.count { it.status == "PRESENT" },
      "draftPayrollRuns" to payroll.count { it.status == "DRAFT" },
      "approvedPayrollRuns" to payroll.count { it.status == "APPROVED" || it.status == "PAID" },
    )
  }
}
