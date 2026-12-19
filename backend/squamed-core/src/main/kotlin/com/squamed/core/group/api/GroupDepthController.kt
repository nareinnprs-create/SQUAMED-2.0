package com.squamed.core.group.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.group.service.CredentialCreateDto
import com.squamed.core.group.service.CredentialUpdateDto
import com.squamed.core.group.service.GroupDepthService
import com.squamed.core.group.service.SharedServiceCreateDto
import com.squamed.core.group.service.SharedServiceUpdateDto
import com.squamed.core.group.service.TransferCreateDto
import com.squamed.core.group.service.TransferStatusDto
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/group")
class GroupDepthController(
  private val service: GroupDepthService,
) {
  @GetMapping("/groups/{id}/network/overview")
  @RequiresPermission("group:read:network")
  fun overview(
    @PathVariable id: UUID,
  ): ApiResponse<Any> = ApiResponse.ok(service.networkOverview(id))

  @GetMapping("/groups/{id}/consolidated-finance")
  @RequiresPermission("group:read:network")
  fun consolidatedFinance(
    @PathVariable id: UUID,
  ): ApiResponse<Any> = ApiResponse.ok(service.consolidatedFinance(id))

  @GetMapping("/groups/{id}/consolidated-procurement")
  @RequiresPermission("group:read:network")
  fun consolidatedProcurement(
    @PathVariable id: UUID,
    @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
    @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
  ): ApiResponse<Any> {
    val today = LocalDate.now()
    val start = from ?: today.withDayOfMonth(1)
    val end = to ?: today
    return ApiResponse.ok(service.consolidatedProcurement(id, start, end))
  }

  @GetMapping("/groups/{id}/consolidated-formulary")
  @RequiresPermission("group:read:network")
  fun consolidatedFormulary(
    @PathVariable id: UUID,
  ): ApiResponse<Any> = ApiResponse.ok(service.consolidatedFormulary(id))

  // --- shared services -------------------------------------------------------
  @GetMapping("/groups/{id}/shared-services")
  @RequiresPermission("group:read:network")
  fun sharedServices(
    @PathVariable id: UUID,
  ): ApiResponse<Any> = ApiResponse.ok(service.sharedServices(id))

  @PostMapping("/groups/{id}/shared-services")
  @RequiresPermission("group:manage:network")
  fun createSharedService(
    @PathVariable id: UUID,
    @RequestBody dto: SharedServiceCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.createSharedService(id, dto, principal.userId))

  @PatchMapping("/groups/{id}/shared-services/{serviceId}")
  @RequiresPermission("group:manage:network")
  fun updateSharedService(
    @PathVariable id: UUID,
    @PathVariable serviceId: UUID,
    @RequestBody dto: SharedServiceUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.updateSharedService(id, serviceId, dto, principal.userId))

  // --- group credentialing ---------------------------------------------------
  @GetMapping("/groups/{id}/credentials")
  @RequiresPermission("group:read:network")
  fun credentials(
    @PathVariable id: UUID,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
  ): ApiResponse<Any> = ApiResponse.ok(service.credentials(id, status, hospitalId))

  @PostMapping("/groups/{id}/credentials")
  @RequiresPermission("group:manage:network")
  fun createCredential(
    @PathVariable id: UUID,
    @RequestBody dto: CredentialCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.createCredential(id, dto, principal.userId))

  @PatchMapping("/groups/{id}/credentials/{credentialId}")
  @RequiresPermission("group:manage:network")
  fun updateCredential(
    @PathVariable id: UUID,
    @PathVariable credentialId: UUID,
    @RequestBody dto: CredentialUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.updateCredential(id, credentialId, dto, principal.userId))

  // --- inter-hospital transfers ---------------------------------------------
  @GetMapping("/groups/{id}/transfers")
  @RequiresPermission("group:read:network")
  fun transfers(
    @PathVariable id: UUID,
    @RequestParam(name = "status", required = false) status: String?,
  ): ApiResponse<Any> = ApiResponse.ok(service.transfers(id, status))

  @PostMapping("/groups/{id}/transfers")
  @RequiresPermission("group:manage:network")
  fun createTransfer(
    @PathVariable id: UUID,
    @RequestBody dto: TransferCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.createTransfer(id, dto, principal.userId))

  @PatchMapping("/groups/{id}/transfers/{transferId}/status")
  @RequiresPermission("group:manage:network")
  fun updateTransferStatus(
    @PathVariable id: UUID,
    @PathVariable transferId: UUID,
    @RequestBody dto: TransferStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.updateTransferStatus(id, transferId, dto, principal.userId))
}
