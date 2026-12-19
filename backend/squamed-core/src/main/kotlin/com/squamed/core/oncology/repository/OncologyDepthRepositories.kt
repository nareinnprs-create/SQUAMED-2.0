package com.squamed.core.oncology.repository

import com.squamed.core.oncology.domain.ChemoSafetyCheck
import com.squamed.core.oncology.domain.ClinicalTrialFlag
import com.squamed.core.oncology.domain.ExtravasationRecord
import com.squamed.core.oncology.domain.ProtocolTemplate
import com.squamed.core.oncology.domain.StagingAssessment
import com.squamed.core.oncology.domain.TumourBoardCase
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface TumourBoardCaseRepository : JpaRepository<TumourBoardCase, UUID> {
  @Query("select t from TumourBoardCase t where (:hid is null or t.hospitalId = :hid) order by t.boardDate desc, t.createdAt desc")
  fun findAllForHospital(
    @Param("hid") hid: UUID?,
  ): List<TumourBoardCase>
}

interface ChemoSafetyCheckRepository : JpaRepository<ChemoSafetyCheck, UUID> {
  fun findByOrderIdOrderByCheckedAtDesc(orderId: UUID): List<ChemoSafetyCheck>
}

interface ExtravasationRecordRepository : JpaRepository<ExtravasationRecord, UUID> {
  @Query("select e from ExtravasationRecord e where (:hid is null or e.hospitalId = :hid) order by e.occurredAt desc")
  fun findAllForHospital(
    @Param("hid") hid: UUID?,
  ): List<ExtravasationRecord>
}

interface ProtocolTemplateRepository : JpaRepository<ProtocolTemplate, UUID> {
  @Query("select p from ProtocolTemplate p where (:hid is null or p.hospitalId = :hid) order by p.name asc")
  fun findAllForHospital(
    @Param("hid") hid: UUID?,
  ): List<ProtocolTemplate>

  fun findByHospitalIdAndCode(
    hospitalId: UUID,
    code: String,
  ): ProtocolTemplate?
}

interface StagingAssessmentRepository : JpaRepository<StagingAssessment, UUID> {
  @Query(
    "select s from StagingAssessment s where (:hid is null or s.hospitalId = :hid) and (:patientId is null or s.patientId = :patientId) order by s.assessedOn desc, s.createdAt desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<StagingAssessment>
}

interface ClinicalTrialFlagRepository : JpaRepository<ClinicalTrialFlag, UUID> {
  @Query(
    "select c from ClinicalTrialFlag c where (:hid is null or c.hospitalId = :hid) and (:patientId is null or c.patientId = :patientId) order by c.flaggedAt desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<ClinicalTrialFlag>
}
