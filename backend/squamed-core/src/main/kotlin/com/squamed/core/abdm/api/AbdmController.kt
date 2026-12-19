package com.squamed.core.abdm.api

import com.squamed.core.abdm.service.AbdmAbhaService
import com.squamed.core.abdm.service.AbdmCareContextService
import com.squamed.core.abdm.service.AbdmExchangeService
import com.squamed.core.abdm.service.AbdmGatewayService
import com.squamed.core.abdm.service.AbdmOnboardingDto
import com.squamed.core.abdm.service.AbdmOnboardingService
import com.squamed.core.abdm.service.AbdmService
import com.squamed.core.abdm.service.CareContextLinkDto
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** H3.3: ABHA verify/link, the HIP-side consent lifecycle and the care-context bundle it unlocks. */
@RestController
@RequestMapping("/api/v1/abdm")
class AbdmController(
  private val service: AbdmService,
  private val gateway: AbdmGatewayService,
  private val abhaService: AbdmAbhaService,
  private val onboardingService: AbdmOnboardingService,
  private val careContextService: AbdmCareContextService,
  private val exchangeService: AbdmExchangeService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID =
    tenantResolver.pinOrDefault(principal, null) ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")

  @GetMapping("/status")
  @RequiresPermission("abdm:read:abdm")
  fun status(): ApiResponse<Map<String, Any?>> = ApiResponse.ok(abhaService.status())

  @PostMapping("/abha/verify")
  @RequiresPermission("abdm:write:abdm")
  fun verifyAbha(
    @RequestBody dto: AbhaVerifyDto,
  ): ApiResponse<AbhaVerifyView> = ApiResponse.ok(abhaService.verify(dto))

  @PostMapping("/abha/link")
  @RequiresPermission("abdm:write:abdm")
  fun linkAbha(
    @RequestBody dto: AbhaLinkDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbhaLinkView> = ApiResponse.ok(abhaService.link(hospitalId(principal), dto, principal.userId))

  @GetMapping("/abha/links")
  @RequiresPermission("abdm:read:abdm")
  fun abhaLinks(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AbhaLinkView>> = ApiResponse.ok(abhaService.links(tenantResolver.pinOrDefault(principal, null), patientId))

  @PostMapping("/abha/links/{id}/unlink")
  @RequiresPermission("abdm:write:abdm")
  fun unlinkAbha(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbhaLinkView> = ApiResponse.ok(abhaService.unlink(hospitalId(principal), id, principal.userId))

  @PostMapping("/consents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("abdm:write:abdm")
  fun request(
    @RequestBody dto: ConsentRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentArtefactView> = ApiResponse.ok(service.request(hospitalId(principal), dto, principal.userId))

  @GetMapping("/consents")
  @RequiresPermission("abdm:read:abdm")
  fun list(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentArtefactView>> = ApiResponse.ok(service.list(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/consents/{id}/grant")
  @RequiresPermission("abdm:write:abdm")
  fun grant(
    @PathVariable id: UUID,
    @RequestBody dto: ConsentDecisionDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentArtefactView> = ApiResponse.ok(service.decide(hospitalId(principal), id, true, dto, principal.userId))

  @PostMapping("/consents/{id}/deny")
  @RequiresPermission("abdm:write:abdm")
  fun deny(
    @PathVariable id: UUID,
    @RequestBody dto: ConsentDecisionDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentArtefactView> = ApiResponse.ok(service.decide(hospitalId(principal), id, false, dto, principal.userId))

  @PostMapping("/consents/{id}/revoke")
  @RequiresPermission("abdm:write:abdm")
  fun revoke(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentArtefactView> = ApiResponse.ok(service.revoke(hospitalId(principal), id, principal.userId))

  // H3.3: the gateway's consent callback (what ABDM calls when the patient decides).
  @PostMapping("/hip/consent-callback")
  @RequiresPermission("abdm:write:abdm")
  fun consentCallback(
    @RequestBody dto: com.squamed.core.abdm.service.ConsentCallbackDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(gateway.callback(hospitalId(principal), dto, principal.userId))

  // H3.3: push the consented bundle to the HIU that asked.
  @PostMapping("/consents/{id}/push")
  @RequiresPermission("abdm:write:abdm")
  fun push(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.abdm.service.ConsentPushView> = ApiResponse.ok(gateway.push(hospitalId(principal), id, principal.userId))

  @GetMapping("/pushes")
  @RequiresPermission("abdm:read:abdm")
  fun pushes(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<com.squamed.core.abdm.service.ConsentPushView>> = ApiResponse.ok(gateway.pushes(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/care-context/{id}")
  @RequiresPermission("abdm:read:abdm")
  fun careContext(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.careContext(hospitalId(principal), id))

  // --- Production onboarding (HFR / HIP) -------------------------------------
  @GetMapping("/onboarding")
  @RequiresPermission("abdm:read:abdm")
  fun onboarding(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(onboardingService.list(hospitalId(principal)))

  @GetMapping("/onboarding/status")
  @RequiresPermission("abdm:read:abdm")
  fun onboardingStatus(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(onboardingService.status(hospitalId(principal)))

  @PostMapping("/onboarding")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("abdm:manage:onboarding")
  fun createOnboarding(
    @RequestBody dto: AbdmOnboardingDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(onboardingService.create(hospitalId(principal), dto, principal.userId))

  @PostMapping("/onboarding/{id}/submit")
  @RequiresPermission("abdm:manage:onboarding")
  fun submitOnboarding(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(onboardingService.submit(id, hospitalId(principal), principal.userId))

  // --- Care-context linking --------------------------------------------------
  @GetMapping("/care-context-links")
  @RequiresPermission("abdm:read:abdm")
  fun careContextLinks(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(careContextService.list(hospitalId(principal), patientId))

  @PostMapping("/care-context-links")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("abdm:write:abdm")
  fun linkCareContext(
    @RequestBody dto: CareContextLinkDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(careContextService.link(hospitalId(principal), dto, principal.userId))

  @PostMapping("/care-context-links/{id}/unlink")
  @RequiresPermission("abdm:write:abdm")
  fun unlinkCareContext(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(careContextService.unlink(id, hospitalId(principal), principal.userId))

  // --- Consent exchange connector log ---------------------------------------
  @GetMapping("/exchanges")
  @RequiresPermission("abdm:read:abdm")
  fun exchanges(
    @RequestParam(name = "artefactId", required = false) artefactId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(exchangeService.list(hospitalId(principal), artefactId))

  @PostMapping("/exchanges/{id}/retry")
  @RequiresPermission("abdm:write:abdm")
  fun retryExchange(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(exchangeService.retry(id, hospitalId(principal), principal.userId))
}
