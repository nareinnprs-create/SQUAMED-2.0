package com.squamed.core.specclinic.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.specclinic.service.SpecClinicService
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
@RequestMapping("/api/v1/specialty-clinics")
class SpecClinicController(
  private val service: SpecClinicService,
  private val tenantResolver: TenantResolver,
) {
  // --- Visits --------------------------------------------------------------
  @GetMapping("/visits")
  @RequiresPermission("specclinic:read:case")
  @Transactional(readOnly = true)
  fun visits(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "specialtyCode", required = false) specialtyCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecClinicVisitDto>> = ApiResponse.ok(service.visits(tenantResolver.pinOrDefault(principal, null), patientId, status, specialtyCode))

  @PostMapping("/visits")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("specclinic:write:case")
  @Transactional
  fun createVisit(
    @RequestBody req: SpecClinicVisitRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecClinicVisitDto> = ApiResponse.ok(service.createVisit(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/visits/{id}/status")
  @RequiresPermission("specclinic:write:case")
  @Transactional
  fun updateVisitStatus(
    @PathVariable id: UUID,
    @RequestBody req: SpecClinicStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecClinicVisitDto> = ApiResponse.ok(service.updateVisitStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Scores --------------------------------------------------------------
  @GetMapping("/scores")
  @RequiresPermission("specclinic:read:case")
  @Transactional(readOnly = true)
  fun scores(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "specialtyCode", required = false) specialtyCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecClinicScoreDto>> = ApiResponse.ok(service.scores(tenantResolver.pinOrDefault(principal, null), patientId, status, specialtyCode))

  @PostMapping("/scores")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("specclinic:write:case")
  @Transactional
  fun createScore(
    @RequestBody req: SpecClinicScoreRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecClinicScoreDto> = ApiResponse.ok(service.createScore(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/scores/{id}/status")
  @RequiresPermission("specclinic:write:case")
  @Transactional
  fun updateScoreStatus(
    @PathVariable id: UUID,
    @RequestBody req: SpecClinicStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecClinicScoreDto> = ApiResponse.ok(service.updateScoreStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Screenings ----------------------------------------------------------
  @GetMapping("/screenings")
  @RequiresPermission("specclinic:read:case")
  @Transactional(readOnly = true)
  fun screenings(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "specialtyCode", required = false) specialtyCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecClinicScreeningDto>> =
    ApiResponse.ok(service.screenings(tenantResolver.pinOrDefault(principal, null), patientId, status, specialtyCode))

  @PostMapping("/screenings")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("specclinic:write:case")
  @Transactional
  fun createScreening(
    @RequestBody req: SpecClinicScreeningRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecClinicScreeningDto> = ApiResponse.ok(service.createScreening(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/screenings/{id}/status")
  @RequiresPermission("specclinic:write:case")
  @Transactional
  fun updateScreeningStatus(
    @PathVariable id: UUID,
    @RequestBody req: SpecClinicStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecClinicScreeningDto> = ApiResponse.ok(service.updateScreeningStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Procedures ----------------------------------------------------------
  @GetMapping("/procedures")
  @RequiresPermission("specclinic:read:case")
  @Transactional(readOnly = true)
  fun procedures(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "specialtyCode", required = false) specialtyCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecClinicProcedureDto>> =
    ApiResponse.ok(service.procedures(tenantResolver.pinOrDefault(principal, null), patientId, status, specialtyCode))

  @PostMapping("/procedures")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("specclinic:write:case")
  @Transactional
  fun createProcedure(
    @RequestBody req: SpecClinicProcedureRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecClinicProcedureDto> = ApiResponse.ok(service.createProcedure(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/procedures/{id}/status")
  @RequiresPermission("specclinic:write:case")
  @Transactional
  fun updateProcedureStatus(
    @PathVariable id: UUID,
    @RequestBody req: SpecClinicStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecClinicProcedureDto> = ApiResponse.ok(service.updateProcedureStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Follow-ups ----------------------------------------------------------
  @GetMapping("/followups")
  @RequiresPermission("specclinic:read:case")
  @Transactional(readOnly = true)
  fun followups(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "specialtyCode", required = false) specialtyCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecClinicFollowupDto>> =
    ApiResponse.ok(service.followups(tenantResolver.pinOrDefault(principal, null), patientId, status, specialtyCode))

  @PostMapping("/followups")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("specclinic:write:case")
  @Transactional
  fun createFollowup(
    @RequestBody req: SpecClinicFollowupRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecClinicFollowupDto> = ApiResponse.ok(service.createFollowup(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/followups/{id}/status")
  @RequiresPermission("specclinic:write:case")
  @Transactional
  fun updateFollowupStatus(
    @PathVariable id: UUID,
    @RequestBody req: SpecClinicStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecClinicFollowupDto> = ApiResponse.ok(service.updateFollowupStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Registry ------------------------------------------------------------
  @GetMapping("/registry")
  @RequiresPermission("specclinic:read:case")
  @Transactional(readOnly = true)
  fun registry(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "specialtyCode", required = false) specialtyCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecClinicRegistryDto>> = ApiResponse.ok(service.registry(tenantResolver.pinOrDefault(principal, null), patientId, status, specialtyCode))

  @PostMapping("/registry")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("specclinic:manage:registry")
  @Transactional
  fun createRegistry(
    @RequestBody req: SpecClinicRegistryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecClinicRegistryDto> = ApiResponse.ok(service.createRegistry(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/registry/{id}/status")
  @RequiresPermission("specclinic:manage:registry")
  @Transactional
  fun updateRegistryStatus(
    @PathVariable id: UUID,
    @RequestBody req: SpecClinicStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecClinicRegistryDto> = ApiResponse.ok(service.updateRegistryStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Clinic pages --------------------------------------------------------
  @GetMapping("/pages")
  @RequiresPermission("specclinic:read:case")
  @Transactional(readOnly = true)
  fun pages(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "specialtyCode", required = false) specialtyCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecClinicPageDto>> = ApiResponse.ok(service.pages(tenantResolver.pinOrDefault(principal, null), status, specialtyCode))

  @PostMapping("/pages")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("specclinic:write:case")
  @Transactional
  fun createPage(
    @RequestBody req: SpecClinicPageRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecClinicPageDto> = ApiResponse.ok(service.createPage(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pages/{id}/status")
  @RequiresPermission("specclinic:write:case")
  @Transactional
  fun updatePageStatus(
    @PathVariable id: UUID,
    @RequestBody req: SpecClinicStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecClinicPageDto> = ApiResponse.ok(service.updatePageStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("specclinic:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
