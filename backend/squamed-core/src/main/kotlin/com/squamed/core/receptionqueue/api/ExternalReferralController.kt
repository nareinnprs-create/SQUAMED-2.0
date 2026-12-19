package com.squamed.core.receptionqueue.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.receptionqueue.service.ExternalReferralService
import com.squamed.core.receptionqueue.service.OpdDocumentService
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

/** V266 external referring-doctor workflow and its separate commission/payout ledger. */
@RestController
@RequestMapping("/api/v1/reception/referrals")
class ExternalReferralController(
  private val service: ExternalReferralService,
  private val documentService: OpdDocumentService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("reception:write:referral")
  @Transactional
  fun create(
    @RequestBody dto: ExternalReferralCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExternalReferralDto> =
    ApiResponse.ok(
      service.create(dto, tenantResolver.pinOrDefault(principal, dto.hospitalId), principal.userId),
    )

  @GetMapping
  @RequiresPermission("reception:read:referral")
  @Transactional(readOnly = true)
  fun list(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ExternalReferralDto>> =
    ApiResponse.ok(
      service.list(tenantResolver.pinOrDefault(principal, null), status, patientId),
    )

  @GetMapping("/{id}")
  @RequiresPermission("reception:read:referral")
  @Transactional(readOnly = true)
  fun get(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExternalReferralDto> = ApiResponse.ok(service.get(id, tenantResolver.pinOrDefault(principal, null)))

  @PatchMapping("/{id}/status")
  @RequiresPermission("reception:write:referral")
  @Transactional
  fun updateStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ExternalReferralStatusUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExternalReferralDto> =
    ApiResponse.ok(
      service.updateStatus(id, dto, tenantResolver.pinOrDefault(principal, null), principal.userId),
    )

  @GetMapping("/{id}/print")
  @RequiresPermission("reception:read:referral")
  @Transactional(readOnly = true)
  fun printLetter(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintableDocumentView> = ApiResponse.ok(documentService.buildReferralPrint(id, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/{id}/commissions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("reception:manage:referralpayout")
  @Transactional
  fun addCommission(
    @PathVariable id: UUID,
    @RequestBody dto: ExternalReferralCommissionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExternalReferralCommissionDto> =
    ApiResponse.ok(
      service.addCommission(id, dto, tenantResolver.pinOrDefault(principal, null), principal.userId),
    )

  @GetMapping("/{id}/commissions")
  @RequiresPermission("reception:read:referralpayout")
  @Transactional(readOnly = true)
  fun listCommissions(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ExternalReferralCommissionDto>> = ApiResponse.ok(service.listCommissions(id, tenantResolver.pinOrDefault(principal, null)))

  @PatchMapping("/commissions/{commissionId}/status")
  @RequiresPermission("reception:manage:referralpayout")
  @Transactional
  fun updateCommissionStatus(
    @PathVariable commissionId: UUID,
    @RequestBody dto: ExternalReferralCommissionStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExternalReferralCommissionDto> =
    ApiResponse.ok(
      service.updateCommissionStatus(commissionId, dto, tenantResolver.pinOrDefault(principal, null), principal.userId),
    )
}
