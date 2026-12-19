package com.squamed.core.identity.service

import com.squamed.core.identity.domain.IdentitySecurityPolicy
import com.squamed.core.identity.repository.IdentitySecurityPolicyRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

data class SecurityPolicyRequest(
  val hospitalId: UUID? = null,
  val mfaRequiredAll: Boolean = false,
  val mfaRequiredRoles: List<String> = emptyList(),
  val sessionIdleMinutes: Int = 480,
  val maxActiveSessions: Int = 10,
  val breakGlassMaxMinutes: Int = 120,
  val notes: String? = null,
)

data class SecurityPolicyView(
  val id: UUID?,
  val hospitalId: UUID?,
  val mfaRequiredAll: Boolean,
  val mfaRequiredRoles: List<String>,
  val sessionIdleMinutes: Int,
  val maxActiveSessions: Int,
  val breakGlassMaxMinutes: Int,
  val notes: String?,
)

@Service
class IdentitySecurityPolicyService(
  private val repository: IdentitySecurityPolicyRepository,
) {
  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  fun effectivePolicy(hospitalId: UUID?): IdentitySecurityPolicy {
    val rows = repository.findAllByOrderByCreatedAtDesc()
    return rows.firstOrNull { it.hospitalId != null && it.hospitalId == hospitalId }
      ?: rows.firstOrNull { it.hospitalId == null }
      ?: IdentitySecurityPolicy()
  }

  fun mfaRequiredFor(
    hospitalId: UUID?,
    roleNames: Collection<String>,
  ): Boolean {
    val policy = effectivePolicy(hospitalId)
    if (policy.mfaRequiredAll) return true
    val required = parseRoles(policy.mfaRequiredRoles)
    return roleNames.any { it.uppercase() in required }
  }

  fun sessionIdleMinutes(hospitalId: UUID?): Int = effectivePolicy(hospitalId).sessionIdleMinutes

  @Transactional(readOnly = true)
  fun list(hospitalId: UUID?): List<SecurityPolicyView> = repository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::view)

  @Transactional
  fun upsert(
    req: SecurityPolicyRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): SecurityPolicyView {
    require(req.sessionIdleMinutes in 5..10080) { "SESSION_IDLE_MINUTES_INVALID" }
    require(req.maxActiveSessions in 1..100) { "MAX_ACTIVE_SESSIONS_INVALID" }
    require(req.breakGlassMaxMinutes in 5..480) { "BREAK_GLASS_MAX_MINUTES_INVALID" }
    val roles =
      req.mfaRequiredRoles
        .map { it.trim().uppercase() }
        .filter { it.isNotEmpty() }
        .distinct()
        .joinToString(",")
    val existing =
      repository.findAllByOrderByCreatedAtDesc().firstOrNull {
        if (hospitalId == null) it.hospitalId == null else it.hospitalId == hospitalId
      }
    val row = existing ?: IdentitySecurityPolicy(hospitalId = hospitalId).also { it.createdBy = actorId }
    row.mfaRequiredAll = req.mfaRequiredAll
    row.mfaRequiredRoles = roles
    row.sessionIdleMinutes = req.sessionIdleMinutes
    row.maxActiveSessions = req.maxActiveSessions
    row.breakGlassMaxMinutes = req.breakGlassMaxMinutes
    row.notes = req.notes
    row.updatedBy = actorId
    return view(repository.save(row))
  }

  private fun parseRoles(raw: String): Set<String> =
    raw
      .split(',')
      .map { it.trim().uppercase() }
      .filter { it.isNotEmpty() }
      .toSet()

  private fun view(entity: IdentitySecurityPolicy) =
    SecurityPolicyView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      mfaRequiredAll = entity.mfaRequiredAll,
      mfaRequiredRoles = parseRoles(entity.mfaRequiredRoles).toList(),
      sessionIdleMinutes = entity.sessionIdleMinutes,
      maxActiveSessions = entity.maxActiveSessions,
      breakGlassMaxMinutes = entity.breakGlassMaxMinutes,
      notes = entity.notes,
    )
}
