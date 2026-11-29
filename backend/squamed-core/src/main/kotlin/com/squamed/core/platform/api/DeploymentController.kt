package com.squamed.core.platform.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.platform.service.DeploymentReport
import com.squamed.core.platform.service.DeploymentService
import com.squamed.core.platform.service.EgressAudit
import com.squamed.core.platform.service.LicenseView
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

data class ModeRequest(
  val mode: String,
)

data class LicenseRequest(
  val tenantName: String,
  val maxHospitals: Int,
  val expiresAt: Instant,
)

data class ModeView(
  val mode: String,
  val modes: List<String>,
)

@RestController
@RequestMapping("/api/v1/platform")
class DeploymentController(
  private val deploymentService: DeploymentService,
) {
  @GetMapping("/deployment")
  @RequiresPermission("platform:read:deployment")
  fun deployment(): ApiResponse<DeploymentReport> = ApiResponse.ok(deploymentService.report())

  @GetMapping("/deployment/mode")
  @RequiresPermission("platform:read:deployment")
  fun mode(): ApiResponse<ModeView> = ApiResponse.ok(ModeView(deploymentService.mode(), DeploymentService.MODES.sorted()))

  @PutMapping("/deployment/mode")
  @RequiresPermission("platform:manage:deployment")
  fun setMode(
    @RequestBody req: ModeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ModeView> = ApiResponse.ok(ModeView(deploymentService.setMode(req.mode, principal.userId), DeploymentService.MODES.sorted()))

  @GetMapping("/deployment/egress-audit")
  @RequiresPermission("platform:read:deployment")
  fun egressAudit(): ApiResponse<EgressAudit> = ApiResponse.ok(deploymentService.egressAudit())

  @GetMapping("/license")
  @RequiresPermission("platform:read:deployment")
  fun license(): ApiResponse<LicenseView> = ApiResponse.ok(deploymentService.license())

  @PostMapping("/license")
  @RequiresPermission("platform:manage:deployment")
  fun recordLicense(
    @RequestBody req: LicenseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LicenseView> = ApiResponse.ok(deploymentService.recordLicense(req.tenantName, req.maxHospitals, req.expiresAt, principal.userId))
}
