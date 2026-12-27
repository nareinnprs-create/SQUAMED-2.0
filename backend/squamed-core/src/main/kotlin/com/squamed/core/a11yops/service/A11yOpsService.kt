package com.squamed.core.a11yops.service

import com.squamed.core.a11yops.api.A11yOpsContrastThemeDto
import com.squamed.core.a11yops.api.A11yOpsContrastThemeRequest
import com.squamed.core.a11yops.api.A11yOpsFocusRuleDto
import com.squamed.core.a11yops.api.A11yOpsFocusRuleRequest
import com.squamed.core.a11yops.api.A11yOpsIssueDto
import com.squamed.core.a11yops.api.A11yOpsIssueRequest
import com.squamed.core.a11yops.api.A11yOpsIssueStatusRequest
import com.squamed.core.a11yops.api.A11yOpsPreferenceDto
import com.squamed.core.a11yops.api.A11yOpsPreferenceRequest
import com.squamed.core.a11yops.api.A11yOpsScreenReaderLabelDto
import com.squamed.core.a11yops.api.A11yOpsScreenReaderLabelRequest
import com.squamed.core.a11yops.api.A11yOpsShortcutDto
import com.squamed.core.a11yops.api.A11yOpsShortcutRequest
import com.squamed.core.a11yops.api.A11yOpsStatusRequest
import com.squamed.core.a11yops.domain.A11yOpsContrastTheme
import com.squamed.core.a11yops.domain.A11yOpsFocusOrderRule
import com.squamed.core.a11yops.domain.A11yOpsIssue
import com.squamed.core.a11yops.domain.A11yOpsKeyboardShortcut
import com.squamed.core.a11yops.domain.A11yOpsPreference
import com.squamed.core.a11yops.domain.A11yOpsScreenReaderLabel
import com.squamed.core.a11yops.repository.A11yOpsContrastThemeRepository
import com.squamed.core.a11yops.repository.A11yOpsFocusOrderRuleRepository
import com.squamed.core.a11yops.repository.A11yOpsIssueRepository
import com.squamed.core.a11yops.repository.A11yOpsKeyboardShortcutRepository
import com.squamed.core.a11yops.repository.A11yOpsPreferenceRepository
import com.squamed.core.a11yops.repository.A11yOpsScreenReaderLabelRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class A11yOpsService(
  private val preferenceRepository: A11yOpsPreferenceRepository,
  private val issueRepository: A11yOpsIssueRepository,
  private val shortcutRepository: A11yOpsKeyboardShortcutRepository,
  private val focusRuleRepository: A11yOpsFocusOrderRuleRepository,
  private val screenReaderLabelRepository: A11yOpsScreenReaderLabelRepository,
  private val contrastThemeRepository: A11yOpsContrastThemeRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val PREFERENCE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val ISSUE_STATUSES = setOf("OPEN", "FIXED", "VERIFIED")
    val ISSUE_SEVERITIES = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
    val ACTIVE_STATUSES = setOf("ACTIVE", "INACTIVE")
    private val MAX_FONT_SCALE = BigDecimal("5.00")
  }

  // --- Preferences ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun preferences(
    hospitalId: UUID,
    userId: UUID?,
    status: String?,
  ): List<A11yOpsPreferenceDto> {
    val st = normalize(status)
    if (st != null) require(st in PREFERENCE_STATUSES) { "A11YOPS_PREFERENCE_STATUS_INVALID" }
    return preferenceRepository
      .findByHospitalIdOrderByUpdatedAtDesc(hospitalId)
      .filter { userId == null || it.userId == userId }
      .filter { st == null || it.status == st }
      .map { A11yOpsPreferenceDto.from(it) }
  }

  @Transactional
  fun savePreference(
    hospitalId: UUID,
    req: A11yOpsPreferenceRequest,
  ): A11yOpsPreferenceDto {
    val existing =
      req.userId?.let { preferenceRepository.findFirstByHospitalIdAndUserIdOrderByUpdatedAtDesc(hospitalId, it) }
    val pref = existing ?: A11yOpsPreference(hospitalId = hospitalId, userId = req.userId)
    req.fontScale?.let {
      require(it > BigDecimal.ZERO && it <= MAX_FONT_SCALE) { "A11YOPS_FONT_SCALE_INVALID" }
      pref.fontScale = it
    }
    req.highContrast?.let { pref.highContrast = it }
    req.reduceMotion?.let { pref.reduceMotion = it }
    req.keyboardOnly?.let { pref.keyboardOnly = it }
    val saved = preferenceRepository.save(pref)
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "a11yops.preference_saved",
        occurredAt = Instant.now(),
        source = "a11yops",
        entityType = "a11y_preference",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "preferenceId" to saved.id,
            "userId" to saved.userId,
            "fontScale" to saved.fontScale,
            "highContrast" to saved.highContrast,
            "reduceMotion" to saved.reduceMotion,
            "keyboardOnly" to saved.keyboardOnly,
            "status" to saved.status,
            "location" to "ACCESSIBILITY_OPS",
          ),
      ),
    )
    return A11yOpsPreferenceDto.from(saved)
  }

  @Transactional
  fun updatePreferenceStatus(
    id: UUID,
    hospitalId: UUID,
    req: A11yOpsStatusRequest,
  ): A11yOpsPreferenceDto {
    val status = normalize(req.status).orEmpty()
    require(status in PREFERENCE_STATUSES) { "A11YOPS_PREFERENCE_STATUS_INVALID" }
    val pref =
      preferenceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("A11YOPS_PREFERENCE_NOT_FOUND")
    pref.status = status
    return A11yOpsPreferenceDto.from(preferenceRepository.save(pref))
  }

  // --- Issues --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun issues(
    hospitalId: UUID,
    status: String?,
    pageRef: String?,
    severity: String?,
  ): List<A11yOpsIssueDto> {
    val st = normalize(status)
    if (st != null) require(st in ISSUE_STATUSES) { "A11YOPS_ISSUE_STATUS_INVALID" }
    val sev = normalize(severity)
    if (sev != null) require(sev in ISSUE_SEVERITIES) { "A11YOPS_ISSUE_SEVERITY_INVALID" }
    val page = normalize(pageRef)
    return issueRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { page == null || it.pageRef == page }
      .filter { sev == null || it.severity == sev }
      .map { A11yOpsIssueDto.from(it) }
  }

  @Transactional
  fun createIssue(
    hospitalId: UUID,
    req: A11yOpsIssueRequest,
  ): A11yOpsIssueDto {
    val pageRef = req.pageRef?.trim().orEmpty()
    require(pageRef.isNotEmpty() && pageRef.length <= 200) { "A11YOPS_ISSUE_PAGE_REF_INVALID" }
    val ruleCode =
      req.ruleCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(ruleCode.isNotEmpty() && ruleCode.length <= 60) { "A11YOPS_ISSUE_RULE_CODE_INVALID" }
    val severity = normalize(req.severity) ?: "MEDIUM"
    require(severity in ISSUE_SEVERITIES) { "A11YOPS_ISSUE_SEVERITY_INVALID" }
    val saved =
      issueRepository.save(
        A11yOpsIssue(
          hospitalId = hospitalId,
          pageRef = pageRef,
          ruleCode = ruleCode,
          severity = severity,
          description = req.description?.trim()?.ifEmpty { null },
          status = "OPEN",
        ),
      )
    return A11yOpsIssueDto.from(saved)
  }

  @Transactional
  fun updateIssueStatus(
    id: UUID,
    hospitalId: UUID,
    req: A11yOpsIssueStatusRequest,
  ): A11yOpsIssueDto {
    val status = normalize(req.status).orEmpty()
    require(status in ISSUE_STATUSES) { "A11YOPS_ISSUE_STATUS_INVALID" }
    val issue =
      issueRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("A11YOPS_ISSUE_NOT_FOUND")
    val wasFixed = issue.status == "FIXED"
    val now = Instant.now()
    issue.status = status
    when (status) {
      "FIXED" -> {
        issue.fixedBy = req.fixedBy ?: issue.fixedBy
        issue.fixedAt = issue.fixedAt ?: now
      }

      "VERIFIED" -> {
        issue.fixedBy = req.fixedBy ?: issue.fixedBy
        issue.fixedAt = issue.fixedAt ?: now
      }

      "OPEN" -> {
        issue.fixedBy = null
        issue.fixedAt = null
      }
    }
    val saved = issueRepository.save(issue)
    if (status == "FIXED" && !wasFixed) publishIssueFixed(saved)
    return A11yOpsIssueDto.from(saved)
  }

  private fun publishIssueFixed(issue: A11yOpsIssue) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "a11yops.issue_fixed",
        occurredAt = Instant.now(),
        source = "a11yops",
        entityType = "a11y_issue",
        entityId = issue.id,
        hospitalId = issue.hospitalId,
        payload =
          mapOf(
            "issueId" to issue.id,
            "pageRef" to issue.pageRef,
            "ruleCode" to issue.ruleCode,
            "severity" to issue.severity,
            "status" to issue.status,
            "fixedBy" to issue.fixedBy,
            "location" to "ACCESSIBILITY_OPS",
          ),
      ),
    )
  }

  // --- Keyboard shortcuts --------------------------------------------------
  @Transactional(readOnly = true)
  fun shortcuts(
    hospitalId: UUID,
    status: String?,
    roleScope: String?,
  ): List<A11yOpsShortcutDto> {
    val st = normalize(status)
    if (st != null) require(st in ACTIVE_STATUSES) { "A11YOPS_SHORTCUT_STATUS_INVALID" }
    val role = normalize(roleScope)
    return shortcutRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { role == null || it.roleScope?.equals(role, ignoreCase = true) == true }
      .map { A11yOpsShortcutDto.from(it) }
  }

  @Transactional
  fun createShortcut(
    hospitalId: UUID,
    req: A11yOpsShortcutRequest,
  ): A11yOpsShortcutDto {
    val code =
      req.shortcutCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "A11YOPS_SHORTCUT_CODE_INVALID" }
    val keys = req.keys?.trim().orEmpty()
    require(keys.isNotEmpty() && keys.length <= 80) { "A11YOPS_SHORTCUT_KEYS_INVALID" }
    val actionLabel = req.actionLabel?.trim().orEmpty()
    require(actionLabel.isNotEmpty() && actionLabel.length <= 160) { "A11YOPS_SHORTCUT_ACTION_INVALID" }
    val saved =
      shortcutRepository.save(
        A11yOpsKeyboardShortcut(
          hospitalId = hospitalId,
          shortcutCode = code,
          keys = keys,
          actionLabel = actionLabel,
          routePath =
            req.routePath
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          roleScope =
            req.roleScope
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = "ACTIVE",
        ),
      )
    return A11yOpsShortcutDto.from(saved)
  }

  @Transactional
  fun updateShortcutStatus(
    id: UUID,
    hospitalId: UUID,
    req: A11yOpsStatusRequest,
  ): A11yOpsShortcutDto {
    val status = normalize(req.status).orEmpty()
    require(status in ACTIVE_STATUSES) { "A11YOPS_SHORTCUT_STATUS_INVALID" }
    val shortcut =
      shortcutRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("A11YOPS_SHORTCUT_NOT_FOUND")
    shortcut.status = status
    return A11yOpsShortcutDto.from(shortcutRepository.save(shortcut))
  }

  // --- Focus order rules ---------------------------------------------------
  @Transactional(readOnly = true)
  fun focusRules(
    hospitalId: UUID,
    pageRef: String?,
    status: String?,
  ): List<A11yOpsFocusRuleDto> {
    val st = normalize(status)
    if (st != null) require(st in ACTIVE_STATUSES) { "A11YOPS_FOCUS_RULE_STATUS_INVALID" }
    val page = normalize(pageRef)
    return focusRuleRepository
      .findByHospitalIdOrderByPageRefAscOrderIndexAsc(hospitalId)
      .filter { page == null || it.pageRef == page }
      .filter { st == null || it.status == st }
      .map { A11yOpsFocusRuleDto.from(it) }
  }

  @Transactional
  fun createFocusRule(
    hospitalId: UUID,
    req: A11yOpsFocusRuleRequest,
  ): A11yOpsFocusRuleDto {
    val pageRef = req.pageRef?.trim().orEmpty()
    require(pageRef.isNotEmpty() && pageRef.length <= 200) { "A11YOPS_FOCUS_RULE_PAGE_REF_INVALID" }
    val selector = req.selector?.trim().orEmpty()
    require(selector.isNotEmpty() && selector.length <= 300) { "A11YOPS_FOCUS_RULE_SELECTOR_INVALID" }
    val orderIndex = req.orderIndex ?: throw IllegalArgumentException("A11YOPS_FOCUS_RULE_ORDER_REQUIRED")
    require(orderIndex >= 0) { "A11YOPS_FOCUS_RULE_ORDER_INVALID" }
    val saved =
      focusRuleRepository.save(
        A11yOpsFocusOrderRule(
          hospitalId = hospitalId,
          pageRef = pageRef,
          selector = selector,
          orderIndex = orderIndex,
          status = "ACTIVE",
        ),
      )
    return A11yOpsFocusRuleDto.from(saved)
  }

  @Transactional
  fun updateFocusRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: A11yOpsStatusRequest,
  ): A11yOpsFocusRuleDto {
    val status = normalize(req.status).orEmpty()
    require(status in ACTIVE_STATUSES) { "A11YOPS_FOCUS_RULE_STATUS_INVALID" }
    val rule =
      focusRuleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("A11YOPS_FOCUS_RULE_NOT_FOUND")
    rule.status = status
    return A11yOpsFocusRuleDto.from(focusRuleRepository.save(rule))
  }

  // --- Screen reader labels ------------------------------------------------
  @Transactional(readOnly = true)
  fun screenReaderLabels(
    hospitalId: UUID,
    pageRef: String?,
    status: String?,
  ): List<A11yOpsScreenReaderLabelDto> {
    val st = normalize(status)
    if (st != null) require(st in ACTIVE_STATUSES) { "A11YOPS_SR_LABEL_STATUS_INVALID" }
    val page = normalize(pageRef)
    return screenReaderLabelRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { page == null || it.pageRef == page }
      .filter { st == null || it.status == st }
      .map { A11yOpsScreenReaderLabelDto.from(it) }
  }

  @Transactional
  fun createScreenReaderLabel(
    hospitalId: UUID,
    req: A11yOpsScreenReaderLabelRequest,
  ): A11yOpsScreenReaderLabelDto {
    val pageRef = req.pageRef?.trim().orEmpty()
    require(pageRef.isNotEmpty() && pageRef.length <= 200) { "A11YOPS_SR_LABEL_PAGE_REF_INVALID" }
    val selector = req.elementSelector?.trim().orEmpty()
    require(selector.isNotEmpty() && selector.length <= 300) { "A11YOPS_SR_LABEL_SELECTOR_INVALID" }
    val ariaLabel = req.ariaLabel?.trim().orEmpty()
    require(ariaLabel.isNotEmpty() && ariaLabel.length <= 300) { "A11YOPS_SR_LABEL_ARIA_INVALID" }
    val saved =
      screenReaderLabelRepository.save(
        A11yOpsScreenReaderLabel(
          hospitalId = hospitalId,
          pageRef = pageRef,
          elementSelector = selector,
          ariaLabel = ariaLabel,
          status = "ACTIVE",
        ),
      )
    return A11yOpsScreenReaderLabelDto.from(saved)
  }

  @Transactional
  fun updateScreenReaderLabelStatus(
    id: UUID,
    hospitalId: UUID,
    req: A11yOpsStatusRequest,
  ): A11yOpsScreenReaderLabelDto {
    val status = normalize(req.status).orEmpty()
    require(status in ACTIVE_STATUSES) { "A11YOPS_SR_LABEL_STATUS_INVALID" }
    val label =
      screenReaderLabelRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("A11YOPS_SR_LABEL_NOT_FOUND")
    label.status = status
    return A11yOpsScreenReaderLabelDto.from(screenReaderLabelRepository.save(label))
  }

  // --- Contrast themes -----------------------------------------------------
  @Transactional(readOnly = true)
  fun contrastThemes(
    hospitalId: UUID,
    status: String?,
  ): List<A11yOpsContrastThemeDto> {
    val st = normalize(status)
    if (st != null) require(st in ACTIVE_STATUSES) { "A11YOPS_THEME_STATUS_INVALID" }
    return contrastThemeRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { A11yOpsContrastThemeDto.from(it) }
  }

  @Transactional
  fun createContrastTheme(
    hospitalId: UUID,
    req: A11yOpsContrastThemeRequest,
  ): A11yOpsContrastThemeDto {
    val code =
      req.themeCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "A11YOPS_THEME_CODE_INVALID" }
    val foreground = req.foreground?.trim().orEmpty()
    require(foreground.isNotEmpty() && foreground.length <= 20) { "A11YOPS_THEME_FOREGROUND_INVALID" }
    val background = req.background?.trim().orEmpty()
    require(background.isNotEmpty() && background.length <= 20) { "A11YOPS_THEME_BACKGROUND_INVALID" }
    req.ratio?.let { require(it >= BigDecimal.ZERO) { "A11YOPS_THEME_RATIO_INVALID" } }
    val saved =
      contrastThemeRepository.save(
        A11yOpsContrastTheme(
          hospitalId = hospitalId,
          themeCode = code,
          foreground = foreground,
          background = background,
          ratio = req.ratio,
          status = "ACTIVE",
        ),
      )
    return A11yOpsContrastThemeDto.from(saved)
  }

  @Transactional
  fun updateContrastThemeStatus(
    id: UUID,
    hospitalId: UUID,
    req: A11yOpsStatusRequest,
  ): A11yOpsContrastThemeDto {
    val status = normalize(req.status).orEmpty()
    require(status in ACTIVE_STATUSES) { "A11YOPS_THEME_STATUS_INVALID" }
    val theme =
      contrastThemeRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("A11YOPS_THEME_NOT_FOUND")
    theme.status = status
    return A11yOpsContrastThemeDto.from(contrastThemeRepository.save(theme))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val preferences = preferenceRepository.findByHospitalIdOrderByUpdatedAtDesc(hospitalId)
    val issues = issueRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val shortcuts = shortcutRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val focusRules = focusRuleRepository.findByHospitalIdOrderByPageRefAscOrderIndexAsc(hospitalId)
    val labels = screenReaderLabelRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val themes = contrastThemeRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activePreferences" to preferences.count { it.status == "ACTIVE" },
      "openIssues" to issues.count { it.status == "OPEN" },
      "fixedIssues" to issues.count { it.status == "FIXED" },
      "verifiedIssues" to issues.count { it.status == "VERIFIED" },
      "activeShortcuts" to shortcuts.count { it.status == "ACTIVE" },
      "activeFocusRules" to focusRules.count { it.status == "ACTIVE" },
      "activeSrLabels" to labels.count { it.status == "ACTIVE" },
      "activeThemes" to themes.count { it.status == "ACTIVE" },
    )
  }

  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }
}
