package com.squamed.core.licenceops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.licenceops.service.LicenceOpsService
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
@RequestMapping("/api/v1/licence-ops")
class LicenceOpsController(
  private val service: LicenceOpsService,
  private val tenantResolver: TenantResolver,
) {
  private fun scope(principal: SquamedPrincipal): UUID? = tenantResolver.pin(principal, null)

  // --- licences --------------------------------------------------------------
  @GetMapping("/licences")
  @RequiresPermission("licenceops:read:licence")
  @Transactional(readOnly = true)
  fun licences(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "licenceType", required = false) licenceType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LicenceView>> = ApiResponse.ok(service.listLicences(scope(principal), status, licenceType))

  @PostMapping("/licences")
  @RequiresPermission("licenceops:write:licence")
  @Transactional
  fun createLicence(
    @RequestBody dto: LicenceCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LicenceView> = ApiResponse.ok(service.createLicence(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/licences/{id}/verify")
  @RequiresPermission("licenceops:write:licence")
  @Transactional
  fun verifyLicence(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LicenceView> = ApiResponse.ok(service.verifyLicence(scope(principal), id, principal.userId))

  @PatchMapping("/licences/{id}/status")
  @RequiresPermission("licenceops:write:licence")
  @Transactional
  fun updateLicenceStatus(
    @PathVariable id: UUID,
    @RequestBody dto: LicenceStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LicenceView> = ApiResponse.ok(service.updateLicenceStatus(scope(principal), id, dto, principal.userId))

  // --- inspections -----------------------------------------------------------
  @GetMapping("/inspections")
  @RequiresPermission("licenceops:read:licence")
  @Transactional(readOnly = true)
  fun inspections(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "inspectionType", required = false) inspectionType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InspectionView>> = ApiResponse.ok(service.listInspections(scope(principal), status, inspectionType))

  @PostMapping("/inspections")
  @RequiresPermission("licenceops:write:licence")
  @Transactional
  fun createInspection(
    @RequestBody dto: InspectionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InspectionView> = ApiResponse.ok(service.createInspection(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/inspections/{id}/status")
  @RequiresPermission("licenceops:approve:inspection")
  @Transactional
  fun updateInspectionStatus(
    @PathVariable id: UUID,
    @RequestBody dto: InspectionStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InspectionView> = ApiResponse.ok(service.updateInspectionStatus(scope(principal), id, dto, principal.userId))

  // --- corrective actions ----------------------------------------------------
  @GetMapping("/actions")
  @RequiresPermission("licenceops:read:licence")
  @Transactional(readOnly = true)
  fun actions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "severity", required = false) severity: String?,
    @RequestParam(name = "inspectionId", required = false) inspectionId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ActionView>> = ApiResponse.ok(service.listActions(scope(principal), status, severity, inspectionId))

  @PostMapping("/actions")
  @RequiresPermission("licenceops:write:licence")
  @Transactional
  fun createAction(
    @RequestBody dto: ActionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ActionView> = ApiResponse.ok(service.createAction(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/actions/{id}/status")
  @RequiresPermission("licenceops:write:licence")
  @Transactional
  fun updateActionStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ActionStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ActionView> = ApiResponse.ok(service.updateActionStatus(scope(principal), id, dto, principal.userId))

  // --- compliance evidence ---------------------------------------------------
  @GetMapping("/evidence")
  @RequiresPermission("licenceops:read:licence")
  @Transactional(readOnly = true)
  fun evidence(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "licenceId", required = false) licenceId: UUID?,
    @RequestParam(name = "inspectionId", required = false) inspectionId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EvidenceView>> = ApiResponse.ok(service.listEvidence(scope(principal), status, licenceId, inspectionId))

  @PostMapping("/evidence")
  @RequiresPermission("licenceops:write:licence")
  @Transactional
  fun createEvidence(
    @RequestBody dto: EvidenceCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EvidenceView> = ApiResponse.ok(service.createEvidence(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/evidence/{id}/status")
  @RequiresPermission("licenceops:write:licence")
  @Transactional
  fun updateEvidenceStatus(
    @PathVariable id: UUID,
    @RequestBody dto: EvidenceStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EvidenceView> = ApiResponse.ok(service.updateEvidenceStatus(scope(principal), id, dto, principal.userId))

  // --- summary ---------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("licenceops:read:licence")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LicenceOpsSummaryView> = ApiResponse.ok(service.summary(scope(principal)))
}
