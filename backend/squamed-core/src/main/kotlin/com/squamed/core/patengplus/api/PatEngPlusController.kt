package com.squamed.core.patengplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.patengplus.service.PatEngPlusService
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
import java.util.UUID

@RestController
@RequestMapping("/api/v1/patient-engagement-plus")
class PatEngPlusController(
  private val service: PatEngPlusService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/abha-sessions")
  @RequiresPermission("patengplus:read:case")
  @Transactional(readOnly = true)
  fun abhaSessions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatEngPlusAbhaSessionDto>> = ApiResponse.ok(service.abhaSessions(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/abha-sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun createAbhaSession(
    @RequestBody req: PatEngPlusAbhaSessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusAbhaSessionDto> = ApiResponse.ok(service.createAbhaSession(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/abha-sessions/{id}/status")
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun updateAbhaStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatEngPlusAbhaStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusAbhaSessionDto> = ApiResponse.ok(service.updateAbhaStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/whatsapp")
  @RequiresPermission("patengplus:read:case")
  @Transactional(readOnly = true)
  fun whatsapp(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatEngPlusWhatsappDto>> = ApiResponse.ok(service.whatsappMessages(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/whatsapp")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun createWhatsapp(
    @RequestBody req: PatEngPlusWhatsappRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusWhatsappDto> = ApiResponse.ok(service.createWhatsapp(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/whatsapp/{id}/status")
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun updateWhatsappStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatEngPlusWhatsappStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusWhatsappDto> = ApiResponse.ok(service.updateWhatsappStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/ivr")
  @RequiresPermission("patengplus:read:case")
  @Transactional(readOnly = true)
  fun ivr(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatEngPlusIvrDto>> = ApiResponse.ok(service.ivrCalls(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/ivr")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun createIvr(
    @RequestBody req: PatEngPlusIvrRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusIvrDto> = ApiResponse.ok(service.createIvr(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ivr/{id}/status")
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun updateIvrStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatEngPlusIvrStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusIvrDto> = ApiResponse.ok(service.updateIvrStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/upi-links")
  @RequiresPermission("patengplus:read:case")
  @Transactional(readOnly = true)
  fun upiLinks(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatEngPlusUpiLinkDto>> = ApiResponse.ok(service.upiLinks(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/upi-links")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun createUpiLink(
    @RequestBody req: PatEngPlusUpiLinkRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusUpiLinkDto> = ApiResponse.ok(service.createUpiLink(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/upi-links/{id}/status")
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun updateUpiStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatEngPlusUpiStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusUpiLinkDto> = ApiResponse.ok(service.updateUpiStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/gate-scans")
  @RequiresPermission("patengplus:read:case")
  @Transactional(readOnly = true)
  fun gateScans(
    @RequestParam(name = "result", required = false) result: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatEngPlusGateScanDto>> = ApiResponse.ok(service.gateScans(tenantResolver.pinOrDefault(principal, null), result))

  @PostMapping("/gate-scans")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patengplus:manage:gate")
  @Transactional
  fun createGateScan(
    @RequestBody req: PatEngPlusGateScanRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusGateScanDto> = ApiResponse.ok(service.createGateScan(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/gate-scans/{id}/status")
  @RequiresPermission("patengplus:manage:gate")
  @Transactional
  fun updateGateStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatEngPlusGateStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusGateScanDto> = ApiResponse.ok(service.updateGateStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/education-content")
  @RequiresPermission("patengplus:read:case")
  @Transactional(readOnly = true)
  fun educationContent(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatEngPlusEducationContentDto>> = ApiResponse.ok(service.educationContent(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/education-content")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun createEducationContent(
    @RequestBody req: PatEngPlusEducationContentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusEducationContentDto> = ApiResponse.ok(service.createEducationContent(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/education-content/{id}/status")
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun updateEducationContentStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatEngPlusEducationContentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusEducationContentDto> = ApiResponse.ok(service.updateEducationContentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/education-delivery")
  @RequiresPermission("patengplus:read:case")
  @Transactional(readOnly = true)
  fun educationDelivery(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatEngPlusEducationDeliveryDto>> =
    ApiResponse.ok(service.educationDeliveries(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/education-delivery")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun createEducationDelivery(
    @RequestBody req: PatEngPlusEducationDeliveryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusEducationDeliveryDto> = ApiResponse.ok(service.createEducationDelivery(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/education-delivery/{id}/status")
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun updateEducationDeliveryStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatEngPlusEducationDeliveryStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusEducationDeliveryDto> = ApiResponse.ok(service.updateEducationDeliveryStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/queue-wait")
  @RequiresPermission("patengplus:read:case")
  @Transactional(readOnly = true)
  fun queueWait(
    @RequestParam(name = "department", required = false) department: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatEngPlusQueueWaitDto>> = ApiResponse.ok(service.queueWait(tenantResolver.pinOrDefault(principal, null), department, status))

  @PostMapping("/queue-wait")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun createQueueWait(
    @RequestBody req: PatEngPlusQueueWaitRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusQueueWaitDto> = ApiResponse.ok(service.createQueueWait(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/queue-wait/{id}/status")
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun updateQueueWaitStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatEngPlusQueueWaitStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusQueueWaitDto> = ApiResponse.ok(service.updateQueueWaitStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/feedback")
  @RequiresPermission("patengplus:read:case")
  @Transactional(readOnly = true)
  fun feedback(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatEngPlusFeedbackDto>> = ApiResponse.ok(service.feedback(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/feedback")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun createFeedback(
    @RequestBody req: PatEngPlusFeedbackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusFeedbackDto> = ApiResponse.ok(service.createFeedback(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/feedback/{id}/status")
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun updateFeedbackStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatEngPlusFeedbackStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusFeedbackDto> = ApiResponse.ok(service.updateFeedbackStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/home-care")
  @RequiresPermission("patengplus:read:case")
  @Transactional(readOnly = true)
  fun homeCare(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatEngPlusHomeCareDto>> = ApiResponse.ok(service.homeCare(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/home-care")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun createHomeCare(
    @RequestBody req: PatEngPlusHomeCareRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusHomeCareDto> = ApiResponse.ok(service.createHomeCare(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/home-care/{id}/status")
  @RequiresPermission("patengplus:write:case")
  @Transactional
  fun updateHomeCareStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatEngPlusHomeCareStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatEngPlusHomeCareDto> = ApiResponse.ok(service.updateHomeCareStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("patengplus:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
