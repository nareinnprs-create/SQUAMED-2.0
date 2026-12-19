package com.squamed.core.radiology.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.radiology.service.RadiologyConnectorService
import com.squamed.core.radiology.service.RadiologyIndiaService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

data class CredentialStatusRequest(
  val status: String,
)

@RestController
@RequestMapping("/api/v1/radiology")
class RadiologyIndiaController(
  private val radiologyIndiaService: RadiologyIndiaService,
  private val connectorService: RadiologyConnectorService,
  private val tenantResolver: TenantResolver,
) {
  // -- contrast consent -----------------------------------------------------

  @GetMapping("/contrast-consents")
  @RequiresPermission("radiology:read:worklist")
  fun contrastConsents(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ContrastConsentView>> = ApiResponse.ok(radiologyIndiaService.contrastConsents(tenantResolver.pin(principal, null)))

  @GetMapping("/orders/{id}/contrast-consent")
  @RequiresPermission("radiology:read:worklist")
  fun contrastConsent(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContrastConsentView?> = ApiResponse.ok(radiologyIndiaService.contrastConsentForOrder(id, tenantResolver.pin(principal, null)))

  @PostMapping("/orders/{id}/contrast-consent")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radiology:manage:consent")
  fun createContrastConsent(
    @PathVariable id: UUID,
    @RequestBody dto: ContrastConsentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContrastConsentView> =
    ApiResponse.ok(radiologyIndiaService.createContrastConsent(id, tenantResolver.pin(principal, null), dto, principal.userId))

  @PostMapping("/orders/{id}/contrast-consent/sign")
  @RequiresPermission("radiology:manage:consent")
  fun signContrastConsent(
    @PathVariable id: UUID,
    @RequestBody dto: ContrastConsentSignRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContrastConsentView> =
    ApiResponse.ok(radiologyIndiaService.signContrastConsent(id, tenantResolver.pin(principal, null), dto, principal.userId))

  @PostMapping("/orders/{id}/contrast-consent/decline")
  @RequiresPermission("radiology:manage:consent")
  fun declineContrastConsent(
    @PathVariable id: UUID,
    @RequestBody dto: ContrastConsentDeclineRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContrastConsentView> =
    ApiResponse.ok(radiologyIndiaService.declineContrastConsent(id, tenantResolver.pin(principal, null), dto, principal.userId))

  // -- AERB licence / equipment registration --------------------------------

  @GetMapping("/aerb/licences")
  @RequiresPermission("radiology:read:worklist")
  fun licences(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AerbLicenceView>> = ApiResponse.ok(radiologyIndiaService.licences(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/aerb/licences")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radiology:manage:compliance")
  fun createLicence(
    @RequestBody dto: AerbLicenceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AerbLicenceView> = ApiResponse.ok(radiologyIndiaService.createLicence(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/aerb/equipment")
  @RequiresPermission("radiology:read:worklist")
  fun equipment(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AerbEquipmentView>> = ApiResponse.ok(radiologyIndiaService.equipment(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/aerb/equipment")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radiology:manage:compliance")
  fun createEquipment(
    @RequestBody dto: AerbEquipmentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AerbEquipmentView> = ApiResponse.ok(radiologyIndiaService.createEquipment(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // -- teleradiology credentialing / payout ---------------------------------

  @GetMapping("/teleradiology/credentials")
  @RequiresPermission("radiology:read:worklist")
  fun credentials(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TeleradCredentialView>> = ApiResponse.ok(radiologyIndiaService.credentials(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/teleradiology/credentials")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radiology:manage:credential")
  fun createCredential(
    @RequestBody dto: TeleradCredentialRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TeleradCredentialView> =
    ApiResponse.ok(radiologyIndiaService.createCredential(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/teleradiology/credentials/{id}/status")
  @RequiresPermission("radiology:manage:credential")
  fun updateCredentialStatus(
    @PathVariable id: UUID,
    @RequestBody dto: CredentialStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TeleradCredentialView> =
    ApiResponse.ok(radiologyIndiaService.updateCredentialStatus(id, tenantResolver.pinOrDefault(principal, null), dto.status, principal.userId))

  @GetMapping("/teleradiology/payouts")
  @RequiresPermission("radiology:read:worklist")
  fun payouts(
    @RequestParam(required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PayoutView>> = ApiResponse.ok(radiologyIndiaService.payouts(tenantResolver.pin(principal, null), status))

  @PostMapping("/teleradiology/payouts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radiology:manage:payout")
  fun createPayout(
    @RequestBody dto: PayoutCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayoutView> = ApiResponse.ok(radiologyIndiaService.createPayout(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/teleradiology/payouts/{id}/status")
  @RequiresPermission("radiology:manage:payout")
  fun updatePayoutStatus(
    @PathVariable id: UUID,
    @RequestBody dto: PayoutStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayoutView> = ApiResponse.ok(radiologyIndiaService.updatePayoutStatus(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // -- closed-loop critical finding communication ---------------------------

  @GetMapping("/critical-findings/{id}/communications")
  @RequiresPermission("radiology:read:worklist")
  fun criticalCommunications(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CriticalFindingCommunicationView>> = ApiResponse.ok(radiologyIndiaService.criticalCommunications(id, tenantResolver.pin(principal, null)))

  @PostMapping("/critical-findings/{id}/communications")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radiology:communicate:critical")
  fun addCriticalCommunication(
    @PathVariable id: UUID,
    @RequestBody dto: CriticalFindingCommunicationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CriticalFindingCommunicationView> =
    ApiResponse.ok(radiologyIndiaService.addCriticalCommunication(id, tenantResolver.pin(principal, null), dto, principal.userId))

  @PostMapping("/critical-findings/{id}/close")
  @RequiresPermission("radiology:communicate:critical")
  fun closeCriticalFinding(
    @PathVariable id: UUID,
    @RequestBody dto: CriticalFindingCloseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CriticalFindingView> =
    ApiResponse.ok(radiologyIndiaService.closeCriticalFinding(id, tenantResolver.pin(principal, null), dto, principal.userId))

  // -- PACS / DICOM / MWL connector status, validation, live/sandbox test ---

  @GetMapping("/connectors/status")
  @RequiresPermission("radiology:read:worklist")
  fun connectorStatus(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(connectorService.status(tenantResolver.pin(principal, null)))

  @PostMapping("/connectors/validate")
  @RequiresPermission("radiology:manage:connector")
  fun validateConnector(
    @RequestBody dto: ConnectorValidateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(connectorService.validate(tenantResolver.pin(principal, null), dto, principal.userId))

  @PostMapping("/connectors/{type}/test")
  @RequiresPermission("radiology:manage:connector")
  fun testConnector(
    @PathVariable type: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(connectorService.test(tenantResolver.pin(principal, null), type, principal.userId))

  // -- radiology report print view -----------------------------------------

  @GetMapping("/orders/{id}/report-print")
  @RequiresPermission("radiology:read:worklist")
  fun reportPrint(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(radiologyIndiaService.reportPrintView(id, tenantResolver.pin(principal, null)))
}
