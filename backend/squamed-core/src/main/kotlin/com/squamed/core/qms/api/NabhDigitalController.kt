package com.squamed.core.qms.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.qms.service.NabhDigitalService
import com.squamed.core.qms.service.NabhEvidenceCreateDto
import com.squamed.core.qms.service.NabhGapCapaDto
import com.squamed.core.qms.service.NabhGapCloseDto
import com.squamed.core.qms.service.NabhInspectionCloseDto
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/qms/nabh")
class NabhDigitalController(
  private val service: NabhDigitalService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID =
    tenantResolver.pinOrDefault(principal, null) ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")

  @GetMapping("/indicators/live")
  @RequiresPermission("qms:read:qms")
  fun liveIndicators(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.liveIndicators(hospitalId(principal)))

  @PostMapping("/indicators/live/compute")
  @RequiresPermission("qms:write:qms")
  fun computeLiveIndicators(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.computeAndStore(hospitalId(principal), principal.userId))

  @GetMapping("/indicators/values")
  @RequiresPermission("qms:read:qms")
  fun indicatorValues(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.latestIndicatorValues(hospitalId(principal)))

  @GetMapping("/evidence")
  @RequiresPermission("qms:read:qms")
  fun evidence(
    @RequestParam(name = "indicatorCode", required = false) indicatorCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.evidenceList(hospitalId(principal), indicatorCode))

  @PostMapping("/evidence")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qms:write:qms")
  fun addEvidence(
    @RequestBody dto: NabhEvidenceCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.addEvidence(hospitalId(principal), dto, principal.userId))

  @GetMapping("/digital-evidence")
  @RequiresPermission("qms:read:qms")
  fun digitalEvidence(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.digitalEvidence(hospitalId(principal)))

  @GetMapping("/digital-evidence/html", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("qms:read:qms")
  fun digitalEvidenceHtml(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> =
    ResponseEntity
      .ok()
      .contentType(MediaType.parseMediaType("text/html;charset=UTF-8"))
      .body(service.digitalEvidenceHtml(hospitalId(principal)))

  @PostMapping("/mock-audits/{id}/items/{itemId}/gap-capa")
  @RequiresPermission("qms:write:qms")
  fun createGapCapa(
    @PathVariable id: UUID,
    @PathVariable itemId: UUID,
    @RequestBody(required = false) dto: NabhGapCapaDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.createCapaForGap(id, itemId, hospitalId(principal), dto ?: NabhGapCapaDto(), principal.userId))

  @PostMapping("/mock-audits/{id}/items/{itemId}/close")
  @RequiresPermission("qms:write:qms")
  fun closeGap(
    @PathVariable id: UUID,
    @PathVariable itemId: UUID,
    @RequestBody(required = false) dto: NabhGapCloseDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.closeGap(id, itemId, hospitalId(principal), dto ?: NabhGapCloseDto(), principal.userId))

  @PostMapping("/mock-audits/{id}/close")
  @RequiresPermission("qms:write:qms")
  fun closeInspection(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: NabhInspectionCloseDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.closeMockInspection(id, hospitalId(principal), dto ?: NabhInspectionCloseDto(), principal.userId))
}
