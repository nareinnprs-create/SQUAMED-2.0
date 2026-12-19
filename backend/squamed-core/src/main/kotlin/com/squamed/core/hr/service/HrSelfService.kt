package com.squamed.core.hr.service

import com.squamed.core.hr.api.AppraisalUpdateDto
import com.squamed.core.hr.api.AppraisalView
import com.squamed.core.hr.api.HrSelfProfileView
import com.squamed.core.hr.api.HrSelfSummaryView
import com.squamed.core.hr.api.LeaveBalanceView
import com.squamed.core.hr.api.LeaveCreateDto
import com.squamed.core.hr.api.LeaveView
import com.squamed.core.hr.api.PayrollLineView
import com.squamed.core.hr.api.ShiftScheduleRowView
import com.squamed.core.hr.api.TrainingAssignmentView
import com.squamed.core.hr.api.TrainingCompleteDto
import com.squamed.core.hr.repository.AppraisalRepository
import com.squamed.core.hr.repository.PayrollLineRepository
import com.squamed.core.hr.repository.TrainingAssignmentRepository
import com.squamed.core.masterdata.domain.Employee
import com.squamed.core.masterdata.repository.EmployeeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID

data class SelfLeaveRequestDto(
  val leaveType: String,
  val fromDate: LocalDate,
  val toDate: LocalDate,
  val reason: String? = null,
)

data class SelfTrainingCompleteDto(
  val score: java.math.BigDecimal? = null,
  val certificateRef: String? = null,
  val notes: String? = null,
)

