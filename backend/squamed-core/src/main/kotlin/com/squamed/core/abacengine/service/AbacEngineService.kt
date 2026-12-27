package com.squamed.core.abacengine.service

import com.squamed.core.abacengine.api.AbacEngineAccessCheckDto
import com.squamed.core.abacengine.api.AbacEngineBreakGlassGrantDto
import com.squamed.core.abacengine.api.AbacEngineBreakGlassRequest
import com.squamed.core.abacengine.api.AbacEngineBreakGlassReviewDto
import com.squamed.core.abacengine.api.AbacEngineBreakGlassReviewRequest
import com.squamed.core.abacengine.api.AbacEngineBreakGlassReviewStatusRequest
import com.squamed.core.abacengine.api.AbacEngineBreakGlassStatusRequest
import com.squamed.core.abacengine.api.AbacEngineEvaluateRequest
import com.squamed.core.abacengine.api.AbacEnginePolicyDto
import com.squamed.core.abacengine.api.AbacEnginePolicyRequest
import com.squamed.core.abacengine.api.AbacEnginePolicyStatusRequest
import com.squamed.core.abacengine.api.AbacEngineScopeAssignmentDto
import com.squamed.core.abacengine.api.AbacEngineScopeAssignmentRequest
import com.squamed.core.abacengine.api.AbacEngineScopeAssignmentStatusRequest
import com.squamed.core.abacengine.api.AbacEngineSessionPolicyDto
import com.squamed.core.abacengine.api.AbacEngineSessionPolicyRequest
import com.squamed.core.abacengine.api.AbacEngineSessionPolicyStatusRequest
import com.squamed.core.abacengine.domain.AbacEngineAccessCheckLog
import com.squamed.core.abacengine.domain.AbacEngineBreakGlassGrant
import com.squamed.core.abacengine.domain.AbacEngineBreakGlassReview
import com.squamed.core.abacengine.domain.AbacEnginePolicy
import com.squamed.core.abacengine.domain.AbacEngineScopeAssignment
import com.squamed.core.abacengine.domain.AbacEngineSessionPolicy
import com.squamed.core.abacengine.repository.AbacEngineAccessCheckLogRepository
import com.squamed.core.abacengine.repository.AbacEngineBreakGlassGrantRepository
import com.squamed.core.abacengine.repository.AbacEngineBreakGlassReviewRepository
import com.squamed.core.abacengine.repository.AbacEnginePolicyRepository
import com.squamed.core.abacengine.repository.AbacEngineScopeAssignmentRepository
import com.squamed.core.abacengine.repository.AbacEngineSessionPolicyRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class AbacEngineService(
  private val policyRepository: AbacEnginePolicyRepository,
  private val assignmentRepository: AbacEngineScopeAssignmentRepository,
  private val checkLogRepository: AbacEngineAccessCheckLogRepository,
  private val breakGlassGrantRepository: AbacEngineBreakGlassGrantRepository,
  private val breakGlassReviewRepository: AbacEngineBreakGlassReviewRepository,
  private val sessionPolicyRepository: AbacEngineSessionPolicyRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val POLICY_ACTIONS = setOf("ALLOW", "DENY")
    val POLICY_STATUSES = setOf("ACTIVE", "INACTIVE")
    val ASSIGNMENT_STATUSES = setOf("ACTIVE", "INACTIVE")
    val CHECK_DECISIONS = setOf("ALLOW", "DENY")
    val BREAK_GLASS_STATUSES = setOf("REQUESTED", "APPROVED", "REJECTED", "EXPIRED")
    val REVIEW_STATUSES = setOf("PENDING", "APPROVED", "ESCALATED")
    val SESSION_POLICY_STATUSES = setOf("ACTIVE", "INACTIVE")
    private const val BREAK_GLASS_DURATION_SECONDS = 3600L
  }

  // --- Policies ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun policies(
    hospitalId: UUID,
    status: String?,
    roleCode: String?,
    resourceType: String?,
  ): List<AbacEnginePolicyDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in POLICY_STATUSES) { "ABACENGINE_POLICY_STATUS_INVALID" }
    val role = roleCode?.trim()?.uppercase()?.ifEmpty { null }
    val resource = resourceType?.trim()?.uppercase()?.ifEmpty { null }
    return policyRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { role == null || it.roleCode == role }
      .filter { resource == null || it.resourceType == resource }
      .map { AbacEnginePolicyDto.from(it) }
  }

  @Transactional
  fun createPolicy(
    hospitalId: UUID,
    req: AbacEnginePolicyRequest,
  ): AbacEnginePolicyDto {
    val policyCode = req.policyCode?.trim().orEmpty()
    require(policyCode.isNotEmpty() && policyCode.length <= 80) { "ABACENGINE_POLICY_CODE_INVALID" }
    val roleCode =
      req.roleCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(roleCode.isNotEmpty() && roleCode.length <= 80) { "ABACENGINE_POLICY_ROLE_INVALID" }
    val resourceType =
      req.resourceType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(resourceType.isNotEmpty() && resourceType.length <= 120) { "ABACENGINE_POLICY_RESOURCE_INVALID" }
    val action =
      req.action
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(action in POLICY_ACTIONS) { "ABACENGINE_POLICY_ACTION_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in POLICY_STATUSES) { "ABACENGINE_POLICY_STATUS_INVALID" }
    val saved =
      policyRepository.save(
        AbacEnginePolicy(
          hospitalId = hospitalId,
          policyCode = policyCode,
          roleCode = roleCode,
          resourceType = resourceType,
          departmentScope =
            req.departmentScope
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          locationScope =
            req.locationScope
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          encounterScope =
            req.encounterScope
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          action = action,
          status = status,
        ),
      )
    return AbacEnginePolicyDto.from(saved)
  }

  @Transactional
  fun updatePolicyStatus(
    id: UUID,
    hospitalId: UUID,
    req: AbacEnginePolicyStatusRequest,
  ): AbacEnginePolicyDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in POLICY_STATUSES) { "ABACENGINE_POLICY_STATUS_INVALID" }
    val policy =
      policyRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ABACENGINE_POLICY_NOT_FOUND")
    policy.status = status
    return AbacEnginePolicyDto.from(policyRepository.save(policy))
  }

  // --- Scope assignments ---------------------------------------------------
  @Transactional(readOnly = true)
  fun assignments(
    hospitalId: UUID,
    status: String?,
    userId: UUID?,
    roleCode: String?,
  ): List<AbacEngineScopeAssignmentDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ASSIGNMENT_STATUSES) { "ABACENGINE_ASSIGNMENT_STATUS_INVALID" }
    val role = roleCode?.trim()?.uppercase()?.ifEmpty { null }
    return assignmentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { userId == null || it.userId == userId }
      .filter { role == null || it.roleCode == role }
      .map { AbacEngineScopeAssignmentDto.from(it) }
  }

  @Transactional
  fun createAssignment(
    hospitalId: UUID,
    req: AbacEngineScopeAssignmentRequest,
  ): AbacEngineScopeAssignmentDto {
    val userId = req.userId
    val roleCode =
      req.roleCode
        ?.trim()
        ?.uppercase()
        ?.take(80)
        ?.ifEmpty { null }
    val department =
      req.department
        ?.trim()
        ?.take(120)
        ?.ifEmpty { null }
    val location =
      req.location
        ?.trim()
        ?.take(120)
        ?.ifEmpty { null }
    require(userId != null || roleCode != null || department != null || location != null) {
      "ABACENGINE_ASSIGNMENT_SCOPE_REQUIRED"
    }
    val saved =
      assignmentRepository.save(
        AbacEngineScopeAssignment(
          hospitalId = hospitalId,
          userId = userId,
          roleCode = roleCode,
          department = department,
          location = location,
          status = "ACTIVE",
        ),
      )
    return AbacEngineScopeAssignmentDto.from(saved)
  }

  @Transactional
  fun updateAssignmentStatus(
    id: UUID,
    hospitalId: UUID,
    req: AbacEngineScopeAssignmentStatusRequest,
  ): AbacEngineScopeAssignmentDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ASSIGNMENT_STATUSES) { "ABACENGINE_ASSIGNMENT_STATUS_INVALID" }
    val assignment =
      assignmentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ABACENGINE_ASSIGNMENT_NOT_FOUND")
    assignment.status = status
    return AbacEngineScopeAssignmentDto.from(assignmentRepository.save(assignment))
  }

  // --- Access checks -------------------------------------------------------
  @Transactional(readOnly = true)
  fun checks(
    hospitalId: UUID,
    decision: String?,
    userId: UUID?,
    resourceType: String?,
  ): List<AbacEngineAccessCheckDto> {
    val dec = decision?.trim()?.uppercase()?.ifEmpty { null }
    if (dec != null) require(dec in CHECK_DECISIONS) { "ABACENGINE_CHECK_DECISION_INVALID" }
    val resource = resourceType?.trim()?.uppercase()?.ifEmpty { null }
    return checkLogRepository
      .findByHospitalIdOrderByCheckedAtDesc(hospitalId)
      .filter { dec == null || it.decision == dec }
      .filter { userId == null || it.userId == userId }
      .filter { resource == null || it.resourceType == resource }
      .map { AbacEngineAccessCheckDto.from(it) }
  }

  @Transactional
  fun evaluate(
    hospitalId: UUID,
    req: AbacEngineEvaluateRequest,
  ): AbacEngineAccessCheckDto {
    val roleCode =
      req.roleCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(roleCode.isNotEmpty()) { "ABACENGINE_EVALUATE_ROLE_REQUIRED" }
    val resourceType =
      req.resourceType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(resourceType.isNotEmpty()) { "ABACENGINE_EVALUATE_RESOURCE_REQUIRED" }
    val department = req.department?.trim()?.ifEmpty { null }
    val location = req.location?.trim()?.ifEmpty { null }
    val encounterId = req.encounterId

    val matching =
      policyRepository
        .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
        .filter { it.status == "ACTIVE" }
        .filter { it.roleCode == roleCode }
        .filter { it.resourceType == resourceType }
        .filter { policyMatches(it, department, location, encounterId) }

    val denies = matching.filter { it.action == "DENY" }
    val allows = matching.filter { it.action == "ALLOW" }
    val decision: String
    val reason: String
    when {
      denies.isNotEmpty() -> {
        decision = "DENY"
        reason = "ABACENGINE_DENIED_BY_POLICY:" + denies.joinToString(",") { it.policyCode }
      }

      allows.isNotEmpty() -> {
        decision = "ALLOW"
        reason = "ABACENGINE_ALLOWED_BY_POLICY:" + allows.joinToString(",") { it.policyCode }
      }

      else -> {
        decision = "DENY"
        reason = "ABACENGINE_DEFAULT_DENY"
      }
    }

    val saved =
      checkLogRepository.save(
        AbacEngineAccessCheckLog(
          hospitalId = hospitalId,
          userId = req.userId,
          roleCode = roleCode,
          resourceType = resourceType,
          resourceId =
            req.resourceId
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          department = department,
          location = location,
          encounterId = encounterId,
          decision = decision,
          reason = reason,
          checkedAt = Instant.now(),
          status = "LOGGED",
        ),
      )
    if (decision == "DENY") {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "abacengine.denied",
          occurredAt = Instant.now(),
          source = "abacengine",
          entityType = "access_check_log",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "checkId" to saved.id,
              "userId" to saved.userId,
              "roleCode" to saved.roleCode,
              "resourceType" to saved.resourceType,
              "resourceId" to saved.resourceId,
              "department" to saved.department,
              "location" to saved.location,
              "encounterId" to saved.encounterId,
              "decision" to saved.decision,
              "reason" to saved.reason,
              "location" to "ABAC_ENGINE",
            ),
        ),
      )
    }
    return AbacEngineAccessCheckDto.from(saved)
  }

  private fun policyMatches(
    policy: AbacEnginePolicy,
    department: String?,
    location: String?,
    encounterId: UUID?,
  ): Boolean {
    if (policy.departmentScope != null && !policy.departmentScope.equals(department, ignoreCase = true)) return false
    if (policy.locationScope != null && !policy.locationScope.equals(location, ignoreCase = true)) return false
    if (policy.encounterScope != null && !policy.encounterScope.equals(encounterId?.toString(), ignoreCase = true)) return false
    return true
  }

  // --- Break-glass grants --------------------------------------------------
  @Transactional(readOnly = true)
  fun breakGlassGrants(
    hospitalId: UUID,
    status: String?,
    userId: UUID?,
    patientId: UUID?,
  ): List<AbacEngineBreakGlassGrantDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BREAK_GLASS_STATUSES) { "ABACENGINE_BREAK_GLASS_STATUS_INVALID" }
    return breakGlassGrantRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { userId == null || it.userId == userId }
      .filter { patientId == null || it.patientId == patientId }
      .map { AbacEngineBreakGlassGrantDto.from(it) }
  }

  @Transactional
  fun createBreakGlass(
    hospitalId: UUID,
    req: AbacEngineBreakGlassRequest,
  ): AbacEngineBreakGlassGrantDto {
    val saved =
      breakGlassGrantRepository.save(
        AbacEngineBreakGlassGrant(
          hospitalId = hospitalId,
          userId = req.userId,
          patientId = req.patientId,
          reason = req.reason?.trim()?.ifEmpty { null },
          status = "REQUESTED",
        ),
      )
    return AbacEngineBreakGlassGrantDto.from(saved)
  }

  @Transactional
  fun updateBreakGlassStatus(
    id: UUID,
    hospitalId: UUID,
    req: AbacEngineBreakGlassStatusRequest,
  ): AbacEngineBreakGlassGrantDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BREAK_GLASS_STATUSES) { "ABACENGINE_BREAK_GLASS_STATUS_INVALID" }
    val grant =
      breakGlassGrantRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ABACENGINE_BREAK_GLASS_NOT_FOUND")
    req.reason?.let { grant.reason = it.trim().ifEmpty { null } }
    val wasApproved = grant.status == "APPROVED"
    if (status == "APPROVED") {
      val approvedBy =
        req.approvedBy ?: grant.approvedBy
          ?: throw IllegalArgumentException("ABACENGINE_BREAK_GLASS_APPROVER_REQUIRED")
      grant.approvedBy = approvedBy
      grant.expiresAt = Instant.now().plusSeconds(BREAK_GLASS_DURATION_SECONDS)
    }
    grant.status = status
    val saved = breakGlassGrantRepository.save(grant)
    if (status == "APPROVED" && !wasApproved) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "abacengine.break_glass_approved",
          occurredAt = Instant.now(),
          source = "abacengine",
          entityType = "break_glass_grant",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "grantId" to saved.id,
              "userId" to saved.userId,
              "patientId" to saved.patientId,
              "approvedBy" to saved.approvedBy,
              "expiresAt" to saved.expiresAt,
              "status" to saved.status,
              "location" to "ABAC_ENGINE",
            ),
        ),
      )
    }
    return AbacEngineBreakGlassGrantDto.from(saved)
  }

  // --- Break-glass reviews -------------------------------------------------
  @Transactional(readOnly = true)
  fun breakGlassReviews(
    hospitalId: UUID,
    status: String?,
    grantId: UUID?,
  ): List<AbacEngineBreakGlassReviewDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in REVIEW_STATUSES) { "ABACENGINE_REVIEW_STATUS_INVALID" }
    return breakGlassReviewRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { grantId == null || it.grantId == grantId }
      .map { AbacEngineBreakGlassReviewDto.from(it) }
  }

  @Transactional
  fun createBreakGlassReview(
    hospitalId: UUID,
    req: AbacEngineBreakGlassReviewRequest,
  ): AbacEngineBreakGlassReviewDto {
    val grantId = req.grantId ?: throw IllegalArgumentException("ABACENGINE_REVIEW_GRANT_REQUIRED")
    breakGlassGrantRepository.findByIdAndHospitalId(grantId, hospitalId)
      ?: throw IllegalArgumentException("ABACENGINE_BREAK_GLASS_NOT_FOUND")
    val saved =
      breakGlassReviewRepository.save(
        AbacEngineBreakGlassReview(
          hospitalId = hospitalId,
          grantId = grantId,
          reviewerId = req.reviewerId,
          outcome =
            req.outcome
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          status = "PENDING",
        ),
      )
    return AbacEngineBreakGlassReviewDto.from(saved)
  }

  @Transactional
  fun updateBreakGlassReviewStatus(
    id: UUID,
    hospitalId: UUID,
    req: AbacEngineBreakGlassReviewStatusRequest,
  ): AbacEngineBreakGlassReviewDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in REVIEW_STATUSES) { "ABACENGINE_REVIEW_STATUS_INVALID" }
    val review =
      breakGlassReviewRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ABACENGINE_REVIEW_NOT_FOUND")
    req.reviewerId?.let { review.reviewerId = it }
    review.outcome =
      req.outcome
        ?.trim()
        ?.take(40)
        ?.ifEmpty { null }
        ?: review.outcome
        ?: status.takeIf { status != "PENDING" }
    review.status = status
    review.reviewedAt = if (status == "PENDING") null else Instant.now()
    return AbacEngineBreakGlassReviewDto.from(breakGlassReviewRepository.save(review))
  }

  // --- Session policies ----------------------------------------------------
  @Transactional(readOnly = true)
  fun sessionPolicies(
    hospitalId: UUID,
    status: String?,
    roleCode: String?,
  ): List<AbacEngineSessionPolicyDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SESSION_POLICY_STATUSES) { "ABACENGINE_SESSION_POLICY_STATUS_INVALID" }
    val role = roleCode?.trim()?.uppercase()?.ifEmpty { null }
    return sessionPolicyRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { role == null || it.roleCode == role }
      .map { AbacEngineSessionPolicyDto.from(it) }
  }

  @Transactional
  fun createSessionPolicy(
    hospitalId: UUID,
    req: AbacEngineSessionPolicyRequest,
  ): AbacEngineSessionPolicyDto {
    val roleCode =
      req.roleCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(roleCode.isNotEmpty() && roleCode.length <= 80) { "ABACENGINE_SESSION_POLICY_ROLE_INVALID" }
    val maxIdle = req.maxIdleMinutes ?: 30
    require(maxIdle > 0 && maxIdle <= 1440) { "ABACENGINE_SESSION_POLICY_IDLE_INVALID" }
    val saved =
      sessionPolicyRepository.save(
        AbacEngineSessionPolicy(
          hospitalId = hospitalId,
          roleCode = roleCode,
          maxIdleMinutes = maxIdle,
          mfaRequired = req.mfaRequired ?: false,
          status = "ACTIVE",
        ),
      )
    return AbacEngineSessionPolicyDto.from(saved)
  }

  @Transactional
  fun updateSessionPolicyStatus(
    id: UUID,
    hospitalId: UUID,
    req: AbacEngineSessionPolicyStatusRequest,
  ): AbacEngineSessionPolicyDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in SESSION_POLICY_STATUSES) { "ABACENGINE_SESSION_POLICY_STATUS_INVALID" }
    val policy =
      sessionPolicyRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ABACENGINE_SESSION_POLICY_NOT_FOUND")
    policy.status = status
    return AbacEngineSessionPolicyDto.from(sessionPolicyRepository.save(policy))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val policies = policyRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val assignments = assignmentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val checks = checkLogRepository.findByHospitalIdOrderByCheckedAtDesc(hospitalId)
    val grants = breakGlassGrantRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val reviews = breakGlassReviewRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val sessionPolicies = sessionPolicyRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activePolicies" to policies.count { it.status == "ACTIVE" },
      "activeAssignments" to assignments.count { it.status == "ACTIVE" },
      "allowedChecks" to checks.count { it.decision == "ALLOW" },
      "deniedChecks" to checks.count { it.decision == "DENY" },
      "pendingBreakGlass" to grants.count { it.status == "REQUESTED" },
      "approvedBreakGlass" to grants.count { it.status == "APPROVED" },
      "pendingReviews" to reviews.count { it.status == "PENDING" },
      "activeSessionPolicies" to sessionPolicies.count { it.status == "ACTIVE" },
    )
  }
}
