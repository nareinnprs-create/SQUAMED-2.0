package com.squamed.core.infectionops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.infectionops.service.InfectionOpsService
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
@RequestMapping("/api/v1/infection-ops")
class InfectionOpsController(
  private val service: InfectionOpsService,
  private val tenantResolver: TenantResolver,
) {
  // -- HAI surveillance --

  @GetMapping("/hai")
  @RequiresPermission("infectionops:read:case")
  @Transactional(readOnly = true)
  fun listHai(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "infectionType", required = false) infectionType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HaiView>> = ApiResponse.ok(service.listHai(status, patientId, infectionType, principal.hospitalId))

  @PostMapping("/hai")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("infectionops:write:case")
  @Transactional
  fun createHai(
    @RequestBody dto: HaiCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HaiView> = ApiResponse.ok(service.createHai(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/hai/{id}/status")
  @RequiresPermission("infectionops:write:case")
  @Transactional
  fun updateHaiStatus(
    @PathVariable id: UUID,
    @RequestBody dto: HaiStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HaiView> = ApiResponse.ok(service.updateHaiStatus(id, dto, principal.userId, principal.hospitalId))

  // -- isolation precautions --

  @GetMapping("/isolation")
  @RequiresPermission("infectionops:read:case")
  @Transactional(readOnly = true)
  fun listIsolation(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IsolationView>> = ApiResponse.ok(service.listIsolation(status, patientId, principal.hospitalId))

  @PostMapping("/isolation")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("infectionops:write:case")
  @Transactional
  fun createIsolation(
    @RequestBody dto: IsolationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IsolationView> =
    ApiResponse.ok(service.createIsolation(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/isolation/{id}/status")
  @RequiresPermission("infectionops:write:case")
  @Transactional
  fun updateIsolationStatus(
    @PathVariable id: UUID,
    @RequestBody dto: IsolationStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IsolationView> = ApiResponse.ok(service.updateIsolationStatus(id, dto, principal.userId, principal.hospitalId))

  // -- AMR stewardship --

  @GetMapping("/amr")
  @RequiresPermission("infectionops:read:case")
  @Transactional(readOnly = true)
  fun listAmr(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AmrView>> = ApiResponse.ok(service.listAmr(status, patientId, principal.hospitalId))

  @PostMapping("/amr")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("infectionops:write:case")
  @Transactional
  fun createAmr(
    @RequestBody dto: AmrCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AmrView> = ApiResponse.ok(service.createAmr(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/amr/{id}/status")
  @RequiresPermission("infectionops:write:case")
  @Transactional
  fun updateAmrStatus(
    @PathVariable id: UUID,
    @RequestBody dto: AmrStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AmrView> = ApiResponse.ok(service.updateAmrStatus(id, dto, principal.userId, principal.hospitalId))

  // -- biomedical waste --

  @GetMapping("/bmw")
  @RequiresPermission("infectionops:read:case")
  @Transactional(readOnly = true)
  fun listBmw(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "category", required = false) category: String?,
    @RequestParam(name = "from", required = false) from: LocalDate?,
    @RequestParam(name = "to", required = false) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BmwView>> = ApiResponse.ok(service.listBmw(status, category, from, to, principal.hospitalId))

  @PostMapping("/bmw")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("infectionops:manage:bmw")
  @Transactional
  fun createBmw(
    @RequestBody dto: BmwCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BmwView> = ApiResponse.ok(service.createBmw(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/bmw/{id}/status")
  @RequiresPermission("infectionops:manage:bmw")
  @Transactional
  fun updateBmwStatus(
    @PathVariable id: UUID,
    @RequestBody dto: BmwStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BmwView> = ApiResponse.ok(service.updateBmwStatus(id, dto, principal.userId, principal.hospitalId))

  // -- needle-stick exposures --

  @GetMapping("/needle-stick")
  @RequiresPermission("infectionops:read:case")
  @Transactional(readOnly = true)
  fun listNeedleStick(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "department", required = false) department: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NeedleStickView>> = ApiResponse.ok(service.listNeedleStick(status, department, principal.hospitalId))

  @PostMapping("/needle-stick")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("infectionops:write:case")
  @Transactional
  fun createNeedleStick(
    @RequestBody dto: NeedleStickCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NeedleStickView> =
    ApiResponse.ok(service.createNeedleStick(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/needle-stick/{id}/status")
  @RequiresPermission("infectionops:write:case")
  @Transactional
  fun updateNeedleStickStatus(
    @PathVariable id: UUID,
    @RequestBody dto: NeedleStickStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NeedleStickView> = ApiResponse.ok(service.updateNeedleStickStatus(id, dto, principal.userId, principal.hospitalId))

  // -- disinfection audits --

  @GetMapping("/disinfection-audits")
  @RequiresPermission("infectionops:read:case")
  @Transactional(readOnly = true)
  fun listAudits(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "area", required = false) area: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DisinfectionAuditView>> = ApiResponse.ok(service.listAudits(status, area, principal.hospitalId))

  @PostMapping("/disinfection-audits")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("infectionops:write:case")
  @Transactional
  fun createAudit(
    @RequestBody dto: DisinfectionAuditCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DisinfectionAuditView> =
    ApiResponse.ok(service.createAudit(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/disinfection-audits/{id}/status")
  @RequiresPermission("infectionops:write:case")
  @Transactional
  fun updateAuditStatus(
    @PathVariable id: UUID,
    @RequestBody dto: DisinfectionAuditStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DisinfectionAuditView> = ApiResponse.ok(service.updateAuditStatus(id, dto, principal.userId, principal.hospitalId))

  // -- summary --

  @GetMapping("/summary")
  @RequiresPermission("infectionops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InfectionOpsSummaryView> = ApiResponse.ok(service.summary(principal.hospitalId))
}
