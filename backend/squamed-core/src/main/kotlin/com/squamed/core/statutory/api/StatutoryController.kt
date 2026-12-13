package com.squamed.core.statutory.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.statutory.service.StatutoryService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

/** H2.5: the statutory registers, one endpoint pair each, all tenant-scoped. */
@RestController
@RequestMapping("/api/v1/statutory")
class StatutoryController(
  private val service: StatutoryService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): java.util.UUID =
    tenantResolver.pinOrDefault(principal, null) ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")

  @PostMapping("/mlc")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qms:write:qms")
  fun fileMlc(
    @RequestBody dto: MlcCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MlcView> = ApiResponse.ok(service.fileMlc(hospitalId(principal), dto, principal.userId))

  @GetMapping("/mlc")
  @RequiresPermission("qms:read:qms")
  fun mlc(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MlcView>> = ApiResponse.ok(service.mlcCases(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/births")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qms:write:qms")
  fun fileBirth(
    @RequestBody dto: BirthCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BirthView> = ApiResponse.ok(service.fileBirth(hospitalId(principal), dto, principal.userId))

  @GetMapping("/births")
  @RequiresPermission("qms:read:qms")
  fun births(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BirthView>> = ApiResponse.ok(service.births(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/deaths")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qms:write:qms")
  fun fileDeath(
    @RequestBody dto: DeathCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeathView> = ApiResponse.ok(service.fileDeath(hospitalId(principal), dto, principal.userId))

  @GetMapping("/deaths")
  @RequiresPermission("qms:read:qms")
  fun deaths(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeathView>> = ApiResponse.ok(service.deaths(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/bmw")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qms:write:qms")
  fun logBmw(
    @RequestBody dto: BmwCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BmwView> = ApiResponse.ok(service.logBmw(hospitalId(principal), dto, principal.userId))

  @GetMapping("/bmw")
  @RequiresPermission("qms:read:qms")
  fun bmw(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BmwView>> = ApiResponse.ok(service.bmwLogs(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/idsp")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qms:write:qms")
  fun notifyIdsp(
    @RequestBody dto: IdspCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IdspView> = ApiResponse.ok(service.notifyIdsp(hospitalId(principal), dto, principal.userId))

  @GetMapping("/idsp")
  @RequiresPermission("qms:read:qms")
  fun idsp(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IdspView>> = ApiResponse.ok(service.idspNotifications(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/schedule-h")
  @RequiresPermission("qms:read:qms")
  fun scheduleH(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ScheduleHRegisterRow>> = ApiResponse.ok(service.scheduleHRegister(hospitalId(principal)))

  @GetMapping("/indicators")
  @RequiresPermission("qms:read:qms")
  fun indicators(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StatutoryIndicator>> = ApiResponse.ok(service.indicators(hospitalId(principal)))
}
