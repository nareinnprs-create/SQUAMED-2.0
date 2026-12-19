package com.squamed.core.patientdocs.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.patientdocs.service.PatientDocsService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** Staff-facing patient documents, rights workflows and attendant gate integration. */
@RestController
@RequestMapping("/api/v1/patientdocs")
class PatientDocsController(
  private val service: PatientDocsService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID = tenantResolver.pinOrDefault(principal, null)

  // --- Printable documents --------------------------------------------------
  @GetMapping("/discharge/{admissionId}")
  @RequiresPermission("patientdocs:read:patientdocs")
  fun discharge(
    @PathVariable admissionId: UUID,
    @RequestParam(name = "lang", required = false) lang: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(service.dischargeDocument(hospitalId(principal), admissionId, lang))

  @GetMapping("/patients/{patientId}/medications")
  @RequiresPermission("patientdocs:read:patientdocs")
  fun medications(
    @PathVariable patientId: UUID,
    @RequestParam(name = "lang", required = false) lang: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(service.medicationSchedule(hospitalId(principal), patientId, lang))

  @GetMapping("/payments/{paymentId}/receipt")
  @RequiresPermission("patientdocs:read:patientdocs")
  fun receipt(
    @PathVariable paymentId: UUID,
    @RequestParam(name = "lang", required = false) lang: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(service.paymentReceipt(hospitalId(principal), paymentId, lang))

  @GetMapping("/rights-charter")
  @RequiresPermission("patientdocs:read:patientdocs")
  fun rightsCharter(
    @RequestParam(name = "lang", required = false) lang: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(service.rightsCharter(hospitalId(principal), lang))

  @GetMapping("/passes/{id}/document")
  @RequiresPermission("patientdocs:read:patientdocs")
  fun passDocument(
    @PathVariable id: UUID,
    @RequestParam(name = "lang", required = false) lang: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(service.passDocument(hospitalId(principal), id, lang))

  // --- Grievance SLA workflow ----------------------------------------------
  @GetMapping("/grievances")
  @RequiresPermission("patientdocs:read:patientdocs")
  fun grievances(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "overdueOnly", required = false, defaultValue = "false") overdueOnly: Boolean,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.listGrievances(hospitalId(principal), status, patientId, overdueOnly))

  @GetMapping("/grievances/{id}/events")
  @RequiresPermission("patientdocs:read:patientdocs")
  fun grievanceEvents(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.grievanceEvents(hospitalId(principal), id))

  @PostMapping("/grievances/{id}/acknowledge")
  @RequiresPermission("patientdocs:write:patientdocs")
  fun acknowledgeGrievance(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: GrievanceActionDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.acknowledgeGrievance(hospitalId(principal), id, dto ?: GrievanceActionDto(), principal.userId))

  @PostMapping("/grievances/{id}/resolve")
  @RequiresPermission("patientdocs:write:patientdocs")
  fun resolveGrievance(
    @PathVariable id: UUID,
    @RequestBody dto: GrievanceActionDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.resolveGrievance(hospitalId(principal), id, dto, principal.userId))

  @PostMapping("/grievances/{id}/escalate")
  @RequiresPermission("patientdocs:write:patientdocs")
  fun escalateGrievance(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: GrievanceActionDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.escalateGrievance(hospitalId(principal), id, dto ?: GrievanceActionDto(), principal.userId))

  // --- Medical records requests --------------------------------------------
  @GetMapping("/medical-records")
  @RequiresPermission("patientdocs:read:patientdocs")
  fun medicalRecords(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "paymentStatus", required = false) paymentStatus: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.listMedicalRecordsRequests(hospitalId(principal), status, paymentStatus, patientId))

  @PostMapping("/medical-records/{id}/update")
  @RequiresPermission("patientdocs:write:patientdocs")
  fun updateMedicalRecords(
    @PathVariable id: UUID,
    @RequestBody dto: MedicalRecordsUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.updateMedicalRecordsRequest(hospitalId(principal), id, dto, principal.userId))

  // --- DPDP privacy requests -----------------------------------------------
  @GetMapping("/dpdp-requests")
  @RequiresPermission("patientdocs:read:patientdocs")
  fun dpdpRequests(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.listDpdpRequests(hospitalId(principal), status, patientId))

  @PostMapping("/dpdp-requests/{id}/respond")
  @RequiresPermission("patientdocs:write:patientdocs")
  fun respondDpdp(
    @PathVariable id: UUID,
    @RequestBody dto: DpdpRespondDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.respondDpdpRequest(hospitalId(principal), id, dto, principal.userId))

  // --- Attendant passes / gate ---------------------------------------------
  @GetMapping("/passes")
  @RequiresPermission("patientdocs:read:patientdocs")
  fun passes(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.listPasses(hospitalId(principal), status, patientId))

  @PostMapping("/passes")
  @RequiresPermission("patientdocs:write:patientdocs")
  fun issuePass(
    @RequestBody dto: VisitorPassIssueRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.issueVisitorPass(hospitalId(principal), dto, principal.userId))

  @PostMapping("/passes/{id}/revoke")
  @RequiresPermission("patientdocs:write:patientdocs")
  fun revokePass(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: VisitorPassRevokeRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.revokePass(hospitalId(principal), id, dto?.reason, principal.userId))

  @PostMapping("/passes/{id}/return")
  @RequiresPermission("patientdocs:write:patientdocs")
  fun returnPass(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.returnPass(hospitalId(principal), id, principal.userId))

  @GetMapping("/passes/lookup")
  @RequiresPermission("patientdocs:read:patientdocs")
  fun lookupPass(
    @RequestParam(name = "token") token: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.lookupPass(hospitalId(principal), token))

  @PostMapping("/passes/scan")
  @RequiresPermission("patientdocs:write:patientdocs")
  fun scanPass(
    @RequestBody dto: VisitorPassScanDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VisitorPassScanView> = ApiResponse.ok(service.scanPass(hospitalId(principal), dto, principal.userId))

  @GetMapping("/passes/movements")
  @RequiresPermission("patientdocs:read:patientdocs")
  fun passMovements(
    @RequestParam(name = "passId", required = false) passId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.passMovements(hospitalId(principal), passId))
}

data class VisitorPassRevokeRequest(
  val reason: String? = null,
)
