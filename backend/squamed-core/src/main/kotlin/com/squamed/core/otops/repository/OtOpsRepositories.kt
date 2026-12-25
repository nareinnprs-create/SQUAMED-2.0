package com.squamed.core.otops.repository

import com.squamed.core.otops.domain.OrImplantUse
import com.squamed.core.otops.domain.OtAnesthesiaRecord
import com.squamed.core.otops.domain.OtCssdCycle
import com.squamed.core.otops.domain.OtPreopChecklist
import com.squamed.core.otops.domain.OtRecoveryRecord
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface OtPreopChecklistRepository : JpaRepository<OtPreopChecklist, UUID> {
  @Query(
    """
    select c from OtPreopChecklist c
    where (:hid is null or c.hospitalId = :hid)
      and (:patientId is null or c.patientId = :patientId)
      and (:status is null or c.status = :status)
    order by c.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
  ): List<OtPreopChecklist>

  @Query(
    """
    select count(c) from OtPreopChecklist c
    where (:hid is null or c.hospitalId = :hid) and c.status = :status
    """,
  )
  fun countByStatus(
    @Param("hid") hid: UUID?,
    @Param("status") status: String,
  ): Long
}

interface OtAnesthesiaRecordRepository : JpaRepository<OtAnesthesiaRecord, UUID> {
  @Query(
    """
    select a from OtAnesthesiaRecord a
    where (:hid is null or a.hospitalId = :hid)
      and (:patientId is null or a.patientId = :patientId)
      and (:surgeryId is null or a.surgeryId = :surgeryId)
    order by a.startedAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("surgeryId") surgeryId: UUID?,
  ): List<OtAnesthesiaRecord>

  @Query(
    """
    select count(a) from OtAnesthesiaRecord a
    where (:hid is null or a.hospitalId = :hid) and a.status = :status
    """,
  )
  fun countByStatus(
    @Param("hid") hid: UUID?,
    @Param("status") status: String,
  ): Long
}

interface OrImplantUseRepository : JpaRepository<OrImplantUse, UUID> {
  @Query(
    """
    select i from OrImplantUse i
    where (:hid is null or i.hospitalId = :hid)
      and (:patientId is null or i.patientId = :patientId)
      and (:surgeryId is null or i.surgeryId = :surgeryId)
    order by i.usedAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("surgeryId") surgeryId: UUID?,
  ): List<OrImplantUse>

  @Query(
    """
    select count(i) from OrImplantUse i
    where (:hid is null or i.hospitalId = :hid) and i.billed = false
    """,
  )
  fun countUnbilled(
    @Param("hid") hid: UUID?,
  ): Long
}

interface OtRecoveryRecordRepository : JpaRepository<OtRecoveryRecord, UUID> {
  @Query(
    """
    select r from OtRecoveryRecord r
    where (:hid is null or r.hospitalId = :hid)
      and (:status is null or r.status = :status)
    order by r.admittedAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
  ): List<OtRecoveryRecord>

  @Query(
    """
    select count(r) from OtRecoveryRecord r
    where (:hid is null or r.hospitalId = :hid) and r.status = :status
    """,
  )
  fun countByStatus(
    @Param("hid") hid: UUID?,
    @Param("status") status: String,
  ): Long
}

interface OtCssdCycleRepository : JpaRepository<OtCssdCycle, UUID> {
  @Query(
    """
    select c from OtCssdCycle c
    where (:hid is null or c.hospitalId = :hid)
      and (:status is null or c.status = :status)
    order by c.cycleStartedAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
  ): List<OtCssdCycle>

  @Query(
    """
    select count(c) from OtCssdCycle c
    where (:hid is null or c.hospitalId = :hid) and c.status = :status
    """,
  )
  fun countByStatus(
    @Param("hid") hid: UUID?,
    @Param("status") status: String,
  ): Long
}
