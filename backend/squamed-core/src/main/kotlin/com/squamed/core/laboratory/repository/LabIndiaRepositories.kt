package com.squamed.core.laboratory.repository

import com.squamed.core.laboratory.domain.AnalyzerCheckLog
import com.squamed.core.laboratory.domain.CriticalResultCommunication
import com.squamed.core.laboratory.domain.LabAmcRecord
import com.squamed.core.laboratory.domain.LabCollectionCenter
import com.squamed.core.laboratory.domain.LabEqasRecord
import com.squamed.core.laboratory.domain.LabNablRecord
import com.squamed.core.laboratory.domain.LabReferral
import com.squamed.core.laboratory.domain.LabSynopticReport
import com.squamed.core.laboratory.domain.LabSynopticTemplate
import com.squamed.core.laboratory.domain.LabTraceabilityRecord
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface LabCollectionCenterRepository : JpaRepository<LabCollectionCenter, UUID> {
  fun findByHospitalIdOrderByNameAsc(hospitalId: UUID): List<LabCollectionCenter>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LabCollectionCenter?

  fun findByHospitalIdAndCodeIgnoreCase(
    hospitalId: UUID,
    code: String,
  ): LabCollectionCenter?
}

interface LabReferralRepository : JpaRepository<LabReferral, UUID> {
  @Query(
    "select r from LabReferral r where (:hid is null or r.hospitalId = :hid) " +
      "and (:status is null or r.status = :status) order by r.createdAt desc",
  )
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String?,
  ): List<LabReferral>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LabReferral?

  fun findByLabOrderIdOrderByCreatedAtDesc(labOrderId: UUID): List<LabReferral>
}

interface LabNablRepository : JpaRepository<LabNablRecord, UUID> {
  fun findByHospitalIdOrderByValidUntilDesc(hospitalId: UUID): List<LabNablRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LabNablRecord?

  fun findByHospitalIdAndCertificateNoIgnoreCase(
    hospitalId: UUID,
    certificateNo: String,
  ): LabNablRecord?
}

interface LabEqasRepository : JpaRepository<LabEqasRecord, UUID> {
  fun findByHospitalIdOrderByReportedAtDesc(hospitalId: UUID): List<LabEqasRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LabEqasRecord?
}

interface LabAmcRepository : JpaRepository<LabAmcRecord, UUID> {
  fun findByHospitalIdOrderByEndDateDesc(hospitalId: UUID): List<LabAmcRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LabAmcRecord?

  fun findByHospitalIdAndContractNoIgnoreCase(
    hospitalId: UUID,
    contractNo: String,
  ): LabAmcRecord?
}

interface LabTraceabilityRepository : JpaRepository<LabTraceabilityRecord, UUID> {
  @Query(
    "select t from LabTraceabilityRecord t where t.hospitalId = :hid " +
      "and (:orderId is null or t.labOrderId = :orderId) order by t.performedAt desc",
  )
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID,
    @Param("orderId") orderId: UUID?,
  ): List<LabTraceabilityRecord>
}

interface LabSynopticTemplateRepository : JpaRepository<LabSynopticTemplate, UUID> {
  @Query(
    "select t from LabSynopticTemplate t where (t.hospitalId is null or t.hospitalId = :hid) " +
      "and (:subjectType is null or t.subjectType = :subjectType) and t.isActive = true " +
      "order by t.subjectType asc, t.name asc",
  )
  fun findActiveForHospital(
    @Param("hid") hospitalId: UUID?,
    @Param("subjectType") subjectType: String?,
  ): List<LabSynopticTemplate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LabSynopticTemplate?
}

interface LabSynopticReportRepository : JpaRepository<LabSynopticReport, UUID> {
  @Query(
    "select r from LabSynopticReport r where r.hospitalId = :hid " +
      "and (:subjectType is null or r.subjectType = :subjectType) " +
      "and (:status is null or r.status = :status) order by r.createdAt desc",
  )
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID,
    @Param("subjectType") subjectType: String?,
    @Param("status") status: String?,
  ): List<LabSynopticReport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LabSynopticReport?

  fun findByPathSpecimenIdOrderByCreatedAtDesc(pathSpecimenId: UUID): List<LabSynopticReport>

  fun findByMicroCultureIdOrderByCreatedAtDesc(microCultureId: UUID): List<LabSynopticReport>
}

interface CriticalResultCommunicationRepository : JpaRepository<CriticalResultCommunication, UUID> {
  fun findByCriticalResultIdOrderByAttemptedAtDesc(criticalResultId: UUID): List<CriticalResultCommunication>

  fun existsByCriticalResultIdAndRecipientTypeInAndStatusIn(
    criticalResultId: UUID,
    recipientTypes: Collection<String>,
    statuses: Collection<String>,
  ): Boolean

  fun findByCriticalResultIdAndRecipientType(
    criticalResultId: UUID,
    recipientType: String,
  ): List<CriticalResultCommunication>
}

interface AnalyzerCheckLogRepository : JpaRepository<AnalyzerCheckLog, UUID> {
  @Query("select l from AnalyzerCheckLog l where (:hid is null or l.hospitalId = :hid) order by l.checkedAt desc")
  fun findRecent(
    @Param("hid") hospitalId: UUID?,
    pageable: org.springframework.data.domain.Pageable,
  ): List<AnalyzerCheckLog>
}
