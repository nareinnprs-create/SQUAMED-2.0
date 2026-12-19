package com.squamed.core.oncology.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.oncology.domain.ChemoSafetyCheck
import com.squamed.core.oncology.domain.ClinicalTrialFlag
import com.squamed.core.oncology.domain.ExtravasationRecord
import com.squamed.core.oncology.domain.ProtocolTemplate
import com.squamed.core.oncology.domain.StagingAssessment
import com.squamed.core.oncology.domain.TumourBoardCase
import com.squamed.core.oncology.service.OncologyDepthService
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

data class TumourBoardCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val diagnosisId: UUID? = null,
  val boardDate: LocalDate? = null,
  val presentation: String? = null,
  val stagingSummary: String? = null,
  val recommendation: String? = null,
  val decision: String? = null,
  val attendees: String? = null,
  val notes: String? = null,
)

data class TumourBoardUpdateDto(
  val recommendation: String? = null,
  val decision: String? = null,
  val attendees: String? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class TumourBoardView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val diagnosisId: UUID?,
  val boardDate: LocalDate?,
  val presentation: String?,
  val stagingSummary: String?,
  val recommendation: String?,
  val decision: String?,
  val attendees: String?,
  val status: String,
  val presentedBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: TumourBoardCase) =
      TumourBoardView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.diagnosisId,
        e.boardDate,
        e.presentation,
        e.stagingSummary,
        e.recommendation,
        e.decision,
        e.attendees,
        e.status,
        e.presentedBy,
        e.notes,
      )
  }
}

data class ChemoSafetyCreateDto(
  val heightWeightVerified: Boolean? = null,
  val bsaVerified: Boolean? = null,
  val drugDoseVerified: Boolean? = null,
  val protocolVerified: Boolean? = null,
  val allergyCheck: Boolean? = null,
  val consentVerified: Boolean? = null,
  val extravasationKitReady: Boolean? = null,
  val notes: String? = null,
)

data class ChemoSafetyView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val orderId: UUID?,
  val heightWeightVerified: Boolean,
  val bsaVerified: Boolean,
  val drugDoseVerified: Boolean,
  val protocolVerified: Boolean,
  val allergyCheck: Boolean,
  val consentVerified: Boolean,
  val extravasationKitReady: Boolean,
  val checkedBy: UUID?,
  val checkedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: ChemoSafetyCheck) =
      ChemoSafetyView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.orderId,
        e.heightWeightVerified,
        e.bsaVerified,
        e.drugDoseVerified,
        e.protocolVerified,
        e.allergyCheck,
        e.consentVerified,
        e.extravasationKitReady,
        e.checkedBy,
        e.checkedAt,
        e.notes,
      )
  }
}

data class ExtravasationCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val infusionRecordId: UUID? = null,
  val chemoOrderId: UUID? = null,
  val drugName: String? = null,
  val site: String? = null,
  val occurredAt: Instant? = null,
  val grade: String? = null,
  val symptoms: String? = null,
  val antidoteGiven: String? = null,
  val actionsTaken: String? = null,
  val outcome: String? = null,
  val notes: String? = null,
)

data class ExtravasationView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val infusionRecordId: UUID?,
  val chemoOrderId: UUID?,
  val drugName: String,
  val site: String?,
  val occurredAt: Instant?,
  val grade: String?,
  val symptoms: String?,
  val antidoteGiven: String?,
  val actionsTaken: String?,
  val outcome: String?,
  val reportedBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: ExtravasationRecord) =
      ExtravasationView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.infusionRecordId,
        e.chemoOrderId,
        e.drugName,
        e.site,
        e.occurredAt,
        e.grade,
        e.symptoms,
        e.antidoteGiven,
        e.actionsTaken,
        e.outcome,
        e.reportedBy,
        e.notes,
      )
  }
}

data class ProtocolTemplateCreateDto(
  val hospitalId: UUID? = null,
  val code: String? = null,
  val name: String? = null,
  val cancerType: String? = null,
  val drugs: String? = null,
  val cycleDays: Int? = null,
  val notes: String? = null,
)

data class ProtocolTemplateView(
  val id: UUID?,
  val hospitalId: UUID?,
  val code: String,
  val name: String,
  val cancerType: String?,
  val drugs: String?,
  val cycleDays: Int?,
  val notes: String?,
  val active: Boolean,
) {
  companion object {
    fun from(e: ProtocolTemplate) = ProtocolTemplateView(e.id, e.hospitalId, e.code, e.name, e.cancerType, e.drugs, e.cycleDays, e.notes, e.active)
  }
}

data class StagingCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val diagnosisId: UUID? = null,
  val assessedOn: LocalDate? = null,
  val stagingSystem: String? = null,
  val tnmT: String? = null,
  val tnmN: String? = null,
  val tnmM: String? = null,
  val overallStage: String? = null,
  val grade: String? = null,
  val notes: String? = null,
)

