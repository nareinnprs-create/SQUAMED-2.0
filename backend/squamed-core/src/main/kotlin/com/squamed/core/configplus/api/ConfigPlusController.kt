package com.squamed.core.configplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.configplus.service.ConfigPlusService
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
@RequestMapping("/api/v1/config-plus")
class ConfigPlusController(
  private val service: ConfigPlusService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID = tenantResolver.pinOrDefault(principal, null)

  // --- Forms ---------------------------------------------------------------
  @GetMapping("/forms")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun forms(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusFormDto>> = ApiResponse.ok(service.forms(hospitalId(principal), status))

  @PostMapping("/forms")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createForm(
    @RequestBody req: ConfigPlusFormRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusFormDto> = ApiResponse.ok(service.createForm(hospitalId(principal), req))

  @PatchMapping("/forms/{id}/status")
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun updateFormStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusFormDto> = ApiResponse.ok(service.updateFormStatus(id, hospitalId(principal), req))

  // --- Rules ---------------------------------------------------------------
  @GetMapping("/rules")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun rules(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusRuleDto>> = ApiResponse.ok(service.rules(hospitalId(principal), status))

  @PostMapping("/rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createRule(
    @RequestBody req: ConfigPlusRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusRuleDto> = ApiResponse.ok(service.createRule(hospitalId(principal), req))

  @PatchMapping("/rules/{id}/status")
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun updateRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusRuleDto> = ApiResponse.ok(service.updateRuleStatus(id, hospitalId(principal), req))

  // --- Print templates -----------------------------------------------------
  @GetMapping("/print-templates")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun printTemplates(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusPrintTemplateDto>> = ApiResponse.ok(service.printTemplates(hospitalId(principal), status))

  @PostMapping("/print-templates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createPrintTemplate(
    @RequestBody req: ConfigPlusPrintTemplateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusPrintTemplateDto> = ApiResponse.ok(service.createPrintTemplate(hospitalId(principal), req))

  @PatchMapping("/print-templates/{id}/status")
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun updatePrintTemplateStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusPrintTemplateDto> = ApiResponse.ok(service.updatePrintTemplateStatus(id, hospitalId(principal), req))

  // --- Workflows -----------------------------------------------------------
  @GetMapping("/workflows")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun workflows(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusWorkflowDto>> = ApiResponse.ok(service.workflows(hospitalId(principal), status))

  @PostMapping("/workflows")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createWorkflow(
    @RequestBody req: ConfigPlusWorkflowRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusWorkflowDto> = ApiResponse.ok(service.createWorkflow(hospitalId(principal), req))

  @PatchMapping("/workflows/{id}/status")
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun updateWorkflowStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusWorkflowDto> = ApiResponse.ok(service.updateWorkflowStatus(id, hospitalId(principal), req))

  // --- Config versions -----------------------------------------------------
  @GetMapping("/config-versions")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun configVersions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusConfigVersionDto>> = ApiResponse.ok(service.configVersions(hospitalId(principal), status))

  @PostMapping("/config-versions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createConfigVersion(
    @RequestBody req: ConfigPlusConfigVersionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusConfigVersionDto> = ApiResponse.ok(service.createConfigVersion(hospitalId(principal), req))

  @PatchMapping("/config-versions/{id}/status")
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun updateConfigVersionStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusConfigVersionDto> = ApiResponse.ok(service.updateConfigVersionStatus(id, hospitalId(principal), req, principal.userId))

  // --- SOP mappings --------------------------------------------------------
  @GetMapping("/sop-mappings")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun sopMappings(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusSopMappingDto>> = ApiResponse.ok(service.sopMappings(hospitalId(principal), status))

  @PostMapping("/sop-mappings")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createSopMapping(
    @RequestBody req: ConfigPlusSopMappingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusSopMappingDto> = ApiResponse.ok(service.createSopMapping(hospitalId(principal), req))

  @PatchMapping("/sop-mappings/{id}/status")
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun updateSopMappingStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusSopMappingDto> = ApiResponse.ok(service.updateSopMappingStatus(id, hospitalId(principal), req, principal.userId))

  // --- Training courses ----------------------------------------------------
  @GetMapping("/training-courses")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun trainingCourses(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusTrainingCourseDto>> = ApiResponse.ok(service.trainingCourses(hospitalId(principal), status))

  @PostMapping("/training-courses")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createTrainingCourse(
    @RequestBody req: ConfigPlusTrainingCourseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusTrainingCourseDto> = ApiResponse.ok(service.createTrainingCourse(hospitalId(principal), req))

  @PatchMapping("/training-courses/{id}/status")
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun updateTrainingCourseStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusTrainingCourseDto> = ApiResponse.ok(service.updateTrainingCourseStatus(id, hospitalId(principal), req))

  // --- Training assignments ------------------------------------------------
  @GetMapping("/training-assignments")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun trainingAssignments(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusTrainingAssignmentDto>> = ApiResponse.ok(service.trainingAssignments(hospitalId(principal), status))

  @PostMapping("/training-assignments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createTrainingAssignment(
    @RequestBody req: ConfigPlusTrainingAssignmentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusTrainingAssignmentDto> = ApiResponse.ok(service.createTrainingAssignment(hospitalId(principal), req))

  @PatchMapping("/training-assignments/{id}/status")
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun updateTrainingAssignmentStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusTrainingAssignmentDto> = ApiResponse.ok(service.updateTrainingAssignmentStatus(id, hospitalId(principal), req))

  // --- Super users ---------------------------------------------------------
  @GetMapping("/super-users")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun superUsers(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusSuperUserDto>> = ApiResponse.ok(service.superUsers(hospitalId(principal), status))

  @PostMapping("/super-users")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createSuperUser(
    @RequestBody req: ConfigPlusSuperUserRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusSuperUserDto> = ApiResponse.ok(service.createSuperUser(hospitalId(principal), req))

  @PatchMapping("/super-users/{id}/status")
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun updateSuperUserStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusSuperUserDto> = ApiResponse.ok(service.updateSuperUserStatus(id, hospitalId(principal), req, principal.userId))

  // --- Cutover plans -------------------------------------------------------
  @GetMapping("/cutover-plans")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun cutoverPlans(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusCutoverPlanDto>> = ApiResponse.ok(service.cutoverPlans(hospitalId(principal), status))

  @PostMapping("/cutover-plans")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:manage:golive")
  @Transactional
  fun createCutoverPlan(
    @RequestBody req: ConfigPlusCutoverPlanRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusCutoverPlanDto> = ApiResponse.ok(service.createCutoverPlan(hospitalId(principal), req))

  @PatchMapping("/cutover-plans/{id}/status")
  @RequiresPermission("configplus:manage:golive")
  @Transactional
  fun updateCutoverPlanStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusCutoverPlanDto> = ApiResponse.ok(service.updateCutoverPlanStatus(id, hospitalId(principal), req, principal.userId))

  // --- Cutover tasks -------------------------------------------------------
  @GetMapping("/cutover-tasks")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun cutoverTasks(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusCutoverTaskDto>> = ApiResponse.ok(service.cutoverTasks(hospitalId(principal), status))

  @PostMapping("/cutover-tasks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:manage:golive")
  @Transactional
  fun createCutoverTask(
    @RequestBody req: ConfigPlusCutoverTaskRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusCutoverTaskDto> = ApiResponse.ok(service.createCutoverTask(hospitalId(principal), req))

  @PatchMapping("/cutover-tasks/{id}/status")
  @RequiresPermission("configplus:manage:golive")
  @Transactional
  fun updateCutoverTaskStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusCutoverTaskDto> = ApiResponse.ok(service.updateCutoverTaskStatus(id, hospitalId(principal), req))

  // --- Hypercare -----------------------------------------------------------
  @GetMapping("/hypercare")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun hypercare(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusHypercareDto>> = ApiResponse.ok(service.hypercare(hospitalId(principal), status))

  @PostMapping("/hypercare")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:manage:golive")
  @Transactional
  fun createHypercare(
    @RequestBody req: ConfigPlusHypercareRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusHypercareDto> = ApiResponse.ok(service.createHypercare(hospitalId(principal), req))

  @PatchMapping("/hypercare/{id}/status")
  @RequiresPermission("configplus:manage:golive")
  @Transactional
  fun updateHypercareStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusHypercareDto> = ApiResponse.ok(service.updateHypercareStatus(id, hospitalId(principal), req))

  // --- Release notes -------------------------------------------------------
  @GetMapping("/release-notes")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun releaseNotes(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusReleaseNoteDto>> = ApiResponse.ok(service.releaseNotes(hospitalId(principal), status))

  @PostMapping("/release-notes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createReleaseNote(
    @RequestBody req: ConfigPlusReleaseNoteRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusReleaseNoteDto> = ApiResponse.ok(service.createReleaseNote(hospitalId(principal), req))

  @PatchMapping("/release-notes/{id}/status")
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun updateReleaseNoteStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusReleaseNoteDto> = ApiResponse.ok(service.updateReleaseNoteStatus(id, hospitalId(principal), req))

  // --- Help articles -------------------------------------------------------
  @GetMapping("/help-articles")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun helpArticles(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusHelpArticleDto>> = ApiResponse.ok(service.helpArticles(hospitalId(principal), status))

  @PostMapping("/help-articles")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createHelpArticle(
    @RequestBody req: ConfigPlusHelpArticleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusHelpArticleDto> = ApiResponse.ok(service.createHelpArticle(hospitalId(principal), req))

  @PatchMapping("/help-articles/{id}/status")
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun updateHelpArticleStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusHelpArticleDto> = ApiResponse.ok(service.updateHelpArticleStatus(id, hospitalId(principal), req))

  // --- SLA tickets ---------------------------------------------------------
  @GetMapping("/sla-tickets")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun slaTickets(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusSlaTicketDto>> = ApiResponse.ok(service.slaTickets(hospitalId(principal), status))

  @PostMapping("/sla-tickets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createSlaTicket(
    @RequestBody req: ConfigPlusSlaTicketRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusSlaTicketDto> = ApiResponse.ok(service.createSlaTicket(hospitalId(principal), req))

  @PatchMapping("/sla-tickets/{id}/status")
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun updateSlaTicketStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusSlaTicketDto> = ApiResponse.ok(service.updateSlaTicketStatus(id, hospitalId(principal), req))

  // --- Marketplace extensions ----------------------------------------------
  @GetMapping("/extensions")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun extensions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusExtensionDto>> = ApiResponse.ok(service.extensions(hospitalId(principal), status))

  @PostMapping("/extensions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createExtension(
    @RequestBody req: ConfigPlusExtensionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusExtensionDto> = ApiResponse.ok(service.createExtension(hospitalId(principal), req))

  @PatchMapping("/extensions/{id}/status")
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun updateExtensionStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusExtensionDto> = ApiResponse.ok(service.updateExtensionStatus(id, hospitalId(principal), req))

  // --- ROI metrics ---------------------------------------------------------
  @GetMapping("/roi-metrics")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun roiMetrics(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusRoiMetricDto>> = ApiResponse.ok(service.roiMetrics(hospitalId(principal), status))

  @PostMapping("/roi-metrics")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createRoiMetric(
    @RequestBody req: ConfigPlusRoiMetricRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusRoiMetricDto> = ApiResponse.ok(service.createRoiMetric(hospitalId(principal), req))

  // --- Pilot criteria ------------------------------------------------------
  @GetMapping("/pilot-criteria")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun pilotCriteria(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigPlusPilotCriterionDto>> = ApiResponse.ok(service.pilotCriteria(hospitalId(principal), status))

  @PostMapping("/pilot-criteria")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun createPilotCriterion(
    @RequestBody req: ConfigPlusPilotCriterionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusPilotCriterionDto> = ApiResponse.ok(service.createPilotCriterion(hospitalId(principal), req))

  @PatchMapping("/pilot-criteria/{id}/status")
  @RequiresPermission("configplus:write:studio")
  @Transactional
  fun updatePilotCriterionStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConfigPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigPlusPilotCriterionDto> = ApiResponse.ok(service.updatePilotCriterionStatus(id, hospitalId(principal), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("configplus:read:studio")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(hospitalId(principal)))
}
