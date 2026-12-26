package com.squamed.core.consentcenter.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.consentcenter.service.ConsentCenterService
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
@RequestMapping("/api/v1/consent-center")
class ConsentCenterController(
  private val service: ConsentCenterService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/templates")
  @RequiresPermission("consentcenter:read:consent")
  @Transactional(readOnly = true)
  fun templates(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentCenterTemplateDto>> = ApiResponse.ok(service.templates(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/templates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("consentcenter:manage:template")
  @Transactional
  fun createTemplate(
    @RequestBody req: ConsentCenterTemplateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentCenterTemplateDto> = ApiResponse.ok(service.createTemplate(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/templates/{id}/status")
  @RequiresPermission("consentcenter:manage:template")
  @Transactional
  fun updateTemplateStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConsentCenterTemplateStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentCenterTemplateDto> =
    ApiResponse.ok(service.updateTemplateStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/consents")
  @RequiresPermission("consentcenter:read:consent")
  @Transactional(readOnly = true)
  fun consents(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "consentType", required = false) consentType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentCenterConsentDto>> = ApiResponse.ok(service.consents(tenantResolver.pinOrDefault(principal, null), patientId, status, consentType))

  @PostMapping("/consents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("consentcenter:write:consent")
  @Transactional
  fun createConsent(
    @RequestBody req: ConsentCenterConsentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentCenterConsentDto> = ApiResponse.ok(service.createConsent(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/consents/{id}/status")
  @RequiresPermission("consentcenter:write:consent")
  @Transactional
  fun updateConsentStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConsentCenterConsentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentCenterConsentDto> = ApiResponse.ok(service.updateConsentStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/evidence")
  @RequiresPermission("consentcenter:read:consent")
  @Transactional(readOnly = true)
  fun evidence(
    @RequestParam(name = "consentId", required = false) consentId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "evidenceType", required = false) evidenceType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentCenterEvidenceDto>> =
    ApiResponse.ok(service.evidence(tenantResolver.pinOrDefault(principal, null), consentId, status, evidenceType))

  @PostMapping("/evidence")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("consentcenter:write:consent")
  @Transactional
  fun createEvidence(
    @RequestBody req: ConsentCenterEvidenceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentCenterEvidenceDto> = ApiResponse.ok(service.createEvidence(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/evidence/{id}/status")
  @RequiresPermission("consentcenter:write:consent")
  @Transactional
  fun updateEvidenceStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConsentCenterEvidenceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentCenterEvidenceDto> =
    ApiResponse.ok(service.updateEvidenceStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/withdrawals")
  @RequiresPermission("consentcenter:read:consent")
  @Transactional(readOnly = true)
  fun withdrawals(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "consentId", required = false) consentId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentCenterWithdrawalDto>> =
    ApiResponse.ok(service.withdrawals(tenantResolver.pinOrDefault(principal, null), status, patientId, consentId))

  @PostMapping("/withdrawals")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("consentcenter:write:consent")
  @Transactional
  fun createWithdrawal(
    @RequestBody req: ConsentCenterWithdrawalRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentCenterWithdrawalDto> = ApiResponse.ok(service.createWithdrawal(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/withdrawals/{id}/status")
  @RequiresPermission("consentcenter:write:consent")
  @Transactional
  fun updateWithdrawalStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConsentCenterWithdrawalStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentCenterWithdrawalDto> =
    ApiResponse.ok(service.updateWithdrawalStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/requirements")
  @RequiresPermission("consentcenter:read:consent")
  @Transactional(readOnly = true)
  fun requirements(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "consentType", required = false) consentType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentCenterRequirementDto>> = ApiResponse.ok(service.requirements(tenantResolver.pinOrDefault(principal, null), status, consentType))

  @PostMapping("/requirements")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("consentcenter:write:consent")
  @Transactional
  fun createRequirement(
    @RequestBody req: ConsentCenterRequirementRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentCenterRequirementDto> = ApiResponse.ok(service.createRequirement(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/requirements/{id}/status")
  @RequiresPermission("consentcenter:write:consent")
  @Transactional
  fun updateRequirementStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConsentCenterRequirementStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentCenterRequirementDto> =
    ApiResponse.ok(service.updateRequirementStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/audit")
  @RequiresPermission("consentcenter:read:consent")
  @Transactional(readOnly = true)
  fun audit(
    @RequestParam(name = "consentId", required = false) consentId: UUID?,
    @RequestParam(name = "action", required = false) action: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentCenterAuditLogDto>> = ApiResponse.ok(service.audit(tenantResolver.pinOrDefault(principal, null), consentId, action))

  @GetMapping("/summary")
  @RequiresPermission("consentcenter:read:consent")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
