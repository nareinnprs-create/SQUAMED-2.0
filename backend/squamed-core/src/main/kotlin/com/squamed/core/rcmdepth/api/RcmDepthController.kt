package com.squamed.core.rcmdepth.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.rcmdepth.service.RcmDepthService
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
@RequestMapping("/api/v1/rcm-depth")
class RcmDepthController(
  private val service: RcmDepthService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/estimates")
  @RequiresPermission("rcmdepth:read:revenue")
  @Transactional(readOnly = true)
  fun estimates(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RcmDepthEstimateDto>> = ApiResponse.ok(service.estimates(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/estimates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rcmdepth:write:revenue")
  @Transactional
  fun createEstimate(
    @RequestBody req: RcmDepthEstimateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthEstimateDto> = ApiResponse.ok(service.createEstimate(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/estimates/{id}/status")
  @RequiresPermission("rcmdepth:write:revenue")
  @Transactional
  fun updateEstimateStatus(
    @PathVariable id: UUID,
    @RequestBody req: RcmDepthEstimateStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthEstimateDto> = ApiResponse.ok(service.updateEstimateStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/cashier-shifts")
  @RequiresPermission("rcmdepth:read:revenue")
  @Transactional(readOnly = true)
  fun cashierShifts(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RcmDepthCashierShiftDto>> = ApiResponse.ok(service.cashierShifts(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/cashier-shifts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rcmdepth:write:revenue")
  @Transactional
  fun createCashierShift(
    @RequestBody req: RcmDepthCashierShiftRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthCashierShiftDto> = ApiResponse.ok(service.createCashierShift(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cashier-shifts/{id}/status")
  @RequiresPermission("rcmdepth:write:revenue")
  @Transactional
  fun updateCashierShiftStatus(
    @PathVariable id: UUID,
    @RequestBody req: RcmDepthCashierShiftStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthCashierShiftDto> = ApiResponse.ok(service.updateCashierShiftStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/refunds")
  @RequiresPermission("rcmdepth:read:revenue")
  @Transactional(readOnly = true)
  fun refunds(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RcmDepthRefundDto>> = ApiResponse.ok(service.refunds(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/refunds")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rcmdepth:write:revenue")
  @Transactional
  fun createRefund(
    @RequestBody req: RcmDepthRefundRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthRefundDto> = ApiResponse.ok(service.createRefund(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/refunds/{id}/status")
  @RequiresPermission("rcmdepth:approve:refund")
  @Transactional
  fun updateRefundStatus(
    @PathVariable id: UUID,
    @RequestBody req: RcmDepthApprovalStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthRefundDto> = ApiResponse.ok(service.updateRefundStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/waivers")
  @RequiresPermission("rcmdepth:read:revenue")
  @Transactional(readOnly = true)
  fun waivers(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RcmDepthWaiverDto>> = ApiResponse.ok(service.waivers(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/waivers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rcmdepth:write:revenue")
  @Transactional
  fun createWaiver(
    @RequestBody req: RcmDepthWaiverRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthWaiverDto> = ApiResponse.ok(service.createWaiver(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/waivers/{id}/status")
  @RequiresPermission("rcmdepth:approve:refund")
  @Transactional
  fun updateWaiverStatus(
    @PathVariable id: UUID,
    @RequestBody req: RcmDepthApprovalStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthWaiverDto> = ApiResponse.ok(service.updateWaiverStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/gst-exports")
  @RequiresPermission("rcmdepth:read:revenue")
  @Transactional(readOnly = true)
  fun gstExports(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RcmDepthGstExportDto>> = ApiResponse.ok(service.gstExports(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/gst-exports")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rcmdepth:write:revenue")
  @Transactional
  fun createGstExport(
    @RequestBody req: RcmDepthGstExportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthGstExportDto> = ApiResponse.ok(service.createGstExport(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/gst-exports/{id}/status")
  @RequiresPermission("rcmdepth:write:revenue")
  @Transactional
  fun updateGstExportStatus(
    @PathVariable id: UUID,
    @RequestBody req: RcmDepthGstExportStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthGstExportDto> = ApiResponse.ok(service.updateGstExportStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/doctor-payouts")
  @RequiresPermission("rcmdepth:read:revenue")
  @Transactional(readOnly = true)
  fun doctorPayouts(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RcmDepthDoctorPayoutDto>> = ApiResponse.ok(service.doctorPayouts(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/doctor-payouts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rcmdepth:write:revenue")
  @Transactional
  fun createDoctorPayout(
    @RequestBody req: RcmDepthDoctorPayoutRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthDoctorPayoutDto> = ApiResponse.ok(service.createDoctorPayout(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/doctor-payouts/{id}/status")
  @RequiresPermission("rcmdepth:write:revenue")
  @Transactional
  fun updateDoctorPayoutStatus(
    @PathVariable id: UUID,
    @RequestBody req: RcmDepthApprovalStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthDoctorPayoutDto> = ApiResponse.ok(service.updateDoctorPayoutStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/cost-allocations")
  @RequiresPermission("rcmdepth:read:revenue")
  @Transactional(readOnly = true)
  fun costAllocations(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RcmDepthCostAllocationDto>> = ApiResponse.ok(service.costAllocations(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/cost-allocations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rcmdepth:write:revenue")
  @Transactional
  fun createCostAllocation(
    @RequestBody req: RcmDepthCostAllocationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthCostAllocationDto> = ApiResponse.ok(service.createCostAllocation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cost-allocations/{id}/status")
  @RequiresPermission("rcmdepth:write:revenue")
  @Transactional
  fun updateCostAllocationStatus(
    @PathVariable id: UUID,
    @RequestBody req: RcmDepthStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthCostAllocationDto> = ApiResponse.ok(service.updateCostAllocationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/reconciliation")
  @RequiresPermission("rcmdepth:read:revenue")
  @Transactional(readOnly = true)
  fun reconciliations(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RcmDepthReconciliationDto>> = ApiResponse.ok(service.reconciliations(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/reconciliation")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rcmdepth:write:revenue")
  @Transactional
  fun createReconciliation(
    @RequestBody req: RcmDepthReconciliationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthReconciliationDto> = ApiResponse.ok(service.createReconciliation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/reconciliation/{id}/status")
  @RequiresPermission("rcmdepth:write:revenue")
  @Transactional
  fun updateReconciliationStatus(
    @PathVariable id: UUID,
    @RequestBody req: RcmDepthReconciliationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmDepthReconciliationDto> = ApiResponse.ok(service.updateReconciliationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("rcmdepth:read:revenue")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
