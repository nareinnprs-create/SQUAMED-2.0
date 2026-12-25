package com.squamed.core.dialysisops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.dialysisops.service.DialysisOpsService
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
@RequestMapping("/api/v1/dialysis-ops")
class DialysisOpsController(
  private val service: DialysisOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/sessions")
  @RequiresPermission("dialysisops:read:case")
  @Transactional(readOnly = true)
  fun listSessions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "from", required = false) from: LocalDate?,
    @RequestParam(name = "to", required = false) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisSessionView>> = ApiResponse.ok(service.listSessions(patientId, status, from, to, principal.hospitalId))

  @PostMapping("/sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysisops:write:case")
  @Transactional
  fun createSession(
    @RequestBody dto: DialysisSessionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisSessionView> =
    ApiResponse.ok(service.createSession(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/sessions/{id}/status")
  @RequiresPermission("dialysisops:write:case")
  @Transactional
  fun updateSessionStatus(
    @PathVariable id: UUID,
    @RequestBody dto: DialysisSessionStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisSessionView> = ApiResponse.ok(service.updateSessionStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/prescriptions")
  @RequiresPermission("dialysisops:read:case")
  @Transactional(readOnly = true)
  fun listPrescriptions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "active", required = false) active: Boolean?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisPrescriptionView>> = ApiResponse.ok(service.listPrescriptions(patientId, active, principal.hospitalId))

  @PostMapping("/prescriptions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysisops:write:case")
  @Transactional
  fun createPrescription(
    @RequestBody dto: DialysisPrescriptionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPrescriptionView> =
    ApiResponse.ok(service.createPrescription(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/prescriptions/{id}/status")
  @RequiresPermission("dialysisops:write:case")
  @Transactional
  fun updatePrescriptionStatus(
    @PathVariable id: UUID,
    @RequestBody dto: DialysisPrescriptionStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPrescriptionView> = ApiResponse.ok(service.updatePrescriptionStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/water-quality")
  @RequiresPermission("dialysisops:read:case")
  @Transactional(readOnly = true)
  fun listWaterQuality(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "from", required = false) from: LocalDate?,
    @RequestParam(name = "to", required = false) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisWaterQualityView>> = ApiResponse.ok(service.listWaterQuality(status, from, to, principal.hospitalId))

  @PostMapping("/water-quality")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysisops:write:case")
  @Transactional
  fun createWaterQuality(
    @RequestBody dto: DialysisWaterQualityCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisWaterQualityView> =
    ApiResponse.ok(service.createWaterQuality(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/water-quality/{id}/status")
  @RequiresPermission("dialysisops:write:case")
  @Transactional
  fun updateWaterQualityStatus(
    @PathVariable id: UUID,
    @RequestBody dto: DialysisWaterQualityStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisWaterQualityView> = ApiResponse.ok(service.updateWaterQualityStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/access")
  @RequiresPermission("dialysisops:read:case")
  @Transactional(readOnly = true)
  fun listAccess(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisAccessView>> = ApiResponse.ok(service.listAccess(patientId, status, principal.hospitalId))

  @PostMapping("/access")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysisops:write:case")
  @Transactional
  fun createAccess(
    @RequestBody dto: DialysisAccessCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisAccessView> =
    ApiResponse.ok(service.createAccess(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/access/{id}/status")
  @RequiresPermission("dialysisops:write:case")
  @Transactional
  fun updateAccessStatus(
    @PathVariable id: UUID,
    @RequestBody dto: DialysisAccessStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisAccessView> = ApiResponse.ok(service.updateAccessStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/labs")
  @RequiresPermission("dialysisops:read:case")
  @Transactional(readOnly = true)
  fun listLabs(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "from", required = false) from: LocalDate?,
    @RequestParam(name = "to", required = false) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisLabView>> = ApiResponse.ok(service.listLabs(patientId, from, to, principal.hospitalId))

  @PostMapping("/labs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysisops:write:case")
  @Transactional
  fun createLab(
    @RequestBody dto: DialysisLabCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisLabView> = ApiResponse.ok(service.createLab(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/summary")
  @RequiresPermission("dialysisops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisOpsSummaryView> = ApiResponse.ok(service.summary(principal.hospitalId))
}
