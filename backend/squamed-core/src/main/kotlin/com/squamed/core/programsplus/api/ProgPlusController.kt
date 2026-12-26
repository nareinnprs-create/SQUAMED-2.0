package com.squamed.core.programsplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.programsplus.service.ProgPlusService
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
@RequestMapping("/api/v1/programs-plus")
class ProgPlusController(
  private val service: ProgPlusService,
  private val tenantResolver: TenantResolver,
) {
  // --- HIV / ICTC ----------------------------------------------------------
  @GetMapping("/hiv-ictc")
  @RequiresPermission("programsplus:read:case")
  @Transactional(readOnly = true)
  fun hivIctc(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProgPlusHivIctcDto>> = ApiResponse.ok(service.hivIctc(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/hiv-ictc")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun createHivIctc(
    @RequestBody req: ProgPlusHivIctcRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusHivIctcDto> = ApiResponse.ok(service.createHivIctc(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/hiv-ictc/{id}/status")
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun updateHivIctcStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProgPlusHivStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusHivIctcDto> = ApiResponse.ok(service.updateHivIctcStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Vector-borne --------------------------------------------------------
  @GetMapping("/vector-borne")
  @RequiresPermission("programsplus:read:case")
  @Transactional(readOnly = true)
  fun vectorBorne(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "disease", required = false) disease: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProgPlusVectorDto>> = ApiResponse.ok(service.vectorBorne(tenantResolver.pinOrDefault(principal, null), patientId, status, disease))

  @PostMapping("/vector-borne")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programsplus:manage:reporting")
  @Transactional
  fun createVectorBorne(
    @RequestBody req: ProgPlusVectorRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusVectorDto> = ApiResponse.ok(service.createVectorBorne(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/vector-borne/{id}/status")
  @RequiresPermission("programsplus:manage:reporting")
  @Transactional
  fun updateVectorBorneStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProgPlusVectorStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusVectorDto> = ApiResponse.ok(service.updateVectorBorneStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Rabies --------------------------------------------------------------
  @GetMapping("/rabies")
  @RequiresPermission("programsplus:read:case")
  @Transactional(readOnly = true)
  fun rabies(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProgPlusRabiesDto>> = ApiResponse.ok(service.rabies(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/rabies")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun createRabies(
    @RequestBody req: ProgPlusRabiesRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusRabiesDto> = ApiResponse.ok(service.createRabies(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/rabies/{id}/status")
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun updateRabiesStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProgPlusRabiesStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusRabiesDto> = ApiResponse.ok(service.updateRabiesStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Hepatitis -----------------------------------------------------------
  @GetMapping("/hepatitis")
  @RequiresPermission("programsplus:read:case")
  @Transactional(readOnly = true)
  fun hepatitis(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProgPlusHepatitisDto>> = ApiResponse.ok(service.hepatitis(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/hepatitis")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun createHepatitis(
    @RequestBody req: ProgPlusHepatitisRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusHepatitisDto> = ApiResponse.ok(service.createHepatitis(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/hepatitis/{id}/status")
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun updateHepatitisStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProgPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusHepatitisDto> = ApiResponse.ok(service.updateHepatitisStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- STI -----------------------------------------------------------------
  @GetMapping("/sti")
  @RequiresPermission("programsplus:read:case")
  @Transactional(readOnly = true)
  fun sti(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProgPlusStiDto>> = ApiResponse.ok(service.sti(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/sti")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun createSti(
    @RequestBody req: ProgPlusStiRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusStiDto> = ApiResponse.ok(service.createSti(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/sti/{id}/status")
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun updateStiStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProgPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusStiDto> = ApiResponse.ok(service.updateStiStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- AEFI ----------------------------------------------------------------
  @GetMapping("/aefi")
  @RequiresPermission("programsplus:read:case")
  @Transactional(readOnly = true)
  fun aefi(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProgPlusAefiDto>> = ApiResponse.ok(service.aefi(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/aefi")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programsplus:manage:reporting")
  @Transactional
  fun createAefi(
    @RequestBody req: ProgPlusAefiRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusAefiDto> = ApiResponse.ok(service.createAefi(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/aefi/{id}/status")
  @RequiresPermission("programsplus:manage:reporting")
  @Transactional
  fun updateAefiStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProgPlusAefiStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusAefiDto> = ApiResponse.ok(service.updateAefiStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- NPPCD ---------------------------------------------------------------
  @GetMapping("/nppcd")
  @RequiresPermission("programsplus:read:case")
  @Transactional(readOnly = true)
  fun nppcd(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProgPlusNppcdDto>> = ApiResponse.ok(service.nppcd(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/nppcd")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun createNppcd(
    @RequestBody req: ProgPlusNppcdRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusNppcdDto> = ApiResponse.ok(service.createNppcd(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/nppcd/{id}/status")
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun updateNppcdStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProgPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusNppcdDto> = ApiResponse.ok(service.updateNppcdStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Rare disease --------------------------------------------------------
  @GetMapping("/rare-disease")
  @RequiresPermission("programsplus:read:case")
  @Transactional(readOnly = true)
  fun rareDisease(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProgPlusRareDiseaseDto>> = ApiResponse.ok(service.rareDisease(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/rare-disease")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun createRareDisease(
    @RequestBody req: ProgPlusRareDiseaseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusRareDiseaseDto> = ApiResponse.ok(service.createRareDisease(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/rare-disease/{id}/status")
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun updateRareDiseaseStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProgPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusRareDiseaseDto> = ApiResponse.ok(service.updateRareDiseaseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- HWC visits ----------------------------------------------------------
  @GetMapping("/hwc-visits")
  @RequiresPermission("programsplus:read:case")
  @Transactional(readOnly = true)
  fun hwcVisits(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProgPlusHwcVisitDto>> = ApiResponse.ok(service.hwcVisits(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/hwc-visits")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun createHwcVisit(
    @RequestBody req: ProgPlusHwcVisitRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusHwcVisitDto> = ApiResponse.ok(service.createHwcVisit(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/hwc-visits/{id}/status")
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun updateHwcVisitStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProgPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusHwcVisitDto> = ApiResponse.ok(service.updateHwcVisitStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Nikshay -------------------------------------------------------------
  @GetMapping("/nikshay")
  @RequiresPermission("programsplus:read:case")
  @Transactional(readOnly = true)
  fun nikshay(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProgPlusNikshayDto>> = ApiResponse.ok(service.nikshay(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/nikshay")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun createNikshay(
    @RequestBody req: ProgPlusNikshayRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusNikshayDto> = ApiResponse.ok(service.createNikshay(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/nikshay/{id}/status")
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun updateNikshayStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProgPlusNikshayStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusNikshayDto> = ApiResponse.ok(service.updateNikshayStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Tele-MANAS follow-up ------------------------------------------------
  @GetMapping("/telemanas-followup")
  @RequiresPermission("programsplus:read:case")
  @Transactional(readOnly = true)
  fun telemanasFollowups(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProgPlusTelemanasDto>> = ApiResponse.ok(service.telemanasFollowups(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/telemanas-followup")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun createTelemanas(
    @RequestBody req: ProgPlusTelemanasRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusTelemanasDto> = ApiResponse.ok(service.createTelemanas(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/telemanas-followup/{id}/status")
  @RequiresPermission("programsplus:write:case")
  @Transactional
  fun updateTelemanasStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProgPlusTelemanasStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusTelemanasDto> = ApiResponse.ok(service.updateTelemanasStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Outbreak alerts -----------------------------------------------------
  @GetMapping("/outbreak-alerts")
  @RequiresPermission("programsplus:read:case")
  @Transactional(readOnly = true)
  fun outbreakAlerts(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProgPlusOutbreakAlertDto>> = ApiResponse.ok(service.outbreakAlerts(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/outbreak-alerts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("programsplus:manage:reporting")
  @Transactional
  fun createOutbreakAlert(
    @RequestBody req: ProgPlusOutbreakAlertRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusOutbreakAlertDto> = ApiResponse.ok(service.createOutbreakAlert(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/outbreak-alerts/{id}/status")
  @RequiresPermission("programsplus:manage:reporting")
  @Transactional
  fun updateOutbreakAlertStatus(
    @PathVariable id: UUID,
    @RequestBody req: ProgPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProgPlusOutbreakAlertDto> = ApiResponse.ok(service.updateOutbreakAlertStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("programsplus:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
