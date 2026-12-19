package com.squamed.core.identity.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.identity.domain.IdentityBreakGlassAccess
import com.squamed.core.identity.domain.SessionRecord
import com.squamed.core.identity.repository.IdentityBreakGlassAccessRepository
import com.squamed.core.identity.repository.SessionRepository
import com.squamed.core.identity.security.JwtService
import com.squamed.core.identity.security.TokenBlacklistService
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.util.UUID

data class SessionView(
  val id: UUID,
  val ipAddress: String?,
  val userAgent: String?,
  val deviceId: UUID?,
  val hospitalId: UUID?,
  val createdAt: Instant?,
  val expiresAt: Instant,
  val revoked: Boolean,
  val current: Boolean,
)

data class BreakGlassRequestDto(
  val hospitalId: UUID? = null,
  val reason: String,
  val scope: String,
  val expiresAt: Instant? = null,
)

data class BreakGlassDecisionDto(
  val note: String? = null,
)

data class BreakGlassView(
  val id: UUID?,
  val hospitalId: UUID,
  val userId: UUID,
  val reason: String,
  val scope: String,
  val status: String,
  val requestedAt: Instant,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val expiresAt: Instant,
  val revokedAt: Instant?,
  val redeemedAt: Instant?,
  val decisionNote: String?,
  val active: Boolean,
)

data class BreakGlassRedeemView(
  val requestId: UUID?,
  val accessToken: String,
  val sessionId: UUID,
  val scope: String,
  val expiresAt: Instant,
)

