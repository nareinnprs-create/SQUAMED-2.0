package com.squamed.core.diagnosticsops.repository

import com.squamed.core.diagnosticsops.domain.AnalyzerAmc
import com.squamed.core.diagnosticsops.domain.CriticalResultClosure
import com.squamed.core.diagnosticsops.domain.EqasRecord
import com.squamed.core.diagnosticsops.domain.HomeCollection
import com.squamed.core.diagnosticsops.domain.OutsourcedLab
import com.squamed.core.diagnosticsops.domain.SampleTraceability
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.UUID

interface EqasRecordRepository : JpaRepository<EqasRecord, UUID> {
  @Query(
    """
    select e from EqasRecord e
    where (:hid is null or e.hospitalId = :hid)
      and (:status is null or e.status = :status)
      and (:labSection is null or lower(e.labSection) = lower(:labSection))
    order by e.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("labSection") labSection: String?,
  ): List<EqasRecord>

  @Query("select count(e) from EqasRecord e where (:hid is null or e.hospitalId = :hid) and e.status = 'PENDING'")
  fun countPending(
    @Param("hid") hid: UUID?,
  ): Long
}

interface HomeCollectionRepository : JpaRepository<HomeCollection, UUID> {
  @Query(
    """
    select h from HomeCollection h
    where (:hid is null or h.hospitalId = :hid)
      and (:status is null or h.status = :status)
      and (:patientId is null or h.patientId = :patientId)
      and (:fromDate is null or h.scheduledAt >= :fromDate)
      and (:toDate is null or h.scheduledAt <= :toDate)
    order by h.scheduledAt desc nulls last, h.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
    @Param("fromDate") fromDate: Instant?,
    @Param("toDate") toDate: Instant?,
  ): List<HomeCollection>

  @Query("select count(h) from HomeCollection h where (:hid is null or h.hospitalId = :hid) and h.status = 'SCHEDULED'")
  fun countScheduled(
    @Param("hid") hid: UUID?,
  ): Long
}

interface OutsourcedLabRepository : JpaRepository<OutsourcedLab, UUID> {
  @Query(
    """
    select o from OutsourcedLab o
    where (:hid is null or o.hospitalId = :hid)
      and (:status is null or o.status = :status)
      and (:patientId is null or o.patientId = :patientId)
    order by o.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
  ): List<OutsourcedLab>

  @Query("select count(o) from OutsourcedLab o where (:hid is null or o.hospitalId = :hid) and o.status in ('SENT', 'IN_TRANSIT')")
  fun countPending(
    @Param("hid") hid: UUID?,
  ): Long
}

interface AnalyzerAmcRepository : JpaRepository<AnalyzerAmc, UUID> {
  @Query(
    """
    select a from AnalyzerAmc a
    where (:hid is null or a.hospitalId = :hid)
      and (:status is null or a.status = :status)
    order by a.amcEnd asc nulls last, a.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
  ): List<AnalyzerAmc>

  @Query("select count(a) from AnalyzerAmc a where (:hid is null or a.hospitalId = :hid) and a.status = 'EXPIRING'")
  fun countExpiring(
    @Param("hid") hid: UUID?,
  ): Long
}

interface SampleTraceabilityRepository : JpaRepository<SampleTraceability, UUID> {
  @Query(
    """
    select s from SampleTraceability s
    where (:hid is null or s.hospitalId = :hid)
      and (:status is null or s.status = :status)
      and (:barcode is null or lower(s.barcode) = lower(:barcode))
      and (:orderId is null or s.orderId = :orderId)
    order by s.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("barcode") barcode: String?,
    @Param("orderId") orderId: UUID?,
  ): List<SampleTraceability>
}

interface CriticalResultClosureRepository : JpaRepository<CriticalResultClosure, UUID> {
  @Query(
    """
    select c from CriticalResultClosure c
    where (:hid is null or c.hospitalId = :hid)
      and (:status is null or c.status = :status)
      and (:patientId is null or c.patientId = :patientId)
    order by c.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
  ): List<CriticalResultClosure>

  @Query("select count(c) from CriticalResultClosure c where (:hid is null or c.hospitalId = :hid) and c.status <> 'CLOSED'")
  fun countOpen(
    @Param("hid") hid: UUID?,
  ): Long
}
