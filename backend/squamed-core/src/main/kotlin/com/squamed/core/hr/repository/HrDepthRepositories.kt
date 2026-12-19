package com.squamed.core.hr.repository

import com.squamed.core.hr.domain.Appraisal
import com.squamed.core.hr.domain.BiometricPunch
import com.squamed.core.hr.domain.PayrollLine
import com.squamed.core.hr.domain.PayrollRun
import com.squamed.core.hr.domain.Privilege
import com.squamed.core.hr.domain.StatutorySetting
import com.squamed.core.hr.domain.TrainingAssignment
import com.squamed.core.hr.domain.TrainingProgram
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDate
import java.util.UUID

interface StatutorySettingRepository : JpaRepository<StatutorySetting, UUID> {
  fun findByHospitalIdOrderByEffectiveFromDesc(hospitalId: UUID): List<StatutorySetting>

  fun findFirstByHospitalIdAndActiveTrueOrderByEffectiveFromDesc(hospitalId: UUID): StatutorySetting?

  fun findFirstByHospitalIdAndStateAndActiveTrueOrderByEffectiveFromDesc(
    hospitalId: UUID,
    state: String,
  ): StatutorySetting?

  fun findByHospitalIdAndStateAndActiveTrueOrderByEffectiveFromDesc(
    hospitalId: UUID,
    state: String,
  ): List<StatutorySetting>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StatutorySetting?
}

interface PayrollRunRepository : JpaRepository<PayrollRun, UUID> {
  fun findByHospitalIdOrderByPeriodStartDesc(hospitalId: UUID): List<PayrollRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PayrollRun?
}

interface PayrollLineRepository : JpaRepository<PayrollLine, UUID> {
  fun findByPayrollRunIdOrderByEmployeeIdAsc(payrollRunId: UUID): List<PayrollLine>

  fun findByHospitalIdAndEmployeeIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    employeeId: UUID,
  ): List<PayrollLine>

  fun findByPayrollRunIdAndEmployeeId(
    payrollRunId: UUID,
    employeeId: UUID,
  ): PayrollLine?
}

interface BiometricPunchRepository : JpaRepository<BiometricPunch, UUID> {
  fun findByHospitalIdOrderByPunchedAtDesc(hospitalId: UUID): List<BiometricPunch>

  fun findByHospitalIdAndPunchedAtBetweenOrderByPunchedAtDesc(
    hospitalId: UUID,
    from: java.time.Instant,
    to: java.time.Instant,
  ): List<BiometricPunch>

  fun findByHospitalIdAndEmployeeIdOrderByPunchedAtDesc(
    hospitalId: UUID,
    employeeId: UUID,
  ): List<BiometricPunch>
}

interface PrivilegeRepository : JpaRepository<Privilege, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Privilege>

  fun findByHospitalIdAndEmployeeIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    employeeId: UUID,
  ): List<Privilege>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Privilege?
}

interface TrainingProgramRepository : JpaRepository<TrainingProgram, UUID> {
  fun findByHospitalIdOrderByTitleAsc(hospitalId: UUID): List<TrainingProgram>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TrainingProgram?
}

interface TrainingAssignmentRepository : JpaRepository<TrainingAssignment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<TrainingAssignment>

  fun findByHospitalIdAndEmployeeIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    employeeId: UUID,
  ): List<TrainingAssignment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TrainingAssignment?

  fun findByHospitalIdAndProgramIdAndEmployeeId(
    hospitalId: UUID,
    programId: UUID,
    employeeId: UUID,
  ): List<TrainingAssignment>
}

interface AppraisalRepository : JpaRepository<Appraisal, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Appraisal>

  fun findByHospitalIdAndEmployeeIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    employeeId: UUID,
  ): List<Appraisal>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Appraisal?
}
