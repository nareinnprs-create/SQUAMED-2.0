package com.squamed.core.facilitiesops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.facilitiesops.service.FacilitiesOpsService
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
@RequestMapping("/api/v1/facilities-ops")
class FacilitiesOpsController(
  private val service: FacilitiesOpsService,
  private val tenantResolver: TenantResolver,
) {
  // --- Laundry -------------------------------------------------------------
  @GetMapping("/laundry")
  @RequiresPermission("facilitiesops:read:case")
  @Transactional(readOnly = true)
  fun laundryBatches(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LaundryBatchDto>> = ApiResponse.ok(service.laundryBatches(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/laundry")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("facilitiesops:write:case")
  @Transactional
  fun createLaundryBatch(
    @RequestBody req: LaundryBatchRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LaundryBatchDto> = ApiResponse.ok(service.createLaundryBatch(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/laundry/{id}/status")
  @RequiresPermission("facilitiesops:write:case")
  @Transactional
  fun updateLaundryStatus(
    @PathVariable id: UUID,
    @RequestBody req: LaundryStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LaundryBatchDto> = ApiResponse.ok(service.updateLaundryStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Engineering ---------------------------------------------------------
  @GetMapping("/engineering")
  @RequiresPermission("facilitiesops:read:case")
  @Transactional(readOnly = true)
  fun workOrders(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "category", required = false) category: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EngineeringWorkOrderDto>> = ApiResponse.ok(service.workOrders(tenantResolver.pinOrDefault(principal, null), status, category))

  @PostMapping("/engineering")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("facilitiesops:write:case")
  @Transactional
  fun createWorkOrder(
    @RequestBody req: EngineeringWorkOrderRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EngineeringWorkOrderDto> = ApiResponse.ok(service.createWorkOrder(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/engineering/{id}/status")
  @RequiresPermission("facilitiesops:write:case")
  @Transactional
  fun updateWorkOrderStatus(
    @PathVariable id: UUID,
    @RequestBody req: EngineeringStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EngineeringWorkOrderDto> = ApiResponse.ok(service.updateWorkOrderStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Medical gas ---------------------------------------------------------
  @GetMapping("/medical-gas")
  @RequiresPermission("facilitiesops:read:case")
  @Transactional(readOnly = true)
  fun gasChecks(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "gasType", required = false) gasType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MedicalGasCheckDto>> = ApiResponse.ok(service.gasChecks(tenantResolver.pinOrDefault(principal, null), status, gasType))

  @PostMapping("/medical-gas")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("facilitiesops:write:case")
  @Transactional
  fun createGasCheck(
    @RequestBody req: MedicalGasCheckRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MedicalGasCheckDto> = ApiResponse.ok(service.createGasCheck(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/medical-gas/{id}/status")
  @RequiresPermission("facilitiesops:write:case")
  @Transactional
  fun updateGasStatus(
    @PathVariable id: UUID,
    @RequestBody req: MedicalGasStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MedicalGasCheckDto> = ApiResponse.ok(service.updateGasStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Fire safety ---------------------------------------------------------
  @GetMapping("/fire-drills")
  @RequiresPermission("facilitiesops:read:case")
  @Transactional(readOnly = true)
  fun fireDrills(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FireSafetyDrillDto>> = ApiResponse.ok(service.fireDrills(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/fire-drills")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("facilitiesops:manage:fire")
  @Transactional
  fun createFireDrill(
    @RequestBody req: FireSafetyDrillRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FireSafetyDrillDto> = ApiResponse.ok(service.createFireDrill(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/fire-drills/{id}/status")
  @RequiresPermission("facilitiesops:manage:fire")
  @Transactional
  fun updateFireDrillStatus(
    @PathVariable id: UUID,
    @RequestBody req: FireDrillStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FireSafetyDrillDto> = ApiResponse.ok(service.updateFireDrillStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Gate passes ---------------------------------------------------------
  @GetMapping("/gate-passes")
  @RequiresPermission("facilitiesops:read:case")
  @Transactional(readOnly = true)
  fun gatePasses(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "passType", required = false) passType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<GatePassDto>> = ApiResponse.ok(service.gatePasses(tenantResolver.pinOrDefault(principal, null), status, passType))

  @PostMapping("/gate-passes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("facilitiesops:write:case")
  @Transactional
  fun createGatePass(
    @RequestBody req: GatePassRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<GatePassDto> = ApiResponse.ok(service.createGatePass(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/gate-passes/{id}/status")
  @RequiresPermission("facilitiesops:write:case")
  @Transactional
  fun updateGatePassStatus(
    @PathVariable id: UUID,
    @RequestBody req: GatePassStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<GatePassDto> = ApiResponse.ok(service.updateGatePassStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Helpdesk ------------------------------------------------------------
  @GetMapping("/helpdesk")
  @RequiresPermission("facilitiesops:read:case")
  @Transactional(readOnly = true)
  fun helpdeskTickets(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "category", required = false) category: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HelpdeskTicketDto>> = ApiResponse.ok(service.helpdeskTickets(tenantResolver.pinOrDefault(principal, null), status, category))

  @PostMapping("/helpdesk")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("facilitiesops:write:case")
  @Transactional
  fun createHelpdeskTicket(
    @RequestBody req: HelpdeskTicketRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HelpdeskTicketDto> = ApiResponse.ok(service.createHelpdeskTicket(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/helpdesk/{id}/status")
  @RequiresPermission("facilitiesops:write:case")
  @Transactional
  fun updateHelpdeskStatus(
    @PathVariable id: UUID,
    @RequestBody req: HelpdeskStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HelpdeskTicketDto> = ApiResponse.ok(service.updateHelpdeskStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Call centre ---------------------------------------------------------
  @GetMapping("/call-centre")
  @RequiresPermission("facilitiesops:read:case")
  @Transactional(readOnly = true)
  fun callLogs(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "callType", required = false) callType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CallCentreLogDto>> = ApiResponse.ok(service.callLogs(tenantResolver.pinOrDefault(principal, null), status, callType))

  @PostMapping("/call-centre")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("facilitiesops:write:case")
  @Transactional
  fun createCallLog(
    @RequestBody req: CallCentreLogRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CallCentreLogDto> = ApiResponse.ok(service.createCallLog(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/call-centre/{id}/status")
  @RequiresPermission("facilitiesops:write:case")
  @Transactional
  fun updateCallStatus(
    @PathVariable id: UUID,
    @RequestBody req: CallCentreStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CallCentreLogDto> = ApiResponse.ok(service.updateCallStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("facilitiesops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
