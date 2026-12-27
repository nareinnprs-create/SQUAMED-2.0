package com.squamed.core.otflow.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.otflow.service.OtFlowService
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
@RequestMapping("/api/v1/ot-flow")
class OtFlowController(
  private val service: OtFlowService,
  private val tenantResolver: TenantResolver,
) {
  // --- Theatre board -------------------------------------------------------
  @GetMapping("/board")
  @RequiresPermission("otflow:read:ot")
  @Transactional(readOnly = true)
  fun boardCases(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "theatre", required = false) theatre: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtFlowBoardCaseDto>> = ApiResponse.ok(service.boardCases(tenantResolver.pinOrDefault(principal, null), status, theatre))

  @PostMapping("/board")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otflow:write:ot")
  @Transactional
  fun createBoardCase(
    @RequestBody req: OtFlowBoardCaseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtFlowBoardCaseDto> = ApiResponse.ok(service.createBoardCase(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/board/{id}/status")
  @RequiresPermission("otflow:write:ot")
  @Transactional
  fun updateBoardStatus(
    @PathVariable id: UUID,
    @RequestBody req: OtFlowBoardStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtFlowBoardCaseDto> = ApiResponse.ok(service.updateBoardStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- PAC queue -----------------------------------------------------------
  @GetMapping("/pac")
  @RequiresPermission("otflow:read:ot")
  @Transactional(readOnly = true)
  fun pacItems(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtFlowPacItemDto>> = ApiResponse.ok(service.pacItems(tenantResolver.pinOrDefault(principal, null), status, caseId))

  @PostMapping("/pac")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otflow:write:ot")
  @Transactional
  fun createPacItem(
    @RequestBody req: OtFlowPacRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtFlowPacItemDto> = ApiResponse.ok(service.createPacItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pac/{id}/status")
  @RequiresPermission("otflow:write:ot")
  @Transactional
  fun updatePacStatus(
    @PathVariable id: UUID,
    @RequestBody req: OtFlowPacStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtFlowPacItemDto> = ApiResponse.ok(service.updatePacStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- WHO checklist -------------------------------------------------------
  @GetMapping("/who")
  @RequiresPermission("otflow:read:ot")
  @Transactional(readOnly = true)
  fun whoSignoffs(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtFlowWhoSignoffDto>> = ApiResponse.ok(service.whoSignoffs(tenantResolver.pinOrDefault(principal, null), status, caseId))

  @PostMapping("/who")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otflow:write:ot")
  @Transactional
  fun createWhoSignoff(
    @RequestBody req: OtFlowWhoRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtFlowWhoSignoffDto> = ApiResponse.ok(service.createWhoSignoff(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/who/{id}/status")
  @RequiresPermission("otflow:write:ot")
  @Transactional
  fun updateWhoStatus(
    @PathVariable id: UUID,
    @RequestBody req: OtFlowWhoStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtFlowWhoSignoffDto> = ApiResponse.ok(service.updateWhoStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Recovery ------------------------------------------------------------
  @GetMapping("/recovery")
  @RequiresPermission("otflow:read:ot")
  @Transactional(readOnly = true)
  fun recoveryLogs(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtFlowRecoveryDto>> = ApiResponse.ok(service.recoveryLogs(tenantResolver.pinOrDefault(principal, null), status, caseId))

  @PostMapping("/recovery")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otflow:write:ot")
  @Transactional
  fun createRecoveryLog(
    @RequestBody req: OtFlowRecoveryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtFlowRecoveryDto> = ApiResponse.ok(service.createRecoveryLog(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/recovery/{id}/status")
  @RequiresPermission("otflow:write:ot")
  @Transactional
  fun updateRecoveryStatus(
    @PathVariable id: UUID,
    @RequestBody req: OtFlowRecoveryStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtFlowRecoveryDto> = ApiResponse.ok(service.updateRecoveryStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Implants & billing --------------------------------------------------
  @GetMapping("/implant-billing")
  @RequiresPermission("otflow:read:ot")
  @Transactional(readOnly = true)
  fun implantBillings(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtFlowImplantDto>> = ApiResponse.ok(service.implantBillings(tenantResolver.pinOrDefault(principal, null), status, caseId))

  @PostMapping("/implant-billing")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otflow:write:ot")
  @Transactional
  fun createImplantBilling(
    @RequestBody req: OtFlowImplantRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtFlowImplantDto> = ApiResponse.ok(service.createImplantBilling(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/implant-billing/{id}/status")
  @RequiresPermission("otflow:write:ot")
  @Transactional
  fun updateImplantStatus(
    @PathVariable id: UUID,
    @RequestBody req: OtFlowImplantStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtFlowImplantDto> = ApiResponse.ok(service.updateImplantStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Utilization ---------------------------------------------------------
  @GetMapping("/utilization")
  @RequiresPermission("otflow:read:ot")
  @Transactional(readOnly = true)
  fun utilization(
    @RequestParam(name = "theatre", required = false) theatre: String?,
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtFlowUtilizationDto>> = ApiResponse.ok(service.utilization(tenantResolver.pinOrDefault(principal, null), theatre, period))

  @PostMapping("/utilization")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otflow:manage:theatre")
  @Transactional
  fun createUtilization(
    @RequestBody req: OtFlowUtilizationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtFlowUtilizationDto> = ApiResponse.ok(service.createUtilization(tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("otflow:read:ot")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
