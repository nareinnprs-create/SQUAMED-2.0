package com.squamed.core.identity.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.identity.domain.UserStatus
import com.squamed.core.identity.repository.UserAccountRepository
import com.squamed.core.identity.repository.UserProfileRepository
import com.squamed.core.identity.security.RequiresPermission
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

data class DirectoryUserView(
  val id: UUID,
  val displayName: String,
  val email: String,
  val roles: List<String>,
)

/** Searchable staff directory for approver/assignee/checker pickers. */
@RestController
@RequestMapping("/api/v1/identity/directory")
class IdentityDirectoryController(
  private val userAccountRepository: UserAccountRepository,
  private val userProfileRepository: UserProfileRepository,
) {
  @GetMapping
  @RequiresPermission("identity:read:user")
  @Transactional(readOnly = true)
  fun list(
    @RequestParam(name = "query", required = false) query: String?,
  ): ApiResponse<List<DirectoryUserView>> {
    val needle = query?.trim()?.takeIf { it.isNotEmpty() }
    val rows =
      userAccountRepository
        .findByStatus(UserStatus.ACTIVE)
        .mapNotNull { user ->
          val id = user.id ?: return@mapNotNull null
          val profile = userProfileRepository.findByUserId(id).orElse(null)
          val name = profile?.effectiveDisplayName ?: user.email
          if (needle != null && !name.contains(needle, ignoreCase = true) && !user.email.contains(needle, ignoreCase = true)) {
            return@mapNotNull null
          }
          val roles = userAccountRepository.findActiveRolesForUser(id).map { it.role.name }.distinct()
          DirectoryUserView(id = id, displayName = name, email = user.email, roles = roles)
        }.sortedBy { it.displayName.lowercase() }
    return ApiResponse.ok(rows)
  }
}
