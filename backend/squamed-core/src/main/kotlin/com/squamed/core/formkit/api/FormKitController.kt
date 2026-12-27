package com.squamed.core.formkit.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.formkit.service.FormKitService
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
@RequestMapping("/api/v1/form-kit")
class FormKitController(
  private val service: FormKitService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/drafts")
  @RequiresPermission("formkit:read:form")
  @Transactional(readOnly = true)
  fun drafts(
    @RequestParam(name = "formCode", required = false) formCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "userId", required = false) userId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FormKitDraftDto>> = ApiResponse.ok(service.drafts(tenantResolver.pinOrDefault(principal, null), formCode, status, userId))

  @PostMapping("/drafts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("formkit:write:form")
  @Transactional
  fun createDraft(
    @RequestBody req: FormKitDraftRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FormKitDraftDto> = ApiResponse.ok(service.createDraft(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/drafts/{id}/status")
  @RequiresPermission("formkit:write:form")
  @Transactional
  fun updateDraftStatus(
    @PathVariable id: UUID,
    @RequestBody req: FormKitDraftStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FormKitDraftDto> = ApiResponse.ok(service.updateDraftStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/validation-rules")
  @RequiresPermission("formkit:read:form")
  @Transactional(readOnly = true)
  fun validationRules(
    @RequestParam(name = "formCode", required = false) formCode: String?,
    @RequestParam(name = "fieldKey", required = false) fieldKey: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FormKitValidationRuleDto>> =
    ApiResponse.ok(service.validationRules(tenantResolver.pinOrDefault(principal, null), formCode, fieldKey, status))

  @PostMapping("/validation-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("formkit:write:form")
  @Transactional
  fun createValidationRule(
    @RequestBody req: FormKitValidationRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FormKitValidationRuleDto> = ApiResponse.ok(service.createValidationRule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/validation-rules/{id}/status")
  @RequiresPermission("formkit:write:form")
  @Transactional
  fun updateValidationRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: FormKitValidationRuleStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FormKitValidationRuleDto> = ApiResponse.ok(service.updateValidationRuleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/wizards")
  @RequiresPermission("formkit:read:form")
  @Transactional(readOnly = true)
  fun wizards(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FormKitWizardDefinitionDto>> = ApiResponse.ok(service.wizards(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/wizards")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("formkit:manage:wizard")
  @Transactional
  fun createWizard(
    @RequestBody req: FormKitWizardDefinitionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FormKitWizardDefinitionDto> = ApiResponse.ok(service.createWizard(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/wizards/{id}/status")
  @RequiresPermission("formkit:manage:wizard")
  @Transactional
  fun updateWizardStatus(
    @PathVariable id: UUID,
    @RequestBody req: FormKitWizardDefinitionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FormKitWizardDefinitionDto> = ApiResponse.ok(service.updateWizardStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/wizard-runs")
  @RequiresPermission("formkit:read:form")
  @Transactional(readOnly = true)
  fun wizardRuns(
    @RequestParam(name = "wizardCode", required = false) wizardCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FormKitWizardRunDto>> = ApiResponse.ok(service.wizardRuns(tenantResolver.pinOrDefault(principal, null), wizardCode, status))

  @PostMapping("/wizard-runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("formkit:write:form")
  @Transactional
  fun createWizardRun(
    @RequestBody req: FormKitWizardRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FormKitWizardRunDto> = ApiResponse.ok(service.createWizardRun(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/wizard-runs/{id}/status")
  @RequiresPermission("formkit:write:form")
  @Transactional
  fun updateWizardRunStatus(
    @PathVariable id: UUID,
    @RequestBody req: FormKitWizardRunStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FormKitWizardRunDto> = ApiResponse.ok(service.updateWizardRunStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/pickers")
  @RequiresPermission("formkit:read:form")
  @Transactional(readOnly = true)
  fun pickers(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FormKitPickerRegistryDto>> = ApiResponse.ok(service.pickers(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/pickers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("formkit:write:form")
  @Transactional
  fun createPicker(
    @RequestBody req: FormKitPickerRegistryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FormKitPickerRegistryDto> = ApiResponse.ok(service.createPicker(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pickers/{id}/status")
  @RequiresPermission("formkit:write:form")
  @Transactional
  fun updatePickerStatus(
    @PathVariable id: UUID,
    @RequestBody req: FormKitPickerRegistryStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FormKitPickerRegistryDto> = ApiResponse.ok(service.updatePickerStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/unsaved-guard")
  @RequiresPermission("formkit:read:form")
  @Transactional(readOnly = true)
  fun unsavedGuardLogs(
    @RequestParam(name = "formCode", required = false) formCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FormKitUnsavedGuardDto>> = ApiResponse.ok(service.unsavedGuardLogs(tenantResolver.pinOrDefault(principal, null), formCode))

  @PostMapping("/unsaved-guard")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("formkit:write:form")
  @Transactional
  fun createUnsavedGuardLog(
    @RequestBody req: FormKitUnsavedGuardRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FormKitUnsavedGuardDto> = ApiResponse.ok(service.createUnsavedGuardLog(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("formkit:read:form")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
