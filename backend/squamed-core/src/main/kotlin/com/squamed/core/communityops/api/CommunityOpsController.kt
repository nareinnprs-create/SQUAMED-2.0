package com.squamed.core.communityops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.communityops.service.CommunityOpsService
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
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/community-ops")
class CommunityOpsController(
  private val service: CommunityOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/camps")
  @RequiresPermission("communityops:read:case")
  @Transactional(readOnly = true)
  fun listCamps(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "campType", required = false) campType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CampView>> = ApiResponse.ok(service.listCamps(status, campType, principal.hospitalId))

  @PostMapping("/camps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("communityops:write:case")
  @Transactional
  fun createCamp(
    @RequestBody dto: CampCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CampView> = ApiResponse.ok(service.createCamp(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/camps/{id}/status")
  @RequiresPermission("communityops:write:case")
  @Transactional
  fun updateCampStatus(
    @PathVariable id: UUID,
    @RequestBody dto: CampStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CampView> = ApiResponse.ok(service.updateCampStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/screenings")
  @RequiresPermission("communityops:read:case")
  @Transactional(readOnly = true)
  fun listScreenings(
    @RequestParam(name = "campId", required = false) campId: UUID?,
    @RequestParam(name = "riskLevel", required = false) riskLevel: String?,
    @RequestParam(name = "referred", required = false) referred: Boolean?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ScreeningView>> = ApiResponse.ok(service.listScreenings(campId, riskLevel, referred, principal.hospitalId))

  @PostMapping("/screenings")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("communityops:write:case")
  @Transactional
  fun createScreening(
    @RequestBody dto: ScreeningCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ScreeningView> =
    ApiResponse.ok(service.createScreening(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/home-visits")
  @RequiresPermission("communityops:read:case")
  @Transactional(readOnly = true)
  fun listHomeVisits(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "from", required = false) from: LocalDate?,
    @RequestParam(name = "to", required = false) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HomeVisitView>> = ApiResponse.ok(service.listHomeVisits(patientId, status, from, to, principal.hospitalId))

  @PostMapping("/home-visits")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("communityops:write:case")
  @Transactional
  fun createHomeVisit(
    @RequestBody dto: HomeVisitCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HomeVisitView> =
    ApiResponse.ok(service.createHomeVisit(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/home-visits/{id}/status")
  @RequiresPermission("communityops:write:case")
  @Transactional
  fun updateHomeVisitStatus(
    @PathVariable id: UUID,
    @RequestBody dto: HomeVisitStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HomeVisitView> = ApiResponse.ok(service.updateHomeVisitStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/partners")
  @RequiresPermission("communityops:read:case")
  @Transactional(readOnly = true)
  fun listPartners(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "partnerType", required = false) partnerType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PartnerView>> = ApiResponse.ok(service.listPartners(status, partnerType, principal.hospitalId))

  @PostMapping("/partners")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("communityops:manage:partner")
  @Transactional
  fun createPartner(
    @RequestBody dto: PartnerCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PartnerView> = ApiResponse.ok(service.createPartner(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/partners/{id}/status")
  @RequiresPermission("communityops:manage:partner")
  @Transactional
  fun updatePartnerStatus(
    @PathVariable id: UUID,
    @RequestBody dto: PartnerStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PartnerView> = ApiResponse.ok(service.updatePartnerStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/referrals")
  @RequiresPermission("communityops:read:case")
  @Transactional(readOnly = true)
  fun listReferrals(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "direction", required = false) direction: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReferralView>> = ApiResponse.ok(service.listReferrals(status, direction, patientId, principal.hospitalId))

  @PostMapping("/referrals")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("communityops:write:case")
  @Transactional
  fun createReferral(
    @RequestBody dto: ReferralCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReferralView> = ApiResponse.ok(service.createReferral(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/referrals/{id}/status")
  @RequiresPermission("communityops:write:case")
  @Transactional
  fun updateReferralStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ReferralStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReferralView> = ApiResponse.ok(service.updateReferralStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/summary")
  @RequiresPermission("communityops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CommunityOpsSummaryView> = ApiResponse.ok(service.summary(principal.hospitalId))
}
