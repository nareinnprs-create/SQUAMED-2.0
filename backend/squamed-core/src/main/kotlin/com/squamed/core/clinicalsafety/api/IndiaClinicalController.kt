package com.squamed.core.clinicalsafety.api

import com.squamed.core.clinicalsafety.service.IndiaClinicalService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.format.annotation.DateTimeFormat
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
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/clinical-safety")
class IndiaClinicalController(
  private val indiaClinicalService: IndiaClinicalService,
  private val tenantResolver: TenantResolver,
) {
  // -- age estimation --------------------------------------------------------

  @GetMapping("/patients/{patientId}/age-estimation")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun latestAgeEstimation(
    @PathVariable patientId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AgeEstimationView?> = ApiResponse.ok(indiaClinicalService.latestAgeEstimation(patientId, principal.hospitalId))

  @GetMapping("/patients/{patientId}/age-estimations")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun listAgeEstimations(
    @PathVariable patientId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AgeEstimationView>> = ApiResponse.ok(indiaClinicalService.listAgeEstimations(patientId, principal.hospitalId))

  @PostMapping("/patients/{patientId}/age-estimation")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun createAgeEstimation(
    @PathVariable patientId: UUID,
    @RequestBody dto: AgeEstimationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AgeEstimationView> =
    ApiResponse.ok(
      indiaClinicalService.createAgeEstimation(
        patientId,
        dto,
        tenantResolver.pinOrDefault(principal, dto.hospitalId),
        principal.userId,
      ),
    )

  // -- death summary ---------------------------------------------------------

  @GetMapping("/patients/{patientId}/death-summaries")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun listDeathSummaries(
    @PathVariable patientId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeathSummaryView>> = ApiResponse.ok(indiaClinicalService.listDeathSummaries(patientId, principal.hospitalId))

  @GetMapping("/death-summaries/{id}")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun getDeathSummary(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeathSummaryView> = ApiResponse.ok(indiaClinicalService.getDeathSummary(id, principal.hospitalId))

  @PostMapping("/patients/{patientId}/death-summaries")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun createDeathSummary(
    @PathVariable patientId: UUID,
    @RequestBody dto: DeathSummaryCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeathSummaryView> =
    ApiResponse.ok(
      indiaClinicalService.createDeathSummary(
        patientId,
        dto,
        tenantResolver.pinOrDefault(principal, dto.hospitalId),
        principal.userId,
      ),
    )

  @PatchMapping("/death-summaries/{id}/finalize")
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun finalizeDeathSummary(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeathSummaryView> = ApiResponse.ok(indiaClinicalService.finalizeDeathSummary(id, principal.hospitalId, principal.userId))

  // -- DAMA / LAMA consent ---------------------------------------------------

  @GetMapping("/patients/{patientId}/dama-consents")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun listDamaConsents(
    @PathVariable patientId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DamaConsentView>> = ApiResponse.ok(indiaClinicalService.listDamaConsents(patientId, principal.hospitalId))

  @PostMapping("/patients/{patientId}/dama-consents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun createDamaConsent(
    @PathVariable patientId: UUID,
    @RequestBody dto: DamaConsentCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DamaConsentView> =
    ApiResponse.ok(
      indiaClinicalService.createDamaConsent(
        patientId,
        dto,
        tenantResolver.pinOrDefault(principal, dto.hospitalId),
        principal.userId,
      ),
    )

  // -- referral-to-higher-centre packet -------------------------------------

  @GetMapping("/encounters/{encounterId}/referral-packets")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun listReferralPackets(
    @PathVariable encounterId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReferralPacketView>> = ApiResponse.ok(indiaClinicalService.listReferralPackets(encounterId, principal.hospitalId))

  @GetMapping("/referral-packets/{id}")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun getReferralPacket(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReferralPacketView> = ApiResponse.ok(indiaClinicalService.getReferralPacket(id, principal.hospitalId))

  @PostMapping("/encounters/{encounterId}/referral-packets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun createReferralPacket(
    @PathVariable encounterId: UUID,
    @RequestBody dto: ReferralPacketCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReferralPacketView> =
    ApiResponse.ok(
      indiaClinicalService.createReferralPacket(
        encounterId,
        dto,
        tenantResolver.pinOrDefault(principal, dto.hospitalId),
        principal.userId,
      ),
    )

  @PatchMapping("/referral-packets/{id}/status")
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun updateReferralPacketStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ReferralPacketStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReferralPacketView> = ApiResponse.ok(indiaClinicalService.updateReferralPacketStatus(id, dto, principal.hospitalId, principal.userId))

  // -- outcome registry + NABH indicators -----------------------------------

  @PostMapping("/outcome-events")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalsafety:write:registry")
  @Transactional
  fun createOutcomeEvent(
    @RequestBody dto: OutcomeEventCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OutcomeEventView> =
    ApiResponse.ok(
      indiaClinicalService.createOutcomeEvent(
        dto,
        tenantResolver.pinOrDefault(principal, dto.hospitalId),
        principal.userId,
      ),
    )

  @GetMapping("/outcome-events")
  @RequiresPermission("clinicalsafety:read:registry")
  @Transactional(readOnly = true)
  fun listOutcomeEvents(
    @RequestParam(name = "eventType", required = false) eventType: String?,
    @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
    @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OutcomeEventView>> = ApiResponse.ok(indiaClinicalService.listOutcomeEvents(principal.hospitalId, eventType, from, to))

  @GetMapping("/outcome-indicators")
  @RequiresPermission("clinicalsafety:read:registry")
  @Transactional(readOnly = true)
  fun outcomeIndicators(
    @RequestParam(name = "days", defaultValue = "90") days: Int,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NabhIndicatorView>> = ApiResponse.ok(indiaClinicalService.outcomeIndicators(principal.hospitalId, days))
}
