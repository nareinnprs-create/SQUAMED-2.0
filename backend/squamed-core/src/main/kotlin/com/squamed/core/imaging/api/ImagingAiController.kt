package com.squamed.core.imaging.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.imaging.service.DispatchView
import com.squamed.core.imaging.service.ImagingAiService
import com.squamed.core.imaging.service.RouteView
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

data class RouteConfigureRequest(
  val listingId: UUID,
  val modality: String,
  val destinationAe: String,
  val destinationHost: String,
  val destinationPort: Int,
)

data class DispatchRequest(
  val radOrderId: UUID,
)

data class FindingRequest(
  val summary: String,
  val confidence: java.math.BigDecimal? = null,
  val critical: Boolean = false,
)

data class DispatchResultRequest(
  val status: String,
  val detail: String? = null,
)

@RestController
@RequestMapping("/api/v1/imaging/ai")
class ImagingAiController(
  private val imagingAiService: ImagingAiService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/routes")
  @RequiresPermission("imaging:read:ai")
  fun routes(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RouteView>> = ApiResponse.ok(imagingAiService.routes(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/routes")
  @RequiresPermission("imaging:manage:ai")
  fun configureRoute(
    @RequestBody req: RouteConfigureRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RouteView> =
    ApiResponse.ok(
      imagingAiService.configureRoute(
        tenantResolver.pinOrDefault(principal, null),
        req.listingId,
        req.modality,
        req.destinationAe,
        req.destinationHost,
        req.destinationPort,
        principal.userId,
      ),
    )

  @GetMapping("/dispatches")
  @RequiresPermission("imaging:read:ai")
  fun dispatches(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DispatchView>> = ApiResponse.ok(imagingAiService.dispatches(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/dispatches")
  @RequiresPermission("imaging:manage:ai")
  fun dispatch(
    @RequestBody req: DispatchRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DispatchView> = ApiResponse.ok(imagingAiService.dispatch(tenantResolver.pinOrDefault(principal, null), req.radOrderId, principal.userId))

  @PostMapping("/dispatches/{id}/result")
  @RequiresPermission("imaging:manage:ai")
  fun recordResult(
    @PathVariable id: UUID,
    @RequestBody req: DispatchResultRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DispatchView> =
    ApiResponse.ok(
      imagingAiService.recordResult(id, tenantResolver.pinOrDefault(principal, null), req.status, req.detail, principal.userId),
    )

  @GetMapping("/dispatches/{id}/findings")
  @RequiresPermission("imaging:read:ai")
  fun findings(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<com.squamed.core.imaging.service.FindingView>> =
    ApiResponse.ok(imagingAiService.findings(id, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/dispatches/{id}/findings")
  @RequiresPermission("imaging:manage:ai")
  fun recordFinding(
    @PathVariable id: UUID,
    @RequestBody req: FindingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.imaging.service.FindingView> =
    ApiResponse.ok(
      imagingAiService.recordFinding(
        id,
        tenantResolver.pinOrDefault(principal, null),
        req.summary,
        req.confidence,
        req.critical,
        principal.userId,
      ),
    )
}

data class CodeMapRequest(
  val vendorCode: String,
  val vitalField: String,
)

@RestController
@RequestMapping("/api/v1/imaging/device-code-maps")
class DeviceCodeMapController(
  private val codeMapService: com.squamed.core.imaging.service.DeviceCodeMapService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping
  @RequiresPermission("imaging:read:ai")
  fun maps(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<com.squamed.core.imaging.service.CodeMapView>> = ApiResponse.ok(codeMapService.maps(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping
  @RequiresPermission("imaging:manage:ai")
  fun upsert(
    @RequestBody req: CodeMapRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.imaging.service.CodeMapView> =
    ApiResponse.ok(codeMapService.upsert(tenantResolver.pinOrDefault(principal, null), req.vendorCode, req.vitalField, principal.userId))
}