@Service
class IdentitySecurityService(
  private val sessionRepository: SessionRepository,
  private val breakGlassRepository: IdentityBreakGlassAccessRepository,
  private val policyService: IdentitySecurityPolicyService,
  private val jwtService: JwtService,
  private val tokenBlacklistService: TokenBlacklistService,
  private val deviceRegistryService: DeviceRegistryService,
  @Value("\${squamed.security.jwt.refresh-token-ttl-days}") private val refreshTtlDays: Long,
) {
  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  @Transactional(readOnly = true)
  fun sessions(
    userId: UUID,
    currentSessionId: UUID,
  ): List<SessionView> =
    sessionRepository.findByUserIdAndRevokedAtIsNull(userId).map { row ->
      SessionView(
        id = row.id ?: error("SESSION_ID_MISSING"),
        ipAddress = row.ipAddress,
        userAgent = row.userAgent,
        deviceId = row.deviceId,
        hospitalId = row.hospitalId,
        createdAt = row.createdAt,
        expiresAt = row.expiresAt,
        revoked = row.isRevoked(),
        current = row.id == currentSessionId,
      )
    }

  @Transactional
  fun revokeSession(
    userId: UUID,
    sessionId: UUID,
  ) {
    val session = sessionRepository.findById(sessionId).orElse(null)
    if (session == null || session.userId != userId) throw NoSuchElementException("SESSION_NOT_FOUND")
    revoke(session)
  }

  @Transactional
  fun revokeOtherSessions(
    userId: UUID,
    currentSessionId: UUID,
  ): Int {
    val others = sessionRepository.findByUserIdAndRevokedAtIsNull(userId).filter { it.id != currentSessionId }
    others.forEach { revoke(it) }
    return others.size
  }

  private fun revoke(session: SessionRecord) {
    if (session.revokedAt == null) {
      session.revokedAt = Instant.now()
      sessionRepository.save(session)
      tokenBlacklistService.revokeSession(
        session.id ?: error("SESSION_ID_MISSING"),
        session.refreshTokenHash,
        Duration.ofDays(refreshTtlDays),
      )
    }
  }

  @Transactional(readOnly = true)
  fun breakGlassRequests(hospitalId: UUID?): List<BreakGlassView> =
    breakGlassRepository.findAllByOrderByRequestedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::view)

  @Transactional
  fun requestBreakGlass(
    req: BreakGlassRequestDto,
    hospitalId: UUID,
    userId: UUID,
  ): BreakGlassView {
    require(req.reason.isNotBlank() && req.scope.isNotBlank()) { "BREAK_GLASS_FIELDS_REQUIRED" }
    val maxMinutes = policyService.effectivePolicy(hospitalId).breakGlassMaxMinutes.toLong()
    val now = Instant.now()
    val requestedExpiry = req.expiresAt ?: now.plusSeconds(maxMinutes * 60)
    require(requestedExpiry.isAfter(now)) { "BREAK_GLASS_EXPIRY_INVALID" }
    val capped = if (requestedExpiry.isAfter(now.plusSeconds(maxMinutes * 60))) now.plusSeconds(maxMinutes * 60) else requestedExpiry
    val saved =
      breakGlassRepository.save(
        IdentityBreakGlassAccess(
          hospitalId = hospitalId,
          userId = userId,
          reason = req.reason.trim(),
          scope = req.scope.trim().take(400),
          expiresAt = capped,
        ).also { it.createdBy = userId },
      )
    return view(saved)
  }

  @Transactional
  fun approveBreakGlass(
    id: UUID,
    req: BreakGlassDecisionDto,
    boundHospitalId: UUID?,
    approverId: UUID,
  ): BreakGlassView {
    val row = breakGlassRepository.findById(id).orElseThrow { IllegalArgumentException("BREAK_GLASS_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    require(row.status == "PENDING") { "BREAK_GLASS_NOT_PENDING" }
    require(row.userId != approverId) { "BREAK_GLASS_SELF_APPROVAL_BLOCKED" }
    row.status = "APPROVED"
    row.approvedBy = approverId
    row.approvedAt = Instant.now()
    row.decisionNote = req.note
    row.updatedBy = approverId
    return view(breakGlassRepository.save(row))
  }

  @Transactional
  fun rejectBreakGlass(
    id: UUID,
    req: BreakGlassDecisionDto,
    boundHospitalId: UUID?,
    approverId: UUID,
  ): BreakGlassView {
    val row = breakGlassRepository.findById(id).orElseThrow { IllegalArgumentException("BREAK_GLASS_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    require(row.status == "PENDING") { "BREAK_GLASS_NOT_PENDING" }
    require(row.userId != approverId) { "BREAK_GLASS_SELF_APPROVAL_BLOCKED" }
    row.status = "REJECTED"
    row.approvedBy = approverId
    row.decisionNote = req.note
    row.updatedBy = approverId
    return view(breakGlassRepository.save(row))
  }

  @Transactional
  fun revokeBreakGlass(
    id: UUID,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): BreakGlassView {
    val row = breakGlassRepository.findById(id).orElseThrow { IllegalArgumentException("BREAK_GLASS_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    require(row.status == "APPROVED" || row.status == "PENDING") { "BREAK_GLASS_NOT_REVOCABLE" }
    row.status = "REVOKED"
    row.revokedAt = Instant.now()
    row.updatedBy = actorId
    row.sessionId?.let { sessionId ->
      sessionRepository.findById(sessionId).orElse(null)?.let { revoke(it) }
    }
    return view(breakGlassRepository.save(row))
  }

  @Transactional
  fun redeemBreakGlass(
    id: UUID,
    userId: UUID,
    ipAddress: String?,
    userAgent: String?,
  ): BreakGlassRedeemView {
    val row = breakGlassRepository.findById(id).orElseThrow { IllegalArgumentException("BREAK_GLASS_NOT_FOUND") }
    require(row.userId == userId) { "BREAK_GLASS_NOT_OWNER" }
    require(row.status == "APPROVED") { "BREAK_GLASS_NOT_APPROVED" }
    require(row.revokedAt == null && row.redeemedAt == null) { "BREAK_GLASS_ALREADY_REDEEMED" }
    val now = Instant.now()
    require(row.expiresAt.isAfter(now)) { "BREAK_GLASS_EXPIRED" }
    val maxMinutes = policyService.effectivePolicy(row.hospitalId).breakGlassMaxMinutes.toLong()
    val expiry = if (row.expiresAt.isAfter(now.plusSeconds(maxMinutes * 60))) now.plusSeconds(maxMinutes * 60) else row.expiresAt
    val deviceId =
      deviceRegistryService
        .registerOrTouch(userId, deviceRegistryService.fingerprint(userAgent), "Break-glass session", row.hospitalId)
        .id
    val session =
      sessionRepository.save(
        SessionRecord(
          userId = userId,
          tokenHash = UUID.randomUUID().toString(),
          refreshTokenHash = UUID.randomUUID().toString(),
          ipAddress = ipAddress,
          userAgent = userAgent?.take(512),
          deviceId = deviceId,
          hospitalId = row.hospitalId,
          expiresAt = expiry,
        ),
      )
    val sessionId = session.id ?: throw IllegalStateException("SESSION_ID_MISSING")
    val ttlMinutes = Duration.between(now, expiry).toMinutes().coerceAtLeast(1)
    val token = jwtService.generateBreakGlassToken(userId, row.hospitalId, sessionId, row.scope, ttlMinutes)
    session.tokenHash = hash(token)
    sessionRepository.save(session)
    row.redeemedAt = now
    row.sessionId = sessionId
    row.updatedBy = userId
    breakGlassRepository.save(row)
    return BreakGlassRedeemView(
      requestId = row.id,
      accessToken = token,
      sessionId = sessionId,
      scope = row.scope,
      expiresAt = expiry,
    )
  }

  private fun hash(raw: String): String =
    java.security.MessageDigest
      .getInstance("SHA-256")
      .digest(raw.toByteArray())
      .joinToString("") { "%02x".format(it) }

  private fun view(row: IdentityBreakGlassAccess): BreakGlassView {
    val active = row.status == "APPROVED" && row.revokedAt == null && row.expiresAt.isAfter(Instant.now())
    return BreakGlassView(
      id = row.id,
      hospitalId = row.hospitalId,
      userId = row.userId,
      reason = row.reason,
      scope = row.scope,
      status = row.status,
      requestedAt = row.requestedAt,
      approvedBy = row.approvedBy,
      approvedAt = row.approvedAt,
      expiresAt = row.expiresAt,
      revokedAt = row.revokedAt,
      redeemedAt = row.redeemedAt,
      decisionNote = row.decisionNote,
      active = active,
    )
  }
}
