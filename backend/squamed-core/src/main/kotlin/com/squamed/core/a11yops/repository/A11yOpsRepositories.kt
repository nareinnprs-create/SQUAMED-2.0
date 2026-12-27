package com.squamed.core.a11yops.repository

import com.squamed.core.a11yops.domain.A11yOpsContrastTheme
import com.squamed.core.a11yops.domain.A11yOpsFocusOrderRule
import com.squamed.core.a11yops.domain.A11yOpsIssue
import com.squamed.core.a11yops.domain.A11yOpsKeyboardShortcut
import com.squamed.core.a11yops.domain.A11yOpsPreference
import com.squamed.core.a11yops.domain.A11yOpsScreenReaderLabel
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface A11yOpsPreferenceRepository : JpaRepository<A11yOpsPreference, UUID> {
  fun findByHospitalIdOrderByUpdatedAtDesc(hospitalId: UUID): List<A11yOpsPreference>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): A11yOpsPreference?

  fun findFirstByHospitalIdAndUserIdOrderByUpdatedAtDesc(
    hospitalId: UUID,
    userId: UUID,
  ): A11yOpsPreference?
}

interface A11yOpsIssueRepository : JpaRepository<A11yOpsIssue, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<A11yOpsIssue>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): A11yOpsIssue?
}

interface A11yOpsKeyboardShortcutRepository : JpaRepository<A11yOpsKeyboardShortcut, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<A11yOpsKeyboardShortcut>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): A11yOpsKeyboardShortcut?
}

interface A11yOpsFocusOrderRuleRepository : JpaRepository<A11yOpsFocusOrderRule, UUID> {
  fun findByHospitalIdOrderByPageRefAscOrderIndexAsc(hospitalId: UUID): List<A11yOpsFocusOrderRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): A11yOpsFocusOrderRule?
}

interface A11yOpsScreenReaderLabelRepository : JpaRepository<A11yOpsScreenReaderLabel, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<A11yOpsScreenReaderLabel>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): A11yOpsScreenReaderLabel?
}

interface A11yOpsContrastThemeRepository : JpaRepository<A11yOpsContrastTheme, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<A11yOpsContrastTheme>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): A11yOpsContrastTheme?
}
