package com.squamed.core.infection.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.infection.domain.AntibioticStewardship
import com.squamed.core.infection.domain.HaiSurveillance
import com.squamed.core.infection.domain.IsolationManagement
import com.squamed.core.infection.service.InfectionControlService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.util.UUID

data class HaiCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val infectionType: String? = null,
  val site: String? = null,
  val organism: String? = null,
  val multidrugResistant: Boolean? = null,
  val deviceAssociated: Boolean? = null,
  val deviceType: String? = null,
  val identifiedOn: LocalDate? = null,
  val isolationRequired: Boolean? = null,
  val notes: String? = null,
)

data class HaiView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val admissionId: UUID?,
  val infectionType: String,
  val site: String?,
  val organism: String?,
  val multidrugResistant: Boolean,
  val deviceAssociated: Boolean,
  val deviceType: String?,
  val identifiedOn: LocalDate?,
  val status: String,
  val resolvedOn: LocalDate?,
  val isolationRequired: Boolean,
  val notes: String?,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: HaiSurveillance) =
      HaiView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.admissionId,
        e.infectionType,
        e.site,
        e.organism,
        e.multidrugResistant,
        e.deviceAssociated,
        e.deviceType,
        e.identifiedOn,
        e.status,
        e.resolvedOn,
        e.isolationRequired,
        e.notes,
        e.recordedBy,
      )
  }
}

data class IsolationCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val isolationType: String? = null,
  val reason: String? = null,
  val startDate: LocalDate? = null,
  val bedLabel: String? = null,
  val precautions: String? = null,
  val notes: String? = null,
)

data class IsolationEndDto(
  val endDate: LocalDate? = null,
  val notes: String? = null,
)

data class IsolationView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val admissionId: UUID?,
  val isolationType: String,
  val reason: String?,
  val startDate: LocalDate?,
  val endDate: LocalDate?,
  val status: String,
  val bedLabel: String?,
  val precautions: String?,
  val notes: String?,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: IsolationManagement) =
      IsolationView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.admissionId,
        e.isolationType,
        e.reason,
        e.startDate,
        e.endDate,
        e.status,
        e.bedLabel,
        e.precautions,
        e.notes,
        e.recordedBy,
      )
  }
}

data class StewardshipCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val antibiotic: String? = null,
  val indication: String? = null,
  val dose: String? = null,
  val route: String? = null,
  val startDate: LocalDate? = null,
  val plannedEndDate: LocalDate? = null,
  val cultureSent: Boolean? = null,
  val cultureResult: String? = null,
  val notes: String? = null,
)

data class StewardshipReviewDto(
  val approvalStatus: String? = null,
  val deEscalation: String? = null,
  val cultureResult: String? = null,
  val reviewNotes: String? = null,
  val actualEndDate: LocalDate? = null,
  val status: String? = null,
)

data class StewardshipView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val antibiotic: String,
  val indication: String?,
  val dose: String?,
  val route: String?,
  val startDate: LocalDate?,
  val plannedEndDate: LocalDate?,
  val actualEndDate: LocalDate?,
  val cultureSent: Boolean,
  val cultureResult: String?,
  val deEscalation: String?,
  val approvalStatus: String,
  val approvedBy: UUID?,
  val reviewNotes: String?,
  val status: String,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: AntibioticStewardship) =
      StewardshipView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.antibiotic,
        e.indication,
        e.dose,
        e.route,
        e.startDate,
        e.plannedEndDate,
        e.actualEndDate,
        e.cultureSent,
        e.cultureResult,
        e.deEscalation,
        e.approvalStatus,
        e.approvedBy,
        e.reviewNotes,
        e.status,
        e.recordedBy,
      )
  }
}

@RestController
@RequestMapping("/api/v1/infection-control")
class InfectionController(
  private val service: InfectionControlService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping("/hai")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ipc:write:ipc")
  fun createHai(
    @RequestBody dto: HaiCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HaiView> = ApiResponse.ok(service.createHai(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/hai")
  @RequiresPermission("ipc:read:ipc")
  fun listHai(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HaiView>> = ApiResponse.ok(service.listHai(status, principal.hospitalId))

  @PatchMapping("/hai/{id}/resolve")
  @RequiresPermission("ipc:write:ipc")
  fun resolveHai(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HaiView> = ApiResponse.ok(service.resolveHai(id, principal.userId, principal.hospitalId))

  @PostMapping("/isolation")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ipc:write:ipc")
  fun createIsolation(
    @RequestBody dto: IsolationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IsolationView> =
    ApiResponse.ok(service.createIsolation(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/isolation")
  @RequiresPermission("ipc:read:ipc")
  fun listIsolation(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IsolationView>> = ApiResponse.ok(service.listIsolation(status, principal.hospitalId))

  @PatchMapping("/isolation/{id}/end")
  @RequiresPermission("ipc:write:ipc")
  fun endIsolation(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: IsolationEndDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IsolationView> = ApiResponse.ok(service.endIsolation(id, dto ?: IsolationEndDto(), principal.userId, principal.hospitalId))

  @PostMapping("/stewardship")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ipc:write:ipc")
  fun createStewardship(
    @RequestBody dto: StewardshipCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StewardshipView> =
    ApiResponse.ok(service.createStewardship(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/stewardship")
  @RequiresPermission("ipc:read:ipc")
  fun listStewardship(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StewardshipView>> = ApiResponse.ok(service.listStewardship(status, principal.hospitalId))

  @PatchMapping("/stewardship/{id}/review")
  @RequiresPermission("ipc:write:ipc")
  fun reviewStewardship(
    @PathVariable id: UUID,
    @RequestBody dto: StewardshipReviewDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StewardshipView> = ApiResponse.ok(service.reviewStewardship(id, dto, principal.userId, principal.hospitalId))
}
