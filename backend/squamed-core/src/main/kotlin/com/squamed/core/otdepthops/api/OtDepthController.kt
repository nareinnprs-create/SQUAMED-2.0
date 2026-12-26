package com.squamed.core.otdepthops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.otdepthops.service.OtDepthService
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
@RequestMapping("/api/v1/ot-depth")
class OtDepthController(
  private val service: OtDepthService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/schedules")
  @RequiresPermission("otdepthops:read:case")
  @Transactional(readOnly = true)
  fun schedules(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtDepthScheduleDto>> = ApiResponse.ok(service.schedules(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/schedules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otdepthops:write:case")
  @Transactional
  fun createSchedule(
    @RequestBody req: OtDepthScheduleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtDepthScheduleDto> = ApiResponse.ok(service.createSchedule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/schedules/{id}/status")
  @RequiresPermission("otdepthops:write:case")
  @Transactional
  fun updateScheduleStatus(
    @PathVariable id: UUID,
    @RequestBody req: OtDepthStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtDepthScheduleDto> = ApiResponse.ok(service.updateScheduleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/pac")
  @RequiresPermission("otdepthops:read:case")
  @Transactional(readOnly = true)
  fun pacAssessments(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtDepthPacDto>> = ApiResponse.ok(service.pacAssessments(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/pac")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otdepthops:write:case")
  @Transactional
  fun createPac(
    @RequestBody req: OtDepthPacRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtDepthPacDto> = ApiResponse.ok(service.createPac(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pac/{id}/status")
  @RequiresPermission("otdepthops:write:case")
  @Transactional
  fun updatePacStatus(
    @PathVariable id: UUID,
    @RequestBody req: OtDepthPacStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtDepthPacDto> = ApiResponse.ok(service.updatePacStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/checklists")
  @RequiresPermission("otdepthops:read:case")
  @Transactional(readOnly = true)
  fun checklists(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtDepthChecklistDto>> = ApiResponse.ok(service.checklists(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/checklists")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otdepthops:write:case")
  @Transactional
  fun createChecklist(
    @RequestBody req: OtDepthChecklistRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtDepthChecklistDto> = ApiResponse.ok(service.createChecklist(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/checklists/{id}/status")
  @RequiresPermission("otdepthops:write:case")
  @Transactional
  fun updateChecklistStatus(
    @PathVariable id: UUID,
    @RequestBody req: OtDepthChecklistStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtDepthChecklistDto> = ApiResponse.ok(service.updateChecklistStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/anesthesia")
  @RequiresPermission("otdepthops:read:case")
  @Transactional(readOnly = true)
  fun anesthesiaRecords(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtDepthAnesthesiaDto>> = ApiResponse.ok(service.anesthesiaRecords(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/anesthesia")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otdepthops:write:case")
  @Transactional
  fun createAnesthesia(
    @RequestBody req: OtDepthAnesthesiaRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtDepthAnesthesiaDto> = ApiResponse.ok(service.createAnesthesia(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/anesthesia/{id}/status")
  @RequiresPermission("otdepthops:write:case")
  @Transactional
  fun updateAnesthesiaStatus(
    @PathVariable id: UUID,
    @RequestBody req: OtDepthAnesthesiaStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtDepthAnesthesiaDto> = ApiResponse.ok(service.updateAnesthesiaStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/pacu")
  @RequiresPermission("otdepthops:read:case")
  @Transactional(readOnly = true)
  fun pacuRecords(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtDepthPacuDto>> = ApiResponse.ok(service.pacuRecords(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/pacu")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otdepthops:write:case")
  @Transactional
  fun createPacu(
    @RequestBody req: OtDepthPacuRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtDepthPacuDto> = ApiResponse.ok(service.createPacu(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pacu/{id}/status")
  @RequiresPermission("otdepthops:write:case")
  @Transactional
  fun updatePacuStatus(
    @PathVariable id: UUID,
    @RequestBody req: OtDepthPacuStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtDepthPacuDto> = ApiResponse.ok(service.updatePacuStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/implants")
  @RequiresPermission("otdepthops:read:case")
  @Transactional(readOnly = true)
  fun implants(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtDepthImplantDto>> = ApiResponse.ok(service.implants(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/implants")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otdepthops:write:case")
  @Transactional
  fun createImplant(
    @RequestBody req: OtDepthImplantRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtDepthImplantDto> = ApiResponse.ok(service.createImplant(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/implants/{id}/status")
  @RequiresPermission("otdepthops:write:case")
  @Transactional
  fun updateImplantStatus(
    @PathVariable id: UUID,
    @RequestBody req: OtDepthStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtDepthImplantDto> = ApiResponse.ok(service.updateImplantStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/cssd-cycles")
  @RequiresPermission("otdepthops:read:case")
  @Transactional(readOnly = true)
  fun cssdCycles(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtDepthCssdDto>> = ApiResponse.ok(service.cssdCycles(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/cssd-cycles")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otdepthops:manage:cssd")
  @Transactional
  fun createCssdCycle(
    @RequestBody req: OtDepthCssdRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtDepthCssdDto> = ApiResponse.ok(service.createCssdCycle(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cssd-cycles/{id}/status")
  @RequiresPermission("otdepthops:manage:cssd")
  @Transactional
  fun updateCssdStatus(
    @PathVariable id: UUID,
    @RequestBody req: OtDepthCssdStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtDepthCssdDto> = ApiResponse.ok(service.updateCssdStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("otdepthops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
