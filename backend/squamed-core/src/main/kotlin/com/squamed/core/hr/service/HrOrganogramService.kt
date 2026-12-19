package com.squamed.core.hr.service

import com.squamed.core.hr.api.OrganogramAssignDto
import com.squamed.core.hr.api.OrganogramSeatDto
import com.squamed.core.hr.api.OrganogramSeatView
import com.squamed.core.hr.api.RoleOptionView
import com.squamed.core.hr.domain.OrganogramAssignment
import com.squamed.core.hr.domain.OrganogramSeat
import com.squamed.core.hr.repository.OrganogramAssignmentRepository
import com.squamed.core.hr.repository.OrganogramSeatRepository
import com.squamed.core.identity.repository.RoleRepository
import com.squamed.core.masterdata.repository.EmployeeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID

@Service
class HrOrganogramService(
  private val seatRepository: OrganogramSeatRepository,
  private val assignmentRepository: OrganogramAssignmentRepository,
  private val employeeRepository: EmployeeRepository,
  private val roleRepository: RoleRepository,
) {
  private data class DefaultSeat(
    val code: String,
    val title: String,
    val department: String,
    val cadre: String,
    val roleName: String,
    val reportsToCode: String?,
    val levelNo: Int,
    val employmentType: String,
    val headcount: Int,
    val nabhRequired: Boolean,
    val criticalRole: Boolean,
  )

  private val defaultTemplate =
    listOf(
      DefaultSeat("HOSP_CEO", "Chief Executive Officer", "Executive", "EXECUTIVE", "CEO", null, 1, "FULL_TIME", 1, true, true),
      DefaultSeat("CMO", "Chief Medical Officer", "Medical Administration", "CLINICAL", "CMO", "HOSP_CEO", 2, "FULL_TIME", 1, true, true),
      DefaultSeat("COO", "Chief Operating Officer", "Operations", "ADMIN", "COO", "HOSP_CEO", 2, "FULL_TIME", 1, true, true),
      DefaultSeat("CFO", "Chief Financial Officer", "Finance", "ADMIN", "CFO", "HOSP_CEO", 2, "FULL_TIME", 1, true, true),
      DefaultSeat("HR_HEAD", "HR Manager", "Human Resources", "ADMIN", "HR_ADMIN", "HOSP_CEO", 2, "FULL_TIME", 1, true, true),
      DefaultSeat("NURSING_SUPERINTENDENT", "Nursing Superintendent", "Nursing", "NURSING", "NURSE", "CMO", 2, "FULL_TIME", 1, true, true),
      DefaultSeat("QUALITY_HEAD", "Quality Manager", "Quality", "QUALITY", "QMS_OFFICER", "CMO", 2, "FULL_TIME", 1, true, true),
      DefaultSeat("NABH_COORDINATOR", "NABH Coordinator", "Quality", "QUALITY", "NABH_COORDINATOR", "QUALITY_HEAD", 3, "FULL_TIME", 1, true, true),
      DefaultSeat("DPO", "Data Protection Officer", "Compliance", "QUALITY", "DPO", "HOSP_CEO", 2, "FULL_TIME", 1, true, true),
      DefaultSeat(
        "INFECTION_CONTROL_NURSE",
        "Infection Control Nurse",
        "Infection Control",
        "NURSING",
        "INFECTION_CONTROL_NURSE",
        "QUALITY_HEAD",
        3,
        "FULL_TIME",
        2,
        true,
        true,
      ),
      DefaultSeat("MRD_OFFICER", "Medical Records Officer", "Medical Records", "ADMIN", "MRD_OFFICER", "COO", 3, "FULL_TIME", 2, true, false),
      DefaultSeat("TPA_INSURANCE_DESK", "TPA & Insurance Desk", "Insurance", "ADMIN", "TPA_INSURANCE_DESK", "CFO", 3, "FULL_TIME", 2, false, false),
      DefaultSeat(
        "ADMISSION_DISCHARGE_DESK",
        "Admission & Discharge Desk",
        "Front Office",
        "ADMIN",
        "ADMISSION_DISCHARGE_DESK",
        "COO",
        3,
        "FULL_TIME",
        3,
        false,
        false,
      ),
      DefaultSeat("FRONT_OFFICE", "Receptionist", "Front Office", "ADMIN", "RECEPTIONIST", "COO", 3, "FULL_TIME", 4, false, false),
      DefaultSeat("BILLING_SUPERVISOR", "Billing Supervisor", "Billing", "ADMIN", "BILLING_SUPERVISOR", "CFO", 3, "FULL_TIME", 2, false, false),
      DefaultSeat("CONSULTANT_HEAD", "Visiting Consultant", "Medical Services", "CLINICAL", "VISITING_CONSULTANT", "CMO", 3, "VISITING", 6, true, true),
      DefaultSeat("RMO", "Resident Medical Officer / Duty Doctor", "Medical Services", "CLINICAL", "RMO", "CMO", 3, "FULL_TIME", 4, true, true),
      DefaultSeat("RESIDENT_DOCTOR", "Resident / Junior Doctor", "Medical Services", "CLINICAL", "RESIDENT_DOCTOR", "RMO", 4, "FULL_TIME", 8, false, false),
      DefaultSeat("DOCTOR", "Consultant Doctor", "Medical Services", "CLINICAL", "DOCTOR", "CMO", 3, "FULL_TIME", 8, true, true),
      DefaultSeat("SURGEON", "Surgeon", "Surgery", "CLINICAL", "SURGEON", "CMO", 3, "FULL_TIME", 4, true, true),
      DefaultSeat("ANAESTHESIOLOGIST", "Anaesthesiologist", "Anaesthesia", "CLINICAL", "ANAESTHESIOLOGIST", "CMO", 3, "FULL_TIME", 4, true, true),
      DefaultSeat("OT_TECHNICIAN", "OT Technician", "Surgery", "ALLIED", "OT_TECHNICIAN", "CMO", 4, "FULL_TIME", 6, true, false),
      DefaultSeat("CSSD_TECHNICIAN", "CSSD Technician", "CSSD", "ALLIED", "CSSD_TECHNICIAN", "OT_TECHNICIAN", 4, "FULL_TIME", 4, true, false),
      DefaultSeat("PHARMACIST", "Chief Pharmacist", "Pharmacy", "ALLIED", "PHARMACIST", "CMO", 3, "FULL_TIME", 2, true, false),
      DefaultSeat("PHARMACY_ASSISTANT", "Pharmacy Assistant", "Pharmacy", "ALLIED", "PHARMACY_ASSISTANT", "PHARMACIST", 4, "FULL_TIME", 6, false, false),
      DefaultSeat("PHLEBOTOMIST", "Phlebotomist", "Laboratory", "ALLIED", "PHLEBOTOMIST", "LAB_TECHNICIAN", 4, "FULL_TIME", 6, false, false),
      DefaultSeat("LAB_TECHNICIAN", "Lab Technician", "Laboratory", "ALLIED", "LAB_TECHNICIAN", "PATHOLOGIST", 3, "FULL_TIME", 6, true, false),
      DefaultSeat("PATHOLOGIST", "Pathologist", "Pathology", "CLINICAL", "PATHOLOGIST", "CMO", 3, "FULL_TIME", 2, true, false),
      DefaultSeat(
        "BLOOD_BANK_TECHNICIAN",
        "Blood Bank Technician",
        "Blood Bank",
        "ALLIED",
        "BLOOD_BANK_TECHNICIAN",
        "PATHOLOGIST",
        4,
        "FULL_TIME",
        4,
        true,
        false,
      ),
      DefaultSeat("TRANSPLANT_COORDINATOR", "Transplant Coordinator", "Transplant", "CLINICAL", "TRANSPLANT_COORDINATOR", "CMO", 3, "FULL_TIME", 2, true, true),
      DefaultSeat("BIOMEDICAL_ENGINEER", "Biomedical Engineer", "Biomedical", "ALLIED", "BIOMEDICAL_ENGINEER", "COO", 3, "FULL_TIME", 3, true, false),
      DefaultSeat(
        "HOUSEKEEPING_SUPERVISOR",
        "Housekeeping Supervisor",
        "Housekeeping",
        "SUPPORT",
        "HOUSEKEEPING_SUPERVISOR",
        "COO",
        3,
        "FULL_TIME",
        4,
        false,
        false,
      ),
      DefaultSeat("SECURITY_OFFICER", "Security Officer", "Security", "SUPPORT", "SECURITY_OFFICER", "COO", 3, "FULL_TIME", 6, false, true),
      DefaultSeat("AMBULANCE_EMT", "Ambulance EMT", "Emergency", "ALLIED", "AMBULANCE_EMT", "COO", 4, "FULL_TIME", 6, true, true),
      DefaultSeat("FINANCE_MANAGER", "Finance Manager", "Finance", "ADMIN", "FINANCE_MANAGER", "CFO", 3, "FULL_TIME", 2, false, false),
      DefaultSeat("PROCUREMENT_OFFICER", "Procurement Officer", "Procurement", "ADMIN", "PROCUREMENT_OFFICER", "COO", 3, "FULL_TIME", 2, false, false),
      DefaultSeat("FACILITIES_OFFICER", "Facilities Officer", "Facilities", "SUPPORT", "FACILITIES_OFFICER", "COO", 3, "FULL_TIME", 2, false, false),
      DefaultSeat("KITCHEN_STAFF", "Kitchen Staff", "Kitchen / dietary", "SUPPORT", "KITCHEN_STAFF", "COO", 4, "FULL_TIME", 6, false, false),
      DefaultSeat("CASHIER", "Cashier", "Billing", "ADMIN", "CASHIER", "BILLING_SUPERVISOR", 4, "FULL_TIME", 3, false, false),
      DefaultSeat("BILLING_STAFF", "Billing Staff", "Billing", "ADMIN", "BILLING_STAFF", "BILLING_SUPERVISOR", 4, "FULL_TIME", 4, false, false),
      DefaultSeat("RADIOLOGIST", "Radiologist", "Radiology", "CLINICAL", "RADIOLOGIST", "CMO", 3, "FULL_TIME", 2, true, false),
      DefaultSeat("RADIOLOGY_TECHNICIAN", "Radiology Technician", "Radiology", "ALLIED", "RADIOLOGY_TECHNICIAN", "RADIOLOGIST", 4, "FULL_TIME", 4, true, false),
      DefaultSeat("MEDICAL_CODER", "Medical Coder", "Medical Records", "ADMIN", "MEDICAL_CODER", "MRD_OFFICER", 4, "FULL_TIME", 3, true, false),
      DefaultSeat("THERAPIST", "Therapist", "Allied Health", "ALLIED", "THERAPIST", "CMO", 3, "FULL_TIME", 4, true, false),
      DefaultSeat("CONTACT_CENTRE_AGENT", "Contact Centre Agent", "Front Office", "ADMIN", "CONTACT_CENTRE_AGENT", "COO", 3, "FULL_TIME", 3, false, false),
      DefaultSeat(
        "PATIENT_EXPERIENCE_OFFICER",
        "Patient Experience Officer",
        "Patient Experience",
        "ADMIN",
        "PATIENT_EXPERIENCE_OFFICER",
        "COO",
        3,
        "FULL_TIME",
        2,
        true,
        false,
      ),
    )

  @Transactional
  fun ensureDefaultSeats(hospitalId: UUID) {
    if (seatRepository.findByHospitalIdOrderByLevelNoAscTitleAsc(hospitalId).isNotEmpty()) return
    val byCode = mutableMapOf<String, OrganogramSeat>()
    defaultTemplate.forEach { t ->
      val seat =
        seatRepository.save(
          OrganogramSeat(
            hospitalId = hospitalId,
            code = t.code,
            title = t.title,
            department = t.department,
            cadre = t.cadre,
            roleName = t.roleName,
            levelNo = t.levelNo,
            employmentType = t.employmentType,
            headcount = t.headcount,
            nabhRequired = t.nabhRequired,
            criticalRole = t.criticalRole,
          ),
        )
      byCode[t.code] = seat
    }
    defaultTemplate.forEach { t ->
      val parent = t.reportsToCode?.let { byCode[it] }
      if (parent != null) {
        val seat = byCode[t.code] ?: return@forEach
        seat.reportsToSeatId = parent.id
        seatRepository.save(seat)
      }
    }
  }

  private fun rolePermissions(): Map<String, Pair<String, List<String>>> =
    roleRepository.findAll().associate { role ->
      role.name to (role.displayName to role.permissions.map { it.code }.sorted())
    }

  @Transactional
  fun seats(
    hospitalId: UUID,
    department: String? = null,
    cadre: String? = null,
  ): List<OrganogramSeatView> {
    ensureDefaultSeats(hospitalId)
    val seats = seatRepository.findByHospitalIdOrderByLevelNoAscTitleAsc(hospitalId)
    val byId = seats.associateBy { it.id }
    val employees = employeeRepository.findAll().filter { it.hospitalId == hospitalId }.associateBy { it.id }
    val roles = rolePermissions()
    val assignments = assignmentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).filter { it.status == "ACTIVE" }
    val activeBySeat = assignments.groupBy { it.seatId }
    val deptFilter = department?.trim()?.takeIf { it.isNotEmpty() }
    val cadreFilter = cadre?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
    return seats
      .filter { deptFilter == null || it.department.equals(deptFilter, ignoreCase = true) }
      .filter { cadreFilter == null || it.cadre.equals(cadreFilter, ignoreCase = true) }
      .map { seat ->
        val seatAssignments = activeBySeat[seat.id] ?: emptyList()
        val primary = seatAssignments.firstOrNull { it.primaryAssignment } ?: seatAssignments.firstOrNull()
        val employee = primary?.let { employees[it.employeeId] }
        val roleInfo = roles[seat.roleName]
        OrganogramSeatView.from(
          e = seat,
          roleDisplayName = roleInfo?.first,
          permissions = roleInfo?.second ?: emptyList(),
          reportsTo = seat.reportsToSeatId?.let { byId[it] },
          assignment = primary,
          employeeName = employee?.let { "${it.firstName} ${it.lastName}".trim() },
          employeeCode = employee?.code,
          activeAssignments = seatAssignments.size,
        )
      }
  }

  private fun seatView(
    hospitalId: UUID,
    seat: OrganogramSeat,
  ): OrganogramSeatView =
    seats(hospitalId).firstOrNull { it.id == seat.id }
      ?: throw IllegalStateException("ORGANOGRAM_SEAT_NOT_FOUND")

  @Transactional
  fun createSeat(
    hospitalId: UUID,
    dto: OrganogramSeatDto,
    actorId: UUID?,
  ): OrganogramSeatView {
    val code =
      dto.code
        ?.trim()
        ?.uppercase()
        ?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("SEAT_CODE_REQUIRED")
    val title = dto.title?.trim()?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("SEAT_TITLE_REQUIRED")
    val roleName =
      dto.roleName
        ?.trim()
        ?.uppercase()
        ?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("SEAT_ROLE_REQUIRED")
    if (seatRepository.findByHospitalIdAndCode(hospitalId, code) != null) throw IllegalStateException("SEAT_CODE_EXISTS")
    if (roleRepository.findByName(roleName).isEmpty) throw IllegalArgumentException("SEAT_ROLE_NOT_FOUND")
    val reportsTo =
      dto.reportsToSeatId?.let {
        seatRepository.findByIdAndHospitalId(it, hospitalId) ?: throw IllegalArgumentException("SEAT_REPORTS_TO_NOT_FOUND")
      }
    val seat =
      OrganogramSeat(
        hospitalId = hospitalId,
        code = code,
        title = title,
        department = dto.department?.trim()?.ifEmpty { null },
        cadre =
          dto.cadre
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "ADMIN",
        roleName = roleName,
        reportsToSeatId = reportsTo?.id,
        levelNo = dto.levelNo ?: ((reportsTo?.levelNo ?: 0) + 1),
        employmentType =
          dto.employmentType
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "FULL_TIME",
        headcount = (dto.headcount ?: 1).coerceAtLeast(1),
        nabhRequired = dto.nabhRequired ?: false,
        criticalRole = dto.criticalRole ?: false,
        description = dto.description,
        active = dto.active ?: true,
      ).also { it.createdBy = actorId }
    return seatView(hospitalId, seatRepository.save(seat))
  }

  @Transactional
  fun updateSeat(
    id: UUID,
    hospitalId: UUID,
    dto: OrganogramSeatDto,
    actorId: UUID?,
  ): OrganogramSeatView {
    val seat = seatRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("SEAT_NOT_FOUND")
    dto.code?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.let { code ->
      val existing = seatRepository.findByHospitalIdAndCode(hospitalId, code)
      if (existing != null && existing.id != id) throw IllegalStateException("SEAT_CODE_EXISTS")
      seat.code = code
    }
    dto.title
      ?.trim()
      ?.takeIf { it.isNotEmpty() }
      ?.let { seat.title = it }
    dto.department?.let { seat.department = it.trim().ifEmpty { null } }
    dto.cadre
      ?.trim()
      ?.uppercase()
      ?.takeIf { it.isNotEmpty() }
      ?.let { seat.cadre = it }
    dto.roleName?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.let { role ->
      if (roleRepository.findByName(role).isEmpty) throw IllegalArgumentException("SEAT_ROLE_NOT_FOUND")
      seat.roleName = role
    }
    if (dto.reportsToSeatId != null) {
      if (dto.reportsToSeatId == id) throw IllegalArgumentException("SEAT_CANNOT_REPORT_TO_SELF")
      val parent = seatRepository.findByIdAndHospitalId(dto.reportsToSeatId, hospitalId) ?: throw IllegalArgumentException("SEAT_REPORTS_TO_NOT_FOUND")
      seat.reportsToSeatId = parent.id
    }
    dto.levelNo?.let { seat.levelNo = it.coerceAtLeast(1) }
    dto.employmentType
      ?.trim()
      ?.uppercase()
      ?.takeIf { it.isNotEmpty() }
      ?.let { seat.employmentType = it }
    dto.headcount?.let { seat.headcount = it.coerceAtLeast(1) }
    dto.nabhRequired?.let { seat.nabhRequired = it }
    dto.criticalRole?.let { seat.criticalRole = it }
    dto.description?.let { seat.description = it }
    dto.active?.let { seat.active = it }
    seat.updatedBy = actorId
    return seatView(hospitalId, seatRepository.save(seat))
  }

  @Transactional
  fun assign(
    seatId: UUID,
    hospitalId: UUID,
    dto: OrganogramAssignDto,
    actorId: UUID?,
  ): OrganogramSeatView {
    val seat = seatRepository.findByIdAndHospitalId(seatId, hospitalId) ?: throw IllegalArgumentException("SEAT_NOT_FOUND")
    val employee = employeeRepository.findById(dto.employeeId).orElseThrow { IllegalArgumentException("EMPLOYEE_NOT_FOUND") }
    if (employee.hospitalId != hospitalId) throw IllegalArgumentException("EMPLOYEE_HOSPITAL_MISMATCH")
    val effectiveFrom = dto.effectiveFrom ?: LocalDate.now()
    val primary = dto.primaryAssignment ?: true
    if (primary) {
      assignmentRepository.findByHospitalIdAndSeatIdAndStatus(hospitalId, seatId, "ACTIVE").forEach { existing ->
        existing.status = "ENDED"
        existing.effectiveTo = effectiveFrom.minusDays(1).takeIf { it.isAfter(existing.effectiveFrom) } ?: existing.effectiveFrom
        existing.updatedBy = actorId
        assignmentRepository.save(existing)
      }
      assignmentRepository.findByHospitalIdAndEmployeeIdAndStatus(hospitalId, dto.employeeId, "ACTIVE").forEach { existing ->
        existing.status = "ENDED"
        existing.effectiveTo = effectiveFrom.minusDays(1).takeIf { it.isAfter(existing.effectiveFrom) } ?: existing.effectiveFrom
        existing.updatedBy = actorId
        assignmentRepository.save(existing)
      }
    }
    assignmentRepository.save(
      OrganogramAssignment(
        hospitalId = hospitalId,
        seatId = seat.id!!,
        employeeId = employee.id!!,
        userId = employee.userId,
        effectiveFrom = effectiveFrom,
        primaryAssignment = primary,
        notes = dto.notes,
      ).also { it.createdBy = actorId },
    )
    return seatView(hospitalId, seat)
  }

  @Transactional
  fun endAssignment(
    assignmentId: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): OrganogramSeatView {
    val assignment = assignmentRepository.findByIdAndHospitalId(assignmentId, hospitalId) ?: throw IllegalArgumentException("ASSIGNMENT_NOT_FOUND")
    if (assignment.status != "ACTIVE") throw IllegalStateException("ASSIGNMENT_NOT_ACTIVE")
    assignment.status = "ENDED"
    assignment.effectiveTo = LocalDate.now()
    assignment.updatedBy = actorId
    assignmentRepository.save(assignment)
    val seat = seatRepository.findByIdAndHospitalId(assignment.seatId, hospitalId) ?: throw IllegalArgumentException("SEAT_NOT_FOUND")
    return seatView(hospitalId, seat)
  }

  @Transactional(readOnly = true)
  fun roles(): List<RoleOptionView> =
    roleRepository.findAll().sortedBy { it.name }.map { role ->
      RoleOptionView(
        id = role.id,
        name = role.name,
        displayName = role.displayName,
        description = role.description,
        isSystem = role.isSystem,
        permissions = role.permissions.map { it.code }.sorted(),
      )
    }
}
