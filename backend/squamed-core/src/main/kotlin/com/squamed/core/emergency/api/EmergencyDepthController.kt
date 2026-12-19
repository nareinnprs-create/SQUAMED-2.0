package com.squamed.core.emergency.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.emergency.domain.EmsHandover
import com.squamed.core.emergency.domain.MassCasualtyIncident
import com.squamed.core.emergency.domain.MlcRecord
import com.squamed.core.emergency.domain.TraumaRegistry
import com.squamed.core.emergency.service.EmergencyDepthService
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
import java.util.UUID

data class TraumaRegistryCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val registrationId: UUID? = null,
  val massCasualtyIncidentId: UUID? = null,
  val triageColor: String? = null,
  val mechanism: String? = null,
  val injuryType: String? = null,
  val bodyRegion: String? = null,
  val injurySeverityScore: Int? = null,
  val glasgowComaScale: Int? = null,
  val traumaTeamActivated: Boolean? = null,
  val dateOfInjury: Instant? = null,
  val arrivalTime: Instant? = null,
  val outcome: String? = null,
  val disposition: String? = null,
  val notes: String? = null,
)

data class TraumaRegistryView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val registrationId: UUID?,
  val massCasualtyIncidentId: UUID?,
  val triageColor: String?,
  val mechanism: String?,
  val injuryType: String?,
  val bodyRegion: String?,
  val injurySeverityScore: Int?,
  val glasgowComaScale: Int?,
  val traumaTeamActivated: Boolean,
  val dateOfInjury: Instant?,
  val arrivalTime: Instant?,
  val outcome: String?,
  val disposition: String?,
  val notes: String?,
  val recordedBy: UUID?,
  val bedId: UUID?,
  val admissionId: UUID?,
  val otScheduleId: UUID?,
  val otRequested: Boolean,
  val bloodGroup: String?,
  val bloodUnitsRequired: Int?,
  val bloodReservationId: UUID?,
  val billingActivated: Boolean,
  val billingChargeId: UUID?,
) {
  companion object {
    fun from(e: TraumaRegistry) =
      TraumaRegistryView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.registrationId,
        e.massCasualtyIncidentId,
        e.triageColor,
        e.mechanism,
        e.injuryType,
        e.bodyRegion,
        e.injurySeverityScore,
        e.glasgowComaScale,
        e.traumaTeamActivated,
        e.dateOfInjury,
        e.arrivalTime,
        e.outcome,
        e.disposition,
        e.notes,
        e.recordedBy,
        e.bedId,
        e.admissionId,
        e.otScheduleId,
        e.otRequested,
        e.bloodGroup,
        e.bloodUnitsRequired,
        e.bloodReservationId,
        e.billingActivated,
        e.billingChargeId,
      )
  }
}

data class MassCasualtyCreateDto(
  val hospitalId: UUID? = null,
  val incidentCode: String? = null,
  val title: String? = null,
  val incidentType: String? = null,
  val commandLead: String? = null,
  val triageZone: String? = null,
  val totalCasualties: Int? = null,
  val redCount: Int? = null,
  val yellowCount: Int? = null,
  val greenCount: Int? = null,
  val blackCount: Int? = null,
  val bedsRequired: Int? = null,
  val notes: String? = null,
)

data class MassCasualtyUpdateDto(
  val commandLead: String? = null,
  val triageZone: String? = null,
  val totalCasualties: Int? = null,
  val redCount: Int? = null,
  val yellowCount: Int? = null,
  val greenCount: Int? = null,
  val blackCount: Int? = null,
  val bedsRequired: Int? = null,
  val notes: String? = null,
)

data class MassCasualtyView(
  val id: UUID?,
  val hospitalId: UUID?,
  val incidentCode: String,
  val title: String,
  val incidentType: String?,
  val declaredAt: Instant?,
  val declaredBy: UUID?,
  val status: String,
  val commandLead: String?,
  val triageZone: String?,
  val totalCasualties: Int,
  val redCount: Int,
  val yellowCount: Int,
  val greenCount: Int,
  val blackCount: Int,
  val bedsRequired: Int?,
  val notes: String?,
  val stoodDownAt: Instant?,
  val stoodDownBy: UUID?,
) {
  companion object {
    fun from(e: MassCasualtyIncident) =
      MassCasualtyView(
        e.id,
        e.hospitalId,
        e.incidentCode,
        e.title,
        e.incidentType,
        e.declaredAt,
        e.declaredBy,
        e.status,
        e.commandLead,
        e.triageZone,
        e.totalCasualties,
        e.redCount,
        e.yellowCount,
        e.greenCount,
        e.blackCount,
        e.bedsRequired,
        e.notes,
        e.stoodDownAt,
        e.stoodDownBy,
      )
  }
}

