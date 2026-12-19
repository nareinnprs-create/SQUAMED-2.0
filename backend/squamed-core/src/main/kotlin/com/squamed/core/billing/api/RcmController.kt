package com.squamed.core.billing.api

import com.squamed.core.billing.service.CashierHandoverView
import com.squamed.core.billing.service.DoctorPayoutPaymentView
import com.squamed.core.billing.service.DoctorPayoutView
import com.squamed.core.billing.service.DoctorShareRuleView
import com.squamed.core.billing.service.EWayBillView
import com.squamed.core.billing.service.FinalBillAuditView
import com.squamed.core.billing.service.HsnSacView
import com.squamed.core.billing.service.PriceListDetailView
import com.squamed.core.billing.service.PriceListItemView
import com.squamed.core.billing.service.PriceListView
import com.squamed.core.billing.service.PriceResolutionView
import com.squamed.core.billing.service.RcmService
import com.squamed.core.billing.service.RefundApprovalRuleView
import com.squamed.core.billing.service.SplitBillAllocationView
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.util.UUID

@RestController
@RequestMapping("/api/v1/billing")
class RcmController(
  private val rcmService: RcmService,
  private val statutorySubmissionService: com.squamed.core.finance.service.StatutorySubmissionService,
  private val tenantResolver: TenantResolver,
) {
  // -- M16 price lists --

  @GetMapping("/price-lists")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun listPriceLists(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PriceListDetailView>> = ApiResponse.ok(rcmService.listPriceLists(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/price-lists")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billing:write:invoice")
  @Transactional
  fun createPriceList(
    @RequestBody request: PriceListRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PriceListView> = ApiResponse.ok(rcmService.createPriceList(request, tenantResolver.pinOrDefault(principal, request.hospitalId)))

  @org.springframework.web.bind.annotation.PutMapping("/price-lists/{id}")
  @RequiresPermission("billing:write:invoice")
  @Transactional
  fun updatePriceList(
    @PathVariable id: UUID,
    @RequestBody request: PriceListRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PriceListView> = ApiResponse.ok(rcmService.updatePriceList(id, request, tenantResolver.pinOrDefault(principal, request.hospitalId)))

  @PostMapping("/price-lists/{id}/items")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billing:write:invoice")
  @Transactional
  fun addPriceListItem(
    @PathVariable id: UUID,
    @RequestBody request: PriceListItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PriceListItemView> = ApiResponse.ok(rcmService.addPriceListItem(id, request, tenantResolver.pinOrDefault(principal, null)))

  @org.springframework.web.bind.annotation.PutMapping("/price-lists/{id}/items/{itemId}")
  @RequiresPermission("billing:write:invoice")
  @Transactional
  fun updatePriceListItem(
    @PathVariable id: UUID,
    @PathVariable itemId: UUID,
    @RequestBody request: PriceListItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PriceListItemView> = ApiResponse.ok(rcmService.updatePriceListItem(id, itemId, request, tenantResolver.pinOrDefault(principal, null)))

  @org.springframework.web.bind.annotation.DeleteMapping("/price-lists/{id}/items/{itemId}")
  @RequiresPermission("billing:write:invoice")
  @Transactional
  fun deletePriceListItem(
    @PathVariable id: UUID,
    @PathVariable itemId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(rcmService.deletePriceListItem(id, itemId, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/invoices/{id}/apply-price-list")
  @RequiresPermission("billing:write:invoice")
  @Transactional
  fun applyPriceList(
    @PathVariable id: UUID,
    @RequestBody request: ApplyPriceListRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(rcmService.applyPriceList(id, request, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/packages/validate")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun validatePackage(
    @RequestParam(name = "packageCode") packageCode: String,
    @RequestParam(name = "schemeCode", required = false) schemeCode: String?,
    @RequestParam(name = "stateCode", required = false) stateCode: String?,
    @RequestParam(name = "amountInr", required = false) amountInr: java.math.BigDecimal?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      rcmService.validatePackage(
        tenantResolver.pinOrDefault(principal, null),
        packageCode,
        schemeCode,
        stateCode,
        amountInr,
      ),
    )

  @GetMapping("/price-lists/resolve")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun resolvePrice(
    @RequestParam code: String,
    @RequestParam(name = "payerId", required = false) payerId: UUID?,
    @RequestParam(name = "payerClass", required = false) payerClass: String?,
    @RequestParam(name = "scheme", required = false) scheme: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PriceResolutionView?> =
    ApiResponse.ok(
      rcmService.resolvePrice(
        tenantResolver.pinOrDefault(principal, null),
        payerId,
        payerClass,
        scheme,
        code,
      ),
    )

  // -- M18 doctor payouts --

  @GetMapping("/doctor-share-rules")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun listDoctorShareRules(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DoctorShareRuleView>> = ApiResponse.ok(rcmService.listDoctorShareRules(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/doctor-share-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billing:manage:payout")
  @Transactional
  fun createDoctorShareRule(
    @RequestBody request: DoctorShareRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DoctorShareRuleView> = ApiResponse.ok(rcmService.createDoctorShareRule(request, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/doctor-payouts")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun listDoctorPayouts(
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DoctorPayoutView>> = ApiResponse.ok(rcmService.listDoctorPayouts(tenantResolver.pinOrDefault(principal, null), period))

  @PostMapping("/doctor-payouts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billing:manage:payout")
  @Transactional
  fun createDoctorPayout(
    @RequestBody request: DoctorPayoutRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DoctorPayoutView> = ApiResponse.ok(rcmService.createDoctorPayout(request, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/doctor-payouts/generate")
  @RequiresPermission("billing:manage:payout")
  @Transactional
  fun generateDoctorPayouts(
    @RequestBody request: DoctorPayoutGenerateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      rcmService.generateDoctorPayouts(
        request,
        tenantResolver.pinOrDefault(principal, request.hospitalId),
      ),
    )

  @PostMapping("/doctor-payouts/{id}/approve")
  @RequiresPermission("billing:manage:payout")
  @Transactional
  fun approveDoctorPayout(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DoctorPayoutView> = ApiResponse.ok(rcmService.approveDoctorPayout(id, principal, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/doctor-payouts/{id}/payments")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun listDoctorPayoutPayments(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DoctorPayoutPaymentView>> = ApiResponse.ok(rcmService.listDoctorPayoutPayments(id, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/doctor-payouts/{id}/pay")
  @RequiresPermission("billing:manage:payout")
  @Transactional
  fun markDoctorPayoutPaid(
    @PathVariable id: UUID,
    @RequestBody(required = false) request: DoctorPayoutPaymentRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DoctorPayoutView> = ApiResponse.ok(rcmService.markDoctorPayoutPaid(id, request, principal, tenantResolver.pinOrDefault(principal, null)))

  // -- M18 split billing + final bill audit --

  @GetMapping("/invoices/{id}/split-billing")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun listSplitBills(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SplitBillAllocationView>> = ApiResponse.ok(rcmService.listSplitBills(id, principal.hospitalId))

  @PostMapping("/invoices/{id}/split-billing")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billing:write:invoice")
  @Transactional
  fun createSplitBill(
    @PathVariable id: UUID,
    @RequestBody request: SplitBillRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SplitBillAllocationView>> = ApiResponse.ok(rcmService.createSplitBill(id, request, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/invoices/{id}/final-audit")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun listFinalBillAudits(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinalBillAuditView>> = ApiResponse.ok(rcmService.listFinalBillAudits(id, principal.hospitalId))

  @PostMapping("/invoices/{id}/final-audit")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billing:write:invoice")
  @Transactional
  fun runFinalBillAudit(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinalBillAuditView> = ApiResponse.ok(rcmService.runFinalBillAudit(id, principal, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/invoices/{id}/final-audit/approve")
  @RequiresPermission("billing:approve:creditnote")
  @Transactional
  fun approveFinalBillAudit(
    @PathVariable id: UUID,
    @RequestBody(required = false) request: FinalAuditApproveRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinalBillAuditView> =
    ApiResponse.ok(
      rcmService.approveFinalBillAudit(
        id,
        request ?: FinalAuditApproveRequest(),
        principal,
        tenantResolver.pinOrDefault(principal, null),
      ),
    )

  // -- M18 refund approval matrix --

  @GetMapping("/refund-approval-matrix")
  @RequiresPermission("billing:read:invoice")
  @Transactional
  fun listRefundApprovalRules(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RefundApprovalRuleView>> = ApiResponse.ok(rcmService.listRefundApprovalRules(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/refund-approval-matrix")
  @RequiresPermission("billing:approve:discount")
  @Transactional
  fun upsertRefundApprovalRule(
    @RequestBody request: RefundApprovalRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RefundApprovalRuleView> =
    ApiResponse.ok(rcmService.upsertRefundApprovalRule(request, tenantResolver.pinOrDefault(principal, request.hospitalId)))

  // -- M19 cashier handover --

  @GetMapping("/counter-staff")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun counterStaff(
    @RequestParam(name = "query", required = false) query: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(rcmService.counterStaff(query, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/doctors")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun doctors(
    @RequestParam(name = "query", required = false) query: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(rcmService.doctors(query, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/cashier-handovers")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun listCashierHandovers(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CashierHandoverView>> = ApiResponse.ok(rcmService.listCashierHandovers(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/cashier-handovers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billing:collect:payment")
  @Transactional
  fun createCashierHandover(
    @RequestBody request: CashierHandoverRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CashierHandoverView> =
    ApiResponse.ok(rcmService.createCashierHandover(request, principal, tenantResolver.pinOrDefault(principal, request.hospitalId)))

  @PostMapping("/cashier-handovers/{id}/acknowledge")
  @RequiresPermission("billing:collect:payment")
  @Transactional
  fun acknowledgeCashierHandover(
    @PathVariable id: UUID,
    @RequestBody(required = false) request: CashierHandoverAckRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CashierHandoverView> =
    ApiResponse.ok(
      rcmService.acknowledgeCashierHandover(
        id,
        request ?: CashierHandoverAckRequest(),
        principal,
        tenantResolver.pinOrDefault(principal, null),
      ),
    )

  // -- H4 e-way bills + HSN/SAC --

  @GetMapping("/eway-bills")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun listEWayBills(
    @RequestParam(name = "invoiceId", required = false) invoiceId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EWayBillView>> = ApiResponse.ok(rcmService.listEWayBills(tenantResolver.pinOrDefault(principal, null), invoiceId))

  @PostMapping("/eway-bills")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billing:manage:compliance")
  @Transactional
  fun createEWayBill(
    @RequestBody request: EWayBillRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EWayBillView> = ApiResponse.ok(rcmService.createEWayBill(request, principal, tenantResolver.pinOrDefault(principal, request.hospitalId)))

  @PostMapping("/eway-bills/{id}/cancel")
  @RequiresPermission("billing:manage:compliance")
  @Transactional
  fun cancelEWayBill(
    @PathVariable id: UUID,
    @RequestBody request: EWayBillCancelRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EWayBillView> = ApiResponse.ok(rcmService.cancelEWayBill(id, request, principal, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/eway-bills/{id}/submit-portal")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billing:manage:compliance")
  @Transactional
  fun submitEWayPortal(
    @PathVariable id: UUID,
    @RequestBody(required = false) request: com.squamed.core.finance.api.AdapterPushRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.finance.service.StatutorySubmissionView> {
    val hospitalId = tenantResolver.pinOrDefault(principal, null)
    val bill = rcmService.getEWayBill(id, hospitalId)
    return ApiResponse.ok(
      statutorySubmissionService.submit(
        hospitalId,
        com.squamed.core.finance.api.StatutorySubmitRequest(
          submissionType = "EWAY",
          referenceType = "EWAY_BILL",
          referenceId = id,
          period = bill.documentDate.toString().take(7),
          mode = request?.mode,
          payload =
            mapOf(
              "ewayBillId" to bill.id,
              "ewayBillNo" to bill.ewayBillNo,
              "invoiceId" to bill.invoiceId,
              "documentNo" to bill.documentNo,
              "documentDate" to bill.documentDate.toString(),
              "vehicleNo" to bill.vehicleNo,
              "transporterGstin" to bill.transporterGstin,
              "taxableValueInr" to bill.taxableValueInr,
              "totalValueInr" to bill.totalValueInr,
            ),
        ),
        principal.userId,
      ),
    )
  }

  @GetMapping("/compliance/hsn-sac")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun listHsnSac(
    @RequestParam(name = "query", required = false) query: String?,
  ): ApiResponse<List<HsnSacView>> = ApiResponse.ok(rcmService.listHsnSac(query))

  @GetMapping("/compliance/hsn-sac/validate")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun validateHsnSac(
    @RequestParam code: String,
    @RequestParam(name = "taxCategory", required = false) taxCategory: String?,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(rcmService.validateHsnSac(code, taxCategory))

  @PostMapping("/compliance/hsn-sac")
  @RequiresPermission("billing:manage:compliance")
  @Transactional
  fun upsertHsnSac(
    @RequestBody request: HsnSacRequest,
  ): ApiResponse<HsnSacView> = ApiResponse.ok(rcmService.upsertHsnSac(request))

  // -- M17 recon resolve + payment summary + M18 deposit refund --

  @PostMapping("/recon/statements/{id}/resolve")
  @RequiresPermission("billing:approve:creditnote")
  @Transactional
  fun resolveReconStatement(
    @PathVariable id: UUID,
    @RequestBody request: ReconResolveRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReconView> = ApiResponse.ok(rcmService.resolveReconStatement(id, request, principal, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/recon/payments")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun paymentReconSummary(
    @RequestParam(name = "from") from: Instant,
    @RequestParam(name = "to") to: Instant,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(rcmService.paymentReconSummary(principal.hospitalId, from, to))

  @PostMapping("/deposits/{id}/refund")
  @RequiresPermission("billing:approve:creditnote")
  @Transactional
  fun refundDeposit(
    @PathVariable id: UUID,
    @RequestBody(required = false) request: DepositRefundRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DepositView> =
    ApiResponse.ok(
      rcmService.refundDeposit(
        id,
        request ?: DepositRefundRequest(),
        principal,
        tenantResolver.pinOrDefault(principal, null),
      ),
    )
}
