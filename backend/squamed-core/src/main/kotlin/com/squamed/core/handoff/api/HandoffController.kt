package com.squamed.core.handoff.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.handoff.service.HandoffService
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
import java.util.UUID

@RestController
@RequestMapping("/api/v1/handoffs")
class HandoffController(
  private val handoffService: HandoffService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping
  @RequiresPermission("workflow:read:handoff")
  @Transactional(readOnly = true)
  fun list(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "targetDepartment", required = false) targetDepartment: String?,
    @RequestParam(name = "sourceDepartment", required = false) sourceDepartment: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "encounterId", required = false) encounterId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HandoffView>> =
    ApiResponse.ok(
      handoffService.list(
        hospitalId = tenantResolver.pinOrDefault(principal, null),
        status = status,
        targetDepartment = targetDepartment,
        sourceDepartment = sourceDepartment,
        patientId = patientId,
        encounterId = encounterId,
      ),
    )

  @GetMapping("/summary")
  @RequiresPermission("workflow:read:handoff")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HandoffSummaryView>> = ApiResponse.ok(handoffService.summary(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/{id}")
  @RequiresPermission("workflow:read:handoff")
  @Transactional(readOnly = true)
  fun get(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HandoffView> = ApiResponse.ok(handoffService.get(id, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workflow:write:handoff")
  @Transactional
  fun create(
    @RequestBody dto: HandoffCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HandoffView> = ApiResponse.ok(handoffService.create(dto, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/{id}/accept")
  @RequiresPermission("workflow:accept:handoff")
  @Transactional
  fun accept(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HandoffView> = ApiResponse.ok(handoffService.accept(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/{id}/reject")
  @RequiresPermission("workflow:accept:handoff")
  @Transactional
  fun reject(
    @PathVariable id: UUID,
    @RequestBody dto: HandoffRejectDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HandoffView> = ApiResponse.ok(handoffService.reject(id, tenantResolver.pinOrDefault(principal, null), principal.userId, dto))

  @PostMapping("/{id}/complete")
  @RequiresPermission("workflow:accept:handoff")
  @Transactional
  fun complete(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HandoffView> = ApiResponse.ok(handoffService.complete(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/{id}/cancel")
  @RequiresPermission("workflow:write:handoff")
  @Transactional
  fun cancel(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HandoffView> = ApiResponse.ok(handoffService.cancel(id, tenantResolver.pinOrDefault(principal, null), principal.userId))
}
