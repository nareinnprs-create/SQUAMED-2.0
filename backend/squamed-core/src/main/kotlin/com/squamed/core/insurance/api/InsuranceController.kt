package com.squamed.core.insurance.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.insurance.service.ClaimView
import com.squamed.core.insurance.service.DenialRiskView
import com.squamed.core.insurance.service.InsuranceService
import com.squamed.core.insurance.service.PayerView
import com.squamed.core.insurance.service.PolicyView
import com.squamed.core.insurance.service.PreauthView
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

data class PayerCreateRequest(
  val code: String,
  val name: String,
  val payerType: String,
  val schemeCode: String? = null,
  val empanelmentId: String? = null,
  val stateCode: String? = null,
  val contactEmail: String? = null,
)

data class PolicyCreateRequest(
  val patientId: UUID,
  val payerId: UUID,
  val policyNumber: String,
  val validFrom: LocalDate,
  val validTo: LocalDate? = null,
  val coverageLimit: BigDecimal,
)

data class PreauthCreateRequest(
  val policyId: UUID,
  val encounterId: UUID? = null,
  val admissionId: UUID? = null,
  val requestedAmount: BigDecimal,
)

data class PreauthDecisionRequest(
  val approve: Boolean? = null,
  // APPROVED | REJECTED | QUERIED (approve remains supported for older clients)
  val status: String? = null,
  val approvedAmount: BigDecimal? = null,
  val reason: String? = null,
)

data class ClaimAppealRequest(
  val note: String? = null,
)

data class ClaimAssembleRequest(
  val policyId: UUID,
  val invoiceId: UUID,
  // H2.1: naming the encounter makes the coder's ICD codes part of the claim.
  val encounterId: UUID? = null,
  val admissionId: UUID? = null,
)

data class ClaimStatusRequest(
  val status: String,
  val note: String? = null,
  val denialCode: String? = null,
  val denialReason: String? = null,
  val settledAmount: BigDecimal? = null,
)

