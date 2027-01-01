package com.squamed.core.common.tenant

import com.squamed.core.identity.security.SquamedPrincipal
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Copies the authenticated principal's tenant identity into [TenantContext] after Spring Security
 * authenticates the request (security filter chain order -100, this filter runs after it) and
 * clears it in finally so pooled threads never leak another tenant's context.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
class TenantContextFilter : OncePerRequestFilter() {
  override fun doFilterInternal(
    request: HttpServletRequest,
    response: HttpServletResponse,
    filterChain: FilterChain,
  ) {
    val principal = SecurityContextHolder.getContext().authentication?.principal as? SquamedPrincipal
    if (principal != null) {
      TenantContext.set(principal.hospitalId, principal.userId, bypassRls = principal.hospitalId == null)
    } else {
      TenantContext.clear()
    }
    try {
      filterChain.doFilter(request, response)
    } finally {
      TenantContext.clear()
    }
  }
}
