package com.squamed.core.patientmobile.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.patientmobile.service.PatientMobileService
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
@RequestMapping("/api/v1/patient-mobile")
class PatientMobileController(
  private val service: PatientMobileService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/sessions")
  @RequiresPermission("patientmobile:read:app")
  @Transactional(readOnly = true)
  fun sessions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientMobileSessionDto>> = ApiResponse.ok(service.sessions(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientmobile:write:app")
  @Transactional
  fun createSession(
    @RequestBody req: PatientMobileSessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobileSessionDto> = ApiResponse.ok(service.createSession(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/sessions/{id}/status")
  @RequiresPermission("patientmobile:write:app")
  @Transactional
  fun updateSessionStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatientMobileStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobileSessionDto> = ApiResponse.ok(service.updateSessionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/push-tokens")
  @RequiresPermission("patientmobile:read:app")
  @Transactional(readOnly = true)
  fun pushTokens(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientMobilePushTokenDto>> = ApiResponse.ok(service.pushTokens(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/push-tokens")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientmobile:manage:push")
  @Transactional
  fun createPushToken(
    @RequestBody req: PatientMobilePushTokenRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobilePushTokenDto> = ApiResponse.ok(service.createPushToken(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/push-tokens/{id}/status")
  @RequiresPermission("patientmobile:manage:push")
  @Transactional
  fun updatePushTokenStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatientMobileStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobilePushTokenDto> = ApiResponse.ok(service.updatePushTokenStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/biometric")
  @RequiresPermission("patientmobile:read:app")
  @Transactional(readOnly = true)
  fun biometricLogins(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientMobileBiometricDto>> = ApiResponse.ok(service.biometricLogins(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/biometric")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientmobile:write:app")
  @Transactional
  fun createBiometric(
    @RequestBody req: PatientMobileBiometricRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobileBiometricDto> = ApiResponse.ok(service.createBiometric(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/biometric/{id}/status")
  @RequiresPermission("patientmobile:write:app")
  @Transactional
  fun updateBiometricStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatientMobileStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobileBiometricDto> = ApiResponse.ok(service.updateBiometricStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/deep-links")
  @RequiresPermission("patientmobile:read:app")
  @Transactional(readOnly = true)
  fun deepLinks(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientMobileDeepLinkDto>> = ApiResponse.ok(service.deepLinks(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/deep-links")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientmobile:write:app")
  @Transactional
  fun createDeepLink(
    @RequestBody req: PatientMobileDeepLinkRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobileDeepLinkDto> = ApiResponse.ok(service.createDeepLink(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/deep-links/{id}/status")
  @RequiresPermission("patientmobile:write:app")
  @Transactional
  fun updateDeepLinkStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatientMobileStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobileDeepLinkDto> = ApiResponse.ok(service.updateDeepLinkStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/consent-capture")
  @RequiresPermission("patientmobile:read:app")
  @Transactional(readOnly = true)
  fun consentCaptures(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientMobileConsentDto>> = ApiResponse.ok(service.consentCaptures(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/consent-capture")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientmobile:write:app")
  @Transactional
  fun createConsentCapture(
    @RequestBody req: PatientMobileConsentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobileConsentDto> = ApiResponse.ok(service.createConsentCapture(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/consent-capture/{id}/status")
  @RequiresPermission("patientmobile:write:app")
  @Transactional
  fun updateConsentStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatientMobileStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobileConsentDto> = ApiResponse.ok(service.updateConsentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/offline-records")
  @RequiresPermission("patientmobile:read:app")
  @Transactional(readOnly = true)
  fun offlineRecords(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientMobileOfflineRecordDto>> = ApiResponse.ok(service.offlineRecords(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/offline-records")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientmobile:write:app")
  @Transactional
  fun createOfflineRecord(
    @RequestBody req: PatientMobileOfflineRecordRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobileOfflineRecordDto> = ApiResponse.ok(service.createOfflineRecord(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/offline-records/{id}/status")
  @RequiresPermission("patientmobile:write:app")
  @Transactional
  fun updateOfflineRecordStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatientMobileStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobileOfflineRecordDto> = ApiResponse.ok(service.updateOfflineRecordStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/notifications")
  @RequiresPermission("patientmobile:read:app")
  @Transactional(readOnly = true)
  fun notifications(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientMobileNotificationDto>> = ApiResponse.ok(service.notifications(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/notifications")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientmobile:write:app")
  @Transactional
  fun createNotification(
    @RequestBody req: PatientMobileNotificationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobileNotificationDto> = ApiResponse.ok(service.createNotification(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/notifications/{id}/status")
  @RequiresPermission("patientmobile:write:app")
  @Transactional
  fun updateNotificationStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatientMobileStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobileNotificationDto> = ApiResponse.ok(service.updateNotificationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/language-prefs")
  @RequiresPermission("patientmobile:read:app")
  @Transactional(readOnly = true)
  fun languagePrefs(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientMobileLanguagePrefDto>> = ApiResponse.ok(service.languagePrefs(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/language-prefs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientmobile:write:app")
  @Transactional
  fun createLanguagePref(
    @RequestBody req: PatientMobileLanguagePrefRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobileLanguagePrefDto> = ApiResponse.ok(service.createLanguagePref(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/language-prefs/{id}/status")
  @RequiresPermission("patientmobile:write:app")
  @Transactional
  fun updateLanguagePrefStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatientMobileStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientMobileLanguagePrefDto> = ApiResponse.ok(service.updateLanguagePrefStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("patientmobile:read:app")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
