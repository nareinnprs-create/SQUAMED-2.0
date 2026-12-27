package com.squamed.core.pharmacycounter.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.pharmacycounter.service.PharmacyCounterService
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
@RequestMapping("/api/v1/pharmacy-counter")
class PharmacyCounterController(
  private val service: PharmacyCounterService,
  private val tenantResolver: TenantResolver,
) {
  // --- Queue ---------------------------------------------------------------
  @GetMapping("/queue")
  @RequiresPermission("pharmacycounter:read:counter")
  @Transactional(readOnly = true)
  fun queue(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyCounterQueueDto>> = ApiResponse.ok(service.queue(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/queue")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacycounter:write:counter")
  @Transactional
  fun createQueue(
    @RequestBody req: PharmacyCounterQueueRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterQueueDto> = ApiResponse.ok(service.createQueue(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/queue/{id}/status")
  @RequiresPermission("pharmacycounter:write:counter")
  @Transactional
  fun updateQueueStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyCounterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterQueueDto> = ApiResponse.ok(service.updateQueueStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Items ---------------------------------------------------------------
  @GetMapping("/items")
  @RequiresPermission("pharmacycounter:read:counter")
  @Transactional(readOnly = true)
  fun items(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "queueId", required = false) queueId: UUID?,
    @RequestParam(name = "barcode", required = false) barcode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyCounterItemDto>> = ApiResponse.ok(service.items(tenantResolver.pinOrDefault(principal, null), status, queueId, barcode))

  @PostMapping("/items")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacycounter:write:counter")
  @Transactional
  fun createItem(
    @RequestBody req: PharmacyCounterItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterItemDto> = ApiResponse.ok(service.createItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/items/{id}/status")
  @RequiresPermission("pharmacycounter:write:counter")
  @Transactional
  fun updateItemStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyCounterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterItemDto> = ApiResponse.ok(service.updateItemStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- FEFO ----------------------------------------------------------------
  @GetMapping("/fefo")
  @RequiresPermission("pharmacycounter:read:counter")
  @Transactional(readOnly = true)
  fun fefo(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "dispenseItemId", required = false) dispenseItemId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyCounterFefoDto>> = ApiResponse.ok(service.fefo(tenantResolver.pinOrDefault(principal, null), status, dispenseItemId))

  @PostMapping("/fefo")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacycounter:write:counter")
  @Transactional
  fun createFefo(
    @RequestBody req: PharmacyCounterFefoRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterFefoDto> = ApiResponse.ok(service.createFefo(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/fefo/{id}/status")
  @RequiresPermission("pharmacycounter:write:counter")
  @Transactional
  fun updateFefoStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyCounterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterFefoDto> = ApiResponse.ok(service.updateFefoStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Substitutions -------------------------------------------------------
  @GetMapping("/substitutions")
  @RequiresPermission("pharmacycounter:read:counter")
  @Transactional(readOnly = true)
  fun substitutions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "dispenseItemId", required = false) dispenseItemId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyCounterSubstitutionDto>> =
    ApiResponse.ok(service.substitutions(tenantResolver.pinOrDefault(principal, null), status, dispenseItemId))

  @PostMapping("/substitutions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacycounter:write:counter")
  @Transactional
  fun createSubstitution(
    @RequestBody req: PharmacyCounterSubstitutionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterSubstitutionDto> = ApiResponse.ok(service.createSubstitution(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/substitutions/{id}/status")
  @RequiresPermission("pharmacycounter:write:counter")
  @Transactional
  fun updateSubstitutionStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyCounterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterSubstitutionDto> = ApiResponse.ok(service.updateSubstitutionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Labels --------------------------------------------------------------
  @GetMapping("/labels")
  @RequiresPermission("pharmacycounter:read:counter")
  @Transactional(readOnly = true)
  fun labels(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "queueId", required = false) queueId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyCounterLabelDto>> = ApiResponse.ok(service.labels(tenantResolver.pinOrDefault(principal, null), status, queueId))

  @PostMapping("/labels")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacycounter:write:counter")
  @Transactional
  fun createLabel(
    @RequestBody req: PharmacyCounterLabelRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterLabelDto> = ApiResponse.ok(service.createLabel(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/labels/{id}/status")
  @RequiresPermission("pharmacycounter:write:counter")
  @Transactional
  fun updateLabelStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyCounterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterLabelDto> = ApiResponse.ok(service.updateLabelStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Bills ---------------------------------------------------------------
  @GetMapping("/bills")
  @RequiresPermission("pharmacycounter:read:counter")
  @Transactional(readOnly = true)
  fun bills(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "queueId", required = false) queueId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyCounterBillDto>> = ApiResponse.ok(service.bills(tenantResolver.pinOrDefault(principal, null), status, queueId))

  @PostMapping("/bills")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacycounter:write:counter")
  @Transactional
  fun createBill(
    @RequestBody req: PharmacyCounterBillRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterBillDto> = ApiResponse.ok(service.createBill(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/bills/{id}/status")
  @RequiresPermission("pharmacycounter:write:counter")
  @Transactional
  fun updateBillStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyCounterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterBillDto> = ApiResponse.ok(service.updateBillStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Ward indents --------------------------------------------------------
  @GetMapping("/ward-indents")
  @RequiresPermission("pharmacycounter:read:counter")
  @Transactional(readOnly = true)
  fun wardIndents(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "ward", required = false) ward: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyCounterWardIndentDto>> = ApiResponse.ok(service.wardIndents(tenantResolver.pinOrDefault(principal, null), status, ward))

  @PostMapping("/ward-indents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacycounter:write:counter")
  @Transactional
  fun createWardIndent(
    @RequestBody req: PharmacyCounterWardIndentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterWardIndentDto> = ApiResponse.ok(service.createWardIndent(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ward-indents/{id}/status")
  @RequiresPermission("pharmacycounter:write:counter")
  @Transactional
  fun updateWardIndentStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyCounterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterWardIndentDto> = ApiResponse.ok(service.updateWardIndentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- NDPS ----------------------------------------------------------------
  @GetMapping("/ndps")
  @RequiresPermission("pharmacycounter:manage:ndps")
  @Transactional(readOnly = true)
  fun ndps(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyCounterNdpsDto>> = ApiResponse.ok(service.ndps(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/ndps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacycounter:manage:ndps")
  @Transactional
  fun createNdps(
    @RequestBody req: PharmacyCounterNdpsRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterNdpsDto> = ApiResponse.ok(service.createNdps(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ndps/{id}/status")
  @RequiresPermission("pharmacycounter:manage:ndps")
  @Transactional
  fun updateNdpsStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyCounterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyCounterNdpsDto> = ApiResponse.ok(service.updateNdpsStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("pharmacycounter:read:counter")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
