package com.squamed.core.maternalchild.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.maternalchild.service.MatChildService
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
@RequestMapping("/api/v1/maternal-child")
class MatChildController(
  private val service: MatChildService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/high-risk")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun highRisk(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildHighRiskDto>> = ApiResponse.ok(service.highRisk(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/high-risk")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun createHighRisk(
    @RequestBody req: MatChildHighRiskRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildHighRiskDto> = ApiResponse.ok(service.createHighRisk(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/high-risk/{id}/status")
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun updateHighRiskStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildHighRiskDto> = ApiResponse.ok(service.updateHighRiskStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/partograms")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun partograms(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildPartogramDto>> = ApiResponse.ok(service.partograms(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/partograms")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun createPartogram(
    @RequestBody req: MatChildPartogramRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildPartogramDto> = ApiResponse.ok(service.createPartogram(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/partograms/{id}/status")
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun updatePartogramStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildPartogramDto> = ApiResponse.ok(service.updatePartogramStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/ctg")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun ctgRecords(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildCtgDto>> = ApiResponse.ok(service.ctgRecords(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/ctg")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun createCtg(
    @RequestBody req: MatChildCtgRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildCtgDto> = ApiResponse.ok(service.createCtg(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ctg/{id}/status")
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun updateCtgStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildCtgDto> = ApiResponse.ok(service.updateCtgStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/deliveries")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun deliveries(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildDeliveryDto>> = ApiResponse.ok(service.deliveries(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/deliveries")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun createDelivery(
    @RequestBody req: MatChildDeliveryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildDeliveryDto> = ApiResponse.ok(service.createDelivery(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/deliveries/{id}/status")
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun updateDeliveryStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildDeliveryDto> = ApiResponse.ok(service.updateDeliveryStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/mtp")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun mtpCases(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildMtpDto>> = ApiResponse.ok(service.mtpCases(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/mtp")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun createMtp(
    @RequestBody req: MatChildMtpRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildMtpDto> = ApiResponse.ok(service.createMtp(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/mtp/{id}/status")
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun updateMtpStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildMtpDto> = ApiResponse.ok(service.updateMtpStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/pcpndt-forms")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun pcpndtForms(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildPcpndtDto>> = ApiResponse.ok(service.pcpndtForms(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/pcpndt-forms")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:manage:pcpndt")
  @Transactional
  fun createPcpndtForm(
    @RequestBody req: MatChildPcpndtRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildPcpndtDto> = ApiResponse.ok(service.createPcpndtForm(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pcpndt-forms/{id}/status")
  @RequiresPermission("maternalchild:manage:pcpndt")
  @Transactional
  fun updatePcpndtStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildPcpndtDto> = ApiResponse.ok(service.updatePcpndtStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/nicu")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun nicuAdmissions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildNicuDto>> = ApiResponse.ok(service.nicuAdmissions(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/nicu")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun createNicuAdmission(
    @RequestBody req: MatChildNicuRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildNicuDto> = ApiResponse.ok(service.createNicuAdmission(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/nicu/{id}/status")
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun updateNicuStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildNicuDto> = ApiResponse.ok(service.updateNicuStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/kmc")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun kmcRecords(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildKmcDto>> = ApiResponse.ok(service.kmcRecords(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/kmc")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun createKmc(
    @RequestBody req: MatChildKmcRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildKmcDto> = ApiResponse.ok(service.createKmc(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/kmc/{id}/status")
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun updateKmcStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildKmcDto> = ApiResponse.ok(service.updateKmcStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/mcp-cards")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun mcpCards(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildMcpCardDto>> = ApiResponse.ok(service.mcpCards(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/mcp-cards")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun createMcpCard(
    @RequestBody req: MatChildMcpCardRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildMcpCardDto> = ApiResponse.ok(service.createMcpCard(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/mcp-cards/{id}/status")
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun updateMcpCardStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildMcpCardDto> = ApiResponse.ok(service.updateMcpCardStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/referral-transport")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun referralTransport(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildReferralTransportDto>> =
    ApiResponse.ok(service.referralTransport(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/referral-transport")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun createReferralTransport(
    @RequestBody req: MatChildReferralTransportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildReferralTransportDto> = ApiResponse.ok(service.createReferralTransport(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/referral-transport/{id}/status")
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun updateReferralTransportStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildReferralTransportDto> = ApiResponse.ok(service.updateReferralTransportStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/imnci")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun imnciAssessments(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildImnciDto>> = ApiResponse.ok(service.imnciAssessments(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/imnci")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun createImnci(
    @RequestBody req: MatChildImnciRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildImnciDto> = ApiResponse.ok(service.createImnci(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/imnci/{id}/status")
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun updateImnciStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildImnciDto> = ApiResponse.ok(service.updateImnciStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/malnutrition")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun malnutrition(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildMalnutritionDto>> = ApiResponse.ok(service.malnutrition(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/malnutrition")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun createMalnutrition(
    @RequestBody req: MatChildMalnutritionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildMalnutritionDto> = ApiResponse.ok(service.createMalnutrition(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/malnutrition/{id}/status")
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun updateMalnutritionStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildMalnutritionDto> = ApiResponse.ok(service.updateMalnutritionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/uip")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun uipImmunizations(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildUipDto>> = ApiResponse.ok(service.uipImmunizations(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/uip")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun createUipImmunization(
    @RequestBody req: MatChildUipRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildUipDto> = ApiResponse.ok(service.createUipImmunization(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/uip/{id}/status")
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun updateUipStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildUipDto> = ApiResponse.ok(service.updateUipStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/growth")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun growthEntries(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildGrowthDto>> = ApiResponse.ok(service.growthEntries(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/growth")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun createGrowthEntry(
    @RequestBody req: MatChildGrowthRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildGrowthDto> = ApiResponse.ok(service.createGrowthEntry(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/growth/{id}/status")
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun updateGrowthStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildGrowthDto> = ApiResponse.ok(service.updateGrowthStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/paediatric-dose")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun paediatricDoseChecks(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MatChildPaediatricDoseDto>> =
    ApiResponse.ok(service.paediatricDoseChecks(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/paediatric-dose")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun createPaediatricDoseCheck(
    @RequestBody req: MatChildPaediatricDoseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildPaediatricDoseDto> = ApiResponse.ok(service.createPaediatricDoseCheck(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/paediatric-dose/{id}/status")
  @RequiresPermission("maternalchild:write:case")
  @Transactional
  fun updatePaediatricDoseStatus(
    @PathVariable id: UUID,
    @RequestBody req: MatChildStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MatChildPaediatricDoseDto> = ApiResponse.ok(service.updatePaediatricDoseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("maternalchild:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
