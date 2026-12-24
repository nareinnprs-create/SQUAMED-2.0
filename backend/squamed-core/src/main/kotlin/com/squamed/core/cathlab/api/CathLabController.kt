package com.squamed.core.cathlab.api

import com.squamed.core.cathlab.service.CathLabService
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
@RequestMapping("/api/v1/cath-lab")
class CathLabController(
  private val service: CathLabService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/protocols")
  @RequiresPermission("cathlab:read:case")
  @Transactional(readOnly = true)
  fun listProtocols(): ApiResponse<List<CathProtocolView>> = ApiResponse.ok(service.listProtocols())

  @GetMapping("/protocols/{code}")
  @RequiresPermission("cathlab:read:case")
  @Transactional(readOnly = true)
  fun getProtocol(
    @PathVariable code: String,
  ): ApiResponse<CathProtocolView> = ApiResponse.ok(service.getProtocol(code))

  @GetMapping("/cases")
  @RequiresPermission("cathlab:read:case")
  @Transactional(readOnly = true)
  fun listCases(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CathCaseView>> = ApiResponse.ok(service.listCases(status, patientId, principal.hospitalId))

  @PostMapping("/cases")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("cathlab:write:case")
  @Transactional
  fun createCase(
    @RequestBody dto: CathCaseCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CathCaseView> = ApiResponse.ok(service.createCase(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @GetMapping("/cases/{id}")
  @RequiresPermission("cathlab:read:case")
  @Transactional(readOnly = true)
  fun getCase(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CathCaseView> = ApiResponse.ok(service.getCase(id, principal.hospitalId))

  @PatchMapping("/cases/{id}/status")
  @RequiresPermission("cathlab:write:case")
  @Transactional
  fun updateStatus(
    @PathVariable id: UUID,
    @RequestBody dto: CathCaseStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CathCaseView> = ApiResponse.ok(service.updateStatus(id, dto, principal.userId, principal.hospitalId))

  @PatchMapping("/cases/{id}/report")
  @RequiresPermission("cathlab:write:case")
  @Transactional
  fun reportCase(
    @PathVariable id: UUID,
    @RequestBody dto: CathCaseReportDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CathCaseView> = ApiResponse.ok(service.reportCase(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/consents")
  @RequiresPermission("cathlab:read:case")
  @Transactional(readOnly = true)
  fun listConsents(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ContrastConsentView>> = ApiResponse.ok(service.listConsents(patientId, caseId, principal.hospitalId))

  @PostMapping("/consents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("cathlab:write:case")
  @Transactional
  fun createConsent(
    @RequestBody dto: ContrastConsentCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContrastConsentView> = ApiResponse.ok(service.createConsent(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @PatchMapping("/consents/{id}/sign")
  @RequiresPermission("cathlab:write:case")
  @Transactional
  fun signConsent(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: ContrastConsentSignDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContrastConsentView> = ApiResponse.ok(service.signConsent(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/consumables")
  @RequiresPermission("cathlab:read:case")
  @Transactional(readOnly = true)
  fun listConsumables(
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CathConsumableView>> = ApiResponse.ok(service.listConsumables(caseId, principal.hospitalId))

  @PostMapping("/consumables")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("cathlab:write:case")
  @Transactional
  fun addConsumable(
    @RequestBody dto: CathConsumableCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CathConsumableView> = ApiResponse.ok(service.addConsumable(dto, principal.userId, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/consumables/{id}/bill")
  @RequiresPermission("cathlab:write:case")
  @Transactional
  fun billConsumable(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CathConsumableView> = ApiResponse.ok(service.billConsumable(id, principal.userId, principal.hospitalId))

  @GetMapping("/summary")
  @RequiresPermission("cathlab:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CathSummaryView> = ApiResponse.ok(service.summary(principal.hospitalId))
}
