package com.squamed.core.emergency.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.emergency.service.EmergencyIndiaService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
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
import java.util.UUID

@RestController
@RequestMapping("/api/v1/emergency")
class EmergencyIndiaController(
  private val service: EmergencyIndiaService,
  private val tenantResolver: TenantResolver,
) {
  // ---- MLC statutory workflow ------------------------------------------------

  @PutMapping("/mlc-records/{id}/fir-copy")
  @RequiresPermission("emergency:write:emergency")
  fun uploadFirCopy(
    @PathVariable id: UUID,
    @RequestBody dto: MlcFirCopyDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MlcRecordView> = ApiResponse.ok(service.uploadMlcFirCopy(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/mlc-records/{id}/fir-copy")
  @RequiresPermission("emergency:read:emergency")
  fun downloadFirCopy(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<ByteArray> {
    val file = service.downloadMlcFirCopy(id, principal.hospitalId)
    val safeName =
      file.fileName
        .replace("\"", "")
        .replace("\r", "")
        .replace("\n", "")
    return ResponseEntity
      .ok()
      .contentType(MediaType.parseMediaType(file.contentType))
      .header("Content-Disposition", "attachment; filename=\"$safeName\"")
      .body(file.bytes)
  }

  @PatchMapping("/mlc-records/{id}/age-estimation")
  @RequiresPermission("emergency:write:emergency")
  fun estimateAge(
    @PathVariable id: UUID,
    @RequestBody dto: MlcAgeEstimationDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MlcRecordView> = ApiResponse.ok(service.estimateMlcAge(id, dto, principal.userId, principal.hospitalId))

  @PatchMapping("/mlc-records/{id}/injury-report")
  @RequiresPermission("emergency:write:emergency")
  fun recordInjuryReport(
    @PathVariable id: UUID,
    @RequestBody dto: MlcInjuryReportDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MlcRecordView> = ApiResponse.ok(service.recordMlcInjuryReport(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/mlc-records/{id}/intimation", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("emergency:read:emergency")
  fun mlcIntimation(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(service.printMlcIntimation(id, principal.hospitalId))

  @GetMapping("/mlc-records/{id}/injury-report/print", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("emergency:read:emergency")
  fun mlcInjuryReportPrint(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(service.printMlcInjuryReport(id, principal.hospitalId))

  @GetMapping("/mlc-register/print", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("emergency:read:emergency")
  fun mlcRegisterPrint(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(service.printMlcRegister(principal.hospitalId))

  // ---- Brought dead / DOA -----------------------------------------------------

  @PostMapping("/brought-dead")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergency:write:emergency")
  fun createBroughtDead(
    @RequestBody dto: BroughtDeadCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BroughtDeadView> = ApiResponse.ok(service.createBroughtDead(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @GetMapping("/brought-dead")
  @RequiresPermission("emergency:read:emergency")
  fun listBroughtDead(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BroughtDeadView>> = ApiResponse.ok(service.listBroughtDead(principal.hospitalId))

  @PatchMapping("/brought-dead/{id}/mrd")
  @RequiresPermission("emergency:write:emergency")
  fun updateBroughtDeadMrd(
    @PathVariable id: UUID,
    @RequestBody dto: BroughtDeadMrdUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BroughtDeadView> = ApiResponse.ok(service.updateBroughtDeadMrd(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/brought-dead/{id}/intimation", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("emergency:read:emergency")
  fun broughtDeadIntimation(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(service.printBroughtDeadIntimation(id, principal.hospitalId))

  @GetMapping("/brought-dead/{id}/death-certificate", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("emergency:read:emergency")
  fun broughtDeadDeathCertificate(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(service.printBroughtDeadDeathCertificate(id, principal.hospitalId))

  @GetMapping("/brought-dead/register/print", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("emergency:read:emergency")
  fun broughtDeadRegisterPrint(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> = html(service.printBroughtDeadRegister(principal.hospitalId))

  // ---- Protocols + stock alerts + equipment checks ----------------------------

  @GetMapping("/protocols")
  @RequiresPermission("emergency:read:emergency")
  fun listProtocols(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProtocolView>> = ApiResponse.ok(service.listProtocols(principal.hospitalId))

  @PostMapping("/protocols/{id}/apply")
  @RequiresPermission("emergency:write:emergency")
  fun applyProtocol(
    @PathVariable id: UUID,
    @RequestBody dto: ProtocolApplyDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProtocolApplicationView> = ApiResponse.ok(service.applyProtocol(id, dto, principal, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/protocol-applications")
  @RequiresPermission("emergency:read:emergency")
  fun listProtocolApplications(
    @RequestParam(name = "registrationId", required = false) registrationId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProtocolApplicationView>> = ApiResponse.ok(service.listProtocolApplications(registrationId, principal.hospitalId))

  @GetMapping("/protocols/stock-alerts")
  @RequiresPermission("emergency:read:emergency")
  fun stockAlerts(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StockAlertView>> = ApiResponse.ok(service.listStockAlerts(principal.hospitalId))

  @PostMapping("/protocols/stock-alerts/acknowledge")
  @RequiresPermission("emergency:write:emergency")
  fun acknowledgeStockAlert(
    @RequestBody dto: StockAlertAckDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StockAlertView> = ApiResponse.ok(service.acknowledgeStockAlert(dto, principal.userId, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/equipment-checks")
  @RequiresPermission("emergency:read:emergency")
  fun listEquipmentChecks(
    @RequestParam(name = "equipmentType", required = false) equipmentType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EquipmentCheckView>> = ApiResponse.ok(service.listEquipmentChecks(equipmentType, principal.hospitalId))

  @PostMapping("/equipment-checks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergency:write:emergency")
  fun createEquipmentCheck(
    @RequestBody dto: EquipmentCheckCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EquipmentCheckView> =
    ApiResponse.ok(service.createEquipmentCheck(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  // ---- EMS / ambulance dispatch ------------------------------------------------

  @GetMapping("/ambulances")
  @RequiresPermission("emergency:read:emergency")
  fun listAmbulances(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AmbulanceView>> = ApiResponse.ok(service.listAmbulances(principal.hospitalId))

  @PostMapping("/ambulances")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergency:write:emergency")
  fun createAmbulance(
    @RequestBody dto: AmbulanceCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AmbulanceView> = ApiResponse.ok(service.createAmbulance(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @PutMapping("/ambulances/{id}")
  @RequiresPermission("emergency:write:emergency")
  fun updateAmbulance(
    @PathVariable id: UUID,
    @RequestBody dto: AmbulanceCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AmbulanceView> = ApiResponse.ok(service.updateAmbulance(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/emts")
  @RequiresPermission("emergency:read:emergency")
  fun listEmts(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmtView>> = ApiResponse.ok(service.listEmts(principal.hospitalId))

  @PostMapping("/emts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergency:write:emergency")
  fun createEmt(
    @RequestBody dto: EmtCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmtView> = ApiResponse.ok(service.createEmt(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @PutMapping("/emts/{id}")
  @RequiresPermission("emergency:write:emergency")
  fun updateEmt(
    @PathVariable id: UUID,
    @RequestBody dto: EmtCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmtView> = ApiResponse.ok(service.updateEmt(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/ambulance-dispatches")
  @RequiresPermission("emergency:read:emergency")
  fun listDispatches(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DispatchView>> = ApiResponse.ok(service.listDispatches(status, principal.hospitalId))

  @PostMapping("/ambulance-dispatches")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergency:write:emergency")
  fun createDispatch(
    @RequestBody dto: DispatchCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DispatchView> = ApiResponse.ok(service.createDispatch(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @PatchMapping("/ambulance-dispatches/{id}/status")
  @RequiresPermission("emergency:write:emergency")
  fun updateDispatchStatus(
    @PathVariable id: UUID,
    @RequestBody dto: DispatchStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DispatchView> = ApiResponse.ok(service.updateDispatchStatus(id, dto, principal.userId, principal.hospitalId))

  @PatchMapping("/ambulance-dispatches/{id}/location")
  @RequiresPermission("emergency:write:emergency")
  fun pingDispatchLocation(
    @PathVariable id: UUID,
    @RequestBody dto: DispatchLocationDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DispatchView> = ApiResponse.ok(service.pingDispatchLocation(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/ambulance-dispatches/{id}/handover")
  @RequiresPermission("emergency:write:emergency")
  fun createDispatchHandover(
    @PathVariable id: UUID,
    @RequestBody dto: DispatchHandoverDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmsHandoverView> = ApiResponse.ok(service.createDispatchHandover(id, dto, principal.userId, principal.hospitalId))

  // ---- Cashless / free treatment + deposit waiver ------------------------------

  @PostMapping("/cashless-authorizations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergency:write:emergency")
  fun createCashless(
    @RequestBody dto: CashlessCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CashlessView> =
    ApiResponse.ok(service.createCashlessAuthorization(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @GetMapping("/cashless-authorizations")
  @RequiresPermission("emergency:read:emergency")
  fun listCashless(
    @RequestParam(name = "registrationId", required = false) registrationId: UUID?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CashlessView>> = ApiResponse.ok(service.listCashlessAuthorizations(registrationId, patientId, principal.hospitalId))

  @PatchMapping("/cashless-authorizations/{id}/decision")
  @RequiresPermission("emergency:write:emergency")
  fun decideCashless(
    @PathVariable id: UUID,
    @RequestBody dto: CashlessDecisionDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CashlessView> = ApiResponse.ok(service.decideCashlessAuthorization(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/deposit-waivers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("emergency:write:emergency")
  fun createWaiver(
    @RequestBody dto: WaiverCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WaiverView> = ApiResponse.ok(service.createDepositWaiver(dto, principal.userId, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @GetMapping("/deposit-waivers")
  @RequiresPermission("emergency:read:emergency")
  fun listWaivers(
    @RequestParam(name = "registrationId", required = false) registrationId: UUID?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WaiverView>> = ApiResponse.ok(service.listDepositWaivers(registrationId, patientId, principal.hospitalId))

  @PatchMapping("/deposit-waivers/{id}/decision")
  @RequiresPermission("emergency:write:emergency")
  fun decideWaiver(
    @PathVariable id: UUID,
    @RequestBody dto: WaiverDecisionDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WaiverView> = ApiResponse.ok(service.decideDepositWaiver(id, dto, principal.userId, principal.hospitalId))

  // ---- Trauma / mass-casualty activation ---------------------------------------

  @PostMapping("/trauma-registry/{id}/activate")
  @RequiresPermission("emergency:write:emergency")
  fun activateTrauma(
    @PathVariable id: UUID,
    @RequestBody dto: TraumaActivateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ActivationWorklistView> = ApiResponse.ok(service.activateTraumaResource(id, dto, principal, principal.hospitalId))

  @GetMapping("/activation-worklist")
  @RequiresPermission("emergency:read:emergency")
  fun activationWorklist(
    @RequestParam(name = "incidentId", required = false) incidentId: UUID?,
    @RequestParam(name = "traumaId", required = false) traumaId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ActivationWorklistView>> = ApiResponse.ok(service.listActivationWorklist(incidentId, traumaId, principal.hospitalId))

  @GetMapping("/lookups")
  @RequiresPermission("emergency:read:emergency")
  fun lookups(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmergencyLookupsView> = ApiResponse.ok(service.getLookups(principal.hospitalId))

  private fun html(body: String): ResponseEntity<String> =
    ResponseEntity
      .ok()
      .contentType(MediaType.parseMediaType("text/html;charset=UTF-8"))
      .body(body)
}
