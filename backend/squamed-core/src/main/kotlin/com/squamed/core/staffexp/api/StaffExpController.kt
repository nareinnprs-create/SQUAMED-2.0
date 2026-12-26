package com.squamed.core.staffexp.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.staffexp.service.StaffExpService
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
@RequestMapping("/api/v1/staff-experience")
class StaffExpController(
  private val service: StaffExpService,
  private val tenantResolver: TenantResolver,
) {
  // --- Role cockpits -------------------------------------------------------
  @GetMapping("/role-cockpits")
  @RequiresPermission("staffexp:read:staff")
  @Transactional(readOnly = true)
  fun cockpits(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StaffExpCockpitDto>> = ApiResponse.ok(service.cockpits(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/role-cockpits")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun createCockpit(
    @RequestBody req: StaffExpCockpitRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpCockpitDto> = ApiResponse.ok(service.createCockpit(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/role-cockpits/{id}/status")
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun updateCockpitStatus(
    @PathVariable id: UUID,
    @RequestBody req: StaffExpStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpCockpitDto> = ApiResponse.ok(service.updateCockpitStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Courses -------------------------------------------------------------
  @GetMapping("/courses")
  @RequiresPermission("staffexp:read:staff")
  @Transactional(readOnly = true)
  fun courses(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StaffExpCourseDto>> = ApiResponse.ok(service.courses(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/courses")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun createCourse(
    @RequestBody req: StaffExpCourseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpCourseDto> = ApiResponse.ok(service.createCourse(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/courses/{id}/status")
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun updateCourseStatus(
    @PathVariable id: UUID,
    @RequestBody req: StaffExpStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpCourseDto> = ApiResponse.ok(service.updateCourseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Assignments ---------------------------------------------------------
  @GetMapping("/assignments")
  @RequiresPermission("staffexp:read:staff")
  @Transactional(readOnly = true)
  fun assignments(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StaffExpAssignmentDto>> = ApiResponse.ok(service.assignments(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/assignments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun createAssignment(
    @RequestBody req: StaffExpAssignmentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpAssignmentDto> = ApiResponse.ok(service.createAssignment(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/assignments/{id}/status")
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun updateAssignmentStatus(
    @PathVariable id: UUID,
    @RequestBody req: StaffExpAssignmentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpAssignmentDto> = ApiResponse.ok(service.updateAssignmentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Super users ---------------------------------------------------------
  @GetMapping("/super-users")
  @RequiresPermission("staffexp:read:staff")
  @Transactional(readOnly = true)
  fun superUsers(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StaffExpSuperUserDto>> = ApiResponse.ok(service.superUsers(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/super-users")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("staffexp:manage:support")
  @Transactional
  fun createSuperUser(
    @RequestBody req: StaffExpSuperUserRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpSuperUserDto> = ApiResponse.ok(service.createSuperUser(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/super-users/{id}/status")
  @RequiresPermission("staffexp:manage:support")
  @Transactional
  fun updateSuperUserStatus(
    @PathVariable id: UUID,
    @RequestBody req: StaffExpSuperUserStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpSuperUserDto> = ApiResponse.ok(service.updateSuperUserStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Support tickets -----------------------------------------------------
  @GetMapping("/support-tickets")
  @RequiresPermission("staffexp:read:staff")
  @Transactional(readOnly = true)
  fun supportTickets(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StaffExpTicketDto>> = ApiResponse.ok(service.supportTickets(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/support-tickets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("staffexp:manage:support")
  @Transactional
  fun createSupportTicket(
    @RequestBody req: StaffExpTicketRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpTicketDto> = ApiResponse.ok(service.createSupportTicket(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/support-tickets/{id}/status")
  @RequiresPermission("staffexp:manage:support")
  @Transactional
  fun updateSupportTicketStatus(
    @PathVariable id: UUID,
    @RequestBody req: StaffExpStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpTicketDto> = ApiResponse.ok(service.updateSupportTicketStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Saved views ---------------------------------------------------------
  @GetMapping("/saved-views")
  @RequiresPermission("staffexp:read:staff")
  @Transactional(readOnly = true)
  fun savedViews(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StaffExpSavedViewDto>> = ApiResponse.ok(service.savedViews(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/saved-views")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun createSavedView(
    @RequestBody req: StaffExpSavedViewRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpSavedViewDto> = ApiResponse.ok(service.createSavedView(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/saved-views/{id}/status")
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun updateSavedViewStatus(
    @PathVariable id: UUID,
    @RequestBody req: StaffExpStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpSavedViewDto> = ApiResponse.ok(service.updateSavedViewStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Help articles -------------------------------------------------------
  @GetMapping("/help-articles")
  @RequiresPermission("staffexp:read:staff")
  @Transactional(readOnly = true)
  fun helpArticles(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StaffExpHelpArticleDto>> = ApiResponse.ok(service.helpArticles(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/help-articles")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun createHelpArticle(
    @RequestBody req: StaffExpHelpArticleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpHelpArticleDto> = ApiResponse.ok(service.createHelpArticle(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/help-articles/{id}/status")
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun updateHelpArticleStatus(
    @PathVariable id: UUID,
    @RequestBody req: StaffExpStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpHelpArticleDto> = ApiResponse.ok(service.updateHelpArticleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Guided tours --------------------------------------------------------
  @GetMapping("/guided-tours")
  @RequiresPermission("staffexp:read:staff")
  @Transactional(readOnly = true)
  fun guidedTours(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StaffExpGuidedTourDto>> = ApiResponse.ok(service.guidedTours(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/guided-tours")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun createGuidedTour(
    @RequestBody req: StaffExpGuidedTourRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpGuidedTourDto> = ApiResponse.ok(service.createGuidedTour(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/guided-tours/{id}/status")
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun updateGuidedTourStatus(
    @PathVariable id: UUID,
    @RequestBody req: StaffExpStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpGuidedTourDto> = ApiResponse.ok(service.updateGuidedTourStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Notification preferences --------------------------------------------
  @GetMapping("/notification-prefs")
  @RequiresPermission("staffexp:read:staff")
  @Transactional(readOnly = true)
  fun notificationPrefs(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StaffExpNotificationPrefDto>> = ApiResponse.ok(service.notificationPrefs(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/notification-prefs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun createNotificationPref(
    @RequestBody req: StaffExpNotificationPrefRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpNotificationPrefDto> = ApiResponse.ok(service.createNotificationPref(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/notification-prefs/{id}/status")
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun updateNotificationPrefStatus(
    @PathVariable id: UUID,
    @RequestBody req: StaffExpNotificationPrefStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpNotificationPrefDto> = ApiResponse.ok(service.updateNotificationPrefStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Release notes -------------------------------------------------------
  @GetMapping("/release-notes")
  @RequiresPermission("staffexp:read:staff")
  @Transactional(readOnly = true)
  fun releaseNotes(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StaffExpReleaseNoteDto>> = ApiResponse.ok(service.releaseNotes(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/release-notes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun createReleaseNote(
    @RequestBody req: StaffExpReleaseNoteRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpReleaseNoteDto> = ApiResponse.ok(service.createReleaseNote(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/release-notes/{id}/status")
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun updateReleaseNoteStatus(
    @PathVariable id: UUID,
    @RequestBody req: StaffExpStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpReleaseNoteDto> = ApiResponse.ok(service.updateReleaseNoteStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Shift handovers -----------------------------------------------------
  @GetMapping("/shift-handovers")
  @RequiresPermission("staffexp:read:staff")
  @Transactional(readOnly = true)
  fun shiftHandovers(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StaffExpShiftHandoverDto>> = ApiResponse.ok(service.shiftHandovers(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/shift-handovers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun createShiftHandover(
    @RequestBody req: StaffExpShiftHandoverRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpShiftHandoverDto> = ApiResponse.ok(service.createShiftHandover(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/shift-handovers/{id}/status")
  @RequiresPermission("staffexp:write:staff")
  @Transactional
  fun updateShiftHandoverStatus(
    @PathVariable id: UUID,
    @RequestBody req: StaffExpShiftHandoverStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffExpShiftHandoverDto> = ApiResponse.ok(service.updateShiftHandoverStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("staffexp:read:staff")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
