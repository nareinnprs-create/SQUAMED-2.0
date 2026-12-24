package com.squamed.core.patientengage.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.patientengage.service.PatientEngageService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/patient-engage")
class PatientEngageController(
  private val service: PatientEngageService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/templates")
  @RequiresPermission("patientengage:read:campaign")
  @Transactional(readOnly = true)
  fun templates(
    @RequestParam(name = "channel", required = false) channel: String?,
    @RequestParam(name = "category", required = false) category: String?,
    @RequestParam(name = "language", required = false) language: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MessageTemplateDto>> =
    ApiResponse.ok(
      service.templates(
        hospitalId = tenantResolver.pinOrDefault(principal, null),
        channel = channel,
        category = category,
        language = language,
      ),
    )

  @PostMapping("/templates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientengage:write:campaign")
  @Transactional
  fun createTemplate(
    @RequestBody req: TemplateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MessageTemplateDto> = ApiResponse.ok(service.createTemplate(tenantResolver.pinOrDefault(principal, null), req))

  @PutMapping("/templates/{id}")
  @RequiresPermission("patientengage:write:campaign")
  @Transactional
  fun updateTemplate(
    @PathVariable id: UUID,
    @RequestBody req: TemplateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MessageTemplateDto> = ApiResponse.ok(service.updateTemplate(id, tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/templates/{id}/active")
  @RequiresPermission("patientengage:write:campaign")
  @Transactional
  fun setTemplateActive(
    @PathVariable id: UUID,
    @RequestBody req: ActiveRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MessageTemplateDto> = ApiResponse.ok(service.setTemplateActive(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/preferences")
  @RequiresPermission("patientengage:read:campaign")
  @Transactional(readOnly = true)
  fun preferences(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientPreferenceDto>> = ApiResponse.ok(service.preferences(tenantResolver.pinOrDefault(principal, null), patientId))

  @PutMapping("/preferences")
  @RequiresPermission("patientengage:write:campaign")
  @Transactional
  fun upsertPreference(
    @RequestBody req: PreferenceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientPreferenceDto> = ApiResponse.ok(service.upsertPreference(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/campaigns")
  @RequiresPermission("patientengage:read:campaign")
  @Transactional(readOnly = true)
  fun campaigns(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EngagementCampaignDto>> = ApiResponse.ok(service.campaigns(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/campaigns")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientengage:write:campaign")
  @Transactional
  fun createCampaign(
    @RequestBody req: CampaignRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EngagementCampaignDto> = ApiResponse.ok(service.createCampaign(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/campaigns/{id}/status")
  @RequiresPermission("patientengage:write:campaign")
  @Transactional
  fun updateCampaignStatus(
    @PathVariable id: UUID,
    @RequestBody req: CampaignStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EngagementCampaignDto> = ApiResponse.ok(service.updateCampaignStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @PostMapping("/campaigns/{id}/run")
  @RequiresPermission("patientengage:send:message")
  @Transactional
  fun runCampaign(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CampaignRunResultDto> = ApiResponse.ok(service.runCampaign(id, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/messages")
  @RequiresPermission("patientengage:read:campaign")
  @Transactional(readOnly = true)
  fun messages(
    @RequestParam(name = "campaignId", required = false) campaignId: UUID?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EngagementMessageDto>> =
    ApiResponse.ok(
      service.messages(
        hospitalId = tenantResolver.pinOrDefault(principal, null),
        campaignId = campaignId,
        patientId = patientId,
        status = status,
      ),
    )

  @PostMapping("/messages/send")
  @RequiresPermission("patientengage:send:message")
  @Transactional
  fun sendMessage(
    @RequestBody req: SendMessageRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EngagementMessageDto> = ApiResponse.ok(service.sendMessage(tenantResolver.pinOrDefault(principal, null), req))

  @PostMapping("/messages/{id}/delivery")
  @RequiresPermission("patientengage:send:message")
  @Transactional
  fun updateDelivery(
    @PathVariable id: UUID,
    @RequestBody req: DeliveryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EngagementMessageDto> = ApiResponse.ok(service.updateDelivery(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/feedback")
  @RequiresPermission("patientengage:read:feedback")
  @Transactional(readOnly = true)
  fun feedback(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FeedbackResponseDto>> = ApiResponse.ok(service.feedback(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/feedback")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientengage:write:campaign")
  @Transactional
  fun createFeedback(
    @RequestBody req: FeedbackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FeedbackResponseDto> = ApiResponse.ok(service.createFeedback(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/feedback/{id}/status")
  @RequiresPermission("patientengage:write:campaign")
  @Transactional
  fun updateFeedbackStatus(
    @PathVariable id: UUID,
    @RequestBody req: FeedbackStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FeedbackResponseDto> = ApiResponse.ok(service.updateFeedbackStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("patientengage:read:campaign")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
