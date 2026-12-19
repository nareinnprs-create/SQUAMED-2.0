package com.squamed.core.credentialing.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.credentialing.service.CredentialingService
import com.squamed.core.hr.api.PrivilegeView
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/credentialing")
class CredentialingController(
  private val service: CredentialingService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/policy")
  @RequiresPermission("credentialing:read:credentialing")
  @Transactional
  fun policy(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CredentialingPolicyView> = ApiResponse.ok(service.policy(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PutMapping("/policy")
  @RequiresPermission("credentialing:write:credentialing")
  @Transactional
  fun updatePolicy(
    @RequestBody dto: CredentialingPolicyDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CredentialingPolicyView> = ApiResponse.ok(service.updatePolicy(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/check")
  @RequiresPermission("credentialing:read:credentialing")
  @Transactional
  fun check(
    @RequestParam(name = "userId") userId: UUID,
    @RequestParam(name = "action") action: String,
    @RequestParam(name = "contextRef", required = false) contextRef: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CredentialingCheckView> =
    ApiResponse.ok(
      service.enforce(
        tenantResolver.pinOrDefault(principal, null),
        userId,
        action,
        principal.userId,
        "GET /api/v1/credentialing/check",
        contextRef,
      ),
    )

  @PostMapping("/assert")
  @RequiresPermission("credentialing:read:credentialing")
  @Transactional
  fun assert(
    @RequestBody dto: CredentialingAssertDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CredentialingCheckView> =
    ApiResponse.ok(
      service.enforce(
        tenantResolver.pinOrDefault(principal, null),
        dto.userId ?: principal.userId,
        dto.action,
        principal.userId,
        "POST /api/v1/credentialing/assert",
        dto.contextRef,
      ),
    )

  @GetMapping("/enforcement-log")
  @RequiresPermission("credentialing:read:credentialing")
  @Transactional(readOnly = true)
  fun enforcementLog(
    @RequestParam(name = "limit", defaultValue = "100") limit: Int,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CredentialingEnforcementLogView>> = ApiResponse.ok(service.enforcementLog(tenantResolver.pinOrDefault(principal, null), limit))

  @PostMapping("/privileges/{id}/extend")
  @RequiresPermission("credentialing:write:credentialing")
  @Transactional
  fun extendPrivilege(
    @PathVariable id: UUID,
    @RequestBody dto: CredentialingPrivilegeExtendDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrivilegeView> =
    ApiResponse.ok(service.extendPrivilege(id, tenantResolver.pinOrDefault(principal, null), dto.expiresOn, dto.notes, principal.userId))
}
