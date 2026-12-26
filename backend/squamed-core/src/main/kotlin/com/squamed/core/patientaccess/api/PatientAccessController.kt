package com.squamed.core.patientaccess.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.patientaccess.service.PatientAccessService
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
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

@RestController
@RequestMapping("/api/v1/patient-access")
class PatientAccessController(
  private val service: PatientAccessService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/abha")
  @RequiresPermission("patientaccess:read:case")
  @Transactional(readOnly = true)
  fun abhaLinks(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AbhaLinkDto>> = ApiResponse.ok(service.abhaLinks(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/abha")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientaccess:write:case")
  @Transactional
  fun createAbhaLink(
    @RequestBody req: AbhaLinkRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbhaLinkDto> = ApiResponse.ok(service.createAbhaLink(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/abha/{id}/status")
  @RequiresPermission("patientaccess:write:case")
  @Transactional
  fun updateAbhaStatus(
    @PathVariable id: UUID,
    @RequestBody req: AbhaStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbhaLinkDto> = ApiResponse.ok(service.updateAbhaStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/appointments")
  @RequiresPermission("patientaccess:read:case")
  @Transactional(readOnly = true)
  fun appointments(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
    @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AppointmentDto>> = ApiResponse.ok(service.appointments(tenantResolver.pinOrDefault(principal, null), patientId, status, from, to))

  @PostMapping("/appointments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientaccess:write:case")
  @Transactional
  fun createAppointment(
    @RequestBody req: AppointmentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AppointmentDto> = ApiResponse.ok(service.createAppointment(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/appointments/{id}/status")
  @RequiresPermission("patientaccess:write:case")
  @Transactional
  fun updateAppointmentStatus(
    @PathVariable id: UUID,
    @RequestBody req: AppointmentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AppointmentDto> = ApiResponse.ok(service.updateAppointmentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/payments")
  @RequiresPermission("patientaccess:read:case")
  @Transactional(readOnly = true)
  fun payments(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PaymentDto>> = ApiResponse.ok(service.payments(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/payments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientaccess:write:case")
  @Transactional
  fun createPayment(
    @RequestBody req: PaymentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaymentDto> = ApiResponse.ok(service.createPayment(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/payments/{id}/status")
  @RequiresPermission("patientaccess:write:case")
  @Transactional
  fun updatePaymentStatus(
    @PathVariable id: UUID,
    @RequestBody req: PaymentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaymentDto> = ApiResponse.ok(service.updatePaymentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/caregivers")
  @RequiresPermission("patientaccess:read:case")
  @Transactional(readOnly = true)
  fun caregivers(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CaregiverDto>> = ApiResponse.ok(service.caregivers(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/caregivers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientaccess:write:case")
  @Transactional
  fun createCaregiver(
    @RequestBody req: CaregiverRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CaregiverDto> = ApiResponse.ok(service.createCaregiver(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/caregivers/{id}/revoke")
  @RequiresPermission("patientaccess:write:case")
  @Transactional
  fun revokeCaregiver(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CaregiverDto> = ApiResponse.ok(service.revokeCaregiver(id, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/grievances")
  @RequiresPermission("patientaccess:read:case")
  @Transactional(readOnly = true)
  fun grievances(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "category", required = false) category: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<GrievanceDto>> = ApiResponse.ok(service.grievances(tenantResolver.pinOrDefault(principal, null), status, patientId, category))

  @PostMapping("/grievances")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientaccess:manage:grievance")
  @Transactional
  fun createGrievance(
    @RequestBody req: GrievanceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<GrievanceDto> = ApiResponse.ok(service.createGrievance(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/grievances/{id}/status")
  @RequiresPermission("patientaccess:manage:grievance")
  @Transactional
  fun updateGrievanceStatus(
    @PathVariable id: UUID,
    @RequestBody req: GrievanceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<GrievanceDto> = ApiResponse.ok(service.updateGrievanceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/documents")
  @RequiresPermission("patientaccess:read:case")
  @Transactional(readOnly = true)
  fun documents(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DocumentDto>> = ApiResponse.ok(service.documents(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/documents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patientaccess:write:case")
  @Transactional
  fun createDocument(
    @RequestBody req: DocumentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DocumentDto> = ApiResponse.ok(service.createDocument(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/documents/{id}/status")
  @RequiresPermission("patientaccess:write:case")
  @Transactional
  fun updateDocumentStatus(
    @PathVariable id: UUID,
    @RequestBody req: DocumentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DocumentDto> = ApiResponse.ok(service.updateDocumentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/preferences")
  @RequiresPermission("patientaccess:read:case")
  @Transactional(readOnly = true)
  fun preferences(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentPrefDto>> = ApiResponse.ok(service.preferences(tenantResolver.pinOrDefault(principal, null), patientId))

  @PutMapping("/preferences")
  @RequiresPermission("patientaccess:write:case")
  @Transactional
  fun upsertPreference(
    @RequestBody req: ConsentPrefRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentPrefDto> = ApiResponse.ok(service.upsertPreference(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("patientaccess:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
