package com.squamed.core.portal.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.notification.api.NotificationPreferenceUpsertDto
import com.squamed.core.portal.service.PortalCaregiverAcceptDto
import com.squamed.core.portal.service.PortalCaregiverInviteDto
import com.squamed.core.portal.service.PortalExtendedService
import com.squamed.core.portal.service.PortalFeedbackDto
import com.squamed.core.portal.service.PortalIntlDeskDto
import com.squamed.core.portal.service.PortalRefillDto
import com.squamed.core.portal.service.PortalReminderCreateDto
import com.squamed.core.portal.service.PortalRescheduleDto
import com.squamed.core.portal.service.PortalTeleconsultRequestDto
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/portal")
class PortalExtendedController(
  private val service: PortalExtendedService,
) {
  @PostMapping("/appointments/{id}/reschedule")
  @RequiresPermission("portal:book:self")
  fun reschedule(
    @PathVariable id: UUID,
    @RequestBody dto: PortalRescheduleDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PortalAppointmentView> = ApiResponse.ok(service.rescheduleAppointment(principal.userId, principal, id, dto.slotId))

  @GetMapping("/payments")
  @RequiresPermission("portal:read:self")
  fun payments(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.payments(principal.userId))

  @PostMapping("/prescriptions/{id}/refill")
  @RequiresPermission("portal:update:self")
  fun requestRefill(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: PortalRefillDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.requestRefill(principal.userId, id, dto ?: PortalRefillDto()))

  @GetMapping("/service-requests")
  @RequiresPermission("portal:read:self")
  fun serviceRequests(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.serviceRequests(principal.userId))

  @GetMapping("/teleconsults")
  @RequiresPermission("portal:read:self")
  fun teleconsults(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.teleconsults(principal.userId))

  @PostMapping("/teleconsults")
  @RequiresPermission("portal:update:self")
  fun requestTeleconsult(
    @RequestBody dto: PortalTeleconsultRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.requestTeleconsult(principal.userId, dto))

  @GetMapping("/reminders")
  @RequiresPermission("portal:read:self")
  fun reminders(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.reminders(principal.userId))

  @PostMapping("/reminders")
  @RequiresPermission("portal:update:self")
  fun createReminder(
    @RequestBody dto: PortalReminderCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.createReminder(principal.userId, dto))

  @PostMapping("/reminders/{id}/dismiss")
  @RequiresPermission("portal:update:self")
  fun dismissReminder(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.dismissReminder(principal.userId, id))

  @GetMapping("/caregivers")
  @RequiresPermission("portal:read:self")
  fun caregivers(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.caregivers(principal.userId))

  @PostMapping("/caregivers")
  @RequiresPermission("portal:update:self")
  fun inviteCaregiver(
    @RequestBody dto: PortalCaregiverInviteDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.inviteCaregiver(principal.userId, dto))

  @PostMapping("/caregivers/{id}/revoke")
  @RequiresPermission("portal:update:self")
  fun revokeCaregiver(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.revokeCaregiver(principal.userId, id))

  @PostMapping("/caregivers/accept")
  @RequiresPermission("portal:update:self")
  fun acceptCaregiverInvite(
    @RequestBody dto: PortalCaregiverAcceptDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.acceptCaregiverInvite(principal.userId, dto.inviteCode))

  @PostMapping("/feedback")
  @RequiresPermission("portal:update:self")
  fun submitFeedback(
    @RequestBody dto: PortalFeedbackDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.submitFeedback(principal.userId, dto))

  @GetMapping("/loyalty")
  @RequiresPermission("portal:read:self")
  fun loyalty(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.loyalty(principal.userId))

  @GetMapping("/international-desk")
  @RequiresPermission("portal:read:self")
  fun intlCases(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.intlCases(principal.userId))

  @PostMapping("/international-desk")
  @RequiresPermission("portal:update:self")
  fun openIntlCase(
    @RequestBody dto: PortalIntlDeskDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.openIntlCase(principal.userId, dto))

  @GetMapping("/notification-preferences")
  @RequiresPermission("portal:read:self")
  fun preferences(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.preferences(principal.userId))

  @PutMapping("/notification-preferences")
  @RequiresPermission("portal:update:self")
  fun updatePreference(
    @RequestBody dto: NotificationPreferenceUpsertDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.updatePreference(principal.userId, dto))

  @GetMapping("/mobile/meta")
  @RequiresPermission("portal:read:self")
  fun mobileMeta(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.mobileMeta(principal.userId))

  @DeleteMapping("/push/subscriptions/{id}")
  @RequiresPermission("portal:read:self")
  fun unsubscribePush(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.unsubscribePush(principal.userId, id))

  @GetMapping("/accessibility")
  @RequiresPermission("portal:read:self")
  fun accessibility(): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.accessibilityAudit())

  @GetMapping("/accessibility/pages")
  @RequiresPermission("portal:read:self")
  fun accessibilityPages(): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.accessibilityPages())

  @GetMapping("/locales")
  @RequiresPermission("portal:read:self")
  fun locales(): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.locales())
}
