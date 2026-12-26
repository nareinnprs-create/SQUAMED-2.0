package com.squamed.core.dialysisplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.dialysisplus.service.DialysisPlusService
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
@RequestMapping("/api/v1/dialysis-plus")
class DialysisPlusController(
  private val service: DialysisPlusService,
  private val tenantResolver: TenantResolver,
) {
  // --- PMNDP claims --------------------------------------------------------
  @GetMapping("/pmndp-claims")
  @RequiresPermission("dialysisplus:read:case")
  @Transactional(readOnly = true)
  fun pmndpClaims(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisPlusPmndpClaimDto>> = ApiResponse.ok(service.pmndpClaims(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/pmndp-claims")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysisplus:write:case")
  @Transactional
  fun createPmndpClaim(
    @RequestBody req: DialysisPlusPmndpClaimRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusPmndpClaimDto> = ApiResponse.ok(service.createPmndpClaim(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pmndp-claims/{id}/status")
  @RequiresPermission("dialysisplus:write:case")
  @Transactional
  fun updatePmndpStatus(
    @PathVariable id: UUID,
    @RequestBody req: DialysisPlusPmndpStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusPmndpClaimDto> = ApiResponse.ok(service.updatePmndpStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Dialyzer reuse ------------------------------------------------------
  @GetMapping("/dialyzer-reuse")
  @RequiresPermission("dialysisplus:read:case")
  @Transactional(readOnly = true)
  fun dialyzerReuse(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisPlusDialyzerReuseDto>> = ApiResponse.ok(service.dialyzerReuse(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/dialyzer-reuse")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysisplus:write:case")
  @Transactional
  fun createDialyzerReuse(
    @RequestBody req: DialysisPlusDialyzerReuseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusDialyzerReuseDto> = ApiResponse.ok(service.createDialyzerReuse(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/dialyzer-reuse/{id}/status")
  @RequiresPermission("dialysisplus:write:case")
  @Transactional
  fun updateDialyzerReuseStatus(
    @PathVariable id: UUID,
    @RequestBody req: DialysisPlusDialyzerReuseStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusDialyzerReuseDto> = ApiResponse.ok(service.updateDialyzerReuseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Water quality -------------------------------------------------------
  @GetMapping("/water-quality")
  @RequiresPermission("dialysisplus:read:case")
  @Transactional(readOnly = true)
  fun waterQuality(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "testType", required = false) testType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisPlusWaterQualityDto>> = ApiResponse.ok(service.waterQuality(tenantResolver.pinOrDefault(principal, null), status, testType))

  @PostMapping("/water-quality")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysisplus:manage:water")
  @Transactional
  fun createWaterQuality(
    @RequestBody req: DialysisPlusWaterQualityRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusWaterQualityDto> = ApiResponse.ok(service.createWaterQuality(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/water-quality/{id}/status")
  @RequiresPermission("dialysisplus:manage:water")
  @Transactional
  fun updateWaterQualityStatus(
    @PathVariable id: UUID,
    @RequestBody req: DialysisPlusWaterQualityStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusWaterQualityDto> = ApiResponse.ok(service.updateWaterQualityStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Hepatitis isolation -------------------------------------------------
  @GetMapping("/hepatitis-isolation")
  @RequiresPermission("dialysisplus:read:case")
  @Transactional(readOnly = true)
  fun hepatitisIsolation(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisPlusHepatitisIsolationDto>> =
    ApiResponse.ok(service.hepatitisIsolation(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/hepatitis-isolation")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysisplus:write:case")
  @Transactional
  fun createHepatitisIsolation(
    @RequestBody req: DialysisPlusHepatitisIsolationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusHepatitisIsolationDto> = ApiResponse.ok(service.createHepatitisIsolation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/hepatitis-isolation/{id}/status")
  @RequiresPermission("dialysisplus:write:case")
  @Transactional
  fun updateHepatitisIsolationStatus(
    @PathVariable id: UUID,
    @RequestBody req: DialysisPlusHepatitisIsolationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusHepatitisIsolationDto> =
    ApiResponse.ok(service.updateHepatitisIsolationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Vascular access -----------------------------------------------------
  @GetMapping("/vascular-access")
  @RequiresPermission("dialysisplus:read:case")
  @Transactional(readOnly = true)
  fun vascularAccess(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisPlusVascularAccessDto>> = ApiResponse.ok(service.vascularAccess(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/vascular-access")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysisplus:write:case")
  @Transactional
  fun createVascularAccess(
    @RequestBody req: DialysisPlusVascularAccessRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusVascularAccessDto> = ApiResponse.ok(service.createVascularAccess(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/vascular-access/{id}/status")
  @RequiresPermission("dialysisplus:write:case")
  @Transactional
  fun updateVascularAccessStatus(
    @PathVariable id: UUID,
    @RequestBody req: DialysisPlusVascularAccessStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusVascularAccessDto> = ApiResponse.ok(service.updateVascularAccessStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Anemia protocol -----------------------------------------------------
  @GetMapping("/anemia")
  @RequiresPermission("dialysisplus:read:case")
  @Transactional(readOnly = true)
  fun anemiaProtocols(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisPlusAnemiaDto>> = ApiResponse.ok(service.anemiaProtocols(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/anemia")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysisplus:write:case")
  @Transactional
  fun createAnemiaProtocol(
    @RequestBody req: DialysisPlusAnemiaRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusAnemiaDto> = ApiResponse.ok(service.createAnemiaProtocol(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/anemia/{id}/status")
  @RequiresPermission("dialysisplus:write:case")
  @Transactional
  fun updateAnemiaStatus(
    @PathVariable id: UUID,
    @RequestBody req: DialysisPlusAnemiaStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusAnemiaDto> = ApiResponse.ok(service.updateAnemiaStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Peritoneal dialysis -------------------------------------------------
  @GetMapping("/peritoneal")
  @RequiresPermission("dialysisplus:read:case")
  @Transactional(readOnly = true)
  fun peritonealDialysis(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisPlusPeritonealDto>> = ApiResponse.ok(service.peritonealDialysis(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/peritoneal")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysisplus:write:case")
  @Transactional
  fun createPeritonealDialysis(
    @RequestBody req: DialysisPlusPeritonealRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusPeritonealDto> = ApiResponse.ok(service.createPeritonealDialysis(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/peritoneal/{id}/status")
  @RequiresPermission("dialysisplus:write:case")
  @Transactional
  fun updatePeritonealStatus(
    @PathVariable id: UUID,
    @RequestBody req: DialysisPlusPeritonealStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusPeritonealDto> = ApiResponse.ok(service.updatePeritonealStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Home dialysis visits ------------------------------------------------
  @GetMapping("/home-visits")
  @RequiresPermission("dialysisplus:read:case")
  @Transactional(readOnly = true)
  fun homeVisits(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisPlusHomeVisitDto>> = ApiResponse.ok(service.homeVisits(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/home-visits")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysisplus:write:case")
  @Transactional
  fun createHomeVisit(
    @RequestBody req: DialysisPlusHomeVisitRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusHomeVisitDto> = ApiResponse.ok(service.createHomeVisit(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/home-visits/{id}/status")
  @RequiresPermission("dialysisplus:write:case")
  @Transactional
  fun updateHomeVisitStatus(
    @PathVariable id: UUID,
    @RequestBody req: DialysisPlusHomeVisitStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPlusHomeVisitDto> = ApiResponse.ok(service.updateHomeVisitStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("dialysisplus:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
