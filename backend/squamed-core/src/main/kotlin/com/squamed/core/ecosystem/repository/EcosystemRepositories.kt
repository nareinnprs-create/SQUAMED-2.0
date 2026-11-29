package com.squamed.core.ecosystem.repository

import com.squamed.core.ecosystem.domain.ApiCredential
import com.squamed.core.ecosystem.domain.AppRegistration
import com.squamed.core.ecosystem.domain.DeveloperAccount
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DeveloperAccountRepository : JpaRepository<DeveloperAccount, UUID> {
  fun findByEmailIgnoreCase(email: String): DeveloperAccount?

  fun findAllByOrderByCreatedAtDesc(): List<DeveloperAccount>
}

interface AppRegistrationRepository : JpaRepository<AppRegistration, UUID> {
  fun findByDeveloperIdOrderByCreatedAtDesc(developerId: UUID): List<AppRegistration>

  fun findAllByOrderByCreatedAtDesc(): List<AppRegistration>
}

interface ApiCredentialRepository : JpaRepository<ApiCredential, UUID> {
  fun findByKeyPrefix(keyPrefix: String): ApiCredential?

  fun findByAppIdOrderByCreatedAtDesc(appId: UUID): List<ApiCredential>
}