data class EmsHandoverCreateDto(
  val hospitalId: UUID? = null,
  val registrationId: UUID? = null,
  val patientId: UUID? = null,
  val agency: String? = null,
  val ambulanceUnit: String? = null,
  val crewLead: String? = null,
  val eta: Instant? = null,
  val handoverAt: Instant? = null,
  val prehospitalVitals: String? = null,
  val interventions: String? = null,
  val gcs: Int? = null,
  val mechanism: String? = null,
  val status: String? = null,
  val notes: String? = null,
  val dispatchId: UUID? = null,
  val ambulanceId: UUID? = null,
  val emtId: UUID? = null,
)

data class EmsHandoverStatusDto(
  val status: String? = null,
  val handoverAt: Instant? = null,
  val notes: String? = null,
)

data class EmsHandoverView(
  val id: UUID?,
  val hospitalId: UUID?,
  val registrationId: UUID?,
  val patientId: UUID?,
  val agency: String?,
  val ambulanceUnit: String?,
  val crewLead: String?,
  val eta: Instant?,
  val handoverAt: Instant?,
  val prehospitalVitals: String?,
  val interventions: String?,
  val gcs: Int?,
  val mechanism: String?,
  val status: String,
  val notes: String?,
  val recordedBy: UUID?,
  val dispatchId: UUID?,
  val ambulanceId: UUID?,
  val emtId: UUID?,
) {
  companion object {
    fun from(e: EmsHandover) =
      EmsHandoverView(
        e.id,
        e.hospitalId,
        e.registrationId,
        e.patientId,
        e.agency,
        e.ambulanceUnit,
        e.crewLead,
        e.eta,
        e.handoverAt,
        e.prehospitalVitals,
        e.interventions,
        e.gcs,
        e.mechanism,
        e.status,
        e.notes,
        e.recordedBy,
        e.dispatchId,
        e.ambulanceId,
        e.emtId,
      )
  }
}

data class MlcRecordCreateDto(
  val mlcNumber: String? = null,
  val incidentType: String? = null,
  val policeStation: String? = null,
  val firNumber: String? = null,
  val informedOfficer: String? = null,
  val informed: Boolean? = null,
  val injuryDescription: String? = null,
  val samplesCollected: Boolean? = null,
  val samplesHandedOverAt: Instant? = null,
  val handedOverTo: String? = null,
  val courtRequisition: Boolean? = null,
  val notes: String? = null,
  val admissionId: UUID? = null,
  val policeOfficerName: String? = null,
  val policeOfficerPhone: String? = null,
  val policeStationAddress: String? = null,
  val injuryReport: String? = null,
)

data class MlcRecordUpdateDto(
  val mlcNumber: String? = null,
  val incidentType: String? = null,
  val policeStation: String? = null,
  val firNumber: String? = null,
  val informedOfficer: String? = null,
  val informed: Boolean? = null,
  val injuryDescription: String? = null,
  val samplesCollected: Boolean? = null,
  val samplesHandedOverAt: Instant? = null,
  val handedOverTo: String? = null,
  val courtRequisition: Boolean? = null,
  val status: String? = null,
  val notes: String? = null,
  val admissionId: UUID? = null,
  val policeOfficerName: String? = null,
  val policeOfficerPhone: String? = null,
  val policeStationAddress: String? = null,
  val injuryReport: String? = null,
)

