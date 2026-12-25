package com.squamed.core.mrdops.repository

import com.squamed.core.mrdops.domain.ConsentRecord
import com.squamed.core.mrdops.domain.CourtSummons
import com.squamed.core.mrdops.domain.MedicalCertificate
import com.squamed.core.mrdops.domain.MedicalRecordChart
import com.squamed.core.mrdops.domain.RecordRelease
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface MedicalRecordChartRepository : JpaRepository<MedicalRecordChart, UUID> {
  @Query(
    "select c from MedicalRecordChart c where (:hid is null or c.hospitalId = :hid) " +
      "and (:patientId is null or c.patientId = :patientId) and (:status is null or c.status = :status) " +
      "order by c.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
  ): List<MedicalRecordChart>

  @Query("select count(c) from MedicalRecordChart c where (:hid is null or c.hospitalId = :hid) and c.status = :status")
  fun countByStatus(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String,
  ): Long
}

interface RecordReleaseRepository : JpaRepository<RecordRelease, UUID> {
  @Query(
    "select r from RecordRelease r where (:hid is null or r.hospitalId = :hid) " +
      "and (:patientId is null or r.patientId = :patientId) and (:status is null or r.status = :status) " +
      "order by r.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
  ): List<RecordRelease>

  @Query("select count(r) from RecordRelease r where (:hid is null or r.hospitalId = :hid) and r.status = :status")
  fun countByStatus(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String,
  ): Long
}

interface MedicalCertificateRepository : JpaRepository<MedicalCertificate, UUID> {
  @Query(
    "select c from MedicalCertificate c where (:hid is null or c.hospitalId = :hid) " +
      "and (:patientId is null or c.patientId = :patientId) " +
      "and (:certificateType is null or c.certificateType = :certificateType) " +
      "order by c.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("certificateType") certificateType: String?,
  ): List<MedicalCertificate>

  fun countByHospitalId(hospitalId: UUID): Long

  fun existsByHospitalIdAndCertificateNumber(
    hospitalId: UUID,
    certificateNumber: String,
  ): Boolean

  @Query("select count(c) from MedicalCertificate c where (:hid is null or c.hospitalId = :hid) and c.status = :status")
  fun countByStatus(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String,
  ): Long
}

interface CourtSummonsRepository : JpaRepository<CourtSummons, UUID> {
  @Query(
    "select s from CourtSummons s where (:hid is null or s.hospitalId = :hid) " +
      "and (:patientId is null or s.patientId = :patientId) and (:status is null or s.status = :status) " +
      "order by s.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("status") status: String?,
  ): List<CourtSummons>

  @Query(
    "select count(s) from CourtSummons s where (:hid is null or s.hospitalId = :hid) " +
      "and s.status in ('RECEIVED', 'SUBMITTED')",
  )
  fun countOpen(
    @Param("hid") hospitalId: UUID?,
  ): Long
}

interface ConsentRecordRepository : JpaRepository<ConsentRecord, UUID> {
  @Query(
    "select c from ConsentRecord c where (:hid is null or c.hospitalId = :hid) " +
      "and (:patientId is null or c.patientId = :patientId) " +
      "and (:consentType is null or c.consentType = :consentType) and (:status is null or c.status = :status) " +
      "order by c.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("consentType") consentType: String?,
    @Param("status") status: String?,
  ): List<ConsentRecord>

  @Query("select count(c) from ConsentRecord c where (:hid is null or c.hospitalId = :hid) and c.status = :status")
  fun countByStatus(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String,
  ): Long
}
