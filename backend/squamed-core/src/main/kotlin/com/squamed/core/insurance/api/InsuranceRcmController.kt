package com.squamed.core.insurance.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.insurance.service.ArFollowUpView
import com.squamed.core.insurance.service.ClaimScrubRunView
import com.squamed.core.insurance.service.ClaimView
import com.squamed.core.insurance.service.DenialWorkItemView
import com.squamed.core.insurance.service.InsuranceService
import com.squamed.core.insurance.service.RcmInsuranceService
import com.squamed.core.insurance.service.RemittanceBatchView
import com.squamed.core.insurance.service.SchemeRuleService
import com.squamed.core.insurance.service.ScrubWorkItemView
import com.squamed.core.insurance.service.SettlementReconView
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
class InsuranceRcmController(
  private val service: RcmInsuranceService,
  private val insuranceService: InsuranceService,
  private val schemeRuleService: SchemeRuleService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/insurance/schemes")
  @RequiresPermission("insurance:read:claim")
  fun schemes(): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.payerSchemes())

  // -- TPA / insurance desk operational worklist + admission linkage --------------------------

  @GetMapping("/insurance/worklist")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun operationalWorklist(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> {
    val hospitalId = tenantResolver.pinOrDefault(principal, null)
    val preauths = insuranceService.preauths(hospitalId, principal.userId)
    val claims = insuranceService.claims(hospitalId, principal.userId)
    val denials = service.denialWorklist(hospitalId, null, null)
    val arFollowUps = service.listArFollowUps(hospitalId, null)
    val today = java.time.LocalDate.now()
    val arDue =
      arFollowUps.filter {
        it.status != "CLOSED" && it.status != "RESOLVED" && (it.nextFollowUpDate?.let { date -> !date.isAfter(today) } ?: true)
      }
    return ApiResponse.ok(
      mapOf(
        "hospitalId" to hospitalId,
        "pendingPreauths" to preauths.filter { it.status == "REQUESTED" || it.status == "QUERIED" },
        "claimsToSubmit" to claims.filter { it.status == "ASSEMBLED" || it.status == "QUERIED" },
        "openDenials" to denials.filter { it.status != "RESOLVED" },
        "arFollowUpsDue" to arDue,
        "counts" to
          mapOf(
            "pendingPreauths" to preauths.count { it.status == "REQUESTED" || it.status == "QUERIED" },
            "claimsToSubmit" to claims.count { it.status == "ASSEMBLED" || it.status == "QUERIED" },
            "openDenials" to denials.count { it.status != "RESOLVED" },
            "arFollowUpsDue" to arDue.size,
          ),
      ),
    )
  }

  @GetMapping("/insurance/desk-staff")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun deskStaff(
    @RequestParam(name = "query", required = false) query: String?,
    @RequestParam(name = "role", required = false) role: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> =
    ApiResponse.ok(
      schemeRuleService.deskStaff(
        query,
        tenantResolver.pinOrDefault(principal, null),
        role?.trim()?.ifBlank { null }?.let { listOf(it.uppercase()) },
      ),
    )

  @GetMapping("/insurance/admissions")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun admissions(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(insuranceService.admissions(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/insurance/admissions/{id}/discharge-packet")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun dischargePacket(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(insuranceService.dischargePacket(tenantResolver.pinOrDefault(principal, null), id))

  @PostMapping("/insurance/admissions/{id}/assemble-claim")
  @RequiresPermission("insurance:manage:claim")
  @Transactional
  fun assembleAdmissionClaim(
    @PathVariable id: UUID,
    @RequestBody request: AdmissionClaimAssembleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClaimView> =
    ApiResponse.ok(
      insuranceService.assembleFromAdmission(
        tenantResolver.pinOrDefault(principal, null),
        id,
        request.policyId,
        request.invoiceId,
        principal.userId,
      ),
    )

  // -- M17 claim scrubbing ---------------------------------------------------

  @PostMapping("/claims/{id}/scrub")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun scrubClaim(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClaimScrubRunView> =
    ApiResponse.ok(
      service.scrubClaim(
        tenantResolver.pinOrDefault(principal, null),
        id,
        principal.userId,
      ),
    )

  @GetMapping("/claims/{id}/scrub")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun latestScrub(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClaimScrubRunView?> =
    ApiResponse.ok(
      service.latestScrub(
        tenantResolver.pinOrDefault(principal, null),
        id,
      ),
    )

  @GetMapping("/claims/scrub/worklist")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun scrubWorklist(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ScrubWorkItemView>> =
    ApiResponse.ok(
      service.scrubWorklist(
        tenantResolver.pinOrDefault(principal, null),
        status,
      ),
    )

  // -- M17 denial worklist ---------------------------------------------------

  @GetMapping("/insurance/denials/worklist")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun denialWorklist(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "assignedTo", required = false) assignedTo: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DenialWorkItemView>> =
    ApiResponse.ok(
      service.denialWorklist(
        tenantResolver.pinOrDefault(principal, null),
        status,
        assignedTo,
      ),
    )

  @PostMapping("/insurance/denials/{id}/assign")
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun assignDenial(
    @PathVariable id: UUID,
    @RequestBody request: DenialAssignRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DenialWorkItemView> =
    ApiResponse.ok(
      service.assignDenial(
        tenantResolver.pinOrDefault(principal, null),
        id,
        request,
        principal.userId,
      ),
    )

  @PostMapping("/insurance/denials/{id}/follow-up")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun createDenialFollowUp(
    @PathVariable id: UUID,
    @RequestBody request: DenialFollowUpRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ArFollowUpView> =
    ApiResponse.ok(
      service.createDenialFollowUp(
        tenantResolver.pinOrDefault(principal, null),
        id,
        request,
        principal.userId,
      ),
    )

  @PostMapping("/insurance/denials/{id}/resolve")
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun resolveDenial(
    @PathVariable id: UUID,
    @RequestBody request: DenialResolveRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DenialWorkItemView> =
    ApiResponse.ok(
      service.resolveDenial(
        tenantResolver.pinOrDefault(principal, null),
        id,
        request,
        principal.userId,
      ),
    )

  // -- M17 AR follow-up ------------------------------------------------------

  @GetMapping("/insurance/ar-follow-ups")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun listArFollowUps(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ArFollowUpView>> =
    ApiResponse.ok(
      service.listArFollowUps(
        tenantResolver.pinOrDefault(principal, null),
        status,
      ),
    )

  @PostMapping("/insurance/ar-follow-ups")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun createArFollowUp(
    @RequestBody request: ArFollowUpRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ArFollowUpView> =
    ApiResponse.ok(
      service.createArFollowUp(
        tenantResolver.pinOrDefault(principal, request.hospitalId),
        request,
        principal.userId,
      ),
    )

  @PostMapping("/insurance/ar-follow-ups/{id}/activity")
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun recordArActivity(
    @PathVariable id: UUID,
    @RequestBody request: ArFollowUpActivityRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ArFollowUpView> =
    ApiResponse.ok(
      service.recordArActivity(
        tenantResolver.pinOrDefault(principal, null),
        id,
        request,
        principal.userId,
      ),
    )

  // -- M17 remittance / EOB posting ------------------------------------------

  @GetMapping("/insurance/remittances")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun listRemittances(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RemittanceBatchView>> = ApiResponse.ok(service.listRemittances(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/insurance/remittances/{id}")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun remittance(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RemittanceBatchView> =
    ApiResponse.ok(
      service.remittance(
        tenantResolver.pinOrDefault(principal, null),
        id,
      ),
    )

  @PostMapping("/insurance/remittances")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun createRemittance(
    @RequestBody request: RemittanceCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RemittanceBatchView> =
    ApiResponse.ok(
      service.createRemittance(
        tenantResolver.pinOrDefault(principal, request.hospitalId),
        request,
        principal.userId,
      ),
    )

  @PostMapping("/insurance/remittances/{id}/post")
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun postRemittance(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RemittanceBatchView> =
    ApiResponse.ok(
      service.postRemittance(
        tenantResolver.pinOrDefault(principal, null),
        id,
        principal.userId,
      ),
    )

  // -- M17 settlement reconciliation -----------------------------------------

  @GetMapping("/insurance/settlements/reconcile")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun settlementRecons(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SettlementReconView>> = ApiResponse.ok(service.settlementRecons(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/insurance/settlements/reconcile")
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun reconcileSettlements(
    @RequestBody request: SettlementReconRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SettlementReconView> =
    ApiResponse.ok(
      service.reconcileSettlements(
        tenantResolver.pinOrDefault(principal, request.hospitalId),
        request,
        principal.userId,
      ),
    )

  // -- G6/V272 scheme rules, package validation, portal readiness -----------------------------

  @GetMapping("/insurance/scheme-rules")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun listSchemeRules(
    @RequestParam(name = "schemeCode", required = false) schemeCode: String?,
    @RequestParam(name = "stateCode", required = false) stateCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SchemeRuleView>> = ApiResponse.ok(schemeRuleService.listRules(tenantResolver.pinOrDefault(principal, null), schemeCode, stateCode))

  @PostMapping("/insurance/scheme-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("insurance:manage:scheme")
  @Transactional
  fun upsertSchemeRule(
    @RequestBody request: SchemeRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SchemeRuleView> =
    ApiResponse.ok(
      schemeRuleService.upsertRule(
        tenantResolver.pinOrDefault(principal, request.hospitalId),
        request,
        principal.userId,
      ),
    )

  @PutMapping("/insurance/scheme-rules/{id}")
  @RequiresPermission("insurance:manage:scheme")
  @Transactional
  fun updateSchemeRule(
    @PathVariable id: UUID,
    @RequestBody request: SchemeRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SchemeRuleView> =
    ApiResponse.ok(
      schemeRuleService.upsertRule(
        tenantResolver.pinOrDefault(principal, request.hospitalId),
        request.copy(id = id),
        principal.userId,
      ),
    )

  @GetMapping("/insurance/scheme-rules/validate")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun validateSchemePackage(
    @RequestParam(name = "packageCode") packageCode: String,
    @RequestParam(name = "schemeCode", required = false) schemeCode: String?,
    @RequestParam(name = "stateCode", required = false) stateCode: String?,
    @RequestParam(name = "amountInr", required = false) amountInr: BigDecimal?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      schemeRuleService.validatePackage(
        tenantResolver.pinOrDefault(principal, null),
        schemeCode,
        stateCode,
        packageCode,
        amountInr,
      ),
    )

  @GetMapping("/insurance/portal/status")
  @RequiresPermission("insurance:read:claim")
  fun portalStatus(): ApiResponse<Map<String, Any?>> = ApiResponse.ok(schemeRuleService.portalStatus())

  @GetMapping("/insurance/portal/submissions")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun portalSubmissions(
    @RequestParam(name = "claimId", required = false) claimId: UUID?,
    @RequestParam(name = "preauthId", required = false) preauthId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PortalSubmissionView>> = ApiResponse.ok(schemeRuleService.submissions(tenantResolver.pinOrDefault(principal, null), claimId, preauthId))

  @PostMapping("/insurance/portal/submit")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("insurance:manage:scheme")
  @Transactional
  fun submitPortal(
    @RequestBody request: PortalSubmitRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PortalSubmissionView> = ApiResponse.ok(schemeRuleService.submit(tenantResolver.pinOrDefault(principal, null), request, principal.userId))

  @PostMapping("/insurance/preauth/{id}/portal-submit")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("insurance:manage:scheme")
  @Transactional
  fun submitPreauthPortal(
    @PathVariable id: UUID,
    @RequestBody(required = false) request: PortalSubmitRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PortalSubmissionView> =
    ApiResponse.ok(
      schemeRuleService.submit(
        tenantResolver.pinOrDefault(principal, null),
        (request ?: PortalSubmitRequest()).copy(submissionType = "PREAUTH", preauthId = id),
        principal.userId,
      ),
    )

  @PostMapping("/claims/{id}/portal-submit")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("insurance:manage:scheme")
  @Transactional
  fun submitClaimPortal(
    @PathVariable id: UUID,
    @RequestBody(required = false) request: PortalSubmitRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PortalSubmissionView> =
    ApiResponse.ok(
      schemeRuleService.submit(
        tenantResolver.pinOrDefault(principal, null),
        (request ?: PortalSubmitRequest()).copy(submissionType = "CLAIM", claimId = id),
        principal.userId,
      ),
    )
}
