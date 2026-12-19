package com.squamed.core.laboratory.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.laboratory.service.LabIndiaService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

data class ReferralSendRequest(
  val trackingNo: String? = null,
)

data class ReferralCancelRequest(
  val reason: String? = null,
)

@RestController
@RequestMapping("/api/v1/lab")
class LabIndiaController(
  private val labIndiaService: LabIndiaService,
  private val tenantResolver: TenantResolver,
) {
  // -- collection centres ---------------------------------------------------

  @GetMapping("/collection-centers")
  @RequiresPermission("laboratory:read:lab")
  fun collectionCenters(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CollectionCenterView>> = ApiResponse.ok(labIndiaService.collectionCenters(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/collection-centers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("laboratory:manage:collection")
  fun createCollectionCenter(
    @RequestBody dto: CollectionCenterRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CollectionCenterView> =
    ApiResponse.ok(
      labIndiaService.createCollectionCenter(
        tenantResolver.pinOrDefault(principal, dto.hospitalId),
        dto,
        principal.userId,
      ),
    )

  @PutMapping("/collection-centers/{id}")
  @RequiresPermission("laboratory:manage:collection")
  fun updateCollectionCenter(
    @PathVariable id: UUID,
    @RequestBody dto: CollectionCenterRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CollectionCenterView> =
    ApiResponse.ok(
      labIndiaService.updateCollectionCenter(
        id,
        tenantResolver.pinOrDefault(principal, dto.hospitalId),
        dto,
        principal.userId,
      ),
    )

  // -- barcode specimen labels ---------------------------------------------

  @GetMapping("/orders/{id}/labels")
  @RequiresPermission("laboratory:read:lab")
  fun labels(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecimenLabelView>> = ApiResponse.ok(labIndiaService.specimenLabels(id, tenantResolver.pin(principal, null), false, principal.userId))

  @PostMapping("/orders/{id}/labels/print")
  @RequiresPermission("laboratory:collect:lab")
  fun printLabels(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecimenLabelView>> = ApiResponse.ok(labIndiaService.specimenLabels(id, tenantResolver.pin(principal, null), true, principal.userId))

  // -- outsourced referrals -------------------------------------------------

  @GetMapping("/referrals")
  @RequiresPermission("laboratory:read:lab")
  fun referrals(
    @RequestParam(required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReferralView>> = ApiResponse.ok(labIndiaService.referrals(tenantResolver.pin(principal, null), status))

  @GetMapping("/orders/{id}/referrals")
  @RequiresPermission("laboratory:read:lab")
  fun orderReferrals(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReferralView>> =
    ApiResponse.ok(
      labIndiaService.referrals(tenantResolver.pin(principal, null), null).filter { it.labOrderId == id },
    )

  @PostMapping("/orders/{id}/referrals")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("laboratory:manage:referral")
  fun createReferral(
    @PathVariable id: UUID,
    @RequestBody dto: ReferralCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReferralView> = ApiResponse.ok(labIndiaService.createReferral(id, tenantResolver.pin(principal, null), dto, principal.userId))

  @PostMapping("/referrals/{id}/send")
  @RequiresPermission("laboratory:manage:referral")
  fun sendReferral(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: ReferralSendRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReferralView> = ApiResponse.ok(labIndiaService.sendReferral(id, tenantResolver.pin(principal, null), dto?.trackingNo, principal.userId))

  @PostMapping("/referrals/{id}/receive")
  @RequiresPermission("laboratory:manage:referral")
  fun receiveReferral(
    @PathVariable id: UUID,
    @RequestBody dto: ReferralReceiveRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReferralView> = ApiResponse.ok(labIndiaService.receiveReferral(id, tenantResolver.pin(principal, null), dto, principal.userId))

  @PostMapping("/referrals/{id}/cancel")
  @RequiresPermission("laboratory:manage:referral")
  fun cancelReferral(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: ReferralCancelRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReferralView> = ApiResponse.ok(labIndiaService.cancelReferral(id, tenantResolver.pin(principal, null), dto?.reason, principal.userId))

  // -- NABL / EQAS / AMC / traceability ------------------------------------

  @GetMapping("/compliance/nabl")
  @RequiresPermission("laboratory:read:lab")
  fun nabl(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NablView>> = ApiResponse.ok(labIndiaService.nablRecords(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/compliance/nabl")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("laboratory:manage:compliance")
  fun createNabl(
    @RequestBody dto: NablRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NablView> = ApiResponse.ok(labIndiaService.createNabl(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/compliance/eqas")
  @RequiresPermission("laboratory:read:lab")
  fun eqas(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EqasView>> = ApiResponse.ok(labIndiaService.eqasRecords(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/compliance/eqas")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("laboratory:manage:compliance")
  fun createEqas(
    @RequestBody dto: EqasRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EqasView> = ApiResponse.ok(labIndiaService.createEqas(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/compliance/amc")
  @RequiresPermission("laboratory:read:lab")
  fun amc(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AmcView>> = ApiResponse.ok(labIndiaService.amcRecords(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/compliance/amc")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("laboratory:manage:compliance")
  fun createAmc(
    @RequestBody dto: AmcRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AmcView> = ApiResponse.ok(labIndiaService.createAmc(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/compliance/traceability")
  @RequiresPermission("laboratory:read:lab")
  fun traceability(
    @RequestParam(required = false) orderId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TraceabilityView>> = ApiResponse.ok(labIndiaService.traceabilityRecords(tenantResolver.pinOrDefault(principal, null), orderId))

  @PostMapping("/compliance/traceability")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("laboratory:manage:compliance")
  fun createTraceability(
    @RequestBody dto: TraceabilityRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TraceabilityView> = ApiResponse.ok(labIndiaService.createTraceability(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // -- synoptic reporting ---------------------------------------------------

  @GetMapping("/synoptic/templates")
  @RequiresPermission("laboratory:read:lab")
  fun synopticTemplates(
    @RequestParam(required = false) subjectType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SynopticTemplateView>> = ApiResponse.ok(labIndiaService.synopticTemplates(tenantResolver.pin(principal, null), subjectType))

  @PostMapping("/synoptic/templates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("laboratory:manage:synoptic")
  fun createSynopticTemplate(
    @RequestBody dto: SynopticTemplateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SynopticTemplateView> =
    ApiResponse.ok(labIndiaService.createSynopticTemplate(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/synoptic/reports")
  @RequiresPermission("laboratory:read:lab")
  fun synopticReports(
    @RequestParam(required = false) subjectType: String?,
    @RequestParam(required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SynopticReportView>> = ApiResponse.ok(labIndiaService.synopticReports(tenantResolver.pinOrDefault(principal, null), subjectType, status))

  @PostMapping("/synoptic/reports")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("laboratory:manage:synoptic")
  fun createSynopticReport(
    @RequestBody dto: SynopticReportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SynopticReportView> = ApiResponse.ok(labIndiaService.createSynopticReport(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PutMapping("/synoptic/reports/{id}")
  @RequiresPermission("laboratory:manage:synoptic")
  fun updateSynopticReport(
    @PathVariable id: UUID,
    @RequestBody dto: SynopticReportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SynopticReportView> =
    ApiResponse.ok(labIndiaService.updateSynopticReport(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/synoptic/reports/{id}/finalize")
  @RequiresPermission("laboratory:manage:synoptic")
  fun finalizeSynopticReport(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SynopticReportView> =
    ApiResponse.ok(labIndiaService.finalizeSynopticReport(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  // -- closed-loop critical result communication ---------------------------

  @GetMapping("/critical-results/{id}/communications")
  @RequiresPermission("laboratory:read:lab")
  fun criticalCommunications(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CriticalCommunicationView>> = ApiResponse.ok(labIndiaService.criticalCommunications(id, tenantResolver.pin(principal, null)))

  @PostMapping("/critical-results/{id}/communications")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("laboratory:communicate:critical")
  fun addCriticalCommunication(
    @PathVariable id: UUID,
    @RequestBody dto: CriticalCommunicationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CriticalCommunicationView> =
    ApiResponse.ok(labIndiaService.addCriticalCommunication(id, tenantResolver.pin(principal, null), dto, principal.userId))

  @PostMapping("/critical-results/{id}/close")
  @RequiresPermission("laboratory:communicate:critical")
  fun closeCriticalResult(
    @PathVariable id: UUID,
    @RequestBody dto: CriticalCloseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CriticalResultView> = ApiResponse.ok(labIndiaService.closeCriticalResult(id, tenantResolver.pin(principal, null), dto, principal.userId))

  // -- report print view (local language) ----------------------------------

  @GetMapping("/orders/{id}/report-print")
  @RequiresPermission("laboratory:read:lab")
  fun reportPrint(
    @PathVariable id: UUID,
    @RequestParam(required = false, defaultValue = "en") language: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabReportPrintView> = ApiResponse.ok(labIndiaService.reportPrintView(id, tenantResolver.pin(principal, null), language))
}
