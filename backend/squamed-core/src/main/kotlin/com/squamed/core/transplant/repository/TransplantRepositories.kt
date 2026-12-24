package com.squamed.core.transplant.repository

import com.squamed.core.transplant.domain.DonorWorkup
import com.squamed.core.transplant.domain.FollowupVisit
import com.squamed.core.transplant.domain.ImmunosuppressionPlan
import com.squamed.core.transplant.domain.TransplantCase
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface TransplantCaseRepository : JpaRepository<TransplantCase, UUID> {
  @Query(
    "select c from TransplantCase c where (:hid is null or c.hospitalId = :hid) " +
      "and (:status is null or c.status = :status) and (:organType is null or c.organType = :organType) " +
      "order by c.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String?,
    @Param("organType") organType: String?,
  ): List<TransplantCase>

  fun findTopByHospitalIdAndCaseNumberStartingWithOrderByCaseNumberDesc(
    hospitalId: UUID,
    prefix: String,
  ): TransplantCase?
}

interface DonorWorkupRepository : JpaRepository<DonorWorkup, UUID> {
  @Query(
    "select w from DonorWorkup w where (:hid is null or w.hospitalId = :hid) " +
      "and (:caseId is null or w.transplantCaseId = :caseId) order by w.stepCode asc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("caseId") caseId: UUID?,
  ): List<DonorWorkup>

  fun findByTransplantCaseIdOrderByStepCodeAsc(transplantCaseId: UUID): List<DonorWorkup>
}

interface ImmunosuppressionPlanRepository : JpaRepository<ImmunosuppressionPlan, UUID> {
  @Query(
    "select p from ImmunosuppressionPlan p where (:hid is null or p.hospitalId = :hid) " +
      "and (:caseId is null or p.transplantCaseId = :caseId) order by p.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("caseId") caseId: UUID?,
  ): List<ImmunosuppressionPlan>

  fun findByTransplantCaseIdOrderByCreatedAtDesc(transplantCaseId: UUID): List<ImmunosuppressionPlan>
}

interface FollowupVisitRepository : JpaRepository<FollowupVisit, UUID> {
  @Query(
    "select v from FollowupVisit v where (:hid is null or v.hospitalId = :hid) " +
      "and (:caseId is null or v.transplantCaseId = :caseId) " +
      "and (:patientId is null or v.patientId = :patientId) order by v.visitDate desc, v.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("caseId") caseId: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<FollowupVisit>

  fun findByTransplantCaseIdOrderByVisitDateDesc(transplantCaseId: UUID): List<FollowupVisit>
}
