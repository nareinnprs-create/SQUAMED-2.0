package com.squamed.core.identity.service

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.identity.repository.UserRoleRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/** Effective role codes, permission codes, departments and locations for a user (active assignments only). */
data class UserAccess(
  val roles: Set<String>,
  val permissions: Set<String>,
  val departmentIds: Set<UUID> = emptySet(),
  val locations: Set<String> = emptySet(),
)

@Service
class UserAccessService(
  private val userRoleRepository: UserRoleRepository,
) {
  @Transactional(readOnly = true)
  fun accessFor(userId: UUID): UserAccess {
    val assignments = userRoleRepository.findActiveRolesForUser(userId)
    val locations = linkedSetOf<String>()
    assignments.forEach { assignment ->
      listOf("locations", "location", "allowedLocations").forEach { key ->
        val node = assignment.scope?.get(key) ?: return@forEach
        collectLocations(node, locations)
      }
    }
    return UserAccess(
      roles = assignments.mapNotNull { it.role.name }.toSet(),
      permissions = assignments.flatMap { it.role.permissions }.map { it.code }.toSet(),
      departmentIds = assignments.mapNotNull { it.departmentId }.toSet(),
      locations = locations,
    )
  }

  private fun collectLocations(
    node: JsonNode,
    target: MutableSet<String>,
  ) {
    when {
      node.isArray -> {
        node.forEach { item -> collectLocations(item, target) }
      }

      node.isTextual -> {
        val text = node.asText().trim().uppercase()
        if (text.isNotEmpty()) target.add(text)
      }
    }
  }
}
