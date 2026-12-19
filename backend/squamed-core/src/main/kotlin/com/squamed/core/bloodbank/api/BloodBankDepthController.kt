package com.squamed.core.bloodbank.api

import com.squamed.core.bloodbank.domain.AntibodyScreen
import com.squamed.core.bloodbank.domain.ComponentSeparation
import com.squamed.core.bloodbank.domain.DonorCamp
import com.squamed.core.bloodbank.domain.DonorScreening
import com.squamed.core.bloodbank.domain.HemovigilanceReport
import com.squamed.core.bloodbank.service.BloodBankDepthService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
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
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class DonorCampCreateDto(
  val hospitalId: UUID? = null,
  val campCode: String? = null,
  val name: String? = null,
  val location: String? = null,
  val campDate: LocalDate? = null,
  val startTime: String? = null,
  val endTime: String? = null,
  val organizer: String? = null,
  val contactPerson: String? = null,
  val contactPhone: String? = null,
  val targetUnits: Int? = null,
  val notes: String? = null,
)

data class DonorCampStatusDto(
  val status: String? = null,
  val collectedUnits: Int? = null,
)

data class DonorCampView(
  val id: UUID?,
  val hospitalId: UUID?,
  val campCode: String,
  val name: String,
  val location: String?,
  val campDate: LocalDate?,
  val startTime: String?,
  val endTime: String?,
  val organizer: String?,
  val contactPerson: String?,
  val contactPhone: String?,
  val targetUnits: Int?,
  val collectedUnits: Int,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: DonorCamp) =
      DonorCampView(
        e.id,
        e.hospitalId,
        e.campCode,
        e.name,
        e.location,
        e.campDate,
        e.startTime,
        e.endTime,
        e.organizer,
        e.contactPerson,
        e.contactPhone,
        e.targetUnits,
        e.collectedUnits,
        e.status,
        e.notes,
      )
  }
}

data class DonorScreeningCreateDto(
  val screeningDate: LocalDate? = null,
  val hemoglobin: Double? = null,
  val weightKg: Double? = null,
  val bpSystolic: Int? = null,
  val bpDiastolic: Int? = null,
  val pulse: Int? = null,
  val temperatureC: Double? = null,
  val questionnaireClear: Boolean? = null,
  val eligible: Boolean? = null,
  val deferralReason: String? = null,
  val notes: String? = null,
)

data class DonorScreeningView(
  val id: UUID?,
  val hospitalId: UUID?,
  val donorId: UUID?,
  val screeningDate: LocalDate?,
  val hemoglobin: Double?,
  val weightKg: Double?,
  val bpSystolic: Int?,
  val bpDiastolic: Int?,
  val pulse: Int?,
  val temperatureC: Double?,
  val questionnaireClear: Boolean,
  val eligible: Boolean,
  val deferralReason: String?,
  val screenedBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: DonorScreening) =
      DonorScreeningView(
        e.id,
        e.hospitalId,
        e.donorId,
        e.screeningDate,
        e.hemoglobin,
        e.weightKg,
        e.bpSystolic,
        e.bpDiastolic,
        e.pulse,
        e.temperatureC,
        e.questionnaireClear,
        e.eligible,
        e.deferralReason,
        e.screenedBy,
        e.notes,
      )
  }
}

data class SeparationCreateDto(
  val hospitalId: UUID? = null,
  val parentUnitId: UUID? = null,
  val method: String? = null,
  val notes: String? = null,
)

data class SeparationView(
  val id: UUID?,
  val hospitalId: UUID?,
  val parentUnitId: UUID?,
  val separatedAt: Instant?,
  val method: String?,
  val prbcUnitId: UUID?,
  val ffpUnitId: UUID?,
  val plateletUnitId: UUID?,
  val cryoUnitId: UUID?,
  val notes: String?,
  val performedBy: UUID?,
) {
  companion object {
    fun from(e: ComponentSeparation) =
      SeparationView(
        e.id,
        e.hospitalId,
        e.parentUnitId,
        e.separatedAt,
        e.method,
        e.prbcUnitId,
        e.ffpUnitId,
        e.plateletUnitId,
        e.cryoUnitId,
        e.notes,
        e.performedBy,
      )
  }
}

data class AntibodyScreenCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val screenDate: LocalDate? = null,
  val result: String? = null,
  val antibodyIdentified: String? = null,
  val autocontrol: String? = null,
  val notes: String? = null,
)

data class AntibodyScreenView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val screenDate: LocalDate?,
  val result: String,
  val antibodyIdentified: String?,
  val autocontrol: String?,
  val notes: String?,
  val performedBy: UUID?,
) {
  companion object {
    fun from(e: AntibodyScreen) =
      AntibodyScreenView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.screenDate,
        e.result,
        e.antibodyIdentified,
        e.autocontrol,
        e.notes,
        e.performedBy,
      )
  }
}

