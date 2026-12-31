package com.squamed.core.identity.api

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.identity.service.BreakGlassDecisionDto
import com.squamed.core.identity.service.BreakGlassRedeemView
import com.squamed.core.identity.service.BreakGlassRequestDto
import com.squamed.core.identity.service.BreakGlassView
import com.squamed.core.identity.service.IdentitySecurityPolicyService
import com.squamed.core.identity.service.IdentitySecurityService
import com.squamed.core.identity.service.IssuedScimTokenView
import com.squamed.core.identity.service.ScimService
import com.squamed.core.identity.service.ScimTokenRequest
import com.squamed.core.identity.service.ScimTokenView
import com.squamed.core.identity.service.SecurityPolicyRequest
import com.squamed.core.identity.service.SecurityPolicyView
import com.squamed.core.identity.service.SessionView
import com.squamed.core.identity.service.SsoConfigRequest
import com.squamed.core.identity.service.SsoConfigView
import com.squamed.core.identity.service.SsoProviderView
import com.squamed.core.identity.service.SsoService
import com.squamed.core.identity.service.SsoStartView
import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

data class LdapLoginDto(
  val username: String,
  val password: String,
  val hospitalId: UUID? = null,
)

@RestController
@RequestMapping("/api/v1/identity/sso")
class SsoAdminController(
  private val ssoService: SsoService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/configs")
  @RequiresPermission("identity:read:sso")
  fun configs(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SsoConfigView>> = ApiResponse.ok(ssoService.listConfigs(tenantResolver.pin(principal, null)))

  @PostMapping("/configs")
  @RequiresPermission("identity:manage:sso")
  fun upsert(
    @RequestBody req: SsoConfigRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SsoConfigView> = ApiResponse.ok(ssoService.upsertConfig(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @DeleteMapping("/configs/{id}")
  @RequiresPermission("identity:manage:sso")
  fun delete(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Boolean>> {
    ssoService.deleteConfig(id, principal.hospitalId)
    return ApiResponse.ok(mapOf("deleted" to true))
  }

  @PostMapping("/configs/{id}/test")
  @RequiresPermission("identity:manage:sso")
  fun test(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SsoConfigView> = ApiResponse.ok(ssoService.testConfig(id, principal.hospitalId, principal.userId))
}

@RestController
@RequestMapping("/api/v1/auth/sso")
class SsoAuthController(
  private val ssoService: SsoService,
) {
  @GetMapping("/providers")
  fun providers(
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
  ): ApiResponse<List<SsoProviderView>> = ApiResponse.ok(ssoService.publicProviders(hospitalId))

  @PostMapping("/{code}/start")
  fun start(
    @PathVariable code: String,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @RequestParam(name = "redirectUri", required = false) redirectUri: String?,
    request: HttpServletRequest,
  ): ApiResponse<SsoStartView> {
    val origin = request.getHeader("Origin") ?: "${request.scheme}://${request.serverName}${if (request.serverPort > 0) ":${request.serverPort}" else ""}"
    return ApiResponse.ok(ssoService.start(code, hospitalId, redirectUri, origin))
  }

  @GetMapping("/{code}/callback")
  fun callbackGet(
    @PathVariable code: String,
    @RequestParam params: Map<String, String>,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    request: HttpServletRequest,
  ): ApiResponse<com.squamed.core.identity.service.AuthService.LoginResult> =
    ApiResponse.ok(
      ssoService.callback(
        code,
        params,
        hospitalId,
        request.remoteAddr,
        request.getHeader("User-Agent"),
      ),
    )

  @PostMapping("/{code}/callback")
  fun callbackPost(
    @PathVariable code: String,
    @RequestBody(required = false) body: Map<String, String>?,
    @RequestParam(required = false) params: Map<String, String>,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    request: HttpServletRequest,
  ): ApiResponse<com.squamed.core.identity.service.AuthService.LoginResult> {
    val merged = linkedMapOf<String, String>()
    params.forEach { (key, value) -> merged[key] = value }
    body?.forEach { (key, value) -> merged[key] = value }
    return ApiResponse.ok(
      ssoService.callback(
        code,
        merged,
        hospitalId,
        request.remoteAddr,
        request.getHeader("User-Agent"),
      ),
    )
  }

  @PostMapping("/{code}/ldap-login")
  fun ldapLogin(
    @PathVariable code: String,
    @RequestBody dto: LdapLoginDto,
    request: HttpServletRequest,
  ): ApiResponse<com.squamed.core.identity.service.AuthService.LoginResult> =
    ApiResponse.ok(
      ssoService.ldapLogin(
        code,
        dto.username,
        dto.password,
        dto.hospitalId,
        request.remoteAddr,
        request.getHeader("User-Agent"),
      ),
    )

  @GetMapping("/{code}/status")
  fun status(
    @PathVariable code: String,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
  ): ApiResponse<Map<String, Any?>> {
    val providers = ssoService.publicProviders(hospitalId)
    val match = providers.firstOrNull { it.code.equals(code, true) } ?: throw IllegalArgumentException("SSO_PROVIDER_NOT_FOUND")
    return ApiResponse.ok(
      mapOf(
        "code" to match.code,
        "providerType" to match.providerType,
        "mode" to match.mode,
        "loginEndpoint" to if (match.providerType == "LDAP") "/api/v1/auth/sso/${match.code}/ldap-login" else "/api/v1/auth/sso/${match.code}/start",
        "callbackEndpoint" to "/api/v1/auth/sso/${match.code}/callback",
        "tokenEndpoint" to "/api/v1/auth/login",
      ),
    )
  }
}

@RestController
@RequestMapping("/api/v1/identity/scim")
class ScimAdminController(
  private val scimService: ScimService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/tokens")
  @RequiresPermission("identity:manage:scim")
  fun tokens(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ScimTokenView>> = ApiResponse.ok(scimService.listTokens(tenantResolver.pin(principal, null)))

  @PostMapping("/tokens")
  @RequiresPermission("identity:manage:scim")
  fun createToken(
    @RequestBody req: ScimTokenRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IssuedScimTokenView> = ApiResponse.ok(scimService.createToken(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PostMapping("/tokens/{id}/revoke")
  @RequiresPermission("identity:manage:scim")
  fun revokeToken(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ScimTokenView> = ApiResponse.ok(scimService.revokeToken(id, principal.hospitalId, principal.userId))

  @GetMapping("/logs")
  @RequiresPermission("identity:manage:scim")
  fun logs(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(scimService.provisionLogs(tenantResolver.pin(principal, null)))
}

@RestController
@RequestMapping("/api/v1/scim/v2")
class ScimController(
  private val scimService: ScimService,
) {
  @GetMapping("/ServiceProviderConfig")
  fun serviceProviderConfig(
    @RequestHeader(name = "Authorization", required = false) authorization: String?,
  ): ResponseEntity<Map<String, Any?>> {
    scimService.authenticate(authorization)
    return ResponseEntity.ok(
      linkedMapOf(
        "schemas" to listOf("urn:ietf:params:scim:schemas:core:2.0:ServiceProviderConfig"),
        "patch" to mapOf("supported" to true),
        "bulk" to mapOf("supported" to false, "maxOperations" to 0, "maxPayloadSize" to 0),
        "filter" to mapOf("supported" to true, "maxResults" to 200),
        "changePassword" to mapOf("supported" to false),
        "sort" to mapOf("supported" to false),
        "etag" to mapOf("supported" to false),
        "authenticationSchemes" to
          listOf(
            mapOf(
              "type" to "oauthbearertoken",
              "name" to "SCIM bearer token",
              "description" to "Hospital-scoped SCIM provisioning token",
              "primary" to true,
            ),
          ),
        "meta" to mapOf("resourceType" to "ServiceProviderConfig", "location" to "/api/v1/scim/v2/ServiceProviderConfig"),
      ),
    )
  }

  @GetMapping("/Users")
  fun listUsers(
    @RequestHeader(name = "Authorization", required = false) authorization: String?,
    @RequestParam(name = "filter", required = false) filter: String?,
  ): ResponseEntity<Map<String, Any?>> = ResponseEntity.ok(scimService.listUsers(scimService.authenticate(authorization), filter))

  @GetMapping("/Users/{id}")
  fun getUser(
    @RequestHeader(name = "Authorization", required = false) authorization: String?,
    @PathVariable id: UUID,
  ): ResponseEntity<Map<String, Any?>> = ResponseEntity.ok(scimService.getUser(scimService.authenticate(authorization), id))

  @PostMapping("/Users")
  fun createUser(
    @RequestHeader(name = "Authorization", required = false) authorization: String?,
    @RequestBody body: JsonNode,
  ): ResponseEntity<Map<String, Any?>> = ResponseEntity.status(HttpStatus.CREATED).body(scimService.createUser(scimService.authenticate(authorization), body))

  @PutMapping("/Users/{id}")
  fun replaceUser(
    @RequestHeader(name = "Authorization", required = false) authorization: String?,
    @PathVariable id: UUID,
    @RequestBody body: JsonNode,
  ): ResponseEntity<Map<String, Any?>> = ResponseEntity.ok(scimService.replaceUser(scimService.authenticate(authorization), id, body))

  @PatchMapping("/Users/{id}")
  fun patchUser(
    @RequestHeader(name = "Authorization", required = false) authorization: String?,
    @PathVariable id: UUID,
    @RequestBody body: JsonNode,
  ): ResponseEntity<Map<String, Any?>> = ResponseEntity.ok(scimService.patchUser(scimService.authenticate(authorization), id, body))

  @DeleteMapping("/Users/{id}")
  fun deleteUser(
    @RequestHeader(name = "Authorization", required = false) authorization: String?,
    @PathVariable id: UUID,
  ): ResponseEntity<Void> {
    scimService.deleteUser(scimService.authenticate(authorization), id)
    return ResponseEntity.noContent().build()
  }

  @GetMapping("/Groups")
  fun listGroups(
    @RequestHeader(name = "Authorization", required = false) authorization: String?,
  ): ResponseEntity<Map<String, Any?>> = ResponseEntity.ok(scimService.listGroups(scimService.authenticate(authorization)))

  @PostMapping("/Groups")
  fun createGroup(
    @RequestHeader(name = "Authorization", required = false) authorization: String?,
    @RequestBody body: JsonNode,
  ): ResponseEntity<Map<String, Any?>> = ResponseEntity.status(HttpStatus.CREATED).body(scimService.createGroup(scimService.authenticate(authorization), body))

  @PatchMapping("/Groups/{id}")
  fun patchGroup(
    @RequestHeader(name = "Authorization", required = false) authorization: String?,
    @PathVariable id: UUID,
    @RequestBody body: JsonNode,
  ): ResponseEntity<Map<String, Any?>> = ResponseEntity.ok(scimService.patchGroup(scimService.authenticate(authorization), id, body))

  @DeleteMapping("/Groups/{id}")
  fun deleteGroup(
    @RequestHeader(name = "Authorization", required = false) authorization: String?,
    @PathVariable id: UUID,
  ): ResponseEntity<Void> {
    scimService.deleteGroup(scimService.authenticate(authorization), id)
    return ResponseEntity.noContent().build()
  }
}

@RestController
@RequestMapping("/api/v1/identity/security")
class IdentitySecurityController(
  private val policyService: IdentitySecurityPolicyService,
  private val securityService: IdentitySecurityService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/policy")
  @RequiresPermission("identity:read:security")
  fun policies(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecurityPolicyView>> = ApiResponse.ok(policyService.list(tenantResolver.pin(principal, null)))

  @PutMapping("/policy")
  @RequiresPermission("identity:manage:security")
  fun upsertPolicy(
    @RequestBody req: SecurityPolicyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecurityPolicyView> = ApiResponse.ok(policyService.upsert(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @GetMapping("/sessions")
  @PreAuthorize("isAuthenticated()")
  fun sessions(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SessionView>> = ApiResponse.ok(securityService.sessions(principal.userId, principal.sessionId))

  @DeleteMapping("/sessions/{id}")
  @PreAuthorize("isAuthenticated()")
  fun revokeSession(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Boolean>> {
    securityService.revokeSession(principal.userId, id)
    return ApiResponse.ok(mapOf("revoked" to true))
  }

  @PostMapping("/sessions/revoke-others")
  @PreAuthorize("isAuthenticated()")
  fun revokeOtherSessions(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Int>> = ApiResponse.ok(mapOf("revoked" to securityService.revokeOtherSessions(principal.userId, principal.sessionId)))

  @GetMapping("/break-glass")
  @RequiresPermission("identity:read:security")
  fun breakGlass(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BreakGlassView>> = ApiResponse.ok(securityService.breakGlassRequests(tenantResolver.pin(principal, null)))

  @PostMapping("/break-glass")
  @PreAuthorize("isAuthenticated()")
  fun requestBreakGlass(
    @RequestBody req: BreakGlassRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BreakGlassView> {
    val hospitalId = tenantResolver.pinOrDefault(principal, req.hospitalId)
    return ApiResponse.ok(securityService.requestBreakGlass(req, hospitalId, principal.userId))
  }

  @PostMapping("/break-glass/{id}/approve")
  @RequiresPermission("identity:approve:breakglass")
  fun approve(
    @PathVariable id: UUID,
    @RequestBody(required = false) req: BreakGlassDecisionDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BreakGlassView> = ApiResponse.ok(securityService.approveBreakGlass(id, req ?: BreakGlassDecisionDto(), principal.hospitalId, principal.userId))

  @PostMapping("/break-glass/{id}/reject")
  @RequiresPermission("identity:approve:breakglass")
  fun reject(
    @PathVariable id: UUID,
    @RequestBody(required = false) req: BreakGlassDecisionDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BreakGlassView> = ApiResponse.ok(securityService.rejectBreakGlass(id, req ?: BreakGlassDecisionDto(), principal.hospitalId, principal.userId))

  @PostMapping("/break-glass/{id}/revoke")
  @RequiresPermission("identity:manage:security")
  fun revoke(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BreakGlassView> = ApiResponse.ok(securityService.revokeBreakGlass(id, principal.hospitalId, principal.userId))

  @PostMapping("/break-glass/{id}/redeem")
  @PreAuthorize("isAuthenticated()")
  fun redeem(
    @PathVariable id: UUID,
    request: HttpServletRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BreakGlassRedeemView> =
    ApiResponse.ok(securityService.redeemBreakGlass(id, principal.userId, request.remoteAddr, request.getHeader("User-Agent")))
}
