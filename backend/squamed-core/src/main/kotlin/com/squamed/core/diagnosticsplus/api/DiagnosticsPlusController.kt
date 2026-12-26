package com.squamed.core.diagnosticsplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.diagnosticsplus.service.DiagPlusService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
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
@RequestMapping("/api/v1/diagnostics-plus")
class DiagPlusController(
  private val service: DiagPlusService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/histopath")
  @RequiresPermission("diagnosticsplus:read:case")
  @Transactional(readOnly = true)
  fun histopath(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DiagPlusHistopathDto>> = ApiResponse.ok(service.histopath(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/histopath")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("diagnosticsplus:write:case")
  @Transactional
  fun createHistopath(
    @RequestBody req: DiagPlusHistopathRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagPlusHistopathDto> = ApiResponse.ok(service.createHistopath(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/histopath/{id}/status")
  @RequiresPermission("diagnosticsplus:write:case")
  @Transactional
  fun updateHistopathStatus(
    @PathVariable id: UUID,
    @RequestBody req: DiagPlusHistopathStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagPlusHistopathDto> = ApiResponse.ok(service.updateHistopathStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/micro")
  @RequiresPermission("diagnosticsplus:read:case")
  @Transactional(readOnly = true)
  fun micro(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DiagPlusMicroDto>> = ApiResponse.ok(service.micro(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/micro")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("diagnosticsplus:write:case")
  @Transactional
  fun createMicro(
    @RequestBody req: DiagPlusMicroRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagPlusMicroDto> = ApiResponse.ok(service.createMicro(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/micro/{id}/status")
  @RequiresPermission("diagnosticsplus:write:case")
  @Transactional
  fun updateMicroStatus(
    @PathVariable id: UUID,
    @RequestBody req: DiagPlusMicroStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagPlusMicroDto> = ApiResponse.ok(service.updateMicroStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/molecular")
  @RequiresPermission("diagnosticsplus:read:case")
  @Transactional(readOnly = true)
  fun molecular(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DiagPlusMolecularDto>> = ApiResponse.ok(service.molecular(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/molecular")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("diagnosticsplus:write:case")
  @Transactional
  fun createMolecular(
    @RequestBody req: DiagPlusMolecularRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagPlusMolecularDto> = ApiResponse.ok(service.createMolecular(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/molecular/{id}/status")
  @RequiresPermission("diagnosticsplus:write:case")
  @Transactional
  fun updateMolecularStatus(
    @PathVariable id: UUID,
    @RequestBody req: DiagPlusMolecularStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagPlusMolecularDto> = ApiResponse.ok(service.updateMolecularStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/phlebotomy")
  @RequiresPermission("diagnosticsplus:read:case")
  @Transactional(readOnly = true)
  fun phlebotomy(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DiagPlusPhlebotomyDto>> = ApiResponse.ok(service.phlebotomy(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/phlebotomy")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("diagnosticsplus:write:case")
  @Transactional
  fun createPhlebotomy(
    @RequestBody req: DiagPlusPhlebotomyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagPlusPhlebotomyDto> = ApiResponse.ok(service.createPhlebotomy(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/phlebotomy/{id}/status")
  @RequiresPermission("diagnosticsplus:write:case")
  @Transactional
  fun updatePhlebotomyStatus(
    @PathVariable id: UUID,
    @RequestBody req: DiagPlusPhlebotomyStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagPlusPhlebotomyDto> = ApiResponse.ok(service.updatePhlebotomyStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/teleradiology")
  @RequiresPermission("diagnosticsplus:read:case")
  @Transactional(readOnly = true)
  fun teleradiology(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DiagPlusTeleradiologyDto>> = ApiResponse.ok(service.teleradiology(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/teleradiology")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("diagnosticsplus:write:case")
  @Transactional
  fun createTeleradiology(
    @RequestBody req: DiagPlusTeleradiologyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagPlusTeleradiologyDto> = ApiResponse.ok(service.createTeleradiology(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/teleradiology/{id}/status")
  @RequiresPermission("diagnosticsplus:write:case")
  @Transactional
  fun updateTeleradiologyStatus(
    @PathVariable id: UUID,
    @RequestBody req: DiagPlusTeleradiologyStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagPlusTeleradiologyDto> = ApiResponse.ok(service.updateTeleradiologyStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/radiation-dose")
  @RequiresPermission("diagnosticsplus:read:case")
  @Transactional(readOnly = true)
  fun radiationDose(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DiagPlusRadiationDoseDto>> = ApiResponse.ok(service.radiationDose(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/radiation-dose")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("diagnosticsplus:write:case")
  @Transactional
  fun createRadiationDose(
    @RequestBody req: DiagPlusRadiationDoseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagPlusRadiationDoseDto> = ApiResponse.ok(service.createRadiationDose(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/contrast-consents")
  @RequiresPermission("diagnosticsplus:read:case")
  @Transactional(readOnly = true)
  fun contrastConsents(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DiagPlusContrastConsentDto>> = ApiResponse.ok(service.contrastConsents(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/contrast-consents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("diagnosticsplus:write:case")
  @Transactional
  fun createContrastConsent(
    @RequestBody req: DiagPlusContrastConsentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagPlusContrastConsentDto> = ApiResponse.ok(service.createContrastConsent(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/contrast-consents/{id}/status")
  @RequiresPermission("diagnosticsplus:write:case")
  @Transactional
  fun updateContrastStatus(
    @PathVariable id: UUID,
    @RequestBody req: DiagPlusContrastStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagPlusContrastConsentDto> = ApiResponse.ok(service.updateContrastStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/dicom-links")
  @RequiresPermission("diagnosticsplus:read:case")
  @Transactional(readOnly = true)
  fun dicomLinks(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DiagPlusDicomLinkDto>> = ApiResponse.ok(service.dicomLinks(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/dicom-links")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("diagnosticsplus:manage:dicom")
  @Transactional
  fun createDicomLink(
    @RequestBody req: DiagPlusDicomLinkRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagPlusDicomLinkDto> = ApiResponse.ok(service.createDicomLink(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("diagnosticsplus:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
