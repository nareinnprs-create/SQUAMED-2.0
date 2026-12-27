package com.squamed.core.hitlengine.repository

import com.squamed.core.hitlengine.domain.HitlEngineDelegationRule
import com.squamed.core.hitlengine.domain.HitlEngineRoutingAudit
import com.squamed.core.hitlengine.domain.HitlEngineRoutingRequest
import com.squamed.core.hitlengine.domain.HitlEngineRoutingRule
import com.squamed.core.hitlengine.domain.HitlEngineRoutingStep
import com.squamed.core.hitlengine.domain.HitlEngineSlaBreach
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface HitlEngineRoutingRuleRepository : JpaRepository<HitlEngineRoutingRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HitlEngineRoutingRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HitlEngineRoutingRule?
}

interface HitlEngineRoutingRequestRepository : JpaRepository<HitlEngineRoutingRequest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HitlEngineRoutingRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HitlEngineRoutingRequest?
}

interface HitlEngineRoutingStepRepository : JpaRepository<HitlEngineRoutingStep, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HitlEngineRoutingStep>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HitlEngineRoutingStep?

  fun findByHospitalIdAndRequestIdOrderByStepOrderAsc(
    hospitalId: UUID,
    requestId: UUID,
  ): List<HitlEngineRoutingStep>
}

interface HitlEngineDelegationRuleRepository : JpaRepository<HitlEngineDelegationRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HitlEngineDelegationRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HitlEngineDelegationRule?
}

interface HitlEngineSlaBreachRepository : JpaRepository<HitlEngineSlaBreach, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HitlEngineSlaBreach>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HitlEngineSlaBreach?
}

interface HitlEngineRoutingAuditRepository : JpaRepository<HitlEngineRoutingAudit, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<HitlEngineRoutingAudit>
}
