package com.squamed.core.identity.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.identity.domain.ScimGroup
import com.squamed.core.identity.domain.ScimProvisionLog
import com.squamed.core.identity.domain.ScimToken
import com.squamed.core.identity.domain.UserAccount
import com.squamed.core.identity.domain.UserProfile
import com.squamed.core.identity.domain.UserRole
import com.squamed.core.identity.domain.UserStatus
import com.squamed.core.identity.repository.RoleRepository
import com.squamed.core.identity.repository.ScimGroupRepository
import com.squamed.core.identity.repository.ScimProvisionLogRepository
import com.squamed.core.identity.repository.ScimTokenRepository
import com.squamed.core.identity.repository.UserAccountRepository
import com.squamed.core.identity.repository.UserProfileRepository
import com.squamed.core.identity.repository.UserRoleRepository
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.UUID

data class ScimTokenRequest(
  val hospitalId: UUID? = null,
  val name: String,
  val defaultRole: String? = null,
  val expiresAt: Instant? = null,
)

data class ScimTokenView(
  val id: UUID?,
  val hospitalId: UUID?,
  val name: String,
  val tokenPrefix: String,
  val defaultRole: String?,
  val status: String,
  val lastUsedAt: Instant?,
  val expiresAt: Instant?,
  val revokedAt: Instant?,
  val createdAt: Instant?,
)

data class IssuedScimTokenView(
  val token: ScimTokenView,
  val secret: String,
)

