package com.squamed.core.telemedicine.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.telemedicine.service.EsanjeevaniCreateDto
import com.squamed.core.telemedicine.service.EsanjeevaniReferralView
import com.squamed.core.telemedicine.service.EsanjeevaniSendDto
import com.squamed.core.telemedicine.service.EsanjeevaniService
import com.squamed.core.telemedicine.service.EsanjeevaniStatusDto
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** H3.5: eSanjeevani referrals, tracked from creation to completion. */
@RestController
@RequestMapping("/api/v1/telemedicine/esanjeevani")
class EsanjeevaniController(
  private val service: EsanjeevaniService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID =
    tenantResolver.pinOrDefault(principal, null) ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("scheduling:write:appointment")
  fun create(
    @RequestBody dto: EsanjeevaniCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EsanjeevaniReferralView> = ApiResponse.ok(service.create(hospitalId(principal), dto, principal.userId))

  @GetMapping
  @RequiresPermission("scheduling:read:appointment")
  fun list(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EsanjeevaniReferralView>> = ApiResponse.ok(service.list(tenantResolver.pinOrDefault(principal, null)))

  // H3.5: post the referral to the configured eSanjeevani endpoint and record the answer.
  @PostMapping("/{id}/send")
  @RequiresPermission("scheduling:write:appointment")
  fun send(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: EsanjeevaniSendDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EsanjeevaniReferralView> = ApiResponse.ok(service.send(hospitalId(principal), id, dto?.endpointUrl, principal.userId))

  @PostMapping("/{id}/status")
  @RequiresPermission("scheduling:write:appointment")
  fun updateStatus(
    @PathVariable id: UUID,
    @RequestBody dto: EsanjeevaniStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EsanjeevaniReferralView> = ApiResponse.ok(service.updateStatus(hospitalId(principal), id, dto, principal.userId))
}
