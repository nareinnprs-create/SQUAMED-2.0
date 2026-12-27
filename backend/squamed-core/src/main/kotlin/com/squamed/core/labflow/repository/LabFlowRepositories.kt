package com.squamed.core.labflow.repository

import com.squamed.core.labflow.domain.LabFlowAccessionRecord
import com.squamed.core.labflow.domain.LabFlowCollectionRound
import com.squamed.core.labflow.domain.LabFlowCollectionTask
import com.squamed.core.labflow.domain.LabFlowCriticalCallback
import com.squamed.core.labflow.domain.LabFlowReportRelease
import com.squamed.core.labflow.domain.LabFlowResultEntry
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface LabFlowCollectionRoundRepository : JpaRepository<LabFlowCollectionRound, UUID> {
  fun findByHospitalIdOrderByRoundDateDescCreatedAtDesc(hospitalId: UUID): List<LabFlowCollectionRound>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LabFlowCollectionRound?
}

interface LabFlowCollectionTaskRepository : JpaRepository<LabFlowCollectionTask, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LabFlowCollectionTask>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LabFlowCollectionTask?
}

interface LabFlowAccessionRecordRepository : JpaRepository<LabFlowAccessionRecord, UUID> {
  fun findByHospitalIdOrderByAccessionedAtDesc(hospitalId: UUID): List<LabFlowAccessionRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LabFlowAccessionRecord?
}

interface LabFlowResultEntryRepository : JpaRepository<LabFlowResultEntry, UUID> {
  fun findByHospitalIdOrderByEnteredAtDesc(hospitalId: UUID): List<LabFlowResultEntry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LabFlowResultEntry?
}

interface LabFlowCriticalCallbackRepository : JpaRepository<LabFlowCriticalCallback, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LabFlowCriticalCallback>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LabFlowCriticalCallback?
}

interface LabFlowReportReleaseRepository : JpaRepository<LabFlowReportRelease, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LabFlowReportRelease>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LabFlowReportRelease?
}
