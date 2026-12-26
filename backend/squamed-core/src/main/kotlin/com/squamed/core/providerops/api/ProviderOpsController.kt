package com.squamed.core.providerops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.providerops.service.ProviderOpsService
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
@RequestMapping("/api/v1/provider-ops")
class ProviderOpsController(
  private val service: ProviderOpsService,
  private val tenantResolver: TenantResolver,
) {
  // --- Accounts ------------------------------------------------------------
  @GetMapping("/accounts")
  @RequiresPermission("providerops:read:provider")
  @Transactional(readOnly = true)
  fun accounts(
    @RequestParam(name = "providerType", required = false) providerType: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProviderAccountDto>> = ApiResponse.ok(service.accounts(tenantResolver.pinOrDefault(principal, null), providerType, status))

  @PostMapping("/accounts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("providerops:write:provider")
  @Transactional
  fun createAccount(
    @RequestBody req: ProviderAccountRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProviderAccountDto> = ApiResponse.ok(service.createAccount(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/accounts/{id}/status")
  @RequiresPermission("providerops:write:provider")
  @Transactional
  fun updateAccountStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProviderAccountStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProviderAccountDto> = ApiResponse.ok(service.updateAccountStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Messages ------------------------------------------------------------
  @GetMapping("/messages")
  @RequiresPermission("providerops:read:provider")
  @Transactional(readOnly = true)
  fun messages(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "channel", required = false) channel: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProviderMessageDto>> = ApiResponse.ok(service.messages(tenantResolver.pinOrDefault(principal, null), status, channel, patientId))

  @PostMapping("/messages")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("providerops:send:message")
  @Transactional
  fun createMessage(
    @RequestBody req: ProviderMessageRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProviderMessageDto> = ApiResponse.ok(service.createMessage(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/messages/{id}/status")
  @RequiresPermission("providerops:send:message")
  @Transactional
  fun updateMessageStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProviderMessageStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProviderMessageDto> = ApiResponse.ok(service.updateMessageStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Attempts ------------------------------------------------------------
  @GetMapping("/attempts")
  @RequiresPermission("providerops:read:provider")
  @Transactional(readOnly = true)
  fun attempts(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "messageId", required = false) messageId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SendAttemptDto>> = ApiResponse.ok(service.attempts(tenantResolver.pinOrDefault(principal, null), status, messageId))

  @PostMapping("/attempts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("providerops:write:provider")
  @Transactional
  fun createAttempt(
    @RequestBody req: SendAttemptRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SendAttemptDto> = ApiResponse.ok(service.createAttempt(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/attempts/{id}/status")
  @RequiresPermission("providerops:write:provider")
  @Transactional
  fun updateAttemptStatus(
    @PathVariable id: UUID,
    @RequestBody req: SendAttemptStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SendAttemptDto> = ApiResponse.ok(service.updateAttemptStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Callbacks -----------------------------------------------------------
  @GetMapping("/callbacks")
  @RequiresPermission("providerops:read:provider")
  @Transactional(readOnly = true)
  fun callbacks(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "providerType", required = false) providerType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProviderCallbackDto>> = ApiResponse.ok(service.callbacks(tenantResolver.pinOrDefault(principal, null), status, providerType))

  @PostMapping("/callbacks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("providerops:write:provider")
  @Transactional
  fun createCallback(
    @RequestBody req: ProviderCallbackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProviderCallbackDto> = ApiResponse.ok(service.createCallback(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/callbacks/{id}/status")
  @RequiresPermission("providerops:write:provider")
  @Transactional
  fun updateCallbackStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProviderCallbackStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProviderCallbackDto> = ApiResponse.ok(service.updateCallbackStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- UPI QR --------------------------------------------------------------
  @GetMapping("/upi-qr")
  @RequiresPermission("providerops:read:provider")
  @Transactional(readOnly = true)
  fun upiQrs(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<UpiQrDto>> = ApiResponse.ok(service.upiQrs(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/upi-qr")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("providerops:write:provider")
  @Transactional
  fun createUpiQr(
    @RequestBody req: UpiQrRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UpiQrDto> = ApiResponse.ok(service.createUpiQr(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/upi-qr/{id}/status")
  @RequiresPermission("providerops:write:provider")
  @Transactional
  fun updateUpiQrStatus(
    @PathVariable id: UUID,
    @RequestBody req: UpiQrStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UpiQrDto> = ApiResponse.ok(service.updateUpiQrStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- ABHA OAuth sessions -------------------------------------------------
  @GetMapping("/abha-sessions")
  @RequiresPermission("providerops:read:provider")
  @Transactional(readOnly = true)
  fun abhaSessions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AbhaOauthSessionDto>> = ApiResponse.ok(service.abhaSessions(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/abha-sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("providerops:write:provider")
  @Transactional
  fun createAbhaSession(
    @RequestBody req: AbhaOauthSessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbhaOauthSessionDto> = ApiResponse.ok(service.createAbhaSession(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/abha-sessions/{id}/status")
  @RequiresPermission("providerops:write:provider")
  @Transactional
  fun updateAbhaSessionStatus(
    @PathVariable id: UUID,
    @RequestBody req: AbhaOauthSessionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbhaOauthSessionDto> = ApiResponse.ok(service.updateAbhaSessionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- IVR calls -----------------------------------------------------------
  @GetMapping("/ivr-calls")
  @RequiresPermission("providerops:read:provider")
  @Transactional(readOnly = true)
  fun ivrCalls(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IvrCallRequestDto>> = ApiResponse.ok(service.ivrCalls(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/ivr-calls")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("providerops:write:provider")
  @Transactional
  fun createIvrCall(
    @RequestBody req: IvrCallRequestCreate,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IvrCallRequestDto> = ApiResponse.ok(service.createIvrCall(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ivr-calls/{id}/status")
  @RequiresPermission("providerops:write:provider")
  @Transactional
  fun updateIvrCallStatus(
    @PathVariable id: UUID,
    @RequestBody req: IvrCallStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IvrCallRequestDto> = ApiResponse.ok(service.updateIvrCallStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("providerops:read:provider")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
