package com.squamed.core.communityops.repository

import com.squamed.core.communityops.domain.HomeCareVisit
import com.squamed.core.communityops.domain.OutreachCamp
import com.squamed.core.communityops.domain.ReferralPartner
import com.squamed.core.communityops.domain.ReferralTracking
import com.squamed.core.communityops.domain.ScreeningRecord
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDate
import java.util.UUID

interface OutreachCampRepository : JpaRepository<OutreachCamp, UUID> {
  @Query(
    """
    select c from OutreachCamp c
    where (:hid is null or c.hospitalId = :hid)
      and (:status is null or c.status = :status)
      and (:campType is null or c.campType = :campType)
    order by c.plannedDate desc nulls last, c.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("campType") campType: String?,
  ): List<OutreachCamp>

  @Query(
    """
    select count(c) from OutreachCamp c
    where (:hid is null or c.hospitalId = :hid) and c.status = :status
    """,
  )
  fun countByStatus(
    @Param("hid") hid: UUID?,
    @Param("status") status: String,
  ): Long

  fun existsByHospitalIdAndCampCode(
    hospitalId: UUID,
    campCode: String,
  ): Boolean
}

interface ScreeningRecordRepository : JpaRepository<ScreeningRecord, UUID> {
  @Query(
    """
    select s from ScreeningRecord s
    where (:hid is null or s.hospitalId = :hid)
      and (:campId is null or s.campId = :campId)
      and (:riskLevel is null or s.riskLevel = :riskLevel)
      and (:referred is null or s.referred = :referred)
    order by s.screenedAt desc, s.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("campId") campId: UUID?,
    @Param("riskLevel") riskLevel: String?,
    @Param("referred") referred: Boolean?,
  ): List<ScreeningRecord>

  @Query(
    """
    select count(s) from ScreeningRecord s
    where (:hid is null or s.hospitalId = :hid)
    """,
  )
  fun countAllForHospital(
    @Param("hid") hid: UUID?,
  ): Long

  @Query(
    """
    select count(s) from ScreeningRecord s
    where (:hid is null or s.hospitalId = :hid)
      and s.riskLevel = 'HIGH'
      and s.referred = true
    """,
  )
  fun countHighRiskReferred(
    @Param("hid") hid: UUID?,
  ): Long
}

interface HomeCareVisitRepository : JpaRepository<HomeCareVisit, UUID> {
  @Query(
    """
    select v from HomeCareVisit v
    where (:hid is null or v.hospitalId = :hid)
      and (:patientId is null or v.patientId = :patientId)
      and (:status is null or v.status = :status)
      and (:fromDate is null or v.visitDate >= :fromDate)
      and (:toDate is null or v.visitDate <= :toDate)
    order by v.visitDate desc, v.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
    @Param("fromDate") fromDate: LocalDate?,
    @Param("toDate") toDate: LocalDate?,
  ): List<HomeCareVisit>

  @Query(
    """
    select count(v) from HomeCareVisit v
    where (:hid is null or v.hospitalId = :hid) and v.status = 'SCHEDULED'
    """,
  )
  fun countScheduled(
    @Param("hid") hid: UUID?,
  ): Long
}

interface ReferralPartnerRepository : JpaRepository<ReferralPartner, UUID> {
  @Query(
    """
    select p from ReferralPartner p
    where (:hid is null or p.hospitalId = :hid)
      and (:status is null or p.status = :status)
      and (:partnerType is null or p.partnerType = :partnerType)
    order by p.name asc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("partnerType") partnerType: String?,
  ): List<ReferralPartner>

  @Query(
    """
    select count(p) from ReferralPartner p
    where (:hid is null or p.hospitalId = :hid) and p.status = 'ACTIVE'
    """,
  )
  fun countActive(
    @Param("hid") hid: UUID?,
  ): Long
}

interface ReferralTrackingRepository : JpaRepository<ReferralTracking, UUID> {
  @Query(
    """
    select r from ReferralTracking r
    where (:hid is null or r.hospitalId = :hid)
      and (:status is null or r.status = :status)
      and (:direction is null or r.direction = :direction)
      and (:patientId is null or r.patientId = :patientId)
    order by r.referredAt desc, r.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("direction") direction: String?,
    @Param("patientId") patientId: UUID?,
  ): List<ReferralTracking>

  @Query(
    """
    select count(r) from ReferralTracking r
    where (:hid is null or r.hospitalId = :hid)
      and r.status in ('CREATED', 'SENT', 'ACCEPTED')
    """,
  )
  fun countOpen(
    @Param("hid") hid: UUID?,
  ): Long
}
