package com.squamed.core.patientdocs.api

import com.squamed.core.common.api.ApiResponse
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

/** Patient self-service documents, rights charter, grievances, records and DPDP requests. */
@RestController
@RequestMapping("/api/v1/portal")
class PortalDocsController(
  private val service: PatientDocsService,
) {
  // --- Printable documents --------------------------------------------------
  @GetMapping("/documents/discharge")
  @RequiresPermission("portal:read:self")
  fun dischargeDocuments(
    @RequestParam(name = "lang", required = false) lang: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PrintDocumentView>> = ApiResponse.ok(service.portalDischargeDocuments(principal.userId, lang))

  @GetMapping("/documents/discharge/{admissionId}")
  @RequiresPermission("portal:read:self")
  fun dischargeDocument(
    @PathVariable admissionId: UUID,
    @RequestParam(name = "lang", required = false) lang: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(service.portalDischargeDocument(principal.userId, admissionId, lang))

  @GetMapping("/documents/medications")
  @RequiresPermission("portal:read:self")
  fun medications(
    @RequestParam(name = "lang", required = false) lang: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(service.portalMedicationSchedule(principal.userId, lang))

  @GetMapping("/documents/receipt/{paymentId}")
  @RequiresPermission("portal:read:self")
  fun receipt(
    @PathVariable paymentId: UUID,
    @RequestParam(name = "lang", required = false) lang: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(service.portalPaymentReceipt(principal.userId, paymentId, lang))

  @GetMapping("/documents/pass/{passId}")
  @RequiresPermission("portal:read:self")
  fun passDocument(
    @PathVariable passId: UUID,
    @RequestParam(name = "lang", required = false) lang: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(service.portalPassDocument(principal.userId, passId, lang))

  @GetMapping("/rights-charter")
  @RequiresPermission("portal:read:self")
  fun rightsCharter(
    @RequestParam(name = "lang", required = false) lang: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintDocumentView> = ApiResponse.ok(service.portalRightsCharter(principal.userId, lang))

  // --- Attendant passes -----------------------------------------------------
  @GetMapping("/visitor-passes")
  @RequiresPermission("portal:read:self")
  fun visitorPasses(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.portalVisitorPasses(principal.userId))

  // --- Grievance SLA --------------------------------------------------------
  @GetMapping("/grievances")
  @RequiresPermission("portal:read:self")
  fun grievances(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.portalGrievances(principal.userId))

  @PostMapping("/grievances")
  @RequiresPermission("portal:update:self")
  fun createGrievance(
    @RequestBody dto: GrievanceCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.createGrievanceForAccount(principal.userId, dto))

  // --- Medical records requests --------------------------------------------
  @GetMapping("/medical-records-requests")
  @RequiresPermission("portal:read:self")
  fun medicalRecordsRequests(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.portalMedicalRecordsRequests(principal.userId))

  @PostMapping("/medical-records-requests")
  @RequiresPermission("portal:update:self")
  fun createMedicalRecordsRequest(
    @RequestBody dto: MedicalRecordsRequestCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.createMedicalRecordsRequestForAccount(principal.userId, dto))

  @PostMapping("/medical-records-requests/{id}/pay")
  @RequiresPermission("portal:pay:self")
  fun payMedicalRecordsRequest(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.payMedicalRecordsRequest(principal.userId, id))

  // --- DPDP privacy rights --------------------------------------------------
  @GetMapping("/dpdp-requests")
  @RequiresPermission("portal:read:self")
  fun dpdpRequests(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.portalDpdpRequests(principal.userId))

  @PostMapping("/dpdp-requests")
  @RequiresPermission("portal:update:self")
  fun createDpdpRequest(
    @RequestBody dto: DpdpRequestCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.createDpdpRequestForAccount(principal.userId, dto))
}
