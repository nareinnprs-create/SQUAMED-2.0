package com.squamed.core.identity.service

import com.squamed.core.identity.domain.MfaRecoveryCode
import com.squamed.core.identity.repository.MfaRecoveryCodeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.UUID

@Service
class RecoveryCodeService(
  private val repository: MfaRecoveryCodeRepository,
) {
  companion object {
    const val CODE_COUNT = 10
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val random = SecureRandom()

    fun generateCodes(count: Int = CODE_COUNT): List<String> =
      List(count) {
        val raw =
          buildString(8) {
            repeat(8) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
          }
        "${raw.substring(0, 4)}-${raw.substring(4, 8)}"
      }

    fun normalize(code: String): String = code.trim().uppercase().replace(" ", "")

    fun hash(code: String): String =
      MessageDigest
        .getInstance("SHA-256")
        .digest(normalize(code).toByteArray())
        .joinToString("") { "%02x".format(it) }
  }

  @Transactional
  fun regenerate(userId: UUID): List<String> {
    val existing = repository.findByUserId(userId)
    if (existing.isNotEmpty()) repository.deleteAll(existing)
    val codes = generateCodes()
    repository.saveAll(
      codes.map { code ->
        MfaRecoveryCode(userId = userId, codeHash = hash(code))
      },
    )
    return codes
  }

  @Transactional(readOnly = true)
  fun remaining(userId: UUID): Int = repository.findByUserIdAndUsedAtIsNull(userId).size

  @Transactional
  fun consume(
    userId: UUID,
    code: String,
  ): Boolean {
    val normalized = normalize(code)
    if (!Regex("^[A-Z0-9]{4}-[A-Z0-9]{4}$").matches(normalized)) return false
    val targetHash = hash(normalized)
    val match = repository.findByUserIdAndUsedAtIsNull(userId).firstOrNull { it.codeHash == targetHash } ?: return false
    match.usedAt = Instant.now()
    repository.save(match)
    return true
  }
}
