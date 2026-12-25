package com.squamed.core.groupops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.groupops.service.GroupOpsService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/group-ops")
class GroupOpsController(
  private val service: GroupOpsService,
) {
  // --- inter-branch transfers ------------------------------------------------
  @GetMapping("/transfers")
  @RequiresPermission("groupops:read:ops")
  @Transactional(readOnly = true)
  fun transfers(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "sourceHospitalId", required = false) sourceHospitalId: UUID?,
    @RequestParam(name = "targetHospitalId", required = false) targetHospitalId: UUID?,
  ): ApiResponse<List<TransferView>> = ApiResponse.ok(service.listTransfers(status, sourceHospitalId, targetHospitalId))

  @PostMapping("/transfers")
  @RequiresPermission("groupops:write:ops")
  @Transactional
  fun createTransfer(
    @RequestBody dto: TransferCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TransferView> = ApiResponse.ok(service.createTransfer(dto, principal.userId))

  @PatchMapping("/transfers/{id}/status")
  @RequiresPermission("groupops:approve:transfer")
  @Transactional
  fun updateTransferStatus(
    @PathVariable id: UUID,
    @RequestBody dto: TransferStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TransferView> = ApiResponse.ok(service.updateTransferStatus(id, dto, principal.userId))

  // --- central contracts -----------------------------------------------------
  @GetMapping("/contracts")
  @RequiresPermission("groupops:read:ops")
  @Transactional(readOnly = true)
  fun contracts(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "group_id", required = false) groupId: UUID?,
  ): ApiResponse<List<ContractView>> = ApiResponse.ok(service.listContracts(status, groupId))

  @PostMapping("/contracts")
  @RequiresPermission("groupops:write:ops")
  @Transactional
  fun createContract(
    @RequestBody dto: ContractCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContractView> = ApiResponse.ok(service.createContract(dto, principal.userId))

  @PatchMapping("/contracts/{id}/status")
  @RequiresPermission("groupops:write:ops")
  @Transactional
  fun updateContractStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ContractStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContractView> = ApiResponse.ok(service.updateContractStatus(id, dto, principal.userId))

  // --- shared-service requests ----------------------------------------------
  @GetMapping("/shared-services")
  @RequiresPermission("groupops:read:ops")
  @Transactional(readOnly = true)
  fun sharedServices(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @RequestParam(name = "group_id", required = false) groupId: UUID?,
  ): ApiResponse<List<SharedServiceView>> = ApiResponse.ok(service.listSharedServices(status, hospitalId, groupId))

  @PostMapping("/shared-services")
  @RequiresPermission("groupops:write:ops")
  @Transactional
  fun createSharedService(
    @RequestBody dto: SharedServiceCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SharedServiceView> = ApiResponse.ok(service.createSharedService(dto, principal.userId))

  @PatchMapping("/shared-services/{id}/status")
  @RequiresPermission("groupops:write:ops")
  @Transactional
  fun updateSharedServiceStatus(
    @PathVariable id: UUID,
    @RequestBody dto: SharedServiceStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SharedServiceView> = ApiResponse.ok(service.updateSharedServiceStatus(id, dto, principal.userId))

  // --- group benchmarks ------------------------------------------------------
  @GetMapping("/benchmarks")
  @RequiresPermission("groupops:read:ops")
  @Transactional(readOnly = true)
  fun benchmarks(
    @RequestParam(name = "metricCode", required = false) metricCode: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @RequestParam(name = "group_id", required = false) groupId: UUID?,
  ): ApiResponse<List<BenchmarkView>> = ApiResponse.ok(service.listBenchmarks(metricCode, hospitalId, groupId))

  @PostMapping("/benchmarks")
  @RequiresPermission("groupops:write:ops")
  @Transactional
  fun upsertBenchmark(
    @RequestBody dto: BenchmarkUpsertDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BenchmarkView> = ApiResponse.ok(service.upsertBenchmark(dto, principal.userId))

  // --- summary ---------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("groupops:read:ops")
  @Transactional(readOnly = true)
  fun summary(): ApiResponse<GroupOpsSummaryView> = ApiResponse.ok(service.summary())
}
