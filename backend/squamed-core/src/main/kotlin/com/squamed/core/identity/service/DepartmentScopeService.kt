package com.squamed.core.identity.service

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.hospitalconfig.repository.DepartmentRepository
import com.squamed.core.identity.repository.UserRoleRepository
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * Reads the department/location scope stored on identity.user_role (department_id, scope jsonb and
 * validity window) and turns it into the guard used by handoffs and satellite pharmacy stock.
 * Admin roles bypass; users with no department/scope assignment keep the legacy hospital-wide scope
 * so existing demo seats keep working.
 */
data class AccessScope(
  val roles: Set<String>,
  val departmentIds: Set<UUID>,
  val departmentTokens: Set<String>,
  val locations: Set<String>,
  val isAdmin: Boolean,
  /** True when the user has an explicit department assignment or scope token (legacy unscoped users are false). */
  val explicitDepartmentScope: Boolean = false,
  /** True when the user has explicit location scope JSON (role-default locations are not explicit). */
  val explicitLocationScope: Boolean = false,
)

@Service
class DepartmentScopeService(
  private val userRoleRepository: UserRoleRepository,
  private val departmentRepository: DepartmentRepository,
) {
  @Transactional(readOnly = true)
  fun accessScopeFor(userId: UUID): AccessScope {
    val assignments = userRoleRepository.findActiveRolesForUser(userId)
    val roles = assignments.mapNotNull { it.role.name }.toSet()
    val admin = isAdminRoles(roles)
    val departmentIds = assignments.mapNotNull { it.departmentId }.toSet()
    val departmentTokens = linkedSetOf<String>()
    assignments.forEach { assignment -> collectTokens(assignment.scope, DEPARTMENT_KEYS, departmentTokens) }
    departmentRepository.findAllById(departmentIds).forEach { department ->
      departmentTokens.add(department.code.trim().uppercase())
      departmentTokens.add(department.name.trim().uppercase())
    }
    val explicitLocations = linkedSetOf<String>()
    assignments.forEach { assignment -> collectTokens(assignment.scope, LOCATION_KEYS, explicitLocations) }
    val locations =
      when {
        admin -> ALL_PHARMACY_LOCATIONS
        explicitLocations.isNotEmpty() -> explicitLocations
        else -> locationsForRoles(roles).ifEmpty { setOf("MAIN") }
      }
    return AccessScope(
      roles = roles,
      departmentIds = departmentIds,
      departmentTokens = departmentTokens,
      locations = locations,
      isAdmin = admin,
      explicitDepartmentScope = departmentIds.isNotEmpty() || departmentTokens.isNotEmpty(),
      explicitLocationScope = explicitLocations.isNotEmpty(),
    )
  }

  fun isAdmin(userId: UUID): Boolean = accessScopeFor(userId).isAdmin

  fun hasDepartmentScope(userId: UUID): Boolean = accessScopeFor(userId).let { !it.isAdmin && it.explicitDepartmentScope }

  fun hasLocationScope(userId: UUID): Boolean = accessScopeFor(userId).let { !it.isAdmin && it.explicitLocationScope }

  /**
   * Department UUIDs a user may touch. Null means unrestricted (admin or legacy unscoped user).
   * Token-only scope entries are resolved against the hospital's departments when hospitalId is known.
   */
  fun allowedDepartmentIds(
    userId: UUID,
    hospitalId: UUID? = null,
  ): Set<UUID>? {
    val scope = accessScopeFor(userId)
    if (scope.isAdmin || !scope.explicitDepartmentScope) return null
    val allowed = linkedSetOf<UUID>()
    allowed.addAll(scope.departmentIds)
    if (scope.departmentTokens.isNotEmpty() && hospitalId != null) {
      departmentRepository.findByHospitalId(hospitalId).forEach { department ->
        val code = department.code.trim().uppercase()
        val name = department.name.trim().uppercase()
        if (code in scope.departmentTokens || name in scope.departmentTokens) {
          department.id?.let { allowed.add(it) }
        }
      }
    }
    return allowed
  }

  /** Explicit location codes; null means unrestricted (admin or legacy unscoped user). */
  fun allowedScopedLocations(userId: UUID): Set<String>? {
    val scope = accessScopeFor(userId)
    if (scope.isAdmin || !scope.explicitLocationScope) return null
    return scope.locations
  }

  fun canAccessDepartmentId(
    userId: UUID,
    departmentId: UUID?,
    hospitalId: UUID? = null,
  ): Boolean {
    if (departmentId == null) return true
    val allowed = allowedDepartmentIds(userId, hospitalId) ?: return true
    return departmentId in allowed
  }

  fun requireDepartmentAccess(
    userId: UUID,
    departmentId: UUID?,
    hospitalId: UUID? = null,
  ) {
    if (!canAccessDepartmentId(userId, departmentId, hospitalId)) {
      throw AccessDeniedException("DEPARTMENT_FORBIDDEN")
    }
  }

  /** Explicit location scope guard; null/blank locations and unscoped legacy users are allowed. */
  fun canAccessScopedLocation(
    userId: UUID,
    location: String?,
  ): Boolean {
    val code = location?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: return true
    val allowed = allowedScopedLocations(userId) ?: return true
    return code in allowed
  }

  fun requireScopedLocationAccess(
    userId: UUID,
    location: String?,
  ) {
    if (!canAccessScopedLocation(userId, location)) {
      throw AccessDeniedException("LOCATION_FORBIDDEN")
    }
  }

  /** Enforces target department membership once the actor has an explicit department/scope assignment. */
  fun canAccessDepartment(
    userId: UUID,
    targetDepartment: String?,
    hospitalId: UUID? = null,
  ): Boolean {
    val target = targetDepartment?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: return true
    val scope = accessScopeFor(userId)
    if (scope.isAdmin) return true
    if (scope.departmentIds.isEmpty() && scope.departmentTokens.isEmpty()) return true
    if (target in scope.departmentTokens) return true
    val departments = departmentRepository.findAllById(scope.departmentIds)
    return departments.any { department ->
      (hospitalId == null || department.hospitalId == hospitalId) &&
        (department.code.equals(target, ignoreCase = true) || department.name.equals(target, ignoreCase = true))
    }
  }

  fun canAccessLocation(
    userId: UUID,
    location: String?,
  ): Boolean {
    val code = location?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: return false
    val scope = accessScopeFor(userId)
    return scope.isAdmin || code in scope.locations
  }

  fun allowedLocations(userId: UUID): Set<String> = accessScopeFor(userId).locations

  private fun collectTokens(
    scope: JsonNode?,
    keys: Set<String>,
    target: MutableSet<String>,
  ) {
    if (scope == null || !scope.isObject) return
    keys.forEach { key ->
      val node = scope.get(key) ?: return@forEach
      when {
        node.isArray -> {
          node.forEach { item ->
            val text = item.asText().trim().uppercase()
            if (text.isNotEmpty()) target.add(text)
          }
        }

        node.isTextual -> {
          val text = node.asText().trim().uppercase()
          if (text.isNotEmpty()) target.add(text)
        }
      }
    }
  }

  companion object {
    val ADMIN_ROLES = setOf("SYSTEM_ADMIN", "HOSPITAL_ADMIN", "GROUP_ADMIN", "DEPARTMENT_ADMIN")

    val PHARMACY_SATELLITE_LOCATIONS =
      listOf(
        "EMERGENCY",
        "OT",
        "ICU",
        "DIALYSIS",
        "ONCOLOGY_DAYCARE",
        "CATH_LAB",
        "LABOUR_ROOM",
        "NICU",
        "WARD",
        "CSSD",
      )

    val ALL_PHARMACY_LOCATIONS: Set<String> = linkedSetOf("MAIN").apply { addAll(PHARMACY_SATELLITE_LOCATIONS) }

    private val PHARMACY_ROLES = setOf("PHARMACIST", "PHARMACY_ASSISTANT")

    private val ROLE_LOCATIONS: Map<String, List<String>> =
      mapOf(
        "PROCUREMENT_OFFICER" to listOf("MAIN"),
        "SURGEON" to listOf("OT"),
        "ANAESTHESIOLOGIST" to listOf("OT", "ICU"),
        "OT_TECHNICIAN" to listOf("OT"),
        "CSSD_TECHNICIAN" to listOf("OT"),
        "AMBULANCE_EMT" to listOf("EMERGENCY"),
        "SECURITY_OFFICER" to listOf("MAIN", "EMERGENCY"),
      )

    private val DEPARTMENT_KEYS = setOf("departments", "department", "allowedDepartments")
    private val LOCATION_KEYS = setOf("locations", "location", "allowedLocations")

    fun isAdminRoles(roles: Collection<String>): Boolean = roles.any { it in ADMIN_ROLES }

    fun locationsForRoles(roles: Collection<String>): Set<String> {
      val locations = linkedSetOf<String>()
      roles.forEach { role ->
        when {
          role in PHARMACY_ROLES -> locations.addAll(ALL_PHARMACY_LOCATIONS)
          role in ROLE_LOCATIONS -> locations.addAll(ROLE_LOCATIONS.getValue(role))
          role.contains("ICU") -> locations.add("ICU")
          role.contains("EMERGENCY") -> locations.add("EMERGENCY")
          role.contains("OT_") -> locations.add("OT")
        }
      }
      return locations
    }
  }
}
