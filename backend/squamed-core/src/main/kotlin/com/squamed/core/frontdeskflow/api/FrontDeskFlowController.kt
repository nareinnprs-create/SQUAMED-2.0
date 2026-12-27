package com.squamed.core.frontdeskflow.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.frontdeskflow.service.FrontDeskFlowService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/front-desk")
class FrontDeskFlowController(
  private val service: FrontDeskFlowService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/sessions")
  @RequiresPermission("frontdeskflow:read:counter")
  @Transactional(readOnly = true)
  fun sessions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FrontDeskFlowSessionDto>> = ApiResponse.ok(service.sessions(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("frontdeskflow:manage:session")
  @Transactional
  fun createSession(
    @RequestBody req: FrontDeskFlowSessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FrontDeskFlowSessionDto> = ApiResponse.ok(service.createSession(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/sessions/{id}/status")
  @RequiresPermission("frontdeskflow:manage:session")
  @Transactional
  fun updateSessionStatus(
    @PathVariable id: UUID,
    @RequestBody req: FrontDeskFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FrontDeskFlowSessionDto> = ApiResponse.ok(service.updateSessionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/search-log")
  @RequiresPermission("frontdeskflow:read:counter")
  @Transactional(readOnly = true)
  fun searchLog(
    @RequestParam(name = "queryType", required = false) queryType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FrontDeskFlowSearchLogDto>> = ApiResponse.ok(service.searchLog(tenantResolver.pinOrDefault(principal, null), queryType))

  @PostMapping("/search-log")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("frontdeskflow:write:counter")
  @Transactional
  fun createSearchLog(
    @RequestBody req: FrontDeskFlowSearchLogRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FrontDeskFlowSearchLogDto> = ApiResponse.ok(service.createSearchLog(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/registration-drafts")
  @RequiresPermission("frontdeskflow:read:counter")
  @Transactional(readOnly = true)
  fun registrationDrafts(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FrontDeskFlowRegistrationDraftDto>> = ApiResponse.ok(service.registrationDrafts(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/registration-drafts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("frontdeskflow:write:counter")
  @Transactional
  fun createRegistrationDraft(
    @RequestBody req: FrontDeskFlowRegistrationDraftRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FrontDeskFlowRegistrationDraftDto> = ApiResponse.ok(service.createRegistrationDraft(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/registration-drafts/{id}/status")
  @RequiresPermission("frontdeskflow:write:counter")
  @Transactional
  fun updateRegistrationDraftStatus(
    @PathVariable id: UUID,
    @RequestBody req: FrontDeskFlowRegistrationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FrontDeskFlowRegistrationDraftDto> =
    ApiResponse.ok(service.updateRegistrationDraftStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/tokens")
  @RequiresPermission("frontdeskflow:read:counter")
  @Transactional(readOnly = true)
  fun tokens(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "department", required = false) department: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FrontDeskFlowTokenDto>> = ApiResponse.ok(service.tokens(tenantResolver.pinOrDefault(principal, null), status, department))

  @PostMapping("/tokens")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("frontdeskflow:write:counter")
  @Transactional
  fun createToken(
    @RequestBody req: FrontDeskFlowTokenRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FrontDeskFlowTokenDto> = ApiResponse.ok(service.createToken(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/tokens/{id}/status")
  @RequiresPermission("frontdeskflow:write:counter")
  @Transactional
  fun updateTokenStatus(
    @PathVariable id: UUID,
    @RequestBody req: FrontDeskFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FrontDeskFlowTokenDto> = ApiResponse.ok(service.updateTokenStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/advances")
  @RequiresPermission("frontdeskflow:read:counter")
  @Transactional(readOnly = true)
  fun advances(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FrontDeskFlowAdvanceDto>> = ApiResponse.ok(service.advances(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/advances")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("frontdeskflow:write:counter")
  @Transactional
  fun createAdvance(
    @RequestBody req: FrontDeskFlowAdvanceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FrontDeskFlowAdvanceDto> = ApiResponse.ok(service.createAdvance(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/advances/{id}/status")
  @RequiresPermission("frontdeskflow:write:counter")
  @Transactional
  fun updateAdvanceStatus(
    @PathVariable id: UUID,
    @RequestBody req: FrontDeskFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FrontDeskFlowAdvanceDto> = ApiResponse.ok(service.updateAdvanceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/prints")
  @RequiresPermission("frontdeskflow:read:counter")
  @Transactional(readOnly = true)
  fun prints(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FrontDeskFlowPrintDto>> = ApiResponse.ok(service.prints(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/prints")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("frontdeskflow:write:counter")
  @Transactional
  fun createPrint(
    @RequestBody req: FrontDeskFlowPrintRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FrontDeskFlowPrintDto> = ApiResponse.ok(service.createPrint(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/prints/{id}/status")
  @RequiresPermission("frontdeskflow:write:counter")
  @Transactional
  fun updatePrintStatus(
    @PathVariable id: UUID,
    @RequestBody req: FrontDeskFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FrontDeskFlowPrintDto> = ApiResponse.ok(service.updatePrintStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("frontdeskflow:read:counter")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
