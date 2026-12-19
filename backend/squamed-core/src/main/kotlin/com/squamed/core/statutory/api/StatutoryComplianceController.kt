package com.squamed.core.statutory.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.statutory.service.BmwBinDto
import com.squamed.core.statutory.service.BmwCollectionDto
import com.squamed.core.statutory.service.BmwManifestDto
import com.squamed.core.statutory.service.BmwTransportCompleteDto
import com.squamed.core.statutory.service.BmwTransportDto
import com.squamed.core.statutory.service.LicenceCreateDto
import com.squamed.core.statutory.service.LicenceUpdateDto
import com.squamed.core.statutory.service.OrganWorkflowAdvanceDto
import com.squamed.core.statutory.service.PcpndtAuditDto
import com.squamed.core.statutory.service.PortalSubmitDto
import com.squamed.core.statutory.service.StatutoryComplianceService
import com.squamed.core.statutory.service.StatutoryWorkflowService
import com.squamed.core.statutory.service.TransplantCoordinatorDto
import com.squamed.core.statutory.service.TransplantLicenceDto
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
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

@RestController
@RequestMapping("/api/v1/statutory")
class StatutoryComplianceController(
  private val complianceService: StatutoryComplianceService,
  private val workflowService: StatutoryWorkflowService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID =
    tenantResolver.pinOrDefault(principal, null) ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")

  // --- Portal submission hooks ------------------------------------------------
  @PostMapping("/portal/submissions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("statutory:manage:portal")
  fun submitPortal(
    @RequestBody dto: PortalSubmitDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(complianceService.submitPortal(hospitalId(principal), dto, principal.userId))

  @GetMapping("/portal/submissions")
  @RequiresPermission("statutory:read:licence")
  fun portalSubmissions(
    @RequestParam(name = "registerType", required = false) registerType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(complianceService.portalSubmissions(hospitalId(principal), registerType))

  @GetMapping("/portal/submissions/export")
  @RequiresPermission("statutory:read:licence")
  fun exportPortalSubmissions(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = csv("portal-submissions.csv", complianceService.portalCsv(hospitalId(principal)))

  // --- Licences + expiry alerts ----------------------------------------------
  @PostMapping("/licences")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("statutory:manage:licence")
  fun createLicence(
    @RequestBody dto: LicenceCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(complianceService.createLicence(hospitalId(principal), dto, principal.userId))

  @GetMapping("/licences")
  @RequiresPermission("statutory:read:licence")
  fun licences(
    @RequestParam(name = "licenceType", required = false) licenceType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(complianceService.licences(hospitalId(principal), licenceType))

  @PatchMapping("/licences/{id}")
  @RequiresPermission("statutory:manage:licence")
  fun updateLicence(
    @PathVariable id: UUID,
    @RequestBody dto: LicenceUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(complianceService.updateLicence(id, hospitalId(principal), dto, principal.userId))

  @GetMapping("/licences/alerts")
  @RequiresPermission("statutory:read:licence")
  fun licenceAlerts(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> {
    complianceService.evaluateAlerts(hospitalId(principal))
    return ApiResponse.ok(complianceService.alerts(hospitalId(principal)))
  }

  @PostMapping("/licences/alerts/{id}/acknowledge")
  @RequiresPermission("statutory:manage:licence")
  fun acknowledgeAlert(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(complianceService.acknowledgeAlert(id, hospitalId(principal), principal.userId))

  @GetMapping("/licences/export")
  @RequiresPermission("statutory:read:licence")
  fun exportLicences(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = csv("licences.csv", complianceService.licenceCsv(hospitalId(principal)))

  @GetMapping("/inspection-evidence-pack")
  @RequiresPermission("statutory:read:licence")
  fun inspectionEvidencePack(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(complianceService.inspectionEvidencePack(hospitalId(principal)))

  @GetMapping("/inspection-evidence-pack/html", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("statutory:read:licence")
  fun inspectionEvidencePackHtml(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(complianceService.inspectionEvidencePackHtml(hospitalId(principal)))

  // --- PCPNDT audit + Form F / Form III --------------------------------------
  @PostMapping("/pcpndt/{id}/audit")
  @RequiresPermission("qms:write:qms")
  fun auditPcpndt(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: PcpndtAuditDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(complianceService.auditPcpndt(id, hospitalId(principal), dto ?: PcpndtAuditDto(), principal.userId))

  @GetMapping("/pcpndt/audit/export")
  @RequiresPermission("qms:read:qms")
  fun exportPcpndtAudit(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = csv("pcpndt-audit.csv", complianceService.pcpndtAuditCsv(hospitalId(principal)))

  @GetMapping("/pcpndt/{id}/form-f", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("qms:read:qms")
  fun pcpndtFormF(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(complianceService.pcpndtFormFHtml(id, hospitalId(principal)))

  @GetMapping("/pcpndt/{id}/form-iii", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("qms:read:qms")
  fun pcpndtFormIii(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(complianceService.pcpndtFormIiiHtml(id, hospitalId(principal)))

  // --- Government format prints / exports ------------------------------------
  @GetMapping("/mlc/register/html", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("qms:read:qms")
  fun mlcRegisterHtml(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(complianceService.mlcRegisterHtml(hospitalId(principal)))

  @GetMapping("/births/{id}/municipal-report", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("qms:read:qms")
  fun municipalBirthReport(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(complianceService.municipalBirthHtml(id, hospitalId(principal)))

  @GetMapping("/deaths/{id}/municipal-report", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("qms:read:qms")
  fun municipalDeathReport(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(complianceService.municipalDeathHtml(id, hospitalId(principal)))

  @GetMapping("/radiation/{id}/aerb-form", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("qms:read:qms")
  fun aerbForm(
    @PathVariable id: UUID,
    @RequestParam(name = "formType", required = false) formType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(complianceService.aerbFormHtml(id, hospitalId(principal), formType))

  @GetMapping("/ndps/register/html", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("qms:read:qms")
  fun ndpsRegisterHtml(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(complianceService.ndpsRegisterHtml(hospitalId(principal)))

  @GetMapping("/bmw/annual-return")
  @RequiresPermission("qms:read:qms")
  fun bmwAnnualReturn(
    @RequestParam(name = "year", required = false) year: Int?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(complianceService.bmwAnnualReturn(hospitalId(principal), year ?: LocalDate.now().year))

  @GetMapping("/bmw/annual-return/html", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("qms:read:qms")
  fun bmwAnnualReturnHtml(
    @RequestParam(name = "year", required = false) year: Int?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(complianceService.bmwAnnualReturnHtml(hospitalId(principal), year ?: LocalDate.now().year))

  @GetMapping("/bmw/annual-return/export")
  @RequiresPermission("qms:read:qms")
  fun bmwAnnualReturnCsv(
    @RequestParam(name = "year", required = false) year: Int?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = csv("bmw-annual-return.csv", complianceService.bmwAnnualReturnCsv(hospitalId(principal), year ?: LocalDate.now().year))

  @GetMapping("/idsp/weekly")
  @RequiresPermission("qms:read:qms")
  fun idspWeekly(
    @RequestParam(name = "week", required = false) week: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> {
    val (targetWeek, rows) = complianceService.idspWeeklyRows(hospitalId(principal), week)
    return ApiResponse.ok(mapOf("week" to targetWeek, "total" to rows.size, "rows" to rows))
  }

  @GetMapping("/idsp/weekly/html", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("qms:read:qms")
  fun idspWeeklyHtml(
    @RequestParam(name = "week", required = false) week: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(complianceService.idspWeeklyHtml(hospitalId(principal), week))

  @GetMapping("/idsp/weekly/export")
  @RequiresPermission("qms:read:qms")
  fun idspWeeklyCsv(
    @RequestParam(name = "week", required = false) week: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> {
    val (targetWeek, csv) = complianceService.idspWeeklyCsv(hospitalId(principal), week)
    return csv("idsp-weekly-$targetWeek.csv", csv)
  }

  // --- BMW operational workflow ----------------------------------------------
  @PostMapping("/bmw/bins")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("statutory:manage:bmw")
  fun createBin(
    @RequestBody dto: BmwBinDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.createBin(hospitalId(principal), dto, principal.userId))

  @GetMapping("/bmw/bins")
  @RequiresPermission("qms:read:qms")
  fun bins(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.bins(hospitalId(principal)))

  @PatchMapping("/bmw/bins/{id}")
  @RequiresPermission("statutory:manage:bmw")
  fun updateBin(
    @PathVariable id: UUID,
    @RequestBody dto: BmwBinDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.updateBin(id, hospitalId(principal), dto, principal.userId))

  @PostMapping("/bmw/collections")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("statutory:manage:bmw")
  fun logCollection(
    @RequestBody dto: BmwCollectionDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.logCollection(hospitalId(principal), dto, principal.userId))

  @GetMapping("/bmw/collections")
  @RequiresPermission("qms:read:qms")
  fun collections(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.collections(hospitalId(principal)))

  @PostMapping("/bmw/manifests")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("statutory:manage:bmw")
  fun createManifest(
    @RequestBody dto: BmwManifestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.createManifest(hospitalId(principal), dto, principal.userId))

  @GetMapping("/bmw/manifests")
  @RequiresPermission("qms:read:qms")
  fun manifests(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.manifests(hospitalId(principal)))

  @GetMapping("/bmw/manifests/{id}")
  @RequiresPermission("qms:read:qms")
  fun manifestDetail(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.manifestDetail(id, hospitalId(principal)))

  @PostMapping("/bmw/manifests/{id}/collections/{collectionId}")
  @RequiresPermission("statutory:manage:bmw")
  fun assignCollection(
    @PathVariable id: UUID,
    @PathVariable collectionId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.assignCollectionToManifest(id, collectionId, hospitalId(principal), principal.userId))

  @GetMapping("/bmw/manifests/{id}/print", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("qms:read:qms")
  fun printManifest(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(workflowService.bmwManifestHtml(id, hospitalId(principal)))

  @PostMapping("/bmw/transports")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("statutory:manage:bmw")
  fun startTransport(
    @RequestBody dto: BmwTransportDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.startTransport(hospitalId(principal), dto, principal.userId))

  @GetMapping("/bmw/transports")
  @RequiresPermission("qms:read:qms")
  fun transports(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.bmwTransports(hospitalId(principal)))

  @PostMapping("/bmw/transports/{id}/complete")
  @RequiresPermission("statutory:manage:bmw")
  fun completeTransport(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: BmwTransportCompleteDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.completeTransport(id, hospitalId(principal), dto ?: BmwTransportCompleteDto(), principal.userId))

  // --- Organ transplant licence / coordinator / workflow ---------------------
  @PostMapping("/transplant/licences")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("statutory:manage:transplant")
  fun createTransplantLicence(
    @RequestBody dto: TransplantLicenceDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.createTransplantLicence(hospitalId(principal), dto, principal.userId))

  @GetMapping("/transplant/licences")
  @RequiresPermission("qms:read:qms")
  fun transplantLicences(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.transplantLicences(hospitalId(principal)))

  @PatchMapping("/transplant/licences/{id}")
  @RequiresPermission("statutory:manage:transplant")
  fun updateTransplantLicence(
    @PathVariable id: UUID,
    @RequestBody dto: TransplantLicenceDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.updateTransplantLicence(id, hospitalId(principal), dto, principal.userId))

  @PostMapping("/transplant/coordinators")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("statutory:manage:transplant")
  fun createCoordinator(
    @RequestBody dto: TransplantCoordinatorDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.createCoordinator(hospitalId(principal), dto, principal.userId))

  @GetMapping("/transplant/coordinators")
  @RequiresPermission("qms:read:qms")
  fun coordinators(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.transplantCoordinators(hospitalId(principal)))

  @PatchMapping("/transplant/coordinators/{id}")
  @RequiresPermission("statutory:manage:transplant")
  fun updateCoordinator(
    @PathVariable id: UUID,
    @RequestBody dto: TransplantCoordinatorDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.updateCoordinator(id, hospitalId(principal), dto, principal.userId))

  @PostMapping("/organ-donation/{id}/workflow")
  @RequiresPermission("statutory:manage:transplant")
  fun advanceOrganWorkflow(
    @PathVariable id: UUID,
    @RequestBody dto: OrganWorkflowAdvanceDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(workflowService.advanceOrganWorkflow(id, hospitalId(principal), dto, principal.userId))

  @GetMapping("/organ-donation/{id}/print", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("qms:read:qms")
  fun printOrganAuthorization(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(workflowService.organAuthorizationHtml(id, hospitalId(principal)))

  private fun html(body: String): ResponseEntity<String> =
    ResponseEntity
      .ok()
      .contentType(MediaType.parseMediaType("text/html;charset=UTF-8"))
      .body(body)

  private fun csv(
    filename: String,
    body: String,
  ): ResponseEntity<String> =
    ResponseEntity
      .ok()
      .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
      .header("Content-Disposition", "attachment; filename=\"$filename\"")
      .body(body)
}
