package com.squamed.core.nurseplus.repository

import com.squamed.core.nurseplus.domain.NursePlusAcuityScore
import com.squamed.core.nurseplus.domain.NursePlusBedTurnoverTask
import com.squamed.core.nurseplus.domain.NursePlusHandoverItem
import com.squamed.core.nurseplus.domain.NursePlusNursingQualityCheck
import com.squamed.core.nurseplus.domain.NursePlusNursingTask
import com.squamed.core.nurseplus.domain.NursePlusPatientAssignment
import com.squamed.core.nurseplus.domain.NursePlusShiftCensus
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface NursePlusShiftCensusRepository : JpaRepository<NursePlusShiftCensus, UUID> {
  fun findByHospitalIdOrderByCensusDateDescCreatedAtDesc(hospitalId: UUID): List<NursePlusShiftCensus>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): NursePlusShiftCensus?
}

interface NursePlusNursingTaskRepository : JpaRepository<NursePlusNursingTask, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<NursePlusNursingTask>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): NursePlusNursingTask?
}

interface NursePlusPatientAssignmentRepository : JpaRepository<NursePlusPatientAssignment, UUID> {
  fun findByHospitalIdOrderByAssignedAtDesc(hospitalId: UUID): List<NursePlusPatientAssignment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): NursePlusPatientAssignment?
}

interface NursePlusAcuityScoreRepository : JpaRepository<NursePlusAcuityScore, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<NursePlusAcuityScore>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): NursePlusAcuityScore?
}

interface NursePlusHandoverItemRepository : JpaRepository<NursePlusHandoverItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<NursePlusHandoverItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): NursePlusHandoverItem?
}

interface NursePlusBedTurnoverTaskRepository : JpaRepository<NursePlusBedTurnoverTask, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<NursePlusBedTurnoverTask>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): NursePlusBedTurnoverTask?
}

interface NursePlusNursingQualityCheckRepository : JpaRepository<NursePlusNursingQualityCheck, UUID> {
  fun findByHospitalIdOrderByCheckedAtDesc(hospitalId: UUID): List<NursePlusNursingQualityCheck>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): NursePlusNursingQualityCheck?
}
