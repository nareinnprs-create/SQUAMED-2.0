package com.squamed.core.billing.api

import com.squamed.core.billing.service.PrintService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.util.UUID

@RestController
@RequestMapping("/api/v1/billing")
class PrintController(
  private val printService: PrintService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/invoices/{id}/print")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun printInvoice(
    @PathVariable id: UUID,
    @RequestParam(name = "format", required = false) format: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(printService.invoicePrint(tenantResolver.pinOrDefault(principal, null), id, format))

  @GetMapping("/payments/{id}/receipt")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun printReceipt(
    @PathVariable id: UUID,
    @RequestParam(name = "format", required = false) format: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(printService.paymentReceipt(tenantResolver.pinOrDefault(principal, null), id, format))

  @GetMapping("/patients/{patientId}/statement")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun printStatement(
    @PathVariable patientId: UUID,
    @RequestParam(name = "from", required = false) from: Instant?,
    @RequestParam(name = "to", required = false) to: Instant?,
    @RequestParam(name = "format", required = false) format: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(printService.patientStatement(tenantResolver.pinOrDefault(principal, null), patientId, from, to, format))
}
