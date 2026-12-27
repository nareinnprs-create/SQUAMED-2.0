package com.squamed.core.a11yops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "a11y_preference", schema = "a11yops")
class A11yOpsPreference(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "font_scale", nullable = false, precision = 4, scale = 2)
  var fontScale: BigDecimal = BigDecimal("1.00"),
  @Column(name = "high_contrast", nullable = false)
  var highContrast: Boolean = false,
  @Column(name = "reduce_motion", nullable = false)
  var reduceMotion: Boolean = false,
  @Column(name = "keyboard_only", nullable = false)
  var keyboardOnly: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "a11y_issue", schema = "a11yops")
class A11yOpsIssue(
  hospitalId: UUID,
  @Column(name = "page_ref", nullable = false, length = 200)
  var pageRef: String,
  @Column(name = "rule_code", nullable = false, length = 60)
  var ruleCode: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String = "MEDIUM",
  @Column(name = "description", columnDefinition = "text")
  var description: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "fixed_by")
  var fixedBy: UUID? = null,
  @Column(name = "fixed_at")
  var fixedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "keyboard_shortcut", schema = "a11yops")
class A11yOpsKeyboardShortcut(
  hospitalId: UUID,
  @Column(name = "shortcut_code", nullable = false, length = 80)
  var shortcutCode: String,
  @Column(name = "keys", nullable = false, length = 80)
  var keys: String,
  @Column(name = "action_label", nullable = false, length = 160)
  var actionLabel: String,
  @Column(name = "route_path", length = 200)
  var routePath: String? = null,
  @Column(name = "role_scope", length = 120)
  var roleScope: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "focus_order_rule", schema = "a11yops")
class A11yOpsFocusOrderRule(
  hospitalId: UUID,
  @Column(name = "page_ref", nullable = false, length = 200)
  var pageRef: String,
  @Column(name = "selector", nullable = false, length = 300)
  var selector: String,
  @Column(name = "order_index", nullable = false)
  var orderIndex: Int,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "screen_reader_label", schema = "a11yops")
class A11yOpsScreenReaderLabel(
  hospitalId: UUID,
  @Column(name = "page_ref", nullable = false, length = 200)
  var pageRef: String,
  @Column(name = "element_selector", nullable = false, length = 300)
  var elementSelector: String,
  @Column(name = "aria_label", nullable = false, length = 300)
  var ariaLabel: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "contrast_theme", schema = "a11yops")
class A11yOpsContrastTheme(
  hospitalId: UUID,
  @Column(name = "theme_code", nullable = false, length = 80)
  var themeCode: String,
  @Column(name = "foreground", nullable = false, length = 20)
  var foreground: String,
  @Column(name = "background", nullable = false, length = 20)
  var background: String,
  @Column(name = "ratio", precision = 4, scale = 2)
  var ratio: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
