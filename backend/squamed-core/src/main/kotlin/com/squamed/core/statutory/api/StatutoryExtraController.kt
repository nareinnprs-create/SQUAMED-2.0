package com.squamed.core.statutory.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.statutory.service.ClinicalEstablishmentCreateDto
import com.squamed.core.statutory.service.FireSafetyCreateDto
import com.squamed.core.statutory.service.NdpsCreateDto
import com.squamed.core.statutory.service.OrganDonationCreateDto
import com.squamed.core.statutory.service.PcpndtCreateDto
import com.squamed.core.statutory.service.RadiationCreateDto
import com.squamed.core.statutory.service.StatutoryExtraService
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/statutory")
class StatutoryExtraController(
  private val service: StatutoryExtraService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID =
    tenantResolver.pinOrDefault(principal, null) ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")

  @PostMapping("/pcpndt")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qms:write:qms")
  fun filePcpndt(
    @RequestBody dto: PcpndtCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.filePcpndt(hospitalId(principal), dto, principal.userId))

  @GetMapping("/pcpndt")
  @RequiresPermission("qms:read:qms")
  fun pcpndt(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.pcpndt(hospitalId(principal)))

  @PostMapping("/radiation")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qms:write:qms")
  fun fileRadiation(
    @RequestBody dto: RadiationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.fileRadiation(hospitalId(principal), dto, principal.userId))

  @GetMapping("/radiation")
  @RequiresPermission("qms:read:qms")
  fun radiation(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.radiation(hospitalId(principal)))

  @PostMapping("/clinical-establishment")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qms:write:qms")
  fun fileClinicalEstablishment(
    @RequestBody dto: ClinicalEstablishmentCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.fileClinicalEstablishment(hospitalId(principal), dto, principal.userId))

  @GetMapping("/clinical-establishment")
  @RequiresPermission("qms:read:qms")
  fun clinicalEstablishment(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.clinicalEstablishment(hospitalId(principal)))

  @PostMapping("/ndps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qms:write:qms")
  fun fileNdps(
    @RequestBody dto: NdpsCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.fileNdps(hospitalId(principal), dto, principal.userId))

  @GetMapping("/ndps")
  @RequiresPermission("qms:read:qms")
  fun ndps(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.ndps(hospitalId(principal)))

  @PostMapping("/fire-safety")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qms:write:qms")
  fun fileFireSafety(
    @RequestBody dto: FireSafetyCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.fileFireSafety(hospitalId(principal), dto, principal.userId))

  @GetMapping("/fire-safety")
  @RequiresPermission("qms:read:qms")
  fun fireSafety(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.fireSafety(hospitalId(principal)))

  @PostMapping("/organ-donation")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qms:write:qms")
  fun fileOrganDonation(
    @RequestBody dto: OrganDonationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.fileOrganDonation(hospitalId(principal), dto, principal.userId))

  @GetMapping("/organ-donation")
  @RequiresPermission("qms:read:qms")
  fun organDonation(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.organDonation(hospitalId(principal)))

  @GetMapping("/pcpndt/export")
  @RequiresPermission("qms:read:qms")
  fun exportPcpndt(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> =
    csv(
      "pcpndt.csv",
      listOf(
        "formType",
        "registrationNumber",
        "clinicRegistration",
        "patientName",
        "patientAge",
        "procedureName",
        "indication",
        "referringDoctor",
        "referredDoctorRegistration",
        "gestationalWeeks",
        "performedAt",
        "declaredBy",
        "auditStatus",
      ),
      service.pcpndt(hospitalId(principal)).map {
        listOf(
          it.formType,
          it.registrationNumber,
          it.clinicRegistration,
          it.patientName,
          it.patientAge?.toString(),
          it.procedureName,
          it.indication,
          it.referringDoctor,
          it.referredDoctorRegistration,
          it.gestationalWeeks?.toString(),
          it.performedAt.toString(),
          it.declaredBy,
          it.auditStatus,
        )
      },
    )

  @GetMapping("/radiation/export")
  @RequiresPermission("qms:read:qms")
  fun exportRadiation(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> =
    csv(
      "radiation.csv",
      listOf(
        "equipmentName",
        "licenseNo",
        "equipmentSerial",
        "modality",
        "roomNo",
        "operatorName",
        "exposureDate",
        "doseValue",
        "doseUnit",
        "qaStatus",
        "nextQaDue",
      ),
      service.radiation(hospitalId(principal)).map {
        listOf(
          it.equipmentName,
          it.licenseNo,
          it.equipmentSerial,
          it.modality,
          it.roomNo,
          it.operatorName,
          it.exposureDate.toString(),
          it.doseValue?.toPlainString(),
          it.doseUnit,
          it.qaStatus,
          it.nextQaDue?.toString(),
        )
      },
    )

  @GetMapping("/clinical-establishment/export")
  @RequiresPermission("qms:read:qms")
  fun exportClinicalEstablishment(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> =
    csv(
      "clinical-establishment.csv",
      listOf("registerType", "title", "referenceNo", "status"),
      service.clinicalEstablishment(hospitalId(principal)).map {
        listOf(it.registerType, it.title, it.referenceNo, it.status)
      },
    )

  @GetMapping("/ndps/export")
  @RequiresPermission("qms:read:qms")
  fun exportNdps(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> =
    csv(
      "ndps.csv",
      listOf(
        "drugName",
        "batchNumber",
        "transactionType",
        "quantityIn",
        "quantityOut",
        "balance",
        "prescriptionNo",
        "patientName",
        "prescriber",
        "witnessName",
        "witnessDesignation",
        "recordedAt",
      ),
      service.ndps(hospitalId(principal)).map {
        listOf(
          it.drugName,
          it.batchNumber,
          it.transactionType,
          it.quantityIn.toPlainString(),
          it.quantityOut.toPlainString(),
          it.balance.toPlainString(),
          it.prescriptionNo,
          it.patientName,
          it.prescriber,
          it.witnessName,
          it.witnessDesignation,
          it.recordedAt.toString(),
        )
      },
    )

  @GetMapping("/fire-safety/export")
  @RequiresPermission("qms:read:qms")
  fun exportFireSafety(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> =
    csv(
      "fire-safety.csv",
      listOf("checkType", "performedOn", "status", "nextDueOn", "performedBy", "agency", "nocNumber", "nocValidUntil"),
      service.fireSafety(hospitalId(principal)).map {
        listOf(
          it.checkType,
          it.performedOn.toString(),
          it.status,
          it.nextDueOn?.toString(),
          it.performedBy,
          it.agency,
          it.nocNumber,
          it.nocValidUntil?.toString(),
        )
      },
    )

  @GetMapping("/organ-donation/export")
  @RequiresPermission("qms:read:qms")
  fun exportOrganDonation(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> =
    csv(
      "organ-donation.csv",
      listOf("organ", "workflowStatus", "donorName", "recipientRef", "consentRef", "authorizationNo", "transplantLicenceId", "coordinatorId", "occurredAt"),
      service.organDonation(hospitalId(principal)).map {
        listOf(
          it.organ,
          it.workflowStatus,
          it.donorName,
          it.recipientRef,
          it.consentRef,
          it.authorizationNo,
          it.transplantLicenceId?.toString(),
          it.coordinatorId?.toString(),
          it.occurredAt.toString(),
        )
      },
    )

  private fun csv(
    filename: String,
    headers: List<String>,
    rows: List<List<String?>>,
  ): ResponseEntity<String> {
    fun cell(value: String?): String {
      val text = value ?: ""
      return if (text.contains(',') || text.contains('"') || text.contains('\n')) "\"" + text.replace("\"", "\"\"") + "\"" else text
    }
    val body =
      buildString {
        appendLine(headers.joinToString(",") { cell(it) })
        rows.forEach { appendLine(it.joinToString(",") { v -> cell(v) }) }
      }
    return ResponseEntity
      .ok()
      .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
      .header("Content-Disposition", "attachment; filename=\"$filename\"")
      .body(body)
  }
}
