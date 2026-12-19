package com.squamed.core.admissionrcm.api

import com.squamed.core.admissionrcm.service.AdmissionPrintService
import com.squamed.core.admissionrcm.service.AdmissionRcmService
import com.squamed.core.admissionrcm.service.DischargeClaimService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
class AdmissionRcmController(
  private val rcmService: AdmissionRcmService,
  private val dischargeClaimService: DischargeClaimService,
  private val printService: AdmissionPrintService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/admissions/rcm/options")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun options(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdmissionRcmOptionsView> = ApiResponse.ok(rcmService.options(patientId, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/admissions/rcm/consultants")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun consultants(
    @RequestParam(name = "query", required = false) query: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsultantOptionView>> = ApiResponse.ok(rcmService.consultants(principal.hospitalId, query))

  @GetMapping("/admissions/rcm/credit-patients")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun creditPatients(
    @RequestParam(name = "query", required = false) query: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CreditPatientView>> = ApiResponse.ok(rcmService.creditPatients(tenantResolver.pinOrDefault(principal, null), query))

  @GetMapping("/ipd/ward-stock")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun wardStock(
    @RequestParam(name = "wardId", required = false) wardId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WardStockItemView>> = ApiResponse.ok(rcmService.wardStock(tenantResolver.pinOrDefault(principal, null), wardId))

  @PostMapping("/ipd/ward-stock")
  @RequiresPermission("ipd:write:ward-stock")
  @Transactional
  fun upsertWardStockItem(
    @RequestBody dto: WardStockItemDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WardStockItemView> = ApiResponse.ok(rcmService.upsertWardStockItem(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/admissions/{id}/rcm")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun summary(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdmissionRcmSummaryView> = ApiResponse.ok(rcmService.getSummary(id, principal.hospitalId))

  @PutMapping("/admissions/{id}/payer")
  @RequiresPermission("ipd:write:payer")
  @Transactional
  fun updatePayer(
    @PathVariable id: UUID,
    @RequestBody dto: AdmissionPayerUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdmissionPayerView> = ApiResponse.ok(rcmService.updatePayer(id, dto, principal.userId, principal.hospitalId))

  @PutMapping("/admissions/{id}/package")
  @RequiresPermission("ipd:write:package")
  @Transactional
  fun selectPackage(
    @PathVariable id: UUID,
    @RequestBody dto: AdmissionPackageSelectDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdmissionPackageView> = ApiResponse.ok(rcmService.selectPackage(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/admissions/{id}/package/deviation")
  @RequiresPermission("ipd:approve:deviation")
  @Transactional
  fun recordPackageDeviation(
    @PathVariable id: UUID,
    @RequestBody dto: PackageDeviationDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdmissionPackageView> = ApiResponse.ok(rcmService.recordPackageDeviation(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/admissions/{id}/deposits")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun deposits(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AdmissionDepositView>> = ApiResponse.ok(rcmService.deposits(id, principal.hospitalId))

  @PostMapping("/admissions/{id}/deposits")
  @RequiresPermission("ipd:collect:deposit")
  @Transactional
  fun addDeposit(
    @PathVariable id: UUID,
    @RequestBody dto: AdmissionDepositCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdmissionDepositView> = ApiResponse.ok(rcmService.addDeposit(id, dto, principal.userId, principal, principal.hospitalId))

  @PostMapping("/admissions/{id}/deposits/{depositId}/apply")
  @RequiresPermission("ipd:collect:deposit")
  @Transactional
  fun applyDeposit(
    @PathVariable id: UUID,
    @PathVariable depositId: UUID,
    @RequestBody dto: AdmissionDepositApplyDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdmissionDepositView> = ApiResponse.ok(rcmService.applyDeposit(id, depositId, dto, principal.userId, principal.hospitalId))

  @GetMapping("/admissions/{id}/credit-patient")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun creditPatient(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CreditPatientView> = ApiResponse.ok(rcmService.admissionCredit(id, principal.hospitalId))

  @PutMapping("/admissions/{id}/credit-patient")
  @RequiresPermission("ipd:manage:credit")
  @Transactional
  fun updateCreditPatient(
    @PathVariable id: UUID,
    @RequestBody dto: CreditPatientUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CreditPatientView> = ApiResponse.ok(rcmService.updateCreditPatient(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/admissions/{id}/credit-ledger")
  @RequiresPermission("ipd:manage:credit")
  @Transactional
  fun recordCreditEntry(
    @PathVariable id: UUID,
    @RequestBody dto: CreditLedgerEntryDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CreditPatientView> = ApiResponse.ok(rcmService.recordCreditEntry(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/admissions/{id}/team")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun team(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TreatingTeamMemberView>> = ApiResponse.ok(rcmService.team(id, principal.hospitalId))

  @PostMapping("/admissions/{id}/team")
  @RequiresPermission("ipd:write:team")
  @Transactional
  fun addTeamMember(
    @PathVariable id: UUID,
    @RequestBody dto: TreatingTeamCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TreatingTeamMemberView> = ApiResponse.ok(rcmService.addTeamMember(id, dto, principal.userId, principal.hospitalId))

  @DeleteMapping("/admissions/{id}/team/{memberId}")
  @RequiresPermission("ipd:write:team")
  @Transactional
  fun removeTeamMember(
    @PathVariable id: UUID,
    @PathVariable memberId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TreatingTeamMemberView> = ApiResponse.ok(rcmService.removeTeamMember(id, memberId, principal.userId, principal.hospitalId))

  @GetMapping("/admissions/{id}/doctor-visits")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun doctorVisits(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DoctorVisitChargeView>> = ApiResponse.ok(rcmService.doctorVisits(id, principal.hospitalId))

  @PostMapping("/admissions/{id}/doctor-visits")
  @RequiresPermission("ipd:write:team")
  @Transactional
  fun addDoctorVisit(
    @PathVariable id: UUID,
    @RequestBody dto: DoctorVisitCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DoctorVisitChargeView> = ApiResponse.ok(rcmService.addDoctorVisit(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/admissions/{id}/attendant-passes")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun attendantPasses(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AttendantPassView>> = ApiResponse.ok(rcmService.attendantPasses(id, principal.hospitalId))

  @PostMapping("/admissions/{id}/attendant-passes")
  @RequiresPermission("ipd:write:pass")
  @Transactional
  fun issueAttendantPass(
    @PathVariable id: UUID,
    @RequestBody dto: AttendantPassCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AttendantPassView> = ApiResponse.ok(rcmService.issueAttendantPass(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/admissions/{id}/attendant-passes/{passId}/return")
  @RequiresPermission("ipd:write:pass")
  @Transactional
  fun returnAttendantPass(
    @PathVariable id: UUID,
    @PathVariable passId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AttendantPassView> = ApiResponse.ok(rcmService.returnAttendantPass(id, passId, principal.userId, principal.hospitalId))

  @GetMapping("/admissions/{id}/ward-stock-issues")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun wardStockIssues(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WardStockIssueView>> = ApiResponse.ok(rcmService.wardStockIssues(id, principal.hospitalId))

  @PostMapping("/admissions/{id}/ward-stock-issues")
  @RequiresPermission("ipd:write:ward-stock")
  @Transactional
  fun issueWardStock(
    @PathVariable id: UUID,
    @RequestBody dto: WardStockIssueDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WardStockIssueView> = ApiResponse.ok(rcmService.issueWardStock(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/admissions/{id}/estimate")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun latestEstimate(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdmissionEstimateView?> = ApiResponse.ok(rcmService.latestEstimate(id, principal.hospitalId))

  @PostMapping("/admissions/{id}/estimate")
  @RequiresPermission("ipd:write:payer")
  @Transactional
  fun createEstimate(
    @PathVariable id: UUID,
    @RequestBody dto: EstimateGenerateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdmissionEstimateView> = ApiResponse.ok(rcmService.createEstimate(id, dto, principal.userId, principal, principal.hospitalId))

  @PutMapping("/admissions/{id}/preauth-closure")
  @RequiresPermission("ipd:write:discharge")
  @Transactional
  fun closePreauth(
    @PathVariable id: UUID,
    @RequestBody dto: PreauthClosureDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeClaimPacketView> = ApiResponse.ok(dischargeClaimService.closePreauth(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/admissions/{id}/discharge-summary/submit")
  @RequiresPermission("ipd:write:discharge")
  @Transactional
  fun submitDischargeSummary(
    @PathVariable id: UUID,
    @RequestBody dto: DischargeSummarySubmitDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.ipd.api.DischargeSummaryView> =
    ApiResponse.ok(dischargeClaimService.submitSummary(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/admissions/{id}/claim-packet")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun claimPacket(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeClaimPacketView?> = ApiResponse.ok(dischargeClaimService.getPacket(id, principal.hospitalId))

  @PostMapping("/admissions/{id}/claim-packet/assemble")
  @RequiresPermission("ipd:write:discharge")
  @Transactional
  fun assembleClaimPacket(
    @PathVariable id: UUID,
    @RequestBody dto: ClaimPacketAssembleDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeClaimPacketView> = ApiResponse.ok(dischargeClaimService.assemblePacket(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/admissions/{id}/claim-packet/deductions")
  @RequiresPermission("ipd:write:discharge")
  @Transactional
  fun recordClaimDeduction(
    @PathVariable id: UUID,
    @RequestBody dto: ClaimDeductionDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeClaimPacketView> = ApiResponse.ok(dischargeClaimService.recordDeduction(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/admissions/{id}/claim-packet/deductions/{deductionId}/resolve")
  @RequiresPermission("ipd:write:discharge")
  @Transactional
  fun resolveClaimDeduction(
    @PathVariable id: UUID,
    @PathVariable deductionId: UUID,
    @RequestBody dto: ClaimDeductionResolveDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeClaimPacketView> =
    ApiResponse.ok(dischargeClaimService.resolveDeduction(id, deductionId, dto, principal.userId, principal.hospitalId))

  @PostMapping("/admissions/{id}/claim-packet/split")
  @RequiresPermission("ipd:write:discharge")
  @Transactional
  fun splitClaimShares(
    @PathVariable id: UUID,
    @RequestBody dto: ClaimShareSplitDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeClaimPacketView> = ApiResponse.ok(dischargeClaimService.splitShares(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/admissions/{id}/claim-packet/submit")
  @RequiresPermission("ipd:write:discharge")
  @Transactional
  fun submitClaimPacket(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeClaimPacketView> = ApiResponse.ok(dischargeClaimService.submitPacket(id, principal.userId, principal.hospitalId))

  @GetMapping("/admissions/{id}/final-bill/reconciliation")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun reconciliation(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinalBillReconciliationView?> = ApiResponse.ok(dischargeClaimService.getReconciliation(id, principal.hospitalId))

  @PostMapping("/admissions/{id}/final-bill/reconcile")
  @RequiresPermission("ipd:write:discharge")
  @Transactional
  fun reconcileFinalBill(
    @PathVariable id: UUID,
    @RequestBody dto: FinalBillReconcileDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinalBillReconciliationView> = ApiResponse.ok(dischargeClaimService.reconcileFinalBill(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/admissions/{id}/discharge-exception")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun dischargeException(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeExceptionView?> = ApiResponse.ok(dischargeClaimService.getException(id, principal.hospitalId))

  @PutMapping("/admissions/{id}/discharge-exception")
  @RequiresPermission("ipd:write:discharge")
  @Transactional
  fun upsertDischargeException(
    @PathVariable id: UUID,
    @RequestBody dto: DischargeExceptionDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeExceptionView> = ApiResponse.ok(dischargeClaimService.upsertException(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/admissions/{id}/print/admission-form")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun printAdmissionForm(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(printService.admissionForm(id, principal.hospitalId))

  @GetMapping("/admissions/{id}/print/estimated-bill")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun printEstimatedBill(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(printService.estimatedBill(id, principal.hospitalId))

  @GetMapping("/admissions/{id}/print/discharge-summary")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun printDischargeSummary(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(printService.dischargeSummary(id, principal.hospitalId))

  @GetMapping("/admissions/{id}/print/final-bill")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun printFinalBill(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(printService.finalBill(id, principal.hospitalId))

  @GetMapping("/admissions/{id}/print/deposit-receipt")
  @RequiresPermission("ipd:read:rcm")
  @Transactional(readOnly = true)
  fun printDepositReceipt(
    @PathVariable id: UUID,
    @RequestParam(name = "depositId") depositId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(printService.depositReceipt(id, depositId, principal.hospitalId))
}
