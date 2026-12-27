package com.squamed.core.chargeengine.api

import com.squamed.core.chargeengine.service.ChargeEngineService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.format.annotation.DateTimeFormat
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
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/charge-engine")
class ChargeEngineController(
  private val service: ChargeEngineService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/event-types")
  @RequiresPermission("chargeengine:read:charge")
  @Transactional(readOnly = true)
  fun eventTypes(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChargeEngineEventTypeDto>> = ApiResponse.ok(service.eventTypes(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/event-types")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("chargeengine:write:charge")
  @Transactional
  fun createEventType(
    @RequestBody req: ChargeEngineEventTypeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChargeEngineEventTypeDto> = ApiResponse.ok(service.createEventType(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/event-types/{id}/status")
  @RequiresPermission("chargeengine:write:charge")
  @Transactional
  fun updateEventTypeStatus(
    @PathVariable id: UUID,
    @RequestBody req: ChargeEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChargeEngineEventTypeDto> = ApiResponse.ok(service.updateEventTypeStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/events")
  @RequiresPermission("chargeengine:read:charge")
  @Transactional(readOnly = true)
  fun events(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "eventCode", required = false) eventCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChargeEngineEventDto>> = ApiResponse.ok(service.events(tenantResolver.pinOrDefault(principal, null), patientId, status, eventCode))

  @PostMapping("/events")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("chargeengine:write:charge")
  @Transactional
  fun createEvent(
    @RequestBody req: ChargeEngineEventRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChargeEngineEventDto> = ApiResponse.ok(service.createEvent(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/events/{id}/status")
  @RequiresPermission("chargeengine:write:charge")
  @Transactional
  fun updateEventStatus(
    @PathVariable id: UUID,
    @RequestBody req: ChargeEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChargeEngineEventDto> = ApiResponse.ok(service.updateEventStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/postings")
  @RequiresPermission("chargeengine:read:charge")
  @Transactional(readOnly = true)
  fun postings(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "chargeEventId", required = false) chargeEventId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChargeEnginePostingDto>> = ApiResponse.ok(service.postings(tenantResolver.pinOrDefault(principal, null), status, chargeEventId))

  @PostMapping("/postings")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("chargeengine:write:charge")
  @Transactional
  fun createPosting(
    @RequestBody req: ChargeEnginePostingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChargeEnginePostingDto> = ApiResponse.ok(service.createPosting(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/postings/{id}/status")
  @RequiresPermission("chargeengine:write:charge")
  @Transactional
  fun updatePostingStatus(
    @PathVariable id: UUID,
    @RequestBody req: ChargeEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChargeEnginePostingDto> = ApiResponse.ok(service.updatePostingStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/reversals")
  @RequiresPermission("chargeengine:read:charge")
  @Transactional(readOnly = true)
  fun reversals(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "chargeEventId", required = false) chargeEventId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChargeEngineReversalDto>> = ApiResponse.ok(service.reversals(tenantResolver.pinOrDefault(principal, null), status, chargeEventId))

  @PostMapping("/reversals")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("chargeengine:reverse:charge")
  @Transactional
  fun createReversal(
    @RequestBody req: ChargeEngineReversalRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChargeEngineReversalDto> = ApiResponse.ok(service.createReversal(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/reversals/{id}/status")
  @RequiresPermission("chargeengine:reverse:charge")
  @Transactional
  fun updateReversalStatus(
    @PathVariable id: UUID,
    @RequestBody req: ChargeEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChargeEngineReversalDto> = ApiResponse.ok(service.updateReversalStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/charge-rules")
  @RequiresPermission("chargeengine:read:charge")
  @Transactional(readOnly = true)
  fun chargeRules(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "eventCode", required = false) eventCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChargeEngineRuleDto>> = ApiResponse.ok(service.chargeRules(tenantResolver.pinOrDefault(principal, null), status, eventCode))

  @PostMapping("/charge-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("chargeengine:write:charge")
  @Transactional
  fun createChargeRule(
    @RequestBody req: ChargeEngineRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChargeEngineRuleDto> = ApiResponse.ok(service.createChargeRule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/charge-rules/{id}/status")
  @RequiresPermission("chargeengine:write:charge")
  @Transactional
  fun updateChargeRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: ChargeEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChargeEngineRuleDto> = ApiResponse.ok(service.updateChargeRuleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/reconciliation")
  @RequiresPermission("chargeengine:read:charge")
  @Transactional(readOnly = true)
  fun reconciliation(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "businessDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) businessDate: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChargeEngineReconciliationDto>> =
    ApiResponse.ok(service.reconciliation(tenantResolver.pinOrDefault(principal, null), status, businessDate))

  @PostMapping("/reconciliation")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("chargeengine:write:charge")
  @Transactional
  fun createReconciliation(
    @RequestBody req: ChargeEngineReconciliationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChargeEngineReconciliationDto> = ApiResponse.ok(service.createReconciliation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/reconciliation/{id}/status")
  @RequiresPermission("chargeengine:write:charge")
  @Transactional
  fun updateReconciliationStatus(
    @PathVariable id: UUID,
    @RequestBody req: ChargeEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChargeEngineReconciliationDto> = ApiResponse.ok(service.updateReconciliationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("chargeengine:read:charge")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