@Service
class HrSelfService(
  private val employeeRepository: EmployeeRepository,
  private val leaveService: HrLeaveService,
  private val leaveBalanceService: HrLeaveBalanceService,
  private val scheduleQueryService: HrScheduleQueryService,
  private val attendanceService: HrAttendanceService,
  private val payrollLineRepository: PayrollLineRepository,
  private val trainingAssignmentRepository: TrainingAssignmentRepository,
  private val appraisalRepository: AppraisalRepository,
  private val hrDepthService: HrDepthService,
) {
  private fun employeeFor(
    hospitalId: UUID,
    userId: UUID,
  ): Employee =
    employeeRepository.findByHospitalIdAndUserId(hospitalId, userId)
      ?: throw IllegalArgumentException("EMPLOYEE_NOT_LINKED")

  private fun profileOf(employee: Employee) =
    HrSelfProfileView(
      employeeId = employee.id,
      code = employee.code,
      name = "${employee.firstName} ${employee.lastName}".trim(),
      department = employee.department,
      designation = employee.designation,
      email = employee.email,
      phone = employee.phone,
      licenseNumber = employee.licenseNumber,
      licenseExpiry = employee.licenseExpiry,
    )

  @Transactional(readOnly = true)
  fun profile(
    hospitalId: UUID,
    userId: UUID,
  ): HrSelfProfileView = profileOf(employeeFor(hospitalId, userId))

  @Transactional(readOnly = true)
  fun shifts(
    hospitalId: UUID,
    userId: UUID,
    from: LocalDate?,
    to: LocalDate?,
  ): List<ShiftScheduleRowView> {
    val employee = employeeFor(hospitalId, userId)
    return scheduleQueryService.shifts(hospitalId, from, to, employee.id, null)
  }

  @Transactional(readOnly = true)
  fun leaveRequests(
    hospitalId: UUID,
    userId: UUID,
  ): List<LeaveView> {
    val employee = employeeFor(hospitalId, userId)
    return leaveService.list(hospitalId, null).filter { it.employeeId == employee.id }
  }

  @Transactional
  fun requestLeave(
    hospitalId: UUID,
    userId: UUID,
    dto: SelfLeaveRequestDto,
    actorId: UUID?,
  ): LeaveView {
    val employee = employeeFor(hospitalId, userId)
    return leaveService.request(
      hospitalId,
      LeaveCreateDto(employeeId = employee.id!!, leaveType = dto.leaveType, fromDate = dto.fromDate, toDate = dto.toDate, reason = dto.reason),
      actorId,
    )
  }

  @Transactional(readOnly = true)
  fun leaveBalances(
    hospitalId: UUID,
    userId: UUID,
    year: Int?,
  ): List<LeaveBalanceView> {
    val employee = employeeFor(hospitalId, userId)
    return leaveBalanceService.list(hospitalId, year, employee.id)
  }

  @Transactional(readOnly = true)
  fun attendance(
    hospitalId: UUID,
    userId: UUID,
    date: LocalDate?,
  ): List<com.squamed.core.hr.api.AttendanceView> {
    val employee = employeeFor(hospitalId, userId)
    return attendanceService.list(hospitalId, date).filter { it.employeeId == employee.id }
  }

  @Transactional(readOnly = true)
  fun payslips(
    hospitalId: UUID,
    userId: UUID,
  ): List<PayrollLineView> {
    val employee = employeeFor(hospitalId, userId)
    return payrollLineRepository.findByHospitalIdAndEmployeeIdOrderByCreatedAtDesc(hospitalId, employee.id!!).map {
      PayrollLineView.from(it, profileOf(employee).name, employee.code)
    }
  }

  @Transactional(readOnly = true)
  fun training(
    hospitalId: UUID,
    userId: UUID,
  ): List<TrainingAssignmentView> {
    val employee = employeeFor(hospitalId, userId)
    return hrDepthService.trainingAssignments(hospitalId, employee.id)
  }

  @Transactional
  fun completeTraining(
    hospitalId: UUID,
    userId: UUID,
    assignmentId: UUID,
    dto: SelfTrainingCompleteDto?,
    actorId: UUID?,
  ): TrainingAssignmentView {
    val employee = employeeFor(hospitalId, userId)
    val assignment =
      trainingAssignmentRepository.findByIdAndHospitalId(assignmentId, hospitalId) ?: throw IllegalArgumentException("TRAINING_ASSIGNMENT_NOT_FOUND")
    if (assignment.employeeId != employee.id) throw IllegalArgumentException("TRAINING_ASSIGNMENT_NOT_OWNED")
    return hrDepthService.updateTrainingAssignment(
      assignmentId,
      hospitalId,
      TrainingCompleteDto(status = "COMPLETED", completedOn = LocalDate.now(), score = dto?.score, certificateRef = dto?.certificateRef, notes = dto?.notes),
      actorId,
    )
  }

  @Transactional(readOnly = true)
  fun appraisals(
    hospitalId: UUID,
    userId: UUID,
  ): List<AppraisalView> {
    val employee = employeeFor(hospitalId, userId)
    return hrDepthService.appraisals(hospitalId, employee.id)
  }

  @Transactional
  fun acknowledgeAppraisal(
    hospitalId: UUID,
    userId: UUID,
    appraisalId: UUID,
    actorId: UUID?,
  ): AppraisalView {
    val employee = employeeFor(hospitalId, userId)
    val appraisal = appraisalRepository.findByIdAndHospitalId(appraisalId, hospitalId) ?: throw IllegalArgumentException("APPRAISAL_NOT_FOUND")
    if (appraisal.employeeId != employee.id) throw IllegalArgumentException("APPRAISAL_NOT_OWNED")
    return hrDepthService.acknowledgeAppraisal(appraisalId, hospitalId, actorId)
  }

  @Transactional(readOnly = true)
  fun summary(
    hospitalId: UUID,
    userId: UUID,
  ): HrSelfSummaryView {
    val employee = employeeFor(hospitalId, userId)
    val profile = profileOf(employee)
    val balances = leaveBalanceService.list(hospitalId, LocalDate.now().year, employee.id)
    val payslips =
      payrollLineRepository.findByHospitalIdAndEmployeeIdOrderByCreatedAtDesc(hospitalId, employee.id!!).take(6).map {
        PayrollLineView.from(it, profile.name, employee.code)
      }
    val training = hrDepthService.trainingAssignments(hospitalId, employee.id)
    val appraisals = hrDepthService.appraisals(hospitalId, employee.id)
    return HrSelfSummaryView(profile, balances, payslips, training, appraisals)
  }
}
