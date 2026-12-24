package com.squamed.core.publichealth.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.publichealth.service.PublicHealthService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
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
@RequestMapping("/api/v1/public-health")
class PublicHealthController(
  private val service: PublicHealthService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID = tenantResolver.pinOrDefault(principal, null)

  @GetMapping("/diseases")
  @RequiresPermission("publichealth:read:case")
  fun diseases(): ApiResponse<List<DiseaseMasterView>> = ApiResponse.ok(service.listDiseases())

  @GetMapping("/cases")
  @RequiresPermission("publichealth:read:case")
  fun cases(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "diseaseCode", required = false) diseaseCode: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NotifiableCaseView>> = ApiResponse.ok(service.listCases(hospitalId(principal), status, diseaseCode, patientId))

  @PostMapping("/cases")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("publichealth:write:case")
  fun createCase(
    @RequestBody dto: CreateNotifiableCaseDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NotifiableCaseView> = ApiResponse.ok(service.createCase(hospitalId(principal), dto, principal.userId))

  @GetMapping("/cases/summary")
  @RequiresPermission("publichealth:read:case")
  fun caseSummary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CaseSummaryView> = ApiResponse.ok(service.caseSummary(hospitalId(principal)))

  @PatchMapping("/cases/{id}/notify")
  @RequiresPermission("publichealth:write:case")
  fun notifyCase(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: NotifyCaseDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NotifiableCaseView> = ApiResponse.ok(service.notifyCase(id, hospitalId(principal), dto ?: NotifyCaseDto(), principal.userId))

  @PatchMapping("/cases/{id}/status")
  @RequiresPermission("publichealth:write:case")
  fun updateCaseStatus(
    @PathVariable id: UUID,
    @RequestBody dto: UpdateCaseStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NotifiableCaseView> = ApiResponse.ok(service.updateCaseStatus(id, hospitalId(principal), dto, principal.userId))

  @GetMapping("/outbreaks")
  @RequiresPermission("publichealth:read:case")
  fun outbreaks(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OutbreakAlertView>> = ApiResponse.ok(service.listOutbreaks(hospitalId(principal), status))

  @PostMapping("/outbreaks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("publichealth:write:case")
  fun createOutbreak(
    @RequestBody dto: CreateOutbreakDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OutbreakAlertView> = ApiResponse.ok(service.createOutbreak(hospitalId(principal), dto, principal.userId))

  @PostMapping("/outbreaks/{id}/close")
  @RequiresPermission("publichealth:write:case")
  fun closeOutbreak(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: CloseOutbreakDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OutbreakAlertView> = ApiResponse.ok(service.closeOutbreak(id, hospitalId(principal), dto, principal.userId))

  @GetMapping("/programs")
  @RequiresPermission("publichealth:read:case")
  fun programs(): ApiResponse<List<ProgramMasterView>> = ApiResponse.ok(service.listPrograms())

  @GetMapping("/enrollments")
  @RequiresPermission("publichealth:read:case")
  fun enrollments(
    @RequestParam(name = "programCode", required = false) programCode: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProgramEnrollmentView>> = ApiResponse.ok(service.listEnrollments(hospitalId(principal), programCode, patientId, status))

  @PostMapping("/enrollments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("publichealth:manage:program")
  fun enroll(
    @RequestBody dto: EnrollProgramDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgramEnrollmentView> = ApiResponse.ok(service.enroll(hospitalId(principal), dto, principal.userId))

  @PatchMapping("/enrollments/{id}/status")
  @RequiresPermission("publichealth:manage:program")
  fun updateEnrollmentStatus(
    @PathVariable id: UUID,
    @RequestBody dto: UpdateEnrollmentStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgramEnrollmentView> = ApiResponse.ok(service.updateEnrollmentStatus(id, hospitalId(principal), dto, principal.userId))
}
