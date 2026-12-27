package com.squamed.core.edflow.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.edflow.service.EdFlowService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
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
@RequestMapping("/api/v1/ed-flow")
class EdFlowController(
  private val service: EdFlowService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/board")
  @RequiresPermission("edflow:read:ed")
  @Transactional(readOnly = true)
  fun board(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "triageColor", required = false) triageColor: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EdFlowBoardEntryDto>> = ApiResponse.ok(service.board(tenantResolver.pinOrDefault(principal, null), status, triageColor))

  @PostMapping("/board")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("edflow:write:ed")
  @Transactional
  fun createBoardEntry(
    @RequestBody req: EdFlowBoardRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdFlowBoardEntryDto> = ApiResponse.ok(service.createBoardEntry(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/board/{id}/status")
  @RequiresPermission("edflow:write:ed")
  @Transactional
  fun updateBoardStatus(
    @PathVariable id: UUID,
    @RequestBody req: EdFlowBoardStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdFlowBoardEntryDto> = ApiResponse.ok(service.updateBoardStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/assessments")
  @RequiresPermission("edflow:read:ed")
  @Transactional(readOnly = true)
  fun assessments(
    @RequestParam(name = "entryId", required = false) entryId: UUID?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EdFlowAssessmentDto>> = ApiResponse.ok(service.assessments(tenantResolver.pinOrDefault(principal, null), entryId, patientId, status))

  @PostMapping("/assessments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("edflow:write:ed")
  @Transactional
  fun createAssessment(
    @RequestBody req: EdFlowAssessmentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdFlowAssessmentDto> = ApiResponse.ok(service.createAssessment(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/assessments/{id}/status")
  @RequiresPermission("edflow:write:ed")
  @Transactional
  fun updateAssessmentStatus(
    @PathVariable id: UUID,
    @RequestBody req: EdFlowAssessmentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdFlowAssessmentDto> = ApiResponse.ok(service.updateAssessmentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/orders")
  @RequiresPermission("edflow:read:ed")
  @Transactional(readOnly = true)
  fun orders(
    @RequestParam(name = "entryId", required = false) entryId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "orderType", required = false) orderType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EdFlowOrderDto>> = ApiResponse.ok(service.orders(tenantResolver.pinOrDefault(principal, null), entryId, status, orderType))

  @PostMapping("/orders")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("edflow:write:ed")
  @Transactional
  fun createOrder(
    @RequestBody req: EdFlowOrderRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdFlowOrderDto> = ApiResponse.ok(service.createOrder(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/orders/{id}/status")
  @RequiresPermission("edflow:write:ed")
  @Transactional
  fun updateOrderStatus(
    @PathVariable id: UUID,
    @RequestBody req: EdFlowOrderStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdFlowOrderDto> = ApiResponse.ok(service.updateOrderStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/dispositions")
  @RequiresPermission("edflow:read:ed")
  @Transactional(readOnly = true)
  fun dispositions(
    @RequestParam(name = "entryId", required = false) entryId: UUID?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EdFlowDispositionDto>> = ApiResponse.ok(service.dispositions(tenantResolver.pinOrDefault(principal, null), entryId, patientId, status))

  @PostMapping("/dispositions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("edflow:manage:disposition")
  @Transactional
  fun createDisposition(
    @RequestBody req: EdFlowDispositionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdFlowDispositionDto> = ApiResponse.ok(service.createDisposition(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/dispositions/{id}/status")
  @RequiresPermission("edflow:manage:disposition")
  @Transactional
  fun updateDispositionStatus(
    @PathVariable id: UUID,
    @RequestBody req: EdFlowDispositionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdFlowDispositionDto> = ApiResponse.ok(service.updateDispositionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/crash-cart")
  @RequiresPermission("edflow:read:ed")
  @Transactional(readOnly = true)
  fun crashCart(
    @RequestParam(name = "cartCode", required = false) cartCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EdFlowCrashCartItemDto>> = ApiResponse.ok(service.crashCart(tenantResolver.pinOrDefault(principal, null), cartCode, status))

  @PostMapping("/crash-cart")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("edflow:write:ed")
  @Transactional
  fun createCrashCartItem(
    @RequestBody req: EdFlowCrashCartRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdFlowCrashCartItemDto> = ApiResponse.ok(service.createCrashCartItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/crash-cart/{id}/status")
  @RequiresPermission("edflow:write:ed")
  @Transactional
  fun updateCrashCartStatus(
    @PathVariable id: UUID,
    @RequestBody req: EdFlowCrashCartStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdFlowCrashCartItemDto> = ApiResponse.ok(service.updateCrashCartStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/mlc")
  @RequiresPermission("edflow:read:ed")
  @Transactional(readOnly = true)
  fun mlc(
    @RequestParam(name = "entryId", required = false) entryId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EdFlowMlcDto>> = ApiResponse.ok(service.mlc(tenantResolver.pinOrDefault(principal, null), entryId, status))

  @PostMapping("/mlc")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("edflow:write:ed")
  @Transactional
  fun createMlc(
    @RequestBody req: EdFlowMlcRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdFlowMlcDto> = ApiResponse.ok(service.createMlc(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/mlc/{id}/status")
  @RequiresPermission("edflow:write:ed")
  @Transactional
  fun updateMlcStatus(
    @PathVariable id: UUID,
    @RequestBody req: EdFlowMlcStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdFlowMlcDto> = ApiResponse.ok(service.updateMlcStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/ems-handovers")
  @RequiresPermission("edflow:read:ed")
  @Transactional(readOnly = true)
  fun emsHandovers(
    @RequestParam(name = "entryId", required = false) entryId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EdFlowEmsHandoverDto>> = ApiResponse.ok(service.emsHandovers(tenantResolver.pinOrDefault(principal, null), entryId, status))

  @PostMapping("/ems-handovers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("edflow:write:ed")
  @Transactional
  fun createEmsHandover(
    @RequestBody req: EdFlowEmsHandoverRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdFlowEmsHandoverDto> = ApiResponse.ok(service.createEmsHandover(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ems-handovers/{id}/status")
  @RequiresPermission("edflow:write:ed")
  @Transactional
  fun updateEmsHandoverStatus(
    @PathVariable id: UUID,
    @RequestBody req: EdFlowEmsHandoverStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdFlowEmsHandoverDto> = ApiResponse.ok(service.updateEmsHandoverStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("edflow:read:ed")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
