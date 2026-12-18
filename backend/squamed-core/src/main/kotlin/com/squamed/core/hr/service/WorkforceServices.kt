package com.squamed.core.hr.service

import com.squamed.core.hr.api.EmployeeView
import com.squamed.core.hr.api.LeaveBalanceUpsertDto
import com.squamed.core.hr.api.LeaveBalanceView
import com.squamed.core.hr.api.ShiftScheduleRowView
import com.squamed.core.hr.domain.LeaveBalance
import com.squamed.core.hr.repository.LeaveBalanceRepository
import com.squamed.core.hr.repository.RosterRepository
import com.squamed.core.hr.repository.ShiftRepository
import com.squamed.core.masterdata.repository.EmployeeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID

@Service
class HrDirectoryService(
  private val employeeRepository: EmployeeRepository,
) {
  @Transactional(readOnly = true)
  fun employees(
    hospitalId: UUID,
    department: String?,
  ): List<EmployeeView> =
    employeeRepository
      .findAll()
      .filter { it.hospitalId == hospitalId }
      .filter { department.isNullOrBlank() || it.department.equals(department.trim(), ignoreCase = true) }
      .sortedBy { it.code }
      .map(EmployeeView::from)
}

@Service
class HrScheduleQueryService(
  private val shiftRepository: ShiftRepository,
  private val rosterRepository: RosterRepository,
  private val employeeRepository: EmployeeRepository,
) {
  /** Roster shifts in a date window, filterable by employee and department. */
  @Transactional(readOnly = true)
  fun shifts(
    hospitalId: UUID,
    from: LocalDate?,
    to: LocalDate?,
    employeeId: UUID?,
    department: String?,
  ): List<ShiftScheduleRowView> {
    val start = from ?: LocalDate.now()
    val end = to ?: start.plusDays(6)
    if (end.isBefore(start)) throw IllegalArgumentException("SHIFT_RANGE_INVALID")
    val employees = employeeRepository.findAll().filter { it.hospitalId == hospitalId }.associateBy { it.id }
    val rosters = rosterRepository.findByHospitalIdOrderByWeekStartDesc(hospitalId).associateBy { it.id }
    return shiftRepository
      .findByHospitalIdAndShiftDateBetweenOrderByShiftDateAscShiftCodeAsc(hospitalId, start, end)
      .filter { employeeId == null || it.employeeId == employeeId }
      .filter { shift ->
        department.isNullOrBlank() ||
          employees[shift.employeeId]?.department?.equals(department.trim(), ignoreCase = true) == true
      }.map { shift ->
        val employee = employees[shift.employeeId]
        ShiftScheduleRowView(
          id = shift.id,
          rosterId = shift.rosterId,
          employeeId = shift.employeeId,
          employeeCode = employee?.code,
          employeeName = employee?.let { "${it.firstName} ${it.lastName}".trim() },
          department = employee?.department,
          shiftDate = shift.shiftDate,
          shiftCode = shift.shiftCode,
          role = shift.role,
          wardId = shift.wardId,
          rosterStatus = rosters[shift.rosterId]?.status,
        )
      }
  }
}

@Service
class HrLeaveBalanceService(
  private val leaveBalanceRepository: LeaveBalanceRepository,
  private val employeeRepository: EmployeeRepository,
) {
  @Transactional(readOnly = true)
  fun list(
    hospitalId: UUID,
    year: Int?,
    employeeId: UUID?,
  ): List<LeaveBalanceView> {
    val targetYear = year ?: LocalDate.now().year
    val employees = employeeRepository.findAll().filter { it.hospitalId == hospitalId }.associateBy { it.id }
    val rows =
      if (employeeId != null) {
        leaveBalanceRepository.findByHospitalIdAndEmployeeIdAndYearOrderByLeaveTypeAsc(hospitalId, employeeId, targetYear)
      } else {
        leaveBalanceRepository.findByHospitalIdAndYearOrderByEmployeeIdAscLeaveTypeAsc(hospitalId, targetYear)
      }
    return rows.map { row ->
      val employee = employees[row.employeeId]
      LeaveBalanceView.from(row, employee?.let { "${it.firstName} ${it.lastName}".trim() })
    }
  }

  @Transactional
  fun upsert(
    hospitalId: UUID,
    dto: LeaveBalanceUpsertDto,
    actorId: UUID?,
  ): LeaveBalanceView {
    if (dto.leaveType.isBlank()) throw IllegalArgumentException("LEAVE_TYPE_REQUIRED")
    if (dto.entitledDays.signum() < 0) throw IllegalArgumentException("LEAVE_ENTITLEMENT_INVALID")
    if (dto.year !in 2000..2100) throw IllegalArgumentException("LEAVE_YEAR_INVALID")
    val employee = employeeRepository.findById(dto.employeeId).orElseThrow { IllegalArgumentException("EMPLOYEE_NOT_FOUND") }
    if (employee.hospitalId != hospitalId) throw IllegalArgumentException("EMPLOYEE_HOSPITAL_MISMATCH")
    val leaveType = dto.leaveType.trim().uppercase()
    val balance =
      leaveBalanceRepository.findByHospitalIdAndEmployeeIdAndLeaveTypeAndYear(hospitalId, dto.employeeId, leaveType, dto.year)
        ?: LeaveBalance(
          hospitalId = hospitalId,
          employeeId = dto.employeeId,
          leaveType = leaveType,
          year = dto.year,
        ).also { it.createdBy = actorId }
    balance.entitledDays = dto.entitledDays
    balance.updatedBy = actorId
    val saved = leaveBalanceRepository.save(balance)
    return LeaveBalanceView.from(saved, "${employee.firstName} ${employee.lastName}".trim())
  }
}
