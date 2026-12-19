package com.squamed.core.integrationhub.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.integrationhub.service.DataRouteRequest
import com.squamed.core.integrationhub.service.DataRouteView
import com.squamed.core.integrationhub.service.IntegrationHealthView
import com.squamed.core.integrationhub.service.IntegrationHubService
import com.squamed.core.integrationhub.service.IntegrationUpsertRequest
import com.squamed.core.integrationhub.service.IntegrationView
import com.squamed.core.integrationhub.service.ProbeResultView
import com.squamed.core.integrationhub.service.ResidencyPolicyRequest
import com.squamed.core.integrationhub.service.ResidencyPolicyView
import com.squamed.core.integrationhub.service.ResidencyService
import com.squamed.core.integrationhub.service.ResidencyStatusView
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/integration-hub")
class IntegrationHubController(
  private val service: IntegrationHubService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/integrations")
  @RequiresPermission("integrationhub:read:integration")
  fun integrations(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IntegrationView>> = ApiResponse.ok(service.list(tenantResolver.pin(principal, null)))

  @GetMapping("/integrations/{code}")
  @RequiresPermission("integrationhub:read:integration")
  fun integration(
    @PathVariable code: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IntegrationView> = ApiResponse.ok(service.get(code, tenantResolver.pin(principal, null)))

  @PostMapping("/integrations")
  @RequiresPermission("integrationhub:manage:integration")
  fun upsert(
    @RequestBody req: IntegrationUpsertRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IntegrationView> = ApiResponse.ok(service.upsert(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PostMapping("/integrations/{code}/probe")
  @RequiresPermission("integrationhub:probe:integration")
  fun probe(
    @PathVariable code: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProbeResultView> = ApiResponse.ok(service.probe(code, tenantResolver.pin(principal, null), principal.userId))

  @PostMapping("/probe-all")
  @RequiresPermission("integrationhub:probe:integration")
  fun probeAll(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProbeResultView>> = ApiResponse.ok(service.probeAll(tenantResolver.pin(principal, null), principal.userId))

  @GetMapping("/health")
  @RequiresPermission("integrationhub:read:integration")
  fun health(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IntegrationHealthView> = ApiResponse.ok(service.health(tenantResolver.pin(principal, null)))

  @GetMapping("/probes")
  @RequiresPermission("integrationhub:read:integration")
  fun probes(
    @RequestParam(name = "code", required = false) code: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.probeHistory(tenantResolver.pin(principal, null), code))

  @GetMapping("/catalog")
  @RequiresPermission("integrationhub:read:integration")
  fun catalog(): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.catalog())

  @GetMapping("/catalog/{code}/payload")
  @RequiresPermission("integrationhub:read:integration")
  fun payload(
    @PathVariable code: String,
  ): ApiResponse<Map<String, Any?>> {
    val spec =
      com.squamed.core.integrationhub.config.IntegrationCatalog
        .find(code)
        ?: throw IllegalArgumentException("INTEGRATION_CODE_UNKNOWN")
    return ApiResponse.ok(
      mapOf(
        "code" to spec.code,
        "transport" to spec.transport,
        "envVars" to spec.envVars,
        "requiredConfig" to spec.requiredConfig,
        "samplePayload" to spec.samplePayload,
        "docs" to spec.docs,
      ),
    )
  }
}

@RestController
@RequestMapping("/api/v1")
class ResidencyController(
  private val service: ResidencyService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping(value = ["/integration-hub/residency/status", "/platform-ops/residency/status"])
  @RequiresPermission("integrationhub:read:residency")
  fun status(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResidencyStatusView> = ApiResponse.ok(service.status(tenantResolver.pin(principal, null)))

  @GetMapping(value = ["/integration-hub/residency/policies", "/platform-ops/residency/policies"])
  @RequiresPermission("integrationhub:read:residency")
  fun policies(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResidencyPolicyView>> = ApiResponse.ok(service.policies(tenantResolver.pin(principal, null)))

  @PostMapping(value = ["/integration-hub/residency/policies", "/platform-ops/residency/policies"])
  @RequiresPermission("integrationhub:manage:residency")
  fun upsertPolicy(
    @RequestBody req: ResidencyPolicyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResidencyPolicyView> = ApiResponse.ok(service.upsertPolicy(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @GetMapping(value = ["/integration-hub/residency/routes", "/platform-ops/residency/routes"])
  @RequiresPermission("integrationhub:read:residency")
  fun routes(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DataRouteView>> = ApiResponse.ok(service.routes(tenantResolver.pin(principal, null)))

  @PostMapping(value = ["/integration-hub/residency/routes", "/platform-ops/residency/routes"])
  @RequiresPermission("integrationhub:manage:residency")
  fun upsertRoute(
    @RequestBody req: DataRouteRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataRouteView> = ApiResponse.ok(service.upsertRoute(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @DeleteMapping(value = ["/integration-hub/residency/routes/{id}", "/platform-ops/residency/routes/{id}"])
  @RequiresPermission("integrationhub:manage:residency")
  fun deleteRoute(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Boolean>> {
    service.deleteRoute(id, principal.hospitalId)
    return ApiResponse.ok(mapOf("deleted" to true))
  }
}
