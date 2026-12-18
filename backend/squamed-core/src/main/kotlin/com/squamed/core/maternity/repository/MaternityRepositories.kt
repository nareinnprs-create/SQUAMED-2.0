package com.squamed.core.maternity.repository

import com.squamed.core.maternity.domain.AncRegistration
import com.squamed.core.maternity.domain.AncVisit
import com.squamed.core.maternity.domain.DeliveryRecord
import com.squamed.core.maternity.domain.LabourAdmission
import com.squamed.core.maternity.domain.MaternityDischarge
import com.squamed.core.maternity.domain.NewbornRecord
import com.squamed.core.maternity.domain.NicuAdmission
import com.squamed.core.maternity.domain.NicuFeed
import com.squamed.core.maternity.domain.NicuVentilation
import com.squamed.core.maternity.domain.NicuVitals
import com.squamed.core.maternity.domain.PartogramEntry
import com.squamed.core.maternity.domain.PostnatalCare
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface AncRegistrationRepository : JpaRepository<AncRegistration, UUID> {
  @Query(
    """
    select r from AncRegistration r
    where (:hid is null or r.hospitalId = :hid)
      and (:patientId is null or r.patientId = :patientId)
      and (:status is null or r.status = :status)
    order by r.createdAt desc
    """,
  )
  fun list(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
  ): List<AncRegistration>
}

interface AncVisitRepository : JpaRepository<AncVisit, UUID> {
  fun findByRegistrationIdOrderByVisitDateDesc(registrationId: UUID): List<AncVisit>

  @Query(
    "select v from AncVisit v where (:hid is null or v.hospitalId = :hid) and (:patientId is null or v.patientId = :patientId) order by v.visitDate desc",
  )
  fun list(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<AncVisit>
}

interface LabourAdmissionRepository : JpaRepository<LabourAdmission, UUID> {
  @Query(
    """
    select l from LabourAdmission l
    where (:hid is null or l.hospitalId = :hid)
      and (:patientId is null or l.patientId = :patientId)
      and (:status is null or l.status = :status)
    order by l.admittedAt desc
    """,
  )
  fun list(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
  ): List<LabourAdmission>
}

interface PartogramEntryRepository : JpaRepository<PartogramEntry, UUID> {
  fun findByLabourAdmissionIdOrderByRecordedAtAsc(labourAdmissionId: UUID): List<PartogramEntry>
}

interface DeliveryRecordRepository : JpaRepository<DeliveryRecord, UUID> {
  @Query(
    "select d from DeliveryRecord d where (:hid is null or d.hospitalId = :hid) and (:patientId is null or d.patientId = :patientId) order by d.deliveredAt desc",
  )
  fun list(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<DeliveryRecord>

  fun findByLabourAdmissionIdOrderByDeliveredAtDesc(labourAdmissionId: UUID): List<DeliveryRecord>
}

interface NewbornRecordRepository : JpaRepository<NewbornRecord, UUID> {
  fun findByDeliveryRecordIdOrderByCreatedAtAsc(deliveryRecordId: UUID): List<NewbornRecord>

  @Query("select n from NewbornRecord n where (:hid is null or n.hospitalId = :hid) order by n.createdAt desc")
  fun list(
    @Param("hid") hid: UUID?,
  ): List<NewbornRecord>
}

interface PostnatalCareRepository : JpaRepository<PostnatalCare, UUID> {
  @Query(
    "select p from PostnatalCare p where (:hid is null or p.hospitalId = :hid) and (:patientId is null or p.patientId = :patientId) order by p.careDate desc",
  )
  fun list(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<PostnatalCare>
}

interface MaternityDischargeRepository : JpaRepository<MaternityDischarge, UUID> {
  @Query(
    "select d from MaternityDischarge d where (:hid is null or d.hospitalId = :hid) and (:patientId is null or d.patientId = :patientId) order by d.dischargedAt desc",
  )
  fun list(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<MaternityDischarge>
}

interface NicuAdmissionRepository : JpaRepository<NicuAdmission, UUID> {
  @Query(
    "select n from NicuAdmission n where (:hid is null or n.hospitalId = :hid) and (:status is null or n.status = :status) order by n.admittedAt desc",
  )
  fun list(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
  ): List<NicuAdmission>

  fun findByNewbornRecordIdOrderByAdmittedAtDesc(newbornRecordId: UUID): List<NicuAdmission>
}

interface NicuVitalsRepository : JpaRepository<NicuVitals, UUID> {
  fun findByNicuAdmissionIdOrderByRecordedAtDesc(nicuAdmissionId: UUID): List<NicuVitals>
}

interface NicuFeedRepository : JpaRepository<NicuFeed, UUID> {
  fun findByNicuAdmissionIdOrderByFedAtDesc(nicuAdmissionId: UUID): List<NicuFeed>
}

interface NicuVentilationRepository : JpaRepository<NicuVentilation, UUID> {
  fun findByNicuAdmissionIdOrderByRecordedAtDesc(nicuAdmissionId: UUID): List<NicuVentilation>
}
