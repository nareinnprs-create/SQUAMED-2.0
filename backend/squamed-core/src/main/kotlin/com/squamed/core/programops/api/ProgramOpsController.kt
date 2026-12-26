package com.squamed.core.programops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.programops.service.ProgramOpsService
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
@RequestMapping("/api/v1/program-ops")
class ProgramOpsController(
  private val service: ProgramOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/immunizations")
  @RequiresPermission("programops:read:case")
  @Transactional(readOnly = true)
  fun listImmunizations(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "vaccineCode", required = false) vaccineCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImmunizationView>> = ApiResponse.ok(service.listImmunizations(patientId, status, vaccineCode, principal.hospitalId))

  @PostMapping("/immunizations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programops:write:case")
  @Transactional
  fun createImmunization(
    @RequestBody dto: ImmunizationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImmunizationView> =
    ApiResponse.ok(
      service.createImmunization(
        dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)),
        principal.userId,
      ),
    )

  @PatchMapping("/immunizations/{id}/status")
  @RequiresPermission("programops:write:case")
  @Transactional
  fun updateImmunizationStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ImmunizationStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImmunizationView> = ApiResponse.ok(service.updateImmunizationStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/followups")
  @RequiresPermission("programops:read:case")
  @Transactional(readOnly = true)
  fun listFollowups(
    @RequestParam(name = "programCode", required = false) programCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FollowupView>> = ApiResponse.ok(service.listFollowups(programCode, status, patientId, principal.hospitalId))

  @PostMapping("/followups")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programops:write:case")
  @Transactional
  fun createFollowup(
    @RequestBody dto: FollowupCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FollowupView> =
    ApiResponse.ok(
      service.createFollowup(
        dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)),
        principal.userId,
      ),
    )

  @PatchMapping("/followups/{id}/status")
  @RequiresPermission("programops:write:case")
  @Transactional
  fun updateFollowupStatus(
    @PathVariable id: UUID,
    @RequestBody dto: FollowupStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FollowupView> = ApiResponse.ok(service.updateFollowupStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/ntep")
  @RequiresPermission("programops:read:case")
  @Transactional(readOnly = true)
  fun listNtep(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NtepView>> = ApiResponse.ok(service.listNtep(status, patientId, principal.hospitalId))

  @PostMapping("/ntep")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programops:write:case")
  @Transactional
  fun createNtep(
    @RequestBody dto: NtepCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NtepView> =
    ApiResponse.ok(
      service.createNtep(
        dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)),
        principal.userId,
      ),
    )

  @PatchMapping("/ntep/{id}/status")
  @RequiresPermission("programops:write:case")
  @Transactional
  fun updateNtepStatus(
    @PathVariable id: UUID,
    @RequestBody dto: NtepStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NtepView> = ApiResponse.ok(service.updateNtepStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/ncd")
  @RequiresPermission("programops:read:case")
  @Transactional(readOnly = true)
  fun listNcd(
    @RequestParam(name = "condition", required = false) condition: String?,
    @RequestParam(name = "riskLevel", required = false) riskLevel: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NcdView>> = ApiResponse.ok(service.listNcd(condition, riskLevel, patientId, principal.hospitalId))

  @PostMapping("/ncd")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programops:write:case")
  @Transactional
  fun createNcd(
    @RequestBody dto: NcdCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NcdView> =
    ApiResponse.ok(
      service.createNcd(
        dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)),
        principal.userId,
      ),
    )

  @PatchMapping("/ncd/{id}/status")
  @RequiresPermission("programops:write:case")
  @Transactional
  fun updateNcdStatus(
    @PathVariable id: UUID,
    @RequestBody dto: NcdStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NcdView> = ApiResponse.ok(service.updateNcdStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/tele-manas")
  @RequiresPermission("programops:read:case")
  @Transactional(readOnly = true)
  fun listTeleManas(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TeleManasView>> = ApiResponse.ok(service.listTeleManas(status, patientId, principal.hospitalId))

  @PostMapping("/tele-manas")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programops:write:case")
  @Transactional
  fun createTeleManas(
    @RequestBody dto: TeleManasCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TeleManasView> =
    ApiResponse.ok(
      service.createTeleManas(
        dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)),
        principal.userId,
      ),
    )

  @PatchMapping("/tele-manas/{id}/status")
  @RequiresPermission("programops:write:case")
  @Transactional
  fun updateTeleManasStatus(
    @PathVariable id: UUID,
    @RequestBody dto: TeleManasStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TeleManasView> = ApiResponse.ok(service.updateTeleManasStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/sickle-thal")
  @RequiresPermission("programops:read:case")
  @Transactional(readOnly = true)
  fun listSickleThal(
    @RequestParam(name = "condition", required = false) condition: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SickleThalView>> = ApiResponse.ok(service.listSickleThal(condition, status, patientId, principal.hospitalId))

  @PostMapping("/sickle-thal")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programops:write:case")
  @Transactional
  fun createSickleThal(
    @RequestBody dto: SickleThalCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SickleThalView> =
    ApiResponse.ok(
      service.createSickleThal(
        dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)),
        principal.userId,
      ),
    )

  @PatchMapping("/sickle-thal/{id}/status")
  @RequiresPermission("programops:write:case")
  @Transactional
  fun updateSickleThalStatus(
    @PathVariable id: UUID,
    @RequestBody dto: SickleThalStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SickleThalView> = ApiResponse.ok(service.updateSickleThalStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/summary")
  @RequiresPermission("programops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgramOpsSummaryView> = ApiResponse.ok(service.summary(principal.hospitalId))
}
