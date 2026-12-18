package com.squamed.core.paediatrics.repository

import com.squamed.core.paediatrics.domain.ImmunisationRecord
import com.squamed.core.paediatrics.domain.NewbornFollowup
import com.squamed.core.paediatrics.domain.PaediatricAdmission
import com.squamed.core.paediatrics.domain.PaediatricOpdVisit
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDate
import java.util.UUID

interface PaediatricOpdVisitRepository : JpaRepository<PaediatricOpdVisit, UUID> {
  @Query(
    "select v from PaediatricOpdVisit v where (:hid is null or v.hospitalId = :hid) and (:patientId is null or v.patientId = :patientId) order by v.visitDate desc, v.createdAt desc",
  )
  fun list(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<PaediatricOpdVisit>
}

interface ImmunisationRecordRepository : JpaRepository<ImmunisationRecord, UUID> {
  @Query(
    "select i from ImmunisationRecord i where (:hid is null or i.hospitalId = :hid) and (:patientId is null or i.patientId = :patientId) order by i.dueDate asc, i.doseNumber asc",
  )
  fun list(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<ImmunisationRecord>

  fun findByPatientIdAndScheduleTypeOrderByDueDateAsc(
    patientId: UUID,
    scheduleType: String,
  ): List<ImmunisationRecord>

  fun findByPatientIdOrderByDueDateAsc(patientId: UUID): List<ImmunisationRecord>

  @Query(
    """
    select i from ImmunisationRecord i
    where (:hid is null or i.hospitalId = :hid)
      and i.administeredDate is null
      and i.dueDate <= :until
    order by i.dueDate asc
    """,
  )
  fun findDue(
    @Param("hid") hid: UUID?,
    @Param("until") until: LocalDate,
  ): List<ImmunisationRecord>
}

interface PaediatricAdmissionRepository : JpaRepository<PaediatricAdmission, UUID> {
  @Query(
    """
    select a from PaediatricAdmission a
    where (:hid is null or a.hospitalId = :hid)
      and (:patientId is null or a.patientId = :patientId)
      and (:status is null or a.status = :status)
    order by a.admittedAt desc
    """,
  )
  fun list(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
  ): List<PaediatricAdmission>
}

interface NewbornFollowupRepository : JpaRepository<NewbornFollowup, UUID> {
  @Query(
    "select f from NewbornFollowup f where (:hid is null or f.hospitalId = :hid) and (:patientId is null or f.patientId = :patientId) order by f.followupDate desc, f.createdAt desc",
  )
  fun list(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<NewbornFollowup>
}
