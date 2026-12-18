package com.squamed.core.hr.service

import com.squamed.core.hr.api.LeaveCreateDto
import com.squamed.core.hr.domain.LeaveBalance
import com.squamed.core.hr.domain.LeaveRequest
import com.squamed.core.hr.repository.LeaveBalanceRepository
import com.squamed.core.hr.repository.LeaveRequestRepository
import com.squamed.core.masterdata.domain.Employee
import com.squamed.core.masterdata.repository.EmployeeRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Optional
import java.util.UUID

class HrLeaveServiceTest {
  private val leaveRepository = mockk<LeaveRequestRepository>()
  private val balanceRepository = mockk<LeaveBalanceRepository>()
  private val employeeRepository = mockk<EmployeeRepository>()
  private lateinit var service: HrLeaveService

  private val hospitalId = UUID.randomUUID()
  private val employeeId = UUID.randomUUID()
  private val actorId = UUID.randomUUID()

  @BeforeEach
  fun setUp() {
    service = HrLeaveService(leaveRepository, balanceRepository, employeeRepository)
    val employee =
      Employee(
        hospitalId = hospitalId,
        code = "E-001",
        firstName = "Asha",
        lastName = "Rao",
      ).also { it.id = employeeId }
    every { employeeRepository.findById(employeeId) } returns Optional.of(employee)
    every { leaveRepository.save(any()) } answers { firstArg<LeaveRequest>() }
    every { balanceRepository.save(any()) } answers { firstArg<LeaveBalance>() }
  }

  @Test
  fun `request creates a default balance and approve consumes days`() {
    val from = LocalDate.of(2026, 12, 21)
    val to = LocalDate.of(2026, 12, 22)
    every { balanceRepository.findByHospitalIdAndEmployeeIdAndLeaveTypeAndYear(hospitalId, employeeId, "CASUAL", 2026) } returns null
    every { leaveRepository.findByHospitalIdAndStatusOrderByFromDateDesc(hospitalId, "PENDING") } returns emptyList()

    val view =
      service.request(
        hospitalId,
        LeaveCreateDto(employeeId = employeeId, leaveType = "casual", fromDate = from, toDate = to, reason = "family"),
        actorId,
      )
    assertEquals("CASUAL", view.leaveType)
    assertEquals("PENDING", view.status)

    val balance =
      LeaveBalance(
        hospitalId = hospitalId,
        employeeId = employeeId,
        leaveType = "CASUAL",
        year = 2026,
        entitledDays = BigDecimal("6.0"),
      ).also { it.id = UUID.randomUUID() }
    val leave =
      LeaveRequest(
        hospitalId = hospitalId,
        employeeId = employeeId,
        leaveType = "CASUAL",
        fromDate = from,
        toDate = to,
        reason = "family",
      ).also { it.id = UUID.randomUUID() }
    every { leaveRepository.findByIdAndHospitalId(leave.id!!, hospitalId) } returns leave
    every { balanceRepository.findByHospitalIdAndEmployeeIdAndLeaveTypeAndYear(hospitalId, employeeId, "CASUAL", 2026) } returns balance

    val decided = service.decide(leave.id!!, hospitalId, "approved", actorId)
    assertEquals("APPROVED", decided.status)
    assertEquals(0, BigDecimal("2.0").compareTo(balance.usedDays))
    assertNotNull(decided.decidedAt)
  }

  @Test
  fun `request rejects when balance is insufficient`() {
    every { balanceRepository.findByHospitalIdAndEmployeeIdAndLeaveTypeAndYear(hospitalId, employeeId, "CASUAL", 2026) } returns
      LeaveBalance(
        hospitalId = hospitalId,
        employeeId = employeeId,
        leaveType = "CASUAL",
        year = 2026,
        entitledDays = BigDecimal("1.0"),
        usedDays = BigDecimal.ZERO,
      )
    every { leaveRepository.findByHospitalIdAndStatusOrderByFromDateDesc(hospitalId, "PENDING") } returns emptyList()

    assertThrows(IllegalStateException::class.java) {
      service.request(
        hospitalId,
        LeaveCreateDto(
          employeeId = employeeId,
          leaveType = "CASUAL",
          fromDate = LocalDate.of(2026, 12, 21),
          toDate = LocalDate.of(2026, 12, 23),
        ),
        actorId,
      )
    }
  }
}
