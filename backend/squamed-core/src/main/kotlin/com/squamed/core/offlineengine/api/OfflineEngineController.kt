package com.squamed.core.offlineengine.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.offlineengine.service.OfflineEngineService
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
@RequestMapping("/api/v1/offline-engine")
class OfflineEngineController(
  private val service: OfflineEngineService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/packs")
  @RequiresPermission("offlineengine:read:offline")
  @Transactional(readOnly = true)
  fun packs(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "scope", required = false) scope: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OfflineEnginePackDto>> = ApiResponse.ok(service.packs(tenantResolver.pinOrDefault(principal, null), status, scope))

  @PostMapping("/packs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("offlineengine:manage:pack")
  @Transactional
  fun createPack(
    @RequestBody req: OfflineEnginePackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OfflineEnginePackDto> = ApiResponse.ok(service.createPack(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/packs/{id}/status")
  @RequiresPermission("offlineengine:manage:pack")
  @Transactional
  fun updatePackStatus(
    @PathVariable id: UUID,
    @RequestBody req: OfflineEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OfflineEnginePackDto> = ApiResponse.ok(service.updatePackStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/pack-items")
  @RequiresPermission("offlineengine:read:offline")
  @Transactional(readOnly = true)
  fun packItems(
    @RequestParam(name = "packId", required = false) packId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "cachePolicy", required = false) cachePolicy: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OfflineEnginePackItemDto>> = ApiResponse.ok(service.packItems(tenantResolver.pinOrDefault(principal, null), packId, status, cachePolicy))

  @PostMapping("/pack-items")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("offlineengine:manage:pack")
  @Transactional
  fun createPackItem(
    @RequestBody req: OfflineEnginePackItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OfflineEnginePackItemDto> = ApiResponse.ok(service.createPackItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pack-items/{id}/status")
  @RequiresPermission("offlineengine:manage:pack")
  @Transactional
  fun updatePackItemStatus(
    @PathVariable id: UUID,
    @RequestBody req: OfflineEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OfflineEnginePackItemDto> = ApiResponse.ok(service.updatePackItemStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/sync-queue")
  @RequiresPermission("offlineengine:read:offline")
  @Transactional(readOnly = true)
  fun syncQueue(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "deviceId", required = false) deviceId: String?,
    @RequestParam(name = "entityType", required = false) entityType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OfflineEngineSyncQueueDto>> =
    ApiResponse.ok(service.syncQueue(tenantResolver.pinOrDefault(principal, null), status, deviceId, entityType))

  @PostMapping("/sync-queue")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("offlineengine:write:offline")
  @Transactional
  fun createSyncQueueItem(
    @RequestBody req: OfflineEngineSyncQueueRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OfflineEngineSyncQueueDto> = ApiResponse.ok(service.createSyncQueueItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/sync-queue/{id}/status")
  @RequiresPermission("offlineengine:write:offline")
  @Transactional
  fun updateSyncQueueStatus(
    @PathVariable id: UUID,
    @RequestBody req: OfflineEngineSyncQueueStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OfflineEngineSyncQueueDto> = ApiResponse.ok(service.updateSyncQueueStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/conflicts")
  @RequiresPermission("offlineengine:read:offline")
  @Transactional(readOnly = true)
  fun conflicts(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "resolution", required = false) resolution: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OfflineEngineConflictDto>> = ApiResponse.ok(service.conflicts(tenantResolver.pinOrDefault(principal, null), status, resolution))

  @PostMapping("/conflicts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("offlineengine:write:offline")
  @Transactional
  fun createConflict(
    @RequestBody req: OfflineEngineConflictRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OfflineEngineConflictDto> = ApiResponse.ok(service.createConflict(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/conflicts/{id}/status")
  @RequiresPermission("offlineengine:write:offline")
  @Transactional
  fun updateConflictStatus(
    @PathVariable id: UUID,
    @RequestBody req: OfflineEngineConflictStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OfflineEngineConflictDto> =
    ApiResponse.ok(service.updateConflictStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/paper-fallbacks")
  @RequiresPermission("offlineengine:read:offline")
  @Transactional(readOnly = true)
  fun paperFallbacks(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "department", required = false) department: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OfflineEnginePaperFallbackDto>> = ApiResponse.ok(service.paperFallbacks(tenantResolver.pinOrDefault(principal, null), status, department))

  @PostMapping("/paper-fallbacks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("offlineengine:write:offline")
  @Transactional
  fun createPaperFallback(
    @RequestBody req: OfflineEnginePaperFallbackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OfflineEnginePaperFallbackDto> = ApiResponse.ok(service.createPaperFallback(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/paper-fallbacks/{id}/status")
  @RequiresPermission("offlineengine:write:offline")
  @Transactional
  fun updatePaperFallbackStatus(
    @PathVariable id: UUID,
    @RequestBody req: OfflineEnginePaperFallbackStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OfflineEnginePaperFallbackDto> = ApiResponse.ok(service.updatePaperFallbackStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/health-checks")
  @RequiresPermission("offlineengine:read:offline")
  @Transactional(readOnly = true)
  fun healthChecks(
    @RequestParam(name = "result", required = false) result: String?,
    @RequestParam(name = "deviceId", required = false) deviceId: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OfflineEngineHealthCheckDto>> = ApiResponse.ok(service.healthChecks(tenantResolver.pinOrDefault(principal, null), result, deviceId))

  @PostMapping("/health-checks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("offlineengine:write:offline")
  @Transactional
  fun createHealthCheck(
    @RequestBody req: OfflineEngineHealthCheckRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OfflineEngineHealthCheckDto> = ApiResponse.ok(service.createHealthCheck(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("offlineengine:read:offline")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
