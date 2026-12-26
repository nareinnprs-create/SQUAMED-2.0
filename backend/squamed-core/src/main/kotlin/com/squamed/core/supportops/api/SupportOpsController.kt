package com.squamed.core.supportops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.supportops.service.SupportOpsService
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
@RequestMapping("/api/v1/support-ops")
class SupportOpsController(
  private val service: SupportOpsService,
  private val tenantResolver: TenantResolver,
) {
  // ---- assets ----
  @GetMapping("/assets")
  @RequiresPermission("supportops:read:asset")
  @Transactional(readOnly = true)
  fun listAssets(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "category", required = false) category: String?,
    @RequestParam(name = "location", required = false) location: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BiomedicalAssetView>> = ApiResponse.ok(service.listAssets(tenantResolver.pinOrDefault(principal, null), status, category, location))

  @PostMapping("/assets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("supportops:write:asset")
  @Transactional
  fun createAsset(
    @RequestBody dto: BiomedicalAssetCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BiomedicalAssetView> = ApiResponse.ok(service.createAsset(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/assets/{id}/status")
  @RequiresPermission("supportops:write:asset")
  @Transactional
  fun updateAssetStatus(
    @PathVariable id: UUID,
    @RequestBody dto: BiomedicalAssetStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BiomedicalAssetView> = ApiResponse.ok(service.updateAssetStatus(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // ---- work orders ----
  @GetMapping("/work-orders")
  @RequiresPermission("supportops:read:asset")
  @Transactional(readOnly = true)
  fun listWorkOrders(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "priority", required = false) priority: String?,
    @RequestParam(name = "assetId", required = false) assetId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BiomedicalWorkOrderView>> =
    ApiResponse.ok(service.listWorkOrders(tenantResolver.pinOrDefault(principal, null), status, priority, assetId))

  @PostMapping("/work-orders")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("supportops:write:asset")
  @Transactional
  fun createWorkOrder(
    @RequestBody dto: BiomedicalWorkOrderCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BiomedicalWorkOrderView> =
    ApiResponse.ok(service.createWorkOrder(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/work-orders/{id}/status")
  @RequiresPermission("supportops:write:asset")
  @Transactional
  fun updateWorkOrderStatus(
    @PathVariable id: UUID,
    @RequestBody dto: BiomedicalWorkOrderStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BiomedicalWorkOrderView> =
    ApiResponse.ok(service.updateWorkOrderStatus(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // ---- housekeeping ----
  @GetMapping("/housekeeping")
  @RequiresPermission("supportops:read:asset")
  @Transactional(readOnly = true)
  fun listHousekeeping(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "area", required = false) area: String?,
    @RequestParam(name = "taskType", required = false) taskType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HousekeepingTaskView>> = ApiResponse.ok(service.listHousekeeping(tenantResolver.pinOrDefault(principal, null), status, area, taskType))

  @PostMapping("/housekeeping")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("supportops:manage:support")
  @Transactional
  fun createHousekeeping(
    @RequestBody dto: HousekeepingTaskCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HousekeepingTaskView> =
    ApiResponse.ok(service.createHousekeeping(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/housekeeping/{id}/status")
  @RequiresPermission("supportops:manage:support")
  @Transactional
  fun updateHousekeepingStatus(
    @PathVariable id: UUID,
    @RequestBody dto: HousekeepingTaskStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HousekeepingTaskView> =
    ApiResponse.ok(service.updateHousekeepingStatus(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // ---- transport ----
  @GetMapping("/transport")
  @RequiresPermission("supportops:read:asset")
  @Transactional(readOnly = true)
  fun listTransport(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "requestType", required = false) requestType: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TransportRequestView>> =
    ApiResponse.ok(service.listTransport(tenantResolver.pinOrDefault(principal, null), status, requestType, patientId))

  @PostMapping("/transport")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("supportops:manage:support")
  @Transactional
  fun createTransport(
    @RequestBody dto: TransportRequestCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TransportRequestView> = ApiResponse.ok(service.createTransport(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/transport/{id}/status")
  @RequiresPermission("supportops:manage:support")
  @Transactional
  fun updateTransportStatus(
    @PathVariable id: UUID,
    @RequestBody dto: TransportRequestStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TransportRequestView> = ApiResponse.ok(service.updateTransportStatus(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // ---- mortuary ----
  @GetMapping("/mortuary")
  @RequiresPermission("supportops:read:asset")
  @Transactional(readOnly = true)
  fun listMortuary(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "policeCase", required = false) policeCase: Boolean?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MortuaryRecordView>> = ApiResponse.ok(service.listMortuary(tenantResolver.pinOrDefault(principal, null), status, policeCase))

  @PostMapping("/mortuary")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("supportops:manage:support")
  @Transactional
  fun createMortuary(
    @RequestBody dto: MortuaryRecordCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MortuaryRecordView> = ApiResponse.ok(service.createMortuary(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/mortuary/{id}/status")
  @RequiresPermission("supportops:manage:support")
  @Transactional
  fun updateMortuaryStatus(
    @PathVariable id: UUID,
    @RequestBody dto: MortuaryRecordStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MortuaryRecordView> = ApiResponse.ok(service.updateMortuaryStatus(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // ---- kitchen diet orders ----
  @GetMapping("/diet-orders")
  @RequiresPermission("supportops:read:asset")
  @Transactional(readOnly = true)
  fun listDietOrders(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "dietType", required = false) dietType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<KitchenDietOrderView>> = ApiResponse.ok(service.listDietOrders(tenantResolver.pinOrDefault(principal, null), status, patientId, dietType))

  @PostMapping("/diet-orders")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("supportops:manage:support")
  @Transactional
  fun createDietOrder(
    @RequestBody dto: KitchenDietOrderCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<KitchenDietOrderView> = ApiResponse.ok(service.createDietOrder(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/diet-orders/{id}/status")
  @RequiresPermission("supportops:manage:support")
  @Transactional
  fun updateDietOrderStatus(
    @PathVariable id: UUID,
    @RequestBody dto: KitchenDietOrderStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<KitchenDietOrderView> = ApiResponse.ok(service.updateDietOrderStatus(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // ---- summary ----
  @GetMapping("/summary")
  @RequiresPermission("supportops:read:asset")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SupportOpsSummaryView> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
