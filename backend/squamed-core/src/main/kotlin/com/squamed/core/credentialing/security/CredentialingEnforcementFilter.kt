package com.squamed.core.credentialing.security

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.credentialing.service.CredentialingService
import com.squamed.core.identity.security.SquamedPrincipal
import jakarta.servlet.FilterChain
import jakarta.servlet.ReadListener
import jakarta.servlet.ServletInputStream
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletRequestWrapper
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.MediaType
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.util.UUID

/**
 * Enforces credentialing/privileging on scheduling, prescribing and OT booking endpoints without
 * editing those packages. Policy toggles and the audit log live under /api/v1/credentialing.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
class CredentialingEnforcementFilter(
  private val credentialingService: CredentialingService,
  private val objectMapper: ObjectMapper,
) : OncePerRequestFilter() {
  private val log = LoggerFactory.getLogger(CredentialingEnforcementFilter::class.java)

  private data class Target(
    val action: String,
    val subjectUserId: UUID?,
    val contextRef: String?,
  )

  private class CachedBodyRequest(
    request: HttpServletRequest,
    private val bytes: ByteArray,
  ) : HttpServletRequestWrapper(request) {
    override fun getInputStream(): ServletInputStream {
      val input = ByteArrayInputStream(bytes)
      return object : ServletInputStream() {
        override fun isFinished(): Boolean = input.available() == 0

        override fun isReady(): Boolean = true

        override fun setReadListener(readListener: ReadListener?) = Unit

        override fun read(): Int = input.read()
      }
    }

    override fun getReader(): BufferedReader = BufferedReader(InputStreamReader(ByteArrayInputStream(bytes), StandardCharsets.UTF_8))

    override fun getContentLength(): Int = bytes.size

    override fun getContentLengthLong(): Long = bytes.size.toLong()
  }

  override fun shouldNotFilter(request: HttpServletRequest): Boolean {
    val method = request.method.uppercase()
    if (method !in setOf("POST", "PUT", "PATCH")) return true
    return !matchesPath(request.requestURI, method)
  }

  private fun matchesPath(
    path: String,
    method: String,
  ): Boolean =
    (method == "POST" && Regex("^/api/v1/encounters/[^/]+/prescriptions$").matches(path)) ||
      (method == "POST" && path == "/api/v1/schedules/templates") ||
      (method == "PUT" && Regex("^/api/v1/schedules/templates/[^/]+$").matches(path)) ||
      (method == "POST" && path == "/api/v1/appointments") ||
      (method == "POST" && path == "/api/v1/surgery/schedules") ||
      (method == "POST" && Regex("^/api/v1/surgery/schedules/[^/]+/ot-allocation$").matches(path))

  private fun uuidOf(
    node: JsonNode?,
    field: String,
  ): UUID? =
    node
      ?.path(field)
      ?.takeIf { it.isTextual }
      ?.asText()
      ?.let { runCatching { UUID.fromString(it) }.getOrNull() }

  private fun resolveTarget(
    path: String,
    method: String,
    node: JsonNode?,
    actorId: UUID,
  ): Target? =
    when {
      method == "POST" && Regex("^/api/v1/encounters/[^/]+/prescriptions$").matches(path) -> {
        Target(CredentialingService.ACTION_PRESCRIBE, actorId, path)
      }

      method == "POST" && path == "/api/v1/schedules/templates" -> {
        Target(CredentialingService.ACTION_SCHEDULE_OPD, uuidOf(node, "doctorId") ?: actorId, path)
      }

      method == "PUT" && Regex("^/api/v1/schedules/templates/[^/]+$").matches(path) -> {
        val id = path.substringAfterLast("/").let { runCatching { UUID.fromString(it) }.getOrNull() }
        val subject = id?.let { credentialingService.templateDoctorId(it) } ?: actorId
        Target(CredentialingService.ACTION_SCHEDULE_OPD, subject, path)
      }

      method == "POST" && path == "/api/v1/appointments" -> {
        val slotId = uuidOf(node, "slotId")
        val subject = uuidOf(node, "doctorId") ?: slotId?.let { credentialingService.slotDoctorId(it) } ?: actorId
        Target(CredentialingService.ACTION_SCHEDULE_OPD, subject, path)
      }

      method == "POST" && path == "/api/v1/surgery/schedules" -> {
        Target(CredentialingService.ACTION_BOOK_OT, uuidOf(node, "surgeonId") ?: actorId, path)
      }

      method == "POST" && Regex("^/api/v1/surgery/schedules/[^/]+/ot-allocation$").matches(path) -> {
        val id = path.split("/").getOrNull(5)?.let { runCatching { UUID.fromString(it) }.getOrNull() }
        val subject = id?.let { credentialingService.surgerySurgeonId(it) } ?: actorId
        Target(CredentialingService.ACTION_BOOK_OT, subject, path)
      }

      else -> {
        null
      }
    }

  override fun doFilterInternal(
    request: HttpServletRequest,
    response: HttpServletResponse,
    filterChain: FilterChain,
  ) {
    val authentication = SecurityContextHolder.getContext().authentication
    val principal = authentication?.principal as? SquamedPrincipal
    val hospitalId = principal?.hospitalId
    if (principal == null || hospitalId == null) {
      filterChain.doFilter(request, response)
      return
    }
    val method = request.method.uppercase()
    val path = request.requestURI
    val bytes = request.inputStream.readAllBytes()
    val wrapped = CachedBodyRequest(request, bytes)
    val node =
      if (bytes.isEmpty()) {
        null
      } else {
        try {
          objectMapper.readTree(bytes)
        } catch (_: Exception) {
          null
        }
      }
    val target = resolveTarget(path, method, node, principal.userId)
    if (target != null) {
      try {
        val decision =
          credentialingService.enforce(
            hospitalId = hospitalId,
            subjectUserId = target.subjectUserId,
            rawAction = target.action,
            actorUserId = principal.userId,
            endpoint = "$method $path",
            contextRef = target.contextRef,
          )
        if (!decision.allowed) {
          response.status = HttpServletResponse.SC_FORBIDDEN
          response.characterEncoding = "UTF-8"
          response.contentType = MediaType.APPLICATION_JSON_VALUE
          response.writer.write(
            objectMapper.writeValueAsString(
              mapOf(
                "error" to
                  mapOf(
                    "code" to "CREDENTIALING_DENIED",
                    "message" to "Credentialing check failed: ${decision.reason}",
                    "reason" to decision.reason,
                  ),
                "timestamp" to Instant.now().toString(),
              ),
            ),
          )
          return
        }
      } catch (e: Exception) {
        log.warn("Credentialing enforcement error for {} {}: {}", method, path, e.message)
      }
    }
    filterChain.doFilter(wrapped, response)
  }
}
