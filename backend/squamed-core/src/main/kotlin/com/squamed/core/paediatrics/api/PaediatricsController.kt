package com.squamed.core.paediatrics.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.paediatrics.service.PaediatricsService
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
@RequestMapping("/api/v1/paediatrics")
class PaediatricsController(
  private val paediatricsService: PaediatricsService,
  private val tenantResolver: TenantResolver,
) {
  // --- Paediatric OPD --------------------------------------------------------

  @PostMapping("/opd-visits")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("paediatrics:write:paediatrics")
  @Transactional
  fun createOpdVisit(
    @RequestBody dto: PaediatricOpdVisitCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaediatricOpdVisitView> =
    ApiResponse.ok(paediatricsService.createOpdVisit(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/opd-visits")
  @RequiresPermission("paediatrics:read:paediatrics")
  @Transactional(readOnly = true)
  fun listOpdVisits(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PaediatricOpdVisitView>> = ApiResponse.ok(paediatricsService.listOpdVisits(patientId, principal.hospitalId))

  // --- Immunisation ----------------------------------------------------------

  @PostMapping("/immunisation/schedule")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("paediatrics:write:paediatrics")
  @Transactional
  fun generateSchedule(
    @RequestBody dto: ImmunisationScheduleCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImmunisationRecordView>> =
    ApiResponse.ok(paediatricsService.generateSchedule(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/immunisation")
  @RequiresPermission("paediatrics:read:paediatrics")
  @Transactional(readOnly = true)
  fun listImmunisation(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImmunisationRecordView>> = ApiResponse.ok(paediatricsService.listImmunisation(patientId, status, principal.hospitalId))

  @GetMapping("/immunisation/due")
  @RequiresPermission("paediatrics:read:paediatrics")
  @Transactional(readOnly = true)
  fun listDueImmunisation(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImmunisationRecordView>> = ApiResponse.ok(paediatricsService.listDueImmunisation(status, principal.hospitalId))

  @PostMapping("/immunisation/{id}/administer")
  @RequiresPermission("paediatrics:write:paediatrics")
  @Transactional
  fun administer(
    @PathVariable id: UUID,
    @RequestBody dto: ImmunisationAdministerDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImmunisationRecordView> = ApiResponse.ok(paediatricsService.administer(id, dto, principal.userId, principal.hospitalId))

  // --- Paediatric admission --------------------------------------------------

  @PostMapping("/admissions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("paediatrics:write:paediatrics")
  @Transactional
  fun createAdmission(
    @RequestBody dto: PaediatricAdmissionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaediatricAdmissionView> =
    ApiResponse.ok(paediatricsService.createAdmission(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/admissions")
  @RequiresPermission("paediatrics:read:paediatrics")
  @Transactional(readOnly = true)
  fun listAdmissions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PaediatricAdmissionView>> = ApiResponse.ok(paediatricsService.listAdmissions(patientId, status, principal.hospitalId))

  @PatchMapping("/admissions/{id}/status")
  @RequiresPermission("paediatrics:write:paediatrics")
  @Transactional
  fun updateAdmissionStatus(
    @PathVariable id: UUID,
    @RequestBody dto: PaediatricAdmissionStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaediatricAdmissionView> = ApiResponse.ok(paediatricsService.updateAdmissionStatus(id, dto, principal.userId, principal.hospitalId))

  // --- Newborn follow-up -----------------------------------------------------

  @PostMapping("/newborn-followups")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("paediatrics:write:paediatrics")
  @Transactional
  fun createNewbornFollowup(
    @RequestBody dto: NewbornFollowupCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NewbornFollowupView> =
    ApiResponse.ok(paediatricsService.createNewbornFollowup(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/newborn-followups")
  @RequiresPermission("paediatrics:read:paediatrics")
  @Transactional(readOnly = true)
  fun listNewbornFollowups(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NewbornFollowupView>> = ApiResponse.ok(paediatricsService.listNewbornFollowups(patientId, principal.hospitalId))
}
