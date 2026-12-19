package com.squamed.core.patient.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.patient.service.FrontOfficeService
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
import java.util.UUID

/** M22: front-office depth - visitor passes and document capture/OCR workflow. */
@RestController
@RequestMapping("/api/v1/frontoffice")
class FrontOfficeController(
  private val service: FrontOfficeService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID = tenantResolver.pinOrDefault(principal, null)

  @PostMapping("/visitor-passes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("frontoffice:write:frontoffice")
  fun issueVisitorPass(
    @RequestBody dto: VisitorPassIssueDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VisitorPassView> = ApiResponse.ok(service.issueVisitorPass(hospitalId(principal), dto, principal.userId))

  @GetMapping("/visitor-passes")
  @RequiresPermission("frontoffice:read:frontoffice")
  fun visitorPasses(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "visitId", required = false) visitId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VisitorPassView>> = ApiResponse.ok(service.visitorPasses(hospitalId(principal), status, patientId, visitId))

  @GetMapping("/visitor-passes/{id}")
  @RequiresPermission("frontoffice:read:frontoffice")
  fun visitorPass(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VisitorPassView> = ApiResponse.ok(service.visitorPass(hospitalId(principal), id))

  @PatchMapping("/visitor-passes/{id}/return")
  @RequiresPermission("frontoffice:write:frontoffice")
  fun returnVisitorPass(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VisitorPassView> = ApiResponse.ok(service.returnVisitorPass(hospitalId(principal), id, principal.userId))

  @PatchMapping("/visitor-passes/{id}/revoke")
  @RequiresPermission("frontoffice:write:frontoffice")
  fun revokeVisitorPass(
    @PathVariable id: UUID,
    @RequestBody dto: VisitorPassRevokeDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VisitorPassView> = ApiResponse.ok(service.revokeVisitorPass(hospitalId(principal), id, dto, principal.userId))

  @GetMapping("/documents")
  @RequiresPermission("frontoffice:read:frontoffice")
  fun documents(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "ocrStatus", required = false) ocrStatus: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DocumentCaptureQueueView> = ApiResponse.ok(service.documents(hospitalId(principal), patientId, ocrStatus))

  @PatchMapping("/documents/{id}/capture")
  @RequiresPermission("frontoffice:write:frontoffice")
  fun captureDocument(
    @PathVariable id: UUID,
    @RequestBody dto: DocumentCaptureDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientDocumentDto> = ApiResponse.ok(service.captureDocument(hospitalId(principal), id, dto, principal.userId))

  @PostMapping("/documents/{id}/ocr/request")
  @RequiresPermission("frontoffice:write:frontoffice")
  fun requestOcr(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientDocumentDto> = ApiResponse.ok(service.requestOcr(hospitalId(principal), id, principal.userId))

  @PatchMapping("/documents/{id}/ocr")
  @RequiresPermission("frontoffice:write:frontoffice")
  fun updateOcr(
    @PathVariable id: UUID,
    @RequestBody dto: DocumentOcrUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientDocumentDto> = ApiResponse.ok(service.updateOcr(hospitalId(principal), id, dto, principal.userId))

  @PostMapping("/documents/{id}/verify")
  @RequiresPermission("frontoffice:write:frontoffice")
  fun verifyDocument(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientDocumentDto> = ApiResponse.ok(service.verifyDocument(hospitalId(principal), id, principal.userId))
}
