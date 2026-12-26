package com.squamed.core.oncoplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.oncoplus.service.OncoPlusService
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
@RequestMapping("/api/v1/onco-plus")
class OncoPlusController(
  private val service: OncoPlusService,
  private val tenantResolver: TenantResolver,
) {
  // --- Radiotherapy --------------------------------------------------------
  @GetMapping("/radiotherapy")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun radiotherapy(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OncoPlusRadiotherapyDto>> = ApiResponse.ok(service.radiotherapy(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/radiotherapy")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun createRadiotherapy(
    @RequestBody req: OncoPlusRadiotherapyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusRadiotherapyDto> = ApiResponse.ok(service.createRadiotherapy(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/radiotherapy/{id}/status")
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun updateRadiotherapyStatus(
    @PathVariable id: UUID,
    @RequestBody req: OncoPlusRadiotherapyStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusRadiotherapyDto> = ApiResponse.ok(service.updateRadiotherapyStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Nuclear medicine ----------------------------------------------------
  @GetMapping("/nuclear-medicine")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun nuclearMedicine(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OncoPlusNuclearMedicineDto>> = ApiResponse.ok(service.nuclearMedicine(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/nuclear-medicine")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun createNuclearMedicine(
    @RequestBody req: OncoPlusNuclearMedicineRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusNuclearMedicineDto> = ApiResponse.ok(service.createNuclearMedicine(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/nuclear-medicine/{id}/status")
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun updateNuclearStatus(
    @PathVariable id: UUID,
    @RequestBody req: OncoPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusNuclearMedicineDto> = ApiResponse.ok(service.updateNuclearStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Tumour board --------------------------------------------------------
  @GetMapping("/tumour-board")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun tumourBoard(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OncoPlusTumourBoardDto>> = ApiResponse.ok(service.tumourBoard(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/tumour-board")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun createTumourBoard(
    @RequestBody req: OncoPlusTumourBoardRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusTumourBoardDto> = ApiResponse.ok(service.createTumourBoard(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/tumour-board/{id}/status")
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun updateTumourBoardStatus(
    @PathVariable id: UUID,
    @RequestBody req: OncoPlusTumourBoardStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusTumourBoardDto> = ApiResponse.ok(service.updateTumourBoardStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Cancer registry -----------------------------------------------------
  @GetMapping("/cancer-registry")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun cancerRegistry(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OncoPlusCancerRegistryDto>> = ApiResponse.ok(service.cancerRegistry(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/cancer-registry")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun createCancerRegistry(
    @RequestBody req: OncoPlusCancerRegistryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusCancerRegistryDto> = ApiResponse.ok(service.createCancerRegistry(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cancer-registry/{id}/status")
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun updateRegistryStatus(
    @PathVariable id: UUID,
    @RequestBody req: OncoPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusCancerRegistryDto> = ApiResponse.ok(service.updateRegistryStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Survivorship --------------------------------------------------------
  @GetMapping("/survivorship")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun survivorship(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OncoPlusSurvivorshipDto>> = ApiResponse.ok(service.survivorship(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/survivorship")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun createSurvivorship(
    @RequestBody req: OncoPlusSurvivorshipRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusSurvivorshipDto> = ApiResponse.ok(service.createSurvivorship(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/survivorship/{id}/status")
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun updateSurvivorshipStatus(
    @PathVariable id: UUID,
    @RequestBody req: OncoPlusSurvivorshipStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusSurvivorshipDto> = ApiResponse.ok(service.updateSurvivorshipStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Clinical trials -----------------------------------------------------
  @GetMapping("/clinical-trials")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun clinicalTrials(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OncoPlusClinicalTrialDto>> = ApiResponse.ok(service.clinicalTrials(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/clinical-trials")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun createClinicalTrial(
    @RequestBody req: OncoPlusClinicalTrialRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusClinicalTrialDto> = ApiResponse.ok(service.createClinicalTrial(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/clinical-trials/{id}/status")
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun updateTrialStatus(
    @PathVariable id: UUID,
    @RequestBody req: OncoPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusClinicalTrialDto> = ApiResponse.ok(service.updateTrialStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Nutrition -----------------------------------------------------------
  @GetMapping("/nutrition")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun nutrition(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OncoPlusNutritionDto>> = ApiResponse.ok(service.nutrition(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/nutrition")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun createNutrition(
    @RequestBody req: OncoPlusNutritionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusNutritionDto> = ApiResponse.ok(service.createNutrition(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/nutrition/{id}/status")
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun updateNutritionStatus(
    @PathVariable id: UUID,
    @RequestBody req: OncoPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusNutritionDto> = ApiResponse.ok(service.updateNutritionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Chemo cycles --------------------------------------------------------
  @GetMapping("/chemo-cycles")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun chemoCycles(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OncoPlusChemoCycleDto>> = ApiResponse.ok(service.chemoCycles(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/chemo-cycles")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun createChemoCycle(
    @RequestBody req: OncoPlusChemoCycleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusChemoCycleDto> = ApiResponse.ok(service.createChemoCycle(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/chemo-cycles/{id}/status")
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun updateChemoStatus(
    @PathVariable id: UUID,
    @RequestBody req: OncoPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusChemoCycleDto> = ApiResponse.ok(service.updateChemoStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Transplant workup ---------------------------------------------------
  @GetMapping("/transplant-workup")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun transplantWorkup(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OncoPlusTransplantWorkupDto>> = ApiResponse.ok(service.transplantWorkup(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/transplant-workup")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncoplus:manage:transplant")
  @Transactional
  fun createTransplantWorkup(
    @RequestBody req: OncoPlusTransplantWorkupRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusTransplantWorkupDto> = ApiResponse.ok(service.createTransplantWorkup(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/transplant-workup/{id}/status")
  @RequiresPermission("oncoplus:manage:transplant")
  @Transactional
  fun updateWorkupStatus(
    @PathVariable id: UUID,
    @RequestBody req: OncoPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusTransplantWorkupDto> = ApiResponse.ok(service.updateWorkupStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- NOTTO ---------------------------------------------------------------
  @GetMapping("/notto")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun notto(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OncoPlusNottoDto>> = ApiResponse.ok(service.notto(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/notto")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncoplus:manage:transplant")
  @Transactional
  fun createNotto(
    @RequestBody req: OncoPlusNottoRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusNottoDto> = ApiResponse.ok(service.createNotto(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/notto/{id}/status")
  @RequiresPermission("oncoplus:manage:transplant")
  @Transactional
  fun updateNottoStatus(
    @PathVariable id: UUID,
    @RequestBody req: OncoPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusNottoDto> = ApiResponse.ok(service.updateNottoStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Brain death ---------------------------------------------------------
  @GetMapping("/brain-death")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun brainDeath(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OncoPlusBrainDeathDto>> = ApiResponse.ok(service.brainDeath(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/brain-death")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncoplus:manage:transplant")
  @Transactional
  fun createBrainDeath(
    @RequestBody req: OncoPlusBrainDeathRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusBrainDeathDto> = ApiResponse.ok(service.createBrainDeath(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/brain-death/{id}/status")
  @RequiresPermission("oncoplus:manage:transplant")
  @Transactional
  fun updateBrainDeathStatus(
    @PathVariable id: UUID,
    @RequestBody req: OncoPlusBrainDeathStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusBrainDeathDto> = ApiResponse.ok(service.updateBrainDeathStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Immunosuppression ---------------------------------------------------
  @GetMapping("/immunosuppression")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun immunosuppression(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OncoPlusImmunosuppressionDto>> =
    ApiResponse.ok(service.immunosuppression(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/immunosuppression")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncoplus:manage:transplant")
  @Transactional
  fun createImmunosuppression(
    @RequestBody req: OncoPlusImmunosuppressionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusImmunosuppressionDto> = ApiResponse.ok(service.createImmunosuppression(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/immunosuppression/{id}/status")
  @RequiresPermission("oncoplus:manage:transplant")
  @Transactional
  fun updateImmunosuppressionStatus(
    @PathVariable id: UUID,
    @RequestBody req: OncoPlusImmunosuppressionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusImmunosuppressionDto> = ApiResponse.ok(service.updateImmunosuppressionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- STEMI ---------------------------------------------------------------
  @GetMapping("/stemi")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun stemi(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OncoPlusStemiDto>> = ApiResponse.ok(service.stemi(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/stemi")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun createStemi(
    @RequestBody req: OncoPlusStemiRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusStemiDto> = ApiResponse.ok(service.createStemi(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/stemi/{id}/status")
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun updateStemiStatus(
    @PathVariable id: UUID,
    @RequestBody req: OncoPlusStemiStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusStemiDto> = ApiResponse.ok(service.updateStemiStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Cath recovery -------------------------------------------------------
  @GetMapping("/cath-recovery")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun cathRecovery(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OncoPlusCathRecoveryDto>> = ApiResponse.ok(service.cathRecovery(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/cath-recovery")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun createCathRecovery(
    @RequestBody req: OncoPlusCathRecoveryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusCathRecoveryDto> = ApiResponse.ok(service.createCathRecovery(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cath-recovery/{id}/status")
  @RequiresPermission("oncoplus:write:case")
  @Transactional
  fun updateCathRecoveryStatus(
    @PathVariable id: UUID,
    @RequestBody req: OncoPlusCathRecoveryStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncoPlusCathRecoveryDto> = ApiResponse.ok(service.updateCathRecoveryStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("oncoplus:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
