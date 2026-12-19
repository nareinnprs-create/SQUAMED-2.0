package com.squamed.core.cx.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.cx.service.CallLogDto
import com.squamed.core.cx.service.CampaignCreateDto
import com.squamed.core.cx.service.CxExtendedService
import com.squamed.core.cx.service.IntlCaseWorkflowDto
import com.squamed.core.cx.service.IvrFlowDto
import com.squamed.core.cx.service.OmnichannelMessageDto
import com.squamed.core.cx.service.OmnichannelReplyDto
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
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
@RequestMapping("/api/v1/cx")
class CxExtendedController(
  private val service: CxExtendedService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/ivr-flows")
  @RequiresPermission("cx:read:cx")
  fun ivrFlows(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.ivrFlows(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/ivr-flows")
  @RequiresPermission("cx:write:cx")
  fun createIvrFlow(
    @RequestBody dto: IvrFlowDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.createIvrFlow(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PutMapping("/ivr-flows/{id}")
  @RequiresPermission("cx:write:cx")
  fun updateIvrFlow(
    @PathVariable id: UUID,
    @RequestBody dto: IvrFlowDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.updateIvrFlow(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/messages")
  @RequiresPermission("cx:read:cx")
  fun messages(
    @RequestParam(name = "channel", required = false) channel: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "threadKey", required = false) threadKey: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.messages(tenantResolver.pinOrDefault(principal, null), channel, status, threadKey))

  @PostMapping("/messages")
  @RequiresPermission("cx:write:cx")
  fun recordMessage(
    @RequestBody dto: OmnichannelMessageDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.recordMessage(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/messages/{id}/reply")
  @RequiresPermission("cx:write:cx")
  fun replyMessage(
    @PathVariable id: UUID,
    @RequestBody dto: OmnichannelReplyDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.replyToMessage(tenantResolver.pinOrDefault(principal, null), id, dto, principal.userId))

  @GetMapping("/calls")
  @RequiresPermission("cx:read:cx")
  fun calls(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.calls(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/calls")
  @RequiresPermission("cx:write:cx")
  fun logCall(
    @RequestBody dto: CallLogDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.logCall(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/crm/{patientId}")
  @RequiresPermission("cx:read:cx")
  fun crm(
    @PathVariable patientId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.crmSummary(tenantResolver.pinOrDefault(principal, null), patientId))

  @GetMapping("/campaigns")
  @RequiresPermission("cx:read:cx")
  fun campaigns(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.campaigns(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/campaigns")
  @RequiresPermission("cx:write:cx")
  fun createCampaign(
    @RequestBody dto: CampaignCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.createCampaign(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/campaigns/{id}/launch")
  @RequiresPermission("cx:write:cx")
  fun launchCampaign(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.launchCampaign(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/intl-cases/workflow")
  @RequiresPermission("cx:read:cx")
  fun intlWorkflowCases(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.intlCases(tenantResolver.pinOrDefault(principal, null)))

  @PutMapping("/intl-cases/{id}/workflow")
  @RequiresPermission("cx:write:cx")
  fun updateIntlWorkflow(
    @PathVariable id: UUID,
    @RequestBody dto: IntlCaseWorkflowDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.updateIntlCaseWorkflow(tenantResolver.pinOrDefault(principal, null), id, dto, principal.userId))
}
