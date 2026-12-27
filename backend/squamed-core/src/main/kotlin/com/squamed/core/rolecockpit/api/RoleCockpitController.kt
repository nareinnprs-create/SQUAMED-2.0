package com.squamed.core.rolecockpit.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.rolecockpit.service.RoleCockpitService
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
@RequestMapping("/api/v1/role-cockpits")
class RoleCockpitController(
  private val service: RoleCockpitService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/definitions")
  @RequiresPermission("rolecockpit:read:cockpit")
  @Transactional(readOnly = true)
  fun definitions(
    @RequestParam(name = "roleCode", required = false) roleCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CockpitDefinitionDto>> = ApiResponse.ok(service.definitions(tenantResolver.pinOrDefault(principal, null), roleCode, status))

  @PostMapping("/definitions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rolecockpit:manage:definition")
  @Transactional
  fun createDefinition(
    @RequestBody req: CockpitDefinitionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CockpitDefinitionDto> = ApiResponse.ok(service.createDefinition(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/definitions/{id}/status")
  @RequiresPermission("rolecockpit:manage:definition")
  @Transactional
  fun updateDefinitionStatus(
    @PathVariable id: UUID,
    @RequestBody req: CockpitStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CockpitDefinitionDto> = ApiResponse.ok(service.updateDefinitionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/tasks")
  @RequiresPermission("rolecockpit:read:cockpit")
  @Transactional(readOnly = true)
  fun tasks(
    @RequestParam(name = "cockpitId", required = false) cockpitId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CockpitTaskDto>> = ApiResponse.ok(service.tasks(tenantResolver.pinOrDefault(principal, null), cockpitId, status))

  @PostMapping("/tasks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rolecockpit:write:cockpit")
  @Transactional
  fun createTask(
    @RequestBody req: CockpitTaskRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CockpitTaskDto> = ApiResponse.ok(service.createTask(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/tasks/{id}/status")
  @RequiresPermission("rolecockpit:write:cockpit")
  @Transactional
  fun updateTaskStatus(
    @PathVariable id: UUID,
    @RequestBody req: CockpitStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CockpitTaskDto> = ApiResponse.ok(service.updateTaskStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/queues")
  @RequiresPermission("rolecockpit:read:cockpit")
  @Transactional(readOnly = true)
  fun queues(
    @RequestParam(name = "cockpitId", required = false) cockpitId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CockpitQueueDto>> = ApiResponse.ok(service.queues(tenantResolver.pinOrDefault(principal, null), cockpitId, status))

  @PostMapping("/queues")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rolecockpit:write:cockpit")
  @Transactional
  fun createQueue(
    @RequestBody req: CockpitQueueRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CockpitQueueDto> = ApiResponse.ok(service.createQueue(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/queues/{id}/status")
  @RequiresPermission("rolecockpit:write:cockpit")
  @Transactional
  fun updateQueueStatus(
    @PathVariable id: UUID,
    @RequestBody req: CockpitStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CockpitQueueDto> = ApiResponse.ok(service.updateQueueStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/metrics")
  @RequiresPermission("rolecockpit:read:cockpit")
  @Transactional(readOnly = true)
  fun metrics(
    @RequestParam(name = "cockpitId", required = false) cockpitId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CockpitMetricDto>> = ApiResponse.ok(service.metrics(tenantResolver.pinOrDefault(principal, null), cockpitId, status))

  @PostMapping("/metrics")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rolecockpit:write:cockpit")
  @Transactional
  fun createMetric(
    @RequestBody req: CockpitMetricRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CockpitMetricDto> = ApiResponse.ok(service.createMetric(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/metrics/{id}/status")
  @RequiresPermission("rolecockpit:write:cockpit")
  @Transactional
  fun updateMetricStatus(
    @PathVariable id: UUID,
    @RequestBody req: CockpitStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CockpitMetricDto> = ApiResponse.ok(service.updateMetricStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/preferences")
  @RequiresPermission("rolecockpit:read:cockpit")
  @Transactional(readOnly = true)
  fun preferences(
    @RequestParam(name = "userId", required = false) userId: UUID?,
    @RequestParam(name = "cockpitId", required = false) cockpitId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CockpitPreferenceDto>> = ApiResponse.ok(service.preferences(tenantResolver.pinOrDefault(principal, null), userId, cockpitId, status))

  @PostMapping("/preferences")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rolecockpit:write:cockpit")
  @Transactional
  fun createPreference(
    @RequestBody req: CockpitPreferenceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CockpitPreferenceDto> = ApiResponse.ok(service.createPreference(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/preferences/{id}/status")
  @RequiresPermission("rolecockpit:write:cockpit")
  @Transactional
  fun updatePreferenceStatus(
    @PathVariable id: UUID,
    @RequestBody req: CockpitStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CockpitPreferenceDto> = ApiResponse.ok(service.updatePreferenceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/shortcuts")
  @RequiresPermission("rolecockpit:read:cockpit")
  @Transactional(readOnly = true)
  fun shortcuts(
    @RequestParam(name = "roleCode", required = false) roleCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RoleShortcutDto>> = ApiResponse.ok(service.shortcuts(tenantResolver.pinOrDefault(principal, null), roleCode, status))

  @PostMapping("/shortcuts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rolecockpit:write:cockpit")
  @Transactional
  fun createShortcut(
    @RequestBody req: RoleShortcutRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RoleShortcutDto> = ApiResponse.ok(service.createShortcut(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/shortcuts/{id}/status")
  @RequiresPermission("rolecockpit:write:cockpit")
  @Transactional
  fun updateShortcutStatus(
    @PathVariable id: UUID,
    @RequestBody req: CockpitStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RoleShortcutDto> = ApiResponse.ok(service.updateShortcutStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("rolecockpit:read:cockpit")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
