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

data class LabAstmInboundRequest(
  val raw: String,
  val hospitalId: UUID? = null,
)

data class LabAnalyzerValidateRequest(
  val raw: String,
  val format: String? = null,
  val hospitalId: UUID? = null,
)

data class LabAnalyzerSendRequest(
  val orderId: UUID,
  val messageType: String = "ORM",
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

  @GetMapping("/status")
  @RequiresPermission("laboratory:read:lab")
  fun status(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(labAnalyzerService.status(tenantResolver.pin(principal, null)))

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

  @PostMapping("/astm")
  @RequiresPermission("laboratory:write:lab")
  fun receiveAstm(
    @RequestBody dto: LabAstmInboundRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      labAnalyzerService.receiveAstm(
        raw = dto.raw,
        hospitalId = tenantResolver.pin(principal, dto.hospitalId),
        actorId = principal.userId,
      ),
    )

  @PostMapping("/validate")
  @RequiresPermission("laboratory:read:lab")
  fun validate(
    @RequestBody dto: LabAnalyzerValidateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      labAnalyzerService.validate(
        raw = dto.raw,
        format = dto.format,
        hospitalId = tenantResolver.pin(principal, dto.hospitalId),
        actorId = principal.userId,
      ),
    )

  @PostMapping("/send")
  @RequiresPermission("laboratory:manage:analyzer")
  fun send(
    @RequestBody dto: LabAnalyzerSendRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      labAnalyzerService.sendOutbound(
        orderId = dto.orderId,
        messageType = dto.messageType,
        hospitalId = tenantResolver.pin(principal, dto.hospitalId),
        actorId = principal.userId,
      ),
    )
}
