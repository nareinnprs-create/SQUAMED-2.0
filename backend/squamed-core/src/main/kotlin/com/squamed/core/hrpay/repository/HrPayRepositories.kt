package com.squamed.core.hrpay.repository

import com.squamed.core.hrpay.domain.HrPayAttendanceRecord
import com.squamed.core.hrpay.domain.HrPayBiometricDevice
import com.squamed.core.hrpay.domain.HrPayCandidateApplication
import com.squamed.core.hrpay.domain.HrPayCompetencyTraining
import com.squamed.core.hrpay.domain.HrPayCredentialPrivilege
import com.squamed.core.hrpay.domain.HrPayPayrollRun
import com.squamed.core.hrpay.domain.HrPayPayslipLine
import com.squamed.core.hrpay.domain.HrPayRecruitmentOpening
import com.squamed.core.hrpay.domain.HrPayVisitingConsultant
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface HrPayPayrollRunRepository : JpaRepository<HrPayPayrollRun, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HrPayPayrollRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPayPayrollRun?
}

interface HrPayPayslipLineRepository : JpaRepository<HrPayPayslipLine, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HrPayPayslipLine>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPayPayslipLine?
}

interface HrPayBiometricDeviceRepository : JpaRepository<HrPayBiometricDevice, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HrPayBiometricDevice>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPayBiometricDevice?
}

interface HrPayAttendanceRecordRepository : JpaRepository<HrPayAttendanceRecord, UUID> {
  fun findByHospitalIdOrderByWorkDateDesc(hospitalId: UUID): List<HrPayAttendanceRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPayAttendanceRecord?
}

interface HrPayCredentialPrivilegeRepository : JpaRepository<HrPayCredentialPrivilege, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HrPayCredentialPrivilege>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPayCredentialPrivilege?
}

interface HrPayVisitingConsultantRepository : JpaRepository<HrPayVisitingConsultant, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HrPayVisitingConsultant>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPayVisitingConsultant?
}

interface HrPayRecruitmentOpeningRepository : JpaRepository<HrPayRecruitmentOpening, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HrPayRecruitmentOpening>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPayRecruitmentOpening?
}

interface HrPayCandidateApplicationRepository : JpaRepository<HrPayCandidateApplication, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HrPayCandidateApplication>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPayCandidateApplication?
}

interface HrPayCompetencyTrainingRepository : JpaRepository<HrPayCompetencyTraining, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HrPayCompetencyTraining>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPayCompetencyTraining?
}
