package com.squamed.core.terminology.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.terminology.service.TerminologyRegistryService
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
@RequestMapping("/api/v1/terminology")
class TerminologyController(
  private val service: TerminologyRegistryService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/code-systems")
  @RequiresPermission("terminology:read:registry")
  @Transactional(readOnly = true)
  fun codeSystems(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TermCodeSystemDto>> = ApiResponse.ok(service.codeSystems(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/code-systems")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("terminology:write:registry")
  @Transactional
  fun createCodeSystem(
    @RequestBody req: TermCodeSystemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TermCodeSystemDto> = ApiResponse.ok(service.createCodeSystem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/code-systems/{id}/status")
  @RequiresPermission("terminology:write:registry")
  @Transactional
  fun updateCodeSystemStatus(
    @PathVariable id: UUID,
    @RequestBody req: TermStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TermCodeSystemDto> = ApiResponse.ok(service.updateCodeSystemStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/concept-maps")
  @RequiresPermission("terminology:read:registry")
  @Transactional(readOnly = true)
  fun conceptMaps(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "sourceSystem", required = false) sourceSystem: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TermConceptMapDto>> = ApiResponse.ok(service.conceptMaps(tenantResolver.pinOrDefault(principal, null), status, sourceSystem))

  @PostMapping("/concept-maps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("terminology:manage:map")
  @Transactional
  fun createConceptMap(
    @RequestBody req: TermConceptMapRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TermConceptMapDto> = ApiResponse.ok(service.createConceptMap(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/concept-maps/{id}/status")
  @RequiresPermission("terminology:manage:map")
  @Transactional
  fun updateConceptMapStatus(
    @PathVariable id: UUID,
    @RequestBody req: TermStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TermConceptMapDto> = ApiResponse.ok(service.updateConceptMapStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/fhir-resources")
  @RequiresPermission("terminology:read:registry")
  @Transactional(readOnly = true)
  fun fhirResources(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "resourceType", required = false) resourceType: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TermFhirResourceDto>> =
    ApiResponse.ok(service.fhirResources(tenantResolver.pinOrDefault(principal, null), patientId, resourceType, status))

  @PostMapping("/fhir-resources")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("terminology:write:registry")
  @Transactional
  fun createFhirResource(
    @RequestBody req: TermFhirResourceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TermFhirResourceDto> = ApiResponse.ok(service.createFhirResource(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/fhir-resources/{id}/status")
  @RequiresPermission("terminology:write:registry")
  @Transactional
  fun updateFhirResourceStatus(
    @PathVariable id: UUID,
    @RequestBody req: TermStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TermFhirResourceDto> = ApiResponse.ok(service.updateFhirResourceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/hl7-messages")
  @RequiresPermission("terminology:read:registry")
  @Transactional(readOnly = true)
  fun hl7Messages(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "messageType", required = false) messageType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TermHl7MessageDto>> = ApiResponse.ok(service.hl7Messages(tenantResolver.pinOrDefault(principal, null), status, messageType))

  @PostMapping("/hl7-messages")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("terminology:write:registry")
  @Transactional
  fun createHl7Message(
    @RequestBody req: TermHl7MessageRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TermHl7MessageDto> = ApiResponse.ok(service.createHl7Message(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/hl7-messages/{id}/status")
  @RequiresPermission("terminology:write:registry")
  @Transactional
  fun updateHl7MessageStatus(
    @PathVariable id: UUID,
    @RequestBody req: TermStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TermHl7MessageDto> = ApiResponse.ok(service.updateHl7MessageStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/dicom-studies")
  @RequiresPermission("terminology:read:registry")
  @Transactional(readOnly = true)
  fun dicomStudies(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TermDicomStudyDto>> = ApiResponse.ok(service.dicomStudies(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/dicom-studies")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("terminology:write:registry")
  @Transactional
  fun createDicomStudy(
    @RequestBody req: TermDicomStudyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TermDicomStudyDto> = ApiResponse.ok(service.createDicomStudy(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/dicom-studies/{id}/status")
  @RequiresPermission("terminology:write:registry")
  @Transactional
  fun updateDicomStudyStatus(
    @PathVariable id: UUID,
    @RequestBody req: TermStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TermDicomStudyDto> = ApiResponse.ok(service.updateDicomStudyStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/ihe-documents")
  @RequiresPermission("terminology:read:registry")
  @Transactional(readOnly = true)
  fun iheDocuments(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TermIheDocumentDto>> = ApiResponse.ok(service.iheDocuments(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/ihe-documents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("terminology:write:registry")
  @Transactional
  fun createIheDocument(
    @RequestBody req: TermIheDocumentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TermIheDocumentDto> = ApiResponse.ok(service.createIheDocument(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ihe-documents/{id}/status")
  @RequiresPermission("terminology:write:registry")
  @Transactional
  fun updateIheDocumentStatus(
    @PathVariable id: UUID,
    @RequestBody req: TermStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TermIheDocumentDto> = ApiResponse.ok(service.updateIheDocumentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/namaste-mappings")
  @RequiresPermission("terminology:read:registry")
  @Transactional(readOnly = true)
  fun namasteMappings(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TermNamasteMappingDto>> = ApiResponse.ok(service.namasteMappings(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/namaste-mappings")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("terminology:manage:map")
  @Transactional
  fun createNamasteMapping(
    @RequestBody req: TermNamasteMappingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TermNamasteMappingDto> = ApiResponse.ok(service.createNamasteMapping(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("terminology:read:registry")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
