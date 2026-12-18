package com.squamed.core.dialysis.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.dialysis.service.DialysisService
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
@RequestMapping("/api/v1/dialysis")
class DialysisController(
  private val dialysisService: DialysisService,
  private val tenantResolver: TenantResolver,
) {
  // -- patient registration / assessment --

  @PostMapping("/patients")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysis:write:dialysis")
  @Transactional
  fun createPatientProfile(
    @RequestBody dto: DialysisPatientCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPatientView> =
    ApiResponse.ok(dialysisService.createPatientProfile(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/patients")
  @RequiresPermission("dialysis:read:dialysis")
  @Transactional(readOnly = true)
  fun listPatientProfiles(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisPatientView>> = ApiResponse.ok(dialysisService.listPatientProfiles(patientId, tenantResolver.pin(principal, hospitalId)))

  @GetMapping("/patients/{id}")
  @RequiresPermission("dialysis:read:dialysis")
  @Transactional(readOnly = true)
  fun getPatientProfile(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPatientView> = ApiResponse.ok(dialysisService.getPatientProfile(id, principal.hospitalId))

  @PatchMapping("/patients/{id}")
  @RequiresPermission("dialysis:write:dialysis")
  @Transactional
  fun updatePatientProfile(
    @PathVariable id: UUID,
    @RequestBody dto: DialysisPatientUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPatientView> = ApiResponse.ok(dialysisService.updatePatientProfile(id, dto, principal.userId, principal.hospitalId))

  // -- sessions --

  @PostMapping("/sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysis:write:dialysis")
  @Transactional
  fun createSession(
    @RequestBody dto: DialysisSessionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisSessionView> =
    ApiResponse.ok(dialysisService.createSession(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/sessions")
  @RequiresPermission("dialysis:read:dialysis")
  @Transactional(readOnly = true)
  fun listSessions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisSessionView>> = ApiResponse.ok(dialysisService.listSessions(status, patientId, tenantResolver.pin(principal, hospitalId)))

  @GetMapping("/sessions/{id}")
  @RequiresPermission("dialysis:read:dialysis")
  @Transactional(readOnly = true)
  fun getSession(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisSessionView> = ApiResponse.ok(dialysisService.getSession(id, principal.hospitalId))

  @PatchMapping("/sessions/{id}/assign")
  @RequiresPermission("dialysis:write:dialysis")
  @Transactional
  fun assignSession(
    @PathVariable id: UUID,
    @RequestBody dto: DialysisSessionAssignDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisSessionView> = ApiResponse.ok(dialysisService.assignSession(id, dto, principal.userId, principal.hospitalId))

  @PatchMapping("/sessions/{id}/status")
  @RequiresPermission("dialysis:write:dialysis")
  @Transactional
  fun updateSessionStatus(
    @PathVariable id: UUID,
    @RequestBody dto: DialysisSessionStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisSessionView> = ApiResponse.ok(dialysisService.updateSessionStatus(id, dto, principal.userId, principal.hospitalId))

  // -- pre/post vitals & weight --

  @PostMapping("/sessions/{id}/vitals")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysis:write:dialysis")
  @Transactional
  fun addVitals(
    @PathVariable id: UUID,
    @RequestBody dto: DialysisVitalsCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisVitalsView> = ApiResponse.ok(dialysisService.addVitals(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/sessions/{id}/vitals")
  @RequiresPermission("dialysis:read:dialysis")
  @Transactional(readOnly = true)
  fun listVitals(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisVitalsView>> = ApiResponse.ok(dialysisService.listVitals(id, principal.hospitalId))

  // -- dialysis prescription --

  @PostMapping("/sessions/{id}/prescription")
  @RequiresPermission("dialysis:write:dialysis")
  @Transactional
  fun savePrescription(
    @PathVariable id: UUID,
    @RequestBody dto: DialysisPrescriptionDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPrescriptionView> = ApiResponse.ok(dialysisService.savePrescription(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/sessions/{id}/prescription")
  @RequiresPermission("dialysis:read:dialysis")
  @Transactional(readOnly = true)
  fun getPrescription(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisPrescriptionView> = ApiResponse.ok(dialysisService.getPrescription(id, principal.hospitalId))

  // -- medications during session --

  @PostMapping("/sessions/{id}/medications")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysis:write:dialysis")
  @Transactional
  fun addMedication(
    @PathVariable id: UUID,
    @RequestBody dto: DialysisMedicationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisMedicationView> = ApiResponse.ok(dialysisService.addMedication(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/sessions/{id}/medications")
  @RequiresPermission("dialysis:read:dialysis")
  @Transactional(readOnly = true)
  fun listMedications(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisMedicationView>> = ApiResponse.ok(dialysisService.listMedications(id, principal.hospitalId))

  // -- complications --

  @PostMapping("/sessions/{id}/complications")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysis:write:dialysis")
  @Transactional
  fun addComplication(
    @PathVariable id: UUID,
    @RequestBody dto: DialysisComplicationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisComplicationView> = ApiResponse.ok(dialysisService.addComplication(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/sessions/{id}/complications")
  @RequiresPermission("dialysis:read:dialysis")
  @Transactional(readOnly = true)
  fun listComplications(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisComplicationView>> = ApiResponse.ok(dialysisService.listComplications(id, principal.hospitalId))

  // -- consumables / billing --

  @PostMapping("/sessions/{id}/consumables")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysis:write:dialysis")
  @Transactional
  fun addConsumable(
    @PathVariable id: UUID,
    @RequestBody dto: DialysisConsumableCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DialysisConsumableView> = ApiResponse.ok(dialysisService.addConsumable(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/sessions/{id}/consumables")
  @RequiresPermission("dialysis:read:dialysis")
  @Transactional(readOnly = true)
  fun listConsumables(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DialysisConsumableView>> = ApiResponse.ok(dialysisService.listConsumables(id, principal.hospitalId))
}
