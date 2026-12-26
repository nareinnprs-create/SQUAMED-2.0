package com.squamed.core.clincontent.api

import com.squamed.core.clincontent.service.ClinContentService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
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
@RequestMapping("/api/v1/clinical-content")
class ClinContentController(
  private val service: ClinContentService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/guidelines")
  @RequiresPermission("clincontent:read:content")
  @Transactional(readOnly = true)
  fun guidelines(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "specialty", required = false) specialty: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinContentGuidelineDto>> = ApiResponse.ok(service.guidelines(tenantResolver.pinOrDefault(principal, null), status, specialty))

  @PostMapping("/guidelines")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clincontent:write:content")
  @Transactional
  fun createGuideline(
    @RequestBody req: ClinContentGuidelineRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentGuidelineDto> = ApiResponse.ok(service.createGuideline(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/guidelines/{id}/status")
  @RequiresPermission("clincontent:write:content")
  @Transactional
  fun updateGuidelineStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinContentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentGuidelineDto> =
    ApiResponse.ok(service.updateGuidelineStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/order-packs")
  @RequiresPermission("clincontent:read:content")
  @Transactional(readOnly = true)
  fun orderPacks(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinContentOrderPackDto>> = ApiResponse.ok(service.orderPacks(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/order-packs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clincontent:write:content")
  @Transactional
  fun createOrderPack(
    @RequestBody req: ClinContentOrderPackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentOrderPackDto> = ApiResponse.ok(service.createOrderPack(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/order-packs/{id}/status")
  @RequiresPermission("clincontent:write:content")
  @Transactional
  fun updateOrderPackStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinContentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentOrderPackDto> = ApiResponse.ok(service.updateOrderPackStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/order-pack-items")
  @RequiresPermission("clincontent:read:content")
  @Transactional(readOnly = true)
  fun orderPackItems(
    @RequestParam(name = "packId", required = false) packId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinContentOrderPackItemDto>> = ApiResponse.ok(service.orderPackItems(tenantResolver.pinOrDefault(principal, null), packId, status))

  @PostMapping("/order-pack-items")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clincontent:write:content")
  @Transactional
  fun createOrderPackItem(
    @RequestBody req: ClinContentOrderPackItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentOrderPackItemDto> = ApiResponse.ok(service.createOrderPackItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/order-pack-items/{id}/status")
  @RequiresPermission("clincontent:write:content")
  @Transactional
  fun updateOrderPackItemStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinContentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentOrderPackItemDto> = ApiResponse.ok(service.updateOrderPackItemStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/note-templates")
  @RequiresPermission("clincontent:read:content")
  @Transactional(readOnly = true)
  fun noteTemplates(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "specialty", required = false) specialty: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinContentNoteTemplateDto>> = ApiResponse.ok(service.noteTemplates(tenantResolver.pinOrDefault(principal, null), status, specialty))

  @PostMapping("/note-templates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clincontent:write:content")
  @Transactional
  fun createNoteTemplate(
    @RequestBody req: ClinContentNoteTemplateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentNoteTemplateDto> = ApiResponse.ok(service.createNoteTemplate(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/note-templates/{id}/status")
  @RequiresPermission("clincontent:write:content")
  @Transactional
  fun updateNoteTemplateStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinContentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentNoteTemplateDto> = ApiResponse.ok(service.updateNoteTemplateStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/discharge-templates")
  @RequiresPermission("clincontent:read:content")
  @Transactional(readOnly = true)
  fun dischargeTemplates(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinContentDischargeTemplateDto>> = ApiResponse.ok(service.dischargeTemplates(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/discharge-templates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clincontent:write:content")
  @Transactional
  fun createDischargeTemplate(
    @RequestBody req: ClinContentDischargeTemplateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentDischargeTemplateDto> = ApiResponse.ok(service.createDischargeTemplate(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/discharge-templates/{id}/status")
  @RequiresPermission("clincontent:write:content")
  @Transactional
  fun updateDischargeTemplateStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinContentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentDischargeTemplateDto> = ApiResponse.ok(service.updateDischargeTemplateStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/education-assets")
  @RequiresPermission("clincontent:read:content")
  @Transactional(readOnly = true)
  fun educationAssets(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinContentEducationAssetDto>> = ApiResponse.ok(service.educationAssets(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/education-assets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clincontent:write:content")
  @Transactional
  fun createEducationAsset(
    @RequestBody req: ClinContentEducationAssetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentEducationAssetDto> = ApiResponse.ok(service.createEducationAsset(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/education-assets/{id}/status")
  @RequiresPermission("clincontent:write:content")
  @Transactional
  fun updateEducationAssetStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinContentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentEducationAssetDto> = ApiResponse.ok(service.updateEducationAssetStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/translations")
  @RequiresPermission("clincontent:read:content")
  @Transactional(readOnly = true)
  fun translations(
    @RequestParam(name = "contentType", required = false) contentType: String?,
    @RequestParam(name = "localeCode", required = false) localeCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinContentTranslationDto>> =
    ApiResponse.ok(service.translations(tenantResolver.pinOrDefault(principal, null), contentType, localeCode, status))

  @PostMapping("/translations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clincontent:write:content")
  @Transactional
  fun createTranslation(
    @RequestBody req: ClinContentTranslationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentTranslationDto> = ApiResponse.ok(service.createTranslation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/translations/{id}/status")
  @RequiresPermission("clincontent:write:content")
  @Transactional
  fun updateTranslationStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinContentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentTranslationDto> = ApiResponse.ok(service.updateTranslationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/approvals")
  @RequiresPermission("clincontent:read:content")
  @Transactional(readOnly = true)
  fun approvals(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "contentType", required = false) contentType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinContentApprovalDto>> = ApiResponse.ok(service.approvals(tenantResolver.pinOrDefault(principal, null), status, contentType))

  @PostMapping("/approvals")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clincontent:approve:content")
  @Transactional
  fun createApproval(
    @RequestBody req: ClinContentApprovalRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentApprovalDto> = ApiResponse.ok(service.createApproval(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/approvals/{id}/status")
  @RequiresPermission("clincontent:approve:content")
  @Transactional
  fun updateApprovalStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinContentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinContentApprovalDto> = ApiResponse.ok(service.updateApprovalStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/summary")
  @RequiresPermission("clincontent:read:content")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
