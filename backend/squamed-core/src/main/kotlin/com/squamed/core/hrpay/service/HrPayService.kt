package com.squamed.core.hrpay.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.hrpay.api.HrPayAttendanceDto
import com.squamed.core.hrpay.api.HrPayAttendanceRequest
import com.squamed.core.hrpay.api.HrPayAttendanceStatusRequest
import com.squamed.core.hrpay.api.HrPayBiometricDeviceDto
import com.squamed.core.hrpay.api.HrPayBiometricDeviceRequest
import com.squamed.core.hrpay.api.HrPayBiometricDeviceStatusRequest
import com.squamed.core.hrpay.api.HrPayCandidateApplicationDto
import com.squamed.core.hrpay.api.HrPayCandidateApplicationRequest
import com.squamed.core.hrpay.api.HrPayCandidateApplicationStatusRequest
import com.squamed.core.hrpay.api.HrPayCompetencyTrainingDto
import com.squamed.core.hrpay.api.HrPayCompetencyTrainingRequest
import com.squamed.core.hrpay.api.HrPayCompetencyTrainingStatusRequest
import com.squamed.core.hrpay.api.HrPayCredentialDto
import com.squamed.core.hrpay.api.HrPayCredentialRequest
import com.squamed.core.hrpay.api.HrPayCredentialStatusRequest
import com.squamed.core.hrpay.api.HrPayPayrollRunDto
import com.squamed.core.hrpay.api.HrPayPayrollRunRequest
import com.squamed.core.hrpay.api.HrPayPayrollRunStatusRequest
import com.squamed.core.hrpay.api.HrPayPayslipDto
import com.squamed.core.hrpay.api.HrPayPayslipRequest
import com.squamed.core.hrpay.api.HrPayPayslipStatusRequest
import com.squamed.core.hrpay.api.HrPayRecruitmentOpeningDto
import com.squamed.core.hrpay.api.HrPayRecruitmentOpeningRequest
import com.squamed.core.hrpay.api.HrPayRecruitmentOpeningStatusRequest
import com.squamed.core.hrpay.api.HrPayVisitingConsultantDto
import com.squamed.core.hrpay.api.HrPayVisitingConsultantRequest
import com.squamed.core.hrpay.api.HrPayVisitingConsultantStatusRequest
import com.squamed.core.hrpay.domain.HrPayAttendanceRecord
import com.squamed.core.hrpay.domain.HrPayBiometricDevice
import com.squamed.core.hrpay.domain.HrPayCandidateApplication
import com.squamed.core.hrpay.domain.HrPayCompetencyTraining
import com.squamed.core.hrpay.domain.HrPayCredentialPrivilege
import com.squamed.core.hrpay.domain.HrPayPayrollRun
import com.squamed.core.hrpay.domain.HrPayPayslipLine
import com.squamed.core.hrpay.domain.HrPayRecruitmentOpening
import com.squamed.core.hrpay.domain.HrPayVisitingConsultant
import com.squamed.core.hrpay.repository.HrPayAttendanceRecordRepository
import com.squamed.core.hrpay.repository.HrPayBiometricDeviceRepository
import com.squamed.core.hrpay.repository.HrPayCandidateApplicationRepository
import com.squamed.core.hrpay.repository.HrPayCompetencyTrainingRepository
import com.squamed.core.hrpay.repository.HrPayCredentialPrivilegeRepository
import com.squamed.core.hrpay.repository.HrPayPayrollRunRepository
import com.squamed.core.hrpay.repository.HrPayPayslipLineRepository
import com.squamed.core.hrpay.repository.HrPayRecruitmentOpeningRepository
import com.squamed.core.hrpay.repository.HrPayVisitingConsultantRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class HrPayService(
  private val payrollRunRepository: HrPayPayrollRunRepository,
  private val payslipRepository: HrPayPayslipLineRepository,
  private val biometricDeviceRepository: HrPayBiometricDeviceRepository,
  private val attendanceRepository: HrPayAttendanceRecordRepository,
  private val credentialRepository: HrPayCredentialPrivilegeRepository,
  private val consultantRepository: HrPayVisitingConsultantRepository,
  private val openingRepository: HrPayRecruitmentOpeningRepository,
  private val applicationRepository: HrPayCandidateApplicationRepository,
  private val trainingRepository: HrPayCompetencyTrainingRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val PAYROLL_STATUSES = setOf("DRAFT", "APPROVED", "PAID")
    val PAYSLIP_STATUSES = setOf("COMPUTED", "APPROVED", "PAID")
    val BIOMETRIC_STATUSES = setOf("ACTIVE", "SYNCED", "OFFLINE")
    val ATTENDANCE_STATUSES = setOf("PRESENT", "ABSENT", "HALF_DAY")
    val CREDENTIAL_STATUSES = setOf("PENDING", "VERIFIED", "SUSPENDED", "EXPIRED")
    val CONSULTANT_STATUSES = setOf("ACTIVE", "INACTIVE")
    val OPENING_STATUSES = setOf("OPEN", "CLOSED")
    val APPLICATION_STAGES = setOf("APPLIED", "SCREENED", "INTERVIEWED", "OFFERED", "HIRED", "REJECTED")
    val TRAINING_STATUSES = setOf("ASSIGNED", "COMPLETED", "OVERDUE")
    private val OVERTIME_HOURS = BigDecimal("12")
    private val ZERO = BigDecimal.ZERO
  }

  // --- Payroll runs --------------------------------------------------------
  @Transactional(readOnly = true)
  fun payrollRuns(
    hospitalId: UUID,
    status: String?,
    periodMonth: String?,
  ): List<HrPayPayrollRunDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PAYROLL_STATUSES) { "HRPAY_PAYROLL_RUN_STATUS_INVALID" }
    val pm = periodMonth?.trim()?.ifEmpty { null }
    return payrollRunRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { pm == null || it.periodMonth == pm }
      .map { HrPayPayrollRunDto.from(it) }
  }

  @Transactional
  fun createPayrollRun(
    hospitalId: UUID,
    req: HrPayPayrollRunRequest,
  ): HrPayPayrollRunDto {
    val period = req.periodMonth?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 20) { "HRPAY_PERIOD_INVALID" }
    val gross = req.totalGrossInr ?: throw IllegalArgumentException("HRPAY_AMOUNT_REQUIRED")
    require(gross >= ZERO) { "HRPAY_AMOUNT_INVALID" }
    val saved =
      payrollRunRepository.save(
        HrPayPayrollRun(
          hospitalId = hospitalId,
          periodMonth = period,
          totalGrossInr = gross,
          totalPfInr = nonNegative(req.totalPfInr ?: ZERO),
          totalEsiInr = nonNegative(req.totalEsiInr ?: ZERO),
          totalPtInr = nonNegative(req.totalPtInr ?: ZERO),
          totalTdsInr = nonNegative(req.totalTdsInr ?: ZERO),
          totalGratuityInr = nonNegative(req.totalGratuityInr ?: ZERO),
          totalBonusInr = nonNegative(req.totalBonusInr ?: ZERO),
          status = "DRAFT",
        ),
      )
    return HrPayPayrollRunDto.from(saved)
  }

  @Transactional
  fun updatePayrollRunStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPayPayrollRunStatusRequest,
  ): HrPayPayrollRunDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PAYROLL_STATUSES) { "HRPAY_PAYROLL_RUN_STATUS_INVALID" }
    val run =
      payrollRunRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPAY_PAYROLL_RUN_NOT_FOUND")
    val previous = run.status
    val now = Instant.now()
    if (status == "APPROVED") {
      val approver = req.approvedBy ?: run.approvedBy ?: throw IllegalArgumentException("HRPAY_APPROVER_REQUIRED")
      run.approvedBy = approver
      run.approvedAt = run.approvedAt ?: now
    }
    if (status == "PAID") {
      run.paidAt = req.paidAt ?: run.paidAt ?: now
    }
    run.status = status
    val saved = payrollRunRepository.save(run)
    if (status == "PAID" && previous != "PAID") {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "hrpay.payroll_paid",
          occurredAt = now,
          source = "hrpay",
          entityType = "payroll_run",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "payrollRunId" to saved.id,
              "periodMonth" to saved.periodMonth,
              "totalGrossInr" to saved.totalGrossInr,
              "totalNetInr" to payrollNetTotal(saved),
              "approvedBy" to saved.approvedBy,
              "paidAt" to saved.paidAt,
              "status" to saved.status,
              "location" to "HR_PAYROLL",
            ),
        ),
      )
    }
    return HrPayPayrollRunDto.from(saved)
  }

  // --- Payslips ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun payslips(
    hospitalId: UUID,
    status: String?,
    payrollRunId: UUID?,
  ): List<HrPayPayslipDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PAYSLIP_STATUSES) { "HRPAY_PAYSLIP_STATUS_INVALID" }
    return payslipRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { payrollRunId == null || it.payrollRunId == payrollRunId }
      .map { HrPayPayslipDto.from(it) }
  }

  @Transactional
  fun createPayslip(
    hospitalId: UUID,
    req: HrPayPayslipRequest,
  ): HrPayPayslipDto {
    val staffName = req.staffName?.trim().orEmpty()
    require(staffName.isNotEmpty() && staffName.length <= 160) { "HRPAY_STAFF_NAME_INVALID" }
    val gross = req.grossInr ?: throw IllegalArgumentException("HRPAY_AMOUNT_REQUIRED")
    require(gross >= ZERO) { "HRPAY_AMOUNT_INVALID" }
    val pf = nonNegative(req.pfInr ?: ZERO)
    val esi = nonNegative(req.esiInr ?: ZERO)
    val pt = nonNegative(req.ptInr ?: ZERO)
    val tds = nonNegative(req.tdsInr ?: ZERO)
    val net = nonNegative(req.netInr ?: (gross - pf - esi - pt - tds))
    req.payrollRunId?.let {
      payrollRunRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("HRPAY_PAYROLL_RUN_NOT_FOUND")
    }
    val saved =
      payslipRepository.save(
        HrPayPayslipLine(
          hospitalId = hospitalId,
          payrollRunId = req.payrollRunId,
          staffName = staffName,
          grossInr = gross,
          pfInr = pf,
          esiInr = esi,
          ptInr = pt,
          tdsInr = tds,
          netInr = net,
          status = "COMPUTED",
        ),
      )
    return HrPayPayslipDto.from(saved)
  }

  @Transactional
  fun updatePayslipStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPayPayslipStatusRequest,
  ): HrPayPayslipDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PAYSLIP_STATUSES) { "HRPAY_PAYSLIP_STATUS_INVALID" }
    val payslip =
      payslipRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPAY_PAYSLIP_NOT_FOUND")
    payslip.status = status
    return HrPayPayslipDto.from(payslipRepository.save(payslip))
  }

  // --- Biometric devices ---------------------------------------------------
  @Transactional(readOnly = true)
  fun biometricDevices(
    hospitalId: UUID,
    status: String?,
  ): List<HrPayBiometricDeviceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BIOMETRIC_STATUSES) { "HRPAY_BIOMETRIC_STATUS_INVALID" }
    return biometricDeviceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { HrPayBiometricDeviceDto.from(it) }
  }

  @Transactional
  fun createBiometricDevice(
    hospitalId: UUID,
    req: HrPayBiometricDeviceRequest,
  ): HrPayBiometricDeviceDto {
    val code = req.deviceCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "HRPAY_DEVICE_CODE_INVALID" }
    val location = req.location?.trim().orEmpty()
    require(location.isNotEmpty() && location.length <= 160) { "HRPAY_DEVICE_LOCATION_INVALID" }
    val saved =
      biometricDeviceRepository.save(
        HrPayBiometricDevice(
          hospitalId = hospitalId,
          deviceCode = code,
          location = location,
          lastSyncAt = req.lastSyncAt,
          status = "ACTIVE",
        ),
      )
    return HrPayBiometricDeviceDto.from(saved)
  }

  @Transactional
  fun updateBiometricDeviceStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPayBiometricDeviceStatusRequest,
  ): HrPayBiometricDeviceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BIOMETRIC_STATUSES) { "HRPAY_BIOMETRIC_STATUS_INVALID" }
    val device =
      biometricDeviceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPAY_BIOMETRIC_NOT_FOUND")
    device.status = status
    if (status == "SYNCED") device.lastSyncAt = req.lastSyncAt ?: Instant.now()
    req.lastSyncAt?.let { device.lastSyncAt = it }
    return HrPayBiometricDeviceDto.from(biometricDeviceRepository.save(device))
  }

  // --- Attendance ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun attendance(
    hospitalId: UUID,
    status: String?,
    staffName: String?,
  ): List<HrPayAttendanceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ATTENDANCE_STATUSES) { "HRPAY_ATTENDANCE_STATUS_INVALID" }
    val staff = staffName?.trim()?.ifEmpty { null }
    return attendanceRepository
      .findByHospitalIdOrderByWorkDateDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { staff == null || it.staffName.equals(staff, ignoreCase = true) }
      .map { HrPayAttendanceDto.from(it) }
  }

  @Transactional
  fun createAttendance(
    hospitalId: UUID,
    req: HrPayAttendanceRequest,
  ): HrPayAttendanceDto {
    val staffName = req.staffName?.trim().orEmpty()
    require(staffName.isNotEmpty() && staffName.length <= 160) { "HRPAY_STAFF_NAME_INVALID" }
    val workDate = req.workDate ?: throw IllegalArgumentException("HRPAY_WORK_DATE_REQUIRED")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PRESENT"
    require(status in ATTENDANCE_STATUSES) { "HRPAY_ATTENDANCE_STATUS_INVALID" }
    val hours = req.hoursWorked ?: computeHours(req.punchIn, req.punchOut)
    if (hours != null) require(hours >= ZERO) { "HRPAY_HOURS_INVALID" }
    val saved =
      attendanceRepository.save(
        HrPayAttendanceRecord(
          hospitalId = hospitalId,
          staffName = staffName,
          workDate = workDate,
          punchIn = req.punchIn,
          punchOut = req.punchOut,
          hoursWorked = hours,
          status = status,
        ),
      )
    if (hours != null && hours > OVERTIME_HOURS) publishOvertime(saved)
    return HrPayAttendanceDto.from(saved)
  }

  @Transactional
  fun updateAttendanceStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPayAttendanceStatusRequest,
  ): HrPayAttendanceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ATTENDANCE_STATUSES) { "HRPAY_ATTENDANCE_STATUS_INVALID" }
    val record =
      attendanceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPAY_ATTENDANCE_NOT_FOUND")
    record.status = status
    req.punchOut?.let { record.punchOut = it }
    req.hoursWorked?.let {
      require(it >= ZERO) { "HRPAY_HOURS_INVALID" }
      record.hoursWorked = it
    }
    val saved = attendanceRepository.save(record)
    if (req.hoursWorked != null && req.hoursWorked > OVERTIME_HOURS) publishOvertime(saved)
    return HrPayAttendanceDto.from(saved)
  }

  private fun publishOvertime(record: HrPayAttendanceRecord) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "hrpay.overtime_flagged",
        occurredAt = Instant.now(),
        source = "hrpay",
        entityType = "attendance_record",
        entityId = record.id,
        hospitalId = record.hospitalId,
        payload =
          mapOf(
            "attendanceId" to record.id,
            "staffName" to record.staffName,
            "workDate" to record.workDate.toString(),
            "hoursWorked" to record.hoursWorked,
            "status" to record.status,
            "location" to "HR_PAYROLL",
          ),
      ),
    )
  }

  private fun computeHours(
    punchIn: Instant?,
    punchOut: Instant?,
  ): BigDecimal? {
    if (punchIn == null || punchOut == null || !punchOut.isAfter(punchIn)) return null
    return BigDecimal
      .valueOf(Duration.between(punchIn, punchOut).seconds)
      .divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP)
  }

  // --- Credential privileges -----------------------------------------------
  @Transactional(readOnly = true)
  fun credentials(
    hospitalId: UUID,
    status: String?,
  ): List<HrPayCredentialDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CREDENTIAL_STATUSES) { "HRPAY_CREDENTIAL_STATUS_INVALID" }
    return credentialRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { HrPayCredentialDto.from(it) }
  }

  @Transactional
  fun createCredential(
    hospitalId: UUID,
    req: HrPayCredentialRequest,
  ): HrPayCredentialDto {
    val staffName = req.staffName?.trim().orEmpty()
    require(staffName.isNotEmpty() && staffName.length <= 160) { "HRPAY_STAFF_NAME_INVALID" }
    val saved =
      credentialRepository.save(
        HrPayCredentialPrivilege(
          hospitalId = hospitalId,
          staffName = staffName,
          councilRegNo =
            req.councilRegNo
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          specialty =
            req.specialty
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          privileges = req.privileges?.trim()?.ifEmpty { null },
          validUntil = req.validUntil,
          status = "PENDING",
        ),
      )
    return HrPayCredentialDto.from(saved)
  }

  @Transactional
  fun updateCredentialStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPayCredentialStatusRequest,
  ): HrPayCredentialDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CREDENTIAL_STATUSES) { "HRPAY_CREDENTIAL_STATUS_INVALID" }
    val credential =
      credentialRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPAY_CREDENTIAL_NOT_FOUND")
    val previous = credential.status
    val now = Instant.now()
    credential.status = status
    req.validUntil?.let { credential.validUntil = it }
    if (status == "VERIFIED") {
      credential.verifiedBy = req.verifiedBy ?: credential.verifiedBy
      credential.verifiedAt = credential.verifiedAt ?: now
    }
    val saved = credentialRepository.save(credential)
    if (status == "VERIFIED" && previous != "VERIFIED") {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "hrpay.credential_verified",
          occurredAt = now,
          source = "hrpay",
          entityType = "credential_privilege",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "credentialId" to saved.id,
              "staffName" to saved.staffName,
              "councilRegNo" to saved.councilRegNo,
              "specialty" to saved.specialty,
              "verifiedBy" to saved.verifiedBy,
              "verifiedAt" to saved.verifiedAt,
              "validUntil" to saved.validUntil?.toString(),
              "status" to saved.status,
              "location" to "HR_PAYROLL",
            ),
        ),
      )
    }
    return HrPayCredentialDto.from(saved)
  }

  // --- Visiting consultants ------------------------------------------------
  @Transactional(readOnly = true)
  fun visitingConsultants(
    hospitalId: UUID,
    status: String?,
  ): List<HrPayVisitingConsultantDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CONSULTANT_STATUSES) { "HRPAY_CONSULTANT_STATUS_INVALID" }
    return consultantRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { HrPayVisitingConsultantDto.from(it) }
  }

  @Transactional
  fun createVisitingConsultant(
    hospitalId: UUID,
    req: HrPayVisitingConsultantRequest,
  ): HrPayVisitingConsultantDto {
    val name = req.consultantName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "HRPAY_CONSULTANT_NAME_INVALID" }
    val saved =
      consultantRepository.save(
        HrPayVisitingConsultant(
          hospitalId = hospitalId,
          consultantName = name,
          specialty =
            req.specialty
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          payoutModel =
            req.payoutModel
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          status = "ACTIVE",
        ),
      )
    return HrPayVisitingConsultantDto.from(saved)
  }

  @Transactional
  fun updateVisitingConsultantStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPayVisitingConsultantStatusRequest,
  ): HrPayVisitingConsultantDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CONSULTANT_STATUSES) { "HRPAY_CONSULTANT_STATUS_INVALID" }
    val consultant =
      consultantRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPAY_CONSULTANT_NOT_FOUND")
    consultant.status = status
    return HrPayVisitingConsultantDto.from(consultantRepository.save(consultant))
  }

  // --- Recruitment openings ------------------------------------------------
  @Transactional(readOnly = true)
  fun openings(
    hospitalId: UUID,
    status: String?,
  ): List<HrPayRecruitmentOpeningDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in OPENING_STATUSES) { "HRPAY_OPENING_STATUS_INVALID" }
    return openingRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { HrPayRecruitmentOpeningDto.from(it) }
  }

  @Transactional
  fun createOpening(
    hospitalId: UUID,
    req: HrPayRecruitmentOpeningRequest,
  ): HrPayRecruitmentOpeningDto {
    val position = req.position?.trim().orEmpty()
    require(position.isNotEmpty() && position.length <= 160) { "HRPAY_POSITION_INVALID" }
    val vacancies = req.vacancies ?: 1
    require(vacancies >= 1) { "HRPAY_VACANCIES_INVALID" }
    val saved =
      openingRepository.save(
        HrPayRecruitmentOpening(
          hospitalId = hospitalId,
          position = position,
          department =
            req.department
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          vacancies = vacancies,
          status = "OPEN",
        ),
      )
    return HrPayRecruitmentOpeningDto.from(saved)
  }

  @Transactional
  fun updateOpeningStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPayRecruitmentOpeningStatusRequest,
  ): HrPayRecruitmentOpeningDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in OPENING_STATUSES) { "HRPAY_OPENING_STATUS_INVALID" }
    val opening =
      openingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPAY_OPENING_NOT_FOUND")
    opening.status = status
    return HrPayRecruitmentOpeningDto.from(openingRepository.save(opening))
  }

  // --- Candidate applications ----------------------------------------------
  @Transactional(readOnly = true)
  fun applications(
    hospitalId: UUID,
    status: String?,
    openingId: UUID?,
  ): List<HrPayCandidateApplicationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in APPLICATION_STAGES) { "HRPAY_APPLICATION_STATUS_INVALID" }
    return applicationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { openingId == null || it.openingId == openingId }
      .map { HrPayCandidateApplicationDto.from(it) }
  }

  @Transactional
  fun createApplication(
    hospitalId: UUID,
    req: HrPayCandidateApplicationRequest,
  ): HrPayCandidateApplicationDto {
    val name = req.candidateName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "HRPAY_CANDIDATE_NAME_INVALID" }
    val stage =
      req.stage
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "APPLIED"
    require(stage in APPLICATION_STAGES) { "HRPAY_APPLICATION_STATUS_INVALID" }
    req.openingId?.let {
      openingRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("HRPAY_OPENING_NOT_FOUND")
    }
    val saved =
      applicationRepository.save(
        HrPayCandidateApplication(
          hospitalId = hospitalId,
          openingId = req.openingId,
          candidateName = name,
          stage = stage,
          status = stage,
        ),
      )
    return HrPayCandidateApplicationDto.from(saved)
  }

  @Transactional
  fun updateApplicationStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPayCandidateApplicationStatusRequest,
  ): HrPayCandidateApplicationDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in APPLICATION_STAGES) { "HRPAY_APPLICATION_STATUS_INVALID" }
    val application =
      applicationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPAY_APPLICATION_NOT_FOUND")
    application.status = status
    application.stage = status
    return HrPayCandidateApplicationDto.from(applicationRepository.save(application))
  }

  // --- Competency training -------------------------------------------------
  @Transactional(readOnly = true)
  fun training(
    hospitalId: UUID,
    status: String?,
  ): List<HrPayCompetencyTrainingDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TRAINING_STATUSES) { "HRPAY_TRAINING_STATUS_INVALID" }
    return trainingRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { HrPayCompetencyTrainingDto.from(it) }
  }

  @Transactional
  fun createTraining(
    hospitalId: UUID,
    req: HrPayCompetencyTrainingRequest,
  ): HrPayCompetencyTrainingDto {
    val staffName = req.staffName?.trim().orEmpty()
    require(staffName.isNotEmpty() && staffName.length <= 160) { "HRPAY_STAFF_NAME_INVALID" }
    val course = req.courseName?.trim().orEmpty()
    require(course.isNotEmpty() && course.length <= 200) { "HRPAY_COURSE_NAME_INVALID" }
    val saved =
      trainingRepository.save(
        HrPayCompetencyTraining(
          hospitalId = hospitalId,
          staffName = staffName,
          courseName = course,
          dueDate = req.dueDate,
          status = "ASSIGNED",
        ),
      )
    return HrPayCompetencyTrainingDto.from(saved)
  }

  @Transactional
  fun updateTrainingStatus(
    id: UUID,
    hospitalId: UUID,
    req: HrPayCompetencyTrainingStatusRequest,
  ): HrPayCompetencyTrainingDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TRAINING_STATUSES) { "HRPAY_TRAINING_STATUS_INVALID" }
    val training =
      trainingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HRPAY_TRAINING_NOT_FOUND")
    training.status = status
    if (status == "COMPLETED") {
      training.completedOn = req.completedOn ?: training.completedOn ?: LocalDate.now()
    }
    return HrPayCompetencyTrainingDto.from(trainingRepository.save(training))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val runs = payrollRunRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val payslips = payslipRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val devices = biometricDeviceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val attendance = attendanceRepository.findByHospitalIdOrderByWorkDateDesc(hospitalId)
    val credentials = credentialRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val consultants = consultantRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val openings = openingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val applications = applicationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val training = trainingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "payrollRuns" to runs.size,
      "paidPayrollRuns" to runs.count { it.status == "PAID" },
      "totalGrossInr" to runs.fold(ZERO) { acc, run -> acc + run.totalGrossInr },
      "payslips" to payslips.size,
      "activeBiometricDevices" to devices.count { it.status == "ACTIVE" || it.status == "SYNCED" },
      "presentAttendance" to attendance.count { it.status == "PRESENT" },
      "pendingCredentials" to credentials.count { it.status == "PENDING" },
      "activeConsultants" to consultants.count { it.status == "ACTIVE" },
      "openOpenings" to openings.count { it.status == "OPEN" },
      "activeApplications" to applications.count { it.status != "HIRED" && it.status != "REJECTED" },
      "pendingTraining" to training.count { it.status == "ASSIGNED" || it.status == "OVERDUE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun nonNegative(value: BigDecimal): BigDecimal {
    require(value >= ZERO) { "HRPAY_AMOUNT_INVALID" }
    return value
  }

  private fun payrollNetTotal(run: HrPayPayrollRun): BigDecimal = run.totalGrossInr - run.totalPfInr - run.totalEsiInr - run.totalPtInr - run.totalTdsInr
}
