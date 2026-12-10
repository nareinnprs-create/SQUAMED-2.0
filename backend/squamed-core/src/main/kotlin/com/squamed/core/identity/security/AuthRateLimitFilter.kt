package com.squamed.core.identity.security

import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/**
 * Login and registration are the two endpoints an unauthenticated caller can reach; without a limit
 * they are a password-spraying and account-creation surface. A fixed one-minute window per client IP
 * is enough for a single-instance demo and costs no dependency.
 *
 * shortcut: in-memory per instance; move to Redis before running more than one replica.
 */
@Component
class AuthRateLimitFilter(
  private val objectMapper: ObjectMapper,
) : OncePerRequestFilter() {
  private data class Window(
    var startedAt: Long,
    var count: Int,
  )

  private val windows = ConcurrentHashMap<String, Window>()

  override fun shouldNotFilter(request: HttpServletRequest): Boolean {
    val path = request.requestURI
    val guarded =
      path == "/api/v1/auth/login" ||
        path == "/api/v1/auth/register" ||
        path == "/api/v1/auth/mfa/verify"
    return !guarded
  }

  override fun doFilterInternal(
    request: HttpServletRequest,
    response: HttpServletResponse,
    filterChain: FilterChain,
  ) {
    if (isLoopback(request)) {
      filterChain.doFilter(request, response)
      return
    }
    val key = "${request.requestURI}|${clientIp(request)}"
    val now = System.currentTimeMillis()
    val window =
      windows.compute(key) { _, current ->
        if (current == null || now - current.startedAt >= WINDOW_MS) Window(now, 1) else current.apply { count += 1 }
      }!!
    if (window.count > limitFor(request.requestURI)) {
      response.status = HttpStatus.TOO_MANY_REQUESTS.value()
      response.contentType = MediaType.APPLICATION_JSON_VALUE
      response.writer.write(
        objectMapper.writeValueAsString(
          mapOf(
            "error" to
              mapOf(
                "code" to "RATE_LIMITED",
                "message" to "Too many attempts; wait a minute and try again",
                "details" to emptyList<String>(),
              ),
            "timestamp" to Instant.now().toString(),
          ),
        ),
      )
      return
    }
    filterChain.doFilter(request, response)
  }

  private fun clientIp(request: HttpServletRequest): String {
    val forwarded = request.getHeader("CF-Connecting-IP") ?: request.getHeader("X-Forwarded-For")
    val first =
      forwarded
        ?.split(",")
        ?.firstOrNull()
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
    return first ?: request.remoteAddr
  }

  // The container's own entrypoint seeds the demo through the API from loopback; that is not an
  // attack surface (the port is bound to 127.0.0.1), and rate-limiting it would break the seed.
  private fun isLoopback(request: HttpServletRequest): Boolean {
    val ip = clientIp(request)
    return ip == "127.0.0.1" || ip == "::1" || ip == "0:0:0:0:0:0:0:1"
  }

  private companion object {
    // Account creation is the dangerous surface, so it stays tight. Login has to absorb a whole
    // rehearsal signing in 37 seats and a room of presenters behind one NAT, so it is looser; a
    // production deployment should add per-account lockout on top of this floor.
    const val LOGIN_LIMIT = 120
    const val REGISTER_LIMIT = 20
    const val MFA_LIMIT = 20
    const val WINDOW_MS = 60_000L
  }

  private fun limitFor(path: String): Int =
    when (path) {
      "/api/v1/auth/register" -> REGISTER_LIMIT
      "/api/v1/auth/mfa/verify" -> MFA_LIMIT
      else -> LOGIN_LIMIT
    }
}
