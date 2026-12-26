package com.squamed.core.specialtyops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.specialtyops.service.SpecialtyOpsService
import org.springframework.format.annotation.DateTimeFormat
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
@RequestMapping("/api/v1/specialty-ops")
class SpecialtyOpsController(
  private val service: SpecialtyOpsService,
  private val tenantResolver: TenantResolver,
) {
  // ---- clinics ----
  @GetMapping("/clinics")
  @RequiresPermission("specialtyops:read:case")
  @Transactional(readOnly = true)
  fun clinics(
    @RequestParam(name = "active", required = false) active: Boolean?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecialtyClinicDto>> = ApiResponse.ok(service.clinics(tenantResolver.pinOrDefault(principal, null), active))

  @PostMapping("/clinics")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("specialtyops:write:case")
  @Transactional
  fun createClinic(
    @RequestBody req: SpecialtyClinicRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecialtyClinicDto> = ApiResponse.ok(service.createClinic(tenantResolver.pinOrDefault(principal, req.hospitalId), req))

  @PatchMapping("/clinics/{id}/status")
  @RequiresPermission("specialtyops:write:case")
  @Transactional
  fun updateClinicStatus(
    @PathVariable id: UUID,
    @RequestBody req: SpecialtyClinicStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecialtyClinicDto> = ApiResponse.ok(service.updateClinicStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // ---- referrals ----
  @GetMapping("/referrals")
  @RequiresPermission("specialtyops:read:case")
  @Transactional(readOnly = true)
  fun referrals(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "toSpecialty", required = false) toSpecialty: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecialtyReferralDto>> = ApiResponse.ok(service.referrals(tenantResolver.pinOrDefault(principal, null), patientId, status, toSpecialty))

  @PostMapping("/referrals")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("specialtyops:write:case")
  @Transactional
  fun createReferral(
    @RequestBody req: SpecialtyReferralRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecialtyReferralDto> = ApiResponse.ok(service.createReferral(tenantResolver.pinOrDefault(principal, req.hospitalId), req, principal.userId))

  @PatchMapping("/referrals/{id}/status")
  @RequiresPermission("specialtyops:write:case")
  @Transactional
  fun updateReferralStatus(
    @PathVariable id: UUID,
    @RequestBody req: SpecialtyReferralStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecialtyReferralDto> = ApiResponse.ok(service.updateReferralStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  // ---- protocols ----
  @GetMapping("/protocols")
  @RequiresPermission("specialtyops:read:case")
  @Transactional(readOnly = true)
  fun protocols(
    @RequestParam(name = "specialtyCode", required = false) specialtyCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecialtyProtocolDto>> = ApiResponse.ok(service.protocols(tenantResolver.pinOrDefault(principal, null), specialtyCode, status))

  @PostMapping("/protocols")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("specialtyops:manage:protocol")
  @Transactional
  fun createProtocol(
    @RequestBody req: SpecialtyProtocolRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecialtyProtocolDto> = ApiResponse.ok(service.createProtocol(tenantResolver.pinOrDefault(principal, req.hospitalId), req))

  @PatchMapping("/protocols/{id}/status")
  @RequiresPermission("specialtyops:manage:protocol")
  @Transactional
  fun updateProtocolStatus(
    @PathVariable id: UUID,
    @RequestBody req: SpecialtyProtocolStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecialtyProtocolDto> = ApiResponse.ok(service.updateProtocolStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  // ---- visits ----
  @GetMapping("/visits")
  @RequiresPermission("specialtyops:read:case")
  @Transactional(readOnly = true)
  fun visits(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "specialtyCode", required = false) specialtyCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
    @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecialtyVisitDto>> =
    ApiResponse.ok(service.visits(tenantResolver.pinOrDefault(principal, null), patientId, specialtyCode, status, from, to))

  @PostMapping("/visits")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("specialtyops:write:case")
  @Transactional
  fun createVisit(
    @RequestBody req: SpecialtyVisitRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecialtyVisitDto> = ApiResponse.ok(service.createVisit(tenantResolver.pinOrDefault(principal, req.hospitalId), req, principal.userId))

  // ---- care plans ----
  @GetMapping("/care-plans")
  @RequiresPermission("specialtyops:read:case")
  @Transactional(readOnly = true)
  fun carePlans(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecialtyCarePlanDto>> = ApiResponse.ok(service.carePlans(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/care-plans")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("specialtyops:write:case")
  @Transactional
  fun createCarePlan(
    @RequestBody req: SpecialtyCarePlanRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecialtyCarePlanDto> = ApiResponse.ok(service.createCarePlan(tenantResolver.pinOrDefault(principal, req.hospitalId), req))

  @PatchMapping("/care-plans/{id}/status")
  @RequiresPermission("specialtyops:write:case")
  @Transactional
  fun updateCarePlanStatus(
    @PathVariable id: UUID,
    @RequestBody req: SpecialtyCarePlanStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecialtyCarePlanDto> = ApiResponse.ok(service.updateCarePlanStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // ---- registry ----
  @GetMapping("/registry")
  @RequiresPermission("specialtyops:read:case")
  @Transactional(readOnly = true)
  fun registry(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "registryCode", required = false) registryCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecialtyRegistryEntryDto>> =
    ApiResponse.ok(service.registry(tenantResolver.pinOrDefault(principal, null), patientId, registryCode, status))

  @PostMapping("/registry")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("specialtyops:write:case")
  @Transactional
  fun createRegistryEntry(
    @RequestBody req: SpecialtyRegistryEntryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecialtyRegistryEntryDto> = ApiResponse.ok(service.createRegistryEntry(tenantResolver.pinOrDefault(principal, req.hospitalId), req))

  @PatchMapping("/registry/{id}/status")
  @RequiresPermission("specialtyops:write:case")
  @Transactional
  fun updateRegistryStatus(
    @PathVariable id: UUID,
    @RequestBody req: SpecialtyRegistryStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecialtyRegistryEntryDto> = ApiResponse.ok(service.updateRegistryStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // ---- summary ----
  @GetMapping("/summary")
  @RequiresPermission("specialtyops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecialtyOpsSummaryDto> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
