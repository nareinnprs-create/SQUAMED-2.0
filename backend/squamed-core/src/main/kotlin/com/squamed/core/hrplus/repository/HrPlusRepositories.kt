package com.squamed.core.hrplus.repository

import com.squamed.core.hrplus.domain.HrPlusBiometricAttendance
import com.squamed.core.hrplus.domain.HrPlusCredentialingRecord
import com.squamed.core.hrplus.domain.HrPlusDutyHoursLog
import com.squamed.core.hrplus.domain.HrPlusDutyRoster
import com.squamed.core.hrplus.domain.HrPlusEmployeeHealthRecord
import com.squamed.core.hrplus.domain.HrPlusPayrollRun
import com.squamed.core.hrplus.domain.HrPlusTrainingRecord
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface HrPlusDutyRosterRepository : JpaRepository<HrPlusDutyRoster, UUID> {
  fun findByHospitalIdOrderByShiftDateDesc(hospitalId: UUID): List<HrPlusDutyRoster>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPlusDutyRoster?
}

interface HrPlusDutyHoursLogRepository : JpaRepository<HrPlusDutyHoursLog, UUID> {
  fun findByHospitalIdOrderByWorkDateDesc(hospitalId: UUID): List<HrPlusDutyHoursLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPlusDutyHoursLog?
}

interface HrPlusCredentialingRecordRepository : JpaRepository<HrPlusCredentialingRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HrPlusCredentialingRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPlusCredentialingRecord?
}

interface HrPlusTrainingRecordRepository : JpaRepository<HrPlusTrainingRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HrPlusTrainingRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPlusTrainingRecord?
}

interface HrPlusEmployeeHealthRecordRepository : JpaRepository<HrPlusEmployeeHealthRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HrPlusEmployeeHealthRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPlusEmployeeHealthRecord?
}

interface HrPlusBiometricAttendanceRepository : JpaRepository<HrPlusBiometricAttendance, UUID> {
  fun findByHospitalIdOrderByPunchInDesc(hospitalId: UUID): List<HrPlusBiometricAttendance>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPlusBiometricAttendance?
}

interface HrPlusPayrollRunRepository : JpaRepository<HrPlusPayrollRun, UUID> {
  fun findByHospitalIdOrderByPeriodMonthDesc(hospitalId: UUID): List<HrPlusPayrollRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HrPlusPayrollRun?
}
