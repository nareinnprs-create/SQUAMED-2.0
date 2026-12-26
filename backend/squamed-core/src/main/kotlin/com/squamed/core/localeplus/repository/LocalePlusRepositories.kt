package com.squamed.core.localeplus.repository

import com.squamed.core.localeplus.domain.LocalePlusA11yFix
import com.squamed.core.localeplus.domain.LocalePlusA11yRule
import com.squamed.core.localeplus.domain.LocalePlusLanguagePreference
import com.squamed.core.localeplus.domain.LocalePlusLocaleRegistry
import com.squamed.core.localeplus.domain.LocalePlusLowLiteracyAsset
import com.squamed.core.localeplus.domain.LocalePlusTranslationBundle
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface LocalePlusLocaleRegistryRepository : JpaRepository<LocalePlusLocaleRegistry, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LocalePlusLocaleRegistry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LocalePlusLocaleRegistry?

  fun findByHospitalIdAndLocaleCode(
    hospitalId: UUID,
    localeCode: String,
  ): LocalePlusLocaleRegistry?
}

interface LocalePlusTranslationBundleRepository : JpaRepository<LocalePlusTranslationBundle, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LocalePlusTranslationBundle>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LocalePlusTranslationBundle?
}

interface LocalePlusA11yRuleRepository : JpaRepository<LocalePlusA11yRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LocalePlusA11yRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LocalePlusA11yRule?
}

interface LocalePlusA11yFixRepository : JpaRepository<LocalePlusA11yFix, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LocalePlusA11yFix>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LocalePlusA11yFix?
}

interface LocalePlusLowLiteracyAssetRepository : JpaRepository<LocalePlusLowLiteracyAsset, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LocalePlusLowLiteracyAsset>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LocalePlusLowLiteracyAsset?
}

interface LocalePlusLanguagePreferenceRepository : JpaRepository<LocalePlusLanguagePreference, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LocalePlusLanguagePreference>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LocalePlusLanguagePreference?
}
