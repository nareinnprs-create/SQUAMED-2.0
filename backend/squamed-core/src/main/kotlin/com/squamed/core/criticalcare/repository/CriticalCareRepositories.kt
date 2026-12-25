package com.squamed.core.criticalcare.repository

import com.squamed.core.criticalcare.domain.CodeBlueEvent
import com.squamed.core.criticalcare.domain.CriticalInfusionRecord
import com.squamed.core.criticalcare.domain.IcuFlowSheet
import com.squamed.core.criticalcare.domain.NewsScore
import com.squamed.core.criticalcare.domain.VentilatorRecord
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.UUID

interface IcuFlowSheetRepository : JpaRepository<IcuFlowSheet, UUID> {
  @Query(
    """
    select f from IcuFlowSheet f
    where (:hid is null or f.hospitalId = :hid)
      and (:patientId is null or f.patientId = :patientId)
      and (:fromTime is null or f.recordedAt >= :fromTime)
      and (:toTime is null or f.recordedAt <= :toTime)
    order by f.recordedAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("fromTime") fromTime: Instant?,
    @Param("toTime") toTime: Instant?,
  ): List<IcuFlowSheet>

  @Query(
    """
    select count(f) from IcuFlowSheet f
    where (:hid is null or f.hospitalId = :hid)
      and f.recordedAt >= :start and f.recordedAt < :end
    """,
  )
  fun countBetween(
    @Param("hid") hid: UUID?,
    @Param("start") start: Instant,
    @Param("end") end: Instant,
  ): Long
}

interface VentilatorRecordRepository : JpaRepository<VentilatorRecord, UUID> {
  @Query(
    """
    select v from VentilatorRecord v
    where (:hid is null or v.hospitalId = :hid)
      and (:patientId is null or v.patientId = :patientId)
    order by v.recordedAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<VentilatorRecord>

  @Query(
    """
    select count(v) from VentilatorRecord v
    where (:hid is null or v.hospitalId = :hid)
      and v.recordedAt >= :start and v.recordedAt < :end
    """,
  )
  fun countBetween(
    @Param("hid") hid: UUID?,
    @Param("start") start: Instant,
    @Param("end") end: Instant,
  ): Long
}

interface CriticalInfusionRecordRepository : JpaRepository<CriticalInfusionRecord, UUID> {
  @Query(
    """
    select i from CriticalInfusionRecord i
    where (:hid is null or i.hospitalId = :hid)
      and (:patientId is null or i.patientId = :patientId)
      and (:status is null or i.status = :status)
    order by i.startTime desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
  ): List<CriticalInfusionRecord>

  @Query(
    """
    select count(i) from CriticalInfusionRecord i
    where (:hid is null or i.hospitalId = :hid) and i.status = 'RUNNING'
    """,
  )
  fun countRunning(
    @Param("hid") hid: UUID?,
  ): Long
}

interface NewsScoreRepository : JpaRepository<NewsScore, UUID> {
  @Query(
    """
    select n from NewsScore n
    where (:hid is null or n.hospitalId = :hid)
      and (:patientId is null or n.patientId = :patientId)
      and (:riskLevel is null or n.riskLevel = :riskLevel)
    order by n.recordedAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("riskLevel") riskLevel: String?,
  ): List<NewsScore>

  @Query(
    """
    select count(n) from NewsScore n
    where (:hid is null or n.hospitalId = :hid)
      and n.riskLevel = 'HIGH' and n.acknowledged = false
    """,
  )
  fun countOpenHigh(
    @Param("hid") hid: UUID?,
  ): Long
}

interface CodeBlueEventRepository : JpaRepository<CodeBlueEvent, UUID> {
  @Query(
    """
    select e from CodeBlueEvent e
    where (:hid is null or e.hospitalId = :hid)
      and (:status is null or e.outcome = :status)
    order by e.calledAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
  ): List<CodeBlueEvent>

  @Query(
    """
    select count(e) from CodeBlueEvent e
    where (:hid is null or e.hospitalId = :hid)
      and e.calledAt >= :start and e.calledAt < :end
    """,
  )
  fun countBetween(
    @Param("hid") hid: UUID?,
    @Param("start") start: Instant,
    @Param("end") end: Instant,
  ): Long
}
