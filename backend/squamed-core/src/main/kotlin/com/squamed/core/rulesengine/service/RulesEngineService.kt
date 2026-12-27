package com.squamed.core.rulesengine.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.rulesengine.api.RuleDefinitionDto
import com.squamed.core.rulesengine.api.RuleDefinitionRequest
import com.squamed.core.rulesengine.api.RuleEvaluationDto
import com.squamed.core.rulesengine.api.RuleEvaluationRequest
import com.squamed.core.rulesengine.api.RuleSetDto
import com.squamed.core.rulesengine.api.RuleSetRequest
import com.squamed.core.rulesengine.api.RuleStatusRequest
import com.squamed.core.rulesengine.api.RuleTestCaseDto
import com.squamed.core.rulesengine.api.RuleTestCaseRequest
import com.squamed.core.rulesengine.api.RuleTestResultDto
import com.squamed.core.rulesengine.api.RuleTestResultRequest
import com.squamed.core.rulesengine.api.RuleVersionDto
import com.squamed.core.rulesengine.api.RuleVersionRequest
import com.squamed.core.rulesengine.domain.RulesEngineRuleDefinition
import com.squamed.core.rulesengine.domain.RulesEngineRuleEvaluation
import com.squamed.core.rulesengine.domain.RulesEngineRuleSet
import com.squamed.core.rulesengine.domain.RulesEngineRuleTestCase
import com.squamed.core.rulesengine.domain.RulesEngineRuleTestResult
import com.squamed.core.rulesengine.domain.RulesEngineRuleVersionHistory
import com.squamed.core.rulesengine.repository.RulesEngineRuleDefinitionRepository
import com.squamed.core.rulesengine.repository.RulesEngineRuleEvaluationRepository
import com.squamed.core.rulesengine.repository.RulesEngineRuleSetRepository
import com.squamed.core.rulesengine.repository.RulesEngineRuleTestCaseRepository
import com.squamed.core.rulesengine.repository.RulesEngineRuleTestResultRepository
import com.squamed.core.rulesengine.repository.RulesEngineRuleVersionHistoryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class RulesEngineService(
  private val setRepository: RulesEngineRuleSetRepository,
  private val ruleRepository: RulesEngineRuleDefinitionRepository,
  private val evaluationRepository: RulesEngineRuleEvaluationRepository,
  private val versionRepository: RulesEngineRuleVersionHistoryRepository,
  private val testCaseRepository: RulesEngineRuleTestCaseRepository,
  private val testResultRepository: RulesEngineRuleTestResultRepository,
  private val objectMapper: ObjectMapper,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val SET_DOMAINS = setOf("TARIFF", "PACKAGE", "SCHEME", "GST", "DOSE", "RENAL", "PAEDIATRIC", "FEFO", "REORDER")
    val SET_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val RULE_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val EVALUATION_STATUSES = setOf("EVALUATED", "FAILED")
    val VERSION_STATUSES = setOf("PUBLISHED", "SUPERSEDED")
    val TEST_CASE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val TEST_RESULTS = setOf("PASS", "FAIL")
  }

  // --- Rule sets -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun sets(
    hospitalId: UUID,
    domain: String?,
    status: String?,
  ): List<RuleSetDto> {
    val dom = domain?.trim()?.uppercase()?.ifEmpty { null }
    if (dom != null) require(dom in SET_DOMAINS) { "RULESENGINE_DOMAIN_INVALID" }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SET_STATUSES) { "RULESENGINE_SET_STATUS_INVALID" }
    return setRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { dom == null || it.domain == dom }
      .filter { st == null || it.status == st }
      .map { RuleSetDto.from(it) }
  }

  @Transactional
  fun createSet(
    hospitalId: UUID,
    req: RuleSetRequest,
  ): RuleSetDto {
    val setCode = req.setCode?.trim().orEmpty()
    require(setCode.isNotEmpty() && setCode.length <= 80) { "RULESENGINE_SET_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "RULESENGINE_SET_NAME_INVALID" }
    val domain =
      req.domain
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(domain in SET_DOMAINS) { "RULESENGINE_DOMAIN_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DRAFT"
    require(status in SET_STATUSES) { "RULESENGINE_SET_STATUS_INVALID" }
    require(setRepository.findByHospitalIdAndSetCode(hospitalId, setCode) == null) { "RULESENGINE_SET_CODE_DUPLICATE" }
    val saved =
      setRepository.save(
        RulesEngineRuleSet(
          hospitalId = hospitalId,
          setCode = setCode,
          name = name,
          domain = domain,
          status = status,
        ),
      )
    return RuleSetDto.from(saved)
  }

  @Transactional
  fun updateSetStatus(
    id: UUID,
    hospitalId: UUID,
    req: RuleStatusRequest,
  ): RuleSetDto {
    val status = normalize(req.status, SET_STATUSES, "RULESENGINE_SET_STATUS_INVALID")
    val set = setRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RULESENGINE_SET_NOT_FOUND")
    set.status = status
    return RuleSetDto.from(setRepository.save(set))
  }

  // --- Rules ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun rules(
    hospitalId: UUID,
    setId: UUID?,
    status: String?,
  ): List<RuleDefinitionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RULE_STATUSES) { "RULESENGINE_RULE_STATUS_INVALID" }
    return ruleRepository
      .findByHospitalIdOrderByPriorityAscRuleCodeAsc(hospitalId)
      .filter { setId == null || it.setId == setId }
      .filter { st == null || it.status == st }
      .map { RuleDefinitionDto.from(it) }
  }

  @Transactional
  fun createRule(
    hospitalId: UUID,
    req: RuleDefinitionRequest,
  ): RuleDefinitionDto {
    val ruleCode = req.ruleCode?.trim().orEmpty()
    require(ruleCode.isNotEmpty() && ruleCode.length <= 80) { "RULESENGINE_RULE_CODE_INVALID" }
    req.setId?.let {
      requireNotNull(setRepository.findByIdAndHospitalId(it, hospitalId)) { "RULESENGINE_SET_NOT_FOUND" }
    }
    val condition = validateJson(req.conditionJson, "RULESENGINE_CONDITION_INVALID")
    val action = validateJson(req.actionJson, "RULESENGINE_ACTION_INVALID")
    val priority = req.priority ?: 100
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DRAFT"
    require(status in RULE_STATUSES) { "RULESENGINE_RULE_STATUS_INVALID" }
    val saved =
      ruleRepository.save(
        RulesEngineRuleDefinition(
          hospitalId = hospitalId,
          ruleCode = ruleCode,
          setId = req.setId,
          conditionJson = condition,
          actionJson = action,
          priority = priority,
          status = status,
        ),
      )
    return RuleDefinitionDto.from(saved)
  }

  @Transactional
  fun updateRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: RuleStatusRequest,
  ): RuleDefinitionDto {
    val status = normalize(req.status, RULE_STATUSES, "RULESENGINE_RULE_STATUS_INVALID")
    val rule = ruleRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RULESENGINE_RULE_NOT_FOUND")
    rule.status = status
    return RuleDefinitionDto.from(ruleRepository.save(rule))
  }

  // --- Evaluations ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun evaluations(
    hospitalId: UUID,
    setCode: String?,
    status: String?,
  ): List<RuleEvaluationDto> {
    val code = setCode?.trim()?.ifEmpty { null }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in EVALUATION_STATUSES) { "RULESENGINE_EVALUATION_STATUS_INVALID" }
    return evaluationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { code == null || it.setCode == code }
      .filter { st == null || it.status == st }
      .map { RuleEvaluationDto.from(it) }
  }

  @Transactional
  fun createEvaluation(
    hospitalId: UUID,
    userId: UUID?,
    req: RuleEvaluationRequest,
  ): RuleEvaluationDto {
    val setCode = req.setCode?.trim().orEmpty()
    require(setCode.isNotEmpty() && setCode.length <= 80) { "RULESENGINE_SET_CODE_INVALID" }
    val set = setRepository.findByHospitalIdAndSetCode(hospitalId, setCode) ?: throw IllegalArgumentException("RULESENGINE_SET_NOT_FOUND")
    val inputJson = req.inputJson?.trim().orEmpty()
    require(inputJson.isNotEmpty()) { "RULESENGINE_INPUT_REQUIRED" }
    val now = Instant.now()
    val inputNode = runCatching { objectMapper.readTree(inputJson) }.getOrNull()
    if (inputNode == null || inputNode.isMissingNode) {
      val failed =
        evaluationRepository.save(
          RulesEngineRuleEvaluation(
            hospitalId = hospitalId,
            setCode = setCode,
            inputJson = inputJson,
            outputJson = null,
            status = "FAILED",
            evaluatedBy = userId,
            evaluatedAt = now,
          ),
        )
      return RuleEvaluationDto.from(failed)
    }
    val activeRules =
      ruleRepository
        .findByHospitalIdOrderByPriorityAscRuleCodeAsc(hospitalId)
        .filter { it.setId == set.id && it.status == "ACTIVE" }
        .sortedWith(compareBy({ it.priority }, { it.ruleCode }, { it.id?.toString().orEmpty() }))
    val outputJson = evaluate(activeRules, inputNode)
    val saved =
      evaluationRepository.save(
        RulesEngineRuleEvaluation(
          hospitalId = hospitalId,
          setCode = setCode,
          inputJson = inputJson,
          outputJson = outputJson,
          status = "EVALUATED",
          evaluatedBy = userId,
          evaluatedAt = now,
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "rulesengine.evaluated",
        occurredAt = now,
        source = "rulesengine",
        entityType = "rule_evaluation",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "evaluationId" to saved.id,
            "setCode" to saved.setCode,
            "status" to saved.status,
            "evaluatedBy" to userId,
            "location" to "RULES_ENGINE",
          ),
      ),
    )
    return RuleEvaluationDto.from(saved)
  }

  // --- Versions ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun versions(
    hospitalId: UUID,
    ruleId: UUID?,
    status: String?,
  ): List<RuleVersionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in VERSION_STATUSES) { "RULESENGINE_VERSION_STATUS_INVALID" }
    val rows =
      if (ruleId != null) {
        versionRepository.findByHospitalIdAndRuleIdOrderByVersionDesc(hospitalId, ruleId)
      } else {
        versionRepository.findByHospitalIdOrderByVersionDesc(hospitalId)
      }
    return rows.filter { st == null || it.status == st }.map { RuleVersionDto.from(it) }
  }

  @Transactional
  fun publishVersion(
    hospitalId: UUID,
    userId: UUID?,
    req: RuleVersionRequest,
  ): RuleVersionDto {
    val now = Instant.now()
    val rule = req.ruleId?.let { ruleRepository.findByIdAndHospitalId(it, hospitalId) ?: throw IllegalArgumentException("RULESENGINE_RULE_NOT_FOUND") }
    val existing =
      if (rule != null) {
        versionRepository.findByHospitalIdAndRuleIdOrderByVersionDesc(hospitalId, rule.id!!)
      } else {
        versionRepository.findByHospitalIdOrderByVersionDesc(hospitalId)
      }
    val nextVersion = (existing.maxOfOrNull { it.version } ?: 0) + 1
    val snapshot =
      validateJson(req.snapshotJson, "RULESENGINE_SNAPSHOT_INVALID")
        ?: rule?.let { ruleSnapshot(it) }
        ?: throw IllegalArgumentException("RULESENGINE_SNAPSHOT_REQUIRED")
    val toSupersede = existing.filter { it.status == "PUBLISHED" }
    toSupersede.forEach { it.status = "SUPERSEDED" }
    if (toSupersede.isNotEmpty()) versionRepository.saveAll(toSupersede)
    val saved =
      versionRepository.save(
        RulesEngineRuleVersionHistory(
          hospitalId = hospitalId,
          version = nextVersion,
          ruleId = rule?.id,
          snapshotJson = snapshot,
          status = "PUBLISHED",
          publishedBy = userId,
          publishedAt = now,
        ),
      )
    if (rule != null) {
      rule.version = nextVersion
      ruleRepository.save(rule)
    }
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "rulesengine.rule_published",
        occurredAt = now,
        source = "rulesengine",
        entityType = "rule_version_history",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "versionId" to saved.id,
            "ruleId" to saved.ruleId,
            "version" to saved.version,
            "status" to saved.status,
            "publishedBy" to userId,
            "location" to "RULES_ENGINE",
          ),
      ),
    )
    return RuleVersionDto.from(saved)
  }

  // --- Test cases ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun testCases(
    hospitalId: UUID,
    setId: UUID?,
    status: String?,
  ): List<RuleTestCaseDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TEST_CASE_STATUSES) { "RULESENGINE_TEST_CASE_STATUS_INVALID" }
    return testCaseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { setId == null || it.setId == setId }
      .filter { st == null || it.status == st }
      .map { RuleTestCaseDto.from(it) }
  }

  @Transactional
  fun createTestCase(
    hospitalId: UUID,
    req: RuleTestCaseRequest,
  ): RuleTestCaseDto {
    req.setId?.let {
      requireNotNull(setRepository.findByIdAndHospitalId(it, hospitalId)) { "RULESENGINE_SET_NOT_FOUND" }
    }
    val input = validateJson(req.inputJson, "RULESENGINE_INPUT_INVALID")
    val expected = validateJson(req.expectedJson, "RULESENGINE_EXPECTED_INVALID")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in TEST_CASE_STATUSES) { "RULESENGINE_TEST_CASE_STATUS_INVALID" }
    val saved =
      testCaseRepository.save(
        RulesEngineRuleTestCase(
          hospitalId = hospitalId,
          setId = req.setId,
          inputJson = input,
          expectedJson = expected,
          status = status,
        ),
      )
    return RuleTestCaseDto.from(saved)
  }

  @Transactional
  fun updateTestCaseStatus(
    id: UUID,
    hospitalId: UUID,
    req: RuleStatusRequest,
  ): RuleTestCaseDto {
    val status = normalize(req.status, TEST_CASE_STATUSES, "RULESENGINE_TEST_CASE_STATUS_INVALID")
    val testCase = testCaseRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RULESENGINE_TEST_CASE_NOT_FOUND")
    testCase.status = status
    return RuleTestCaseDto.from(testCaseRepository.save(testCase))
  }

  // --- Test results --------------------------------------------------------
  @Transactional(readOnly = true)
  fun testResults(
    hospitalId: UUID,
    caseId: UUID?,
    result: String?,
  ): List<RuleTestResultDto> {
    val res = result?.trim()?.uppercase()?.ifEmpty { null }
    if (res != null) require(res in TEST_RESULTS) { "RULESENGINE_TEST_RESULT_INVALID" }
    return testResultRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { caseId == null || it.caseId == caseId }
      .filter { res == null || it.result == res }
      .map { RuleTestResultDto.from(it) }
  }

  @Transactional
  fun createTestResult(
    hospitalId: UUID,
    req: RuleTestResultRequest,
  ): RuleTestResultDto {
    req.caseId?.let {
      requireNotNull(testCaseRepository.findByIdAndHospitalId(it, hospitalId)) { "RULESENGINE_TEST_CASE_NOT_FOUND" }
    }
    val result = normalize(req.result, TEST_RESULTS, "RULESENGINE_TEST_RESULT_INVALID")
    val actual = validateJson(req.actualJson, "RULESENGINE_ACTUAL_INVALID")
    val saved =
      testResultRepository.save(
        RulesEngineRuleTestResult(
          hospitalId = hospitalId,
          caseId = req.caseId,
          result = result,
          actualJson = actual,
          status = "COMPLETED",
          ranAt = req.ranAt ?: Instant.now(),
        ),
      )
    return RuleTestResultDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val sets = setRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val rules = ruleRepository.findByHospitalIdOrderByPriorityAscRuleCodeAsc(hospitalId)
    val evaluations = evaluationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val versions = versionRepository.findByHospitalIdOrderByVersionDesc(hospitalId)
    val testCases = testCaseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val results = testResultRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeSets" to sets.count { it.status == "ACTIVE" },
      "activeRules" to rules.count { it.status == "ACTIVE" },
      "evaluations" to evaluations.size,
      "publishedVersions" to versions.count { it.status == "PUBLISHED" },
      "activeTestCases" to testCases.count { it.status == "ACTIVE" },
      "passingTestResults" to results.count { it.result == "PASS" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalize(
    raw: String?,
    allowed: Set<String>,
    code: String,
  ): String {
    val value = raw?.trim()?.uppercase().orEmpty()
    require(value in allowed) { code }
    return value
  }

  private fun validateJson(
    raw: String?,
    code: String,
  ): String? {
    val text = raw?.trim()?.ifEmpty { null } ?: return null
    val parsed = runCatching { objectMapper.readTree(text) }.getOrNull()
    require(parsed != null && !parsed.isMissingNode) { code }
    return text
  }

  private fun ruleSnapshot(rule: RulesEngineRuleDefinition): String =
    objectMapper.writeValueAsString(
      mapOf(
        "ruleId" to rule.id,
        "setId" to rule.setId,
        "ruleCode" to rule.ruleCode,
        "conditionJson" to rule.conditionJson,
        "actionJson" to rule.actionJson,
        "priority" to rule.priority,
        "version" to rule.version,
        "status" to rule.status,
      ),
    )

  /** Deterministic local evaluator: active rules in priority order, matching actions merged, echo when nothing matches. */
  private fun evaluate(
    rules: List<RulesEngineRuleDefinition>,
    input: JsonNode,
  ): String {
    var result: JsonNode? = null
    for (rule in rules) {
      if (!matchesCondition(rule.conditionJson, input)) continue
      val actionText = rule.actionJson?.trim()?.ifEmpty { null } ?: continue
      val action = runCatching { objectMapper.readTree(actionText) }.getOrNull() ?: continue
      if (action.isObject) {
        val existing = result
        val base: ObjectNode =
          if (existing != null && existing.isObject) {
            existing as ObjectNode
          } else {
            objectMapper.createObjectNode()
          }
        base.setAll<ObjectNode>(action as ObjectNode)
        result = base
      } else {
        result = action
      }
    }
    return (result ?: input).toString()
  }

  private fun matchesCondition(
    conditionJson: String?,
    input: JsonNode,
  ): Boolean {
    val text = conditionJson?.trim()?.ifEmpty { null } ?: return true
    val condition = runCatching { objectMapper.readTree(text) }.getOrNull() ?: return false
    return evalCondition(condition, input)
  }

  private fun evalCondition(
    condition: JsonNode,
    input: JsonNode,
  ): Boolean {
    if (condition.isNull || condition.isMissingNode) return true
    if (condition.isArray) return condition.all { evalCondition(it, input) }
    if (!condition.isObject) return false
    val field = condition.get("field")
    if (field != null && field.isTextual) {
      val op =
        condition.get("op")?.asText()?.lowercase()
          ?: condition.get("operator")?.asText()?.lowercase()
          ?: "eq"
      return compare(resolveField(input, field.asText()), op, condition.get("value"))
    }
    val all = condition.get("all")
    if (all != null && all.isArray) return all.all { evalCondition(it, input) }
    val any = condition.get("any")
    if (any != null && any.isArray) return any.any { evalCondition(it, input) }
    return condition.size() == 0
  }

  private fun resolveField(
    input: JsonNode,
    path: String,
  ): JsonNode {
    var current: JsonNode = input
    for (segment in path.split(".")) {
      current = current.path(segment)
    }
    return current
  }

  private fun compare(
    field: JsonNode,
    op: String,
    expected: JsonNode?,
  ): Boolean {
    val missing = field.isMissingNode || field.isNull
    return when (op) {
      "exists" -> {
        val want = expected?.takeIf { it.isBoolean }?.asBoolean() ?: true
        if (want) !missing else missing
      }

      "eq", "==", "equals" -> {
        if (missing) expected == null || expected.isNull else nodesEqual(field, expected)
      }

      "ne", "!=", "not_equals" -> {
        !(if (missing) expected == null || expected.isNull else nodesEqual(field, expected))
      }

      "gt", ">", "gte", ">=", "lt", "<", "lte", "<=" -> {
        if (missing) return false
        val left = toDecimal(field) ?: return false
        val right = expected?.let { toDecimal(it) } ?: return false
        val cmp = left.compareTo(right)
        when (op) {
          "gt", ">" -> cmp > 0
          "gte", ">=" -> cmp >= 0
          "lt", "<" -> cmp < 0
          else -> cmp <= 0
        }
      }

      "contains" -> {
        if (missing || expected == null) {
          false
        } else if (field.isArray) {
          field.any { nodesEqual(it, expected) }
        } else {
          field.asText().contains(expected.asText())
        }
      }

      "in" -> {
        !missing && expected != null && expected.isArray && expected.any { nodesEqual(field, it) }
      }

      else -> {
        false
      }
    }
  }

  private fun nodesEqual(
    a: JsonNode,
    b: JsonNode?,
  ): Boolean {
    if (b == null) return false
    if (a.isNull || b.isNull) return a.isNull && b.isNull
    if (a.isNumber || b.isNumber) {
      val left = toDecimal(a) ?: return false
      val right = toDecimal(b) ?: return false
      return left.compareTo(right) == 0
    }
    if (a.isBoolean || b.isBoolean) return a.asBoolean() == b.asBoolean()
    return a.asText() == b.asText()
  }

  private fun toDecimal(node: JsonNode): BigDecimal? =
    when {
      node.isNull || node.isMissingNode -> null
      node.isNumber -> node.decimalValue()
      else -> node.asText().trim().toBigDecimalOrNull()
    }
}
