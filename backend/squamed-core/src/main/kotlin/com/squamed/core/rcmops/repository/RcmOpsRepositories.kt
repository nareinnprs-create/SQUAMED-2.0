package com.squamed.core.rcmops.repository

import com.squamed.core.rcmops.domain.ClaimSubmission
import com.squamed.core.rcmops.domain.DenialAppeal
import com.squamed.core.rcmops.domain.PreauthRequest
import com.squamed.core.rcmops.domain.RcmArFollowup
import com.squamed.core.rcmops.domain.SchemeProgram
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SchemeProgramRepository : JpaRepository<SchemeProgram, String> {
  fun findByIsActiveTrueOrderBySortOrderAscCodeAsc(): List<SchemeProgram>

  fun findAllByOrderBySortOrderAscCodeAsc(): List<SchemeProgram>
}

interface PreauthRequestRepository : JpaRepository<PreauthRequest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PreauthRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PreauthRequest?

  fun findByHospitalIdAndPatientIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    patientId: UUID,
  ): List<PreauthRequest>
}

interface ClaimSubmissionRepository : JpaRepository<ClaimSubmission, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClaimSubmission>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClaimSubmission?

  fun findByHospitalIdAndPatientIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    patientId: UUID,
  ): List<ClaimSubmission>

  fun findByHospitalIdAndClaimNumber(
    hospitalId: UUID,
    claimNumber: String,
  ): ClaimSubmission?
}

interface DenialAppealRepository : JpaRepository<DenialAppeal, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DenialAppeal>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DenialAppeal?

  fun findByHospitalIdAndClaimIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    claimId: UUID,
  ): List<DenialAppeal>
}

interface RcmArFollowupRepository : JpaRepository<RcmArFollowup, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RcmArFollowup>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmArFollowup?
}
