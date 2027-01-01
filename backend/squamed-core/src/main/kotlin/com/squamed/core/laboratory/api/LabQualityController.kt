package com.squamed.core.laboratory.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.laboratory.service.CalibrationInput
import com.squamed.core.laboratory.service.CalibrationView
import com.squamed.core.laboratory.service.LabQualityService
import com.squamed.core.laboratory.service.LabService
import com.squamed.core.laboratory.service.LeveyJenningsView
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class CreateCalibrationRequest(
  val instrument: String,
  val testCode: String,
  val calibrationType: String? = null,
  val standardLot: String? = null,
  val expectedValue: BigDecimal? = null,
  val measuredValue: BigDecimal? = null,
  val unit: String? = null,
  val acceptanceLimitPct: Double? = null,
  val result: String? = null,
  val notes: String? = null,
  val performedAt: Instant? = null,
  val nextDueAt: Instant? = null,
)

data class CustodyEventRequest(
  val event: String,
  val note: String? = null,
)

@RestController
@RequestMapping("/api/v1/lab")
class LabQualityController(
  private val labQualityService: LabQualityService,
  private val labService: LabService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping("/calibrations")
  @RequiresPermission("laboratory:manage:calibration")
  fun createCalibration(
    @RequestBody dto: CreateCalibrationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CalibrationView> =
    ApiResponse.ok(
      labQualityService.createCalibration(
        tenantResolver.pinOrDefault(principal, null),
        CalibrationInput(
          instrument = dto.instrument,
          testCode = dto.testCode,
          calibrationType = dto.calibrationType,
          standardLot = dto.standardLot,
          expectedValue = dto.expectedValue,
          measuredValue = dto.measuredValue,
          unit = dto.unit,
          acceptanceLimitPct = dto.acceptanceLimitPct,
          result = dto.result,
          notes = dto.notes,
          performedAt = dto.performedAt,
          nextDueAt = dto.nextDueAt,
        ),
        principal.userId,
      ),
    )

  @GetMapping("/calibrations")
  @RequiresPermission("laboratory:read:lab")
  fun calibrations(
    @RequestParam(name = "instrument", required = false) instrument: String?,
    @RequestParam(name = "testCode", required = false) testCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CalibrationView>> =
    ApiResponse.ok(
      labQualityService.calibrations(tenantResolver.pin(principal, null), instrument, testCode),
    )

  @GetMapping("/qc-runs/levey-jennings")
  @RequiresPermission("laboratory:read:lab")
  fun leveyJennings(
    @RequestParam(name = "testCode") testCode: String,
    @RequestParam(name = "level", required = false) level: String?,
    @RequestParam(name = "instrument", required = false) instrument: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LeveyJenningsView> =
    ApiResponse.ok(
      labQualityService.leveyJennings(tenantResolver.pin(principal, null), testCode, level, instrument),
    )

  @GetMapping("/orders/{id}/custody")
  @RequiresPermission("laboratory:read:lab")
  fun custodyTrail(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecimenCustodyView>> {
    val hospitalId = tenantResolver.pin(principal, null)
    labService.requireOrderAccess(id, hospitalId, principal.userId)
    return ApiResponse.ok(
      labService.custodyTrail(id, hospitalId),
    )
  }

  @PostMapping("/orders/{id}/custody")
  @RequiresPermission("laboratory:write:lab")
  fun addCustodyEvent(
    @PathVariable id: UUID,
    @RequestBody dto: CustodyEventRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabOrderDetailView> {
    val hospitalId = tenantResolver.pin(principal, null)
    labService.requireOrderAccess(id, hospitalId, principal.userId)
    return ApiResponse.ok(
      labService.addCustodyEvent(
        id,
        hospitalId,
        dto.event,
        dto.note,
        principal.userId,
      ),
    )
  }
}
