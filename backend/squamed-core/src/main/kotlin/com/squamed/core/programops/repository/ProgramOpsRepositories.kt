package com.squamed.core.programops.repository

import com.squamed.core.programops.domain.ImmunizationRecord
import com.squamed.core.programops.domain.NcdScreening
import com.squamed.core.programops.domain.NtepTreatment
import com.squamed.core.programops.domain.ProgramFollowupTask
import com.squamed.core.programops.domain.SickleThalassemiaFollowup
import com.squamed.core.programops.domain.TeleManasReferral
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface ImmunizationRecordRepository : JpaRepository<ImmunizationRecord, UUID> {
  @Query(
    """
    select i from ImmunizationRecord i
    where (:hid is null or i.hospitalId = :hid)
      and (:patientId is null or i.patientId = :patientId)
      and (:status is null or i.status = :status)
      and (:vaccineCode is null or i.vaccineCode = :vaccineCode)
    order by i.nextDueDate asc nulls last, i.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
    @Param("vaccineCode") vaccineCode: String?,
  ): List<ImmunizationRecord>

  @Query(
    """
    select count(i) from ImmunizationRecord i
    where (:hid is null or i.hospitalId = :hid) and i.status in ('DUE', 'OVERDUE')
    """,
  )
  fun countDue(
    @Param("hid") hid: UUID?,
  ): Long
}

interface ProgramFollowupTaskRepository : JpaRepository<ProgramFollowupTask, UUID> {
  @Query(
    """
    select t from ProgramFollowupTask t
    where (:hid is null or t.hospitalId = :hid)
      and (:programCode is null or t.programCode = :programCode)
      and (:status is null or t.status = :status)
      and (:patientId is null or t.patientId = :patientId)
    order by t.dueDate asc nulls last, t.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("programCode") programCode: String?,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
  ): List<ProgramFollowupTask>

  @Query(
    """
    select count(t) from ProgramFollowupTask t
    where (:hid is null or t.hospitalId = :hid) and t.status = 'OPEN'
    """,
  )
  fun countOpen(
    @Param("hid") hid: UUID?,
  ): Long
}

interface NtepTreatmentRepository : JpaRepository<NtepTreatment, UUID> {
  @Query(
    """
    select n from NtepTreatment n
    where (:hid is null or n.hospitalId = :hid)
      and (:status is null or n.status = :status)
      and (:patientId is null or n.patientId = :patientId)
    order by n.startDate desc, n.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
  ): List<NtepTreatment>

  @Query(
    """
    select count(n) from NtepTreatment n
    where (:hid is null or n.hospitalId = :hid) and n.status = 'ON_TREATMENT'
    """,
  )
  fun countOnTreatment(
    @Param("hid") hid: UUID?,
  ): Long
}

interface NcdScreeningRepository : JpaRepository<NcdScreening, UUID> {
  @Query(
    """
    select s from NcdScreening s
    where (:hid is null or s.hospitalId = :hid)
      and (:condition is null or s.condition = :condition)
      and (:riskLevel is null or s.riskLevel = :riskLevel)
      and (:patientId is null or s.patientId = :patientId)
    order by s.screeningDate desc, s.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("condition") condition: String?,
    @Param("riskLevel") riskLevel: String?,
    @Param("patientId") patientId: UUID?,
  ): List<NcdScreening>

  @Query(
    """
    select count(s) from NcdScreening s
    where (:hid is null or s.hospitalId = :hid) and s.riskLevel = 'HIGH'
    """,
  )
  fun countHighRisk(
    @Param("hid") hid: UUID?,
  ): Long
}

interface TeleManasReferralRepository : JpaRepository<TeleManasReferral, UUID> {
  @Query(
    """
    select r from TeleManasReferral r
    where (:hid is null or r.hospitalId = :hid)
      and (:status is null or r.status = :status)
      and (:patientId is null or r.patientId = :patientId)
    order by r.referredAt desc, r.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
  ): List<TeleManasReferral>

  @Query(
    """
    select count(r) from TeleManasReferral r
    where (:hid is null or r.hospitalId = :hid) and r.status in ('REFERRED', 'ACCEPTED')
    """,
  )
  fun countOpen(
    @Param("hid") hid: UUID?,
  ): Long
}

interface SickleThalassemiaFollowupRepository : JpaRepository<SickleThalassemiaFollowup, UUID> {
  @Query(
    """
    select f from SickleThalassemiaFollowup f
    where (:hid is null or f.hospitalId = :hid)
      and (:condition is null or f.condition = :condition)
      and (:status is null or f.status = :status)
      and (:patientId is null or f.patientId = :patientId)
    order by f.visitDate desc, f.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("condition") condition: String?,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
  ): List<SickleThalassemiaFollowup>

  @Query(
    """
    select count(f) from SickleThalassemiaFollowup f
    where (:hid is null or f.hospitalId = :hid) and f.status = 'UNSTABLE'
    """,
  )
  fun countUnstable(
    @Param("hid") hid: UUID?,
  ): Long
}
