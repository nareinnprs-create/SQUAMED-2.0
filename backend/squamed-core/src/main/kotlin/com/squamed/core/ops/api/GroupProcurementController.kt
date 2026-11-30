package com.squamed.core.ops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.ops.service.GroupConsolidationView
import com.squamed.core.ops.service.GroupProcurementService
import com.squamed.core.ops.service.GroupSpendView
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.util.UUID

/**
 * 08.06: what the group buys, and what it is about to buy more than once. Reads only — the award
 * decision stays with the people who make it.
 */
@RestController
@RequestMapping("/api/v1/group/{groupId}/procurement")
class GroupProcurementController(
  private val groupProcurementService: GroupProcurementService,
) {
  @GetMapping("/spend")
  @RequiresPermission("ops:read:ops")
  fun spend(
    @PathVariable groupId: UUID,
    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate,
    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate,
    @RequestParam(defaultValue = "QAR") currency: String,
  ): ApiResponse<GroupSpendView> = ApiResponse.ok(groupProcurementService.spend(groupId, from, to, currency))

  @GetMapping("/consolidation")
  @RequiresPermission("ops:read:ops")
  fun consolidation(
    @PathVariable groupId: UUID,
  ): ApiResponse<GroupConsolidationView> = ApiResponse.ok(groupProcurementService.consolidation(groupId))
}
