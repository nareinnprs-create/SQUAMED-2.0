package com.squamed.core.oncologyops.repository

import com.squamed.core.oncologyops.domain.CancerRegistry
import com.squamed.core.oncologyops.domain.ChemoCycle
import com.squamed.core.oncologyops.domain.ChemoProtocol
import com.squamed.core.oncologyops.domain.ExtravasationEvent
import com.squamed.core.oncologyops.domain.PalliativeVisit
import com.squamed.core.oncologyops.domain.TumorBoard
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface ChemoProtocolRepository : JpaRepository<ChemoProtocol, String> {
  @Query("select p from ChemoProtocol p order by p.sortOrder asc, p.name asc")
  fun findAllOrdered(): List<ChemoProtocol>

  @Query("select p from ChemoProtocol p where p.isActive = true order by p.sortOrder asc, p.name asc")
  fun findActiveOrdered(): List<ChemoProtocol>
}

interface ChemoCycleRepository : JpaRepository<ChemoCycle, UUID> {
  @Query(
    """
    select c from ChemoCycle c
    where (:hid is null or c.hospitalId = :hid)
      and (:patientId is null or c.patientId = :patientId)
      and (:status is null or c.status = :status)
      and (:protocolCode is null or c.protocolCode = :protocolCode)
    order by c.plannedDate desc nulls last, c.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
    @Param("protocolCode") protocolCode: String?,
  ): List<ChemoCycle>

  @Query(
    """
    select count(c) from ChemoCycle c
    where (:hid is null or c.hospitalId = :hid) and c.status = :status
    """,
  )
  fun countByStatus(
    @Param("hid") hid: UUID?,
    @Param("status") status: String,
  ): Long
}

interface ExtravasationEventRepository : JpaRepository<ExtravasationEvent, UUID> {
  @Query(
    """
    select e from ExtravasationEvent e
    where (:hid is null or e.hospitalId = :hid)
      and (:status is null or e.status = :status)
      and (:patientId is null or e.patientId = :patientId)
    order by e.reportedAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
  ): List<ExtravasationEvent>

  @Query(
    """
    select count(e) from ExtravasationEvent e
    where (:hid is null or e.hospitalId = :hid) and e.status = 'OPEN'
    """,
  )
  fun countOpen(
    @Param("hid") hid: UUID?,
  ): Long
}

interface TumorBoardRepository : JpaRepository<TumorBoard, UUID> {
  @Query(
    """
    select t from TumorBoard t
    where (:hid is null or t.hospitalId = :hid)
      and (:status is null or t.status = :status)
      and (:patientId is null or t.patientId = :patientId)
    order by t.meetingDate desc, t.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
  ): List<TumorBoard>

  @Query(
    """
    select count(t) from TumorBoard t
    where (:hid is null or t.hospitalId = :hid) and t.status = 'SCHEDULED'
    """,
  )
  fun countScheduled(
    @Param("hid") hid: UUID?,
  ): Long
}

interface CancerRegistryRepository : JpaRepository<CancerRegistry, UUID> {
  @Query(
    """
    select r from CancerRegistry r
    where (:hid is null or r.hospitalId = :hid)
      and (:registryType is null or r.registryType = :registryType)
      and (:patientId is null or r.patientId = :patientId)
      and (:notified is null or r.notified = :notified)
    order by r.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("registryType") registryType: String?,
    @Param("patientId") patientId: UUID?,
    @Param("notified") notified: Boolean?,
  ): List<CancerRegistry>

  @Query(
    """
    select count(r) from CancerRegistry r
    where (:hid is null or r.hospitalId = :hid)
    """,
  )
  fun countAllForHospital(
    @Param("hid") hid: UUID?,
  ): Long

  @Query(
    """
    select count(r) from CancerRegistry r
    where (:hid is null or r.hospitalId = :hid)
      and r.registryType = :registryType
      and r.notified = true
    """,
  )
  fun countNotifiedByType(
    @Param("hid") hid: UUID?,
    @Param("registryType") registryType: String,
  ): Long
}

interface PalliativeVisitRepository : JpaRepository<PalliativeVisit, UUID> {
  @Query(
    """
    select v from PalliativeVisit v
    where (:hid is null or v.hospitalId = :hid)
      and (:patientId is null or v.patientId = :patientId)
    order by v.visitDate desc, v.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<PalliativeVisit>
}
