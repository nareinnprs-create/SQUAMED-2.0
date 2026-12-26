package com.squamed.core.patient360plus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.patient360plus.service.Patient360PlusService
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
@RequestMapping("/api/v1/patient-360")
class Patient360PlusController(
  private val service: Patient360PlusService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/section-views")
  @RequiresPermission("patient360plus:read:chart")
  @Transactional(readOnly = true)
  fun sectionViews(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "sectionCode", required = false) sectionCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Patient360PlusSectionViewDto>> =
    ApiResponse.ok(service.sectionViews(tenantResolver.pinOrDefault(principal, null), patientId, sectionCode))

  @PostMapping("/section-views")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patient360plus:write:chart")
  @Transactional
  fun recordSectionView(
    @RequestBody req: Patient360PlusSectionViewRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Patient360PlusSectionViewDto> = ApiResponse.ok(service.recordSectionView(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/care-gaps")
  @RequiresPermission("patient360plus:read:chart")
  @Transactional(readOnly = true)
  fun careGaps(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Patient360PlusCareGapDto>> = ApiResponse.ok(service.careGaps(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/care-gaps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patient360plus:manage:gap")
  @Transactional
  fun createCareGap(
    @RequestBody req: Patient360PlusCareGapRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Patient360PlusCareGapDto> = ApiResponse.ok(service.createCareGap(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/care-gaps/{id}/status")
  @RequiresPermission("patient360plus:manage:gap")
  @Transactional
  fun updateCareGapStatus(
    @PathVariable id: UUID,
    @RequestBody req: Patient360PlusCareGapStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Patient360PlusCareGapDto> = ApiResponse.ok(service.updateCareGapStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summaries")
  @RequiresPermission("patient360plus:read:chart")
  @Transactional(readOnly = true)
  fun summaries(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Patient360PlusSummaryCacheDto>> = ApiResponse.ok(service.summaries(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/summaries")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patient360plus:write:chart")
  @Transactional
  fun generateSummary(
    @RequestBody req: Patient360PlusSummaryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Patient360PlusSummaryCacheDto> = ApiResponse.ok(service.generateSummary(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/summaries/{id}/status")
  @RequiresPermission("patient360plus:write:chart")
  @Transactional
  fun updateSummaryStatus(
    @PathVariable id: UUID,
    @RequestBody req: Patient360PlusSummaryStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Patient360PlusSummaryCacheDto> = ApiResponse.ok(service.updateSummaryStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/timeline-events")
  @RequiresPermission("patient360plus:read:chart")
  @Transactional(readOnly = true)
  fun timelineEvents(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Patient360PlusTimelineEventDto>> = ApiResponse.ok(service.timelineEvents(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/timeline-events")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patient360plus:write:chart")
  @Transactional
  fun createTimelineEvent(
    @RequestBody req: Patient360PlusTimelineEventRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Patient360PlusTimelineEventDto> = ApiResponse.ok(service.createTimelineEvent(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/patient/{patientId}/overview")
  @RequiresPermission("patient360plus:read:chart")
  @Transactional(readOnly = true)
  fun patientOverview(
    @PathVariable patientId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Patient360PlusOverviewDto> = ApiResponse.ok(service.patientOverview(tenantResolver.pinOrDefault(principal, null), patientId))

  @GetMapping("/summary")
  @RequiresPermission("patient360plus:read:chart")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
