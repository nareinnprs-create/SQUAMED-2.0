package com.squamed.core.billingcounter.api

import com.squamed.core.billingcounter.service.BillingCounterService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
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
@RequestMapping("/api/v1/billing-counter")
class BillingCounterController(
  private val service: BillingCounterService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/bills")
  @RequiresPermission("billingcounter:read:counter")
  @Transactional(readOnly = true)
  fun bills(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BillingCounterBillDto>> = ApiResponse.ok(service.bills(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/bills")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billingcounter:write:counter")
  @Transactional
  fun createBill(
    @RequestBody req: BillingCounterBillRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BillingCounterBillDto> = ApiResponse.ok(service.createBill(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/bills/{id}/status")
  @RequiresPermission("billingcounter:write:counter")
  @Transactional
  fun updateBillStatus(
    @PathVariable id: UUID,
    @RequestBody req: BillingCounterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BillingCounterBillDto> = ApiResponse.ok(service.updateBillStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/split-payments")
  @RequiresPermission("billingcounter:read:counter")
  @Transactional(readOnly = true)
  fun splitPayments(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "billId", required = false) billId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BillingCounterSplitPaymentDto>> = ApiResponse.ok(service.splitPayments(tenantResolver.pinOrDefault(principal, null), status, billId))

  @PostMapping("/split-payments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billingcounter:write:counter")
  @Transactional
  fun createSplitPayment(
    @RequestBody req: BillingCounterSplitPaymentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BillingCounterSplitPaymentDto> = ApiResponse.ok(service.createSplitPayment(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/estimates")
  @RequiresPermission("billingcounter:read:counter")
  @Transactional(readOnly = true)
  fun estimates(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BillingCounterEstimateDto>> = ApiResponse.ok(service.estimates(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/estimates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billingcounter:write:counter")
  @Transactional
  fun createEstimate(
    @RequestBody req: BillingCounterEstimateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BillingCounterEstimateDto> = ApiResponse.ok(service.createEstimate(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/estimates/{id}/status")
  @RequiresPermission("billingcounter:write:counter")
  @Transactional
  fun updateEstimateStatus(
    @PathVariable id: UUID,
    @RequestBody req: BillingCounterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BillingCounterEstimateDto> = ApiResponse.ok(service.updateEstimateStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/refund-waivers")
  @RequiresPermission("billingcounter:read:counter")
  @Transactional(readOnly = true)
  fun refundWaivers(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "requestType", required = false) requestType: String?,
    @RequestParam(name = "billId", required = false) billId: UUID?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BillingCounterRefundWaiverDto>> =
    ApiResponse.ok(service.refundWaivers(tenantResolver.pinOrDefault(principal, null), status, requestType, billId, patientId))

  @PostMapping("/refund-waivers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billingcounter:write:counter")
  @Transactional
  fun createRefundWaiver(
    @RequestBody req: BillingCounterRefundWaiverRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BillingCounterRefundWaiverDto> = ApiResponse.ok(service.createRefundWaiver(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/refund-waivers/{id}/status")
  @RequiresPermission("billingcounter:approve:refund")
  @Transactional
  fun updateRefundWaiverStatus(
    @PathVariable id: UUID,
    @RequestBody req: BillingCounterRefundStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BillingCounterRefundWaiverDto> = ApiResponse.ok(service.updateRefundWaiverStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/cash-handovers")
  @RequiresPermission("billingcounter:read:counter")
  @Transactional(readOnly = true)
  fun cashHandovers(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "shiftCode", required = false) shiftCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BillingCounterCashHandoverDto>> = ApiResponse.ok(service.cashHandovers(tenantResolver.pinOrDefault(principal, null), status, shiftCode))

  @PostMapping("/cash-handovers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billingcounter:write:counter")
  @Transactional
  fun createCashHandover(
    @RequestBody req: BillingCounterCashHandoverRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BillingCounterCashHandoverDto> = ApiResponse.ok(service.createCashHandover(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cash-handovers/{id}/status")
  @RequiresPermission("billingcounter:write:counter")
  @Transactional
  fun updateCashHandoverStatus(
    @PathVariable id: UUID,
    @RequestBody req: BillingCounterHandoverStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BillingCounterCashHandoverDto> = ApiResponse.ok(service.updateCashHandoverStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/prints")
  @RequiresPermission("billingcounter:read:counter")
  @Transactional(readOnly = true)
  fun prints(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "printType", required = false) printType: String?,
    @RequestParam(name = "billId", required = false) billId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BillingCounterPrintDto>> = ApiResponse.ok(service.prints(tenantResolver.pinOrDefault(principal, null), status, printType, billId))

  @PostMapping("/prints")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billingcounter:write:counter")
  @Transactional
  fun createPrint(
    @RequestBody req: BillingCounterPrintRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BillingCounterPrintDto> = ApiResponse.ok(service.createPrint(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/prints/{id}/status")
  @RequiresPermission("billingcounter:write:counter")
  @Transactional
  fun updatePrintStatus(
    @PathVariable id: UUID,
    @RequestBody req: BillingCounterPrintStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BillingCounterPrintDto> = ApiResponse.ok(service.updatePrintStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("billingcounter:read:counter")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
