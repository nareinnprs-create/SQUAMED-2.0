package com.squamed.core.rulesengine.repository

import com.squamed.core.rulesengine.domain.RulesEngineRuleDefinition
import com.squamed.core.rulesengine.domain.RulesEngineRuleEvaluation
import com.squamed.core.rulesengine.domain.RulesEngineRuleSet
import com.squamed.core.rulesengine.domain.RulesEngineRuleTestCase
import com.squamed.core.rulesengine.domain.RulesEngineRuleTestResult
import com.squamed.core.rulesengine.domain.RulesEngineRuleVersionHistory
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface RulesEngineRuleSetRepository : JpaRepository<RulesEngineRuleSet, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RulesEngineRuleSet>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RulesEngineRuleSet?

  fun findByHospitalIdAndSetCode(
    hospitalId: UUID,
    setCode: String,
  ): RulesEngineRuleSet?
}

interface RulesEngineRuleDefinitionRepository : JpaRepository<RulesEngineRuleDefinition, UUID> {
  fun findByHospitalIdOrderByPriorityAscRuleCodeAsc(hospitalId: UUID): List<RulesEngineRuleDefinition>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RulesEngineRuleDefinition?
}

interface RulesEngineRuleEvaluationRepository : JpaRepository<RulesEngineRuleEvaluation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RulesEngineRuleEvaluation>
}

interface RulesEngineRuleVersionHistoryRepository : JpaRepository<RulesEngineRuleVersionHistory, UUID> {
  fun findByHospitalIdOrderByVersionDesc(hospitalId: UUID): List<RulesEngineRuleVersionHistory>

  fun findByHospitalIdAndRuleIdOrderByVersionDesc(
    hospitalId: UUID,
    ruleId: UUID,
  ): List<RulesEngineRuleVersionHistory>
}

interface RulesEngineRuleTestCaseRepository : JpaRepository<RulesEngineRuleTestCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RulesEngineRuleTestCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RulesEngineRuleTestCase?
}

interface RulesEngineRuleTestResultRepository : JpaRepository<RulesEngineRuleTestResult, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RulesEngineRuleTestResult>
}
