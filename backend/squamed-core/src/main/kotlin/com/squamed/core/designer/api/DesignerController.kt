package com.squamed.core.designer.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.designer.service.DesignerService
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
@RequestMapping("/api/v1/designer")
class DesignerController(
  private val service: DesignerService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID = tenantResolver.pinOrDefault(principal, null)

  // --- Forms ---------------------------------------------------------------
  @GetMapping("/forms")
  @RequiresPermission("designer:read:studio")
  @Transactional(readOnly = true)
  fun forms(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DesignerFormDto>> = ApiResponse.ok(service.forms(hospitalId(principal), status))

  @PostMapping("/forms")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("designer:write:studio")
  @Transactional
  fun createForm(
    @RequestBody req: DesignerFormRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerFormDto> = ApiResponse.ok(service.createForm(hospitalId(principal), req))

  @PatchMapping("/forms/{id}/status")
  @RequiresPermission("designer:write:studio")
  @Transactional
  fun updateFormStatus(
    @PathVariable id: UUID,
    @RequestBody req: DesignerStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerFormDto> = ApiResponse.ok(service.updateFormStatus(id, hospitalId(principal), req))

  // --- Fields --------------------------------------------------------------
  @GetMapping("/fields")
  @RequiresPermission("designer:read:studio")
  @Transactional(readOnly = true)
  fun fields(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "formId", required = false) formId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DesignerFieldDto>> = ApiResponse.ok(service.fields(hospitalId(principal), status, formId))

  @PostMapping("/fields")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("designer:write:studio")
  @Transactional
  fun createField(
    @RequestBody req: DesignerFieldRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerFieldDto> = ApiResponse.ok(service.createField(hospitalId(principal), req))

  @PatchMapping("/fields/{id}/status")
  @RequiresPermission("designer:write:studio")
  @Transactional
  fun updateFieldStatus(
    @PathVariable id: UUID,
    @RequestBody req: DesignerStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerFieldDto> = ApiResponse.ok(service.updateFieldStatus(id, hospitalId(principal), req))

  // --- Rules ---------------------------------------------------------------
  @GetMapping("/rules")
  @RequiresPermission("designer:read:studio")
  @Transactional(readOnly = true)
  fun rules(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DesignerRuleDto>> = ApiResponse.ok(service.rules(hospitalId(principal), status))

  @PostMapping("/rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("designer:write:studio")
  @Transactional
  fun createRule(
    @RequestBody req: DesignerRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerRuleDto> = ApiResponse.ok(service.createRule(hospitalId(principal), req))

  @PatchMapping("/rules/{id}/status")
  @RequiresPermission("designer:write:studio")
  @Transactional
  fun updateRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: DesignerStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerRuleDto> = ApiResponse.ok(service.updateRuleStatus(id, hospitalId(principal), req))

  // --- Prints --------------------------------------------------------------
  @GetMapping("/prints")
  @RequiresPermission("designer:read:studio")
  @Transactional(readOnly = true)
  fun prints(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DesignerPrintDto>> = ApiResponse.ok(service.prints(hospitalId(principal), status))

  @PostMapping("/prints")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("designer:write:studio")
  @Transactional
  fun createPrint(
    @RequestBody req: DesignerPrintRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerPrintDto> = ApiResponse.ok(service.createPrint(hospitalId(principal), req))

  @PatchMapping("/prints/{id}/status")
  @RequiresPermission("designer:write:studio")
  @Transactional
  fun updatePrintStatus(
    @PathVariable id: UUID,
    @RequestBody req: DesignerStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerPrintDto> = ApiResponse.ok(service.updatePrintStatus(id, hospitalId(principal), req))

  // --- Workflows -----------------------------------------------------------
  @GetMapping("/workflows")
  @RequiresPermission("designer:read:studio")
  @Transactional(readOnly = true)
  fun workflows(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DesignerWorkflowDto>> = ApiResponse.ok(service.workflows(hospitalId(principal), status))

  @PostMapping("/workflows")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("designer:write:studio")
  @Transactional
  fun createWorkflow(
    @RequestBody req: DesignerWorkflowRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerWorkflowDto> = ApiResponse.ok(service.createWorkflow(hospitalId(principal), req))

  @PatchMapping("/workflows/{id}/status")
  @RequiresPermission("designer:write:studio")
  @Transactional
  fun updateWorkflowStatus(
    @PathVariable id: UUID,
    @RequestBody req: DesignerStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerWorkflowDto> = ApiResponse.ok(service.updateWorkflowStatus(id, hospitalId(principal), req))

  // --- Versions ------------------------------------------------------------
  @GetMapping("/versions")
  @RequiresPermission("designer:read:studio")
  @Transactional(readOnly = true)
  fun versions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "artifactType", required = false) artifactType: String?,
    @RequestParam(name = "artifactCode", required = false) artifactCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DesignerVersionDto>> = ApiResponse.ok(service.versions(hospitalId(principal), status, artifactType, artifactCode))

  @PostMapping("/versions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("designer:write:studio")
  @Transactional
  fun createVersion(
    @RequestBody req: DesignerVersionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerVersionDto> = ApiResponse.ok(service.createVersion(hospitalId(principal), req))

  @PatchMapping("/versions/{id}/status")
  @RequiresPermission("designer:publish:artifact")
  @Transactional
  fun updateVersionStatus(
    @PathVariable id: UUID,
    @RequestBody req: DesignerStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerVersionDto> = ApiResponse.ok(service.updateVersionStatus(id, hospitalId(principal), req, principal.userId))

  // --- Previews ------------------------------------------------------------
  @GetMapping("/previews")
  @RequiresPermission("designer:read:studio")
  @Transactional(readOnly = true)
  fun previews(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "artifactType", required = false) artifactType: String?,
    @RequestParam(name = "artifactCode", required = false) artifactCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DesignerPreviewDto>> = ApiResponse.ok(service.previews(hospitalId(principal), status, artifactType, artifactCode))

  @PostMapping("/previews")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("designer:write:studio")
  @Transactional
  fun createPreview(
    @RequestBody req: DesignerPreviewRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerPreviewDto> = ApiResponse.ok(service.createPreview(hospitalId(principal), req))

  // --- Publish history -----------------------------------------------------
  @GetMapping("/publish-history")
  @RequiresPermission("designer:read:studio")
  @Transactional(readOnly = true)
  fun publishHistory(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "artifactType", required = false) artifactType: String?,
    @RequestParam(name = "artifactCode", required = false) artifactCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DesignerPublishHistoryDto>> = ApiResponse.ok(service.publishHistory(hospitalId(principal), status, artifactType, artifactCode))

  @PostMapping("/publish-history")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("designer:publish:artifact")
  @Transactional
  fun createPublishHistory(
    @RequestBody req: DesignerPublishHistoryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerPublishHistoryDto> = ApiResponse.ok(service.createPublishHistory(hospitalId(principal), req, principal.userId))

  // --- Rollbacks -----------------------------------------------------------
  @GetMapping("/rollbacks")
  @RequiresPermission("designer:read:studio")
  @Transactional(readOnly = true)
  fun rollbacks(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "artifactType", required = false) artifactType: String?,
    @RequestParam(name = "artifactCode", required = false) artifactCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DesignerRollbackDto>> = ApiResponse.ok(service.rollbacks(hospitalId(principal), status, artifactType, artifactCode))

  @PostMapping("/rollbacks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("designer:publish:artifact")
  @Transactional
  fun createRollback(
    @RequestBody req: DesignerRollbackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DesignerRollbackDto> = ApiResponse.ok(service.createRollback(hospitalId(principal), req, principal.userId))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("designer:read:studio")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(hospitalId(principal)))
}
