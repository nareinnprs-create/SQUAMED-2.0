package com.squamed.core.receptionqueue.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.receptionqueue.service.OpdDocumentService
import com.squamed.core.receptionqueue.service.OpdSchedulingService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.util.UUID

/** V267 Indian OPD scheduling extensions: sessions/token caps, visiting consultants, calendar, ED roster. */
@RestController
@RequestMapping("/api/v1/schedules/opd")
class OpdSchedulingController(
  private val schedulingService: OpdSchedulingService,
  private val documentService: OpdDocumentService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/options")
  @RequiresPermission("scheduling:read:opd")
  @Transactional(readOnly = true)
  fun options(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdOptionsView> = ApiResponse.ok(documentService.options(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/sessions")
  @RequiresPermission("scheduling:read:opd")
  @Transactional(readOnly = true)
  fun listSessions(
    @RequestParam(name = "doctorId", required = false) doctorId: UUID?,
    @RequestParam(name = "departmentId", required = false) departmentId: UUID?,
    @RequestParam(name = "weekday", required = false) weekday: Int?,
    @RequestParam(name = "active", required = false) active: Boolean?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OpdSessionView>> =
    ApiResponse.ok(
      schedulingService.listSessions(
        hospitalId = tenantResolver.pinOrDefault(principal, null),
        doctorId = doctorId,
        departmentId = departmentId,
        weekday = weekday,
        active = active,
      ),
    )

  @PostMapping("/sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("scheduling:write:opd")
  @Transactional
  fun createSession(
    @RequestBody dto: OpdSessionSaveDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdSessionView> =
    ApiResponse.ok(
      schedulingService.createSession(dto, tenantResolver.pinOrDefault(principal, dto.hospitalId), principal.userId),
    )

  @PutMapping("/sessions/{id}")
  @RequiresPermission("scheduling:write:opd")
  @Transactional
  fun updateSession(
    @PathVariable id: UUID,
    @RequestBody dto: OpdSessionSaveDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdSessionView> =
    ApiResponse.ok(
      schedulingService.updateSession(id, dto, tenantResolver.pinOrDefault(principal, null), principal.userId),
    )

  @DeleteMapping("/sessions/{id}")
  @RequiresPermission("scheduling:write:opd")
  @Transactional
  fun deactivateSession(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdSessionView> =
    ApiResponse.ok(
      schedulingService.deactivateSession(id, tenantResolver.pinOrDefault(principal, null), principal.userId),
    )

  @GetMapping("/sessions/{id}/availability")
  @RequiresPermission("scheduling:read:opd")
  @Transactional(readOnly = true)
  fun availability(
    @PathVariable id: UUID,
    @RequestParam(name = "date", required = false) date: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdSessionAvailabilityView> =
    ApiResponse.ok(
      schedulingService.availability(
        sessionId = id,
        date = date ?: LocalDate.now(),
        hospitalId = tenantResolver.pinOrDefault(principal, null),
      ),
    )

  @GetMapping("/calendar")
  @RequiresPermission("scheduling:read:opd")
  @Transactional(readOnly = true)
  fun calendar(
    @RequestParam(name = "from", required = false) from: LocalDate?,
    @RequestParam(name = "to", required = false) to: LocalDate?,
    @RequestParam(name = "departmentId", required = false) departmentId: UUID?,
    @RequestParam(name = "doctorId", required = false) doctorId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OpdCalendarEntryView>> {
    val start = from ?: LocalDate.now()
    val end = to ?: start.plusDays(6)
    return ApiResponse.ok(
      schedulingService.calendar(
        hospitalId = tenantResolver.pinOrDefault(principal, null),
        from = start,
        to = end,
        departmentId = departmentId,
        doctorId = doctorId,
      ),
    )
  }

  @GetMapping("/visiting-consultants")
  @RequiresPermission("scheduling:read:opd")
  @Transactional(readOnly = true)
  fun listVisitingConsultants(
    @RequestParam(name = "active", required = false) active: Boolean?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VisitingConsultantView>> =
    ApiResponse.ok(
      schedulingService.listVisitingConsultants(tenantResolver.pinOrDefault(principal, null), active),
    )

  @PostMapping("/visiting-consultants")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("scheduling:write:opd")
  @Transactional
  fun createVisitingConsultant(
    @RequestBody dto: VisitingConsultantSaveDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VisitingConsultantView> =
    ApiResponse.ok(
      schedulingService.createVisitingConsultant(
        dto,
        tenantResolver.pinOrDefault(principal, dto.hospitalId),
        principal.userId,
      ),
    )

  @PutMapping("/visiting-consultants/{id}")
  @RequiresPermission("scheduling:write:opd")
  @Transactional
  fun updateVisitingConsultant(
    @PathVariable id: UUID,
    @RequestBody dto: VisitingConsultantSaveDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VisitingConsultantView> =
    ApiResponse.ok(
      schedulingService.updateVisitingConsultant(id, dto, tenantResolver.pinOrDefault(principal, null), principal.userId),
    )

  @DeleteMapping("/visiting-consultants/{id}")
  @RequiresPermission("scheduling:write:opd")
  @Transactional
  fun deactivateVisitingConsultant(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VisitingConsultantView> =
    ApiResponse.ok(
      schedulingService.deactivateVisitingConsultant(id, tenantResolver.pinOrDefault(principal, null), principal.userId),
    )

  @GetMapping("/emergency-roster")
  @RequiresPermission("scheduling:read:opd")
  @Transactional(readOnly = true)
  fun listEmergencyRoster(
    @RequestParam(name = "from", required = false) from: LocalDate?,
    @RequestParam(name = "to", required = false) to: LocalDate?,
    @RequestParam(name = "departmentId", required = false) departmentId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmergencyDutyRosterView>> =
    ApiResponse.ok(
      schedulingService.listEmergencyRoster(
        hospitalId = tenantResolver.pinOrDefault(principal, null),
        from = from,
        to = to,
        departmentId = departmentId,
      ),
    )

  @PostMapping("/emergency-roster")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("scheduling:manage:roster")
  @Transactional
  fun createEmergencyRoster(
    @RequestBody dto: EmergencyDutyRosterSaveDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyDutyRosterView> =
    ApiResponse.ok(
      schedulingService.createEmergencyRoster(
        dto,
        tenantResolver.pinOrDefault(principal, dto.hospitalId),
        principal.userId,
      ),
    )

  @PutMapping("/emergency-roster/{id}")
  @RequiresPermission("scheduling:manage:roster")
  @Transactional
  fun updateEmergencyRoster(
    @PathVariable id: UUID,
    @RequestBody dto: EmergencyDutyRosterSaveDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyDutyRosterView> =
    ApiResponse.ok(
      schedulingService.updateEmergencyRoster(id, dto, tenantResolver.pinOrDefault(principal, null), principal.userId),
    )

  @DeleteMapping("/emergency-roster/{id}")
  @RequiresPermission("scheduling:manage:roster")
  @Transactional
  fun deactivateEmergencyRoster(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyDutyRosterView> =
    ApiResponse.ok(
      schedulingService.deactivateEmergencyRoster(id, tenantResolver.pinOrDefault(principal, null), principal.userId),
    )
}
