package com.squamed.core.setupwizard.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.setupwizard.service.SetupWizardService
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
@RequestMapping("/api/v1/setup-wizard")
class SetupWizardController(
  private val service: SetupWizardService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/projects")
  @RequiresPermission("setupwizard:read:setup")
  @Transactional(readOnly = true)
  fun projects(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SetupWizardProjectDto>> = ApiResponse.ok(service.projects(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/projects")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("setupwizard:write:setup")
  @Transactional
  fun createProject(
    @RequestBody req: SetupWizardProjectRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SetupWizardProjectDto> = ApiResponse.ok(service.createProject(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/projects/{id}/status")
  @RequiresPermission("setupwizard:write:setup")
  @Transactional
  fun updateProjectStatus(
    @PathVariable id: UUID,
    @RequestBody req: SetupWizardProjectStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SetupWizardProjectDto> = ApiResponse.ok(service.updateProjectStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/steps")
  @RequiresPermission("setupwizard:read:setup")
  @Transactional(readOnly = true)
  fun steps(
    @RequestParam(name = "projectId", required = false) projectId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SetupWizardStepDto>> = ApiResponse.ok(service.steps(tenantResolver.pinOrDefault(principal, null), projectId, status))

  @PostMapping("/steps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("setupwizard:write:setup")
  @Transactional
  fun createStep(
    @RequestBody req: SetupWizardStepRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SetupWizardStepDto> = ApiResponse.ok(service.createStep(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/steps/{id}/status")
  @RequiresPermission("setupwizard:write:setup")
  @Transactional
  fun updateStepStatus(
    @PathVariable id: UUID,
    @RequestBody req: SetupWizardStepStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SetupWizardStepDto> = ApiResponse.ok(service.updateStepStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/checklist")
  @RequiresPermission("setupwizard:read:setup")
  @Transactional(readOnly = true)
  fun checklist(
    @RequestParam(name = "projectId", required = false) projectId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SetupWizardChecklistItemDto>> = ApiResponse.ok(service.checklist(tenantResolver.pinOrDefault(principal, null), projectId, status))

  @PostMapping("/checklist")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("setupwizard:write:setup")
  @Transactional
  fun createChecklistItem(
    @RequestBody req: SetupWizardChecklistItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SetupWizardChecklistItemDto> = ApiResponse.ok(service.createChecklistItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/checklist/{id}/status")
  @RequiresPermission("setupwizard:write:setup")
  @Transactional
  fun updateChecklistStatus(
    @PathVariable id: UUID,
    @RequestBody req: SetupWizardChecklistStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SetupWizardChecklistItemDto> = ApiResponse.ok(service.updateChecklistStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/role-tasks")
  @RequiresPermission("setupwizard:read:setup")
  @Transactional(readOnly = true)
  fun roleTasks(
    @RequestParam(name = "projectId", required = false) projectId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SetupWizardRoleTaskDto>> = ApiResponse.ok(service.roleTasks(tenantResolver.pinOrDefault(principal, null), projectId, status))

  @PostMapping("/role-tasks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("setupwizard:write:setup")
  @Transactional
  fun createRoleTask(
    @RequestBody req: SetupWizardRoleTaskRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SetupWizardRoleTaskDto> = ApiResponse.ok(service.createRoleTask(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/role-tasks/{id}/status")
  @RequiresPermission("setupwizard:write:setup")
  @Transactional
  fun updateRoleTaskStatus(
    @PathVariable id: UUID,
    @RequestBody req: SetupWizardRoleTaskStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SetupWizardRoleTaskDto> = ApiResponse.ok(service.updateRoleTaskStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/print-tasks")
  @RequiresPermission("setupwizard:read:setup")
  @Transactional(readOnly = true)
  fun printTasks(
    @RequestParam(name = "projectId", required = false) projectId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SetupWizardPrintTaskDto>> = ApiResponse.ok(service.printTasks(tenantResolver.pinOrDefault(principal, null), projectId, status))

  @PostMapping("/print-tasks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("setupwizard:write:setup")
  @Transactional
  fun createPrintTask(
    @RequestBody req: SetupWizardPrintTaskRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SetupWizardPrintTaskDto> = ApiResponse.ok(service.createPrintTask(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/print-tasks/{id}/status")
  @RequiresPermission("setupwizard:write:setup")
  @Transactional
  fun updatePrintTaskStatus(
    @PathVariable id: UUID,
    @RequestBody req: SetupWizardPrintTaskStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SetupWizardPrintTaskDto> =
    ApiResponse.ok(service.updatePrintTaskStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/readiness")
  @RequiresPermission("setupwizard:read:setup")
  @Transactional(readOnly = true)
  fun readiness(
    @RequestParam(name = "projectId", required = false) projectId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SetupWizardReadinessDto>> = ApiResponse.ok(service.readiness(tenantResolver.pinOrDefault(principal, null), projectId, status))

  @PostMapping("/readiness")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("setupwizard:manage:golive")
  @Transactional
  fun createReadiness(
    @RequestBody req: SetupWizardReadinessRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SetupWizardReadinessDto> = ApiResponse.ok(service.createReadiness(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/readiness/{id}/status")
  @RequiresPermission("setupwizard:manage:golive")
  @Transactional
  fun updateReadinessStatus(
    @PathVariable id: UUID,
    @RequestBody req: SetupWizardReadinessStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SetupWizardReadinessDto> = ApiResponse.ok(service.updateReadinessStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("setupwizard:read:setup")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
