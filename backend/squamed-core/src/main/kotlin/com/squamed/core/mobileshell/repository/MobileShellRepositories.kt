package com.squamed.core.mobileshell.repository

import com.squamed.core.mobileshell.domain.MobileShellAppConfig
import com.squamed.core.mobileshell.domain.MobileShellInstallPrompt
import com.squamed.core.mobileshell.domain.MobileShellNavItem
import com.squamed.core.mobileshell.domain.MobileShellOfflineCacheManifest
import com.squamed.core.mobileshell.domain.MobileShellPushRegistration
import com.squamed.core.mobileshell.domain.MobileShellTheme
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface MobileShellAppConfigRepository : JpaRepository<MobileShellAppConfig, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MobileShellAppConfig>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileShellAppConfig?
}

interface MobileShellNavItemRepository : JpaRepository<MobileShellNavItem, UUID> {
  fun findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId: UUID): List<MobileShellNavItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileShellNavItem?
}

interface MobileShellOfflineCacheManifestRepository : JpaRepository<MobileShellOfflineCacheManifest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MobileShellOfflineCacheManifest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileShellOfflineCacheManifest?
}

interface MobileShellInstallPromptRepository : JpaRepository<MobileShellInstallPrompt, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MobileShellInstallPrompt>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileShellInstallPrompt?
}

interface MobileShellPushRegistrationRepository : JpaRepository<MobileShellPushRegistration, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MobileShellPushRegistration>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileShellPushRegistration?
}

interface MobileShellThemeRepository : JpaRepository<MobileShellTheme, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MobileShellTheme>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileShellTheme?
}
