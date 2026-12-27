package com.squamed.core.rulesengine.api

import com.squamed.core.rulesengine.domain.RulesEngineRuleDefinition
import com.squamed.core.rulesengine.domain.RulesEngineRuleEvaluation
import com.squamed.core.rulesengine.domain.RulesEngineRuleSet
import com.squamed.core.rulesengine.domain.RulesEngineRuleTestCase
import com.squamed.core.rulesengine.domain.RulesEngineRuleTestResult
import com.squamed.core.rulesengine.domain.RulesEngineRuleVersionHistory
import java.time.Instant
import java.util.UUID

data class RuleSetDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val setCode: String,
  val name: String,
  val domain: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RulesEngineRuleSet) =
      RuleSetDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        setCode = entity.setCode,
        name = entity.name,
        domain = entity.domain,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RuleSetRequest(
  val setCode: String? = null,
  val name: String? = null,
  val domain: String? = null,
  val status: String? = null,
)

data class RuleDefinitionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val setId: UUID?,
  val ruleCode: String,
  val conditionJson: String?,
  val actionJson: String?,
  val priority: Int,
  val version: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RulesEngineRuleDefinition) =
      RuleDefinitionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        setId = entity.setId,
        ruleCode = entity.ruleCode,
        conditionJson = entity.conditionJson,
        actionJson = entity.actionJson,
        priority = entity.priority,
        version = entity.version,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RuleDefinitionRequest(
  val setId: UUID? = null,
  val ruleCode: String? = null,
  val conditionJson: String? = null,
  val actionJson: String? = null,
  val priority: Int? = null,
  val status: String? = null,
)

data class RuleStatusRequest(
  val status: String? = null,
)

data class RuleEvaluationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val setCode: String,
  val inputJson: String?,
  val outputJson: String?,
  val status: String,
  val evaluatedBy: UUID?,
  val evaluatedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RulesEngineRuleEvaluation) =
      RuleEvaluationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        setCode = entity.setCode,
        inputJson = entity.inputJson,
        outputJson = entity.outputJson,
        status = entity.status,
        evaluatedBy = entity.evaluatedBy,
        evaluatedAt = entity.evaluatedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RuleEvaluationRequest(
  val setCode: String? = null,
  val inputJson: String? = null,
)

data class RuleVersionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleId: UUID?,
  val version: Int,
  val snapshotJson: String?,
  val status: String,
  val publishedBy: UUID?,
  val publishedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RulesEngineRuleVersionHistory) =
      RuleVersionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ruleId = entity.ruleId,
        version = entity.version,
        snapshotJson = entity.snapshotJson,
        status = entity.status,
        publishedBy = entity.publishedBy,
        publishedAt = entity.publishedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RuleVersionRequest(
  val ruleId: UUID? = null,
  val snapshotJson: String? = null,
)

data class RuleTestCaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val setId: UUID?,
  val inputJson: String?,
  val expectedJson: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RulesEngineRuleTestCase) =
      RuleTestCaseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        setId = entity.setId,
        inputJson = entity.inputJson,
        expectedJson = entity.expectedJson,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RuleTestCaseRequest(
  val setId: UUID? = null,
  val inputJson: String? = null,
  val expectedJson: String? = null,
  val status: String? = null,
)

data class RuleTestResultDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val result: String,
  val actualJson: String?,
  val status: String,
  val ranAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RulesEngineRuleTestResult) =
      RuleTestResultDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseId = entity.caseId,
        result = entity.result,
        actualJson = entity.actualJson,
        status = entity.status,
        ranAt = entity.ranAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RuleTestResultRequest(
  val caseId: UUID? = null,
  val result: String? = null,
  val actualJson: String? = null,
  val ranAt: Instant? = null,
)
