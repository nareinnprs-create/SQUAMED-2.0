package com.squamed.core.ops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.ops.service.ProcurementDepthService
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
@RequestMapping("/api/v1/ops/procurement")
class ProcurementDepthController(
  private val service: ProcurementDepthService,
  private val tenantResolver: TenantResolver,
) {
  // ---- invoices ----
  @GetMapping("/invoices")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun invoices(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorInvoiceView>> = ApiResponse.ok(service.invoices(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/invoices")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun createInvoice(
    @RequestBody dto: VendorInvoiceCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorInvoiceView> = ApiResponse.ok(service.createInvoice(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/invoices/{id}")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun invoice(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorInvoiceView> = ApiResponse.ok(service.invoice(id, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/invoices/{id}/match")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun matchInvoice(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorInvoiceView> = ApiResponse.ok(service.matchInvoice(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/invoices/{id}/approve")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun approveInvoice(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorInvoiceView> = ApiResponse.ok(service.approveInvoice(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/invoices/{id}/pay")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun payInvoice(
    @PathVariable id: UUID,
    @RequestBody dto: VendorInvoicePayDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorInvoiceView> = ApiResponse.ok(service.payInvoice(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // ---- GST ITC register ----
  @GetMapping("/gst/itc")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun itcEntries(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ItcEntryView>> = ApiResponse.ok(service.itcEntries(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/gst/itc/{id}/claim")
  @RequiresPermission("ops:manage:gst_itc")
  @Transactional
  fun claimItc(
    @PathVariable id: UUID,
    @RequestBody dto: ItcClaimDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ItcEntryView> = ApiResponse.ok(service.claimItc(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/gst/itc/{id}/reverse")
  @RequiresPermission("ops:manage:gst_itc")
  @Transactional
  fun reverseItc(
    @PathVariable id: UUID,
    @RequestBody dto: ItcReverseDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ItcEntryView> = ApiResponse.ok(service.reverseItc(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // ---- vendor scorecards ----
  @PostMapping("/scorecards/auto-generate")
  @RequiresPermission("ops:manage:vendor_portal")
  @Transactional
  fun autoGenerateScorecards(
    @RequestBody dto: AutoScorecardDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorScorecardView>> =
    ApiResponse.ok(service.autoGenerateScorecards(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/scorecards")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun scorecards(
    @RequestParam(name = "vendorId", required = false) vendorId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorScorecardView>> = ApiResponse.ok(service.scorecards(tenantResolver.pinOrDefault(principal, null), vendorId))

  @PostMapping("/scorecards")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun createScorecard(
    @RequestBody dto: VendorScorecardCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorScorecardView> = ApiResponse.ok(service.createScorecard(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // ---- rate contracts ----
  @GetMapping("/rate-contracts")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun rateContracts(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RateContractView>> = ApiResponse.ok(service.rateContracts(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/rate-contracts")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun createRateContract(
    @RequestBody dto: RateContractCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RateContractView> = ApiResponse.ok(service.createRateContract(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/rate-contracts/{id}/status")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun setRateContractStatus(
    @PathVariable id: UUID,
    @RequestBody dto: OpsStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RateContractView> =
    ApiResponse.ok(service.setRateContractStatus(id, tenantResolver.pinOrDefault(principal, null), dto.status, principal.userId))

  // ---- tenders ----
  @GetMapping("/tenders")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun tenders(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TenderView>> = ApiResponse.ok(service.tenders(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/tenders")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun createTender(
    @RequestBody dto: TenderCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TenderView> = ApiResponse.ok(service.createTender(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/tenders/{id}/publish")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun publishTender(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TenderView> = ApiResponse.ok(service.publishTender(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/tenders/{id}/award")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun awardTender(
    @PathVariable id: UUID,
    @RequestBody dto: TenderAwardDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TenderView> = ApiResponse.ok(service.awardTender(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/tenders/{id}/auto-award")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun autoAwardTender(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TenderView> = ApiResponse.ok(service.autoAwardTender(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/tenders/{id}/bids")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun tenderBids(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TenderBidView>> = ApiResponse.ok(service.tenderBids(id, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/tenders/{id}/bids")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun submitTenderBid(
    @PathVariable id: UUID,
    @RequestBody dto: TenderBidCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TenderBidView> = ApiResponse.ok(service.submitTenderBid(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/tender-bids/{id}/evaluate")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun evaluateTenderBid(
    @PathVariable id: UUID,
    @RequestBody dto: TenderBidEvaluateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TenderBidView> = ApiResponse.ok(service.evaluateTenderBid(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // ---- stock transfers ----
  @GetMapping("/stock-transfers")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun stockTransfers(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StockTransferView>> = ApiResponse.ok(service.stockTransfers(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/stock-transfers")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun createStockTransfer(
    @RequestBody dto: StockTransferCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StockTransferView> = ApiResponse.ok(service.createStockTransfer(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/stock-transfers/{id}/status")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun transitionStockTransfer(
    @PathVariable id: UUID,
    @RequestBody dto: OpsStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StockTransferView> =
    ApiResponse.ok(service.transitionStockTransfer(id, tenantResolver.pinOrDefault(principal, null), dto.status, principal.userId))

  @GetMapping("/bin-stock")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun binStock(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BinStockView>> = ApiResponse.ok(service.binStock(tenantResolver.pinOrDefault(principal, null)))

  // ---- vendor portal ----
  @GetMapping("/vendor-portal/access")
  @RequiresPermission("ops:manage:vendor_portal")
  @Transactional(readOnly = true)
  fun vendorPortalAccess(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorPortalAccessView>> = ApiResponse.ok(service.vendorPortalAccess(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/vendor-portal/access")
  @RequiresPermission("ops:manage:vendor_portal")
  @Transactional
  fun upsertVendorPortalAccess(
    @RequestBody dto: VendorPortalAccessDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorPortalAccessView> = ApiResponse.ok(service.upsertVendorPortalAccess(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/vendor-portal/access/{id}/toggle")
  @RequiresPermission("ops:manage:vendor_portal")
  @Transactional
  fun toggleVendorPortalAccess(
    @PathVariable id: UUID,
    @RequestParam(name = "active") active: Boolean,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorPortalAccessView> =
    ApiResponse.ok(service.setVendorPortalActive(id, tenantResolver.pinOrDefault(principal, null), active, principal.userId))

  @GetMapping("/vendor-portal/portal/{token}/summary")
  @RequiresPermission("ops:read:ops")
  @Transactional
  fun vendorPortalSummary(
    @PathVariable token: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorPortalSummaryView> = ApiResponse.ok(service.vendorPortalSummary(token, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/vendor-portal/portal/{token}/invoices")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun vendorPortalSubmitInvoice(
    @PathVariable token: String,
    @RequestBody dto: VendorPortalInvoiceSubmitDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorInvoiceView> =
    ApiResponse.ok(service.vendorPortalSubmitInvoice(token, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/vendor-portal/portal/{token}/bids")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun vendorPortalSubmitBid(
    @PathVariable token: String,
    @RequestBody dto: VendorPortalBidSubmitDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TenderBidView> = ApiResponse.ok(service.vendorPortalSubmitBid(token, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // ---- barcode / RFID tags ----
  @GetMapping("/stock-tags")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun stockTags(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StockTagView>> = ApiResponse.ok(service.stockTags(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/stock-tags")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun createStockTag(
    @RequestBody dto: StockTagCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StockTagView> = ApiResponse.ok(service.createStockTag(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/stock-tags/scan")
  @RequiresPermission("ops:read:ops")
  @Transactional
  fun scanStockTag(
    @RequestParam(name = "value") value: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StockTagView> = ApiResponse.ok(service.scanStockTag(tenantResolver.pinOrDefault(principal, null), value, principal.userId))

  @PostMapping("/stock-tags/{id}/status")
  @RequiresPermission("ops:write:procurement")
  @Transactional
  fun updateStockTagStatus(
    @PathVariable id: UUID,
    @RequestBody dto: StockTagStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StockTagView> = ApiResponse.ok(service.updateStockTagStatus(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))
}
