package com.squamed.core.hr.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.hr.api.StatutoryPayrollCalculateDto
import com.squamed.core.hr.api.StatutoryPayrollRunView
import com.squamed.core.hr.api.StatutoryReturnFileDto
import com.squamed.core.hr.api.StatutoryReturnGenerateDto
import com.squamed.core.hr.api.StatutoryReturnView
import com.squamed.core.hr.domain.StatutoryPayrollRun
import com.squamed.core.hr.domain.StatutoryReturn
import com.squamed.core.hr.repository.StatutoryPayrollRunRepository
import com.squamed.core.hr.repository.StatutoryReturnRepository
import com.squamed.core.masterdata.repository.EmployeeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class HrStatutoryPayrollService(
  private val payrollRunRepository: StatutoryPayrollRunRepository,
  private val statutoryReturnRepository: StatutoryReturnRepository,
  private val employeeRepository: EmployeeRepository,
  private val eventPublisher: DomainEventPublisher,
  private val objectMapper: ObjectMapper,
) {
  @Transactional
  fun calculate(
    hospitalId: UUID,
    dto: StatutoryPayrollCalculateDto,
    actorId: UUID?,
  ): StatutoryPayrollRunView {
    val employee =
      dto.employeeId?.let { id ->
        val found = employeeRepository.findById(id).orElseThrow { IllegalArgumentException("EMPLOYEE_NOT_FOUND") }
        if (found.hospitalId != hospitalId) throw IllegalArgumentException("EMPLOYEE_HOSPITAL_MISMATCH")
        found
      }
    val employeeName =
      dto.employeeName?.trim()?.takeIf { it.isNotEmpty() }
        ?: employee?.let { "${it.firstName} ${it.lastName}".trim() }
    val calc = HrStatutoryPayrollCalculator.calculate(dto)
    val run =
      StatutoryPayrollRun(
        hospitalId = hospitalId,
        periodMonth = dto.periodMonth,
        periodYear = dto.periodYear,
        employeeId = dto.employeeId,
        employeeName = employeeName?.take(200),
        grossInr = calc.gross,
        pfWagesInr = calc.pfWages,
        pfEmployeeInr = calc.pfEmployee,
        pfEmployerInr = calc.pfEmployer,
        esiEmployeeInr = calc.esiEmployee,
        esiEmployerInr = calc.esiEmployer,
        ptInr = calc.pt,
        tdsInr = calc.tds,
        gratuityProvisionInr = calc.gratuityProvision,
        bonusInr = calc.bonus,
        netPayInr = calc.netPay,
        status = "DRAFT",
        computedAt = Instant.now(),
        notes = calc.notes,
      ).also { it.createdBy = actorId }
    return StatutoryPayrollRunView.from(payrollRunRepository.save(run))
  }

  @Transactional(readOnly = true)
  fun listRuns(
    hospitalId: UUID,
    periodMonth: Int?,
    periodYear: Int?,
  ): List<StatutoryPayrollRunView> =
    payrollRunRepository
      .findByHospitalIdOrderByPeriodYearDescPeriodMonthDescCreatedAtDesc(hospitalId)
      .filter { periodMonth == null || it.periodMonth == periodMonth }
      .filter { periodYear == null || it.periodYear == periodYear }
      .map(StatutoryPayrollRunView::from)

  @Transactional
  fun finalizeRun(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): StatutoryPayrollRunView {
    val run =
      payrollRunRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("STATUTORY_PAYROLL_RUN_NOT_FOUND")
    if (run.status != "FINALIZED") {
      run.status = "FINALIZED"
      run.updatedBy = actorId
    }
    return StatutoryPayrollRunView.from(payrollRunRepository.save(run))
  }

  @Transactional
  fun generateReturn(
    hospitalId: UUID,
    dto: StatutoryReturnGenerateDto,
    actorId: UUID?,
  ): StatutoryReturnView {
    val type = dto.returnType.trim().uppercase()
    if (type !in setOf("PF", "ESI", "PT", "TDS")) throw IllegalArgumentException("RETURN_TYPE_INVALID")
    HrStatutoryPayrollCalculator.validatePeriod(dto.periodMonth, dto.periodYear)
    val runs = payrollRunRepository.findByHospitalIdAndPeriodMonthAndPeriodYearOrderByCreatedAtAsc(hospitalId, dto.periodMonth, dto.periodYear)
    val employeeCount = runs.size
    var totalEmployee = BigDecimal.ZERO
    var totalEmployer = BigDecimal.ZERO
    var totalTax = BigDecimal.ZERO
    runs.forEach { run ->
      when (type) {
        "PF" -> {
          totalEmployee = totalEmployee.add(run.pfEmployeeInr)
          totalEmployer = totalEmployer.add(run.pfEmployerInr)
        }

        "ESI" -> {
          totalEmployee = totalEmployee.add(run.esiEmployeeInr)
          totalEmployer = totalEmployer.add(run.esiEmployerInr)
        }

        "PT" -> {
          totalTax = totalTax.add(run.ptInr)
        }

        "TDS" -> {
          totalTax = totalTax.add(run.tdsInr)
        }
      }
    }
    totalEmployee = HrStatutoryPayrollCalculator.scale2(totalEmployee)
    totalEmployer = HrStatutoryPayrollCalculator.scale2(totalEmployer)
    totalTax = HrStatutoryPayrollCalculator.scale2(totalTax)
    val payload =
      objectMapper.writeValueAsString(
        linkedMapOf(
          "returnType" to type,
          "periodMonth" to dto.periodMonth,
          "periodYear" to dto.periodYear,
          "employeeCount" to employeeCount,
          "totalEmployeeInr" to totalEmployee,
          "totalEmployerInr" to totalEmployer,
          "totalTaxInr" to totalTax,
          "runs" to
            runs.map {
              linkedMapOf(
                "id" to it.id,
                "employeeId" to it.employeeId,
                "employeeName" to it.employeeName,
                "grossInr" to it.grossInr,
                "pfEmployeeInr" to it.pfEmployeeInr,
                "pfEmployerInr" to it.pfEmployerInr,
                "esiEmployeeInr" to it.esiEmployeeInr,
                "esiEmployerInr" to it.esiEmployerInr,
                "ptInr" to it.ptInr,
                "tdsInr" to it.tdsInr,
              )
            },
        ),
      )
    val saved =
      statutoryReturnRepository.save(
        StatutoryReturn(
          hospitalId = hospitalId,
          returnType = type,
          periodMonth = dto.periodMonth,
          periodYear = dto.periodYear,
          employeeCount = employeeCount,
          totalEmployeeInr = totalEmployee,
          totalEmployerInr = totalEmployer,
          totalTaxInr = totalTax,
          status = "GENERATED",
          payload = payload,
          generatedAt = Instant.now(),
        ).also { it.createdBy = actorId },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "hr.statutory_return_generated",
        occurredAt = Instant.now(),
        source = "hr-service",
        entityType = "statutory_return",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "returnType" to type,
            "periodMonth" to dto.periodMonth,
            "periodYear" to dto.periodYear,
            "employeeCount" to employeeCount,
            "totalEmployeeInr" to totalEmployee,
            "totalEmployerInr" to totalEmployer,
            "totalTaxInr" to totalTax,
          ),
        actorType = "user",
        actorId = actorId,
      ),
    )
    return StatutoryReturnView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listReturns(
    hospitalId: UUID,
    returnType: String?,
    periodMonth: Int?,
    periodYear: Int?,
  ): List<StatutoryReturnView> {
    val typeFilter = returnType?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
    return statutoryReturnRepository
      .findByHospitalIdOrderByGeneratedAtDesc(hospitalId)
      .filter { typeFilter == null || it.returnType == typeFilter }
      .filter { periodMonth == null || it.periodMonth == periodMonth }
      .filter { periodYear == null || it.periodYear == periodYear }
      .map(StatutoryReturnView::from)
  }

  @Transactional
  fun fileReturn(
    id: UUID,
    hospitalId: UUID,
    dto: StatutoryReturnFileDto,
    actorId: UUID?,
  ): StatutoryReturnView {
    val entity =
      statutoryReturnRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("STATUTORY_RETURN_NOT_FOUND")
    entity.status = "FILED"
    entity.fileReference =
      dto.fileReference
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.take(200)
    entity.filedAt = Instant.now()
    entity.updatedBy = actorId
    return StatutoryReturnView.from(statutoryReturnRepository.save(entity))
  }
}
