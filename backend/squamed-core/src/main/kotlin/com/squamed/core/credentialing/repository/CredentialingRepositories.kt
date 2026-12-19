package com.squamed.core.credentialing.repository

import com.squamed.core.credentialing.domain.CredentialingEnforcementLog
import com.squamed.core.credentialing.domain.CredentialingPolicy
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface CredentialingPolicyRepository : JpaRepository<CredentialingPolicy, UUID> {
  fun findByHospitalId(hospitalId: UUID): CredentialingPolicy?
}

interface CredentialingEnforcementLogRepository : JpaRepository<CredentialingEnforcementLog, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<CredentialingEnforcementLog>
}
