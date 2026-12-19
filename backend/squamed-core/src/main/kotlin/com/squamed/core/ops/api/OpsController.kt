package com.squamed.core.ops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.ops.service.CssdService
import com.squamed.core.ops.service.EdService
import com.squamed.core.ops.service.FacilitiesService
import com.squamed.core.ops.service.ProcurementService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/ops")
class OpsController(
  private val procurementService: ProcurementService,
  private val cssdService: CssdService,
  private val facilitiesService: FacilitiesService,
  private val edService: EdService,
  private val tenantResolver: TenantResolver,
) {
  // ---- procurement ----
  @PostMapping("/procurement/requisitions")
  @RequiresPermission("ops:write:procurement")
  fun createRequisition(
    @RequestBody dto: RequisitionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RequisitionView> = ApiResponse.ok(procurementService.createRequisition(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/procurement/requisitions/{id}/status")
  @RequiresPermission("ops:write:procurement")
  fun transitionRequisition(
    @PathVariable id: UUID,
    @RequestBody dto: OpsStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RequisitionView> =
    ApiResponse.ok(procurementService.transitionRequisition(id, tenantResolver.pinOrDefault(principal, null), dto.status, principal.userId))

  @PostMapping("/procurement/requisitions/{id}/order")
  @RequiresPermission("ops:write:procurement")
  fun order(
    @PathVariable id: UUID,
    @RequestBody dto: OrderCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OrderView> = ApiResponse.ok(procurementService.order(id, tenantResolver.pinOrDefault(principal, null), dto.vendorId, principal.userId))

  @PostMapping("/procurement/orders/{id}/receive")
  @RequiresPermission("ops:write:procurement")
  fun receive(
    @PathVariable id: UUID,
    @RequestBody dto: ReceiptCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReceiptView> = ApiResponse.ok(procurementService.receive(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/procurement/requisitions")
  @RequiresPermission("ops:read:ops")
  fun requisitions(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RequisitionView>> = ApiResponse.ok(procurementService.requisitions(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/procurement/orders")
  @RequiresPermission("ops:read:ops")
  fun orders(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OrderView>> = ApiResponse.ok(procurementService.orders(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/procurement/orders/{id}")
  @RequiresPermission("ops:read:ops")
  fun order(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OrderView> = ApiResponse.ok(procurementService.order(id, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/procurement/receipts/{id}")
  @RequiresPermission("ops:read:ops")
  fun receipt(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReceiptView> = ApiResponse.ok(procurementService.receipt(id, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/procurement/stock")
  @RequiresPermission("ops:read:ops")
  fun stock(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StockView>> = ApiResponse.ok(procurementService.stock(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/procurement/vendors/performance")
  @RequiresPermission("ops:read:ops")
  fun vendorPerformance(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorPerformanceView>> = ApiResponse.ok(procurementService.vendorPerformance(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/procurement/vendors")
  @RequiresPermission("ops:read:ops")
  fun vendors(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProcurementVendorDto>> = ApiResponse.ok(procurementService.vendors(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/procurement/vendors")
  @RequiresPermission("ops:write:procurement")
  fun createVendor(
    @RequestBody dto: ProcurementVendorCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProcurementVendorDto> = ApiResponse.ok(procurementService.createVendor(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PutMapping("/procurement/vendors/{id}")
  @RequiresPermission("ops:write:procurement")
  fun updateVendor(
    @PathVariable id: UUID,
    @RequestBody dto: ProcurementVendorCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProcurementVendorDto> =
    ApiResponse.ok(procurementService.updateVendor(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/procurement/receipts")
  @RequiresPermission("ops:read:ops")
  fun receipts(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReceiptView>> = ApiResponse.ok(procurementService.receipts(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/procurement/vendor-payments")
  @RequiresPermission("ops:read:ops")
  fun vendorPayments(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorPaymentView>> = ApiResponse.ok(procurementService.vendorPayments(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/procurement/vendor-payments")
  @RequiresPermission("ops:write:procurement")
  fun createVendorPayment(
    @RequestBody dto: VendorPaymentCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorPaymentView> =
    ApiResponse.ok(procurementService.createVendorPayment(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // ---- CSSD ----
  @PostMapping("/cssd/trays")
  @RequiresPermission("ops:write:cssd")
  fun createTray(
    @RequestBody dto: TrayCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TrayView> = ApiResponse.ok(cssdService.createTray(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/cssd/trays")
  @RequiresPermission("ops:read:ops")
  fun trays(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TrayView>> = ApiResponse.ok(cssdService.trays(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/cssd/trays/{id}/cycles")
  @RequiresPermission("ops:write:cssd")
  fun startCycle(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CycleView> = ApiResponse.ok(cssdService.startCycle(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/cssd/cycles/{id}/complete")
  @RequiresPermission("ops:write:cssd")
  fun completeCycle(
    @PathVariable id: UUID,
    @RequestBody dto: CycleCompleteDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CycleView> = ApiResponse.ok(cssdService.completeCycle(id, tenantResolver.pinOrDefault(principal, null), dto.result, principal.userId))

  @PostMapping("/cssd/trays/{id}/issue")
  @RequiresPermission("ops:write:cssd")
  fun issueTray(
    @PathVariable id: UUID,
    @RequestBody dto: IssueCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IssueView> = ApiResponse.ok(cssdService.issue(id, tenantResolver.pinOrDefault(principal, null), dto.surgeryScheduleId, principal.userId))

  @PostMapping("/cssd/trays/{id}/return")
  @RequiresPermission("ops:write:cssd")
  fun returnTray(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IssueView> = ApiResponse.ok(cssdService.returnTray(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/cssd/traceability")
  @RequiresPermission("ops:read:ops")
  fun traceability(
    @RequestParam(name = "trayId") trayId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TraceabilityView> = ApiResponse.ok(cssdService.traceability(trayId, tenantResolver.pinOrDefault(principal, null)))

  // ---- facilities ----
  @PostMapping("/facilities/assets")
  @RequiresPermission("ops:write:facilities")
  fun createAsset(
    @RequestBody dto: AssetCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AssetView> = ApiResponse.ok(facilitiesService.createAsset(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/facilities/assets")
  @RequiresPermission("ops:read:ops")
  fun assets(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AssetView>> = ApiResponse.ok(facilitiesService.assets(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/facilities/work-orders")
  @RequiresPermission("ops:write:facilities")
  fun openWorkOrder(
    @RequestBody dto: WorkOrderCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkOrderView> = ApiResponse.ok(facilitiesService.openWorkOrder(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/facilities/work-orders/{id}/complete")
  @RequiresPermission("ops:write:facilities")
  fun completeWorkOrder(
    @PathVariable id: UUID,
    @RequestBody dto: WorkOrderCompleteDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkOrderView> =
    ApiResponse.ok(facilitiesService.completeWorkOrder(id, tenantResolver.pinOrDefault(principal, null), dto.downtimeMinutes, principal.userId))

  @GetMapping("/facilities/work-orders")
  @RequiresPermission("ops:read:ops")
  fun workOrders(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkOrderView>> = ApiResponse.ok(facilitiesService.workOrders(tenantResolver.pinOrDefault(principal, null), status))

  // ---- ED ----
  @PostMapping("/ed/encounters")
  @RequiresPermission("ops:write:ed")
  fun createEdEncounter(
    @RequestBody dto: EdEncounterCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdEncounterView> = ApiResponse.ok(edService.create(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PatchMapping("/ed/encounters/{id}/status")
  @RequiresPermission("ops:write:ed")
  fun transitionEdEncounter(
    @PathVariable id: UUID,
    @RequestBody dto: OpsStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdEncounterView> = ApiResponse.ok(edService.transition(id, tenantResolver.pinOrDefault(principal, null), dto.status, principal.userId))

  @GetMapping("/ed/encounters")
  @RequiresPermission("ops:read:ops")
  fun edEncounters(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EdEncounterView>> = ApiResponse.ok(edService.list(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/ed/dashboard")
  @RequiresPermission("ops:read:ops")
  fun edDashboard(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdDashboardView> = ApiResponse.ok(edService.dashboard(tenantResolver.pinOrDefault(principal, null)))
}

// 07.05 full ED: configurable triage scales, bays, trauma activation, mass casualty.
@RestController
@RequestMapping("/api/v1/ops/ed")
class EdConfigController(
  private val edService: com.squamed.core.ops.service.EdService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping("/triage-scales")
  @RequiresPermission("ops:write:ed")
  fun createScale(
    @RequestBody dto: TriageScaleDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TriageScaleView> = ApiResponse.ok(edService.createScale(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/triage-scales")
  @RequiresPermission("ops:read:ops")
  fun scales(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TriageScaleView>> = ApiResponse.ok(edService.scales(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/bays")
  @RequiresPermission("ops:write:ed")
  fun createBay(
    @RequestBody dto: EdBayDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdBayView> = ApiResponse.ok(edService.createBay(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/bays")
  @RequiresPermission("ops:read:ops")
  fun bays(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EdBayView>> = ApiResponse.ok(edService.bays(tenantResolver.pinOrDefault(principal, null)))

  @PutMapping("/bays/{id}")
  @RequiresPermission("ops:write:ed")
  fun updateBay(
    @PathVariable id: UUID,
    @RequestBody dto: EdBayDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdBayView> = ApiResponse.ok(edService.updateBay(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/bays/{id}/free")
  @RequiresPermission("ops:write:ed")
  fun freeBay(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdBayView> = ApiResponse.ok(edService.freeBay(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/encounters/{id}/bay")
  @RequiresPermission("ops:write:ed")
  fun assignBay(
    @PathVariable id: UUID,
    @RequestBody dto: BayAssignDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdEncounterView> = ApiResponse.ok(edService.assignBay(id, tenantResolver.pinOrDefault(principal, null), dto.bayId, principal.userId))

  @PostMapping("/encounters/{id}/trauma")
  @RequiresPermission("ops:write:ed")
  fun activateTrauma(
    @PathVariable id: UUID,
    @RequestBody dto: TraumaActivateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdEncounterView> {
    if (!dto.activate) throw IllegalArgumentException("TRAUMA_ACTIVATE_REQUIRED")
    return ApiResponse.ok(edService.activateTrauma(id, tenantResolver.pinOrDefault(principal, null), principal.userId))
  }

  @PostMapping("/mass-casualty")
  @RequiresPermission("ops:write:ed")
  fun declareMassCasualty(
    @RequestBody dto: MassCasualtyDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MassCasualtyView> = ApiResponse.ok(edService.declareMassCasualty(tenantResolver.pinOrDefault(principal, null), dto.note, principal.userId))

  @PostMapping("/mass-casualty/{id}/stand-down")
  @RequiresPermission("ops:write:ed")
  fun standDown(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MassCasualtyView> = ApiResponse.ok(edService.standDownMassCasualty(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/mass-casualty")
  @RequiresPermission("ops:read:ops")
  fun activeMassCasualties(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MassCasualtyView>> = ApiResponse.ok(edService.massCasualties(tenantResolver.pinOrDefault(principal, null)))
}