@Service
class ScimService(
  private val tokenRepository: ScimTokenRepository,
  private val groupRepository: ScimGroupRepository,
  private val logRepository: ScimProvisionLogRepository,
  private val userRepository: UserAccountRepository,
  private val profileRepository: UserProfileRepository,
  private val roleRepository: RoleRepository,
  private val userRoleRepository: UserRoleRepository,
  private val passwordEncoder: PasswordEncoder,
  private val objectMapper: ObjectMapper,
) {
  companion object {
    const val USER_SCHEMA = "urn:ietf:params:scim:schemas:core:2.0:User"
    const val GROUP_SCHEMA = "urn:ietf:params:scim:schemas:core:2.0:Group"
    const val LIST_SCHEMA = "urn:ietf:params:scim:api:messages:2.0:ListResponse"
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
    private val random = SecureRandom()

    fun hash(raw: String): String =
      MessageDigest
        .getInstance("SHA-256")
        .digest(raw.toByteArray())
        .joinToString("") { "%02x".format(it) }
  }

  @Transactional
  fun createToken(
    req: ScimTokenRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): IssuedScimTokenView {
    require(req.name.isNotBlank()) { "SCIM_TOKEN_NAME_REQUIRED" }
    val prefix = "scim_" + randomString(8)
    val secret = prefix + "." + randomString(32)
    val row =
      ScimToken(
        hospitalId = hospitalId,
        name = req.name.trim(),
        tokenPrefix = prefix,
        tokenHash = hash(secret),
        defaultRole = req.defaultRole?.trim()?.takeIf { it.isNotEmpty() },
        expiresAt = req.expiresAt,
      ).also { it.createdBy = actorId }
    val saved = tokenRepository.save(row)
    return IssuedScimTokenView(tokenView(saved), secret)
  }

  @Transactional(readOnly = true)
  fun listTokens(hospitalId: UUID?): List<ScimTokenView> =
    tokenRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::tokenView)

  @Transactional
  fun revokeToken(
    id: UUID,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): ScimTokenView {
    val row = tokenRepository.findById(id).orElseThrow { IllegalArgumentException("SCIM_TOKEN_NOT_FOUND") }
    requireTenant(boundHospitalId, row.hospitalId)
    row.status = "REVOKED"
    row.revokedAt = Instant.now()
    row.updatedBy = actorId
    return tokenView(tokenRepository.save(row))
  }

  @Transactional
  fun authenticate(authorization: String?): ScimToken {
    val raw =
      authorization?.removePrefix("Bearer ")?.trim()?.takeIf { it.isNotEmpty() }
        ?: throw AccessDeniedException("SCIM_TOKEN_REQUIRED")
    val row = tokenRepository.findByTokenHash(hash(raw)) ?: throw AccessDeniedException("SCIM_TOKEN_INVALID")
    if (row.status != "ACTIVE" || row.revokedAt != null) throw AccessDeniedException("SCIM_TOKEN_REVOKED")
    if (row.expiresAt != null && row.expiresAt!!.isBefore(Instant.now())) throw AccessDeniedException("SCIM_TOKEN_EXPIRED")
    row.lastUsedAt = Instant.now()
    return tokenRepository.save(row)
  }

  @Transactional(readOnly = true)
  fun provisionLogs(hospitalId: UUID?): List<Map<String, Any?>> =
    logRepository
      .findAllByOrderByCreatedAtDesc()
      .filter { visible(hospitalId, it.hospitalId) }
      .take(200)
      .map {
        mapOf(
          "id" to it.id,
          "hospitalId" to it.hospitalId,
          "action" to it.action,
          "resourceType" to it.resourceType,
          "externalId" to it.externalId,
          "status" to it.status,
          "detail" to it.detail,
          "createdAt" to it.createdAt,
        )
      }

  @Transactional(readOnly = true)
  fun listUsers(
    token: ScimToken,
    filter: String?,
  ): Map<String, Any?> {
    val (field, value) = parseFilter(filter)
    val scopedHospitalId = token.hospitalId
    val users =
      userRepository
        .findAll()
        .filter { user -> scopedHospitalId == null || hasRoleInHospital(user.id, scopedHospitalId) }
        .filter { user ->
          when (field) {
            "username" -> value == null || user.email.equals(value, true)
            "externalid" -> value == null || user.externalId.equals(value, true)
            else -> true
          }
        }.map(::userResource)
    return listResponse(users)
  }

  @Transactional(readOnly = true)
  fun getUser(
    token: ScimToken,
    id: UUID,
  ): Map<String, Any?> {
    val user = findTenantUser(token, id)
    return userResource(user)
  }

  @Transactional
  fun createUser(
    token: ScimToken,
    body: JsonNode,
  ): Map<String, Any?> {
    val email = extractEmail(body)
    require(email.isNotBlank()) { "SCIM_USERNAME_REQUIRED" }
    if (userRepository.findByEmailIgnoreCase(email).isPresent) throw IllegalStateException("SCIM_USER_EXISTS")
    val (firstName, lastName) = extractName(body)
    val active = body.path("active").asBoolean(true)
    val user =
      UserAccount(
        email = email.lowercase(),
        passwordHash = passwordEncoder.encode(UUID.randomUUID().toString()),
        status = if (active) UserStatus.ACTIVE else UserStatus.DISABLED,
        externalId = body.path("externalId").asText("").takeIf { it.isNotBlank() },
        authProvider = "SCIM",
      )
    userRepository.save(user)
    val userId = user.id ?: throw IllegalStateException("USER_ID_MISSING")
    profileRepository.save(
      UserProfile(
        userId = userId,
        firstName = firstName.take(100),
        lastName = lastName.take(100),
        displayName = body.path("displayName").asText("").takeIf { it.isNotBlank() },
      ),
    )
    val roles = extractRoles(body).ifEmpty { listOfNotNull(token.defaultRole) }
    roles.forEach { roleName ->
      roleRepository.findByName(roleName).ifPresent { role ->
        userRoleRepository.save(UserRole(userId = userId, role = role, hospitalId = token.hospitalId))
      }
    }
    log(token, "CREATE", "User", user.externalId ?: userId.toString(), "OK", "Created $email")
    return userResource(user)
  }

  @Transactional
  fun replaceUser(
    token: ScimToken,
    id: UUID,
    body: JsonNode,
  ): Map<String, Any?> {
    val user = findTenantUser(token, id)
    applyUserFields(token, user, body)
    userRepository.save(user)
    syncRoles(token, user, extractRoles(body))
    log(token, "REPLACE", "User", user.externalId ?: id.toString(), "OK", "Updated ${user.email}")
    return userResource(user)
  }

  @Transactional
  fun patchUser(
    token: ScimToken,
    id: UUID,
    body: JsonNode,
  ): Map<String, Any?> {
    val user = findTenantUser(token, id)
    val operations = body.path("Operations")
    if (operations.isArray) {
      for (op in operations) {
        val action = op.path("op").asText("replace").lowercase()
        val path = op.path("path").asText("").trim()
        val value = op.path("value")
        when {
          path.equals("active", true) -> user.status = if (value.asBoolean()) UserStatus.ACTIVE else UserStatus.DISABLED
          path.equals("userName", true) -> value.asText("").takeIf { it.contains("@") }?.let { user.email = it.lowercase() }
          path.equals("name.givenName", true) -> updateProfile(user.id!!) { it.firstName = value.asText("").take(100) }
          path.equals("name.familyName", true) -> updateProfile(user.id!!) { it.lastName = value.asText("").take(100) }
          path.equals("displayName", true) -> updateProfile(user.id!!) { it.displayName = value.asText("").takeIf { v -> v.isNotBlank() } }
          path.equals("roles", true) -> if (action == "remove") syncRoles(token, user, emptyList()) else syncRoles(token, user, extractRoles(value))
          path.isEmpty() && value.isObject -> applyUserFields(token, user, value)
        }
      }
    }
    userRepository.save(user)
    log(token, "PATCH", "User", user.externalId ?: id.toString(), "OK", "Patched ${user.email}")
    return userResource(user)
  }

  @Transactional
  fun deleteUser(
    token: ScimToken,
    id: UUID,
  ) {
    val user = findTenantUser(token, id)
    user.status = UserStatus.DISABLED
    userRepository.save(user)
    log(token, "DELETE", "User", user.externalId ?: id.toString(), "OK", "Deactivated ${user.email}")
  }

  @Transactional(readOnly = true)
  fun listGroups(token: ScimToken): Map<String, Any?> {
    val groups =
      groupRepository
        .findAllByOrderByCreatedAtDesc()
        .filter { it.hospitalId == token.hospitalId || it.hospitalId == null }
        .map(::groupResource)
    return listResponse(groups)
  }

  @Transactional
  fun createGroup(
    token: ScimToken,
    body: JsonNode,
  ): Map<String, Any?> {
    val displayName = body.path("displayName").asText("").trim()
    require(displayName.isNotEmpty()) { "SCIM_GROUP_NAME_REQUIRED" }
    val roleName =
      body
        .path("roleName")
        .asText("")
        .trim()
        .ifEmpty { displayName.uppercase().replace(' ', '_') }
    val existing =
      groupRepository.findAllByOrderByCreatedAtDesc().firstOrNull {
        it.hospitalId == token.hospitalId && it.displayName.equals(displayName, true)
      }
    val group =
      existing ?: ScimGroup(hospitalId = token.hospitalId, displayName = displayName, roleName = roleName).also {
        it.createdBy = token.createdBy
      }
    group.externalId = body.path("externalId").asText("").takeIf { it.isNotBlank() } ?: group.externalId
    group.roleName = roleName
    val memberIds = extractMembers(body)
    group.members = objectMapper.valueToTree(memberIds)
    val saved = groupRepository.save(group)
    assignGroupRole(token, saved, memberIds)
    log(token, "CREATE", "Group", saved.externalId ?: saved.displayName, "OK", "Group ${saved.displayName} -> role ${saved.roleName}")
    return groupResource(saved)
  }

  @Transactional
  fun patchGroup(
    token: ScimToken,
    id: UUID,
    body: JsonNode,
  ): Map<String, Any?> {
    val group = groupRepository.findById(id).orElseThrow { IllegalArgumentException("SCIM_GROUP_NOT_FOUND") }
    requireTenant(token.hospitalId, group.hospitalId)
    val operations = body.path("Operations")
    if (operations.isArray) {
      for (op in operations) {
        val action = op.path("op").asText("replace").lowercase()
        val path = op.path("path").asText("").trim()
        val value = op.path("value")
        when {
          path.equals("displayName", true) -> {
            group.displayName = value.asText(group.displayName)
          }

          path.equals("members", true) -> {
            val memberBody =
              if (value.isArray) {
                objectMapper.createObjectNode().also { it.set<JsonNode>("members", value) }
              } else {
                value
              }
            val members = extractMembers(memberBody)
            if (action == "remove") {
              val removeIds = members.toSet()
              val current = group.members.mapNotNull { it.asText().takeIf { v -> v.isNotBlank() } }
              val remaining = current.filterNot { it in removeIds }
              group.members = objectMapper.valueToTree(remaining)
              unassignGroupRole(token, group, removeIds.toList())
            } else {
              group.members = objectMapper.valueToTree(members)
              assignGroupRole(token, group, members)
            }
          }
        }
      }
    }
    val saved = groupRepository.save(group)
    log(token, "PATCH", "Group", saved.externalId ?: saved.displayName, "OK", "Patched group ${saved.displayName}")
    return groupResource(saved)
  }

  @Transactional
  fun deleteGroup(
    token: ScimToken,
    id: UUID,
  ) {
    val group = groupRepository.findById(id).orElseThrow { IllegalArgumentException("SCIM_GROUP_NOT_FOUND") }
    requireTenant(token.hospitalId, group.hospitalId)
    val memberIds = group.members.mapNotNull { it.asText().takeIf { v -> v.isNotBlank() } }
    unassignGroupRole(token, group, memberIds)
    groupRepository.delete(group)
    log(token, "DELETE", "Group", group.externalId ?: group.displayName, "OK", "Deleted group ${group.displayName}")
  }

  private fun findTenantUser(
    token: ScimToken,
    id: UUID,
  ): UserAccount {
    val user = userRepository.findById(id).orElseThrow { IllegalArgumentException("SCIM_USER_NOT_FOUND") }
    val scopedHospitalId = token.hospitalId
    if (scopedHospitalId != null && !hasRoleInHospital(id, scopedHospitalId)) {
      throw IllegalArgumentException("SCIM_USER_NOT_FOUND")
    }
    return user
  }

  private fun hasRoleInHospital(
    userId: UUID?,
    hospitalId: UUID,
  ): Boolean {
    if (userId == null) return false
    val rows = userRoleRepository.findByUserId(userId)
    return rows.any { it.hospitalId == null || it.hospitalId == hospitalId }
  }

  private fun applyUserFields(
    token: ScimToken,
    user: UserAccount,
    body: JsonNode,
  ) {
    val email = extractEmail(body)
    if (email.isNotBlank() && email.contains("@")) user.email = email.lowercase()
    if (body.has("active")) user.status = if (body.path("active").asBoolean()) UserStatus.ACTIVE else UserStatus.DISABLED
    body
      .path("externalId")
      .asText("")
      .takeIf { it.isNotBlank() }
      ?.let { user.externalId = it }
    val userId = user.id ?: return
    val profile = profileRepository.findByUserId(userId).orElse(null) ?: return
    val (first, last) = extractName(body)
    if (first.isNotBlank()) profile.firstName = first.take(100)
    if (last.isNotBlank()) profile.lastName = last.take(100)
    body
      .path("displayName")
      .asText("")
      .takeIf { it.isNotBlank() }
      ?.let { profile.displayName = it.take(200) }
    profileRepository.save(profile)
  }

  private fun updateProfile(
    userId: UUID,
    update: (UserProfile) -> Unit,
  ) {
    val profile = profileRepository.findByUserId(userId).orElse(null) ?: return
    update(profile)
    profileRepository.save(profile)
  }

  private fun syncRoles(
    token: ScimToken,
    user: UserAccount,
    roleNames: List<String>,
  ) {
    val userId = user.id ?: return
    val existing = userRoleRepository.findByUserId(userId).filter { it.hospitalId == token.hospitalId }
    existing.forEach { userRoleRepository.delete(it) }
    roleNames.forEach { roleName ->
      roleRepository.findByName(roleName).ifPresent { role ->
        userRoleRepository.save(UserRole(userId = userId, role = role, hospitalId = token.hospitalId))
      }
    }
  }

  private fun assignGroupRole(
    token: ScimToken,
    group: ScimGroup,
    memberIds: List<String>,
  ) {
    val role = roleRepository.findByName(group.roleName).orElse(null) ?: return
    memberIds.forEach { raw ->
      val userId = runCatching { UUID.fromString(raw) }.getOrNull() ?: return@forEach
      val exists =
        userRoleRepository.findByUserId(userId).any {
          it.hospitalId == token.hospitalId && it.role.name.equals(group.roleName, true)
        }
      if (!exists) {
        userRoleRepository.save(UserRole(userId = userId, role = role, hospitalId = token.hospitalId))
      }
    }
  }

  private fun unassignGroupRole(
    token: ScimToken,
    group: ScimGroup,
    memberIds: List<String>,
  ) {
    memberIds.forEach { raw ->
      val userId = runCatching { UUID.fromString(raw) }.getOrNull() ?: return@forEach
      userRoleRepository
        .findByUserId(userId)
        .filter { it.hospitalId == token.hospitalId && it.role.name.equals(group.roleName, true) }
        .forEach { userRoleRepository.delete(it) }
    }
  }

  private fun extractEmail(body: JsonNode): String {
    val userName = body.path("userName").asText("").trim()
    if (userName.contains("@")) return userName
    val emails = body.path("emails")
    if (emails.isArray) {
      for (entry in emails) {
        val value = entry.path("value").asText("").trim()
        if (value.contains("@")) return value
      }
    }
    return userName
  }

  private fun extractName(body: JsonNode): Pair<String, String> {
    val name = body.path("name")
    val given = name.path("givenName").asText("").trim()
    val family = name.path("familyName").asText("").trim()
    if (given.isNotEmpty() || family.isNotEmpty()) return given.ifEmpty { "SCIM" } to family.ifEmpty { "User" }
    val display = body.path("displayName").asText("").trim()
    val parts = display.split(" ", limit = 2)
    return (parts.firstOrNull() ?: "SCIM").ifEmpty { "SCIM" } to (parts.getOrNull(1) ?: "User").ifEmpty { "User" }
  }

  private fun extractRoles(body: JsonNode): List<String> {
    val roles = body.path("roles")
    if (!roles.isArray) return emptyList()
    return roles
      .mapNotNull { node ->
        val value =
          node
            .path("value")
            .asText("")
            .trim()
            .ifEmpty {
              node
                .path("display")
                .asText("")
                .trim()
                .ifEmpty { node.asText("").trim() }
            }
        value.uppercase().replace(' ', '_').takeIf { it.isNotEmpty() }
      }.distinct()
  }

  private fun extractMembers(body: JsonNode): List<String> {
    val members = body.path("members")
    if (!members.isArray) return emptyList()
    return members
      .mapNotNull { node ->
        val value =
          node
            .path("value")
            .asText("")
            .trim()
            .ifEmpty { node.asText("").trim() }
        value.takeIf { it.isNotEmpty() }
      }.distinct()
  }

  private fun parseFilter(filter: String?): Pair<String, String?> {
    val raw = filter?.trim()?.takeIf { it.isNotEmpty() } ?: return "" to null
    val match = Regex("^\\s*(\\w+)\\s+eq\\s+\"?([^\"]+)\"?\\s*$", RegexOption.IGNORE_CASE).matchEntire(raw) ?: return "" to null
    return match.groupValues[1].lowercase() to match.groupValues[2]
  }

  private fun log(
    token: ScimToken,
    action: String,
    resourceType: String,
    externalId: String?,
    status: String,
    detail: String,
  ) {
    logRepository.save(
      ScimProvisionLog(
        hospitalId = token.hospitalId,
        action = action,
        resourceType = resourceType,
        externalId = externalId,
        status = status,
        detail = detail.take(1000),
      ),
    )
  }

  private fun userResource(user: UserAccount): Map<String, Any?> {
    val userId = user.id ?: error("USER_ID_MISSING")
    val profile = profileRepository.findByUserId(userId).orElse(null)
    val roles = userRoleRepository.findByUserId(userId).map { it.role.name }.distinct()
    return linkedMapOf(
      "schemas" to listOf(USER_SCHEMA),
      "id" to userId.toString(),
      "externalId" to user.externalId,
      "userName" to user.email,
      "name" to
        mapOf(
          "givenName" to (profile?.firstName ?: ""),
          "familyName" to (profile?.lastName ?: ""),
          "formatted" to (profile?.effectiveDisplayName ?: user.email),
        ),
      "displayName" to (profile?.effectiveDisplayName ?: user.email),
      "emails" to listOf(mapOf("value" to user.email, "primary" to true)),
      "active" to (user.status == UserStatus.ACTIVE || user.status == UserStatus.PENDING),
      "roles" to roles.map { mapOf("value" to it, "display" to it) },
      "meta" to
        mapOf(
          "resourceType" to "User",
          "created" to user.createdAt?.toString(),
          "lastModified" to user.updatedAt?.toString(),
        ),
    )
  }

  private fun groupResource(group: ScimGroup): Map<String, Any?> {
    val members =
      group.members.mapNotNull { node ->
        val value = node.asText("").trim()
        if (value.isEmpty()) null else mapOf("value" to value, "display" to value)
      }
    return linkedMapOf(
      "schemas" to listOf(GROUP_SCHEMA),
      "id" to group.id?.toString(),
      "externalId" to group.externalId,
      "displayName" to group.displayName,
      "roleName" to group.roleName,
      "members" to members,
      "meta" to
        mapOf(
          "resourceType" to "Group",
          "created" to group.createdAt?.toString(),
          "lastModified" to group.updatedAt?.toString(),
        ),
    )
  }

  private fun listResponse(resources: List<Map<String, Any?>>): Map<String, Any?> =
    linkedMapOf(
      "schemas" to listOf(LIST_SCHEMA),
      "totalResults" to resources.size,
      "startIndex" to 1,
      "itemsPerPage" to resources.size,
      "Resources" to resources,
    )

  private fun tokenView(row: ScimToken) =
    ScimTokenView(
      id = row.id,
      hospitalId = row.hospitalId,
      name = row.name,
      tokenPrefix = row.tokenPrefix,
      defaultRole = row.defaultRole,
      status = row.status,
      lastUsedAt = row.lastUsedAt,
      expiresAt = row.expiresAt,
      revokedAt = row.revokedAt,
      createdAt = row.createdAt,
    )

  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  private fun requireTenant(
    boundHospitalId: UUID?,
    rowHospitalId: UUID?,
  ) {
    if (boundHospitalId != null && rowHospitalId != boundHospitalId) throw AccessDeniedException("TENANT_FORBIDDEN")
  }

  private fun randomString(length: Int): String =
    buildString(length) {
      repeat(length) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
    }
}
