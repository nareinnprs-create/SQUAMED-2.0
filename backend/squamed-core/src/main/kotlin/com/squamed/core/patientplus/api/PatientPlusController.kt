package com.squamed.core.patientplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.patientplus.service.PatientPlusService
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
@RequestMapping("/api/v1/patient-plus")
class PatientPlusController(
  private val service: PatientPlusService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/attendant-passes")
  @RequiresPermission("patientplus:read:case")
  @Transactional(readOnly = true)
  fun attendantPasses(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientPlusAttendantPassDto>> = ApiResponse.ok(service.attendantPasses(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/attendant-passes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientplus:write:case")
  @Transactional
  fun createAttendantPass(
    @RequestBody req: PatientPlusAttendantPassRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientPlusAttendantPassDto> = ApiResponse.ok(service.createAttendantPass(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/attendant-passes/{id}/status")
  @RequiresPermission("patientplus:write:case")
  @Transactional
  fun updateAttendantPassStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatientPlusAttendantPassStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientPlusAttendantPassDto> = ApiResponse.ok(service.updateAttendantPassStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/international-desk")
  @RequiresPermission("patientplus:read:case")
  @Transactional(readOnly = true)
  fun internationalCases(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "country", required = false) country: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientPlusInternationalDeskCaseDto>> =
    ApiResponse.ok(service.internationalCases(tenantResolver.pinOrDefault(principal, null), status, country))

  @PostMapping("/international-desk")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientplus:manage:desk")
  @Transactional
  fun createInternationalCase(
    @RequestBody req: PatientPlusInternationalDeskRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientPlusInternationalDeskCaseDto> = ApiResponse.ok(service.createInternationalCase(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/international-desk/{id}/status")
  @RequiresPermission("patientplus:manage:desk")
  @Transactional
  fun updateInternationalCaseStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatientPlusInternationalDeskStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientPlusInternationalDeskCaseDto> =
    ApiResponse.ok(service.updateInternationalCaseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/price-transparency")
  @RequiresPermission("patientplus:read:case")
  @Transactional(readOnly = true)
  fun priceItems(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "category", required = false) category: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientPlusPriceTransparencyItemDto>> = ApiResponse.ok(service.priceItems(tenantResolver.pinOrDefault(principal, null), status, category))

  @PostMapping("/price-transparency")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientplus:write:case")
  @Transactional
  fun createPriceItem(
    @RequestBody req: PatientPlusPriceTransparencyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientPlusPriceTransparencyItemDto> = ApiResponse.ok(service.createPriceItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/price-transparency/{id}/status")
  @RequiresPermission("patientplus:write:case")
  @Transactional
  fun updatePriceItemStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatientPlusPriceTransparencyStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientPlusPriceTransparencyItemDto> = ApiResponse.ok(service.updatePriceItemStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/queue-wait")
  @RequiresPermission("patientplus:read:case")
  @Transactional(readOnly = true)
  fun queueWaits(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "department", required = false) department: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientPlusQueueWaitCommunicationDto>> =
    ApiResponse.ok(service.queueWaits(tenantResolver.pinOrDefault(principal, null), status, department))

  @PostMapping("/queue-wait")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientplus:write:case")
  @Transactional
  fun createQueueWait(
    @RequestBody req: PatientPlusQueueWaitRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientPlusQueueWaitCommunicationDto> = ApiResponse.ok(service.createQueueWait(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/queue-wait/{id}/status")
  @RequiresPermission("patientplus:write:case")
  @Transactional
  fun updateQueueWaitStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatientPlusQueueWaitStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientPlusQueueWaitCommunicationDto> = ApiResponse.ok(service.updateQueueWaitStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/education")
  @RequiresPermission("patientplus:read:case")
  @Transactional(readOnly = true)
  fun educationItems(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "languageCode", required = false) languageCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientPlusPatientEducationItemDto>> =
    ApiResponse.ok(service.educationItems(tenantResolver.pinOrDefault(principal, null), patientId, status, languageCode))

  @PostMapping("/education")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientplus:write:case")
  @Transactional
  fun createEducationItem(
    @RequestBody req: PatientPlusEducationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientPlusPatientEducationItemDto> = ApiResponse.ok(service.createEducationItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/education/{id}/status")
  @RequiresPermission("patientplus:write:case")
  @Transactional
  fun updateEducationStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatientPlusEducationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientPlusPatientEducationItemDto> = ApiResponse.ok(service.updateEducationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/home-care")
  @RequiresPermission("patientplus:read:case")
  @Transactional(readOnly = true)
  fun homeCareRequests(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "serviceType", required = false) serviceType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PatientPlusHomeCareRequestDto>> =
    ApiResponse.ok(service.homeCareRequests(tenantResolver.pinOrDefault(principal, null), status, serviceType))

  @PostMapping("/home-care")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientplus:manage:desk")
  @Transactional
  fun createHomeCareRequest(
    @RequestBody req: PatientPlusHomeCareCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientPlusHomeCareRequestDto> = ApiResponse.ok(service.createHomeCareRequest(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/home-care/{id}/status")
  @RequiresPermission("patientplus:manage:desk")
  @Transactional
  fun updateHomeCareStatus(
    @PathVariable id: UUID,
    @RequestBody req: PatientPlusHomeCareStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PatientPlusHomeCareRequestDto> = ApiResponse.ok(service.updateHomeCareStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("patientplus:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
