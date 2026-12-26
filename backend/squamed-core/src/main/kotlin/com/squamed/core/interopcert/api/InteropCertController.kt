package com.squamed.core.interopcert.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.interopcert.service.InteropCertService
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
@RequestMapping("/api/v1/interop-cert")
class InteropCertController(
  private val service: InteropCertService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/interfaces")
  @RequiresPermission("interopcert:read:cert")
  @Transactional(readOnly = true)
  fun interfaces(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "protocol", required = false) protocol: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InteropCertInterfaceDto>> = ApiResponse.ok(service.interfaces(tenantResolver.pinOrDefault(principal, null), status, protocol))

  @PostMapping("/interfaces")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("interopcert:write:cert")
  @Transactional
  fun createInterface(
    @RequestBody req: InteropCertInterfaceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertInterfaceDto> = ApiResponse.ok(service.createInterface(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/interfaces/{id}/status")
  @RequiresPermission("interopcert:write:cert")
  @Transactional
  fun updateInterfaceStatus(
    @PathVariable id: UUID,
    @RequestBody req: InteropCertInterfaceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertInterfaceDto> = ApiResponse.ok(service.updateInterfaceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/credentials")
  @RequiresPermission("interopcert:read:cert")
  @Transactional(readOnly = true)
  fun credentials(
    @RequestParam(name = "interfaceId", required = false) interfaceId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "credentialType", required = false) credentialType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InteropCertCredentialDto>> =
    ApiResponse.ok(service.credentials(tenantResolver.pinOrDefault(principal, null), interfaceId, status, credentialType))

  @PostMapping("/credentials")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("interopcert:manage:credential")
  @Transactional
  fun createCredential(
    @RequestBody req: InteropCertCredentialRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertCredentialDto> = ApiResponse.ok(service.createCredential(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/credentials/{id}/status")
  @RequiresPermission("interopcert:manage:credential")
  @Transactional
  fun updateCredentialStatus(
    @PathVariable id: UUID,
    @RequestBody req: InteropCertCredentialStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertCredentialDto> = ApiResponse.ok(service.updateCredentialStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/checklists")
  @RequiresPermission("interopcert:read:cert")
  @Transactional(readOnly = true)
  fun checklists(
    @RequestParam(name = "interfaceId", required = false) interfaceId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InteropCertChecklistDto>> = ApiResponse.ok(service.checklists(tenantResolver.pinOrDefault(principal, null), interfaceId, status))

  @PostMapping("/checklists")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("interopcert:write:cert")
  @Transactional
  fun createChecklist(
    @RequestBody req: InteropCertChecklistRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertChecklistDto> = ApiResponse.ok(service.createChecklist(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/checklists/{id}/status")
  @RequiresPermission("interopcert:write:cert")
  @Transactional
  fun updateChecklistStatus(
    @PathVariable id: UUID,
    @RequestBody req: InteropCertChecklistStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertChecklistDto> = ApiResponse.ok(service.updateChecklistStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/tests")
  @RequiresPermission("interopcert:read:cert")
  @Transactional(readOnly = true)
  fun tests(
    @RequestParam(name = "interfaceId", required = false) interfaceId: UUID?,
    @RequestParam(name = "environment", required = false) environment: String?,
    @RequestParam(name = "result", required = false) result: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InteropCertTestDto>> =
    ApiResponse.ok(service.tests(tenantResolver.pinOrDefault(principal, null), interfaceId, environment, result, status))

  @PostMapping("/tests")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("interopcert:write:cert")
  @Transactional
  fun createTest(
    @RequestBody req: InteropCertTestRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertTestDto> = ApiResponse.ok(service.createTest(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/tests/{id}/status")
  @RequiresPermission("interopcert:write:cert")
  @Transactional
  fun updateTestStatus(
    @PathVariable id: UUID,
    @RequestBody req: InteropCertTestStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertTestDto> = ApiResponse.ok(service.updateTestStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/certifications")
  @RequiresPermission("interopcert:read:cert")
  @Transactional(readOnly = true)
  fun certifications(
    @RequestParam(name = "interfaceCode", required = false) interfaceCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InteropCertCertificationDto>> =
    ApiResponse.ok(service.certifications(tenantResolver.pinOrDefault(principal, null), interfaceCode, status))

  @PostMapping("/certifications")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("interopcert:write:cert")
  @Transactional
  fun createCertification(
    @RequestBody req: InteropCertCertificationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertCertificationDto> = ApiResponse.ok(service.createCertification(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/certifications/{id}/status")
  @RequiresPermission("interopcert:write:cert")
  @Transactional
  fun updateCertificationStatus(
    @PathVariable id: UUID,
    @RequestBody req: InteropCertCertificationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertCertificationDto> = ApiResponse.ok(service.updateCertificationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/replays")
  @RequiresPermission("interopcert:read:cert")
  @Transactional(readOnly = true)
  fun replays(
    @RequestParam(name = "interfaceCode", required = false) interfaceCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InteropCertReplayDto>> = ApiResponse.ok(service.replays(tenantResolver.pinOrDefault(principal, null), interfaceCode, status))

  @PostMapping("/replays")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("interopcert:write:cert")
  @Transactional
  fun createReplay(
    @RequestBody req: InteropCertReplayRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertReplayDto> = ApiResponse.ok(service.createReplay(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/replays/{id}/status")
  @RequiresPermission("interopcert:write:cert")
  @Transactional
  fun updateReplayStatus(
    @PathVariable id: UUID,
    @RequestBody req: InteropCertReplayStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertReplayDto> = ApiResponse.ok(service.updateReplayStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/reconciliations")
  @RequiresPermission("interopcert:read:cert")
  @Transactional(readOnly = true)
  fun reconciliations(
    @RequestParam(name = "interfaceCode", required = false) interfaceCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InteropCertReconciliationDto>> =
    ApiResponse.ok(service.reconciliations(tenantResolver.pinOrDefault(principal, null), interfaceCode, status))

  @PostMapping("/reconciliations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("interopcert:write:cert")
  @Transactional
  fun createReconciliation(
    @RequestBody req: InteropCertReconciliationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertReconciliationDto> = ApiResponse.ok(service.createReconciliation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/reconciliations/{id}/status")
  @RequiresPermission("interopcert:write:cert")
  @Transactional
  fun updateReconciliationStatus(
    @PathVariable id: UUID,
    @RequestBody req: InteropCertReconciliationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertReconciliationDto> = ApiResponse.ok(service.updateReconciliationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/rate-limits")
  @RequiresPermission("interopcert:read:cert")
  @Transactional(readOnly = true)
  fun rateLimits(
    @RequestParam(name = "interfaceCode", required = false) interfaceCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InteropCertRateLimitDto>> = ApiResponse.ok(service.rateLimits(tenantResolver.pinOrDefault(principal, null), interfaceCode, status))

  @PostMapping("/rate-limits")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("interopcert:write:cert")
  @Transactional
  fun createRateLimit(
    @RequestBody req: InteropCertRateLimitRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertRateLimitDto> = ApiResponse.ok(service.createRateLimit(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/rate-limits/{id}/status")
  @RequiresPermission("interopcert:write:cert")
  @Transactional
  fun updateRateLimitStatus(
    @PathVariable id: UUID,
    @RequestBody req: InteropCertRateLimitStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InteropCertRateLimitDto> = ApiResponse.ok(service.updateRateLimitStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("interopcert:read:cert")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
