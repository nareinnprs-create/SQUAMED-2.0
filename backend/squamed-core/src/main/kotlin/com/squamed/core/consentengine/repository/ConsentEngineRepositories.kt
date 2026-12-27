package com.squamed.core.consentengine.repository

import com.squamed.core.consentengine.domain.ConsentEngineAccessDecision
import com.squamed.core.consentengine.domain.ConsentEngineBreachAction
import com.squamed.core.consentengine.domain.ConsentEngineBreachWorkflow
import com.squamed.core.consentengine.domain.ConsentEngineEvidenceCheck
import com.squamed.core.consentengine.domain.ConsentEngineFieldRedactionRule
import com.squamed.core.consentengine.domain.ConsentEnginePurposePolicy
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ConsentEnginePurposePolicyRepository : JpaRepository<ConsentEnginePurposePolicy, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConsentEnginePurposePolicy>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsentEnginePurposePolicy?
}

interface ConsentEngineAccessDecisionRepository : JpaRepository<ConsentEngineAccessDecision, UUID> {
  fun findByHospitalIdOrderByDecidedAtDesc(hospitalId: UUID): List<ConsentEngineAccessDecision>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsentEngineAccessDecision?
}

interface ConsentEngineFieldRedactionRuleRepository : JpaRepository<ConsentEngineFieldRedactionRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConsentEngineFieldRedactionRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsentEngineFieldRedactionRule?
}

interface ConsentEngineEvidenceCheckRepository : JpaRepository<ConsentEngineEvidenceCheck, UUID> {
  fun findByHospitalIdOrderByCheckedAtDesc(hospitalId: UUID): List<ConsentEngineEvidenceCheck>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsentEngineEvidenceCheck?
}

interface ConsentEngineBreachWorkflowRepository : JpaRepository<ConsentEngineBreachWorkflow, UUID> {
  fun findByHospitalIdOrderByOpenedAtDesc(hospitalId: UUID): List<ConsentEngineBreachWorkflow>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsentEngineBreachWorkflow?
}

interface ConsentEngineBreachActionRepository : JpaRepository<ConsentEngineBreachAction, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConsentEngineBreachAction>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsentEngineBreachAction?
}
