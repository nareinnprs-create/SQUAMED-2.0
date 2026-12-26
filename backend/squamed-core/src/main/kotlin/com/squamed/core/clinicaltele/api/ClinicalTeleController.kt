package com.squamed.core.clinicaltele.api

import com.squamed.core.clinicaltele.service.ClinicalTeleService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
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
@RequestMapping("/api/v1/telehealth")
class ClinicalTeleController(
  private val service: ClinicalTeleService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/video-sessions")
  @RequiresPermission("clinicaltele:read:tele")
  @Transactional(readOnly = true)
  fun videoSessions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VideoSessionDto>> = ApiResponse.ok(service.videoSessions(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/video-sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicaltele:write:tele")
  @Transactional
  fun createVideoSession(
    @RequestBody req: VideoSessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VideoSessionDto> = ApiResponse.ok(service.createVideoSession(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/video-sessions/{id}/status")
  @RequiresPermission("clinicaltele:manage:session")
  @Transactional
  fun updateVideoSessionStatus(
    @PathVariable id: UUID,
    @RequestBody req: StatusUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VideoSessionDto> = ApiResponse.ok(service.updateVideoSessionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/calls")
  @RequiresPermission("clinicaltele:read:tele")
  @Transactional(readOnly = true)
  fun calls(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TelephonyCallDto>> = ApiResponse.ok(service.calls(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/calls")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicaltele:write:tele")
  @Transactional
  fun createCall(
    @RequestBody req: TelephonyCallRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TelephonyCallDto> = ApiResponse.ok(service.createCall(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/calls/{id}/status")
  @RequiresPermission("clinicaltele:write:tele")
  @Transactional
  fun updateCallStatus(
    @PathVariable id: UUID,
    @RequestBody req: StatusUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TelephonyCallDto> = ApiResponse.ok(service.updateCallStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/enrollments")
  @RequiresPermission("clinicaltele:read:tele")
  @Transactional(readOnly = true)
  fun enrollments(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EnrollmentDto>> = ApiResponse.ok(service.enrollments(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/enrollments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicaltele:write:tele")
  @Transactional
  fun createEnrollment(
    @RequestBody req: EnrollmentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EnrollmentDto> = ApiResponse.ok(service.createEnrollment(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/enrollments/{id}/status")
  @RequiresPermission("clinicaltele:write:tele")
  @Transactional
  fun updateEnrollmentStatus(
    @PathVariable id: UUID,
    @RequestBody req: StatusUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EnrollmentDto> = ApiResponse.ok(service.updateEnrollmentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/readings")
  @RequiresPermission("clinicaltele:read:tele")
  @Transactional(readOnly = true)
  fun readings(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReadingDto>> = ApiResponse.ok(service.readings(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/readings")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicaltele:write:tele")
  @Transactional
  fun createReading(
    @RequestBody req: ReadingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReadingDto> = ApiResponse.ok(service.createReading(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/readings/{id}/status")
  @RequiresPermission("clinicaltele:write:tele")
  @Transactional
  fun updateReadingStatus(
    @PathVariable id: UUID,
    @RequestBody req: StatusUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReadingDto> = ApiResponse.ok(service.updateReadingStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/recordings")
  @RequiresPermission("clinicaltele:read:tele")
  @Transactional(readOnly = true)
  fun recordings(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RecordingDto>> = ApiResponse.ok(service.recordings(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/recordings")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicaltele:write:tele")
  @Transactional
  fun createRecording(
    @RequestBody req: RecordingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RecordingDto> = ApiResponse.ok(service.createRecording(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/recordings/{id}/status")
  @RequiresPermission("clinicaltele:write:tele")
  @Transactional
  fun updateRecordingStatus(
    @PathVariable id: UUID,
    @RequestBody req: StatusUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RecordingDto> = ApiResponse.ok(service.updateRecordingStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/callbacks")
  @RequiresPermission("clinicaltele:read:tele")
  @Transactional(readOnly = true)
  fun callbacks(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CallbackDto>> = ApiResponse.ok(service.callbacks(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/callbacks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicaltele:write:tele")
  @Transactional
  fun createCallback(
    @RequestBody req: CallbackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CallbackDto> = ApiResponse.ok(service.createCallback(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/callbacks/{id}/status")
  @RequiresPermission("clinicaltele:write:tele")
  @Transactional
  fun updateCallbackStatus(
    @PathVariable id: UUID,
    @RequestBody req: StatusUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CallbackDto> = ApiResponse.ok(service.updateCallbackStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/consents")
  @RequiresPermission("clinicaltele:read:tele")
  @Transactional(readOnly = true)
  fun consents(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentDto>> = ApiResponse.ok(service.consents(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/consents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicaltele:write:tele")
  @Transactional
  fun createConsent(
    @RequestBody req: ConsentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentDto> = ApiResponse.ok(service.createConsent(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/consents/{id}/status")
  @RequiresPermission("clinicaltele:manage:session")
  @Transactional
  fun updateConsentStatus(
    @PathVariable id: UUID,
    @RequestBody req: StatusUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentDto> = ApiResponse.ok(service.updateConsentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("clinicaltele:read:tele")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