data class MlcRecordView(
  val id: UUID?,
  val hospitalId: UUID?,
  val registrationId: UUID?,
  val patientId: UUID?,
  val admissionId: UUID?,
  val mlcNumber: String?,
  val incidentType: String?,
  val policeStation: String?,
  val policeStationAddress: String?,
  val policeOfficerName: String?,
  val policeOfficerPhone: String?,
  val firNumber: String?,
  val informedOfficer: String?,
  val informedAt: Instant?,
  val injuryDescription: String?,
  val injuryReport: String?,
  val injuryReportBy: UUID?,
  val injuryReportAt: Instant?,
  val ageEstimationYears: Int?,
  val ageEstimationBasis: String?,
  val ageEstimationNotes: String?,
  val ageEstimatedBy: UUID?,
  val ageEstimatedAt: Instant?,
  val firCopyFileName: String?,
  val firCopyContentType: String?,
  val firCopySizeBytes: Long?,
  val firCopyChecksum: String?,
  val firCopyUploadedAt: Instant?,
  val samplesCollected: Boolean,
  val samplesHandedOverAt: Instant?,
  val handedOverTo: String?,
  val courtRequisition: Boolean,
  val status: String,
  val notes: String?,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: MlcRecord) =
      MlcRecordView(
        e.id,
        e.hospitalId,
        e.registrationId,
        e.patientId,
        e.admissionId,
        e.mlcNumber,
        e.incidentType,
        e.policeStation,
        e.policeStationAddress,
        e.policeOfficerName,
        e.policeOfficerPhone,
        e.firNumber,
        e.informedOfficer,
        e.informedAt,
        e.injuryDescription,
        e.injuryReport,
        e.injuryReportBy,
        e.injuryReportAt,
        e.ageEstimationYears,
        e.ageEstimationBasis,
        e.ageEstimationNotes,
        e.ageEstimatedBy,
        e.ageEstimatedAt,
        e.firCopyFileName,
        e.firCopyContentType,
        e.firCopySizeBytes,
        e.firCopyChecksum,
        e.firCopyUploadedAt,
        e.samplesCollected,
        e.samplesHandedOverAt,
        e.handedOverTo,
        e.courtRequisition,
        e.status,
        e.notes,
        e.recordedBy,
      )
  }
}

@RestController
@RequestMapping("/api/v1/emergency")
class EmergencyDepthController(
  private val service: EmergencyDepthService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping("/trauma-registry")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergency:write:emergency")
  fun createTrauma(
    @RequestBody dto: TraumaRegistryCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TraumaRegistryView> =
    ApiResponse.ok(service.createTrauma(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/trauma-registry")
  @RequiresPermission("emergency:read:emergency")
  fun listTrauma(
    @RequestParam(name = "registrationId", required = false) registrationId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TraumaRegistryView>> = ApiResponse.ok(service.listTrauma(registrationId, principal.hospitalId))

  @PostMapping("/mass-casualty")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergency:write:emergency")
  fun createMassCasualty(
    @RequestBody dto: MassCasualtyCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MassCasualtyView> =
    ApiResponse.ok(service.createMassCasualty(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/mass-casualty")
  @RequiresPermission("emergency:read:emergency")
  fun listMassCasualty(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MassCasualtyView>> = ApiResponse.ok(service.listMassCasualty(principal.hospitalId))

  @PatchMapping("/mass-casualty/{id}")
  @RequiresPermission("emergency:write:emergency")
  fun updateMassCasualty(
    @PathVariable id: UUID,
    @RequestBody dto: MassCasualtyUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MassCasualtyView> = ApiResponse.ok(service.updateMassCasualty(id, dto, principal.userId, principal.hospitalId))

  @PatchMapping("/mass-casualty/{id}/stand-down")
  @RequiresPermission("emergency:write:emergency")
  fun standDownMassCasualty(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MassCasualtyView> = ApiResponse.ok(service.standDownMassCasualty(id, principal.userId, principal.hospitalId))

  @PostMapping("/ems-handovers", "/ems/inbound")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergency:write:emergency")
  fun createEmsHandover(
    @RequestBody dto: EmsHandoverCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmsHandoverView> =
    ApiResponse.ok(service.createEmsHandover(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/ems-handovers")
  @RequiresPermission("emergency:read:emergency")
  fun listEmsHandovers(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmsHandoverView>> = ApiResponse.ok(service.listEmsHandovers(principal.hospitalId))

  @PatchMapping("/ems-handovers/{id}/status")
  @RequiresPermission("emergency:write:emergency")
  fun updateEmsHandoverStatus(
    @PathVariable id: UUID,
    @RequestBody dto: EmsHandoverStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmsHandoverView> = ApiResponse.ok(service.updateEmsHandoverStatus(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/registrations/{id}/mlc-record")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergency:write:emergency")
  fun createMlcRecord(
    @PathVariable id: UUID,
    @RequestBody dto: MlcRecordCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MlcRecordView> = ApiResponse.ok(service.createMlcRecord(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/mlc-records")
  @RequiresPermission("emergency:read:emergency")
  fun listMlcRecords(
    @RequestParam(name = "registrationId", required = false) registrationId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MlcRecordView>> = ApiResponse.ok(service.listMlcRecords(registrationId, principal.hospitalId))

  @PatchMapping("/mlc-records/{id}")
  @RequiresPermission("emergency:write:emergency")
  fun updateMlcRecord(
    @PathVariable id: UUID,
    @RequestBody dto: MlcRecordUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MlcRecordView> = ApiResponse.ok(service.updateMlcRecord(id, dto, principal.userId, principal.hospitalId))
}
