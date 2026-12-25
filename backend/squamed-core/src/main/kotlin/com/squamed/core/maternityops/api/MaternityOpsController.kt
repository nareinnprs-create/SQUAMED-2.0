package com.squamed.core.maternityops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.maternityops.service.MaternityOpsService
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
import java.time.Instant
import java.util.UUID

@RestController
@RequestMapping("/api/v1/maternity-ops")
class MaternityOpsController(
  private val service: MaternityOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/pregnancies")
  @RequiresPermission("maternityops:read:case")
  @Transactional(readOnly = true)
  fun listPregnancies(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "riskLevel", required = false) riskLevel: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HighRiskPregnancyView>> = ApiResponse.ok(service.listPregnancies(status, riskLevel, principal.hospitalId))

  @PostMapping("/pregnancies")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternityops:write:case")
  @Transactional
  fun createPregnancy(
    @RequestBody dto: HighRiskPregnancyCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HighRiskPregnancyView> = ApiResponse.ok(service.createPregnancy(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @PatchMapping("/pregnancies/{id}/status")
  @RequiresPermission("maternityops:write:case")
  @Transactional
  fun updatePregnancyStatus(
    @PathVariable id: UUID,
    @RequestBody dto: HighRiskPregnancyStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HighRiskPregnancyView> = ApiResponse.ok(service.updatePregnancyStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/partogram")
  @RequiresPermission("maternityops:read:case")
  @Transactional(readOnly = true)
  fun listPartogram(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) from: Instant?,
    @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) to: Instant?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PartogramRecordView>> = ApiResponse.ok(service.listPartogram(patientId, from, to, principal.hospitalId))

  @PostMapping("/partogram")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternityops:write:case")
  @Transactional
  fun createPartogram(
    @RequestBody dto: PartogramRecordCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PartogramRecordView> = ApiResponse.ok(service.createPartogram(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @GetMapping("/deliveries")
  @RequiresPermission("maternityops:read:case")
  @Transactional(readOnly = true)
  fun listDeliveries(
    @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) from: Instant?,
    @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) to: Instant?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeliveryRecordView>> = ApiResponse.ok(service.listDeliveries(from, to, principal.hospitalId))

  @PostMapping("/deliveries")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternityops:write:case")
  @Transactional
  fun createDelivery(
    @RequestBody dto: DeliveryRecordCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeliveryRecordView> = ApiResponse.ok(service.createDelivery(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @GetMapping("/mtp")
  @RequiresPermission("maternityops:read:case")
  @Transactional(readOnly = true)
  fun listMtp(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MtpRecordView>> = ApiResponse.ok(service.listMtp(principal.hospitalId))

  @PostMapping("/mtp")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternityops:write:case")
  @Transactional
  fun createMtp(
    @RequestBody dto: MtpRecordCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MtpRecordView> = ApiResponse.ok(service.createMtp(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @GetMapping("/nicu")
  @RequiresPermission("maternityops:read:case")
  @Transactional(readOnly = true)
  fun listNicu(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NicuAdmissionView>> = ApiResponse.ok(service.listNicu(status, principal.hospitalId))

  @PostMapping("/nicu")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternityops:write:case")
  @Transactional
  fun createNicu(
    @RequestBody dto: NicuAdmissionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NicuAdmissionView> = ApiResponse.ok(service.createNicu(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @PatchMapping("/nicu/{id}/status")
  @RequiresPermission("maternityops:write:case")
  @Transactional
  fun updateNicuStatus(
    @PathVariable id: UUID,
    @RequestBody dto: NicuStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NicuAdmissionView> = ApiResponse.ok(service.updateNicuStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/summary")
  @RequiresPermission("maternityops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MaternityOpsSummaryView> = ApiResponse.ok(service.summary(principal.hospitalId))
}
