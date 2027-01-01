package com.squamed.core.ipd.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.hospitalconfig.repository.WardRepository
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.ipd.service.AdmissionService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

// 04.01 bed board: live status per bed with its current occupant.
@RestController
@RequestMapping("/api/v1/beds")
class BedController(
  private val admissionService: AdmissionService,
  private val wardRepository: WardRepository,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/wards")
  @RequiresPermission("hospital-config:read:ward")
  @Transactional(readOnly = true)
  fun wards(
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WardOptionView>> {
    val hid = principal.hospitalId ?: hospitalId ?: tenantResolver.primaryHospitalId()
    return ApiResponse.ok(
      wardRepository
        .findByHospitalId(hid)
        .sortedBy { it.name.lowercase() }
        .map { WardOptionView(id = it.id ?: throw IllegalStateException("WARD_ID_MISSING"), name = it.name, code = it.code) },
    )
  }

  @GetMapping("/board")
  @RequiresPermission("ipd:read:admission")
  @Transactional(readOnly = true)
  fun board(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BedBoardRowView>> = ApiResponse.ok(admissionService.bedBoard(principal.hospitalId, principal.userId))

  @PostMapping("/{id}/cleaning")
  @RequiresPermission("ipd:write:admission")
  @Transactional
  fun markCleaning(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BedBoardRowView> = ApiResponse.ok(admissionService.markBed(id, "cleaning", principal.hospitalId, principal.userId))

  @PostMapping("/{id}/available")
  @RequiresPermission("ipd:write:admission")
  @Transactional
  fun markAvailable(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BedBoardRowView> = ApiResponse.ok(admissionService.markBed(id, "available", principal.hospitalId, principal.userId))

  // 04.08 dietary-lite: per-meal kitchen manifest of active diet orders.
  @GetMapping("/dietary/manifest")
  @RequiresPermission("ipd:read:admission")
  @Transactional(readOnly = true)
  fun dietManifest(
    @RequestParam(name = "meal", required = false) meal: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DietManifestRowView>> {
    val hid = principal.hospitalId ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")
    return ApiResponse.ok(admissionService.dietManifest(hid))
  }
}
