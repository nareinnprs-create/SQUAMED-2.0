package com.squamed.core.billing.api

import com.squamed.core.billing.service.CollectionReminderView
import com.squamed.core.billing.service.CreditFollowUpView
import com.squamed.core.billing.service.CreditLedgerView
import com.squamed.core.billing.service.CreditService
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
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/billing/credit")
class CreditController(
  private val creditService: CreditService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/ledger")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun ledger(
    @RequestParam patientId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CreditLedgerView> = ApiResponse.ok(creditService.ledger(tenantResolver.pinOrDefault(principal, null), patientId))

  @GetMapping("/aging")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun aging(
    @RequestParam(name = "asOf", required = false) asOf: LocalDate?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(creditService.aging(tenantResolver.pinOrDefault(principal, null), asOf, patientId))

  @PostMapping("/adjustments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billing:manage:credit")
  @Transactional
  fun createAdjustment(
    @RequestBody request: CreditAdjustmentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      creditService.createAdjustment(
        tenantResolver.pinOrDefault(principal, request.hospitalId),
        request,
        principal.userId,
      ),
    )

  @GetMapping("/follow-ups")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun listFollowUps(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CreditFollowUpView>> = ApiResponse.ok(creditService.listFollowUps(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/follow-ups")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billing:manage:credit")
  @Transactional
  fun createFollowUp(
    @RequestBody request: CreditFollowUpRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CreditFollowUpView> =
    ApiResponse.ok(
      creditService.createFollowUp(
        tenantResolver.pinOrDefault(principal, request.hospitalId),
        request,
        principal.userId,
      ),
    )

  @PostMapping("/follow-ups/{id}/activity")
  @RequiresPermission("billing:manage:credit")
  @Transactional
  fun recordFollowUpActivity(
    @PathVariable id: UUID,
    @RequestBody request: CreditFollowUpActivityRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CreditFollowUpView> =
    ApiResponse.ok(
      creditService.recordFollowUpActivity(
        tenantResolver.pinOrDefault(principal, null),
        id,
        request,
        principal.userId,
      ),
    )

  @GetMapping("/reminders")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun listReminders(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CollectionReminderView>> = ApiResponse.ok(creditService.listReminders(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/reminders")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("billing:manage:credit")
  @Transactional
  fun createReminder(
    @RequestBody request: CollectionReminderRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CollectionReminderView> =
    ApiResponse.ok(
      creditService.createReminder(
        tenantResolver.pinOrDefault(principal, request.hospitalId),
        request,
        principal.userId,
      ),
    )

  @PostMapping("/reminders/generate")
  @RequiresPermission("billing:manage:credit")
  @Transactional
  fun generateReminders(
    @RequestBody(required = false) request: GenerateRemindersRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> {
    val body = request ?: GenerateRemindersRequest()
    return ApiResponse.ok(
      creditService.generateReminders(
        tenantResolver.pinOrDefault(principal, body.hospitalId),
        body,
        principal.userId,
      ),
    )
  }

  @PostMapping("/reminders/{id}/mark-sent")
  @RequiresPermission("billing:manage:credit")
  @Transactional
  fun markReminderSent(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CollectionReminderView> = ApiResponse.ok(creditService.markReminderSent(tenantResolver.pinOrDefault(principal, null), id, principal.userId))
}
