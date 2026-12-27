package com.squamed.core.a11yops.api

import com.squamed.core.a11yops.domain.A11yOpsContrastTheme
import com.squamed.core.a11yops.domain.A11yOpsFocusOrderRule
import com.squamed.core.a11yops.domain.A11yOpsIssue
import com.squamed.core.a11yops.domain.A11yOpsKeyboardShortcut
import com.squamed.core.a11yops.domain.A11yOpsPreference
import com.squamed.core.a11yops.domain.A11yOpsScreenReaderLabel
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class A11yOpsPreferenceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val fontScale: BigDecimal,
  val highContrast: Boolean,
  val reduceMotion: Boolean,
  val keyboardOnly: Boolean,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: A11yOpsPreference) =
      A11yOpsPreferenceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        fontScale = entity.fontScale,
        highContrast = entity.highContrast,
        reduceMotion = entity.reduceMotion,
        keyboardOnly = entity.keyboardOnly,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class A11yOpsPreferenceRequest(
  val userId: UUID? = null,
  val fontScale: BigDecimal? = null,
  val highContrast: Boolean? = null,
  val reduceMotion: Boolean? = null,
  val keyboardOnly: Boolean? = null,
)

data class A11yOpsIssueDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val pageRef: String,
  val ruleCode: String,
  val severity: String,
  val description: String?,
  val status: String,
  val fixedBy: UUID?,
  val fixedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: A11yOpsIssue) =
      A11yOpsIssueDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        pageRef = entity.pageRef,
        ruleCode = entity.ruleCode,
        severity = entity.severity,
        description = entity.description,
        status = entity.status,
        fixedBy = entity.fixedBy,
        fixedAt = entity.fixedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class A11yOpsIssueRequest(
  val pageRef: String? = null,
  val ruleCode: String? = null,
  val severity: String? = null,
  val description: String? = null,
)

data class A11yOpsIssueStatusRequest(
  val status: String? = null,
  val fixedBy: UUID? = null,
)

data class A11yOpsShortcutDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val shortcutCode: String,
  val keys: String,
  val actionLabel: String,
  val routePath: String?,
  val roleScope: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: A11yOpsKeyboardShortcut) =
      A11yOpsShortcutDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        shortcutCode = entity.shortcutCode,
        keys = entity.keys,
        actionLabel = entity.actionLabel,
        routePath = entity.routePath,
        roleScope = entity.roleScope,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class A11yOpsShortcutRequest(
  val shortcutCode: String? = null,
  val keys: String? = null,
  val actionLabel: String? = null,
  val routePath: String? = null,
  val roleScope: String? = null,
)

data class A11yOpsFocusRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val pageRef: String,
  val selector: String,
  val orderIndex: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: A11yOpsFocusOrderRule) =
      A11yOpsFocusRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        pageRef = entity.pageRef,
        selector = entity.selector,
        orderIndex = entity.orderIndex,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class A11yOpsFocusRuleRequest(
  val pageRef: String? = null,
  val selector: String? = null,
  val orderIndex: Int? = null,
)

data class A11yOpsScreenReaderLabelDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val pageRef: String,
  val elementSelector: String,
  val ariaLabel: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: A11yOpsScreenReaderLabel) =
      A11yOpsScreenReaderLabelDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        pageRef = entity.pageRef,
        elementSelector = entity.elementSelector,
        ariaLabel = entity.ariaLabel,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class A11yOpsScreenReaderLabelRequest(
  val pageRef: String? = null,
  val elementSelector: String? = null,
  val ariaLabel: String? = null,
)

data class A11yOpsContrastThemeDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val themeCode: String,
  val foreground: String,
  val background: String,
  val ratio: BigDecimal?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: A11yOpsContrastTheme) =
      A11yOpsContrastThemeDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        themeCode = entity.themeCode,
        foreground = entity.foreground,
        background = entity.background,
        ratio = entity.ratio,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class A11yOpsContrastThemeRequest(
  val themeCode: String? = null,
  val foreground: String? = null,
  val background: String? = null,
  val ratio: BigDecimal? = null,
)

data class A11yOpsStatusRequest(
  val status: String? = null,
)
