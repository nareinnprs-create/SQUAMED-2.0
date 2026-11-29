package com.squamed.core.ecosystem.api

import com.squamed.core.ecosystem.service.AuthenticatedApp
import com.squamed.core.ecosystem.service.DeveloperService
import com.squamed.core.identity.security.SquamedPrincipal
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.util.UUID

/**
 * 08.01: API-key authentication. A credential authenticates an *app*, and its scopes become
 * authorities of the form `PERM_<scope>`; `SquamedPermissionEvaluator` honours those before it
 * looks at the user's roles, so an API key can never exceed the scopes it was issued with.
 *
 * A request without `X-Api-Key`, or with one that does not authenticate, is left untouched so the
 * JWT filter can handle it.
 */
@Component
class ApiKeyAuthenticationFilter(
  private val developerService: DeveloperService,
) : OncePerRequestFilter() {
  companion object {
    const val HEADER = "X-Api-Key"
    const val AUTHORITY_PREFIX = "PERM_"
  }

  override fun doFilterInternal(
    request: HttpServletRequest,
    response: HttpServletResponse,
    filterChain: FilterChain,
  ) {
    val apiKey = request.getHeader(HEADER)
    if (apiKey.isNullOrBlank()) {
      filterChain.doFilter(request, response)
      return
    }
    val authenticated: AuthenticatedApp? = developerService.authenticate(apiKey)
    if (authenticated == null) {
      response.status = HttpServletResponse.SC_UNAUTHORIZED
      response.contentType = "application/json"
      response.writer.write("""{"error":{"code":"API_KEY_INVALID","message":"API key is not valid"},"timestamp":"${java.time.Instant.now()}"}""")
      return
    }
    if (!developerService.allowRequest(authenticated.credential.id!!)) {
      response.status = 429
      response.contentType = "application/json"
      response.writer.write("""{"error":{"code":"RATE_LIMITED","message":"Request budget exhausted"},"timestamp":"${java.time.Instant.now()}"}""")
      return
    }
    val principal =
      SquamedPrincipal(
        userId = authenticated.app.id ?: UUID.randomUUID(),
        sessionId = authenticated.credential.id!!,
        hospitalId = authenticated.app.hospitalId,
        jti = authenticated.credential.keyPrefix,
      )
    val authentication =
      UsernamePasswordAuthenticationToken(
        principal,
        null,
        authenticated.scopes.map { SimpleGrantedAuthority(AUTHORITY_PREFIX + it) },
      )
    SecurityContextHolder.getContext().authentication = authentication
    try {
      filterChain.doFilter(request, response)
    } finally {
      developerService.recordRequest(authenticated.app.id!!, response.status)
      SecurityContextHolder.clearContext()
    }
  }
}
