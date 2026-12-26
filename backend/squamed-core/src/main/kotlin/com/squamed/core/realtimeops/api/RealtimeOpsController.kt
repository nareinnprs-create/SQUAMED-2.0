package com.squamed.core.realtimeops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.realtimeops.service.RealtimeOpsService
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
@RequestMapping("/api/v1/realtime-ops")
class RealtimeOpsController(
  private val service: RealtimeOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/boards")
  @RequiresPermission("realtimeops:read:board")
  @Transactional(readOnly = true)
  fun boards(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "boardType", required = false) boardType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RealtimeOpsBoardDto>> = ApiResponse.ok(service.boards(tenantResolver.pinOrDefault(principal, null), status, boardType))

  @PostMapping("/boards")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimeops:write:board")
  @Transactional
  fun createBoard(
    @RequestBody req: RealtimeOpsBoardRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsBoardDto> = ApiResponse.ok(service.createBoard(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/boards/{id}/status")
  @RequiresPermission("realtimeops:write:board")
  @Transactional
  fun updateBoardStatus(
    @PathVariable id: UUID,
    @RequestBody req: RealtimeOpsBoardStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsBoardDto> = ApiResponse.ok(service.updateBoardStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/columns")
  @RequiresPermission("realtimeops:read:board")
  @Transactional(readOnly = true)
  fun columns(
    @RequestParam(name = "boardId", required = false) boardId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RealtimeOpsColumnDto>> = ApiResponse.ok(service.columns(tenantResolver.pinOrDefault(principal, null), boardId, status))

  @PostMapping("/columns")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimeops:write:board")
  @Transactional
  fun createColumn(
    @RequestBody req: RealtimeOpsColumnRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsColumnDto> = ApiResponse.ok(service.createColumn(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/columns/{id}/status")
  @RequiresPermission("realtimeops:write:board")
  @Transactional
  fun updateColumnStatus(
    @PathVariable id: UUID,
    @RequestBody req: RealtimeOpsColumnStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsColumnDto> = ApiResponse.ok(service.updateColumnStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/items")
  @RequiresPermission("realtimeops:read:board")
  @Transactional(readOnly = true)
  fun items(
    @RequestParam(name = "boardId", required = false) boardId: UUID?,
    @RequestParam(name = "columnKey", required = false) columnKey: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RealtimeOpsItemDto>> = ApiResponse.ok(service.items(tenantResolver.pinOrDefault(principal, null), boardId, columnKey, status))

  @PostMapping("/items")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimeops:write:board")
  @Transactional
  fun createItem(
    @RequestBody req: RealtimeOpsItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsItemDto> = ApiResponse.ok(service.createItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/items/{id}/status")
  @RequiresPermission("realtimeops:write:board")
  @Transactional
  fun updateItemStatus(
    @PathVariable id: UUID,
    @RequestBody req: RealtimeOpsItemStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsItemDto> = ApiResponse.ok(service.updateItemStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/alerts")
  @RequiresPermission("realtimeops:read:board")
  @Transactional(readOnly = true)
  fun alerts(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "severity", required = false) severity: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RealtimeOpsAlertDto>> = ApiResponse.ok(service.alerts(tenantResolver.pinOrDefault(principal, null), status, severity))

  @PostMapping("/alerts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimeops:manage:alert")
  @Transactional
  fun createAlert(
    @RequestBody req: RealtimeOpsAlertRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsAlertDto> = ApiResponse.ok(service.createAlert(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/alerts/{id}/status")
  @RequiresPermission("realtimeops:manage:alert")
  @Transactional
  fun updateAlertStatus(
    @PathVariable id: UUID,
    @RequestBody req: RealtimeOpsAlertStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsAlertDto> = ApiResponse.ok(service.updateAlertStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/escalations")
  @RequiresPermission("realtimeops:read:board")
  @Transactional(readOnly = true)
  fun escalations(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "alertId", required = false) alertId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RealtimeOpsEscalationDto>> = ApiResponse.ok(service.escalations(tenantResolver.pinOrDefault(principal, null), status, alertId))

  @PostMapping("/escalations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimeops:manage:alert")
  @Transactional
  fun createEscalation(
    @RequestBody req: RealtimeOpsEscalationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsEscalationDto> = ApiResponse.ok(service.createEscalation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/escalations/{id}/status")
  @RequiresPermission("realtimeops:manage:alert")
  @Transactional
  fun updateEscalationStatus(
    @PathVariable id: UUID,
    @RequestBody req: RealtimeOpsEscalationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsEscalationDto> = ApiResponse.ok(service.updateEscalationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/presence")
  @RequiresPermission("realtimeops:read:board")
  @Transactional(readOnly = true)
  fun presence(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "moduleCode", required = false) moduleCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RealtimeOpsPresenceDto>> = ApiResponse.ok(service.presence(tenantResolver.pinOrDefault(principal, null), status, moduleCode))

  @PostMapping("/presence")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimeops:write:board")
  @Transactional
  fun createPresence(
    @RequestBody req: RealtimeOpsPresenceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsPresenceDto> = ApiResponse.ok(service.createPresence(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/presence/{id}/status")
  @RequiresPermission("realtimeops:write:board")
  @Transactional
  fun updatePresenceStatus(
    @PathVariable id: UUID,
    @RequestBody req: RealtimeOpsPresenceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsPresenceDto> = ApiResponse.ok(service.updatePresenceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/subscriptions")
  @RequiresPermission("realtimeops:read:board")
  @Transactional(readOnly = true)
  fun subscriptions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "topic", required = false) topic: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RealtimeOpsSubscriptionDto>> = ApiResponse.ok(service.subscriptions(tenantResolver.pinOrDefault(principal, null), status, topic))

  @PostMapping("/subscriptions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimeops:write:board")
  @Transactional
  fun createSubscription(
    @RequestBody req: RealtimeOpsSubscriptionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsSubscriptionDto> = ApiResponse.ok(service.createSubscription(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/subscriptions/{id}/status")
  @RequiresPermission("realtimeops:write:board")
  @Transactional
  fun updateSubscriptionStatus(
    @PathVariable id: UUID,
    @RequestBody req: RealtimeOpsSubscriptionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsSubscriptionDto> = ApiResponse.ok(service.updateSubscriptionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/events")
  @RequiresPermission("realtimeops:read:board")
  @Transactional(readOnly = true)
  fun events(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "topic", required = false) topic: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RealtimeOpsEventDto>> = ApiResponse.ok(service.events(tenantResolver.pinOrDefault(principal, null), status, topic))

  @PostMapping("/events")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("realtimeops:write:board")
  @Transactional
  fun createEvent(
    @RequestBody req: RealtimeOpsEventRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RealtimeOpsEventDto> = ApiResponse.ok(service.createEvent(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("realtimeops:read:board")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
