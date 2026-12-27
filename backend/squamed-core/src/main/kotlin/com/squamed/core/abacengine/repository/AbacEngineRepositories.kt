package com.squamed.core.abacengine.repository

import com.squamed.core.abacengine.domain.AbacEngineAccessCheckLog
import com.squamed.core.abacengine.domain.AbacEngineBreakGlassGrant
import com.squamed.core.abacengine.domain.AbacEngineBreakGlassReview
import com.squamed.core.abacengine.domain.AbacEnginePolicy
import com.squamed.core.abacengine.domain.AbacEngineScopeAssignment
import com.squamed.core.abacengine.domain.AbacEngineSessionPolicy
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AbacEnginePolicyRepository : JpaRepository<AbacEnginePolicy, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AbacEnginePolicy>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AbacEnginePolicy?
}

interface AbacEngineScopeAssignmentRepository : JpaRepository<AbacEngineScopeAssignment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AbacEngineScopeAssignment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AbacEngineScopeAssignment?
}

interface AbacEngineAccessCheckLogRepository : JpaRepository<AbacEngineAccessCheckLog, UUID> {
  fun findByHospitalIdOrderByCheckedAtDesc(hospitalId: UUID): List<AbacEngineAccessCheckLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AbacEngineAccessCheckLog?
}

interface AbacEngineBreakGlassGrantRepository : JpaRepository<AbacEngineBreakGlassGrant, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AbacEngineBreakGlassGrant>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AbacEngineBreakGlassGrant?
}

interface AbacEngineBreakGlassReviewRepository : JpaRepository<AbacEngineBreakGlassReview, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AbacEngineBreakGlassReview>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AbacEngineBreakGlassReview?
}

interface AbacEngineSessionPolicyRepository : JpaRepository<AbacEngineSessionPolicy, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AbacEngineSessionPolicy>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AbacEngineSessionPolicy?
}
