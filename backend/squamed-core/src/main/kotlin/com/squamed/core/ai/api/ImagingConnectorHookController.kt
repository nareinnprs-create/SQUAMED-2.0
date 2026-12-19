package com.squamed.core.ai.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.imaging.service.ImagingAiService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal
import java.util.UUID

data class ConnectorFinding(
  val summary: String,
  val confidence: BigDecimal? = null,
  val critical: Boolean = false,
)

data class ImagingConnectorCallback(
  val status: String,
  val detail: String? = null,
  val findings: List<ConnectorFinding> = emptyList(),
)

// E2: real connector hook for third-party imaging AI. The external connector calls back with the
// dispatch outcome and findings; results land on the existing imaging-AI dispatch/finding records.
@RestController
@RequestMapping("/api/v1/ai/imaging-connector")
@com.squamed.core.entitlement.api.RequiresFeature("ai")
class ImagingConnectorHookController(
  private val imagingAiService: ImagingAiService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping("/dispatches/{dispatchId}/callback")
  @RequiresPermission("imaging:manage:ai")
  fun callback(
    @PathVariable dispatchId: UUID,
    @RequestBody req: ImagingConnectorCallback,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> {
    val hospitalId = tenantResolver.pinOrDefault(principal, null)
    val dispatch = imagingAiService.recordResult(dispatchId, hospitalId, req.status, req.detail, principal.userId)
    val findings =
      req.findings.map { finding ->
        imagingAiService.recordFinding(
          dispatchId,
          hospitalId,
          finding.summary,
          finding.confidence,
          finding.critical,
          principal.userId,
        )
      }
    return ApiResponse.ok(
      mapOf(
        "dispatch" to dispatch,
        "findingsRecorded" to findings.size,
        "findings" to findings,
      ),
    )
  }
}
