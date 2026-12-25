package com.squamed.core.infectionops.repository

import com.squamed.core.infectionops.domain.InfectionOpsAmr
import com.squamed.core.infectionops.domain.InfectionOpsBmw
import com.squamed.core.infectionops.domain.InfectionOpsDisinfectionAudit
import com.squamed.core.infectionops.domain.InfectionOpsHai
import com.squamed.core.infectionops.domain.InfectionOpsIsolation
import com.squamed.core.infectionops.domain.InfectionOpsNeedleStick
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDate
import java.util.UUID

interface InfectionOpsHaiRepository : JpaRepository<InfectionOpsHai, UUID> {
  @Query(
    """
    select h from InfectionOpsHai h
    where (:hid is null or h.hospitalId = :hid)
      and (:patientId is null or h.patientId = :patientId)
      and (:status is null or h.status = :status)
      and (:infectionType is null or h.infectionType = :infectionType)
    order by h.specimenDate desc, h.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
    @Param("infectionType") infectionType: String?,
  ): List<InfectionOpsHai>

  @Query(
    "select count(h) from InfectionOpsHai h where (:hid is null or h.hospitalId = :hid) and h.status = 'CONFIRMED'",
  )
  fun countConfirmed(
    @Param("hid") hid: UUID?,
  ): Long
}

interface InfectionOpsIsolationRepository : JpaRepository<InfectionOpsIsolation, UUID> {
  @Query(
    """
    select i from InfectionOpsIsolation i
    where (:hid is null or i.hospitalId = :hid)
      and (:patientId is null or i.patientId = :patientId)
      and (:status is null or i.status = :status)
    order by i.startDate desc, i.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
  ): List<InfectionOpsIsolation>

  @Query(
    "select count(i) from InfectionOpsIsolation i where (:hid is null or i.hospitalId = :hid) and i.status = 'ACTIVE'",
  )
  fun countActive(
    @Param("hid") hid: UUID?,
  ): Long
}

interface InfectionOpsAmrRepository : JpaRepository<InfectionOpsAmr, UUID> {
  @Query(
    """
    select a from InfectionOpsAmr a
    where (:hid is null or a.hospitalId = :hid)
      and (:patientId is null or a.patientId = :patientId)
      and (:status is null or a.status = :status)
    order by a.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
  ): List<InfectionOpsAmr>

  @Query(
    "select count(a) from InfectionOpsAmr a where (:hid is null or a.hospitalId = :hid) and a.status = 'REVIEW'",
  )
  fun countOpenReviews(
    @Param("hid") hid: UUID?,
  ): Long
}

interface InfectionOpsBmwRepository : JpaRepository<InfectionOpsBmw, UUID> {
  @Query(
    """
    select b from InfectionOpsBmw b
    where (:hid is null or b.hospitalId = :hid)
      and (:status is null or b.status = :status)
      and (:category is null or b.category = :category)
      and (:fromDate is null or b.collectedAt >= :fromDate)
      and (:toDate is null or b.collectedAt <= :toDate)
    order by b.collectedAt desc, b.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("category") category: String?,
    @Param("fromDate") fromDate: LocalDate?,
    @Param("toDate") toDate: LocalDate?,
  ): List<InfectionOpsBmw>

  @Query(
    "select coalesce(sum(b.weightKg), 0) from InfectionOpsBmw b where (:hid is null or b.hospitalId = :hid)",
  )
  fun sumWeightKg(
    @Param("hid") hid: UUID?,
  ): Double
}

interface InfectionOpsNeedleStickRepository : JpaRepository<InfectionOpsNeedleStick, UUID> {
  @Query(
    """
    select n from InfectionOpsNeedleStick n
    where (:hid is null or n.hospitalId = :hid)
      and (:status is null or n.status = :status)
      and (:department is null or n.department = :department)
    order by n.exposureDate desc, n.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("department") department: String?,
  ): List<InfectionOpsNeedleStick>

  @Query(
    "select count(n) from InfectionOpsNeedleStick n where (:hid is null or n.hospitalId = :hid) and n.status <> 'CLOSED'",
  )
  fun countOpen(
    @Param("hid") hid: UUID?,
  ): Long
}

interface InfectionOpsDisinfectionAuditRepository : JpaRepository<InfectionOpsDisinfectionAudit, UUID> {
  @Query(
    """
    select a from InfectionOpsDisinfectionAudit a
    where (:hid is null or a.hospitalId = :hid)
      and (:status is null or a.status = :status)
      and (:area is null or a.area = :area)
    order by a.auditDate desc, a.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("area") area: String?,
  ): List<InfectionOpsDisinfectionAudit>

  @Query(
    "select count(a) from InfectionOpsDisinfectionAudit a where (:hid is null or a.hospitalId = :hid) and a.status = 'FAIL'",
  )
  fun countFailed(
    @Param("hid") hid: UUID?,
  ): Long
}