data class StagingView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val diagnosisId: UUID?,
  val assessedOn: LocalDate?,
  val stagingSystem: String?,
  val tnmT: String?,
  val tnmN: String?,
  val tnmM: String?,
  val overallStage: String?,
  val grade: String?,
  val notes: String?,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: StagingAssessment) =
      StagingView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.diagnosisId,
        e.assessedOn,
        e.stagingSystem,
        e.tnmT,
        e.tnmN,
        e.tnmM,
        e.overallStage,
        e.grade,
        e.notes,
        e.recordedBy,
      )
  }
}

data class ClinicalTrialCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val diagnosisId: UUID? = null,
  val trialCode: String? = null,
  val trialName: String? = null,
  val phase: String? = null,
  val status: String? = null,
  val eligibilityNotes: String? = null,
)

data class ClinicalTrialStatusDto(
  val status: String? = null,
)

data class ClinicalTrialView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val diagnosisId: UUID?,
  val trialCode: String,
  val trialName: String?,
  val phase: String?,
  val status: String,
  val eligibilityNotes: String?,
  val flaggedBy: UUID?,
  val flaggedAt: Instant?,
) {
  companion object {
    fun from(e: ClinicalTrialFlag) =
      ClinicalTrialView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.diagnosisId,
        e.trialCode,
        e.trialName,
        e.phase,
        e.status,
        e.eligibilityNotes,
        e.flaggedBy,
        e.flaggedAt,
      )
  }
}

@RestController
@RequestMapping("/api/v1/oncology")
class OncologyDepthController(
  private val service: OncologyDepthService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping("/tumour-board")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncology:write:oncology")
  fun createTumourBoard(
    @RequestBody dto: TumourBoardCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TumourBoardView> =
    ApiResponse.ok(service.createTumourBoard(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/tumour-board")
  @RequiresPermission("oncology:read:oncology")
  fun listTumourBoard(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TumourBoardView>> = ApiResponse.ok(service.listTumourBoard(principal.hospitalId))

  @PatchMapping("/tumour-board/{id}")
  @RequiresPermission("oncology:write:oncology")
  fun updateTumourBoard(
    @PathVariable id: UUID,
    @RequestBody dto: TumourBoardUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TumourBoardView> = ApiResponse.ok(service.updateTumourBoard(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/orders/{orderId}/safety-check")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncology:write:oncology")
  fun addSafetyCheck(
    @PathVariable orderId: UUID,
    @RequestBody dto: ChemoSafetyCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChemoSafetyView> = ApiResponse.ok(service.addSafetyCheck(orderId, dto, principal.userId, principal.hospitalId))

  @GetMapping("/orders/{orderId}/safety-checks")
  @RequiresPermission("oncology:read:oncology")
  fun listSafetyChecks(
    @PathVariable orderId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChemoSafetyView>> = ApiResponse.ok(service.listSafetyChecks(orderId, principal.hospitalId))

  @PostMapping("/extravasations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncology:write:oncology")
  fun addExtravasation(
    @RequestBody dto: ExtravasationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExtravasationView> =
    ApiResponse.ok(service.addExtravasation(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/extravasations")
  @RequiresPermission("oncology:read:oncology")
  fun listExtravasations(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ExtravasationView>> = ApiResponse.ok(service.listExtravasations(principal.hospitalId))

  @PostMapping("/protocols")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncology:write:oncology")
  fun createProtocol(
    @RequestBody dto: ProtocolTemplateCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProtocolTemplateView> =
    ApiResponse.ok(service.createProtocol(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/protocols")
  @RequiresPermission("oncology:read:oncology")
  fun listProtocols(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProtocolTemplateView>> = ApiResponse.ok(service.listProtocols(principal.hospitalId))

  @PostMapping("/staging-assessments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncology:write:oncology")
  fun addStaging(
    @RequestBody dto: StagingCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StagingView> = ApiResponse.ok(service.addStaging(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/staging-assessments")
  @RequiresPermission("oncology:read:oncology")
  fun listStaging(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StagingView>> = ApiResponse.ok(service.listStaging(patientId, principal.hospitalId))

  @GetMapping("/patients/{patientId}/staging-trends")
  @RequiresPermission("oncology:read:oncology")
  fun stagingTrends(
    @PathVariable patientId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StagingView>> = ApiResponse.ok(service.listStaging(patientId, principal.hospitalId))

  @PostMapping("/clinical-trials")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncology:write:oncology")
  fun flagTrial(
    @RequestBody dto: ClinicalTrialCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinicalTrialView> = ApiResponse.ok(service.flagTrial(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/clinical-trials")
  @RequiresPermission("oncology:read:oncology")
  fun listTrials(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinicalTrialView>> = ApiResponse.ok(service.listTrials(patientId, principal.hospitalId))

  @PatchMapping("/clinical-trials/{id}/status")
  @RequiresPermission("oncology:write:oncology")
  fun updateTrialStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ClinicalTrialStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinicalTrialView> = ApiResponse.ok(service.updateTrialStatus(id, dto, principal.userId, principal.hospitalId))
}
