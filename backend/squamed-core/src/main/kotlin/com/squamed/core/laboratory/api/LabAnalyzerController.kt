package com.squamed.core.laboratory.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.laboratory.service.LabAnalyzerService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

data class LabHl7InboundRequest(
  val raw: String,
  val hospitalId: UUID? = null,
)

@RestController
@RequestMapping("/api/v1/lab/analyzer")
class LabAnalyzerController(
  private val labAnalyzerService: LabAnalyzerService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/config")
  @RequiresPermission("laboratory:read:lab")
  fun config(): ApiResponse<Map<String, Any?>> = ApiResponse.ok(labAnalyzerService.config())

  @PostMapping("/hl7", "/messages")
  @RequiresPermission("laboratory:write:lab")
  fun receiveHl7(
    @RequestBody dto: LabHl7InboundRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      labAnalyzerService.receiveHl7(
        raw = dto.raw,
        hospitalId = tenantResolver.pin(principal, dto.hospitalId),
        actorId = principal.userId,
      ),
    )
}
