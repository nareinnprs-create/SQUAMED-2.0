package com.squamed.core.opdflow.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.opdflow.service.OpdFlowService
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
@RequestMapping("/api/v1/opd-flow")
class OpdFlowController(
  private val service: OpdFlowService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/visits")
  @RequiresPermission("opdflow:read:opd")
  @Transactional(readOnly = true)
  fun visits(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VisitDto>> = ApiResponse.ok(service.visits(tenantResolver.pinOrDefault(principal, null), patientId, status, date))

  @PostMapping("/visits")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("opdflow:write:opd")
  @Transactional
  fun createVisit(
    @RequestBody req: VisitRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VisitDto> = ApiResponse.ok(service.createVisit(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/visits/{id}/status")
  @RequiresPermission("opdflow:write:opd")
  @Transactional
  fun updateVisitStatus(
    @PathVariable id: UUID,
    @RequestBody req: VisitStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VisitDto> = ApiResponse.ok(service.updateVisitStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/notes")
  @RequiresPermission("opdflow:read:opd")
  @Transactional(readOnly = true)
  fun notes(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "visitId", required = false) visitId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NoteDto>> = ApiResponse.ok(service.notes(tenantResolver.pinOrDefault(principal, null), patientId, visitId, status))

  @PostMapping("/notes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("opdflow:write:opd")
  @Transactional
  fun createNote(
    @RequestBody req: NoteRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NoteDto> = ApiResponse.ok(service.createNote(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/notes/{id}/status")
  @RequiresPermission("opdflow:sign:note")
  @Transactional
  fun updateNoteStatus(
    @PathVariable id: UUID,
    @RequestBody req: NoteStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NoteDto> = ApiResponse.ok(service.updateNoteStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/orders")
  @RequiresPermission("opdflow:read:opd")
  @Transactional(readOnly = true)
  fun orders(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "visitId", required = false) visitId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "orderType", required = false) orderType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OrderDto>> = ApiResponse.ok(service.orders(tenantResolver.pinOrDefault(principal, null), patientId, visitId, status, orderType))

  @PostMapping("/orders")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("opdflow:write:opd")
  @Transactional
  fun createOrder(
    @RequestBody req: OrderRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OrderDto> = ApiResponse.ok(service.createOrder(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/orders/{id}/status")
  @RequiresPermission("opdflow:write:opd")
  @Transactional
  fun updateOrderStatus(
    @PathVariable id: UUID,
    @RequestBody req: OrderStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OrderDto> = ApiResponse.ok(service.updateOrderStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/results")
  @RequiresPermission("opdflow:read:opd")
  @Transactional(readOnly = true)
  fun results(
    @RequestParam(name = "visitId", required = false) visitId: UUID?,
    @RequestParam(name = "orderId", required = false) orderId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResultDto>> = ApiResponse.ok(service.results(tenantResolver.pinOrDefault(principal, null), visitId, orderId, status))

  @PostMapping("/results")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("opdflow:write:opd")
  @Transactional
  fun createResult(
    @RequestBody req: ResultRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResultDto> = ApiResponse.ok(service.createResult(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/results/{id}/status")
  @RequiresPermission("opdflow:write:opd")
  @Transactional
  fun updateResultStatus(
    @PathVariable id: UUID,
    @RequestBody req: ResultStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResultDto> = ApiResponse.ok(service.updateResultStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/prescriptions")
  @RequiresPermission("opdflow:read:opd")
  @Transactional(readOnly = true)
  fun prescriptions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "visitId", required = false) visitId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PrescriptionDto>> = ApiResponse.ok(service.prescriptions(tenantResolver.pinOrDefault(principal, null), patientId, visitId, status))

  @PostMapping("/prescriptions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("opdflow:write:opd")
  @Transactional
  fun createPrescription(
    @RequestBody req: PrescriptionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrescriptionDto> = ApiResponse.ok(service.createPrescription(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/prescriptions/{id}/status")
  @RequiresPermission("opdflow:write:opd")
  @Transactional
  fun updatePrescriptionStatus(
    @PathVariable id: UUID,
    @RequestBody req: PrescriptionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrescriptionDto> = ApiResponse.ok(service.updatePrescriptionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/followups")
  @RequiresPermission("opdflow:read:opd")
  @Transactional(readOnly = true)
  fun followups(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "visitId", required = false) visitId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FollowupDto>> = ApiResponse.ok(service.followups(tenantResolver.pinOrDefault(principal, null), patientId, visitId, status))

  @PostMapping("/followups")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("opdflow:write:opd")
  @Transactional
  fun createFollowup(
    @RequestBody req: FollowupRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FollowupDto> = ApiResponse.ok(service.createFollowup(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/followups/{id}/status")
  @RequiresPermission("opdflow:write:opd")
  @Transactional
  fun updateFollowupStatus(
    @PathVariable id: UUID,
    @RequestBody req: FollowupStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FollowupDto> = ApiResponse.ok(service.updateFollowupStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("opdflow:read:opd")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
