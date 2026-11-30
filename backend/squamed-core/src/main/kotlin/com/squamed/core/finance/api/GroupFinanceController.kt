package com.squamed.core.finance.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.finance.service.ConsolidationView
import com.squamed.core.finance.service.FxRateView
import com.squamed.core.finance.service.GroupFinanceService
import com.squamed.core.finance.service.IntercompanyView
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.format.annotation.DateTimeFormat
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

data class FxRateRequest(
  val baseCurrency: String,
  val quoteCurrency: String,
  val rate: BigDecimal,
  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) val asOf: LocalDate,
  val source: String? = null,
)

data class RevaluationRequest(
  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) val asOf: LocalDate,
)

data class IntercompanyConfirmRequest(
  val confirmedAmount: BigDecimal,
  // Platform admins have no hospital of their own and name the party confirming; a hospital user is
  // pinned to their own hospital and cannot confirm the other side.
  val hospitalId: UUID? = null,
)

data class IntercompanyRequest(
  val fromHospitalId: UUID,
  val toHospitalId: UUID,
  val amount: BigDecimal,
  val currency: String,
  val description: String? = null,
)

@RestController
@RequestMapping("/api/v1")
class GroupFinanceController(
  private val groupFinanceService: GroupFinanceService,
  private val fxRevaluationService: com.squamed.core.finance.service.FxRevaluationService,
  private val tenantResolver: com.squamed.core.common.tenant.TenantResolver,
) {
  @GetMapping("/finance/fx-rates")
  @RequiresPermission("finance:read:consolidation")
  fun rates(): ApiResponse<List<FxRateView>> = ApiResponse.ok(groupFinanceService.rates())

  @PostMapping("/finance/fx-rates")
  @RequiresPermission("finance:manage:consolidation")
  fun setRate(
    @RequestBody req: FxRateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FxRateView> =
    ApiResponse.ok(groupFinanceService.setRate(req.baseCurrency, req.quoteCurrency, req.rate, req.asOf, req.source, principal.userId))

  @GetMapping("/group/{groupId}/intercompany")
  @RequiresPermission("finance:read:consolidation")
  fun intercompany(
    @PathVariable groupId: UUID,
  ): ApiResponse<List<IntercompanyView>> = ApiResponse.ok(groupFinanceService.intercompany(groupId))

  @PostMapping("/group/{groupId}/intercompany")
  @RequiresPermission("finance:manage:consolidation")
  fun recordIntercompany(
    @PathVariable groupId: UUID,
    @RequestBody req: IntercompanyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IntercompanyView> =
    ApiResponse.ok(
      groupFinanceService.recordIntercompany(
        groupId,
        req.fromHospitalId,
        req.toHospitalId,
        req.amount,
        req.currency,
        req.description,
        principal.userId,
      ),
    )

  // 08.06: the counterparty confirms the amount it booked; matched amounts are eliminated in full,
  // discrepant ones only up to the agreed amount.
  @PostMapping("/group/{groupId}/intercompany/{transactionId}/confirm")
  @RequiresPermission("finance:manage:consolidation")
  fun confirmIntercompany(
    @PathVariable groupId: UUID,
    @PathVariable transactionId: UUID,
    @RequestBody req: IntercompanyConfirmRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IntercompanyView> =
    ApiResponse.ok(
      groupFinanceService.confirmIntercompany(
        groupId,
        transactionId,
        req.confirmedAmount,
        principal.hospitalId ?: req.hospitalId,
        principal.userId,
      ),
    )

  @GetMapping("/group/{groupId}/consolidation")
  @RequiresPermission("finance:read:consolidation")
  fun consolidation(
    @PathVariable groupId: UUID,
    @RequestParam(name = "from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate,
    @RequestParam(name = "to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate,
    @RequestParam(name = "currency", defaultValue = "QAR") currency: String,
  ): ApiResponse<ConsolidationView> = ApiResponse.ok(groupFinanceService.consolidate(groupId, from, to, currency))

  // 08.06: closing-rate revaluation of open foreign-currency balances, idempotent per closing date.
  @PostMapping("/finance/fx-revaluation")
  @RequiresPermission("finance:manage:consolidation")
  fun revalue(
    @RequestBody req: RevaluationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.finance.service.RevaluationResult> =
    ApiResponse.ok(
      fxRevaluationService.revalue(
        tenantResolver.pinOrDefault(principal, null),
        req.asOf,
        principal.userId,
      ),
    )
}
