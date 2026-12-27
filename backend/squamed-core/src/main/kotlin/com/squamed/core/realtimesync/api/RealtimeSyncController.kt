package com.squamed.core.realtimesync.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.realtimesync.service.RealtimeSyncService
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
@RequestMapping("/api/v1/realtime-sync")
class RealtimeSyncController(
  private val service: RealtimeSyncService,
  private val tenantResolver: TenantResolver,
) {
  // --- WS tokens -----------------------------------------------------------
  @GetMapping("/ws-tokens")
  @RequiresPermission("realtimesync:read:sync")
  @Transactional(readOnly = true)
  fun wsTokens(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "userId", required = false) userId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WsTokenDto>> = ApiResponse.ok(service.wsTokens(tenantResolver.pinOrDefault(principal, null), status, userId))

  @PostMapping("/ws-tokens")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimesync:write:sync")
  @Transactional
  fun createWsToken(
    @RequestBody req: WsTokenRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WsTokenDto> = ApiResponse.ok(service.createWsToken(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ws-tokens/{id}/status")
  @RequiresPermission("realtimesync:write:sync")
  @Transactional
  fun updateWsTokenStatus(
    @PathVariable id: UUID,
    @RequestBody req: WsTokenStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WsTokenDto> = ApiResponse.ok(service.updateWsTokenStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Subscriptions -------------------------------------------------------
  @GetMapping("/subscriptions")
  @RequiresPermission("realtimesync:read:sync")
  @Transactional(readOnly = true)
  fun subscriptions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "topic", required = false) topic: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WsSubscriptionDto>> = ApiResponse.ok(service.subscriptions(tenantResolver.pinOrDefault(principal, null), status, topic))

  @PostMapping("/subscriptions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimesync:write:sync")
  @Transactional
  fun createSubscription(
    @RequestBody req: WsSubscriptionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WsSubscriptionDto> = ApiResponse.ok(service.createSubscription(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/subscriptions/{id}/status")
  @RequiresPermission("realtimesync:write:sync")
  @Transactional
  fun updateSubscriptionStatus(
    @PathVariable id: UUID,
    @RequestBody req: WsSubscriptionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WsSubscriptionDto> = ApiResponse.ok(service.updateSubscriptionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Sessions ------------------------------------------------------------
  @GetMapping("/sessions")
  @RequiresPermission("realtimesync:read:sync")
  @Transactional(readOnly = true)
  fun sessions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WsSessionDto>> = ApiResponse.ok(service.sessions(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimesync:write:sync")
  @Transactional
  fun createSession(
    @RequestBody req: WsSessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WsSessionDto> = ApiResponse.ok(service.createSession(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/sessions/{id}/status")
  @RequiresPermission("realtimesync:write:sync")
  @Transactional
  fun updateSessionStatus(
    @PathVariable id: UUID,
    @RequestBody req: WsSessionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WsSessionDto> = ApiResponse.ok(service.updateSessionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Presence ------------------------------------------------------------
  @GetMapping("/presence")
  @RequiresPermission("realtimesync:read:sync")
  @Transactional(readOnly = true)
  fun presence(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "userId", required = false) userId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WsPresenceDto>> = ApiResponse.ok(service.presence(tenantResolver.pinOrDefault(principal, null), status, userId))

  @PostMapping("/presence")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimesync:write:sync")
  @Transactional
  fun createPresence(
    @RequestBody req: WsPresenceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WsPresenceDto> = ApiResponse.ok(service.createPresence(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/presence/{id}/status")
  @RequiresPermission("realtimesync:write:sync")
  @Transactional
  fun updatePresenceStatus(
    @PathVariable id: UUID,
    @RequestBody req: WsPresenceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WsPresenceDto> = ApiResponse.ok(service.updatePresenceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Replays -------------------------------------------------------------
  @GetMapping("/replays")
  @RequiresPermission("realtimesync:read:sync")
  @Transactional(readOnly = true)
  fun replays(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "topic", required = false) topic: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReplayDto>> = ApiResponse.ok(service.replays(tenantResolver.pinOrDefault(principal, null), status, topic))

  @PostMapping("/replays")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimesync:manage:replay")
  @Transactional
  fun createReplay(
    @RequestBody req: CreateReplayRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReplayDto> = ApiResponse.ok(service.createReplay(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/replays/{id}/status")
  @RequiresPermission("realtimesync:manage:replay")
  @Transactional
  fun updateReplayStatus(
    @PathVariable id: UUID,
    @RequestBody req: ReplayStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReplayDto> = ApiResponse.ok(service.updateReplayStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Replay events -------------------------------------------------------
  @GetMapping("/replay-events")
  @RequiresPermission("realtimesync:read:sync")
  @Transactional(readOnly = true)
  fun replayEvents(
    @RequestParam(name = "replayId", required = false) replayId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReplayEventDto>> = ApiResponse.ok(service.replayEvents(tenantResolver.pinOrDefault(principal, null), replayId, status))

  @PostMapping("/replay-events")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimesync:manage:replay")
  @Transactional
  fun createReplayEvent(
    @RequestBody req: ReplayEventRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReplayEventDto> = ApiResponse.ok(service.createReplayEvent(tenantResolver.pinOrDefault(principal, null), req))

  // --- DLQ -----------------------------------------------------------------
  @GetMapping("/dlq")
  @RequiresPermission("realtimesync:read:sync")
  @Transactional(readOnly = true)
  fun dlq(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "topic", required = false) topic: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DlqEntryDto>> = ApiResponse.ok(service.dlq(tenantResolver.pinOrDefault(principal, null), status, topic))

  @PostMapping("/dlq")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimesync:write:sync")
  @Transactional
  fun createDlqEntry(
    @RequestBody req: DlqEntryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DlqEntryDto> = ApiResponse.ok(service.createDlqEntry(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/dlq/{id}/status")
  @RequiresPermission("realtimesync:write:sync")
  @Transactional
  fun updateDlqStatus(
    @PathVariable id: UUID,
    @RequestBody req: DlqStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DlqEntryDto> = ApiResponse.ok(service.updateDlqStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("realtimesync:read:sync")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
