package com.squamed.core.hr.service

import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.hospitalconfig.repository.WardRepository
import com.squamed.core.hr.api.BiometricDeviceDto
import com.squamed.core.hr.api.BiometricDeviceView
import com.squamed.core.hr.api.BiometricEnrollmentDto
import com.squamed.core.hr.api.BiometricEnrollmentView
import com.squamed.core.hr.api.BiometricPunchDto
import com.squamed.core.hr.api.BiometricPunchView
import com.squamed.core.hr.api.BiometricSyncRequestDto
import com.squamed.core.hr.api.BiometricSyncResultView
import com.squamed.core.hr.api.CoverageRowView
import com.squamed.core.hr.api.ExitClearanceCertificateView
import com.squamed.core.hr.api.ExitClearanceCompleteDto
import com.squamed.core.hr.api.ExitClearanceCreateDto
import com.squamed.core.hr.api.ExitClearanceItemUpdateDto
import com.squamed.core.hr.api.ExitClearanceItemView
import com.squamed.core.hr.api.ExitClearanceView
import com.squamed.core.hr.api.IndemnityInsuranceDto
import com.squamed.core.hr.api.IndemnityInsuranceView
import com.squamed.core.hr.api.StaffHealthCheckDto
import com.squamed.core.hr.api.StaffHealthCheckView
import com.squamed.core.hr.api.StaffImmunizationDto
import com.squamed.core.hr.api.StaffImmunizationView
import com.squamed.core.hr.domain.BiometricDevice
import com.squamed.core.hr.domain.BiometricEnrollment
import com.squamed.core.hr.domain.ExitClearance
import com.squamed.core.hr.domain.ExitClearanceItem
import com.squamed.core.hr.domain.IndemnityInsurance
import com.squamed.core.hr.domain.StaffHealthCheck
import com.squamed.core.hr.domain.StaffImmunization
import com.squamed.core.hr.repository.AttendanceRepository
import com.squamed.core.hr.repository.BiometricDeviceRepository
import com.squamed.core.hr.repository.BiometricEnrollmentRepository
import com.squamed.core.hr.repository.EmployeeStatutoryProfileRepository
import com.squamed.core.hr.repository.ExitClearanceItemRepository
import com.squamed.core.hr.repository.ExitClearanceRepository
import com.squamed.core.hr.repository.IndemnityInsuranceRepository
import com.squamed.core.hr.repository.ShiftRepository
import com.squamed.core.hr.repository.StaffHealthCheckRepository
import com.squamed.core.hr.repository.StaffImmunizationRepository
import com.squamed.core.masterdata.domain.Employee
import com.squamed.core.masterdata.repository.EmployeeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class HrBiometricComplianceService(
  private val deviceRepository: BiometricDeviceRepository,
  private val enrollmentRepository: BiometricEnrollmentRepository,
  private val employeeRepository: EmployeeRepository,
  private val attendanceRepository: AttendanceRepository,
  private val shiftRepository: ShiftRepository,
  private val wardRepository: WardRepository,
  private val statutoryProfileRepository: EmployeeStatutoryProfileRepository,
  private val healthCheckRepository: StaffHealthCheckRepository,
  private val immunizationRepository: StaffImmunizationRepository,
  private val indemnityRepository: IndemnityInsuranceRepository,
  private val exitClearanceRepository: ExitClearanceRepository,
  private val exitItemRepository: ExitClearanceItemRepository,
  private val hospitalRepository: HospitalRepository,
  private val hrDepthService: HrDepthService,
) {
  private val defaultExitItems =
    listOf(
      "Ward / Nursing" to "Ward handover, patient records and nursing items",
      "Pharmacy" to "Pharmacy dues, keys and controlled-drug custody",
      "Billing / Finance" to "Billing dues, advances and full-and-final settlement",
      "IT & Access" to "EMR login, email, VPN and access card revocation",
      "HR Records" to "ID card, files, training records and exit interview",
      "Biomedical / Equipment" to "Equipment, instruments and calibration handover",
      "Library / Knowledge" to "Books, manuals and knowledge resources",
      "Administration" to "Department clearance and property return",
    )

  private fun employeeMaps(hospitalId: UUID): Map<UUID, Employee> = employeeRepository.findAll().filter { it.hospitalId == hospitalId }.associateBy { it.id!! }

  private fun requireEmployee(
    hospitalId: UUID,
    employeeId: UUID,
  ): Employee {
    val employee = employeeRepository.findById(employeeId).orElseThrow { IllegalArgumentException("EMPLOYEE_NOT_FOUND") }
    if (employee.hospitalId != hospitalId) throw IllegalArgumentException("EMPLOYEE_HOSPITAL_MISMATCH")
    return employee
  }

  private fun employeeName(employee: Employee?): String? = employee?.let { "${it.firstName} ${it.lastName}".trim() }

  // ---- biometric devices / enrolment / sync ----
  @Transactional(readOnly = true)
  fun devices(hospitalId: UUID): List<BiometricDeviceView> = deviceRepository.findByHospitalIdOrderByDeviceCodeAsc(hospitalId).map(BiometricDeviceView::from)

  @Transactional
  fun createDevice(
    hospitalId: UUID,
    dto: BiometricDeviceDto,
    actorId: UUID?,
  ): BiometricDeviceView {
    val code =
      dto.deviceCode
        ?.trim()
        ?.uppercase()
        ?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("DEVICE_CODE_REQUIRED")
    val name = dto.name?.trim()?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("DEVICE_NAME_REQUIRED")
    if (deviceRepository.findByHospitalIdAndDeviceCode(hospitalId, code) != null) throw IllegalStateException("DEVICE_CODE_EXISTS")
    if (dto.port != null && dto.port !in 1..65535) throw IllegalArgumentException("DEVICE_PORT_INVALID")
    if ((dto.syncIntervalMinutes ?: 15) <= 0) throw IllegalArgumentException("DEVICE_SYNC_INTERVAL_INVALID")
    val saved =
      deviceRepository.save(
        BiometricDevice(
          hospitalId = hospitalId,
          deviceCode = code,
          name = name,
          vendor = dto.vendor?.trim()?.ifEmpty { null },
          model = dto.model?.trim()?.ifEmpty { null },
          serialNumber = dto.serialNumber?.trim()?.ifEmpty { null },
          ipAddress = dto.ipAddress?.trim()?.ifEmpty { null },
          port = dto.port,
          protocol =
            dto.protocol
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "PUSH_API",
          apiKey = dto.apiKey?.trim()?.ifEmpty { null },
          location = dto.location?.trim()?.ifEmpty { null },
          wardId = dto.wardId,
          syncIntervalMinutes = dto.syncIntervalMinutes ?: 15,
          directionMode =
            dto.directionMode
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "BOTH",
          active = dto.active ?: true,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return BiometricDeviceView.from(saved)
  }

  @Transactional
  fun updateDevice(
    id: UUID,
    hospitalId: UUID,
    dto: BiometricDeviceDto,
    actorId: UUID?,
  ): BiometricDeviceView {
    val device = deviceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("DEVICE_NOT_FOUND")
    dto.deviceCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.let { code ->
      val existing = deviceRepository.findByHospitalIdAndDeviceCode(hospitalId, code)
      if (existing != null && existing.id != id) throw IllegalStateException("DEVICE_CODE_EXISTS")
      device.deviceCode = code
    }
    dto.name
      ?.trim()
      ?.takeIf { it.isNotEmpty() }
      ?.let { device.name = it }
    dto.vendor?.let { device.vendor = it.trim().ifEmpty { null } }
    dto.model?.let { device.model = it.trim().ifEmpty { null } }
    dto.serialNumber?.let { device.serialNumber = it.trim().ifEmpty { null } }
    dto.ipAddress?.let { device.ipAddress = it.trim().ifEmpty { null } }
    dto.port?.let {
      if (it !in 1..65535) throw IllegalArgumentException("DEVICE_PORT_INVALID")
      device.port = it
    }
    dto.protocol
      ?.trim()
      ?.uppercase()
      ?.takeIf { it.isNotEmpty() }
      ?.let { device.protocol = it }
    dto.apiKey?.let { device.apiKey = it.trim().ifEmpty { null } }
    dto.location?.let { device.location = it.trim().ifEmpty { null } }
    dto.wardId?.let { device.wardId = it }
    dto.syncIntervalMinutes?.let {
      if (it <= 0) throw IllegalArgumentException("DEVICE_SYNC_INTERVAL_INVALID")
      device.syncIntervalMinutes = it
    }
    dto.directionMode
      ?.trim()
      ?.uppercase()
      ?.takeIf { it.isNotEmpty() }
      ?.let { device.directionMode = it }
    dto.active?.let { device.active = it }
    dto.notes?.let { device.notes = it }
    device.updatedBy = actorId
    return BiometricDeviceView.from(deviceRepository.save(device))
  }

  @Transactional(readOnly = true)
  fun enrollments(hospitalId: UUID): List<BiometricEnrollmentView> {
    val employees = employeeMaps(hospitalId)
    return enrollmentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map { enrollment ->
      BiometricEnrollmentView.from(enrollment, employeeName(employees[enrollment.employeeId]))
    }
  }

  @Transactional
  fun createEnrollment(
    hospitalId: UUID,
    dto: BiometricEnrollmentDto,
    actorId: UUID?,
  ): BiometricEnrollmentView {
    val employee = requireEmployee(hospitalId, dto.employeeId)
    val biometricId = dto.biometricId.trim().takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("BIOMETRIC_ID_REQUIRED")
    val duplicate =
      enrollmentRepository.findByHospitalIdAndBiometricIdAndActiveTrue(hospitalId, biometricId).any { it.employeeId != dto.employeeId }
    if (duplicate) throw IllegalStateException("BIOMETRIC_ID_ALREADY_ENROLLED")
    dto.deviceId?.let { deviceId ->
      deviceRepository.findByIdAndHospitalId(deviceId, hospitalId) ?: throw IllegalArgumentException("DEVICE_NOT_FOUND")
    }
    val saved =
      enrollmentRepository.save(
        BiometricEnrollment(
          hospitalId = hospitalId,
          employeeId = dto.employeeId,
          biometricId = biometricId,
          deviceId = dto.deviceId,
          fingerLabel = dto.fingerLabel?.trim()?.ifEmpty { null },
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return BiometricEnrollmentView.from(saved, employeeName(employee))
  }

  @Transactional
  fun syncDevice(
    deviceId: UUID,
    hospitalId: UUID,
    dto: BiometricSyncRequestDto,
    actorId: UUID?,
  ): BiometricSyncResultView {
    val device = deviceRepository.findByIdAndHospitalId(deviceId, hospitalId) ?: throw IllegalArgumentException("DEVICE_NOT_FOUND")
    if (!device.active) throw IllegalStateException("DEVICE_INACTIVE")
    val processed = mutableListOf<BiometricPunchView>()
    val errors = mutableListOf<String>()
    var maxPunchAt: Instant? = null
    dto.punches.forEachIndexed { index, punch ->
      val employeeId =
        punch.employeeId
          ?: punch.biometricId?.trim()?.takeIf { it.isNotEmpty() }?.let { bioId ->
            enrollmentRepository.findByHospitalIdAndBiometricIdAndActiveTrue(hospitalId, bioId).firstOrNull()?.employeeId
              ?: statutoryProfileRepository.findByHospitalIdAndBiometricId(hospitalId, bioId)?.employeeId
          }
      if (employeeId == null) {
        errors.add("Punch #${index + 1}: employee or enrolled biometric id not found")
        return@forEachIndexed
      }
      try {
        val view =
          hrDepthService.ingestBiometricPunch(
            hospitalId,
            BiometricPunchDto(
              deviceId = device.deviceCode,
              employeeId = employeeId,
              biometricId = punch.biometricId,
              punchedAt = punch.punchedAt,
              direction = punch.direction,
              rawPayload = punch.rawPayload,
              notes = punch.notes,
            ),
            actorId,
          )
        processed.add(view)
        val at = punch.punchedAt ?: Instant.now()
        val currentMax = maxPunchAt
        if (currentMax == null || at.isAfter(currentMax)) maxPunchAt = at
      } catch (e: IllegalArgumentException) {
        errors.add("Punch #${index + 1}: ${e.message}")
      } catch (e: IllegalStateException) {
        errors.add("Punch #${index + 1}: ${e.message}")
      }
    }
    val now = Instant.now()
    device.lastSyncAt = now
    val latest = maxPunchAt
    val previousPunch = device.lastPunchAt
    if (latest != null && (previousPunch == null || latest.isAfter(previousPunch))) {
      device.lastPunchAt = latest
    }
    device.lastSyncStatus =
      if (errors.isEmpty()) {
        "SYNCED"
      } else if (processed.isNotEmpty()) {
        "PARTIAL"
      } else {
        "FAILED"
      }
    device.updatedBy = actorId
    deviceRepository.save(device)
    return BiometricSyncResultView(
      deviceId = device.id,
      deviceCode = device.deviceCode,
      received = dto.punches.size,
      processed = processed.size,
      skipped = dto.punches.size - processed.size,
      punches = processed,
      errors = errors,
      syncedAt = now,
    )
  }

  // ---- roster / attendance / ward coverage ----
  @Transactional(readOnly = true)
  fun coverage(
    hospitalId: UUID,
    from: LocalDate,
    to: LocalDate,
    wardId: UUID?,
  ): List<CoverageRowView> {
    if (to.isBefore(from)) throw IllegalArgumentException("COVERAGE_RANGE_INVALID")
    if (ChronoUnit.DAYS.between(from, to) > 62) throw IllegalArgumentException("COVERAGE_RANGE_TOO_LONG")
    val shifts =
      shiftRepository
        .findByHospitalIdAndShiftDateBetweenOrderByShiftDateAscShiftCodeAsc(hospitalId, from, to)
        .filter { wardId == null || it.wardId == wardId }
    val attendance = attendanceRepository.findByHospitalIdAndWorkDateBetween(hospitalId, from, to)
    val attendanceByEmployeeDate = attendance.associateBy { it.employeeId to it.workDate }
    val wards = wardRepository.findByHospitalId(hospitalId).associateBy { it.id }
    val grouped = shifts.groupBy { Triple(it.shiftDate, it.wardId, it.role.uppercase()) }
    return grouped.entries
      .sortedWith(compareBy({ it.key.first }, { wards[it.key.second]?.name ?: "" }, { it.key.third }))
      .map { (key, group) ->
        val (date, ward, role) = key
        val scheduledEmployees = group.map { it.employeeId }.distinct()
        val present =
          scheduledEmployees.count { employeeId ->
            val status = attendanceByEmployeeDate[employeeId to date]?.status?.uppercase()
            status == "PRESENT" || status == "HALF_DAY"
          }
        val leave =
          scheduledEmployees.count { employeeId ->
            attendanceByEmployeeDate[employeeId to date]?.status?.uppercase() == "LEAVE"
          }
        val absent = (scheduledEmployees.size - present - leave).coerceAtLeast(0)
        val pct =
          if (scheduledEmployees.isEmpty()) {
            null
          } else {
            BigDecimal.valueOf(present.toLong() * 100).divide(BigDecimal.valueOf(scheduledEmployees.size.toLong()), 1, RoundingMode.HALF_UP).toDouble()
          }
        val status =
          when {
            scheduledEmployees.isEmpty() -> "NO_ROSTER"
            (pct ?: 0.0) >= 80.0 -> "COVERED"
            else -> "UNDERSTAFFED"
          }
        CoverageRowView(
          workDate = date,
          wardId = ward,
          wardName = ward?.let { wards[it]?.name } ?: if (ward == null) "Unassigned" else null,
          role = role,
          scheduled = scheduledEmployees.size,
          present = present,
          leave = leave,
          absent = absent,
          coveragePct = pct,
          status = status,
        )
      }
  }

  // ---- staff health / immunization ----
  @Transactional(readOnly = true)
  fun healthChecks(hospitalId: UUID): List<StaffHealthCheckView> {
    val employees = employeeMaps(hospitalId)
    return healthCheckRepository.findByHospitalIdOrderByCheckedOnDesc(hospitalId).map { check ->
      val emp = employees[check.employeeId]
      StaffHealthCheckView.from(check, employeeName(emp), emp?.code)
    }
  }

  @Transactional
  fun createHealthCheck(
    hospitalId: UUID,
    dto: StaffHealthCheckDto,
    actorId: UUID?,
  ): StaffHealthCheckView {
    val employee = requireEmployee(hospitalId, dto.employeeId)
    val saved =
      healthCheckRepository.save(
        StaffHealthCheck(
          hospitalId = hospitalId,
          employeeId = dto.employeeId,
          checkType =
            dto.checkType
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "ANNUAL_MEDICAL",
          checkedOn = dto.checkedOn,
          validUntil = dto.validUntil,
          fitnessStatus =
            dto.fitnessStatus
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "FIT",
          findings = dto.findings,
          doctorName = dto.doctorName?.trim()?.ifEmpty { null },
          facility = dto.facility?.trim()?.ifEmpty { null },
          certificateRef = dto.certificateRef?.trim()?.ifEmpty { null },
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return StaffHealthCheckView.from(saved, employeeName(employee), employee.code)
  }

  @Transactional(readOnly = true)
  fun immunizations(hospitalId: UUID): List<StaffImmunizationView> {
    val employees = employeeMaps(hospitalId)
    return immunizationRepository.findByHospitalIdOrderByNextDueOnAsc(hospitalId).map { imm ->
      val emp = employees[imm.employeeId]
      StaffImmunizationView.from(imm, employeeName(emp), emp?.code)
    }
  }

  @Transactional
  fun createImmunization(
    hospitalId: UUID,
    dto: StaffImmunizationDto,
    actorId: UUID?,
  ): StaffImmunizationView {
    val employee = requireEmployee(hospitalId, dto.employeeId)
    val vaccine = dto.vaccineName.trim().takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("VACCINE_NAME_REQUIRED")
    if ((dto.doseNumber ?: 1) <= 0) throw IllegalArgumentException("VACCINE_DOSE_INVALID")
    val saved =
      immunizationRepository.save(
        StaffImmunization(
          hospitalId = hospitalId,
          employeeId = dto.employeeId,
          vaccineName = vaccine,
          doseNumber = dto.doseNumber ?: 1,
          administeredOn = dto.administeredOn,
          nextDueOn = dto.nextDueOn,
          batchNumber = dto.batchNumber?.trim()?.ifEmpty { null },
          administeredBy = dto.administeredBy?.trim()?.ifEmpty { null },
          facility = dto.facility?.trim()?.ifEmpty { null },
          certificateRef = dto.certificateRef?.trim()?.ifEmpty { null },
          status =
            dto.status
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "COMPLETED",
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return StaffImmunizationView.from(saved, employeeName(employee), employee.code)
  }

  // ---- indemnity insurance ----
  @Transactional(readOnly = true)
  fun indemnityPolicies(hospitalId: UUID): List<IndemnityInsuranceView> {
    val employees = employeeMaps(hospitalId)
    return indemnityRepository.findByHospitalIdOrderByCoverageEndAsc(hospitalId).map { policy ->
      val emp = employees[policy.employeeId]
      IndemnityInsuranceView.from(policy, employeeName(emp), emp?.code)
    }
  }

  @Transactional
  fun createIndemnityPolicy(
    hospitalId: UUID,
    dto: IndemnityInsuranceDto,
    actorId: UUID?,
  ): IndemnityInsuranceView {
    val employee = requireEmployee(hospitalId, dto.employeeId)
    val policyNumber = dto.policyNumber.trim().takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("POLICY_NUMBER_REQUIRED")
    val insurer = dto.insurer.trim().takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("INSURER_REQUIRED")
    if (dto.coverageEnd.isBefore(dto.coverageStart)) throw IllegalArgumentException("COVERAGE_DATES_INVALID")
    if ((dto.sumInsured ?: BigDecimal.ZERO).signum() < 0 || (dto.premiumAmount ?: BigDecimal.ZERO).signum() < 0) {
      throw IllegalArgumentException("INDEMNITY_AMOUNT_INVALID")
    }
    val saved =
      indemnityRepository.save(
        IndemnityInsurance(
          hospitalId = hospitalId,
          employeeId = dto.employeeId,
          policyNumber = policyNumber,
          insurer = insurer,
          policyType =
            dto.policyType
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "PROFESSIONAL_INDEMNITY",
          sumInsured = HrStatutoryMath.scale2(dto.sumInsured ?: BigDecimal.ZERO),
          premiumAmount = HrStatutoryMath.scale2(dto.premiumAmount ?: BigDecimal.ZERO),
          coverageStart = dto.coverageStart,
          coverageEnd = dto.coverageEnd,
          status =
            dto.status
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "ACTIVE",
          certificateRef = dto.certificateRef?.trim()?.ifEmpty { null },
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return IndemnityInsuranceView.from(saved, employeeName(employee), employee.code)
  }

  // ---- exit clearance ----
  private fun clearanceView(clearance: ExitClearance): ExitClearanceView {
    val employee = employeeRepository.findById(clearance.employeeId).orElse(null)
    val items = exitItemRepository.findByHospitalIdAndExitClearanceIdOrderByDepartmentAsc(clearance.hospitalId, clearance.id!!).map(ExitClearanceItemView::from)
    return ExitClearanceView.from(
      clearance,
      employeeName(employee),
      employee?.code,
      employee?.designation,
      employee?.department,
      items,
    )
  }

  @Transactional(readOnly = true)
  fun exitClearances(hospitalId: UUID): List<ExitClearanceView> = exitClearanceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map(::clearanceView)

  @Transactional(readOnly = true)
  fun exitClearance(
    id: UUID,
    hospitalId: UUID,
  ): ExitClearanceView =
    clearanceView(exitClearanceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("EXIT_CLEARANCE_NOT_FOUND"))

  @Transactional
  fun createExitClearance(
    hospitalId: UUID,
    dto: ExitClearanceCreateDto,
    actorId: UUID?,
  ): ExitClearanceView {
    val employee = requireEmployee(hospitalId, dto.employeeId)
    if (dto.resignationDate != null && dto.lastWorkingDate != null && dto.lastWorkingDate.isBefore(dto.resignationDate)) {
      throw IllegalArgumentException("EXIT_DATES_INVALID")
    }
    val clearance =
      exitClearanceRepository.save(
        ExitClearance(
          hospitalId = hospitalId,
          employeeId = dto.employeeId,
          resignationDate = dto.resignationDate,
          lastWorkingDate = dto.lastWorkingDate,
          reason = dto.reason,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    defaultExitItems.forEach { (department, itemName) ->
      exitItemRepository.save(
        ExitClearanceItem(
          hospitalId = hospitalId,
          exitClearanceId = clearance.id!!,
          department = department,
          itemName = itemName,
          mandatory = true,
        ).also { it.createdBy = actorId },
      )
    }
    val view = clearanceView(clearance)
    return view.copy(employeeName = view.employeeName ?: employeeName(employee), employeeCode = view.employeeCode ?: employee.code)
  }

  @Transactional
  fun updateExitItem(
    clearanceId: UUID,
    itemId: UUID,
    hospitalId: UUID,
    dto: ExitClearanceItemUpdateDto,
    actorId: UUID?,
  ): ExitClearanceView {
    val clearance = exitClearanceRepository.findByIdAndHospitalId(clearanceId, hospitalId) ?: throw IllegalArgumentException("EXIT_CLEARANCE_NOT_FOUND")
    if (clearance.status == "COMPLETED") throw IllegalStateException("EXIT_CLEARANCE_ALREADY_COMPLETED")
    val item =
      exitItemRepository.findByIdAndHospitalId(itemId, hospitalId)?.takeIf { it.exitClearanceId == clearanceId }
        ?: throw IllegalArgumentException("EXIT_CLEARANCE_ITEM_NOT_FOUND")
    item.cleared = dto.cleared
    item.clearedBy = if (dto.cleared) actorId else null
    item.clearedAt = if (dto.cleared) Instant.now() else null
    dto.remarks?.let { item.remarks = it }
    item.updatedBy = actorId
    exitItemRepository.save(item)
    val all = exitItemRepository.findByHospitalIdAndExitClearanceIdOrderByDepartmentAsc(hospitalId, clearanceId)
    clearance.status = if (all.isNotEmpty() && all.all { it.cleared }) "CLEARED" else "IN_PROGRESS"
    clearance.updatedBy = actorId
    exitClearanceRepository.save(clearance)
    return clearanceView(clearance)
  }

  @Transactional
  fun completeExitClearance(
    id: UUID,
    hospitalId: UUID,
    dto: ExitClearanceCompleteDto,
    actorId: UUID?,
  ): ExitClearanceView {
    val clearance = exitClearanceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("EXIT_CLEARANCE_NOT_FOUND")
    if (clearance.status == "COMPLETED") throw IllegalStateException("EXIT_CLEARANCE_ALREADY_COMPLETED")
    val items = exitItemRepository.findByHospitalIdAndExitClearanceIdOrderByDepartmentAsc(hospitalId, id)
    if (items.any { it.mandatory && !it.cleared }) throw IllegalStateException("EXIT_CLEARANCE_INCOMPLETE")
    dto.fullAndFinalAmount?.let {
      if (it.signum() < 0) throw IllegalArgumentException("FULL_AND_FINAL_AMOUNT_INVALID")
      clearance.fullAndFinalAmount = HrStatutoryMath.scale2(it)
    }
    dto.notes?.let { clearance.notes = it }
    clearance.status = "COMPLETED"
    clearance.completedBy = actorId
    clearance.completedAt = Instant.now()
    clearance.updatedBy = actorId
    val saved = exitClearanceRepository.save(clearance)
    statutoryProfileRepository.findByHospitalIdAndEmployeeId(hospitalId, clearance.employeeId)?.let { profile ->
      profile.exitDate = clearance.lastWorkingDate ?: LocalDate.now()
      profile.updatedBy = actorId
      statutoryProfileRepository.save(profile)
    }
    return clearanceView(saved)
  }

  @Transactional(readOnly = true)
  fun exitClearanceCertificate(
    id: UUID,
    hospitalId: UUID,
  ): ExitClearanceCertificateView {
    val clearance = exitClearanceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("EXIT_CLEARANCE_NOT_FOUND")
    val hospital = hospitalRepository.findById(hospitalId).orElse(null)
    return ExitClearanceCertificateView(hospitalName = hospital?.name, clearance = clearanceView(clearance))
  }
}
