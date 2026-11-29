package com.squamed.core.platform.repository

import com.squamed.core.platform.domain.PlatformLicense
import com.squamed.core.platform.domain.PlatformSetting
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PlatformSettingRepository : JpaRepository<PlatformSetting, UUID> {
  fun findBySettingKey(settingKey: String): PlatformSetting?
}

interface PlatformLicenseRepository : JpaRepository<PlatformLicense, UUID> {
  fun findFirstByOrderByCreatedAtDesc(): PlatformLicense?
}
