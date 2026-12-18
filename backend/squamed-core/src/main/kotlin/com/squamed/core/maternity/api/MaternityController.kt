package com.squamed.core.maternity.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.maternity.service.MaternityService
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
@RequestMapping("/api/v1/maternity")
class MaternityController(
  private val maternityService: MaternityService,
  private val tenantResolver: TenantResolver,
) {
  // --- ANC -------------------------------------------------------------------

  @PostMapping("/anc-registrations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  @Transactional
  fun createAncRegistration(
    @RequestBody dto: AncRegistrationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AncRegistrationView> =
    ApiResponse.ok(maternityService.createAncRegistration(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/anc-registrations")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun listAncRegistrations(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AncRegistrationView>> = ApiResponse.ok(maternityService.listAncRegistrations(patientId, status, principal.hospitalId))

  @GetMapping("/anc-registrations/{id}")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun getAncRegistration(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AncRegistrationView> = ApiResponse.ok(maternityService.getAncRegistration(id, principal.hospitalId))

  @PostMapping("/anc-registrations/{id}/visits")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  @Transactional
  fun createAncVisit(
    @PathVariable id: UUID,
    @RequestBody dto: AncVisitCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AncVisitView> = ApiResponse.ok(maternityService.createAncVisit(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/anc-registrations/{id}/visits")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun listAncVisits(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AncVisitView>> = ApiResponse.ok(maternityService.listAncVisits(id, principal.hospitalId))

  // --- Labour / partogram ----------------------------------------------------

  @PostMapping("/labour-admissions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  @Transactional
  fun createLabourAdmission(
    @RequestBody dto: LabourAdmissionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabourAdmissionView> =
    ApiResponse.ok(maternityService.createLabourAdmission(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/labour-admissions")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun listLabourAdmissions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LabourAdmissionView>> = ApiResponse.ok(maternityService.listLabourAdmissions(patientId, status, principal.hospitalId))

  @PatchMapping("/labour-admissions/{id}/status")
  @RequiresPermission("maternity:write:maternity")
  @Transactional
  fun updateLabourStatus(
    @PathVariable id: UUID,
    @RequestBody dto: LabourStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabourAdmissionView> = ApiResponse.ok(maternityService.updateLabourStatus(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/labour-admissions/{id}/partogram")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  @Transactional
  fun createPartogramEntry(
    @PathVariable id: UUID,
    @RequestBody dto: PartogramCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PartogramView> = ApiResponse.ok(maternityService.createPartogramEntry(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/labour-admissions/{id}/partogram")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun listPartogram(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PartogramView>> = ApiResponse.ok(maternityService.listPartogram(id, principal.hospitalId))

  @PostMapping("/labour-admissions/{id}/delivery")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  @Transactional
  fun createDelivery(
    @PathVariable id: UUID,
    @RequestBody dto: DeliveryCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeliveryView> = ApiResponse.ok(maternityService.createDelivery(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/labour-admissions/{id}/delivery")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun getDeliveryForLabour(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeliveryView> = ApiResponse.ok(maternityService.getDeliveryForLabour(id, principal.hospitalId))

  // --- Deliveries / newborn --------------------------------------------------

  @GetMapping("/deliveries")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun listDeliveries(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeliveryView>> = ApiResponse.ok(maternityService.listDeliveries(patientId, principal.hospitalId))

  @PostMapping("/deliveries/{id}/newborn")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  @Transactional
  fun createNewborn(
    @PathVariable id: UUID,
    @RequestBody dto: NewbornCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NewbornView> = ApiResponse.ok(maternityService.createNewborn(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/deliveries/{id}/newborn")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun listNewborns(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NewbornView>> = ApiResponse.ok(maternityService.listNewborns(id, principal.hospitalId))

  @GetMapping("/newborns")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun listAllNewborns(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NewbornView>> = ApiResponse.ok(maternityService.listAllNewborns(principal.hospitalId))

  // --- Postnatal / discharge -------------------------------------------------

  @PostMapping("/postnatal-care")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  @Transactional
  fun createPostnatalCare(
    @RequestBody dto: PostnatalCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PostnatalView> =
    ApiResponse.ok(maternityService.createPostnatalCare(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/postnatal-care")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun listPostnatalCare(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PostnatalView>> = ApiResponse.ok(maternityService.listPostnatalCare(patientId, principal.hospitalId))

  @PostMapping("/discharges")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  @Transactional
  fun createDischarge(
    @RequestBody dto: DischargeCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeView> =
    ApiResponse.ok(maternityService.createDischarge(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/discharges")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun listDischarges(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DischargeView>> = ApiResponse.ok(maternityService.listDischarges(patientId, principal.hospitalId))

  // --- NICU ------------------------------------------------------------------

  @PostMapping("/nicu-admissions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  @Transactional
  fun createNicuAdmission(
    @RequestBody dto: NicuAdmissionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NicuAdmissionView> =
    ApiResponse.ok(maternityService.createNicuAdmission(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/nicu-admissions")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun listNicuAdmissions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NicuAdmissionView>> = ApiResponse.ok(maternityService.listNicuAdmissions(status, principal.hospitalId))

  @PatchMapping("/nicu-admissions/{id}/status")
  @RequiresPermission("maternity:write:maternity")
  @Transactional
  fun updateNicuStatus(
    @PathVariable id: UUID,
    @RequestBody dto: NicuStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NicuAdmissionView> = ApiResponse.ok(maternityService.updateNicuStatus(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/nicu-admissions/{id}/vitals")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  @Transactional
  fun recordNicuVitals(
    @PathVariable id: UUID,
    @RequestBody dto: NicuVitalsCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NicuVitalsView> = ApiResponse.ok(maternityService.recordNicuVitals(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/nicu-admissions/{id}/vitals")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun listNicuVitals(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NicuVitalsView>> = ApiResponse.ok(maternityService.listNicuVitals(id, principal.hospitalId))

  @PostMapping("/nicu-admissions/{id}/feeds")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  @Transactional
  fun recordNicuFeed(
    @PathVariable id: UUID,
    @RequestBody dto: NicuFeedCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NicuFeedView> = ApiResponse.ok(maternityService.recordNicuFeed(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/nicu-admissions/{id}/feeds")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun listNicuFeeds(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NicuFeedView>> = ApiResponse.ok(maternityService.listNicuFeeds(id, principal.hospitalId))

  @PostMapping("/nicu-admissions/{id}/ventilation")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("maternity:write:maternity")
  @Transactional
  fun recordNicuVentilation(
    @PathVariable id: UUID,
    @RequestBody dto: NicuVentilationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NicuVentilationView> = ApiResponse.ok(maternityService.recordNicuVentilation(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/nicu-admissions/{id}/ventilation")
  @RequiresPermission("maternity:read:maternity")
  @Transactional(readOnly = true)
  fun listNicuVentilation(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NicuVentilationView>> = ApiResponse.ok(maternityService.listNicuVentilation(id, principal.hospitalId))
}
