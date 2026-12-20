package com.squamed.core.identity.service

import com.squamed.core.identity.repository.UserRoleRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/** Effective role codes and permission codes for a user, read from identity.user_role. */
data class UserAccess(
  val roles: Set<String>,
  val permissions: Set<String>,
)

@Service
class UserAccessService(
  private val userRoleRepository: UserRoleRepository,
) {
  @Transactional(readOnly = true)
  fun accessFor(userId: UUID): UserAccess {
    val assignments = userRoleRepository.findByUserId(userId)
    return UserAccess(
      roles = assignments.mapNotNull { it.role.name }.toSet(),
      permissions = assignments.flatMap { it.role.permissions }.map { it.code }.toSet(),
    )
  }
}
