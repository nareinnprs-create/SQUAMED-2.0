package com.squamed.core.hr.service

import com.squamed.core.hr.api.AppraisalCreateDto
import com.squamed.core.hr.api.AppraisalUpdateDto
import com.squamed.core.hr.api.AppraisalView
import com.squamed.core.hr.api.BiometricPunchDto
import com.squamed.core.hr.api.BiometricPunchView
import com.squamed.core.hr.api.PayrollLineView
import com.squamed.core.hr.api.PayrollRunCreateDto
import com.squamed.core.hr.api.PayrollRunView
import com.squamed.core.hr.api.PayrollStatutorySummaryView
import com.squamed.core.hr.api.PrivilegeCreateDto
import com.squamed.core.hr.api.PrivilegeView
import com.squamed.core.hr.api.StatutorySettingDto
import com.squamed.core.hr.api.StatutorySettingView
import com.squamed.core.hr.api.TrainingAssignDto
import com.squamed.core.hr.api.TrainingAssignmentView
import com.squamed.core.hr.api.TrainingCompleteDto
import com.squamed.core.hr.api.TrainingProgramDto
import com.squamed.core.hr.api.TrainingProgramView
import com.squamed.core.hr.domain.Appraisal
import com.squamed.core.hr.domain.Attendance
import com.squamed.core.hr.domain.BiometricPunch
import com.squamed.core.hr.domain.PayrollLine
import com.squamed.core.hr.domain.PayrollRun
import com.squamed.core.hr.domain.Privilege
import com.squamed.core.hr.domain.StatutorySetting
import com.squamed.core.hr.domain.TrainingAssignment
import com.squamed.core.hr.domain.TrainingProgram
import com.squamed.core.hr.repository.AppraisalRepository
import com.squamed.core.hr.repository.AttendanceRepository
import com.squamed.core.hr.repository.BiometricPunchRepository
import com.squamed.core.hr.repository.EmployeeStatutoryProfileRepository
import com.squamed.core.hr.repository.PayrollLineRepository
import com.squamed.core.hr.repository.PayrollRunRepository
import com.squamed.core.hr.repository.PrivilegeRepository
import com.squamed.core.hr.repository.ProfessionalTaxSlabRepository
import com.squamed.core.hr.repository.ShiftRepository
import com.squamed.core.hr.repository.StatutorySettingRepository
import com.squamed.core.hr.repository.TrainingAssignmentRepository
import com.squamed.core.hr.repository.TrainingProgramRepository
import com.squamed.core.masterdata.domain.Employee
import com.squamed.core.masterdata.repository.EmployeeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class HrDepthService(
  private val statutorySettingRepository: StatutorySettingRepository,
  private val payrollRunRepository: PayrollRunRepository,
  private val payrollLineRepository: PayrollLineRepository,
  private val biometricPunchRepository: BiometricPunchRepository,
  private val attendanceRepository: AttendanceRepository,
  private val privilegeRepository: PrivilegeRepository,
  private val trainingProgramRepository: TrainingProgramRepository,
  private val trainingAssignmentRepository: TrainingAssignmentRepository,
  private val appraisalRepository: AppraisalRepository,
  private val employeeRepository: EmployeeRepository,
  private val statutoryProfileRepository: EmployeeStatutoryProfileRepository,
  private val professionalTaxSlabRepository: ProfessionalTaxSlabRepository,
  private val shiftRepository: ShiftRepository,
) {
  private fun requireEmployee(
    hospitalId: UUID,
    employeeId: UUID,
  ): Employee {
    val employee = employeeRepository.findById(employeeId).orElseThrow { IllegalArgumentException("EMPLOYEE_NOT_FOUND") }
    if (employee.hospitalId != hospitalId) throw IllegalArgumentException("EMPLOYEE_HOSPITAL_MISMATCH")
    return employee
  }

  private fun employeeName(employee: Employee?): String? = employee?.let { "${it.firstName} ${it.lastName}".trim() }

  private fun employeeMaps(hospitalId: UUID): Map<UUID, Employee> = employeeRepository.findAll().filter { it.hospitalId == hospitalId }.associateBy { it.id!! }

  private fun scale2(value: BigDecimal): BigDecimal = value.setScale(2, RoundingMode.HALF_UP)

  // ---- statutory settings ----
  @Transactional(readOnly = true)
  fun statutorySettings(hospitalId: UUID): List<StatutorySettingView> =
    statutorySettingRepository.findByHospitalIdOrderByEffectiveFromDesc(hospitalId).map(StatutorySettingView::from)

  @Transactional
  fun upsertStatutorySetting(
    hospitalId: UUID,
    dto: StatutorySettingDto,
    actorId: UUID?,
  ): StatutorySettingView {
    listOfNotNull(dto.pfRate, dto.pfWageCeiling, dto.esiRateEmployee, dto.esiRateEmployer, dto.esiWageLimit, dto.ptAmount, dto.ptThreshold)
      .forEach { if (it.signum() < 0) throw IllegalArgumentException("STATUTORY_VALUE_INVALID") }
    val state =
      dto.state
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DEFAULT"
    val existing = statutorySettingRepository.findFirstByHospitalIdAndStateAndActiveTrueOrderByEffectiveFromDesc(hospitalId, state)
    val base =
      if (existing != null) {
        existing
      } else {
        StatutorySetting(hospitalId = hospitalId, state = state).also { it.createdBy = actorId }
      }
    dto.pfRate?.let { base.pfRate = it }
    dto.pfWageCeiling?.let { base.pfWageCeiling = it }
    dto.esiRateEmployee?.let { base.esiRateEmployee = it }
    dto.esiRateEmployer?.let { base.esiRateEmployer = it }
    dto.esiWageLimit?.let { base.esiWageLimit = it }
    dto.ptAmount?.let { base.ptAmount = it }
    dto.ptThreshold?.let { base.ptThreshold = it }
    dto.effectiveFrom?.let { base.effectiveFrom = it }
    base.active = true
    base.updatedBy = actorId
    return StatutorySettingView.from(statutorySettingRepository.save(base))
  }

  // ---- payroll ----
  @Transactional(readOnly = true)
  fun payrollRuns(hospitalId: UUID): List<PayrollRunView> =
    payrollRunRepository.findByHospitalIdOrderByPeriodStartDesc(hospitalId).map { run ->
      PayrollRunView.from(run, lineViews(run.id!!, hospitalId))
    }

  @Transactional(readOnly = true)
  fun payrollRun(
    id: UUID,
    hospitalId: UUID,
  ): PayrollRunView {
    val run = payrollRunRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PAYROLL_RUN_NOT_FOUND")
    return PayrollRunView.from(run, lineViews(id, hospitalId))
  }

  private fun lineViews(
    runId: UUID,
    hospitalId: UUID,
  ): List<PayrollLineView> {
    val employees = employeeMaps(hospitalId)
    return payrollLineRepository.findByPayrollRunIdOrderByEmployeeIdAsc(runId).map { line ->
      val emp = employees[line.employeeId]
      PayrollLineView.from(line, employeeName(emp), emp?.code)
    }
  }

  @Transactional
  fun createPayrollRun(
    hospitalId: UUID,
    dto: PayrollRunCreateDto,
    actorId: UUID?,
  ): PayrollRunView {
    if (dto.periodEnd.isBefore(dto.periodStart)) throw IllegalArgumentException("PAYROLL_PERIOD_INVALID")
    val days = ChronoUnit.DAYS.between(dto.periodStart, dto.periodEnd) + 1
    if (days > 62) throw IllegalArgumentException("PAYROLL_PERIOD_TOO_LONG")
    val setting =
      statutorySettingRepository.findFirstByHospitalIdAndActiveTrueOrderByEffectiveFromDesc(hospitalId)
        ?: StatutorySetting(hospitalId = hospitalId, state = "DEFAULT")
    val employees = employeeRepository.findAll().filter { it.hospitalId == hospitalId && it.isActive }.sortedBy { it.code }
    if (employees.isEmpty()) throw IllegalArgumentException("NO_ACTIVE_EMPLOYEES")
    val profiles = statutoryProfileRepository.findByHospitalId(hospitalId).associateBy { it.employeeId }
    val attendanceByEmployee = mutableMapOf<UUID, Int>()
    var day = dto.periodStart
    while (!day.isAfter(dto.periodEnd)) {
      attendanceRepository.findByHospitalIdAndWorkDate(hospitalId, day).forEach { record ->
        if (record.status == "PRESENT" || record.status == "HALF_DAY") {
          attendanceByEmployee[record.employeeId] = (attendanceByEmployee[record.employeeId] ?: 0) + 1
        }
      }
      day = day.plusDays(1)
    }
    val run =
      payrollRunRepository.save(
        PayrollRun(
          hospitalId = hospitalId,
          periodStart = dto.periodStart,
          periodEnd = dto.periodEnd,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    var totalGross = BigDecimal.ZERO
    var totalDeductions = BigDecimal.ZERO
    var totalNet = BigDecimal.ZERO
    employees.forEach { employee ->
      val designation = (employee.designation ?: "").uppercase()
      val profile = profiles[employee.id]
      val state =
        profile
          ?.state
          ?.trim()
          ?.uppercase()
          ?.ifEmpty { null } ?: "DEFAULT"
      val effectiveSetting = settingFor(hospitalId, state, setting)
      val basic =
        when {
          designation.contains("CONSULTANT") ||
            designation.contains("DOCTOR") ||
            designation.contains("SURGEON") ||
            designation.contains("RMO") -> {
            BigDecimal("80000.00")
          }

          designation.contains("NURSE") -> {
            BigDecimal("35000.00")
          }

          designation.contains("TECHNICIAN") ||
            designation.contains("PHARMACIST") ||
            designation.contains("PHLEBOTOMIST") -> {
            BigDecimal("30000.00")
          }

          else -> {
            BigDecimal("25000.00")
          }
        }
      val allowances = scale2(basic.multiply(BigDecimal("0.20")))
      val gross = scale2(basic.add(allowances))
      val pfApplicable = profile?.pfExempt != true && profile?.pfMember != false
      val pfWage = basic.min(effectiveSetting.pfWageCeiling)
      val pfEmployee =
        if (pfApplicable) {
          scale2(pfWage.multiply(effectiveSetting.pfRate).divide(BigDecimal("100"), 4, RoundingMode.HALF_UP))
        } else {
          BigDecimal("0.00")
        }
      val pfEmployer = pfEmployee
      val esiApplicable = profile?.esiEligible != false && gross <= effectiveSetting.esiWageLimit
      val esiEmployee =
        if (esiApplicable) {
          scale2(gross.multiply(effectiveSetting.esiRateEmployee).divide(BigDecimal("100"), 4, RoundingMode.HALF_UP))
        } else {
          BigDecimal("0.00")
        }
      val esiEmployer =
        if (esiApplicable) {
          scale2(gross.multiply(effectiveSetting.esiRateEmployer).divide(BigDecimal("100"), 4, RoundingMode.HALF_UP))
        } else {
          BigDecimal("0.00")
        }
      val slabs =
        professionalTaxSlabRepository
          .findByHospitalIdAndStateIgnoreCaseAndActiveTrueOrderByMinAmountAsc(hospitalId, state)
          .ifEmpty { professionalTaxSlabRepository.findByHospitalIdIsNullAndStateIgnoreCaseAndActiveTrueOrderByMinAmountAsc(state) }
      val pt = HrStatutoryMath.ptFor(slabs, employee.gender, gross, effectiveSetting)
      val tds =
        if (profile?.tds194jApplicable == true && gross >= BigDecimal("30000.00")) {
          HrStatutoryMath.tds194j(gross, profile?.pan, profile?.tdsRate)
        } else {
          BigDecimal("0.00")
        }
      val other = BigDecimal.ZERO.setScale(2)
      val deductions =
        scale2(
          pfEmployee
            .add(esiEmployee)
            .add(pt)
            .add(tds)
            .add(other),
        )
      val net = scale2(gross.subtract(deductions))
      val present = attendanceByEmployee[employee.id!!] ?: 0
      val absent = (days.toInt() - present).coerceAtLeast(0)
      payrollLineRepository.save(
        PayrollLine(
          hospitalId = hospitalId,
          payrollRunId = run.id!!,
          employeeId = employee.id!!,
          basic = basic,
          allowances = allowances,
          gross = gross,
          pfEmployee = pfEmployee,
          pfEmployer = pfEmployer,
          esiEmployee = esiEmployee,
          esiEmployer = esiEmployer,
          professionalTax = pt,
          tds = tds,
          otherDeductions = other,
          totalDeductions = deductions,
          netPay = net,
          daysPresent = present,
          daysAbsent = absent,
        ).also { it.createdBy = actorId },
      )
      totalGross = totalGross.add(gross)
      totalDeductions = totalDeductions.add(deductions)
      totalNet = totalNet.add(net)
    }
    run.totalGross = scale2(totalGross)
    run.totalDeductions = scale2(totalDeductions)
    run.totalNet = scale2(totalNet)
    val saved = payrollRunRepository.save(run)
    return PayrollRunView.from(saved, lineViews(saved.id!!, hospitalId))
  }

  private fun settingFor(
    hospitalId: UUID,
    state: String,
    fallback: StatutorySetting,
  ): StatutorySetting =
    statutorySettingRepository.findFirstByHospitalIdAndStateAndActiveTrueOrderByEffectiveFromDesc(hospitalId, state)
      ?: statutorySettingRepository.findFirstByHospitalIdAndStateAndActiveTrueOrderByEffectiveFromDesc(hospitalId, "DEFAULT")
      ?: fallback

  @Transactional
  fun approvePayrollRun(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): PayrollRunView {
    val run = payrollRunRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PAYROLL_RUN_NOT_FOUND")
    if (run.status != "DRAFT") throw IllegalStateException("PAYROLL_RUN_NOT_DRAFT")
    run.status = "APPROVED"
    run.approvedBy = actorId
    run.approvedAt = Instant.now()
    run.updatedBy = actorId
    val saved = payrollRunRepository.save(run)
    payrollLineRepository.findByPayrollRunIdOrderByEmployeeIdAsc(id).forEach { line ->
      line.status = "APPROVED"
      line.updatedBy = actorId
      payrollLineRepository.save(line)
    }
    return PayrollRunView.from(saved, lineViews(id, hospitalId))
  }

  @Transactional
  fun payPayrollRun(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): PayrollRunView {
    val run = payrollRunRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PAYROLL_RUN_NOT_FOUND")
    if (run.status != "APPROVED") throw IllegalStateException("PAYROLL_RUN_NOT_APPROVED")
    run.status = "PAID"
    run.paidAt = Instant.now()
    run.updatedBy = actorId
    val saved = payrollRunRepository.save(run)
    payrollLineRepository.findByPayrollRunIdOrderByEmployeeIdAsc(id).forEach { line ->
      line.status = "PAID"
      line.updatedBy = actorId
      payrollLineRepository.save(line)
    }
    return PayrollRunView.from(saved, lineViews(id, hospitalId))
  }

  @Transactional(readOnly = true)
  fun payrollStatutorySummary(
    id: UUID,
    hospitalId: UUID,
  ): PayrollStatutorySummaryView {
    val run = payrollRunRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PAYROLL_RUN_NOT_FOUND")
    val lines = payrollLineRepository.findByPayrollRunIdOrderByEmployeeIdAsc(id)

    fun sum(selector: (PayrollLine) -> BigDecimal): BigDecimal = scale2(lines.fold(BigDecimal.ZERO) { acc, l -> acc.add(selector(l)) })
    return PayrollStatutorySummaryView(
      payrollRunId = run.id,
      periodStart = run.periodStart,
      periodEnd = run.periodEnd,
      employees = lines.size,
      totalGross = sum { it.gross },
      totalPfEmployee = sum { it.pfEmployee },
      totalPfEmployer = sum { it.pfEmployer },
      totalEsiEmployee = sum { it.esiEmployee },
      totalEsiEmployer = sum { it.esiEmployer },
      totalProfessionalTax = sum { it.professionalTax },
      totalTds = sum { it.tds },
      totalDeductions = sum { it.totalDeductions },
      totalNet = sum { it.netPay },
    )
  }

  // ---- biometric attendance ----
  @Transactional(readOnly = true)
  fun biometricPunches(
    hospitalId: UUID,
    date: LocalDate?,
    employeeId: UUID?,
  ): List<BiometricPunchView> {
    val rows =
      when {
        employeeId != null -> {
          biometricPunchRepository.findByHospitalIdAndEmployeeIdOrderByPunchedAtDesc(hospitalId, employeeId)
        }

        date != null -> {
          val from = date.atStartOfDay(ZoneOffset.UTC).toInstant()
          val to = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()
          biometricPunchRepository.findByHospitalIdAndPunchedAtBetweenOrderByPunchedAtDesc(hospitalId, from, to)
        }

        else -> {
          biometricPunchRepository.findByHospitalIdOrderByPunchedAtDesc(hospitalId)
        }
      }
    return rows.map(BiometricPunchView::from)
  }

  @Transactional
  fun ingestBiometricPunch(
    hospitalId: UUID,
    dto: BiometricPunchDto,
    actorId: UUID?,
  ): BiometricPunchView {
    if (dto.deviceId.isBlank()) throw IllegalArgumentException("BIOMETRIC_DEVICE_REQUIRED")
    requireEmployee(hospitalId, dto.employeeId)
    val direction =
      dto.direction
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "IN"
    if (direction !in setOf("IN", "OUT")) throw IllegalArgumentException("BIOMETRIC_DIRECTION_INVALID")
    val punchedAt = dto.punchedAt ?: Instant.now()
    val workDate = punchedAt.atZone(ZoneOffset.UTC).toLocalDate()
    val attendance =
      attendanceRepository.findByHospitalIdAndEmployeeIdAndWorkDate(hospitalId, dto.employeeId, workDate)
        ?: Attendance(hospitalId = hospitalId, employeeId = dto.employeeId, workDate = workDate).also { it.createdBy = actorId }
    if (direction == "IN") {
      val existingIn = attendance.checkInAt
      if (existingIn == null || punchedAt.isBefore(existingIn)) attendance.checkInAt = punchedAt
    } else {
      val existingOut = attendance.checkOutAt
      if (existingOut == null || punchedAt.isAfter(existingOut)) attendance.checkOutAt = punchedAt
    }
    if (attendance.status == "ABSENT") attendance.status = "PRESENT"
    if (attendance.rosterId == null) {
      shiftRepository.findFirstByHospitalIdAndEmployeeIdAndShiftDate(hospitalId, dto.employeeId, workDate)?.let { shift ->
        attendance.rosterId = shift.rosterId
        attendance.shiftId = shift.id
        if (attendance.wardId == null) attendance.wardId = shift.wardId
      }
    }
    attendance.updatedBy = actorId
    val savedAttendance = attendanceRepository.save(attendance)
    val saved =
      biometricPunchRepository.save(
        BiometricPunch(
          hospitalId = hospitalId,
          deviceId = dto.deviceId.trim(),
          employeeId = dto.employeeId,
          biometricId = dto.biometricId,
          punchedAt = punchedAt,
          direction = direction,
          source = "BIOMETRIC",
          rawPayload = dto.rawPayload,
          processed = true,
          attendanceId = savedAttendance.id,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return BiometricPunchView.from(saved)
  }

  @Transactional
  fun ingestBiometricBatch(
    hospitalId: UUID,
    punches: List<BiometricPunchDto>,
    actorId: UUID?,
  ): List<BiometricPunchView> = punches.map { ingestBiometricPunch(hospitalId, it, actorId) }

  // ---- credentialing / privileging ----
  @Transactional(readOnly = true)
  fun privileges(
    hospitalId: UUID,
    employeeId: UUID?,
  ): List<PrivilegeView> =
    (
      if (employeeId !=
        null
      ) {
        privilegeRepository.findByHospitalIdAndEmployeeIdOrderByCreatedAtDesc(hospitalId, employeeId)
      } else {
        privilegeRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      }
    ).map(PrivilegeView::from)

  @Transactional
  fun createPrivilege(
    hospitalId: UUID,
    dto: PrivilegeCreateDto,
    actorId: UUID?,
  ): PrivilegeView {
    requireEmployee(hospitalId, dto.employeeId)
    if (dto.privilegeCode.isBlank() || dto.privilegeName.isBlank()) throw IllegalArgumentException("PRIVILEGE_FIELDS_REQUIRED")
    val saved =
      privilegeRepository.save(
        Privilege(
          hospitalId = hospitalId,
          employeeId = dto.employeeId,
          privilegeCode = dto.privilegeCode.trim().uppercase(),
          privilegeName = dto.privilegeName.trim(),
          scope = dto.scope,
          department = dto.department,
          expiresOn = dto.expiresOn,
          requestedBy = actorId,
          evidenceRef = dto.evidenceRef,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return PrivilegeView.from(saved)
  }

  @Transactional
  fun approvePrivilege(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): PrivilegeView {
    val privilege = privilegeRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PRIVILEGE_NOT_FOUND")
    if (privilege.status != "PENDING") throw IllegalStateException("PRIVILEGE_NOT_PENDING")
    privilege.status = "ACTIVE"
    privilege.grantedOn = LocalDate.now()
    privilege.approvedBy = actorId
    privilege.approvedAt = Instant.now()
    privilege.updatedBy = actorId
    return PrivilegeView.from(privilegeRepository.save(privilege))
  }

  @Transactional
  fun revokePrivilege(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): PrivilegeView {
    val privilege = privilegeRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PRIVILEGE_NOT_FOUND")
    if (privilege.status == "REVOKED") throw IllegalStateException("PRIVILEGE_ALREADY_REVOKED")
    privilege.status = "REVOKED"
    privilege.updatedBy = actorId
    return PrivilegeView.from(privilegeRepository.save(privilege))
  }

  // ---- training ----
  @Transactional(readOnly = true)
  fun trainingPrograms(hospitalId: UUID): List<TrainingProgramView> =
    trainingProgramRepository.findByHospitalIdOrderByTitleAsc(hospitalId).map(TrainingProgramView::from)

  @Transactional
  fun createTrainingProgram(
    hospitalId: UUID,
    dto: TrainingProgramDto,
    actorId: UUID?,
  ): TrainingProgramView {
    if (dto.title.isBlank()) throw IllegalArgumentException("TRAINING_TITLE_REQUIRED")
    if (dto.durationHours != null && dto.durationHours.signum() <= 0) throw IllegalArgumentException("TRAINING_DURATION_INVALID")
    val saved =
      trainingProgramRepository.save(
        TrainingProgram(
          hospitalId = hospitalId,
          title = dto.title.trim(),
          category = dto.category,
          mandatory = dto.mandatory ?: false,
          description = dto.description,
          durationHours = dto.durationHours ?: BigDecimal("1.00"),
          provider = dto.provider,
          validForMonths = dto.validForMonths,
        ).also { it.createdBy = actorId },
      )
    return TrainingProgramView.from(saved)
  }

  @Transactional(readOnly = true)
  fun trainingAssignments(
    hospitalId: UUID,
    employeeId: UUID?,
  ): List<TrainingAssignmentView> {
    val programs = trainingProgramRepository.findByHospitalIdOrderByTitleAsc(hospitalId).associateBy { it.id }
    val employees = employeeMaps(hospitalId)
    val rows =
      if (employeeId != null) {
        trainingAssignmentRepository.findByHospitalIdAndEmployeeIdOrderByCreatedAtDesc(hospitalId, employeeId)
      } else {
        trainingAssignmentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      }
    return rows.map { row ->
      TrainingAssignmentView.from(row, programs[row.programId]?.title, employeeName(employees[row.employeeId]))
    }
  }

  @Transactional
  fun assignTraining(
    hospitalId: UUID,
    dto: TrainingAssignDto,
    actorId: UUID?,
  ): TrainingAssignmentView {
    val program = trainingProgramRepository.findByIdAndHospitalId(dto.programId, hospitalId) ?: throw IllegalArgumentException("TRAINING_PROGRAM_NOT_FOUND")
    val employee = requireEmployee(hospitalId, dto.employeeId)
    val existing = trainingAssignmentRepository.findByHospitalIdAndProgramIdAndEmployeeId(hospitalId, dto.programId, dto.employeeId)
    if (existing.any { it.status != "COMPLETED" }) throw IllegalStateException("TRAINING_ALREADY_ASSIGNED")
    val saved =
      trainingAssignmentRepository.save(
        TrainingAssignment(
          hospitalId = hospitalId,
          programId = dto.programId,
          employeeId = dto.employeeId,
          dueOn = dto.dueOn,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return TrainingAssignmentView.from(saved, program.title, employeeName(employee))
  }

  @Transactional
  fun updateTrainingAssignment(
    id: UUID,
    hospitalId: UUID,
    dto: TrainingCompleteDto,
    actorId: UUID?,
  ): TrainingAssignmentView {
    val assignment = trainingAssignmentRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("TRAINING_ASSIGNMENT_NOT_FOUND")
    val next =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }
    if (next != null) {
      val allowed =
        when (assignment.status) {
          "ASSIGNED" -> setOf("IN_PROGRESS", "COMPLETED")
          "IN_PROGRESS" -> setOf("COMPLETED")
          else -> emptySet()
        }
      if (next !in allowed) throw IllegalStateException("TRAINING_STATUS_TRANSITION_INVALID")
      assignment.status = next
    }
    if (assignment.status == "COMPLETED") {
      assignment.completedOn = dto.completedOn ?: LocalDate.now()
      dto.score?.let { assignment.score = it }
      dto.certificateRef?.let { assignment.certificateRef = it }
    }
    dto.notes?.let { assignment.notes = it }
    assignment.updatedBy = actorId
    val saved = trainingAssignmentRepository.save(assignment)
    val program = trainingProgramRepository.findByIdAndHospitalId(saved.programId, hospitalId)
    val employee = employeeRepository.findById(saved.employeeId).orElse(null)
    return TrainingAssignmentView.from(saved, program?.title, employeeName(employee))
  }

  // ---- appraisals ----
  @Transactional(readOnly = true)
  fun appraisals(
    hospitalId: UUID,
    employeeId: UUID?,
  ): List<AppraisalView> {
    val employees = employeeMaps(hospitalId)
    val rows =
      if (employeeId != null) {
        appraisalRepository.findByHospitalIdAndEmployeeIdOrderByCreatedAtDesc(hospitalId, employeeId)
      } else {
        appraisalRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      }
    return rows.map { AppraisalView.from(it, employeeName(employees[it.employeeId])) }
  }

  private fun overallOf(
    goals: BigDecimal?,
    competency: BigDecimal?,
    behaviour: BigDecimal?,
  ): BigDecimal? {
    val scores = listOfNotNull(goals, competency, behaviour)
    if (scores.isEmpty()) return null
    return scores.fold(BigDecimal.ZERO) { a, b -> a.add(b) }.divide(BigDecimal.valueOf(scores.size.toLong()), 2, RoundingMode.HALF_UP)
  }

  @Transactional
  fun createAppraisal(
    hospitalId: UUID,
    dto: AppraisalCreateDto,
    actorId: UUID?,
  ): AppraisalView {
    val employee = requireEmployee(hospitalId, dto.employeeId)
    if (dto.periodLabel.isBlank()) throw IllegalArgumentException("APPRAISAL_PERIOD_REQUIRED")
    val saved =
      appraisalRepository.save(
        Appraisal(
          hospitalId = hospitalId,
          employeeId = dto.employeeId,
          reviewerId = dto.reviewerId ?: actorId,
          periodLabel = dto.periodLabel.trim(),
          periodStart = dto.periodStart,
          periodEnd = dto.periodEnd,
          goalsScore = dto.goalsScore,
          competencyScore = dto.competencyScore,
          behaviourScore = dto.behaviourScore,
          overallScore = overallOf(dto.goalsScore, dto.competencyScore, dto.behaviourScore),
          strengths = dto.strengths,
          improvements = dto.improvements,
          comments = dto.comments,
        ).also { it.createdBy = actorId },
      )
    return AppraisalView.from(saved, employeeName(employee))
  }

  @Transactional
  fun updateAppraisal(
    id: UUID,
    hospitalId: UUID,
    dto: AppraisalUpdateDto,
    actorId: UUID?,
  ): AppraisalView {
    val appraisal = appraisalRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("APPRAISAL_NOT_FOUND")
    if (appraisal.status !in setOf("DRAFT", "SUBMITTED")) throw IllegalStateException("APPRAISAL_NOT_EDITABLE")
    dto.reviewerId?.let { appraisal.reviewerId = it }
    dto.goalsScore?.let { appraisal.goalsScore = it }
    dto.competencyScore?.let { appraisal.competencyScore = it }
    dto.behaviourScore?.let { appraisal.behaviourScore = it }
    dto.strengths?.let { appraisal.strengths = it }
    dto.improvements?.let { appraisal.improvements = it }
    dto.comments?.let { appraisal.comments = it }
    appraisal.overallScore = overallOf(appraisal.goalsScore, appraisal.competencyScore, appraisal.behaviourScore)
    appraisal.updatedBy = actorId
    val saved = appraisalRepository.save(appraisal)
    val employee = employeeRepository.findById(saved.employeeId).orElse(null)
    return AppraisalView.from(saved, employeeName(employee))
  }

  @Transactional
  fun submitAppraisal(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): AppraisalView = transitionAppraisal(id, hospitalId, "SUBMITTED", actorId)

  @Transactional
  fun reviewAppraisal(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): AppraisalView = transitionAppraisal(id, hospitalId, "REVIEWED", actorId)

  @Transactional
  fun acknowledgeAppraisal(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): AppraisalView = transitionAppraisal(id, hospitalId, "ACKNOWLEDGED", actorId)

  private fun transitionAppraisal(
    id: UUID,
    hospitalId: UUID,
    target: String,
    actorId: UUID?,
  ): AppraisalView {
    val appraisal = appraisalRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("APPRAISAL_NOT_FOUND")
    val allowed =
      when (appraisal.status) {
        "DRAFT" -> setOf("SUBMITTED")
        "SUBMITTED" -> setOf("REVIEWED")
        "REVIEWED" -> setOf("ACKNOWLEDGED")
        else -> emptySet()
      }
    if (target !in allowed) throw IllegalStateException("APPRAISAL_TRANSITION_INVALID")
    appraisal.status = target
    when (target) {
      "SUBMITTED" -> {
        appraisal.submittedAt = Instant.now()
      }

      "REVIEWED" -> {
        appraisal.reviewedAt = Instant.now()
        appraisal.overallScore = overallOf(appraisal.goalsScore, appraisal.competencyScore, appraisal.behaviourScore)
      }

      "ACKNOWLEDGED" -> {
        appraisal.acknowledgedAt = Instant.now()
      }
    }
    appraisal.updatedBy = actorId
    val saved = appraisalRepository.save(appraisal)
    val employee = employeeRepository.findById(saved.employeeId).orElse(null)
    return AppraisalView.from(saved, employeeName(employee))
  }
}
