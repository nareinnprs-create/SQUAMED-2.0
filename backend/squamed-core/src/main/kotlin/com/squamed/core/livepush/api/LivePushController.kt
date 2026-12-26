package com.squamed.core.livepush.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.livepush.service.LivePushService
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
@RequestMapping("/api/v1/live-push")
class LivePushController(
  private val service: LivePushService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/topics")
  @RequiresPermission("livepush:read:push")
  @Transactional(readOnly = true)
  fun topics(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LivePushTopicDto>> = ApiResponse.ok(service.topics(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/topics")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("livepush:manage:topic")
  @Transactional
  fun createTopic(
    @RequestBody req: LivePushTopicRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LivePushTopicDto> = ApiResponse.ok(service.createTopic(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/topics/{id}/status")
  @RequiresPermission("livepush:manage:topic")
  @Transactional
  fun updateTopicStatus(
    @PathVariable id: UUID,
    @RequestBody req: LivePushTopicStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LivePushTopicDto> = ApiResponse.ok(service.updateTopicStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/subscriptions")
  @RequiresPermission("livepush:read:push")
  @Transactional(readOnly = true)
  fun subscriptions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "topicCode", required = false) topicCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LivePushSubscriptionDto>> = ApiResponse.ok(service.subscriptions(tenantResolver.pinOrDefault(principal, null), status, topicCode))

  @PostMapping("/subscriptions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("livepush:write:push")
  @Transactional
  fun createSubscription(
    @RequestBody req: LivePushSubscriptionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LivePushSubscriptionDto> = ApiResponse.ok(service.createSubscription(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/subscriptions/{id}/status")
  @RequiresPermission("livepush:write:push")
  @Transactional
  fun updateSubscriptionStatus(
    @PathVariable id: UUID,
    @RequestBody req: LivePushSubscriptionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LivePushSubscriptionDto> = ApiResponse.ok(service.updateSubscriptionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/deliveries")
  @RequiresPermission("livepush:read:push")
  @Transactional(readOnly = true)
  fun deliveries(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "topicCode", required = false) topicCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LivePushDeliveryDto>> = ApiResponse.ok(service.deliveries(tenantResolver.pinOrDefault(principal, null), status, topicCode))

  @PostMapping("/deliveries")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("livepush:write:push")
  @Transactional
  fun createDelivery(
    @RequestBody req: LivePushDeliveryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LivePushDeliveryDto> = ApiResponse.ok(service.createDelivery(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/deliveries/{id}/status")
  @RequiresPermission("livepush:write:push")
  @Transactional
  fun updateDeliveryStatus(
    @PathVariable id: UUID,
    @RequestBody req: LivePushDeliveryStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LivePushDeliveryDto> = ApiResponse.ok(service.updateDeliveryStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/cursors")
  @RequiresPermission("livepush:read:push")
  @Transactional(readOnly = true)
  fun cursors(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "topicCode", required = false) topicCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LivePushCursorDto>> = ApiResponse.ok(service.cursors(tenantResolver.pinOrDefault(principal, null), status, topicCode))

  @PostMapping("/cursors")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("livepush:write:push")
  @Transactional
  fun createCursor(
    @RequestBody req: LivePushCursorRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LivePushCursorDto> = ApiResponse.ok(service.createCursor(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cursors/{id}/status")
  @RequiresPermission("livepush:write:push")
  @Transactional
  fun updateCursorStatus(
    @PathVariable id: UUID,
    @RequestBody req: LivePushCursorStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LivePushCursorDto> = ApiResponse.ok(service.updateCursorStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/reconnect-sessions")
  @RequiresPermission("livepush:read:push")
  @Transactional(readOnly = true)
  fun reconnectSessions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LivePushReconnectSessionDto>> = ApiResponse.ok(service.reconnectSessions(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/reconnect-sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("livepush:write:push")
  @Transactional
  fun createReconnectSession(
    @RequestBody req: LivePushReconnectSessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LivePushReconnectSessionDto> = ApiResponse.ok(service.createReconnectSession(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/reconnect-sessions/{id}/status")
  @RequiresPermission("livepush:write:push")
  @Transactional
  fun updateReconnectStatus(
    @PathVariable id: UUID,
    @RequestBody req: LivePushReconnectStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LivePushReconnectSessionDto> = ApiResponse.ok(service.updateReconnectStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/alert-rules")
  @RequiresPermission("livepush:read:push")
  @Transactional(readOnly = true)
  fun alertRules(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "topicCode", required = false) topicCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LivePushAlertRuleDto>> = ApiResponse.ok(service.alertRules(tenantResolver.pinOrDefault(principal, null), status, topicCode))

  @PostMapping("/alert-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("livepush:write:push")
  @Transactional
  fun createAlertRule(
    @RequestBody req: LivePushAlertRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LivePushAlertRuleDto> = ApiResponse.ok(service.createAlertRule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/alert-rules/{id}/status")
  @RequiresPermission("livepush:write:push")
  @Transactional
  fun updateAlertRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: LivePushAlertRuleStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LivePushAlertRuleDto> = ApiResponse.ok(service.updateAlertRuleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("livepush:read:push")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
