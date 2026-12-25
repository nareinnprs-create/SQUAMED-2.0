package com.squamed.core.mrdops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.mrdops.service.MrdOpsService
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

/** India Consent & MRD / Medico-Legal depth module (IND-13 / IND-14 / CLN-22). */
@RestController
@RequestMapping("/api/v1/mrd-ops")
class MrdOpsController(
  private val service: MrdOpsService,
  private val tenantResolver: TenantResolver,
) {
  // --- Medical record charts -------------------------------------------------

  @GetMapping("/charts")
  @RequiresPermission("mrdops:read:case")
  @Transactional(readOnly = true)
  fun listCharts(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChartView>> = ApiResponse.ok(service.listCharts(patientId, status, principal.hospitalId))

  @PostMapping("/charts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mrdops:write:case")
  @Transactional
  fun createChart(
    @RequestBody dto: ChartCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChartView> = ApiResponse.ok(service.createChart(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @PatchMapping("/charts/{id}/status")
  @RequiresPermission("mrdops:write:case")
  @Transactional
  fun updateChartStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ChartStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChartView> = ApiResponse.ok(service.updateChartStatus(id, dto, principal.userId, principal.hospitalId))

  // --- Record release --------------------------------------------------------

  @GetMapping("/releases")
  @RequiresPermission("mrdops:read:case")
  @Transactional(readOnly = true)
  fun listReleases(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReleaseView>> = ApiResponse.ok(service.listReleases(status, patientId, principal.hospitalId))

  @PostMapping("/releases")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mrdops:write:case")
  @Transactional
  fun createRelease(
    @RequestBody dto: ReleaseCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReleaseView> = ApiResponse.ok(service.createRelease(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @PatchMapping("/releases/{id}/status")
  @RequiresPermission("mrdops:manage:release")
  @Transactional
  fun updateReleaseStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ReleaseStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReleaseView> = ApiResponse.ok(service.updateReleaseStatus(id, dto, principal.userId, principal.hospitalId))

  // --- Medical certificates --------------------------------------------------

  @GetMapping("/certificates")
  @RequiresPermission("mrdops:read:case")
  @Transactional(readOnly = true)
  fun listCertificates(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "certificateType", required = false) certificateType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CertificateView>> = ApiResponse.ok(service.listCertificates(patientId, certificateType, principal.hospitalId))

  @PostMapping("/certificates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mrdops:write:case")
  @Transactional
  fun createCertificate(
    @RequestBody dto: CertificateCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CertificateView> = ApiResponse.ok(service.createCertificate(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @PatchMapping("/certificates/{id}/cancel")
  @RequiresPermission("mrdops:write:case")
  @Transactional
  fun cancelCertificate(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: CertificateCancelDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CertificateView> = ApiResponse.ok(service.cancelCertificate(id, dto, principal.userId, principal.hospitalId))

  // --- Court summons ---------------------------------------------------------

  @GetMapping("/court-summons")
  @RequiresPermission("mrdops:read:case")
  @Transactional(readOnly = true)
  fun listCourtSummons(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CourtSummonsView>> = ApiResponse.ok(service.listCourtSummons(status, patientId, principal.hospitalId))

  @PostMapping("/court-summons")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mrdops:write:case")
  @Transactional
  fun createCourtSummons(
    @RequestBody dto: CourtSummonsCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CourtSummonsView> = ApiResponse.ok(service.createCourtSummons(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @PatchMapping("/court-summons/{id}/status")
  @RequiresPermission("mrdops:write:case")
  @Transactional
  fun updateCourtSummonsStatus(
    @PathVariable id: UUID,
    @RequestBody dto: CourtSummonsStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CourtSummonsView> = ApiResponse.ok(service.updateCourtSummonsStatus(id, dto, principal.userId, principal.hospitalId))

  // --- Consent records -------------------------------------------------------

  @GetMapping("/consents")
  @RequiresPermission("mrdops:read:case")
  @Transactional(readOnly = true)
  fun listConsents(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "consentType", required = false) consentType: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentRecordView>> = ApiResponse.ok(service.listConsents(patientId, consentType, status, principal.hospitalId))

  @PostMapping("/consents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mrdops:write:case")
  @Transactional
  fun createConsent(
    @RequestBody dto: ConsentCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentRecordView> = ApiResponse.ok(service.createConsent(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @PatchMapping("/consents/{id}/sign")
  @RequiresPermission("mrdops:write:case")
  @Transactional
  fun signConsent(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: ConsentSignDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentRecordView> = ApiResponse.ok(service.signConsent(id, dto ?: ConsentSignDto(), principal.userId, principal.hospitalId))

  @PatchMapping("/consents/{id}/withdraw")
  @RequiresPermission("mrdops:write:case")
  @Transactional
  fun withdrawConsent(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: ConsentWithdrawDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentRecordView> = ApiResponse.ok(service.withdrawConsent(id, dto, principal.userId, principal.hospitalId))

  // --- Summary ---------------------------------------------------------------

  @GetMapping("/summary")
  @RequiresPermission("mrdops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MrdOpsSummaryView> = ApiResponse.ok(service.summary(principal.hospitalId))
}
