package com.squamed.core.maternityops.repository

import com.squamed.core.maternityops.domain.HighRiskPregnancy
import com.squamed.core.maternityops.domain.MaternityDeliveryRecord
import com.squamed.core.maternityops.domain.MaternityNicuAdmission
import com.squamed.core.maternityops.domain.MtpRecord
import com.squamed.core.maternityops.domain.PartogramRecord
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.UUID

interface HighRiskPregnancyRepository : JpaRepository<HighRiskPregnancy, UUID> {
  @Query(
    "select p from HighRiskPregnancy p where (:hid is null or p.hospitalId = :hid) " +
      "and (:status is null or p.status = :status) and (:riskLevel is null or p.riskLevel = :riskLevel) " +
      "order by p.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String?,
    @Param("riskLevel") riskLevel: String?,
  ): List<HighRiskPregnancy>

  fun countByHospitalIdAndStatusAndRiskLevelIn(
    hospitalId: UUID,
    status: String,
    riskLevels: Collection<String>,
  ): Long
}

interface PartogramRecordRepository : JpaRepository<PartogramRecord, UUID> {
  @Query(
    "select r from PartogramRecord r where (:hid is null or r.hospitalId = :hid) " +
      "and (:patientId is null or r.patientId = :patientId) " +
      "and (:from is null or r.recordedAt >= :from) and (:to is null or r.recordedAt <= :to) " +
      "order by r.recordedAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("from") from: Instant?,
    @Param("to") to: Instant?,
  ): List<PartogramRecord>
}

interface MaternityDeliveryRecordRepository : JpaRepository<MaternityDeliveryRecord, UUID> {
  @Query(
    "select d from MaternityDeliveryRecord d where (:hid is null or d.hospitalId = :hid) " +
      "and (:from is null or d.deliveredAt >= :from) and (:to is null or d.deliveredAt <= :to) " +
      "order by d.deliveredAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("from") from: Instant?,
    @Param("to") to: Instant?,
  ): List<MaternityDeliveryRecord>

  fun countByHospitalIdAndDeliveredAtBetween(
    hospitalId: UUID,
    from: Instant,
    to: Instant,
  ): Long
}

interface MtpRecordRepository : JpaRepository<MtpRecord, UUID> {
  @Query("select m from MtpRecord m where (:hid is null or m.hospitalId = :hid) order by m.createdAt desc")
  fun search(
    @Param("hid") hospitalId: UUID?,
  ): List<MtpRecord>

  fun countByHospitalId(hospitalId: UUID): Long

  fun existsByHospitalIdAndMtpNumber(
    hospitalId: UUID,
    mtpNumber: String,
  ): Boolean
}

interface MaternityNicuAdmissionRepository : JpaRepository<MaternityNicuAdmission, UUID> {
  @Query(
    "select n from MaternityNicuAdmission n where (:hid is null or n.hospitalId = :hid) " +
      "and (:status is null or n.status = :status) order by n.admittedAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String?,
  ): List<MaternityNicuAdmission>

  fun countByHospitalIdAndStatus(
    hospitalId: UUID,
    status: String,
  ): Long
}
