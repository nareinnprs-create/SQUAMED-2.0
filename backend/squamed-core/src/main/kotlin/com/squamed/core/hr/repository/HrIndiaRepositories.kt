package com.squamed.core.hr.repository

import com.squamed.core.hr.domain.BiometricDevice
import com.squamed.core.hr.domain.BiometricEnrollment
import com.squamed.core.hr.domain.Consultant
import com.squamed.core.hr.domain.ConsultantOnboardingItem
import com.squamed.core.hr.domain.ConsultantPayout
import com.squamed.core.hr.domain.ConsultantSession
import com.squamed.core.hr.domain.EmployeeStatutoryProfile
import com.squamed.core.hr.domain.ExitClearance
import com.squamed.core.hr.domain.ExitClearanceItem
import com.squamed.core.hr.domain.IndemnityInsurance
import com.squamed.core.hr.domain.OrganogramAssignment
import com.squamed.core.hr.domain.OrganogramSeat
import com.squamed.core.hr.domain.ProfessionalTaxSlab
import com.squamed.core.hr.domain.StaffHealthCheck
import com.squamed.core.hr.domain.StaffImmunization
import com.squamed.core.hr.domain.StatutoryFiling
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDate
import java.util.UUID

interface OrganogramSeatRepository : JpaRepository<OrganogramSeat, UUID> {
  fun findByHospitalIdOrderByLevelNoAscTitleAsc(hospitalId: UUID): List<OrganogramSeat>

  fun findByHospitalIdAndCode(
    hospitalId: UUID,
    code: String,
  ): OrganogramSeat?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OrganogramSeat?
}

interface OrganogramAssignmentRepository : JpaRepository<OrganogramAssignment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OrganogramAssignment>

  fun findByHospitalIdAndSeatIdAndStatus(
    hospitalId: UUID,
    seatId: UUID,
    status: String,
  ): List<OrganogramAssignment>

  fun findByHospitalIdAndEmployeeIdAndStatus(
    hospitalId: UUID,
    employeeId: UUID,
    status: String,
  ): List<OrganogramAssignment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OrganogramAssignment?
}

interface ConsultantRepository : JpaRepository<Consultant, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Consultant>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Consultant?
}

interface ConsultantSessionRepository : JpaRepository<ConsultantSession, UUID> {
  fun findByHospitalIdAndConsultantIdOrderBySessionDateDescStartTimeDesc(
    hospitalId: UUID,
    consultantId: UUID,
  ): List<ConsultantSession>

  fun findByHospitalIdAndConsultantIdAndSessionDateBetweenOrderBySessionDateAscStartTimeAsc(
    hospitalId: UUID,
    consultantId: UUID,
    from: LocalDate,
    to: LocalDate,
  ): List<ConsultantSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsultantSession?
}

interface ConsultantOnboardingItemRepository : JpaRepository<ConsultantOnboardingItem, UUID> {
  fun findByHospitalIdAndConsultantIdOrderByItemCodeAsc(
    hospitalId: UUID,
    consultantId: UUID,
  ): List<ConsultantOnboardingItem>

  fun findByHospitalIdAndConsultantIdAndItemCode(
    hospitalId: UUID,
    consultantId: UUID,
    itemCode: String,
  ): ConsultantOnboardingItem?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsultantOnboardingItem?
}

interface ConsultantPayoutRepository : JpaRepository<ConsultantPayout, UUID> {
  fun findByHospitalIdOrderByPeriodStartDesc(hospitalId: UUID): List<ConsultantPayout>

  fun findByHospitalIdAndConsultantIdOrderByPeriodStartDesc(
    hospitalId: UUID,
    consultantId: UUID,
  ): List<ConsultantPayout>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsultantPayout?
}

interface EmployeeStatutoryProfileRepository : JpaRepository<EmployeeStatutoryProfile, UUID> {
  fun findByHospitalId(hospitalId: UUID): List<EmployeeStatutoryProfile>

  fun findByHospitalIdAndEmployeeId(
    hospitalId: UUID,
    employeeId: UUID,
  ): EmployeeStatutoryProfile?

  fun findByHospitalIdAndBiometricId(
    hospitalId: UUID,
    biometricId: String,
  ): EmployeeStatutoryProfile?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmployeeStatutoryProfile?
}

interface ProfessionalTaxSlabRepository : JpaRepository<ProfessionalTaxSlab, UUID> {
  fun findByHospitalIdIsNullOrderByStateAscMinAmountAsc(): List<ProfessionalTaxSlab>

  fun findByHospitalIdOrderByStateAscMinAmountAsc(hospitalId: UUID): List<ProfessionalTaxSlab>

  fun findByHospitalIdAndStateIgnoreCaseAndActiveTrueOrderByMinAmountAsc(
    hospitalId: UUID,
    state: String,
  ): List<ProfessionalTaxSlab>

  fun findByHospitalIdIsNullAndStateIgnoreCaseAndActiveTrueOrderByMinAmountAsc(state: String): List<ProfessionalTaxSlab>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProfessionalTaxSlab?
}

interface StatutoryFilingRepository : JpaRepository<StatutoryFiling, UUID> {
  fun findByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): List<StatutoryFiling>

  fun findByHospitalIdAndPayrollRunIdOrderByGeneratedAtDesc(
    hospitalId: UUID,
    payrollRunId: UUID,
  ): List<StatutoryFiling>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StatutoryFiling?
}

interface BiometricDeviceRepository : JpaRepository<BiometricDevice, UUID> {
  fun findByHospitalIdOrderByDeviceCodeAsc(hospitalId: UUID): List<BiometricDevice>

  fun findByHospitalIdAndDeviceCode(
    hospitalId: UUID,
    deviceCode: String,
  ): BiometricDevice?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BiometricDevice?
}

interface BiometricEnrollmentRepository : JpaRepository<BiometricEnrollment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<BiometricEnrollment>

  fun findByHospitalIdAndBiometricIdAndActiveTrue(
    hospitalId: UUID,
    biometricId: String,
  ): List<BiometricEnrollment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BiometricEnrollment?
}

interface StaffHealthCheckRepository : JpaRepository<StaffHealthCheck, UUID> {
  fun findByHospitalIdOrderByCheckedOnDesc(hospitalId: UUID): List<StaffHealthCheck>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StaffHealthCheck?
}

interface StaffImmunizationRepository : JpaRepository<StaffImmunization, UUID> {
  fun findByHospitalIdOrderByNextDueOnAsc(hospitalId: UUID): List<StaffImmunization>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StaffImmunization?
}

interface IndemnityInsuranceRepository : JpaRepository<IndemnityInsurance, UUID> {
  fun findByHospitalIdOrderByCoverageEndAsc(hospitalId: UUID): List<IndemnityInsurance>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IndemnityInsurance?
}

interface ExitClearanceRepository : JpaRepository<ExitClearance, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ExitClearance>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ExitClearance?
}

interface ExitClearanceItemRepository : JpaRepository<ExitClearanceItem, UUID> {
  fun findByHospitalIdAndExitClearanceIdOrderByDepartmentAsc(
    hospitalId: UUID,
    exitClearanceId: UUID,
  ): List<ExitClearanceItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ExitClearanceItem?
}
