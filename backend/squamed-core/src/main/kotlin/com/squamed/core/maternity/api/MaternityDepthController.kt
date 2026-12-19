package com.squamed.core.maternity.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.maternity.domain.CtgTracing
import com.squamed.core.maternity.domain.LabourStage
import com.squamed.core.maternity.domain.NicuFlowsheet
import com.squamed.core.maternity.service.MaternityDepthService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.util.UUID

data class LabourStageCreateDto(
  val stage: String? = null,
  val startedAt: Instant? = null,
  val endedAt: Instant? = null,
  val durationMin: Int? = null,
  val notes: String? = null,
)

data class LabourStageView(
  val id: UUID?,
  val hospitalId: UUID?,
  val labourAdmissionId: UUID?,
  val patientId: UUID?,
  val stage: String,
  val startedAt: Instant?,
  val endedAt: Instant?,
  val durationMin: Int?,
  val notes: String?,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: LabourStage) =
      LabourStageView(e.id, e.hospitalId, e.labourAdmissionId, e.patientId, e.stage, e.startedAt, e.endedAt, e.durationMin, e.notes, e.recordedBy)
  }
}

data class CtgCreateDto(
  val recordedAt: Instant? = null,
  val baselineFhr: Int? = null,
  val variability: String? = null,
  val accelerations: Int? = null,
  val decelerations: String? = null,
  val contractionsPer10Min: Int? = null,
  val category: String? = null,
  val notes: String? = null,
)

data class CtgView(
  val id: UUID?,
  val hospitalId: UUID?,
  val labourAdmissionId: UUID?,
  val patientId: UUID?,
  val recordedAt: Instant?,
  val baselineFhr: Int?,
  val variability: String?,
  val accelerations: Int?,
  val decelerations: String?,
  val contractionsPer10Min: Int?,
  val category: String?,
  val notes: String?,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: CtgTracing) =
      CtgView(
        e.id,
        e.hospitalId,
        e.labourAdmissionId,
        e.patientId,
        e.recordedAt,
        e.baselineFhr,
        e.variability,
        e.accelerations,
        e.decelerations,
        e.contractionsPer10Min,
        e.category,
        e.notes,
        e.recordedBy,
      )
  }
}

data class NicuFlowsheetCreateDto(
  val recordedAt: Instant? = null,
  val shift: String? = null,
  val intakeMl: Double? = null,
  val outputMl: Double? = null,
  val urineMl: Double? = null,
  val stoolMl: Double? = null,
  val phototherapy: String? = null,
  val oxygenSupport: String? = null,
  val weightKg: Double? = null,
  val notes: String? = null,
)

data class NicuFlowsheetView(
  val id: UUID?,
  val hospitalId: UUID?,
  val nicuAdmissionId: UUID?,
  val recordedAt: Instant?,
  val shift: String?,
  val intakeMl: Double?,
  val outputMl: Double?,
  val urineMl: Double?,
  val stoolMl: Double?,
  val phototherapy: String?,
  val oxygenSupport: String?,
  val weightKg: Double?,
  val notes: String?,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: NicuFlowsheet) =
      NicuFlowsheetView(
        e.id,
        e.hospitalId,
        e.nicuAdmissionId,
        e.recordedAt,
        e.shift,
        e.intakeMl,
        e.outputMl,
        e.urineMl,
        e.stoolMl,
        e.phototherapy,
        e.oxygenSupport,
        e.weightKg,
        e.notes,
        e.recordedBy,
      )
  }
}

data class NewbornLinkDto(
  val babyPatientId: UUID? = null,
)

@RestController
@RequestMapping("/api/v1/maternity")
class MaternityDepthController(
  private val service: MaternityDepthService,
) {
  @PostMapping("/labour-admissions/{id}/stages")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  fun addStage(
    @PathVariable id: UUID,
    @RequestBody dto: LabourStageCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabourStageView> = ApiResponse.ok(service.addStage(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/labour-admissions/{id}/stages")
  @RequiresPermission("maternity:read:maternity")
  fun listStages(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LabourStageView>> = ApiResponse.ok(service.listStages(id, principal.hospitalId))

  @PostMapping("/labour-admissions/{id}/ctg")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  fun addCtg(
    @PathVariable id: UUID,
    @RequestBody dto: CtgCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CtgView> = ApiResponse.ok(service.addCtg(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/labour-admissions/{id}/ctg")
  @RequiresPermission("maternity:read:maternity")
  fun listCtg(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CtgView>> = ApiResponse.ok(service.listCtg(id, principal.hospitalId))

  @PostMapping("/nicu-admissions/{id}/flowsheets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  fun addFlowsheet(
    @PathVariable id: UUID,
    @RequestBody dto: NicuFlowsheetCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NicuFlowsheetView> = ApiResponse.ok(service.addFlowsheet(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/nicu-admissions/{id}/flowsheets")
  @RequiresPermission("maternity:read:maternity")
  fun listFlowsheets(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NicuFlowsheetView>> = ApiResponse.ok(service.listFlowsheets(id, principal.hospitalId))

  @GetMapping("/mothers/{patientId}/newborns")
  @RequiresPermission("maternity:read:maternity")
  fun listMotherNewborns(
    @PathVariable patientId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NewbornView>> = ApiResponse.ok(service.listMotherNewborns(patientId, principal.hospitalId))

  @PatchMapping("/newborns/{id}/link-baby")
  @RequiresPermission("maternity:write:maternity")
  fun linkNewborn(
    @PathVariable id: UUID,
    @RequestBody dto: NewbornLinkDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NewbornView> = ApiResponse.ok(service.linkNewborn(id, dto, principal.userId, principal.hospitalId))
}
