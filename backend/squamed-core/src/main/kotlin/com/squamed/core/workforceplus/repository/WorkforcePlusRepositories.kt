package com.squamed.core.workforceplus.repository

import com.squamed.core.workforceplus.domain.WorkforcePlusCredentialAlert
import com.squamed.core.workforceplus.domain.WorkforcePlusFatigueScore
import com.squamed.core.workforceplus.domain.WorkforcePlusLeaveRequest
import com.squamed.core.workforceplus.domain.WorkforcePlusOvertimeRecord
import com.squamed.core.workforceplus.domain.WorkforcePlusRosterForecast
import com.squamed.core.workforceplus.domain.WorkforcePlusShiftSwapRequest
import com.squamed.core.workforceplus.domain.WorkforcePlusTrainingCompliance
import com.squamed.core.workforceplus.domain.WorkforcePlusTrainingMatrix
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface WorkforcePlusShiftSwapRequestRepository : JpaRepository<WorkforcePlusShiftSwapRequest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<WorkforcePlusShiftSwapRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WorkforcePlusShiftSwapRequest?
}

interface WorkforcePlusLeaveRequestRepository : JpaRepository<WorkforcePlusLeaveRequest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<WorkforcePlusLeaveRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WorkforcePlusLeaveRequest?
}

interface WorkforcePlusOvertimeRecordRepository : JpaRepository<WorkforcePlusOvertimeRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<WorkforcePlusOvertimeRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WorkforcePlusOvertimeRecord?
}

interface WorkforcePlusFatigueScoreRepository : JpaRepository<WorkforcePlusFatigueScore, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<WorkforcePlusFatigueScore>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WorkforcePlusFatigueScore?
}

interface WorkforcePlusCredentialAlertRepository : JpaRepository<WorkforcePlusCredentialAlert, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<WorkforcePlusCredentialAlert>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WorkforcePlusCredentialAlert?
}

interface WorkforcePlusTrainingMatrixRepository : JpaRepository<WorkforcePlusTrainingMatrix, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<WorkforcePlusTrainingMatrix>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WorkforcePlusTrainingMatrix?
}

interface WorkforcePlusTrainingComplianceRepository : JpaRepository<WorkforcePlusTrainingCompliance, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<WorkforcePlusTrainingCompliance>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WorkforcePlusTrainingCompliance?
}

interface WorkforcePlusRosterForecastRepository : JpaRepository<WorkforcePlusRosterForecast, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<WorkforcePlusRosterForecast>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WorkforcePlusRosterForecast?
}
