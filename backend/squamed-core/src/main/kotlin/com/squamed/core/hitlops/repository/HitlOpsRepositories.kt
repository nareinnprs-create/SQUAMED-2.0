package com.squamed.core.hitlops.repository

import com.squamed.core.hitlops.domain.HitlApprovalActionLog
import com.squamed.core.hitlops.domain.HitlApprovalDelegation
import com.squamed.core.hitlops.domain.HitlApprovalRequest
import com.squamed.core.hitlops.domain.HitlApprovalRule
import com.squamed.core.hitlops.domain.HitlApprovalStep
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface HitlApprovalRequestRepository : JpaRepository<HitlApprovalRequest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HitlApprovalRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HitlApprovalRequest?
}

interface HitlApprovalStepRepository : JpaRepository<HitlApprovalStep, UUID> {
  fun findByRequestIdOrderByStepOrderAsc(requestId: UUID): List<HitlApprovalStep>
}

interface HitlApprovalRuleRepository : JpaRepository<HitlApprovalRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HitlApprovalRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HitlApprovalRule?
}

interface HitlApprovalDelegationRepository : JpaRepository<HitlApprovalDelegation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HitlApprovalDelegation>
}

interface HitlApprovalActionLogRepository : JpaRepository<HitlApprovalActionLog, UUID> {
  fun findByRequestIdOrderByOccurredAtDesc(requestId: UUID): List<HitlApprovalActionLog>

  fun findByRequestIdInOrderByOccurredAtDesc(requestIds: Collection<UUID>): List<HitlApprovalActionLog>
}