@RestController
@RequestMapping("/api/v1")
class InsuranceController(
  private val insuranceService: InsuranceService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/insurance/payers")
  @RequiresPermission("insurance:read:claim")
  fun payers(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PayerView>> = ApiResponse.ok(insuranceService.payers(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/insurance/payers")
  @RequiresPermission("insurance:manage:claim")
  fun createPayer(
    @RequestBody req: PayerCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerView> =
    ApiResponse.ok(
      insuranceService.createPayer(
        tenantResolver.pinOrDefault(principal, null),
        req.code,
        req.name,
        req.payerType,
        principal.userId,
        req.schemeCode,
        req.empanelmentId,
        req.stateCode,
        req.contactEmail,
      ),
    )

  @GetMapping("/insurance/policies")
  @RequiresPermission("insurance:read:claim")
  fun policies(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PolicyView>> {
    val hospitalId = tenantResolver.pinOrDefault(principal, null)
    return ApiResponse.ok(
      if (patientId == null) insuranceService.policies(hospitalId) else insuranceService.policiesFor(hospitalId, patientId),
    )
  }

  @PostMapping("/insurance/policies")
  @RequiresPermission("insurance:manage:claim")
  fun capturePolicy(
    @RequestBody req: PolicyCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PolicyView> =
    ApiResponse.ok(
      insuranceService.capturePolicy(
        tenantResolver.pinOrDefault(principal, null),
        req.patientId,
        req.payerId,
        req.policyNumber,
        req.validFrom,
        req.validTo,
        req.coverageLimit,
        principal.userId,
      ),
    )

  @GetMapping("/insurance/preauth")
  @RequiresPermission("insurance:read:claim")
  fun preauths(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PreauthView>> = ApiResponse.ok(insuranceService.preauths(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/insurance/preauth")
  @RequiresPermission("insurance:manage:claim")
  fun requestPreauth(
    @RequestBody req: PreauthCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PreauthView> =
    ApiResponse.ok(
      insuranceService.requestPreauth(
        tenantResolver.pinOrDefault(principal, null),
        req.policyId,
        req.encounterId,
        req.requestedAmount,
        principal.userId,
        req.admissionId,
      ),
    )

  @PostMapping("/insurance/preauth/{id}/decide")
  @RequiresPermission("insurance:manage:claim")
  fun decidePreauth(
    @PathVariable id: UUID,
    @RequestBody req: PreauthDecisionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PreauthView> {
    val hospitalId = tenantResolver.pinOrDefault(principal, null)
    val decision = req.status?.trim()?.uppercase()
    if (decision == "QUERIED") {
      return ApiResponse.ok(insuranceService.queryPreauth(hospitalId, id, req.reason, principal.userId))
    }
    if (decision != null && decision != "APPROVED" && decision != "REJECTED") {
      throw IllegalArgumentException("INSURANCE_PREAUTH_DECISION_INVALID")
    }
    val approve =
      when {
        decision == "APPROVED" -> true
        decision == "REJECTED" -> false
        req.approve != null -> req.approve == true
        else -> throw IllegalArgumentException("INSURANCE_PREAUTH_DECISION_REQUIRED")
      }
    return ApiResponse.ok(
      insuranceService.decidePreauth(
        hospitalId,
        id,
        approve,
        req.approvedAmount,
        req.reason,
        principal.userId,
      ),
    )
  }

  @GetMapping("/claims")
  @RequiresPermission("insurance:read:claim")
  fun claims(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClaimView>> = ApiResponse.ok(insuranceService.claims(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/claims/{id}")
  @RequiresPermission("insurance:read:claim")
  fun claim(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClaimView> = ApiResponse.ok(insuranceService.claim(tenantResolver.pinOrDefault(principal, null), id, principal.userId))

  @PostMapping("/claims/assemble")
  @RequiresPermission("insurance:manage:claim")
  fun assemble(
    @RequestBody req: ClaimAssembleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClaimView> =
    ApiResponse.ok(
      insuranceService.assemble(
        tenantResolver.pinOrDefault(principal, null),
        req.policyId,
        req.invoiceId,
        principal.userId,
        req.encounterId,
        req.admissionId,
      ),
    )

  @PostMapping("/claims/{id}/submit")
  @RequiresPermission("insurance:manage:claim")
  fun submit(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClaimView> = ApiResponse.ok(insuranceService.submit(tenantResolver.pinOrDefault(principal, null), id, principal.userId))

  // H2.2: what the desk sees before it submits - score, band and the reasons behind them.
  @GetMapping("/claims/denial-risk")
  @RequiresPermission("insurance:read:claim")
  fun denialRisk(
    @RequestParam policyId: UUID,
    @RequestParam invoiceId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DenialRiskView> =
    ApiResponse.ok(
      insuranceService.denialRisk(
        tenantResolver.pinOrDefault(principal, null) ?: throw IllegalArgumentException("HOSPITAL_REQUIRED"),
        policyId,
        invoiceId,
      ),
    )

  @PostMapping("/claims/{id}/status")
  @RequiresPermission("insurance:manage:claim")
  fun recordStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClaimStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClaimView> =
    ApiResponse.ok(
      insuranceService.recordStatus(
        tenantResolver.pinOrDefault(principal, null),
        id,
        req.status,
        req.note,
        req.denialCode,
        req.denialReason,
        req.settledAmount,
        principal.userId,
      ),
    )

  @PostMapping("/claims/{id}/appeal")
  @RequiresPermission("insurance:manage:claim")
  fun appeal(
    @PathVariable id: UUID,
    @RequestBody req: ClaimAppealRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClaimView> =
    ApiResponse.ok(
      insuranceService.appeal(
        tenantResolver.pinOrDefault(principal, null),
        id,
        req.note,
        principal.userId,
      ),
    )
}
