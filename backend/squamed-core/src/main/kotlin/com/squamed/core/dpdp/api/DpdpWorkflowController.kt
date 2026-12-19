package com.squamed.core.dpdp.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.dpdp.service.BreachCloseDto
import com.squamed.core.dpdp.service.BreachCreateDto
import com.squamed.core.dpdp.service.BreachEscalateDto
import com.squamed.core.dpdp.service.BreachNotifyDpbDto
import com.squamed.core.dpdp.service.BreachNotifyPrincipalsDto
import com.squamed.core.dpdp.service.BreachUpdateDto
import com.squamed.core.dpdp.service.ConsentManagerSyncDto
import com.squamed.core.dpdp.service.DpdpConsentManagerService
import com.squamed.core.dpdp.service.DpdpRetentionService
import com.squamed.core.dpdp.service.DpdpWorkflowService
import com.squamed.core.dpdp.service.DpiaCreateDto
import com.squamed.core.dpdp.service.DpiaUpdateDto
import com.squamed.core.dpdp.service.NoticeAcknowledgeDto
import com.squamed.core.dpdp.service.NoticeCreateDto
import com.squamed.core.dpdp.service.NoticeUpdateDto
import com.squamed.core.dpdp.service.RetentionRuleCreateDto
import com.squamed.core.dpdp.service.RetentionRuleUpdateDto
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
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
@RequestMapping("/api/v1/dpdp")
class DpdpWorkflowController(
  private val service: DpdpWorkflowService,
  private val consentManagerService: DpdpConsentManagerService,
  private val retentionService: DpdpRetentionService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID =
    tenantResolver.pinOrDefault(principal, null) ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")

  // --- notices ---------------------------------------------------------------
  @PostMapping("/notices")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dpdp:manage:dpdp")
  fun createNotice(
    @RequestBody dto: NoticeCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.createNotice(hospitalId(principal), dto, principal.userId))

  @GetMapping("/notices")
  @RequiresPermission("dpdp:read:dpdp")
  fun notices(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.notices(hospitalId(principal)))

  @PatchMapping("/notices/{id}")
  @RequiresPermission("dpdp:manage:dpdp")
  fun updateNotice(
    @PathVariable id: UUID,
    @RequestBody dto: NoticeUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.updateNotice(id, hospitalId(principal), dto, principal.userId))

  @PostMapping("/notices/{id}/acknowledge")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dpdp:manage:dpdp")
  fun acknowledgeNotice(
    @PathVariable id: UUID,
    @RequestBody dto: NoticeAcknowledgeDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.acknowledgeNotice(hospitalId(principal), id, dto, principal.userId))

  @GetMapping("/notices/acknowledgements")
  @RequiresPermission("dpdp:read:dpdp")
  fun acknowledgements(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.acknowledgements(hospitalId(principal), patientId))

  // --- breach notifications --------------------------------------------------
  @PostMapping("/breaches")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dpdp:manage:dpdp")
  fun createBreach(
    @RequestBody dto: BreachCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.createBreach(hospitalId(principal), dto, principal.userId))

  @GetMapping("/breaches")
  @RequiresPermission("dpdp:read:dpdp")
  fun breaches(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.breaches(hospitalId(principal)))

  @PatchMapping("/breaches/{id}")
  @RequiresPermission("dpdp:manage:dpdp")
  fun updateBreach(
    @PathVariable id: UUID,
    @RequestBody dto: BreachUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.updateBreach(id, hospitalId(principal), dto, principal.userId))

  @PostMapping("/breaches/{id}/escalate")
  @RequiresPermission("dpdp:manage:dpdp")
  fun escalateBreach(
    @PathVariable id: UUID,
    @RequestBody dto: BreachEscalateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.escalateBreach(id, hospitalId(principal), dto, principal.userId))

  @PostMapping("/breaches/{id}/notify-dpb")
  @RequiresPermission("dpdp:manage:dpdp")
  fun notifyDpb(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: BreachNotifyDpbDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.notifyDpb(id, hospitalId(principal), dto ?: BreachNotifyDpbDto(), principal.userId))

  @PostMapping("/breaches/{id}/notify-principals")
  @RequiresPermission("dpdp:manage:dpdp")
  fun notifyPrincipals(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: BreachNotifyPrincipalsDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.notifyPrincipals(id, hospitalId(principal), dto ?: BreachNotifyPrincipalsDto(), principal.userId))

  @PostMapping("/breaches/{id}/close")
  @RequiresPermission("dpdp:manage:dpdp")
  fun closeBreach(
    @PathVariable id: UUID,
    @RequestBody dto: BreachCloseDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.closeBreach(id, hospitalId(principal), dto, principal.userId))

  @GetMapping("/breaches/{id}/events")
  @RequiresPermission("dpdp:read:dpdp")
  fun breachEvents(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.breachEvents(hospitalId(principal), id))

  @GetMapping("/breaches/alerts")
  @RequiresPermission("dpdp:read:dpdp")
  fun breachAlerts(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.breachAlerts(hospitalId(principal)))

  // --- retention rules -------------------------------------------------------
  @PostMapping("/retention-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dpdp:manage:dpdp")
  fun createRetentionRule(
    @RequestBody dto: RetentionRuleCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.createRetentionRule(hospitalId(principal), dto, principal.userId))

  @GetMapping("/retention-rules")
  @RequiresPermission("dpdp:read:dpdp")
  fun retentionRules(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.retentionRules(hospitalId(principal)))

  @PatchMapping("/retention-rules/{id}")
  @RequiresPermission("dpdp:manage:dpdp")
  fun updateRetentionRule(
    @PathVariable id: UUID,
    @RequestBody dto: RetentionRuleUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.updateRetentionRule(id, hospitalId(principal), dto, principal.userId))

  // --- DPIA register ---------------------------------------------------------
  @PostMapping("/dpias")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dpdp:manage:dpdp")
  fun createDpia(
    @RequestBody dto: DpiaCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.createDpia(hospitalId(principal), dto, principal.userId))

  @GetMapping("/dpias")
  @RequiresPermission("dpdp:read:dpdp")
  fun dpias(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.dpias(hospitalId(principal)))

  @PatchMapping("/dpias/{id}")
  @RequiresPermission("dpdp:manage:dpdp")
  fun updateDpia(
    @PathVariable id: UUID,
    @RequestBody dto: DpiaUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.updateDpia(id, hospitalId(principal), dto, principal.userId))

  @PostMapping("/retention-rules/run")
  @RequiresPermission("dpdp:manage:retention")
  fun runRetention(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(retentionService.runForHospital(hospitalId(principal), principal.userId))

  @GetMapping("/retention-runs")
  @RequiresPermission("dpdp:read:dpdp")
  fun retentionRuns(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(retentionService.runs(hospitalId(principal)))

  @GetMapping("/consent-manager/summary")
  @RequiresPermission("dpdp:read:dpdp")
  fun consentSummary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.consentSummary(hospitalId(principal)))

  @GetMapping("/consent-manager/status")
  @RequiresPermission("dpdp:read:dpdp")
  fun consentManagerStatus(): ApiResponse<Any> = ApiResponse.ok(consentManagerService.status())

  @PostMapping("/consent-manager/sync")
  @RequiresPermission("dpdp:manage:dpdp")
  fun syncConsent(
    @RequestBody dto: ConsentManagerSyncDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(consentManagerService.syncConsent(hospitalId(principal), dto, principal.userId))

  @GetMapping("/consent-manager/syncs")
  @RequiresPermission("dpdp:read:dpdp")
  fun consentSyncs(
    @RequestParam(name = "consentId", required = false) consentId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(consentManagerService.syncs(hospitalId(principal), consentId))
}
