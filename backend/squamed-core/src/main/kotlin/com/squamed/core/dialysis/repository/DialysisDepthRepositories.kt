package com.squamed.core.dialysis.repository

import com.squamed.core.dialysis.domain.DialysisAnemiaTracking
import com.squamed.core.dialysis.domain.DialysisMachineFlowsheet
import com.squamed.core.dialysis.domain.DialysisVascularAccess
import com.squamed.core.dialysis.domain.DialysisWaterQualityLog
import com.squamed.core.dialysis.domain.DialyzerReuse
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface DialysisMachineFlowsheetRepository : JpaRepository<DialysisMachineFlowsheet, UUID> {
  fun findBySessionIdOrderByRecordedAtDesc(sessionId: UUID): List<DialysisMachineFlowsheet>
}

interface DialyzerReuseRepository : JpaRepository<DialyzerReuse, UUID> {
  @Query("select r from DialyzerReuse r where (:hid is null or r.hospitalId = :hid) order by r.reuseDate desc, r.createdAt desc")
  fun findAllForHospital(
    @Param("hid") hid: UUID?,
  ): List<DialyzerReuse>
}

interface DialysisWaterQualityRepository : JpaRepository<DialysisWaterQualityLog, UUID> {
  @Query("select w from DialysisWaterQualityLog w where (:hid is null or w.hospitalId = :hid) order by w.logDate desc, w.createdAt desc")
  fun findAllForHospital(
    @Param("hid") hid: UUID?,
  ): List<DialysisWaterQualityLog>
}

interface DialysisAnemiaRepository : JpaRepository<DialysisAnemiaTracking, UUID> {
  @Query(
    "select a from DialysisAnemiaTracking a where (:hid is null or a.hospitalId = :hid) and (:patientId is null or a.patientId = :patientId) order by a.recordedDate desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<DialysisAnemiaTracking>
}

interface DialysisVascularAccessRepository : JpaRepository<DialysisVascularAccess, UUID> {
  @Query(
    "select v from DialysisVascularAccess v where (:hid is null or v.hospitalId = :hid) and (:patientId is null or v.patientId = :patientId) order by v.createdAt desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<DialysisVascularAccess>
}
