package com.squamed.core.dialysis.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.dialysis.domain.DialysisAnemiaTracking
import com.squamed.core.dialysis.domain.DialysisMachineFlowsheet
import com.squamed.core.dialysis.domain.DialysisVascularAccess
import com.squamed.core.dialysis.domain.DialysisWaterQualityLog
import com.squamed.core.dialysis.domain.DialyzerReuse
import com.squamed.core.dialysis.service.DialysisDepthService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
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

data class MachineFlowsheetCreateDto(
  val recordedAt: Instant? = null,
  val bloodFlowMlMin: Int? = null,
  val dialysateFlowMlMin: Int? = null,
  val arterialPressure: Int? = null,
  val venousPressure: Int? = null,
  val tmpMmhg: Int? = null,
  val ufRemovedMl: Int? = null,
  val conductivity: Double? = null,
  val dialysateTempC: Double? = null,
  val alarms: String? = null,
  val notes: String? = null,
)

data class MachineFlowsheetView(
  val id: UUID?,
  val hospitalId: UUID?,
  val sessionId: UUID?,
  val patientId: UUID?,
  val recordedAt: Instant?,
  val bloodFlowMlMin: Int?,
  val dialysateFlowMlMin: Int?,
  val arterialPressure: Int?,
  val venousPressure: Int?,
  val tmpMmhg: Int?,
  val ufRemovedMl: Int?,
  val conductivity: Double?,
  val dialysateTempC: Double?,
  val alarms: String?,
  val notes: String?,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: DialysisMachineFlowsheet) =
      MachineFlowsheetView(
        e.id,
        e.hospitalId,
        e.sessionId,
        e.patientId,
        e.recordedAt,
        e.bloodFlowMlMin,
        e.dialysateFlowMlMin,
        e.arterialPressure,
        e.venousPressure,
        e.tmpMmhg,
        e.ufRemovedMl,
        e.conductivity,
        e.dialysateTempC,
        e.alarms,
        e.notes,
        e.recordedBy,
      )
  }
}

data class ReuseCreateDto(
  val hospitalId: UUID? = null,
  val sessionId: UUID? = null,
  val patientId: UUID? = null,
  val dialyzerSerial: String? = null,
  val reuseNumber: Int? = null,
  val reuseDate: LocalDate? = null,
  val disinfectant: String? = null,
  val residualTestResult: String? = null,
  val passed: Boolean? = null,
  val notes: String? = null,
)

data class ReuseView(
  val id: UUID?,
  val hospitalId: UUID?,
  val sessionId: UUID?,
  val patientId: UUID?,
  val dialyzerSerial: String,
  val reuseNumber: Int,
  val reuseDate: LocalDate?,
  val disinfectant: String?,
  val residualTestResult: String?,
  val passed: Boolean,
  val performedBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: DialyzerReuse) =
      ReuseView(
        e.id,
        e.hospitalId,
        e.sessionId,
        e.patientId,
        e.dialyzerSerial,
        e.reuseNumber,
        e.reuseDate,
        e.disinfectant,
        e.residualTestResult,
        e.passed,
        e.performedBy,
        e.notes,
      )
  }
}

data class WaterQualityCreateDto(
  val hospitalId: UUID? = null,
  val logDate: LocalDate? = null,
  val samplePoint: String? = null,
  val testType: String? = null,
  val resultValue: Double? = null,
  val unit: String? = null,
  val limitValue: Double? = null,
  val passed: Boolean? = null,
  val actionTaken: String? = null,
  val notes: String? = null,
)

data class WaterQualityView(
  val id: UUID?,
  val hospitalId: UUID?,
  val logDate: LocalDate?,
  val samplePoint: String,
  val testType: String,
  val resultValue: Double?,
  val unit: String?,
  val limitValue: Double?,
  val passed: Boolean,
  val actionTaken: String?,
  val recordedBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: DialysisWaterQualityLog) =
      WaterQualityView(
        e.id,
        e.hospitalId,
        e.logDate,
        e.samplePoint,
        e.testType,
        e.resultValue,
        e.unit,
        e.limitValue,
        e.passed,
        e.actionTaken,
        e.recordedBy,
        e.notes,
      )
  }
}

