package com.squamed.core.consent.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.consent.service.ConsentService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/consents")
class ConsentController(
  private val consentService: ConsentService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping
  @RequiresPermission("consent:manage:consent")
  @Transactional
  fun capture(
    @RequestBody dto: ConsentCaptureDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentView> =
    ApiResponse.ok(consentService.capture(dto.copy(hospitalId = tenantResolver.pinOrDefault(principal, dto.hospitalId)), principal.userId))

  @PostMapping("/templates")
  @RequiresPermission("consent:manage:template")
  @Transactional
  fun createTemplate(
    @RequestBody dto: ConsentTemplateCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentTemplateView> =
    ApiResponse.ok(
      consentService.createTemplate(
        dto.copy(hospitalId = tenantResolver.pinOrDefault(principal, dto.hospitalId)),
        principal.userId,
      ),
    )

  @GetMapping("/templates")
  @RequiresPermission("consent:manage:consent")
  @Transactional(readOnly = true)
  fun templates(
    @RequestParam(name = "consentType", required = false) consentType: String?,
    @RequestParam(name = "language", required = false) language: String?,
    @RequestParam(name = "activeOnly", defaultValue = "true") activeOnly: Boolean,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentTemplateView>> = ApiResponse.ok(consentService.templates(tenantResolver.pin(principal, null), consentType, language, activeOnly))

  @GetMapping("/templates/{id}")
  @RequiresPermission("consent:manage:consent")
  @Transactional(readOnly = true)
  fun template(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentTemplateView> = ApiResponse.ok(consentService.template(id, tenantResolver.pin(principal, null)))

  @PostMapping("/{id}/sign")
  @RequiresPermission("consent:manage:consent")
  @Transactional
  fun sign(
    @PathVariable id: UUID,
    @RequestBody dto: ConsentSignDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentView> = ApiResponse.ok(consentService.sign(id, dto, principal.userId, tenantResolver.pin(principal, null)))

  @PostMapping("/{id}/witness")
  @RequiresPermission("consent:manage:consent")
  @Transactional
  fun witness(
    @PathVariable id: UUID,
    @RequestBody dto: ConsentWitnessDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentView> = ApiResponse.ok(consentService.witness(id, dto, principal.userId, tenantResolver.pin(principal, null)))

  @PostMapping("/{id}/revoke")
  @RequiresPermission("consent:manage:consent")
  @Transactional
  fun revoke(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: ConsentRevokeDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentView> = ApiResponse.ok(consentService.revoke(id, dto ?: ConsentRevokeDto(), principal.userId, tenantResolver.pin(principal, null)))

  @GetMapping("/{id}/history")
  @RequiresPermission("consent:manage:consent")
  @Transactional(readOnly = true)
  fun history(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentHistoryView>> = ApiResponse.ok(consentService.history(id, tenantResolver.pin(principal, null)))

  @GetMapping("/encounter/{encounterId}")
  @RequiresPermission("consent:manage:consent")
  @Transactional(readOnly = true)
  fun listForEncounter(
    @PathVariable encounterId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentView>> = ApiResponse.ok(consentService.listForEncounter(encounterId, tenantResolver.pin(principal, null)))

  @GetMapping
  @RequiresPermission("consent:manage:consent")
  @Transactional(readOnly = true)
  fun listForPatient(
    @RequestParam(name = "patientId") patientId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentView>> = ApiResponse.ok(consentService.listForPatient(patientId, tenantResolver.pin(principal, null)))

  @GetMapping("/{id}/print", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("consent:manage:print")
  @Transactional
  fun printConsent(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> =
    ResponseEntity
      .ok()
      .contentType(MediaType.parseMediaType("text/html;charset=UTF-8"))
      .body(consentService.signedCopyHtml(id, tenantResolver.pin(principal, null)))

  @GetMapping("/{id}")
  @RequiresPermission("consent:manage:consent")
  @Transactional(readOnly = true)
  fun getConsent(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentView> = ApiResponse.ok(consentService.getConsent(id, tenantResolver.pin(principal, null)))

  /** Chunk item 11 withdrawal: consent.withdrawn event, per-channel gate flips immediately. */
  @PostMapping("/{id}/withdraw")
  @RequiresPermission("consent:manage:consent")
  @Transactional
  fun withdraw(
    @PathVariable id: UUID,
    @RequestBody dto: ConsentWithdrawDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentView> = ApiResponse.ok(consentService.withdraw(id, principal.userId, dto.reason, tenantResolver.pin(principal, null)))
}
