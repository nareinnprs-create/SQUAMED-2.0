package com.squamed.core.hr.service

import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.hr.api.BankTransferFileView
import com.squamed.core.hr.api.BankTransferRowView
import com.squamed.core.hr.api.EmployeeStatutoryProfileDto
import com.squamed.core.hr.api.EmployeeStatutoryProfileView
import com.squamed.core.hr.api.PayslipView
import com.squamed.core.hr.api.ProfessionalTaxSlabDto
import com.squamed.core.hr.api.ProfessionalTaxSlabView
import com.squamed.core.hr.api.StatutoryFilingView
import com.squamed.core.hr.domain.EmployeeStatutoryProfile
import com.squamed.core.hr.domain.PayrollLine
import com.squamed.core.hr.domain.PayrollRun
import com.squamed.core.hr.domain.ProfessionalTaxSlab
import com.squamed.core.hr.domain.StatutoryFiling
import com.squamed.core.hr.repository.ConsultantPayoutRepository
import com.squamed.core.hr.repository.ConsultantRepository
import com.squamed.core.hr.repository.EmployeeStatutoryProfileRepository
import com.squamed.core.hr.repository.PayrollLineRepository
import com.squamed.core.hr.repository.PayrollRunRepository
import com.squamed.core.hr.repository.ProfessionalTaxSlabRepository
import com.squamed.core.hr.repository.StatutoryFilingRepository
import com.squamed.core.masterdata.domain.Employee
import com.squamed.core.masterdata.repository.EmployeeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class HrPayrollStatutoryService(
  private val payrollRunRepository: PayrollRunRepository,
  private val payrollLineRepository: PayrollLineRepository,
  private val employeeRepository: EmployeeRepository,
  private val statutoryProfileRepository: EmployeeStatutoryProfileRepository,
  private val professionalTaxSlabRepository: ProfessionalTaxSlabRepository,
  private val statutoryFilingRepository: StatutoryFilingRepository,
  private val consultantRepository: ConsultantRepository,
  private val consultantPayoutRepository: ConsultantPayoutRepository,
  private val hospitalRepository: HospitalRepository,
) {
  private data class BankBuild(
    val fileName: String,
    val content: String,
    val rows: List<BankTransferRowView>,
    val totalAmount: BigDecimal,
    val completeCount: Int,
    val missingCount: Int,
  )

  private fun requireRun(
    runId: UUID,
    hospitalId: UUID,
  ): PayrollRun = payrollRunRepository.findByIdAndHospitalId(runId, hospitalId) ?: throw IllegalArgumentException("PAYROLL_RUN_NOT_FOUND")

  private fun employeeMaps(hospitalId: UUID): Map<UUID, Employee> = employeeRepository.findAll().filter { it.hospitalId == hospitalId }.associateBy { it.id!! }

  private fun employeeName(employee: Employee?): String? = employee?.let { "${it.firstName} ${it.lastName}".trim() }

  private fun profileMap(hospitalId: UUID): Map<UUID, EmployeeStatutoryProfile> =
    statutoryProfileRepository.findByHospitalId(hospitalId).associateBy { it.employeeId }

  private fun maskAccount(account: String?): String? {
    if (account.isNullOrBlank()) return null
    val trimmed = account.trim()
    return if (trimmed.length <= 4) "****" else "****" + trimmed.takeLast(4)
  }

  @Transactional(readOnly = true)
  fun profiles(hospitalId: UUID): List<EmployeeStatutoryProfileView> {
    val employees = employeeMaps(hospitalId)
    return statutoryProfileRepository.findByHospitalId(hospitalId).sortedBy { employees[it.employeeId]?.code ?: "" }.map { profile ->
      val emp = employees[profile.employeeId]
      EmployeeStatutoryProfileView.from(profile, employeeName(emp), emp?.code)
    }
  }

  @Transactional
  fun upsertProfile(
    hospitalId: UUID,
    dto: EmployeeStatutoryProfileDto,
    actorId: UUID?,
  ): EmployeeStatutoryProfileView {
    val employee = employeeRepository.findById(dto.employeeId).orElseThrow { IllegalArgumentException("EMPLOYEE_NOT_FOUND") }
    if (employee.hospitalId != hospitalId) throw IllegalArgumentException("EMPLOYEE_HOSPITAL_MISMATCH")
    val existing = statutoryProfileRepository.findByHospitalIdAndEmployeeId(hospitalId, dto.employeeId)
    val profile = existing ?: EmployeeStatutoryProfile(hospitalId = hospitalId, employeeId = dto.employeeId).also { it.createdBy = actorId }
    dto.state
      ?.trim()
      ?.uppercase()
      ?.takeIf { it.isNotEmpty() }
      ?.let { profile.state = it }
    dto.pfUan?.let { profile.pfUan = it.trim().ifEmpty { null } }
    dto.pfMember?.let { profile.pfMember = it }
    dto.pfExempt?.let { profile.pfExempt = it }
    dto.esiIpNumber?.let { profile.esiIpNumber = it.trim().ifEmpty { null } }
    dto.esiEligible?.let { profile.esiEligible = it }
    dto.pan?.let { profile.pan = it.trim().uppercase().ifEmpty { null } }
    dto.aadhaarLast4?.let { profile.aadhaarLast4 = it.trim().take(4).ifEmpty { null } }
    dto.bankAccountNumber?.let { profile.bankAccountNumber = it.trim().ifEmpty { null } }
    dto.bankIfsc?.let { profile.bankIfsc = it.trim().uppercase().ifEmpty { null } }
    dto.bankName?.let { profile.bankName = it.trim().ifEmpty { null } }
    dto.accountHolderName?.let { profile.accountHolderName = it.trim().ifEmpty { null } }
    dto.tds194jApplicable?.let { profile.tds194jApplicable = it }
    dto.tdsRate?.let {
      if (it.signum() < 0 || it > BigDecimal("100")) throw IllegalArgumentException("TDS_RATE_INVALID")
      profile.tdsRate = HrStatutoryMath.scale2(it)
    }
    dto.biometricId?.let { profile.biometricId = it.trim().ifEmpty { null } }
    dto.dateOfJoining?.let { profile.dateOfJoining = it }
    dto.exitDate?.let { profile.exitDate = it }
    profile.updatedBy = actorId
    return EmployeeStatutoryProfileView.from(statutoryProfileRepository.save(profile), employeeName(employee), employee.code)
  }

  @Transactional(readOnly = true)
  fun slabs(
    hospitalId: UUID,
    state: String?,
  ): List<ProfessionalTaxSlabView> {
    val stateFilter = state?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
    val custom = professionalTaxSlabRepository.findByHospitalIdOrderByStateAscMinAmountAsc(hospitalId)
    val global = professionalTaxSlabRepository.findByHospitalIdIsNullOrderByStateAscMinAmountAsc()
    val customStates = custom.map { it.state.uppercase() }.toSet()
    return (custom + global.filter { it.state.uppercase() !in customStates })
      .filter { stateFilter == null || it.state.equals(stateFilter, ignoreCase = true) }
      .sortedWith(compareBy<ProfessionalTaxSlab> { it.state }.thenBy { it.gender }.thenBy { it.minAmount })
      .map(ProfessionalTaxSlabView::from)
  }

  @Transactional
  fun createSlab(
    hospitalId: UUID,
    dto: ProfessionalTaxSlabDto,
    actorId: UUID?,
  ): ProfessionalTaxSlabView {
    val state =
      dto.state
        .trim()
        .uppercase()
        .takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("PT_STATE_REQUIRED")
    val min = dto.minAmount
    val max = dto.maxAmount
    if (min.signum() < 0) throw IllegalArgumentException("PT_SLAB_INVALID")
    if (max != null && max < min) throw IllegalArgumentException("PT_SLAB_INVALID")
    if (dto.monthlyPt.signum() < 0) throw IllegalArgumentException("PT_SLAB_INVALID")
    val gender =
      dto.gender
        ?.trim()
        ?.uppercase()
        ?.takeIf { it in setOf("ALL", "MALE", "FEMALE") } ?: "ALL"
    val saved =
      professionalTaxSlabRepository.save(
        ProfessionalTaxSlab(
          hospitalId = hospitalId,
          state = state,
          gender = gender,
          minAmount = HrStatutoryMath.scale2(min),
          maxAmount = max?.let { HrStatutoryMath.scale2(it) },
          monthlyPt = HrStatutoryMath.scale2(dto.monthlyPt),
          effectiveFrom = dto.effectiveFrom ?: LocalDate.of(2026, 4, 1),
          active = dto.active ?: true,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return ProfessionalTaxSlabView.from(saved)
  }

  private fun buildBankFile(
    run: PayrollRun,
    lines: List<PayrollLine>,
    employees: Map<UUID, Employee>,
    profiles: Map<UUID, EmployeeStatutoryProfile>,
  ): BankBuild {
    val rows =
      lines.map { line ->
        val employee = employees[line.employeeId]
        val profile = profiles[line.employeeId]
        val name = employee?.let { "${it.firstName} ${it.lastName}".trim() } ?: "Employee ${line.employeeId}"
        val account = profile?.bankAccountNumber?.trim()?.ifEmpty { null }
        val ifsc = profile?.bankIfsc?.trim()?.ifEmpty { null }
        val complete = account != null && ifsc != null
        BankTransferRowView(
          employeeId = line.employeeId,
          employeeCode = employee?.code ?: "",
          employeeName = name,
          accountNumber = account,
          ifsc = ifsc,
          bankName = profile?.bankName,
          pan = profile?.pan,
          amount = line.netPay,
          narration = "SALARY ${run.periodEnd.toString().substring(0, 7)} ${employee?.code ?: ""}".trim(),
          bankDetailsComplete = complete,
        )
      }
    val header =
      HrStatutoryMath.csvRow("Beneficiary Name", "Account Number", "IFSC", "Bank Name", "Amount", "Narration", "Employee Code", "PAN")
    val body =
      rows.joinToString("\r\n") {
        HrStatutoryMath.csvRow(it.employeeName, it.accountNumber, it.ifsc, it.bankName, it.amount, it.narration, it.employeeCode, it.pan)
      }
    val completeRows = rows.filter { it.bankDetailsComplete }
    val total = HrStatutoryMath.scale2(completeRows.fold(BigDecimal.ZERO) { acc, row -> acc.add(row.amount) })
    return BankBuild(
      fileName = "BANK_TRANSFER_${run.periodStart}_${run.periodEnd}.csv",
      content = header + "\r\n" + body,
      rows = rows,
      totalAmount = total,
      completeCount = completeRows.size,
      missingCount = rows.size - completeRows.size,
    )
  }

  @Transactional
  fun bankTransferFile(
    runId: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): BankTransferFileView {
    val run = requireRun(runId, hospitalId)
    val lines = payrollLineRepository.findByPayrollRunIdOrderByEmployeeIdAsc(runId)
    val employees = employeeMaps(hospitalId)
    val profiles = profileMap(hospitalId)
    val build = buildBankFile(run, lines, employees, profiles)
    val filing = saveFiling(hospitalId, run, "BANK_TRANSFER", build.fileName, build.content, build.rows.size, build.totalAmount, actorId)
    return BankTransferFileView(
      runId = runId,
      fileName = build.fileName,
      content = build.content,
      rows = build.rows,
      totalAmount = build.totalAmount,
      completeCount = build.completeCount,
      missingBankDetailsCount = build.missingCount,
      filingId = filing.id,
    )
  }

  private fun saveFiling(
    hospitalId: UUID,
    run: PayrollRun,
    type: String,
    fileName: String,
    content: String,
    count: Int,
    total: BigDecimal,
    actorId: UUID?,
  ): StatutoryFiling =
    statutoryFilingRepository.save(
      StatutoryFiling(
        hospitalId = hospitalId,
        payrollRunId = run.id,
        filingType = type,
        periodFrom = run.periodStart,
        periodTo = run.periodEnd,
        format = "CSV",
        fileName = fileName,
        content = content,
        employeeCount = count,
        totalAmount = HrStatutoryMath.scale2(total),
        status = "GENERATED",
        referenceNo = "$type-${run.periodEnd.toString().replace("-", "")}-${run.id.toString().take(8).uppercase()}",
        generatedBy = actorId,
        generatedAt = Instant.now(),
      ).also { it.createdBy = actorId },
    )

  @Transactional
  fun generateFiling(
    runId: UUID,
    hospitalId: UUID,
    filingType: String,
    actorId: UUID?,
  ): StatutoryFilingView {
    val run = requireRun(runId, hospitalId)
    val lines = payrollLineRepository.findByPayrollRunIdOrderByEmployeeIdAsc(runId)
    val employees = employeeMaps(hospitalId)
    val profiles = profileMap(hospitalId)
    val type = filingType.trim().uppercase()
    val month = run.periodEnd.toString().substring(0, 7)
    val (fileName, content, count, total) =
      when (type) {
        "PF_CHALLAN" -> {
          buildPfChallan(run, lines, employees, profiles, month)
        }

        "ESI_CHALLAN" -> {
          buildEsiChallan(run, lines, employees, profiles, month)
        }

        "PT_RETURN" -> {
          buildPtReturn(run, lines, profiles)
        }

        "TDS_194J" -> {
          buildTds194j(run, hospitalId, lines, employees, profiles)
        }

        "BANK_TRANSFER" -> {
          val build = buildBankFile(run, lines, employees, profiles)
          Quad(build.fileName, build.content, build.rows.size, build.totalAmount)
        }

        else -> {
          throw IllegalArgumentException("FILING_TYPE_INVALID")
        }
      }
    val saved = saveFiling(hospitalId, run, type, fileName, content, count, total, actorId)
    return StatutoryFilingView.from(saved)
  }

  private data class Quad(
    val fileName: String,
    val content: String,
    val count: Int,
    val total: BigDecimal,
  )

  private fun buildPfChallan(
    run: PayrollRun,
    lines: List<PayrollLine>,
    employees: Map<UUID, Employee>,
    profiles: Map<UUID, EmployeeStatutoryProfile>,
    month: String,
  ): Quad {
    val rows = lines.filter { it.pfEmployee.signum() > 0 || it.pfEmployer.signum() > 0 }
    val header = HrStatutoryMath.csvRow("UAN", "Member Name", "Employee Code", "Wage Month", "PF Wages", "Employee Share", "Employer Share", "Total")
    val body =
      rows.joinToString("\r\n") { line ->
        val employee = employees[line.employeeId]
        val profile = profiles[line.employeeId]
        val total = HrStatutoryMath.scale2(line.pfEmployee.add(line.pfEmployer))
        HrStatutoryMath.csvRow(
          profile?.pfUan,
          employeeName(employee),
          employee?.code,
          month,
          line.basic,
          line.pfEmployee,
          line.pfEmployer,
          total,
        )
      }
    val total = rows.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.pfEmployee).add(line.pfEmployer) }
    return Quad("PF_CHALLAN_${run.periodStart}_${run.periodEnd}.csv", header + "\r\n" + body, rows.size, total)
  }

  private fun buildEsiChallan(
    run: PayrollRun,
    lines: List<PayrollLine>,
    employees: Map<UUID, Employee>,
    profiles: Map<UUID, EmployeeStatutoryProfile>,
    month: String,
  ): Quad {
    val rows = lines.filter { it.esiEmployee.signum() > 0 || it.esiEmployer.signum() > 0 }
    val header =
      HrStatutoryMath.csvRow(
        "IP Number",
        "Insured Person Name",
        "Employee Code",
        "Wage Month",
        "Gross Wages",
        "Employee Contribution",
        "Employer Contribution",
        "Total",
      )
    val body =
      rows.joinToString("\r\n") { line ->
        val employee = employees[line.employeeId]
        val profile = profiles[line.employeeId]
        val total = HrStatutoryMath.scale2(line.esiEmployee.add(line.esiEmployer))
        HrStatutoryMath.csvRow(profile?.esiIpNumber, employeeName(employee), employee?.code, month, line.gross, line.esiEmployee, line.esiEmployer, total)
      }
    val total = rows.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.esiEmployee).add(line.esiEmployer) }
    return Quad("ESI_CHALLAN_${run.periodStart}_${run.periodEnd}.csv", header + "\r\n" + body, rows.size, total)
  }

  private fun buildPtReturn(
    run: PayrollRun,
    lines: List<PayrollLine>,
    profiles: Map<UUID, EmployeeStatutoryProfile>,
  ): Quad {
    val grouped =
      lines.groupBy {
        profiles[it.employeeId]
          ?.state
          ?.trim()
          ?.uppercase()
          ?.ifEmpty { null } ?: "DEFAULT"
      }
    val header = HrStatutoryMath.csvRow("State", "Employees", "Taxable Gross", "Professional Tax")
    val body =
      grouped.entries.sortedBy { it.key }.joinToString("\r\n") { (state, stateLines) ->
        val gross = stateLines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.gross) }
        val pt = stateLines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.professionalTax) }
        HrStatutoryMath.csvRow(state, stateLines.size, HrStatutoryMath.scale2(gross), HrStatutoryMath.scale2(pt))
      }
    val total = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.professionalTax) }
    return Quad("PT_RETURN_${run.periodStart}_${run.periodEnd}.csv", header + "\r\n" + body, lines.size, total)
  }

  private fun buildTds194j(
    run: PayrollRun,
    hospitalId: UUID,
    lines: List<PayrollLine>,
    employees: Map<UUID, Employee>,
    profiles: Map<UUID, EmployeeStatutoryProfile>,
  ): Quad {
    val header =
      HrStatutoryMath.csvRow(
        "Deductee Type",
        "Name",
        "PAN",
        "Section",
        "Amount Paid",
        "TDS Rate",
        "TDS Amount",
        "Period From",
        "Period To",
        "Reference",
      )
    val employeeRows = mutableListOf<List<Any?>>()
    lines.filter { it.tds.signum() > 0 }.forEach { line ->
      val employee = employees[line.employeeId]
      val profile = profiles[line.employeeId]
      val rate =
        if (line.gross.signum() > 0) {
          HrStatutoryMath.scale2(line.tds.multiply(BigDecimal("100")).divide(line.gross, 4, RoundingMode.HALF_UP))
        } else {
          BigDecimal.ZERO
        }
      employeeRows.add(
        listOf(
          "EMPLOYEE",
          employeeName(employee),
          profile?.pan,
          "194J",
          line.gross,
          rate,
          line.tds,
          run.periodStart.toString(),
          run.periodEnd.toString(),
          employee?.code ?: line.employeeId.toString(),
        ),
      )
    }
    val consultants = consultantRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).associateBy { it.id }
    val payoutRows = mutableListOf<List<Any?>>()
    consultantPayoutRepository
      .findByHospitalIdOrderByPeriodStartDesc(hospitalId)
      .filter { payout ->
        payout.tdsAmount.signum() > 0 &&
          !payout.periodStart.isAfter(run.periodEnd) &&
          !payout.periodEnd.isBefore(run.periodStart)
      }.forEach { payout ->
        val consultant = consultants[payout.consultantId]
        val amount = HrStatutoryMath.scale2(payout.sessionFeeTotal.add(payout.consultationShareAmount))
        payoutRows.add(
          listOf(
            "CONSULTANT",
            consultant?.doctorName,
            consultant?.pan,
            payout.tdsSection,
            amount,
            payout.tdsRate,
            payout.tdsAmount,
            payout.periodStart.toString(),
            payout.periodEnd.toString(),
            payout.invoiceRef ?: payout.id?.toString(),
          ),
        )
      }
    val allRows = employeeRows + payoutRows
    val body = allRows.joinToString("\r\n") { HrStatutoryMath.csvRow(*it.toTypedArray()) }
    val total = allRows.fold(BigDecimal.ZERO) { acc, row -> acc.add(row[6] as BigDecimal) }
    return Quad("TDS_194J_${run.periodStart}_${run.periodEnd}.csv", header + "\r\n" + body, allRows.size, total)
  }

  @Transactional(readOnly = true)
  fun filings(
    hospitalId: UUID,
    runId: UUID?,
    type: String?,
  ): List<StatutoryFilingView> {
    val typeFilter = type?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
    val rows =
      if (runId != null) {
        statutoryFilingRepository.findByHospitalIdAndPayrollRunIdOrderByGeneratedAtDesc(hospitalId, runId)
      } else {
        statutoryFilingRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId)
      }
    return rows.filter { typeFilter == null || it.filingType == typeFilter }.map(StatutoryFilingView::from)
  }

  @Transactional(readOnly = true)
  fun filing(
    id: UUID,
    hospitalId: UUID,
  ): StatutoryFilingView =
    StatutoryFilingView.from(
      statutoryFilingRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("STATUTORY_FILING_NOT_FOUND"),
    )

  @Transactional(readOnly = true)
  fun payslip(
    lineId: UUID,
    runId: UUID?,
    hospitalId: UUID,
  ): PayslipView {
    val line = payrollLineRepository.findById(lineId).orElseThrow { IllegalArgumentException("PAYROLL_LINE_NOT_FOUND") }
    if (line.hospitalId != hospitalId) throw IllegalArgumentException("PAYROLL_LINE_HOSPITAL_MISMATCH")
    if (runId != null && line.payrollRunId != runId) throw IllegalArgumentException("PAYROLL_LINE_RUN_MISMATCH")
    val run = requireRun(line.payrollRunId, hospitalId)
    val employee = employeeRepository.findById(line.employeeId).orElse(null)
    val profile = statutoryProfileRepository.findByHospitalIdAndEmployeeId(hospitalId, line.employeeId)
    val hospital = hospitalRepository.findById(hospitalId).orElse(null)
    return PayslipView(
      hospitalName = hospital?.name,
      hospitalAddress = listOfNotNull(hospital?.addressLine1, hospital?.addressLine2).joinToString(", ").ifEmpty { null },
      hospitalCity = hospital?.city,
      hospitalRegion = hospital?.region,
      hospitalPhone = hospital?.phone,
      hospitalEmail = hospital?.email,
      hospitalLicense = hospital?.licenseNumber,
      runId = run.id!!,
      periodStart = run.periodStart,
      periodEnd = run.periodEnd,
      runStatus = run.status,
      lineId = line.id,
      employeeId = line.employeeId,
      employeeCode = employee?.code,
      employeeName = employeeName(employee),
      designation = employee?.designation,
      department = employee?.department,
      dateOfJoining = profile?.dateOfJoining,
      pan = profile?.pan,
      uan = profile?.pfUan,
      esiIpNumber = profile?.esiIpNumber,
      bankAccountMasked = maskAccount(profile?.bankAccountNumber),
      bankName = profile?.bankName,
      bankIfsc = profile?.bankIfsc,
      daysPresent = line.daysPresent,
      daysAbsent = line.daysAbsent,
      basic = line.basic,
      allowances = line.allowances,
      gross = line.gross,
      pfEmployee = line.pfEmployee,
      pfEmployer = line.pfEmployer,
      esiEmployee = line.esiEmployee,
      esiEmployer = line.esiEmployer,
      professionalTax = line.professionalTax,
      tds = line.tds,
      otherDeductions = line.otherDeductions,
      totalDeductions = line.totalDeductions,
      netPay = line.netPay,
    )
  }
}
