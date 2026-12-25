package com.squamed.core.pharmacyops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.pharmacyops.service.PharmacyOpsService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/pharmacy-ops")
class PharmacyOpsController(
  private val service: PharmacyOpsService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID = tenantResolver.pinOrDefault(principal, null)

  // ---- ADR / PvPI ----
  @GetMapping("/adr")
  @RequiresPermission("pharmacyops:read:case")
  @Transactional(readOnly = true)
  fun adr(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AdrView>> = ApiResponse.ok(service.listAdr(hospitalId(principal), status, patientId))

  @PostMapping("/adr")
  @RequiresPermission("pharmacyops:write:case")
  @Transactional
  fun createAdr(
    @RequestBody dto: AdrCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdrView> = ApiResponse.ok(service.createAdr(hospitalId(principal), dto, principal.userId))

  @PatchMapping("/adr/{id}/status")
  @RequiresPermission("pharmacyops:write:case")
  @Transactional
  fun updateAdrStatus(
    @PathVariable id: UUID,
    @RequestBody dto: AdrStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdrView> = ApiResponse.ok(service.updateAdrStatus(id, hospitalId(principal), dto, principal.userId))

  // ---- Drug recalls ----
  @GetMapping("/recalls")
  @RequiresPermission("pharmacyops:read:case")
  @Transactional(readOnly = true)
  fun recalls(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "drugName", required = false) drugName: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RecallView>> = ApiResponse.ok(service.listRecalls(hospitalId(principal), status, drugName))

  @PostMapping("/recalls")
  @RequiresPermission("pharmacyops:write:case")
  @Transactional
  fun createRecall(
    @RequestBody dto: RecallCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RecallView> = ApiResponse.ok(service.createRecall(hospitalId(principal), dto, principal.userId))

  @PatchMapping("/recalls/{id}/status")
  @RequiresPermission("pharmacyops:write:case")
  @Transactional
  fun updateRecallStatus(
    @PathVariable id: UUID,
    @RequestBody dto: RecallStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RecallView> = ApiResponse.ok(service.updateRecallStatus(id, hospitalId(principal), dto, principal.userId))

  // ---- Expiry quarantine ----
  @GetMapping("/quarantine")
  @RequiresPermission("pharmacyops:read:case")
  @Transactional(readOnly = true)
  fun quarantine(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "drugName", required = false) drugName: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<QuarantineView>> = ApiResponse.ok(service.listQuarantine(hospitalId(principal), status, drugName))

  @PostMapping("/quarantine")
  @RequiresPermission("pharmacyops:write:case")
  @Transactional
  fun createQuarantine(
    @RequestBody dto: QuarantineCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<QuarantineView> = ApiResponse.ok(service.createQuarantine(hospitalId(principal), dto, principal.userId))

  @PatchMapping("/quarantine/{id}/status")
  @RequiresPermission("pharmacyops:write:case")
  @Transactional
  fun updateQuarantineStatus(
    @PathVariable id: UUID,
    @RequestBody dto: QuarantineStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<QuarantineView> = ApiResponse.ok(service.updateQuarantineStatus(id, hospitalId(principal), dto, principal.userId))

  // ---- Controlled substance audits ----
  @GetMapping("/controlled-audits")
  @RequiresPermission("pharmacyops:read:case")
  @Transactional(readOnly = true)
  fun controlledAudits(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "registerType", required = false) registerType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ControlledAuditView>> = ApiResponse.ok(service.listControlledAudits(hospitalId(principal), status, registerType))

  @PostMapping("/controlled-audits")
  @RequiresPermission("pharmacyops:write:case")
  @Transactional
  fun createControlledAudit(
    @RequestBody dto: ControlledAuditCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ControlledAuditView> = ApiResponse.ok(service.createControlledAudit(hospitalId(principal), dto, principal.userId))

  @PatchMapping("/controlled-audits/{id}/status")
  @RequiresPermission("pharmacyops:manage:regulatory")
  @Transactional
  fun updateControlledAuditStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ControlledAuditStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ControlledAuditView> = ApiResponse.ok(service.updateControlledAuditStatus(id, hospitalId(principal), dto, principal.userId))

  // ---- Generic / Jan Aushadhi substitution ----
  @GetMapping("/substitutions")
  @RequiresPermission("pharmacyops:read:case")
  @Transactional(readOnly = true)
  fun substitutions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "janAushadhi", required = false) janAushadhi: Boolean?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SubstitutionView>> = ApiResponse.ok(service.listSubstitutions(hospitalId(principal), status, janAushadhi))

  @PostMapping("/substitutions")
  @RequiresPermission("pharmacyops:write:case")
  @Transactional
  fun createSubstitution(
    @RequestBody dto: SubstitutionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SubstitutionView> = ApiResponse.ok(service.createSubstitution(hospitalId(principal), dto, principal.userId))

  @PatchMapping("/substitutions/{id}/status")
  @RequiresPermission("pharmacyops:write:case")
  @Transactional
  fun updateSubstitutionStatus(
    @PathVariable id: UUID,
    @RequestBody dto: SubstitutionStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SubstitutionView> = ApiResponse.ok(service.updateSubstitutionStatus(id, hospitalId(principal), dto, principal.userId))

  // ---- Cold chain ----
  @GetMapping("/cold-chain")
  @RequiresPermission("pharmacyops:read:case")
  @Transactional(readOnly = true)
  fun coldChain(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "location", required = false) location: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ColdChainView>> = ApiResponse.ok(service.listColdChain(hospitalId(principal), status, location))

  @PostMapping("/cold-chain")
  @RequiresPermission("pharmacyops:write:case")
  @Transactional
  fun createColdChain(
    @RequestBody dto: ColdChainCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ColdChainView> = ApiResponse.ok(service.createColdChain(hospitalId(principal), dto, principal.userId))

  // ---- Summary ----
  @GetMapping("/summary")
  @RequiresPermission("pharmacyops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyOpsSummaryView> = ApiResponse.ok(service.summary(hospitalId(principal)))
}
