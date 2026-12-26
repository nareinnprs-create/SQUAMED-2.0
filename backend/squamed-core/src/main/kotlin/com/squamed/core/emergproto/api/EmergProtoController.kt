package com.squamed.core.emergproto.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.emergproto.service.EmergProtoService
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
@RequestMapping("/api/v1/emergency-protocols")
class EmergProtoController(
  private val service: EmergProtoService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/cases")
  @RequiresPermission("emergproto:read:case")
  @Transactional(readOnly = true)
  fun cases(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "protocolCode", required = false) protocolCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmergProtoCaseDto>> = ApiResponse.ok(service.cases(tenantResolver.pinOrDefault(principal, null), patientId, status, protocolCode))

  @PostMapping("/cases")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergproto:write:case")
  @Transactional
  fun createCase(
    @RequestBody req: EmergProtoCaseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergProtoCaseDto> = ApiResponse.ok(service.createCase(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cases/{id}/status")
  @RequiresPermission("emergproto:write:case")
  @Transactional
  fun updateCaseStatus(
    @PathVariable id: UUID,
    @RequestBody req: EmergProtoCaseStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergProtoCaseDto> = ApiResponse.ok(service.updateCaseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/steps")
  @RequiresPermission("emergproto:read:case")
  @Transactional(readOnly = true)
  fun steps(
    @RequestParam(name = "protocolCaseId", required = false) protocolCaseId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmergProtoStepDto>> = ApiResponse.ok(service.steps(tenantResolver.pinOrDefault(principal, null), protocolCaseId, status))

  @PostMapping("/steps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergproto:write:case")
  @Transactional
  fun createStep(
    @RequestBody req: EmergProtoStepRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergProtoStepDto> = ApiResponse.ok(service.createStep(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/steps/{id}/status")
  @RequiresPermission("emergproto:write:case")
  @Transactional
  fun updateStepStatus(
    @PathVariable id: UUID,
    @RequestBody req: EmergProtoStepStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergProtoStepDto> = ApiResponse.ok(service.updateStepStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/antivenom")
  @RequiresPermission("emergproto:read:case")
  @Transactional(readOnly = true)
  fun antivenom(
    @RequestParam(name = "protocolCaseId", required = false) protocolCaseId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmergProtoAntivenomDto>> = ApiResponse.ok(service.antivenom(tenantResolver.pinOrDefault(principal, null), protocolCaseId, status))

  @PostMapping("/antivenom")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergproto:write:case")
  @Transactional
  fun createAntivenom(
    @RequestBody req: EmergProtoAntivenomRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergProtoAntivenomDto> = ApiResponse.ok(service.createAntivenom(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/antivenom/{id}/status")
  @RequiresPermission("emergproto:write:case")
  @Transactional
  fun updateAntivenomStatus(
    @PathVariable id: UUID,
    @RequestBody req: EmergProtoAntivenomStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergProtoAntivenomDto> = ApiResponse.ok(service.updateAntivenomStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/triage")
  @RequiresPermission("emergproto:read:case")
  @Transactional(readOnly = true)
  fun triage(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmergProtoTriageDto>> = ApiResponse.ok(service.triage(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/triage")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergproto:write:case")
  @Transactional
  fun createTriage(
    @RequestBody req: EmergProtoTriageRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergProtoTriageDto> = ApiResponse.ok(service.createTriage(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/triage/{id}/status")
  @RequiresPermission("emergproto:write:case")
  @Transactional
  fun updateTriageStatus(
    @PathVariable id: UUID,
    @RequestBody req: EmergProtoTriageStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergProtoTriageDto> = ApiResponse.ok(service.updateTriageStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/observations")
  @RequiresPermission("emergproto:read:case")
  @Transactional(readOnly = true)
  fun observations(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmergProtoObservationDto>> = ApiResponse.ok(service.observations(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/observations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergproto:write:case")
  @Transactional
  fun createObservation(
    @RequestBody req: EmergProtoObservationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergProtoObservationDto> = ApiResponse.ok(service.createObservation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/observations/{id}/status")
  @RequiresPermission("emergproto:write:case")
  @Transactional
  fun updateObservationStatus(
    @PathVariable id: UUID,
    @RequestBody req: EmergProtoObservationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergProtoObservationDto> = ApiResponse.ok(service.updateObservationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/disasters")
  @RequiresPermission("emergproto:read:case")
  @Transactional(readOnly = true)
  fun disasters(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmergProtoDisasterDto>> = ApiResponse.ok(service.disasters(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/disasters")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergproto:manage:disaster")
  @Transactional
  fun createDisaster(
    @RequestBody req: EmergProtoDisasterRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergProtoDisasterDto> = ApiResponse.ok(service.createDisaster(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/disasters/{id}/status")
  @RequiresPermission("emergproto:manage:disaster")
  @Transactional
  fun updateDisasterStatus(
    @PathVariable id: UUID,
    @RequestBody req: EmergProtoDisasterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergProtoDisasterDto> = ApiResponse.ok(service.updateDisasterStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/mlc")
  @RequiresPermission("emergproto:read:case")
  @Transactional(readOnly = true)
  fun mlc(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmergProtoMlcDto>> = ApiResponse.ok(service.mlc(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/mlc")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergproto:write:case")
  @Transactional
  fun createMlc(
    @RequestBody req: EmergProtoMlcRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergProtoMlcDto> = ApiResponse.ok(service.createMlc(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/mlc/{id}/status")
  @RequiresPermission("emergproto:write:case")
  @Transactional
  fun updateMlcStatus(
    @PathVariable id: UUID,
    @RequestBody req: EmergProtoMlcStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergProtoMlcDto> = ApiResponse.ok(service.updateMlcStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("emergproto:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
