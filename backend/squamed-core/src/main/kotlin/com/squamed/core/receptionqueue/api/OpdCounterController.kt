package com.squamed.core.receptionqueue.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.receptionqueue.service.OpdDocumentService
import com.squamed.core.receptionqueue.service.OpdFeeService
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
import java.util.UUID

/** V266 Indian OPD counter: fee rules/quotes, case paper and printable documents. */
@RestController
@RequestMapping("/api/v1/reception")
class OpdCounterController(
  private val opdFeeService: OpdFeeService,
  private val opdDocumentService: OpdDocumentService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/opd-options")
  @RequiresPermission("reception:read:visit")
  @Transactional(readOnly = true)
  fun options(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdOptionsView> = ApiResponse.ok(opdDocumentService.options(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/fee-rules")
  @RequiresPermission("reception:read:fee")
  @Transactional(readOnly = true)
  fun feeRules(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OpdFeeRuleDto>> = ApiResponse.ok(opdFeeService.list(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/fee-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("reception:manage:fee")
  @Transactional
  fun createFeeRule(
    @RequestBody dto: OpdFeeRuleCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdFeeRuleDto> =
    ApiResponse.ok(
      opdFeeService.create(dto, tenantResolver.pinOrDefault(principal, dto.hospitalId), principal.userId),
    )

  @PutMapping("/fee-rules/{id}")
  @RequiresPermission("reception:manage:fee")
  @Transactional
  fun updateFeeRule(
    @PathVariable id: UUID,
    @RequestBody dto: OpdFeeRuleCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdFeeRuleDto> =
    ApiResponse.ok(
      opdFeeService.update(id, dto, tenantResolver.pinOrDefault(principal, null), principal.userId),
    )

  @DeleteMapping("/fee-rules/{id}")
  @RequiresPermission("reception:manage:fee")
  @Transactional
  fun deactivateFeeRule(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdFeeRuleDto> =
    ApiResponse.ok(
      opdFeeService.deactivate(id, tenantResolver.pinOrDefault(principal, null), principal.userId),
    )

  @GetMapping("/fee-quote")
  @RequiresPermission("reception:read:visit")
  @Transactional(readOnly = true)
  fun feeQuote(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "departmentId", required = false) departmentId: UUID?,
    @RequestParam(name = "doctorId", required = false) doctorId: UUID?,
    @RequestParam(name = "visitType", required = false) visitType: String?,
    @RequestParam(name = "caseType", required = false) caseType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdFeeQuoteDto> =
    ApiResponse.ok(
      opdFeeService.quote(
        patientId = patientId,
        hospitalId = tenantResolver.pinOrDefault(principal, null),
        departmentId = departmentId,
        doctorId = doctorId,
        visitType = visitType,
        requestedCaseType = caseType,
      ),
    )

  @GetMapping("/visits/{id}/case-paper")
  @RequiresPermission("reception:read:visit")
  @Transactional(readOnly = true)
  fun getCasePaper(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdCasePaperDto> = ApiResponse.ok(opdDocumentService.getCasePaper(id, tenantResolver.pinOrDefault(principal, null)))

  @PutMapping("/visits/{id}/case-paper")
  @RequiresPermission("reception:write:visit")
  @Transactional
  fun saveCasePaper(
    @PathVariable id: UUID,
    @RequestBody dto: OpdCasePaperSaveDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdCasePaperDto> =
    ApiResponse.ok(
      opdDocumentService.saveCasePaper(id, dto, tenantResolver.pinOrDefault(principal, null), principal.userId),
    )

  @GetMapping("/visits/{id}/print/{type}")
  @RequiresPermission("reception:read:visit")
  @Transactional(readOnly = true)
  fun printVisitDocument(
    @PathVariable id: UUID,
    @PathVariable type: String,
    @RequestParam(name = "receiptId", required = false) receiptId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintableDocumentView> =
    ApiResponse.ok(
      opdDocumentService.buildPrintable(
        visitId = id,
        documentType = type,
        hospitalId = tenantResolver.pinOrDefault(principal, null),
        receiptId = receiptId,
      ),
    )
}
