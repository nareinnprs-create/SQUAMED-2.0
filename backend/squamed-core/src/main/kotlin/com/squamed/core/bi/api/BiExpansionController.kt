package com.squamed.core.bi.api

import com.squamed.core.bi.service.BiExpansionService
import com.squamed.core.bi.service.ExportScheduleInput
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

data class RunNowRequest(
  val exportType: String,
  val period: String? = null,
)

data class GenerateBoardPackRequest(
  val period: String,
)

@RestController
@RequestMapping("/api/v1/bi")
@com.squamed.core.entitlement.api.RequiresFeature("bi")
class BiExpansionController(
  private val service: BiExpansionService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/export-schedules")
  @RequiresPermission("bi:read:bi")
  fun schedules(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.schedules(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/export-schedules")
  @RequiresPermission("bi:manage:export")
  fun createSchedule(
    @RequestBody input: ExportScheduleInput,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.createSchedule(tenantResolver.pinOrDefault(principal, null), input, principal.userId))

  @PutMapping("/export-schedules/{id}")
  @RequiresPermission("bi:manage:export")
  fun updateSchedule(
    @PathVariable id: UUID,
    @RequestBody input: ExportScheduleInput,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.updateSchedule(id, tenantResolver.pinOrDefault(principal, null), input, principal.userId))

  @DeleteMapping("/export-schedules/{id}")
  @RequiresPermission("bi:manage:export")
  fun deleteSchedule(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> {
    service.deleteSchedule(id, tenantResolver.pinOrDefault(principal, null))
    return ApiResponse.ok(mapOf("deleted" to true))
  }

  @PostMapping("/export-schedules/{id}/run")
  @RequiresPermission("bi:manage:export")
  fun runSchedule(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.runSchedule(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/exports/run-now")
  @RequiresPermission("bi:manage:export")
  fun runNow(
    @RequestBody req: RunNowRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      service.runNow(
        tenantResolver.pinOrDefault(principal, null),
        req.exportType,
        req.period,
        principal.userId,
      ),
    )

  @GetMapping("/export-runs")
  @RequiresPermission("bi:read:bi")
  fun runs(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.runs(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/export-runs/{id}/download")
  @RequiresPermission("bi:read:bi")
  fun downloadRun(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> {
    val hospitalId = tenantResolver.pinOrDefault(principal, null)
    val run = service.run(id, hospitalId)
    val mediaType = if (run.exportType == "BOARD_PACK") MediaType.TEXT_HTML else MediaType.parseMediaType("text/csv")
    return ResponseEntity
      .ok()
      .contentType(mediaType)
      .body(run.content ?: "")
  }

  @GetMapping("/board-packs")
  @RequiresPermission("bi:read:bi")
  fun boardPacks(
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.boardPacks(tenantResolver.pinOrDefault(principal, null), period))

  @PostMapping("/board-packs")
  @RequiresPermission("bi:manage:export")
  fun generateBoardPack(
    @RequestBody req: GenerateBoardPackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      service.generateBoardPack(
        tenantResolver.pinOrDefault(principal, null),
        req.period,
        principal.userId,
      ),
    )

  @GetMapping("/board-packs/{id}", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("bi:read:bi")
  fun boardPack(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> {
    val pack = service.boardPack(id, tenantResolver.pinOrDefault(principal, null))
    return ResponseEntity
      .ok()
      .contentType(MediaType.parseMediaType("text/html;charset=UTF-8"))
      .body(pack.html)
  }
}
