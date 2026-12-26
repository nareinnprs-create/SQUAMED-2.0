package com.squamed.core.adapterhub.api

import com.squamed.core.adapterhub.service.AdapterHubService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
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
@RequestMapping("/api/v1/adapter-hub")
class AdapterHubController(
  private val service: AdapterHubService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/adapters")
  @RequiresPermission("adapterhub:read:hub")
  @Transactional(readOnly = true)
  fun adapters(
    @RequestParam(name = "category", required = false) category: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AdapterConfigDto>> = ApiResponse.ok(service.adapters(tenantResolver.pinOrDefault(principal, null), category, status))

  @PostMapping("/adapters")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adapterhub:write:hub")
  @Transactional
  fun createAdapter(
    @RequestBody req: AdapterConfigRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdapterConfigDto> = ApiResponse.ok(service.createAdapter(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/adapters/{id}/status")
  @RequiresPermission("adapterhub:write:hub")
  @Transactional
  fun updateAdapterStatus(
    @PathVariable id: UUID,
    @RequestBody req: AdapterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdapterConfigDto> = ApiResponse.ok(service.updateAdapterStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/runs")
  @RequiresPermission("adapterhub:read:hub")
  @Transactional(readOnly = true)
  fun runs(
    @RequestParam(name = "adapterId", required = false) adapterId: UUID?,
    @RequestParam(name = "direction", required = false) direction: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AdapterRunDto>> = ApiResponse.ok(service.runs(tenantResolver.pinOrDefault(principal, null), adapterId, direction, status))

  @PostMapping("/runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adapterhub:write:hub")
  @Transactional
  fun createRun(
    @RequestBody req: AdapterRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdapterRunDto> = ApiResponse.ok(service.createRun(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/dlq")
  @RequiresPermission("adapterhub:read:hub")
  @Transactional(readOnly = true)
  fun dlq(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "adapterCode", required = false) adapterCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DlqMessageDto>> = ApiResponse.ok(service.dlqMessages(tenantResolver.pinOrDefault(principal, null), status, adapterCode))

  @PostMapping("/dlq")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adapterhub:write:hub")
  @Transactional
  fun createDlq(
    @RequestBody req: DlqMessageRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DlqMessageDto> = ApiResponse.ok(service.createDlqMessage(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/dlq/{id}/status")
  @RequiresPermission("adapterhub:write:hub")
  @Transactional
  fun updateDlqStatus(
    @PathVariable id: UUID,
    @RequestBody req: DlqStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DlqMessageDto> = ApiResponse.ok(service.updateDlqStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/replays")
  @RequiresPermission("adapterhub:read:hub")
  @Transactional(readOnly = true)
  fun replays(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "dlqMessageId", required = false) dlqMessageId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReplayJobDto>> = ApiResponse.ok(service.replays(tenantResolver.pinOrDefault(principal, null), status, dlqMessageId))

  @PostMapping("/replays")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adapterhub:manage:replay")
  @Transactional
  fun createReplay(
    @RequestBody req: ReplayJobRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReplayJobDto> = ApiResponse.ok(service.createReplay(tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  @PatchMapping("/replays/{id}/status")
  @RequiresPermission("adapterhub:manage:replay")
  @Transactional
  fun updateReplayStatus(
    @PathVariable id: UUID,
    @RequestBody req: ReplayStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReplayJobDto> = ApiResponse.ok(service.updateReplayStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/webhooks")
  @RequiresPermission("adapterhub:read:hub")
  @Transactional(readOnly = true)
  fun webhooks(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "eventType", required = false) eventType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WebhookSubscriptionDto>> = ApiResponse.ok(service.webhooks(tenantResolver.pinOrDefault(principal, null), status, eventType))

  @PostMapping("/webhooks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adapterhub:write:hub")
  @Transactional
  fun createWebhook(
    @RequestBody req: WebhookSubscriptionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WebhookSubscriptionDto> = ApiResponse.ok(service.createWebhook(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/webhooks/{id}/status")
  @RequiresPermission("adapterhub:write:hub")
  @Transactional
  fun updateWebhookStatus(
    @PathVariable id: UUID,
    @RequestBody req: AdapterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WebhookSubscriptionDto> = ApiResponse.ok(service.updateWebhookStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/webhook-deliveries")
  @RequiresPermission("adapterhub:read:hub")
  @Transactional(readOnly = true)
  fun webhookDeliveries(
    @RequestParam(name = "subscriptionId", required = false) subscriptionId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WebhookDeliveryDto>> = ApiResponse.ok(service.webhookDeliveries(tenantResolver.pinOrDefault(principal, null), subscriptionId, status))

  @PostMapping("/webhook-deliveries")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adapterhub:write:hub")
  @Transactional
  fun createWebhookDelivery(
    @RequestBody req: WebhookDeliveryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WebhookDeliveryDto> = ApiResponse.ok(service.createWebhookDelivery(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/api-clients")
  @RequiresPermission("adapterhub:read:hub")
  @Transactional(readOnly = true)
  fun apiClients(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ApiClientDto>> = ApiResponse.ok(service.apiClients(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/api-clients")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adapterhub:write:hub")
  @Transactional
  fun createApiClient(
    @RequestBody req: ApiClientRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ApiClientDto> = ApiResponse.ok(service.createApiClient(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/certifications")
  @RequiresPermission("adapterhub:read:hub")
  @Transactional(readOnly = true)
  fun certifications(
    @RequestParam(name = "adapterCode", required = false) adapterCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CertificationDto>> = ApiResponse.ok(service.certifications(tenantResolver.pinOrDefault(principal, null), adapterCode, status))

  @PostMapping("/certifications")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adapterhub:write:hub")
  @Transactional
  fun createCertification(
    @RequestBody req: CertificationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CertificationDto> = ApiResponse.ok(service.createCertification(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/certifications/{id}/status")
  @RequiresPermission("adapterhub:write:hub")
  @Transactional
  fun updateCertificationStatus(
    @PathVariable id: UUID,
    @RequestBody req: CertificationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CertificationDto> = ApiResponse.ok(service.updateCertificationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("adapterhub:read:hub")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
