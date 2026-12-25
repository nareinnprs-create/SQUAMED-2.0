package com.squamed.core.dialysisops.repository

import com.squamed.core.dialysisops.domain.DialysisAccess
import com.squamed.core.dialysisops.domain.DialysisLab
import com.squamed.core.dialysisops.domain.DialysisOpsPrescription
import com.squamed.core.dialysisops.domain.DialysisOpsSession
import com.squamed.core.dialysisops.domain.DialysisWaterQuality
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDate
import java.util.UUID

interface DialysisOpsSessionRepository : JpaRepository<DialysisOpsSession, UUID> {
  @Query(
    """
    select s from DialysisOpsSession s
    where (:hid is null or s.hospitalId = :hid)
      and (:patientId is null or s.patientId = :patientId)
      and (:status is null or s.status = :status)
      and (:fromDate is null or s.sessionDate >= :fromDate)
      and (:toDate is null or s.sessionDate <= :toDate)
    order by s.sessionDate desc, s.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
    @Param("fromDate") fromDate: LocalDate?,
    @Param("toDate") toDate: LocalDate?,
  ): List<DialysisOpsSession>

  @Query(
    """
    select count(s) from DialysisOpsSession s
    where (:hid is null or s.hospitalId = :hid) and s.sessionDate = :day
    """,
  )
  fun countOnDate(
    @Param("hid") hid: UUID?,
    @Param("day") day: LocalDate,
  ): Long

  @Query(
    """
    select count(s) from DialysisOpsSession s
    where (:hid is null or s.hospitalId = :hid) and s.sessionDate = :day and s.status = 'COMPLETED'
    """,
  )
  fun countCompletedOnDate(
    @Param("hid") hid: UUID?,
    @Param("day") day: LocalDate,
  ): Long
}

interface DialysisOpsPrescriptionRepository : JpaRepository<DialysisOpsPrescription, UUID> {
  @Query(
    """
    select p from DialysisOpsPrescription p
    where (:hid is null or p.hospitalId = :hid)
      and (:patientId is null or p.patientId = :patientId)
      and (:active is null or p.active = :active)
    order by p.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("active") active: Boolean?,
  ): List<DialysisOpsPrescription>

  @Query(
    """
    select count(p) from DialysisOpsPrescription p
    where (:hid is null or p.hospitalId = :hid) and p.active = true
    """,
  )
  fun countActive(
    @Param("hid") hid: UUID?,
  ): Long
}

interface DialysisOpsWaterQualityRepository : JpaRepository<DialysisWaterQuality, UUID> {
  @Query(
    """
    select w from DialysisWaterQuality w
    where (:hid is null or w.hospitalId = :hid)
      and (:status is null or w.status = :status)
      and (:fromDate is null or w.testDate >= :fromDate)
      and (:toDate is null or w.testDate <= :toDate)
    order by w.testDate desc, w.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("fromDate") fromDate: LocalDate?,
    @Param("toDate") toDate: LocalDate?,
  ): List<DialysisWaterQuality>

  @Query(
    """
    select count(w) from DialysisWaterQuality w
    where (:hid is null or w.hospitalId = :hid) and w.status = 'FAIL'
    """,
  )
  fun countFails(
    @Param("hid") hid: UUID?,
  ): Long
}

interface DialysisAccessRepository : JpaRepository<DialysisAccess, UUID> {
  @Query(
    """
    select a from DialysisAccess a
    where (:hid is null or a.hospitalId = :hid)
      and (:patientId is null or a.patientId = :patientId)
      and (:status is null or a.status = :status)
    order by a.createdDate desc, a.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
  ): List<DialysisAccess>

  @Query(
    """
    select count(a) from DialysisAccess a
    where (:hid is null or a.hospitalId = :hid) and a.status = 'ACTIVE'
    """,
  )
  fun countActive(
    @Param("hid") hid: UUID?,
  ): Long
}

interface DialysisLabRepository : JpaRepository<DialysisLab, UUID> {
  @Query(
    """
    select l from DialysisLab l
    where (:hid is null or l.hospitalId = :hid)
      and (:patientId is null or l.patientId = :patientId)
      and (:fromDate is null or l.testDate >= :fromDate)
      and (:toDate is null or l.testDate <= :toDate)
    order by l.testDate desc, l.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("fromDate") fromDate: LocalDate?,
    @Param("toDate") toDate: LocalDate?,
  ): List<DialysisLab>
}
