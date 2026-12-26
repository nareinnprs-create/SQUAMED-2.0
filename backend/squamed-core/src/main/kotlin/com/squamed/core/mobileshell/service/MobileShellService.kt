package com.squamed.core.mobileshell.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.mobileshell.api.MobileShellCacheManifestDto
import com.squamed.core.mobileshell.api.MobileShellCacheManifestRequest
import com.squamed.core.mobileshell.api.MobileShellConfigDto
import com.squamed.core.mobileshell.api.MobileShellConfigRequest
import com.squamed.core.mobileshell.api.MobileShellInstallPromptDto
import com.squamed.core.mobileshell.api.MobileShellInstallPromptRequest
import com.squamed.core.mobileshell.api.MobileShellNavItemDto
import com.squamed.core.mobileshell.api.MobileShellNavItemRequest
import com.squamed.core.mobileshell.api.MobileShellPushRegistrationDto
import com.squamed.core.mobileshell.api.MobileShellPushRegistrationRequest
import com.squamed.core.mobileshell.api.MobileShellStatusRequest
import com.squamed.core.mobileshell.api.MobileShellThemeDto
import com.squamed.core.mobileshell.api.MobileShellThemeRequest
import com.squamed.core.mobileshell.domain.MobileShellAppConfig
import com.squamed.core.mobileshell.domain.MobileShellInstallPrompt
import com.squamed.core.mobileshell.domain.MobileShellNavItem
import com.squamed.core.mobileshell.domain.MobileShellOfflineCacheManifest
import com.squamed.core.mobileshell.domain.MobileShellPushRegistration
import com.squamed.core.mobileshell.domain.MobileShellTheme
import com.squamed.core.mobileshell.repository.MobileShellAppConfigRepository
import com.squamed.core.mobileshell.repository.MobileShellInstallPromptRepository
import com.squamed.core.mobileshell.repository.MobileShellNavItemRepository
import com.squamed.core.mobileshell.repository.MobileShellOfflineCacheManifestRepository
import com.squamed.core.mobileshell.repository.MobileShellPushRegistrationRepository
import com.squamed.core.mobileshell.repository.MobileShellThemeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class MobileShellService(
  private val appConfigRepository: MobileShellAppConfigRepository,
  private val navItemRepository: MobileShellNavItemRepository,
  private val cacheManifestRepository: MobileShellOfflineCacheManifestRepository,
  private val installPromptRepository: MobileShellInstallPromptRepository,
  private val pushRegistrationRepository: MobileShellPushRegistrationRepository,
  private val themeRepository: MobileShellThemeRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val AUDIENCES = setOf("STAFF", "PATIENT")
    val CONFIG_STATUSES = setOf("ACTIVE", "INACTIVE")
    val NAV_STATUSES = setOf("ACTIVE", "INACTIVE")
    val CACHE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val CACHE_STRATEGIES = setOf("CACHE_FIRST", "NETWORK_FIRST")
    val PROMPT_STATUSES = setOf("ACTIVE", "INACTIVE")
    val PUSH_STATUSES = setOf("REGISTERED", "REVOKED")
    val THEME_STATUSES = setOf("ACTIVE", "INACTIVE")
    val PLATFORMS = setOf("ANDROID", "IOS", "WEB")
  }

  // --- Shell configs -------------------------------------------------------
  @Transactional(readOnly = true)
  fun configs(
    hospitalId: UUID,
    audience: String?,
    status: String?,
  ): List<MobileShellConfigDto> {
    val aud = normalize(audience)
    if (aud != null) require(aud in AUDIENCES) { "MOBILESHELL_CONFIG_AUDIENCE_INVALID" }
    val st = normalize(status)
    if (st != null) require(st in CONFIG_STATUSES) { "MOBILESHELL_CONFIG_STATUS_INVALID" }
    return appConfigRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { aud == null || it.audience == aud }
      .filter { st == null || it.status == st }
      .map { MobileShellConfigDto.from(it) }
  }

  @Transactional
  fun createConfig(
    hospitalId: UUID,
    req: MobileShellConfigRequest,
  ): MobileShellConfigDto {
    val appName = requireText(req.appName, 160, "MOBILESHELL_CONFIG_APP_NAME_INVALID")
    val audience = requireEnum(req.audience, AUDIENCES, "MOBILESHELL_CONFIG_AUDIENCE_INVALID")
    val themeColor = optionalText(req.themeColor, 20, "MOBILESHELL_CONFIG_THEME_COLOR_INVALID")
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in CONFIG_STATUSES) { "MOBILESHELL_CONFIG_STATUS_INVALID" }
    val saved =
      appConfigRepository.save(
        MobileShellAppConfig(
          hospitalId = hospitalId,
          appName = appName,
          audience = audience,
          themeColor = themeColor,
          offlineEnabled = req.offlineEnabled ?: true,
          status = status,
        ),
      )
    if (status == "ACTIVE") publishShellActivated(saved)
    return MobileShellConfigDto.from(saved)
  }

  @Transactional
  fun updateConfigStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileShellStatusRequest,
  ): MobileShellConfigDto {
    val status = requireStatus(req.status, CONFIG_STATUSES, "MOBILESHELL_CONFIG_STATUS_INVALID")
    val config =
      appConfigRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILESHELL_CONFIG_NOT_FOUND")
    val wasActive = config.status == "ACTIVE"
    config.status = status
    val saved = appConfigRepository.save(config)
    if (status == "ACTIVE" && !wasActive) publishShellActivated(saved)
    return MobileShellConfigDto.from(saved)
  }

  // --- Navigation items ----------------------------------------------------
  @Transactional(readOnly = true)
  fun navItems(
    hospitalId: UUID,
    shellId: UUID?,
    status: String?,
    roleScope: String?,
  ): List<MobileShellNavItemDto> {
    val st = normalize(status)
    if (st != null) require(st in NAV_STATUSES) { "MOBILESHELL_NAV_STATUS_INVALID" }
    val scope = normalize(roleScope)
    return navItemRepository
      .findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId)
      .filter { shellId == null || it.shellId == shellId }
      .filter { st == null || it.status == st }
      .filter { scope == null || it.roleScope?.uppercase() == scope }
      .map { MobileShellNavItemDto.from(it) }
  }

  @Transactional
  fun createNavItem(
    hospitalId: UUID,
    req: MobileShellNavItemRequest,
  ): MobileShellNavItemDto {
    val shellId = req.shellId?.also { findShell(hospitalId, it) }
    val label = requireText(req.label, 120, "MOBILESHELL_NAV_LABEL_INVALID")
    val routePath = requireText(req.routePath, 240, "MOBILESHELL_NAV_ROUTE_INVALID")
    val icon = optionalText(req.icon, 80, "MOBILESHELL_NAV_ICON_INVALID")
    val position = req.position ?: 0
    require(position >= 0) { "MOBILESHELL_NAV_POSITION_INVALID" }
    val roleScope = normalize(req.roleScope)
    require(roleScope == null || roleScope.length <= 80) { "MOBILESHELL_NAV_ROLE_SCOPE_INVALID" }
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in NAV_STATUSES) { "MOBILESHELL_NAV_STATUS_INVALID" }
    val saved =
      navItemRepository.save(
        MobileShellNavItem(
          hospitalId = hospitalId,
          shellId = shellId,
          label = label,
          routePath = routePath,
          icon = icon,
          position = position,
          roleScope = roleScope,
          status = status,
        ),
      )
    return MobileShellNavItemDto.from(saved)
  }

  @Transactional
  fun updateNavItemStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileShellStatusRequest,
  ): MobileShellNavItemDto {
    val status = requireStatus(req.status, NAV_STATUSES, "MOBILESHELL_NAV_STATUS_INVALID")
    val item =
      navItemRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILESHELL_NAV_NOT_FOUND")
    item.status = status
    return MobileShellNavItemDto.from(navItemRepository.save(item))
  }

  // --- Offline cache manifests --------------------------------------------
  @Transactional(readOnly = true)
  fun cacheManifests(
    hospitalId: UUID,
    shellId: UUID?,
    status: String?,
    cacheStrategy: String?,
  ): List<MobileShellCacheManifestDto> {
    val st = normalize(status)
    if (st != null) require(st in CACHE_STATUSES) { "MOBILESHELL_CACHE_STATUS_INVALID" }
    val strategy = normalize(cacheStrategy)
    if (strategy != null) require(strategy in CACHE_STRATEGIES) { "MOBILESHELL_CACHE_STRATEGY_INVALID" }
    return cacheManifestRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { shellId == null || it.shellId == shellId }
      .filter { st == null || it.status == st }
      .filter { strategy == null || it.cacheStrategy == strategy }
      .map { MobileShellCacheManifestDto.from(it) }
  }

  @Transactional
  fun createCacheManifest(
    hospitalId: UUID,
    req: MobileShellCacheManifestRequest,
  ): MobileShellCacheManifestDto {
    val shellId = req.shellId?.also { findShell(hospitalId, it) }
    val resourcePath = requireText(req.resourcePath, 240, "MOBILESHELL_CACHE_RESOURCE_INVALID")
    val strategy = requireEnum(req.cacheStrategy, CACHE_STRATEGIES, "MOBILESHELL_CACHE_STRATEGY_INVALID")
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in CACHE_STATUSES) { "MOBILESHELL_CACHE_STATUS_INVALID" }
    val saved =
      cacheManifestRepository.save(
        MobileShellOfflineCacheManifest(
          hospitalId = hospitalId,
          shellId = shellId,
          resourcePath = resourcePath,
          cacheStrategy = strategy,
          status = status,
        ),
      )
    return MobileShellCacheManifestDto.from(saved)
  }

  @Transactional
  fun updateCacheManifestStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileShellStatusRequest,
  ): MobileShellCacheManifestDto {
    val status = requireStatus(req.status, CACHE_STATUSES, "MOBILESHELL_CACHE_STATUS_INVALID")
    val manifest =
      cacheManifestRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILESHELL_CACHE_NOT_FOUND")
    manifest.status = status
    return MobileShellCacheManifestDto.from(cacheManifestRepository.save(manifest))
  }

  // --- Install prompts -----------------------------------------------------
  @Transactional(readOnly = true)
  fun installPrompts(
    hospitalId: UUID,
    platform: String?,
    status: String?,
  ): List<MobileShellInstallPromptDto> {
    val plat = normalize(platform)
    if (plat != null) require(plat in PLATFORMS) { "MOBILESHELL_PROMPT_PLATFORM_INVALID" }
    val st = normalize(status)
    if (st != null) require(st in PROMPT_STATUSES) { "MOBILESHELL_PROMPT_STATUS_INVALID" }
    return installPromptRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { plat == null || it.platform == plat }
      .filter { st == null || it.status == st }
      .map { MobileShellInstallPromptDto.from(it) }
  }

  @Transactional
  fun createInstallPrompt(
    hospitalId: UUID,
    req: MobileShellInstallPromptRequest,
  ): MobileShellInstallPromptDto {
    val platform = requireEnum(req.platform, PLATFORMS, "MOBILESHELL_PROMPT_PLATFORM_INVALID")
    val promptText = optionalText(req.promptText, 400, "MOBILESHELL_PROMPT_TEXT_INVALID")
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in PROMPT_STATUSES) { "MOBILESHELL_PROMPT_STATUS_INVALID" }
    val saved =
      installPromptRepository.save(
        MobileShellInstallPrompt(
          hospitalId = hospitalId,
          platform = platform,
          promptText = promptText,
          status = status,
        ),
      )
    return MobileShellInstallPromptDto.from(saved)
  }

  @Transactional
  fun updateInstallPromptStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileShellStatusRequest,
  ): MobileShellInstallPromptDto {
    val status = requireStatus(req.status, PROMPT_STATUSES, "MOBILESHELL_PROMPT_STATUS_INVALID")
    val prompt =
      installPromptRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILESHELL_PROMPT_NOT_FOUND")
    prompt.status = status
    return MobileShellInstallPromptDto.from(installPromptRepository.save(prompt))
  }

  // --- Push registrations --------------------------------------------------
  @Transactional(readOnly = true)
  fun pushRegistrations(
    hospitalId: UUID,
    userId: UUID?,
    platform: String?,
    status: String?,
  ): List<MobileShellPushRegistrationDto> {
    val plat = normalize(platform)
    if (plat != null) require(plat in PLATFORMS) { "MOBILESHELL_PUSH_PLATFORM_INVALID" }
    val st = normalize(status)
    if (st != null) require(st in PUSH_STATUSES) { "MOBILESHELL_PUSH_STATUS_INVALID" }
    return pushRegistrationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { userId == null || it.userId == userId }
      .filter { plat == null || it.platform == plat }
      .filter { st == null || it.status == st }
      .map { MobileShellPushRegistrationDto.from(it) }
  }

  @Transactional
  fun createPushRegistration(
    hospitalId: UUID,
    req: MobileShellPushRegistrationRequest,
  ): MobileShellPushRegistrationDto {
    val platform = requireEnum(req.platform, PLATFORMS, "MOBILESHELL_PUSH_PLATFORM_INVALID")
    val endpointRef = optionalText(req.endpointRef, 240, "MOBILESHELL_PUSH_ENDPOINT_INVALID")
    val status = normalize(req.status) ?: "REGISTERED"
    require(status in PUSH_STATUSES) { "MOBILESHELL_PUSH_STATUS_INVALID" }
    val saved =
      pushRegistrationRepository.save(
        MobileShellPushRegistration(
          hospitalId = hospitalId,
          userId = req.userId,
          platform = platform,
          endpointRef = endpointRef,
          status = status,
        ),
      )
    if (status == "REGISTERED") publishPushRegistered(saved)
    return MobileShellPushRegistrationDto.from(saved)
  }

  @Transactional
  fun updatePushRegistrationStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileShellStatusRequest,
  ): MobileShellPushRegistrationDto {
    val status = requireStatus(req.status, PUSH_STATUSES, "MOBILESHELL_PUSH_STATUS_INVALID")
    val registration =
      pushRegistrationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILESHELL_PUSH_NOT_FOUND")
    val wasRegistered = registration.status == "REGISTERED"
    registration.status = status
    val saved = pushRegistrationRepository.save(registration)
    if (status == "REGISTERED" && !wasRegistered) publishPushRegistered(saved)
    return MobileShellPushRegistrationDto.from(saved)
  }

  // --- Themes --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun themes(
    hospitalId: UUID,
    status: String?,
  ): List<MobileShellThemeDto> {
    val st = normalize(status)
    if (st != null) require(st in THEME_STATUSES) { "MOBILESHELL_THEME_STATUS_INVALID" }
    return themeRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { MobileShellThemeDto.from(it) }
  }

  @Transactional
  fun createTheme(
    hospitalId: UUID,
    req: MobileShellThemeRequest,
  ): MobileShellThemeDto {
    val themeCode = requireText(req.themeCode, 60, "MOBILESHELL_THEME_CODE_INVALID")
    val primaryColor = requireText(req.primaryColor, 20, "MOBILESHELL_THEME_COLOR_INVALID")
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in THEME_STATUSES) { "MOBILESHELL_THEME_STATUS_INVALID" }
    val saved =
      themeRepository.save(
        MobileShellTheme(
          hospitalId = hospitalId,
          themeCode = themeCode,
          primaryColor = primaryColor,
          status = status,
        ),
      )
    return MobileShellThemeDto.from(saved)
  }

  @Transactional
  fun updateThemeStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileShellStatusRequest,
  ): MobileShellThemeDto {
    val status = requireStatus(req.status, THEME_STATUSES, "MOBILESHELL_THEME_STATUS_INVALID")
    val theme =
      themeRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILESHELL_THEME_NOT_FOUND")
    theme.status = status
    return MobileShellThemeDto.from(themeRepository.save(theme))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val configs = appConfigRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val navItems = navItemRepository.findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId)
    val cacheManifests = cacheManifestRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val installPrompts = installPromptRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val pushRegistrations = pushRegistrationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val themes = themeRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "totalConfigs" to configs.size,
      "activeConfigs" to configs.count { it.status == "ACTIVE" },
      "staffConfigs" to configs.count { it.audience == "STAFF" && it.status == "ACTIVE" },
      "patientConfigs" to configs.count { it.audience == "PATIENT" && it.status == "ACTIVE" },
      "activeNavItems" to navItems.count { it.status == "ACTIVE" },
      "activeCacheManifests" to cacheManifests.count { it.status == "ACTIVE" },
      "activeInstallPrompts" to installPrompts.count { it.status == "ACTIVE" },
      "registeredPushRegistrations" to pushRegistrations.count { it.status == "REGISTERED" },
      "activeThemes" to themes.count { it.status == "ACTIVE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findShell(
    hospitalId: UUID,
    shellId: UUID,
  ): MobileShellAppConfig =
    appConfigRepository.findByIdAndHospitalId(shellId, hospitalId)
      ?: throw IllegalArgumentException("MOBILESHELL_CONFIG_NOT_FOUND")

  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun requireText(
    value: String?,
    maxLength: Int,
    code: String,
  ): String {
    val text = value?.trim().orEmpty()
    require(text.isNotEmpty() && text.length <= maxLength) { code }
    return text
  }

  private fun optionalText(
    value: String?,
    maxLength: Int,
    code: String,
  ): String? {
    val text = value?.trim()?.ifEmpty { null } ?: return null
    require(text.length <= maxLength) { code }
    return text
  }

  private fun requireEnum(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String {
    val normalized = normalize(value).orEmpty()
    require(normalized in allowed) { code }
    return normalized
  }

  private fun requireStatus(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String = requireEnum(value, allowed, code)

  private fun publishShellActivated(config: MobileShellAppConfig) {
    publish(
      eventType = "mobileshell.shell_activated",
      entityType = "app_shell_config",
      entityId = config.id,
      hospitalId = config.hospitalId,
      payload =
        mapOf(
          "configId" to config.id,
          "appName" to config.appName,
          "audience" to config.audience,
          "themeColor" to config.themeColor,
          "offlineEnabled" to config.offlineEnabled,
          "status" to config.status,
          "location" to "MOBILE_SHELL",
        ),
    )
  }

  private fun publishPushRegistered(registration: MobileShellPushRegistration) {
    publish(
      eventType = "mobileshell.push_registered",
      entityType = "push_registration",
      entityId = registration.id,
      hospitalId = registration.hospitalId,
      payload =
        mapOf(
          "pushRegistrationId" to registration.id,
          "userId" to registration.userId,
          "platform" to registration.platform,
          "endpointRef" to registration.endpointRef,
          "status" to registration.status,
          "location" to "MOBILE_SHELL",
        ),
    )
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "mobileshell",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
