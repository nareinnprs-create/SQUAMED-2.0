package com.squamed.core.emergencyops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.emergencyops.service.EmergencyOpsService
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
@RequestMapping("/api/v1/emergency-ops")
class EmergencyOpsController(
  private val service: EmergencyOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/ems-dispatches")
  @RequiresPermission("emergencyops:read:case")
  @Transactional(readOnly = true)
  fun emsDispatches(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmergencyOpsEmsDispatchDto>> = ApiResponse.ok(service.emsDispatches(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/ems-dispatches")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergencyops:write:case")
  @Transactional
  fun createEmsDispatch(
    @RequestBody req: EmergencyOpsEmsDispatchRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyOpsEmsDispatchDto> = ApiResponse.ok(service.createEmsDispatch(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ems-dispatches/{id}/status")
  @RequiresPermission("emergencyops:write:case")
  @Transactional
  fun updateEmsDispatchStatus(
    @PathVariable id: UUID,
    @RequestBody req: EmergencyOpsEmsDispatchStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyOpsEmsDispatchDto> = ApiResponse.ok(service.updateEmsDispatchStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/mass-casualty")
  @RequiresPermission("emergencyops:read:case")
  @Transactional(readOnly = true)
  fun massCasualtyActivations(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmergencyOpsMassCasualtyDto>> = ApiResponse.ok(service.massCasualtyActivations(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/mass-casualty")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergencyops:manage:disaster")
  @Transactional
  fun createMassCasualtyActivation(
    @RequestBody req: EmergencyOpsMassCasualtyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyOpsMassCasualtyDto> =
    ApiResponse.ok(service.createMassCasualtyActivation(tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  @PatchMapping("/mass-casualty/{id}/status")
  @RequiresPermission("emergencyops:manage:disaster")
  @Transactional
  fun updateMassCasualtyStatus(
    @PathVariable id: UUID,
    @RequestBody req: EmergencyOpsMassCasualtyStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyOpsMassCasualtyDto> = ApiResponse.ok(service.updateMassCasualtyStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/observations")
  @RequiresPermission("emergencyops:read:case")
  @Transactional(readOnly = true)
  fun observations(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmergencyOpsObservationDto>> = ApiResponse.ok(service.observations(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/observations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergencyops:write:case")
  @Transactional
  fun createObservation(
    @RequestBody req: EmergencyOpsObservationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyOpsObservationDto> = ApiResponse.ok(service.createObservation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/observations/{id}/status")
  @RequiresPermission("emergencyops:write:case")
  @Transactional
  fun updateObservationStatus(
    @PathVariable id: UUID,
    @RequestBody req: EmergencyOpsObservationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyOpsObservationDto> = ApiResponse.ok(service.updateObservationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/crash-cart-checks")
  @RequiresPermission("emergencyops:read:case")
  @Transactional(readOnly = true)
  fun crashCartChecks(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmergencyOpsCrashCartCheckDto>> = ApiResponse.ok(service.crashCartChecks(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/crash-cart-checks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergencyops:write:case")
  @Transactional
  fun createCrashCartCheck(
    @RequestBody req: EmergencyOpsCrashCartCheckRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyOpsCrashCartCheckDto> =
    ApiResponse.ok(service.createCrashCartCheck(tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  @GetMapping("/triage")
  @RequiresPermission("emergencyops:read:case")
  @Transactional(readOnly = true)
  fun triageRecords(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmergencyOpsTriageDto>> = ApiResponse.ok(service.triageRecords(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/triage")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergencyops:write:case")
  @Transactional
  fun createTriageRecord(
    @RequestBody req: EmergencyOpsTriageRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyOpsTriageDto> = ApiResponse.ok(service.createTriageRecord(tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  @PatchMapping("/triage/{id}/status")
  @RequiresPermission("emergencyops:write:case")
  @Transactional
  fun updateTriageStatus(
    @PathVariable id: UUID,
    @RequestBody req: EmergencyOpsTriageStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyOpsTriageDto> = ApiResponse.ok(service.updateTriageStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/dispositions")
  @RequiresPermission("emergencyops:read:case")
  @Transactional(readOnly = true)
  fun dispositions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmergencyOpsDispositionDto>> = ApiResponse.ok(service.dispositions(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/dispositions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergencyops:write:case")
  @Transactional
  fun createDisposition(
    @RequestBody req: EmergencyOpsDispositionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyOpsDispositionDto> = ApiResponse.ok(service.createDisposition(tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  @PatchMapping("/dispositions/{id}/status")
  @RequiresPermission("emergencyops:write:case")
  @Transactional
  fun updateDispositionStatus(
    @PathVariable id: UUID,
    @RequestBody req: EmergencyOpsDispositionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyOpsDispositionDto> =
    ApiResponse.ok(
      service.updateDispositionStatus(id, tenantResolver.pinOrDefault(principal, null), principal.userId, req),
    )

  @GetMapping("/summary")
  @RequiresPermission("emergencyops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
