package com.squamed.core.pharmacy.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.pharmacy.service.PharmacyDepthService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/pharmacy")
class PharmacyDepthController(
  private val service: PharmacyDepthService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/ipd-orders")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun ipdOrders(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "admissionId", required = false) admissionId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IpdMedicationOrderView>> = ApiResponse.ok(service.ipdOrders(tenantResolver.pinOrDefault(principal, null), status, admissionId))

  @PostMapping("/ipd-orders")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun createIpdOrder(
    @RequestBody dto: IpdMedicationOrderCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdMedicationOrderView> = ApiResponse.ok(service.createIpdOrder(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/ipd-orders/{id}/verify")
  @RequiresPermission("pharmacy:dispense:prescription")
  @Transactional
  fun verifyIpdOrder(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdMedicationOrderView> = ApiResponse.ok(service.verifyIpdOrder(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/ipd-orders/{id}/dispense")
  @RequiresPermission("pharmacy:dispense:prescription")
  @Transactional
  fun dispenseIpdOrder(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdMedicationOrderView> = ApiResponse.ok(service.dispenseIpdOrder(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/ipd-orders/{id}/bill")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun billIpdOrder(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdMedicationOrderView> = ApiResponse.ok(service.billIpdOrder(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/ipd-orders/{id}/cancel")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun cancelIpdOrder(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdMedicationOrderView> = ApiResponse.ok(service.cancelIpdOrder(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/iv-admixtures")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun ivAdmixtures(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IvAdmixtureView>> = ApiResponse.ok(service.ivAdmixtures(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/iv-admixtures")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun createIvAdmixture(
    @RequestBody dto: IvAdmixtureCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IvAdmixtureView> = ApiResponse.ok(service.createIvAdmixture(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/iv-admixtures/{id}/check")
  @RequiresPermission("pharmacy:dispense:prescription")
  @Transactional
  fun checkIvAdmixture(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IvAdmixtureView> = ApiResponse.ok(service.checkIvAdmixture(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/iv-admixtures/{id}/dispense")
  @RequiresPermission("pharmacy:dispense:prescription")
  @Transactional
  fun dispenseIvAdmixture(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IvAdmixtureView> = ApiResponse.ok(service.dispenseIvAdmixture(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/ndps-register")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun ndpsEntries(
    @RequestParam(name = "drugName", required = false) drugName: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NdpsRegisterView>> = ApiResponse.ok(service.ndpsEntries(tenantResolver.pinOrDefault(principal, null), drugName))

  @PostMapping("/ndps-register")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun addNdpsEntry(
    @RequestBody dto: NdpsEntryCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NdpsRegisterView> = ApiResponse.ok(service.addNdpsEntry(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/cold-chain")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun coldChainLogs(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ColdChainView>> = ApiResponse.ok(service.coldChainLogs(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/cold-chain")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun addColdChainLog(
    @RequestBody dto: ColdChainCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ColdChainView> = ApiResponse.ok(service.addColdChainLog(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/auto-reorder/rules")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun autoReorderRules(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AutoReorderRuleView>> = ApiResponse.ok(service.autoReorderRules(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/auto-reorder/rules")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun createAutoReorderRule(
    @RequestBody dto: AutoReorderRuleDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AutoReorderRuleView> = ApiResponse.ok(service.createAutoReorderRule(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/auto-reorder/rules/{id}/toggle")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun toggleAutoReorderRule(
    @PathVariable id: UUID,
    @RequestParam(name = "enabled") enabled: Boolean,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AutoReorderRuleView> =
    ApiResponse.ok(service.setAutoReorderRuleEnabled(id, tenantResolver.pinOrDefault(principal, null), enabled, principal.userId))

  @PostMapping("/auto-reorder/run")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun runAutoReorder(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReorderProposalView>> = ApiResponse.ok(service.runAutoReorder(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/substitution-rules")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun substitutionRules(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SubstitutionRuleView>> = ApiResponse.ok(service.substitutionRules(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/substitution-rules")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun createSubstitutionRule(
    @RequestBody dto: SubstitutionRuleDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SubstitutionRuleView> = ApiResponse.ok(service.createSubstitutionRule(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/substitution-rules/{id}/approve")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun approveSubstitutionRule(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SubstitutionRuleView> = ApiResponse.ok(service.approveSubstitutionRule(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/substitution-rules/{id}/toggle")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun toggleSubstitutionRule(
    @PathVariable id: UUID,
    @RequestParam(name = "active") active: Boolean,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SubstitutionRuleView> =
    ApiResponse.ok(service.setSubstitutionRuleActive(id, tenantResolver.pinOrDefault(principal, null), active, principal.userId))

  @GetMapping("/prescription-audits")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun audits(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PrescriptionAuditView>> = ApiResponse.ok(service.audits(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/prescription-audits")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun createAudit(
    @RequestBody dto: PrescriptionAuditCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrescriptionAuditView> = ApiResponse.ok(service.createAudit(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/prescription-audits/{id}/resolve")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun resolveAudit(
    @PathVariable id: UUID,
    @RequestBody dto: PrescriptionAuditResolveDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrescriptionAuditView> = ApiResponse.ok(service.resolveAudit(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))
}
