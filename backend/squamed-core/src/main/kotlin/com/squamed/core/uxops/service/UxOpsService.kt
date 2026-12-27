package com.squamed.core.uxops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.uxops.api.UxOpsFavoriteDto
import com.squamed.core.uxops.api.UxOpsFavoriteRequest
import com.squamed.core.uxops.api.UxOpsNavGroupDto
import com.squamed.core.uxops.api.UxOpsNavGroupRequest
import com.squamed.core.uxops.api.UxOpsNavItemDto
import com.squamed.core.uxops.api.UxOpsNavItemRequest
import com.squamed.core.uxops.api.UxOpsPreferenceDto
import com.squamed.core.uxops.api.UxOpsPreferenceRequest
import com.squamed.core.uxops.api.UxOpsRecentDto
import com.squamed.core.uxops.api.UxOpsRecentRequest
import com.squamed.core.uxops.api.UxOpsRoleHomeDto
import com.squamed.core.uxops.api.UxOpsRoleHomeRequest
import com.squamed.core.uxops.api.UxOpsStatusRequest
import com.squamed.core.uxops.api.UxOpsWidgetDto
import com.squamed.core.uxops.api.UxOpsWidgetRequest
import com.squamed.core.uxops.domain.UxOpsFavoriteModule
import com.squamed.core.uxops.domain.UxOpsNavGroup
import com.squamed.core.uxops.domain.UxOpsNavGroupItem
import com.squamed.core.uxops.domain.UxOpsRecentModule
import com.squamed.core.uxops.domain.UxOpsRoleHomeConfig
import com.squamed.core.uxops.domain.UxOpsRoleHomeWidget
import com.squamed.core.uxops.domain.UxOpsUserUiPreference
import com.squamed.core.uxops.repository.UxOpsFavoriteModuleRepository
import com.squamed.core.uxops.repository.UxOpsNavGroupItemRepository
import com.squamed.core.uxops.repository.UxOpsNavGroupRepository
import com.squamed.core.uxops.repository.UxOpsRecentModuleRepository
import com.squamed.core.uxops.repository.UxOpsRoleHomeConfigRepository
import com.squamed.core.uxops.repository.UxOpsRoleHomeWidgetRepository
import com.squamed.core.uxops.repository.UxOpsUserUiPreferenceRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class UxOpsService(
  private val navGroupRepository: UxOpsNavGroupRepository,
  private val navItemRepository: UxOpsNavGroupItemRepository,
  private val roleHomeRepository: UxOpsRoleHomeConfigRepository,
  private val widgetRepository: UxOpsRoleHomeWidgetRepository,
  private val preferenceRepository: UxOpsUserUiPreferenceRepository,
  private val recentRepository: UxOpsRecentModuleRepository,
  private val favoriteRepository: UxOpsFavoriteModuleRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ACTIVE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val RECENT_STATUSES = setOf("ACTIVE")
    val THEMES = setOf("light", "dark", "system")
    val DENSITIES = setOf("comfortable", "compact")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- Navigation groups ---------------------------------------------------
  @Transactional(readOnly = true)
  fun navGroups(
    hospitalId: UUID,
    status: String?,
  ): List<UxOpsNavGroupDto> {
    val st = normalizeFilterStatus(status)
    return navGroupRepository
      .findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId)
      .filter { st == null || it.status == st }
      .map { UxOpsNavGroupDto.from(it) }
  }

  @Transactional
  fun createNavGroup(
    hospitalId: UUID,
    req: UxOpsNavGroupRequest,
  ): UxOpsNavGroupDto {
    val code =
      req.groupCode
        ?.trim()
        ?.lowercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "UXOPS_GROUP_CODE_INVALID" }
    val label = req.label?.trim().orEmpty()
    require(label.isNotEmpty() && label.length <= 160) { "UXOPS_GROUP_LABEL_INVALID" }
    val status = createStatus(req.status)
    val duplicate =
      navGroupRepository
        .findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId)
        .any { it.groupCode.equals(code, ignoreCase = true) }
    require(!duplicate) { "UXOPS_GROUP_CODE_DUPLICATE" }
    val saved =
      navGroupRepository.save(
        UxOpsNavGroup(
          hospitalId = hospitalId,
          groupCode = code,
          label = label,
          position = req.position ?: 0,
          status = status,
        ),
      )
    publishNavUpdated("nav_group", saved.id, hospitalId, "CREATED", saved.groupCode)
    return UxOpsNavGroupDto.from(saved)
  }

  @Transactional
  fun updateNavGroupStatus(
    id: UUID,
    hospitalId: UUID,
    req: UxOpsStatusRequest,
  ): UxOpsNavGroupDto {
    val status = patchStatus(req.status)
    val group =
      navGroupRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("UXOPS_NAV_GROUP_NOT_FOUND")
    group.status = status
    val saved = navGroupRepository.save(group)
    publishNavUpdated("nav_group", saved.id, hospitalId, "STATUS_UPDATED", saved.groupCode)
    return UxOpsNavGroupDto.from(saved)
  }

  // --- Navigation items ----------------------------------------------------
  @Transactional(readOnly = true)
  fun navItems(
    hospitalId: UUID,
    status: String?,
    groupId: UUID?,
  ): List<UxOpsNavItemDto> {
    val st = normalizeFilterStatus(status)
    return navItemRepository
      .findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { groupId == null || it.groupId == groupId }
      .map { UxOpsNavItemDto.from(it) }
  }

  @Transactional
  fun createNavItem(
    hospitalId: UUID,
    req: UxOpsNavItemRequest,
  ): UxOpsNavItemDto {
    req.groupId?.let {
      navGroupRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("UXOPS_NAV_GROUP_NOT_FOUND")
    }
    val moduleId = req.moduleId?.trim().orEmpty()
    require(moduleId.isNotEmpty() && moduleId.length <= 80) { "UXOPS_MODULE_ID_INVALID" }
    val label = req.label?.trim().orEmpty()
    require(label.isNotEmpty() && label.length <= 160) { "UXOPS_ITEM_LABEL_INVALID" }
    val href = req.href?.trim().orEmpty()
    require(href.isNotEmpty() && href.length <= 240) { "UXOPS_ITEM_HREF_INVALID" }
    val saved =
      navItemRepository.save(
        UxOpsNavGroupItem(
          hospitalId = hospitalId,
          groupId = req.groupId,
          moduleId = moduleId,
          label = label,
          href = href,
          position = req.position ?: 0,
          status = createStatus(req.status),
        ),
      )
    publishNavUpdated("nav_group_item", saved.id, hospitalId, "CREATED", saved.moduleId)
    return UxOpsNavItemDto.from(saved)
  }

  @Transactional
  fun updateNavItemStatus(
    id: UUID,
    hospitalId: UUID,
    req: UxOpsStatusRequest,
  ): UxOpsNavItemDto {
    val status = patchStatus(req.status)
    val item =
      navItemRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("UXOPS_NAV_ITEM_NOT_FOUND")
    item.status = status
    val saved = navItemRepository.save(item)
    publishNavUpdated("nav_group_item", saved.id, hospitalId, "STATUS_UPDATED", saved.moduleId)
    return UxOpsNavItemDto.from(saved)
  }

  // --- Role homes ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun roleHomes(
    hospitalId: UUID,
    status: String?,
    roleCode: String?,
  ): List<UxOpsRoleHomeDto> {
    val st = normalizeFilterStatus(status)
    val rc = roleCode?.trim()?.uppercase()?.ifEmpty { null }
    return roleHomeRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { rc == null || it.roleCode == rc }
      .map { UxOpsRoleHomeDto.from(it) }
  }

  @Transactional
  fun createRoleHome(
    hospitalId: UUID,
    req: UxOpsRoleHomeRequest,
  ): UxOpsRoleHomeDto {
    val roleCode =
      req.roleCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(roleCode.isNotEmpty() && roleCode.length <= 60) { "UXOPS_ROLE_CODE_INVALID" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 160) { "UXOPS_HOME_TITLE_INVALID" }
    val duplicate =
      roleHomeRepository
        .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
        .any { it.roleCode.equals(roleCode, ignoreCase = true) }
    require(!duplicate) { "UXOPS_ROLE_CODE_DUPLICATE" }
    val saved =
      roleHomeRepository.save(
        UxOpsRoleHomeConfig(
          hospitalId = hospitalId,
          roleCode = roleCode,
          title = title,
          subtitle =
            req.subtitle
              ?.trim()
              ?.take(240)
              ?.ifEmpty { null },
          primaryAction =
            req.primaryAction
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = createStatus(req.status),
        ),
      )
    return UxOpsRoleHomeDto.from(saved)
  }

  @Transactional
  fun updateRoleHomeStatus(
    id: UUID,
    hospitalId: UUID,
    req: UxOpsStatusRequest,
  ): UxOpsRoleHomeDto {
    val status = patchStatus(req.status)
    val home =
      roleHomeRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("UXOPS_ROLE_HOME_NOT_FOUND")
    home.status = status
    return UxOpsRoleHomeDto.from(roleHomeRepository.save(home))
  }

  // --- Widgets -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun widgets(
    hospitalId: UUID,
    status: String?,
    homeId: UUID?,
  ): List<UxOpsWidgetDto> {
    val st = normalizeFilterStatus(status)
    return widgetRepository
      .findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { homeId == null || it.homeId == homeId }
      .map { UxOpsWidgetDto.from(it) }
  }

  @Transactional
  fun createWidget(
    hospitalId: UUID,
    req: UxOpsWidgetRequest,
  ): UxOpsWidgetDto {
    req.homeId?.let {
      roleHomeRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("UXOPS_ROLE_HOME_NOT_FOUND")
    }
    val code =
      req.widgetCode
        ?.trim()
        ?.lowercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "UXOPS_WIDGET_CODE_INVALID" }
    val label = req.label?.trim().orEmpty()
    require(label.isNotEmpty() && label.length <= 160) { "UXOPS_WIDGET_LABEL_INVALID" }
    val saved =
      widgetRepository.save(
        UxOpsRoleHomeWidget(
          hospitalId = hospitalId,
          homeId = req.homeId,
          widgetCode = code,
          label = label,
          routePath =
            req.routePath
              ?.trim()
              ?.take(240)
              ?.ifEmpty { null },
          position = req.position ?: 0,
          status = createStatus(req.status),
        ),
      )
    return UxOpsWidgetDto.from(saved)
  }

  @Transactional
  fun updateWidgetStatus(
    id: UUID,
    hospitalId: UUID,
    req: UxOpsStatusRequest,
  ): UxOpsWidgetDto {
    val status = patchStatus(req.status)
    val widget =
      widgetRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("UXOPS_WIDGET_NOT_FOUND")
    widget.status = status
    return UxOpsWidgetDto.from(widgetRepository.save(widget))
  }

  // --- Preferences ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun preferences(
    hospitalId: UUID,
    status: String?,
    userId: UUID?,
  ): List<UxOpsPreferenceDto> {
    val st = normalizeFilterStatus(status)
    return preferenceRepository
      .findByHospitalIdOrderByUpdatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { userId == null || it.userId == userId }
      .map { UxOpsPreferenceDto.from(it) }
  }

  @Transactional
  fun createPreference(
    hospitalId: UUID,
    req: UxOpsPreferenceRequest,
  ): UxOpsPreferenceDto {
    val locale =
      req.localeCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(locale)) { "UXOPS_LOCALE_INVALID" }
    val theme =
      req.theme
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "light"
    require(theme in THEMES) { "UXOPS_THEME_INVALID" }
    val density =
      req.density
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "comfortable"
    require(density in DENSITIES) { "UXOPS_DENSITY_INVALID" }
    val saved =
      preferenceRepository.save(
        UxOpsUserUiPreference(
          hospitalId = hospitalId,
          userId = req.userId,
          localeCode = locale,
          theme = theme,
          density = density,
          status = createStatus(req.status),
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "uxops.preference_saved",
        occurredAt = Instant.now(),
        source = "uxops",
        entityType = "user_ui_preference",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "preferenceId" to saved.id,
            "userId" to saved.userId,
            "localeCode" to saved.localeCode,
            "theme" to saved.theme,
            "density" to saved.density,
            "status" to saved.status,
            "location" to "UX_OPS",
          ),
      ),
    )
    return UxOpsPreferenceDto.from(saved)
  }

  @Transactional
  fun updatePreferenceStatus(
    id: UUID,
    hospitalId: UUID,
    req: UxOpsStatusRequest,
  ): UxOpsPreferenceDto {
    val status = patchStatus(req.status)
    val preference =
      preferenceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("UXOPS_PREFERENCE_NOT_FOUND")
    preference.status = status
    return UxOpsPreferenceDto.from(preferenceRepository.save(preference))
  }

  // --- Recents -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun recents(
    hospitalId: UUID,
    userId: UUID?,
  ): List<UxOpsRecentDto> =
    recentRepository
      .findByHospitalIdOrderByLastUsedAtDesc(hospitalId)
      .filter { it.status == "ACTIVE" }
      .filter { userId == null || it.userId == userId }
      .map { UxOpsRecentDto.from(it) }

  @Transactional
  fun createRecent(
    hospitalId: UUID,
    req: UxOpsRecentRequest,
  ): UxOpsRecentDto {
    val moduleId = req.moduleId?.trim().orEmpty()
    require(moduleId.isNotEmpty() && moduleId.length <= 80) { "UXOPS_MODULE_ID_INVALID" }
    val href = req.href?.trim().orEmpty()
    require(href.isNotEmpty() && href.length <= 240) { "UXOPS_ITEM_HREF_INVALID" }
    val saved =
      recentRepository.save(
        UxOpsRecentModule(
          hospitalId = hospitalId,
          userId = req.userId,
          moduleId = moduleId,
          href = href,
          lastUsedAt = req.lastUsedAt ?: Instant.now(),
          status = "ACTIVE",
        ),
      )
    return UxOpsRecentDto.from(saved)
  }

  // --- Favorites -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun favorites(
    hospitalId: UUID,
    status: String?,
    userId: UUID?,
  ): List<UxOpsFavoriteDto> {
    val st = normalizeFilterStatus(status)
    return favoriteRepository
      .findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { userId == null || it.userId == userId }
      .map { UxOpsFavoriteDto.from(it) }
  }

  @Transactional
  fun createFavorite(
    hospitalId: UUID,
    req: UxOpsFavoriteRequest,
  ): UxOpsFavoriteDto {
    val moduleId = req.moduleId?.trim().orEmpty()
    require(moduleId.isNotEmpty() && moduleId.length <= 80) { "UXOPS_MODULE_ID_INVALID" }
    val href = req.href?.trim().orEmpty()
    require(href.isNotEmpty() && href.length <= 240) { "UXOPS_ITEM_HREF_INVALID" }
    val saved =
      favoriteRepository.save(
        UxOpsFavoriteModule(
          hospitalId = hospitalId,
          userId = req.userId,
          moduleId = moduleId,
          href = href,
          position = req.position ?: 0,
          status = createStatus(req.status),
        ),
      )
    return UxOpsFavoriteDto.from(saved)
  }

  @Transactional
  fun updateFavoriteStatus(
    id: UUID,
    hospitalId: UUID,
    req: UxOpsStatusRequest,
  ): UxOpsFavoriteDto {
    val status = patchStatus(req.status)
    val favorite =
      favoriteRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("UXOPS_FAVORITE_NOT_FOUND")
    favorite.status = status
    return UxOpsFavoriteDto.from(favoriteRepository.save(favorite))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val groups = navGroupRepository.findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId)
    val items = navItemRepository.findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId)
    val homes = roleHomeRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val widgets = widgetRepository.findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId)
    val preferences = preferenceRepository.findByHospitalIdOrderByUpdatedAtDesc(hospitalId)
    val recents = recentRepository.findByHospitalIdOrderByLastUsedAtDesc(hospitalId)
    val favorites = favoriteRepository.findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId)
    return mapOf(
      "activeNavGroups" to groups.count { it.status == "ACTIVE" },
      "activeNavItems" to items.count { it.status == "ACTIVE" },
      "activeRoleHomes" to homes.count { it.status == "ACTIVE" },
      "activeWidgets" to widgets.count { it.status == "ACTIVE" },
      "activePreferences" to preferences.count { it.status == "ACTIVE" },
      "recentModules" to recents.count { it.status == "ACTIVE" },
      "activeFavorites" to favorites.count { it.status == "ACTIVE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalizeFilterStatus(status: String?): String? {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ACTIVE_STATUSES) { "UXOPS_STATUS_INVALID" }
    return st
  }

  private fun createStatus(raw: String?): String {
    val status = raw?.trim()?.uppercase()?.ifEmpty { null } ?: "ACTIVE"
    require(status in ACTIVE_STATUSES) { "UXOPS_STATUS_INVALID" }
    return status
  }

  private fun patchStatus(raw: String?): String {
    val status = raw?.trim()?.uppercase().orEmpty()
    require(status in ACTIVE_STATUSES) { "UXOPS_STATUS_INVALID" }
    return status
  }

  private fun publishNavUpdated(
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    change: String,
    code: String,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "uxops.nav_updated",
        occurredAt = Instant.now(),
        source = "uxops",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "entityType" to entityType,
            "entityId" to entityId,
            "change" to change,
            "code" to code,
            "location" to "UX_OPS",
          ),
      ),
    )
  }
}
