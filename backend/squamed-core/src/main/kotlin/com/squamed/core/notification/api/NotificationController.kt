package com.squamed.core.notification.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.notification.service.NotificationDispatchService
import com.squamed.core.notification.service.NotificationPreferenceService
import com.squamed.core.notification.service.NotificationProviderService
import com.squamed.core.notification.service.NotificationReceiptService
import com.squamed.core.notification.service.NotificationService
import com.squamed.core.notification.service.NotificationTemplateService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/notifications")
class NotificationController(
  private val notificationService: NotificationService,
  private val dispatchService: NotificationDispatchService,
  private val providerService: NotificationProviderService,
  private val templateService: NotificationTemplateService,
  private val preferenceService: NotificationPreferenceService,
  private val receiptService: NotificationReceiptService,
  private val tenantResolver: TenantResolver,
  private val patientRecordRepository: com.squamed.core.patient.repository.PatientRecordRepository,
) {
  @GetMapping
  @RequiresPermission("notification:read:notification")
  @Transactional(readOnly = true)
  fun listNotifications(
    @RequestParam(name = "unreadOnly", required = false) unreadOnly: Boolean?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NotificationView>> = ApiResponse.ok(notificationService.listForUser(principal.userId, unreadOnly))

  @GetMapping("/unread-count")
  @RequiresPermission("notification:read:notification")
  @Transactional(readOnly = true)
  fun unreadCount(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Long> = ApiResponse.ok(notificationService.countUnread(principal.userId))

  @PostMapping("/{id}/read")
  @RequiresPermission("notification:read:notification")
  @Transactional
  fun markRead(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NotificationView> = ApiResponse.ok(notificationService.markRead(id, principal.userId))

  @PostMapping("/read-all")
  @RequiresPermission("notification:read:notification")
  @Transactional
  fun markAllRead(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Long> = ApiResponse.ok(notificationService.markAllRead(principal.userId))

  /** Chunk item 12 `/notifications:send`: outbound channels behind the per-channel consent + DND gates. */
  @PostMapping("/send")
  @RequiresPermission("notification:send:notification")
  @Transactional
  fun send(
    @RequestBody dto: NotificationDispatchDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NotificationRequestView> {
    // A platform admin has no tenant claim: derive the hospital from the patient when not explicit.
    val hospitalId =
      if (principal.hospitalId == null && dto.hospitalId == null && dto.patientId != null) {
        patientRecordRepository.findById(dto.patientId).orElse(null)?.hospitalId
          ?: tenantResolver.pinOrDefault(principal, null)
      } else {
        tenantResolver.pinOrDefault(principal, dto.hospitalId)
      }
    return ApiResponse.ok(dispatchService.dispatch(dto.copy(hospitalId = hospitalId), principal.userId))
  }

  /** Dispatch ledger: every outbound attempt with its gate outcome (consent/DND/provider). */
  @GetMapping("/requests")
  @RequiresPermission("notification:send:notification")
  @Transactional(readOnly = true)
  fun listRequests(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NotificationRequestView>> = ApiResponse.ok(dispatchService.listRequests(patientId, tenantResolver.pin(principal, null)))

  @PostMapping("/requests/{id}/retry")
  @RequiresPermission("notification:send:notification")
  @Transactional
  fun retryRequest(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NotificationRequestView> = ApiResponse.ok(dispatchService.retry(tenantResolver.pin(principal, null), id, principal.userId))

  @GetMapping("/providers")
  @RequiresPermission("notification:send:notification")
  @Transactional(readOnly = true)
  fun listProviders(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProviderConfigView>> = ApiResponse.ok(providerService.listProviders(tenantResolver.pinOrDefault(principal, null)))

  @PutMapping("/providers/{channel}")
  @RequiresPermission("notification:manage:provider")
  @Transactional
  fun upsertProvider(
    @PathVariable channel: String,
    @RequestBody dto: ProviderConfigUpsertDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProviderConfigView> =
    ApiResponse.ok(providerService.upsertProvider(tenantResolver.pinOrDefault(principal, null), channel, dto, principal.userId))

  @PostMapping("/providers/{channel}/test")
  @RequiresPermission("notification:send:notification")
  @Transactional
  fun testProvider(
    @PathVariable channel: String,
    @RequestBody dto: ProviderTestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NotificationRequestView> =
    ApiResponse.ok(dispatchService.testProvider(tenantResolver.pinOrDefault(principal, null), channel, dto, principal.userId))

  @GetMapping("/templates")
  @RequiresPermission("notification:send:notification")
  @Transactional(readOnly = true)
  fun listTemplates(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NotificationTemplateView>> = ApiResponse.ok(templateService.list(tenantResolver.pinOrDefault(principal, null)))

  @PutMapping("/templates/{code}")
  @RequiresPermission("notification:manage:template")
  @Transactional
  fun upsertTemplate(
    @PathVariable code: String,
    @RequestBody dto: NotificationTemplateUpsertDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NotificationTemplateView> = ApiResponse.ok(templateService.upsert(tenantResolver.pinOrDefault(principal, null), code, dto, principal.userId))

  @PostMapping("/templates/{code}/preview")
  @RequiresPermission("notification:send:notification")
  fun previewTemplate(
    @PathVariable code: String,
    @RequestBody(required = false) dto: TemplatePreviewDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> {
    val rendered = templateService.preview(tenantResolver.pinOrDefault(principal, null), code, dto?.variables ?: emptyMap())
    return ApiResponse.ok(mapOf("code" to rendered.code, "title" to rendered.title, "body" to rendered.body))
  }

  @DeleteMapping("/templates/{code}")
  @RequiresPermission("notification:manage:template")
  @Transactional
  fun resetTemplate(
    @PathVariable code: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> {
    val removed = templateService.resetOverride(tenantResolver.pinOrDefault(principal, null), code)
    return ApiResponse.ok(mapOf("code" to code, "overrideRemoved" to removed))
  }

  @GetMapping("/preferences")
  @RequiresPermission("notification:read:notification")
  @Transactional(readOnly = true)
  fun listPreferences(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "userId", required = false) userId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(preferenceService.list(tenantResolver.pin(principal, null), patientId, userId))

  @PutMapping("/preferences")
  @RequiresPermission("notification:manage:preference")
  @Transactional
  fun upsertPreference(
    @RequestBody dto: NotificationPreferenceUpsertDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(preferenceService.upsert(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/receipts")
  @RequiresPermission("notification:send:notification")
  @Transactional
  fun recordReceipt(
    @RequestBody dto: DeliveryReceiptDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(receiptService.record(tenantResolver.pin(principal, null), dto))

  @GetMapping("/requests/{id}/receipts")
  @RequiresPermission("notification:send:notification")
  @Transactional(readOnly = true)
  fun listReceipts(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(receiptService.list(id, tenantResolver.pin(principal, null)))
}
