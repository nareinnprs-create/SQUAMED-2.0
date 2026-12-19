package com.squamed.core.maternity.repository

import com.squamed.core.maternity.domain.CtgTracing
import com.squamed.core.maternity.domain.LabourStage
import com.squamed.core.maternity.domain.NewbornRecord
import com.squamed.core.maternity.domain.NicuFlowsheet
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface LabourStageRepository : JpaRepository<LabourStage, UUID> {
  fun findByLabourAdmissionIdOrderByStartedAtAsc(labourAdmissionId: UUID): List<LabourStage>
}

interface CtgTracingRepository : JpaRepository<CtgTracing, UUID> {
  fun findByLabourAdmissionIdOrderByRecordedAtDesc(labourAdmissionId: UUID): List<CtgTracing>
}

interface NicuFlowsheetRepository : JpaRepository<NicuFlowsheet, UUID> {
  fun findByNicuAdmissionIdOrderByRecordedAtDesc(nicuAdmissionId: UUID): List<NicuFlowsheet>
}

interface NewbornLinkRepository : JpaRepository<NewbornRecord, UUID> {
  @Query(
    "select n from NewbornRecord n where (:hid is null or n.hospitalId = :hid) and n.motherPatientId = :motherPatientId order by n.createdAt desc",
  )
  fun findByMother(
    @Param("hid") hospitalId: UUID?,
    @Param("motherPatientId") motherPatientId: UUID,
  ): List<NewbornRecord>
}