data class AnemiaCreateDto(
  val recordedDate: LocalDate? = null,
  val hemoglobin: Double? = null,
  val hematocrit: Double? = null,
  val ferritin: Double? = null,
  val tsat: Double? = null,
  val esaDose: String? = null,
  val ironDose: String? = null,
  val transfusionRequired: Boolean? = null,
  val notes: String? = null,
)

data class AnemiaView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val recordedDate: LocalDate?,
  val hemoglobin: Double?,
  val hematocrit: Double?,
  val ferritin: Double?,
  val tsat: Double?,
  val esaDose: String?,
  val ironDose: String?,
  val transfusionRequired: Boolean,
  val notes: String?,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: DialysisAnemiaTracking) =
      AnemiaView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.recordedDate,
        e.hemoglobin,
        e.hematocrit,
        e.ferritin,
        e.tsat,
        e.esaDose,
        e.ironDose,
        e.transfusionRequired,
        e.notes,
        e.recordedBy,
      )
  }
}

data class VascularAccessCreateDto(
  val accessType: String? = null,
  val site: String? = null,
  val insertionDate: LocalDate? = null,
  val status: String? = null,
  val lastCannulationDate: LocalDate? = null,
  val complications: String? = null,
  val notes: String? = null,
)

data class VascularAccessView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val accessType: String,
  val site: String?,
  val insertionDate: LocalDate?,
  val status: String,
  val lastCannulationDate: LocalDate?,
  val complications: String?,
  val notes: String?,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: DialysisVascularAccess) =
      VascularAccessView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.accessType,
        e.site,
        e.insertionDate,
        e.status,
        e.lastCannulationDate,
        e.complications,
        e.notes,
        e.recordedBy,
      )
  }
}

@RestController
@RequestMapping("/api/v1/dialysis")
class DialysisDepthController(
  private val service: DialysisDepthService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping("/sessions/{id}/flowsheets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysis:write:dialysis")
  fun addFlowsheet(
    @PathVariable id: UUID,
    @RequestBody dto: MachineFlowsheetCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MachineFlowsheetView> = ApiResponse.ok(service.addFlowsheet(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/sessions/{id}/flowsheets")
  @RequiresPermission("dialysis:read:dialysis")
  fun listFlowsheets(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MachineFlowsheetView>> = ApiResponse.ok(service.listFlowsheets(id, principal.hospitalId))

  @PostMapping("/reuse")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysis:write:dialysis")
  fun addReuse(
    @RequestBody dto: ReuseCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReuseView> = ApiResponse.ok(service.addReuse(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/reuse")
  @RequiresPermission("dialysis:read:dialysis")
  fun listReuse(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReuseView>> = ApiResponse.ok(service.listReuse(principal.hospitalId))

  @PostMapping("/water-quality")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysis:write:dialysis")
  fun addWaterQuality(
    @RequestBody dto: WaterQualityCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WaterQualityView> =
    ApiResponse.ok(service.addWaterQuality(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/water-quality")
  @RequiresPermission("dialysis:read:dialysis")
  fun listWaterQuality(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WaterQualityView>> = ApiResponse.ok(service.listWaterQuality(principal.hospitalId))

  @PostMapping("/patients/{patientId}/anemia")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysis:write:dialysis")
  fun addAnemia(
    @PathVariable patientId: UUID,
    @RequestBody dto: AnemiaCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AnemiaView> = ApiResponse.ok(service.addAnemia(patientId, dto, principal.userId, principal.hospitalId))

  @GetMapping("/anemia")
  @RequiresPermission("dialysis:read:dialysis")
  fun listAnemia(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AnemiaView>> = ApiResponse.ok(service.listAnemia(patientId, principal.hospitalId))

  @PostMapping("/patients/{patientId}/vascular-access")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dialysis:write:dialysis")
  fun addAccess(
    @PathVariable patientId: UUID,
    @RequestBody dto: VascularAccessCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VascularAccessView> = ApiResponse.ok(service.addAccess(patientId, dto, principal.userId, principal.hospitalId))

  @GetMapping("/vascular-access")
  @RequiresPermission("dialysis:read:dialysis")
  fun listAccess(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VascularAccessView>> = ApiResponse.ok(service.listAccess(patientId, principal.hospitalId))
}