data class HemovigilanceCreateDto(
  val hospitalId: UUID? = null,
  val reactionId: UUID? = null,
  val reportDate: LocalDate? = null,
  val reporterName: String? = null,
  val imputability: String? = null,
  val severityGrade: String? = null,
  val outcome: String? = null,
  val investigationSummary: String? = null,
  val bloodBankComment: String? = null,
  val reportedToAuthority: Boolean? = null,
  val authorityRef: String? = null,
)

data class HemovigilanceCloseDto(
  val bloodBankComment: String? = null,
  val outcome: String? = null,
)

data class HemovigilanceView(
  val id: UUID?,
  val hospitalId: UUID?,
  val reactionId: UUID?,
  val transfusionRecordId: UUID?,
  val patientId: UUID?,
  val reportDate: LocalDate?,
  val reporterName: String?,
  val imputability: String?,
  val severityGrade: String?,
  val outcome: String?,
  val investigationSummary: String?,
  val bloodBankComment: String?,
  val reportedToAuthority: Boolean,
  val authorityRef: String?,
  val status: String,
  val closedAt: Instant?,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: HemovigilanceReport) =
      HemovigilanceView(
        e.id,
        e.hospitalId,
        e.reactionId,
        e.transfusionRecordId,
        e.patientId,
        e.reportDate,
        e.reporterName,
        e.imputability,
        e.severityGrade,
        e.outcome,
        e.investigationSummary,
        e.bloodBankComment,
        e.reportedToAuthority,
        e.authorityRef,
        e.status,
        e.closedAt,
        e.recordedBy,
      )
  }
}

@RestController
@RequestMapping("/api/v1/blood-bank")
class BloodBankDepthController(
  private val service: BloodBankDepthService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping("/donor-camps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbank:write:bloodbank")
  fun createCamp(
    @RequestBody dto: DonorCampCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DonorCampView> = ApiResponse.ok(service.createCamp(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/donor-camps")
  @RequiresPermission("bloodbank:read:bloodbank")
  fun listCamps(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DonorCampView>> = ApiResponse.ok(service.listCamps(principal.hospitalId))

  @PatchMapping("/donor-camps/{id}/status")
  @RequiresPermission("bloodbank:write:bloodbank")
  fun updateCampStatus(
    @PathVariable id: UUID,
    @RequestBody dto: DonorCampStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DonorCampView> = ApiResponse.ok(service.updateCampStatus(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/donors/{id}/screenings")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbank:write:bloodbank")
  fun addScreening(
    @PathVariable id: UUID,
    @RequestBody dto: DonorScreeningCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DonorScreeningView> = ApiResponse.ok(service.addScreening(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/donors/{id}/screenings")
  @RequiresPermission("bloodbank:read:bloodbank")
  fun listScreenings(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DonorScreeningView>> = ApiResponse.ok(service.listScreenings(id, principal.hospitalId))

  @PostMapping("/component-separation")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbank:write:bloodbank")
  fun separate(
    @RequestBody dto: SeparationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SeparationView> = ApiResponse.ok(service.separate(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/component-separation")
  @RequiresPermission("bloodbank:read:bloodbank")
  fun listSeparations(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SeparationView>> = ApiResponse.ok(service.listSeparations(principal.hospitalId))

  @PostMapping("/antibody-screens")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbank:write:bloodbank")
  fun addAntibodyScreen(
    @RequestBody dto: AntibodyScreenCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AntibodyScreenView> =
    ApiResponse.ok(service.addAntibodyScreen(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/antibody-screens")
  @RequiresPermission("bloodbank:read:bloodbank")
  fun listAntibodyScreens(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AntibodyScreenView>> = ApiResponse.ok(service.listAntibodyScreens(patientId, principal.hospitalId))

  @PostMapping("/hemovigilance")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbank:write:bloodbank")
  fun createHemovigilance(
    @RequestBody dto: HemovigilanceCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HemovigilanceView> =
    ApiResponse.ok(service.createHemovigilance(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/hemovigilance")
  @RequiresPermission("bloodbank:read:bloodbank")
  fun listHemovigilance(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HemovigilanceView>> = ApiResponse.ok(service.listHemovigilance(principal.hospitalId))

  @PatchMapping("/hemovigilance/{id}/close")
  @RequiresPermission("bloodbank:write:bloodbank")
  fun closeHemovigilance(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: HemovigilanceCloseDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HemovigilanceView> = ApiResponse.ok(service.closeHemovigilance(id, dto ?: HemovigilanceCloseDto(), principal.userId, principal.hospitalId))
}
