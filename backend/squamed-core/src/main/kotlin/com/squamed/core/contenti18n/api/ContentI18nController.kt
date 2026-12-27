package com.squamed.core.contenti18n.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.contenti18n.service.ContentI18nService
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
@RequestMapping("/api/v1/content-i18n")
class ContentI18nController(
  private val service: ContentI18nService,
  private val tenantResolver: TenantResolver,
) {
  // --- Phrases -------------------------------------------------------------
  @GetMapping("/phrases")
  @RequiresPermission("contenti18n:read:content")
  @Transactional(readOnly = true)
  fun phrases(
    @RequestParam(name = "category", required = false) category: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ContentI18nPhraseDto>> = ApiResponse.ok(service.phrases(tenantResolver.pinOrDefault(principal, null), category, status))

  @PostMapping("/phrases")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("contenti18n:write:content")
  @Transactional
  fun createPhrase(
    @RequestBody req: ContentI18nPhraseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContentI18nPhraseDto> = ApiResponse.ok(service.createPhrase(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/phrases/{id}/status")
  @RequiresPermission("contenti18n:write:content")
  @Transactional
  fun updatePhraseStatus(
    @PathVariable id: UUID,
    @RequestBody req: ContentI18nPhraseStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContentI18nPhraseDto> = ApiResponse.ok(service.updatePhraseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Translations --------------------------------------------------------
  @GetMapping("/translations")
  @RequiresPermission("contenti18n:read:content")
  @Transactional(readOnly = true)
  fun translations(
    @RequestParam(name = "localeCode", required = false) localeCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "phraseId", required = false) phraseId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ContentI18nTranslationDto>> =
    ApiResponse.ok(service.translations(tenantResolver.pinOrDefault(principal, null), localeCode, status, phraseId))

  @PostMapping("/translations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("contenti18n:write:content")
  @Transactional
  fun createTranslation(
    @RequestBody req: ContentI18nTranslationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContentI18nTranslationDto> = ApiResponse.ok(service.createTranslation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/translations/{id}/status")
  @RequiresPermission("contenti18n:approve:content")
  @Transactional
  fun updateTranslationStatus(
    @PathVariable id: UUID,
    @RequestBody req: ContentI18nTranslationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContentI18nTranslationDto> = ApiResponse.ok(service.updateTranslationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Locale packs --------------------------------------------------------
  @GetMapping("/locale-packs")
  @RequiresPermission("contenti18n:read:content")
  @Transactional(readOnly = true)
  fun localePacks(
    @RequestParam(name = "localeCode", required = false) localeCode: String?,
    @RequestParam(name = "category", required = false) category: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ContentI18nLocalePackDto>> =
    ApiResponse.ok(service.localePacks(tenantResolver.pinOrDefault(principal, null), localeCode, category, status))

  @PostMapping("/locale-packs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("contenti18n:write:content")
  @Transactional
  fun createLocalePack(
    @RequestBody req: ContentI18nLocalePackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContentI18nLocalePackDto> = ApiResponse.ok(service.createLocalePack(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/locale-packs/{id}/status")
  @RequiresPermission("contenti18n:write:content")
  @Transactional
  fun updateLocalePackStatus(
    @PathVariable id: UUID,
    @RequestBody req: ContentI18nLocalePackStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContentI18nLocalePackDto> = ApiResponse.ok(service.updateLocalePackStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Reviews -------------------------------------------------------------
  @GetMapping("/reviews")
  @RequiresPermission("contenti18n:read:content")
  @Transactional(readOnly = true)
  fun reviews(
    @RequestParam(name = "localeCode", required = false) localeCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "phraseId", required = false) phraseId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ContentI18nReviewDto>> = ApiResponse.ok(service.reviews(tenantResolver.pinOrDefault(principal, null), localeCode, status, phraseId))

  @PostMapping("/reviews")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("contenti18n:write:content")
  @Transactional
  fun createReview(
    @RequestBody req: ContentI18nReviewRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContentI18nReviewDto> = ApiResponse.ok(service.createReview(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/reviews/{id}/status")
  @RequiresPermission("contenti18n:approve:content")
  @Transactional
  fun updateReviewStatus(
    @PathVariable id: UUID,
    @RequestBody req: ContentI18nReviewStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContentI18nReviewDto> = ApiResponse.ok(service.updateReviewStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Glossary ------------------------------------------------------------
  @GetMapping("/glossary")
  @RequiresPermission("contenti18n:read:content")
  @Transactional(readOnly = true)
  fun glossary(
    @RequestParam(name = "localeCode", required = false) localeCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ContentI18nGlossaryDto>> = ApiResponse.ok(service.glossary(tenantResolver.pinOrDefault(principal, null), localeCode, status))

  @PostMapping("/glossary")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("contenti18n:write:content")
  @Transactional
  fun createGlossary(
    @RequestBody req: ContentI18nGlossaryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContentI18nGlossaryDto> = ApiResponse.ok(service.createGlossary(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/glossary/{id}/status")
  @RequiresPermission("contenti18n:write:content")
  @Transactional
  fun updateGlossaryStatus(
    @PathVariable id: UUID,
    @RequestBody req: ContentI18nGlossaryStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContentI18nGlossaryDto> = ApiResponse.ok(service.updateGlossaryStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Exports -------------------------------------------------------------
  @GetMapping("/exports")
  @RequiresPermission("contenti18n:read:content")
  @Transactional(readOnly = true)
  fun exports(
    @RequestParam(name = "localeCode", required = false) localeCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ContentI18nExportDto>> = ApiResponse.ok(service.exports(tenantResolver.pinOrDefault(principal, null), localeCode, status))

  @PostMapping("/exports")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("contenti18n:write:content")
  @Transactional
  fun createExport(
    @RequestBody req: ContentI18nExportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContentI18nExportDto> = ApiResponse.ok(service.createExport(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/exports/{id}/status")
  @RequiresPermission("contenti18n:write:content")
  @Transactional
  fun updateExportStatus(
    @PathVariable id: UUID,
    @RequestBody req: ContentI18nExportStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ContentI18nExportDto> = ApiResponse.ok(service.updateExportStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Bundle & Summary ----------------------------------------------------
  @GetMapping("/bundle/{localeCode}")
  @RequiresPermission("contenti18n:read:content")
  @Transactional(readOnly = true)
  fun bundle(
    @PathVariable localeCode: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ContentI18nBundleEntryDto>> = ApiResponse.ok(service.bundle(tenantResolver.pinOrDefault(principal, null), localeCode))

  @GetMapping("/summary")
  @RequiresPermission("contenti18n:read:content")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
