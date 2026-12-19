package com.squamed.core.onboarding.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.onboarding.service.OnboardingImportService
import com.squamed.core.onboarding.service.OnboardingService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** G9: legacy import jobs, reconciliation, onboarding wizard, training and cutover checklists. */
@RestController
@RequestMapping("/api/v1/onboarding")
class OnboardingController(
  private val importService: OnboardingImportService,
  private val service: OnboardingService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID = tenantResolver.pinOrDefault(principal, null)

  @GetMapping("/import-templates")
  @RequiresPermission("onboarding:read:onboarding")
  fun templates(): ApiResponse<List<ImportTemplateView>> = ApiResponse.ok(importService.templates())

  @GetMapping("/import-templates/{entityType}")
  @RequiresPermission("onboarding:read:onboarding")
  fun template(
    @PathVariable entityType: String,
  ): ApiResponse<ImportTemplateView> = ApiResponse.ok(importService.template(entityType))

  @PostMapping("/imports")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("onboarding:write:onboarding")
  fun createImport(
    @RequestBody dto: ImportJobRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImportJobDetailView> = ApiResponse.ok(importService.createJob(hospitalId(principal), dto, principal.userId))

  @GetMapping("/imports")
  @RequiresPermission("onboarding:read:onboarding")
  fun imports(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImportJobView>> = ApiResponse.ok(importService.jobs(hospitalId(principal)))

  @GetMapping("/imports/{id}")
  @RequiresPermission("onboarding:read:onboarding")
  fun importDetail(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImportJobDetailView> = ApiResponse.ok(importService.detail(id, hospitalId(principal)))

  @PostMapping("/imports/{id}/import")
  @RequiresPermission("onboarding:write:onboarding")
  fun runImport(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImportJobDetailView> = ApiResponse.ok(importService.importJob(id, hospitalId(principal), principal.userId))

  @GetMapping("/imports/{id}/reconciliation")
  @RequiresPermission("onboarding:read:onboarding")
  fun reconciliation(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReconciliationReport> = ApiResponse.ok(importService.reconciliation(id, hospitalId(principal)))

  @GetMapping("/wizard")
  @RequiresPermission("onboarding:read:onboarding")
  fun wizard(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WizardStateView> = ApiResponse.ok(service.wizard(hospitalId(principal)))

  @PutMapping("/wizard")
  @RequiresPermission("onboarding:write:onboarding")
  fun updateWizard(
    @RequestBody dto: WizardUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WizardStateView> = ApiResponse.ok(service.updateWizard(hospitalId(principal), dto, principal.userId))

  @GetMapping("/readiness")
  @RequiresPermission("onboarding:read:onboarding")
  fun readiness(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReadinessSummary> = ApiResponse.ok(service.readiness(hospitalId(principal)))

  @GetMapping("/training")
  @RequiresPermission("onboarding:read:onboarding")
  fun training(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TrainingItemView>> = ApiResponse.ok(service.training(hospitalId(principal)))

  @PostMapping("/training")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("onboarding:write:onboarding")
  fun addTraining(
    @RequestBody dto: TrainingItemCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TrainingItemView> = ApiResponse.ok(service.addTraining(hospitalId(principal), dto, principal.userId))

  @PatchMapping("/training/{id}")
  @RequiresPermission("onboarding:write:onboarding")
  fun updateTraining(
    @PathVariable id: UUID,
    @RequestBody dto: TrainingItemUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TrainingItemView> = ApiResponse.ok(service.updateTraining(hospitalId(principal), id, dto, principal.userId))

  @GetMapping("/cutover")
  @RequiresPermission("onboarding:read:onboarding")
  fun cutover(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CutoverItemView>> = ApiResponse.ok(service.cutover(hospitalId(principal)))

  @PostMapping("/cutover")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("onboarding:write:onboarding")
  fun addCutover(
    @RequestBody dto: CutoverItemCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CutoverItemView> = ApiResponse.ok(service.addCutover(hospitalId(principal), dto, principal.userId))

  @PatchMapping("/cutover/{id}")
  @RequiresPermission("onboarding:write:onboarding")
  fun updateCutover(
    @PathVariable id: UUID,
    @RequestBody dto: CutoverItemUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CutoverItemView> = ApiResponse.ok(service.updateCutover(hospitalId(principal), id, dto, principal.userId))
}
