package com.squamed.core.finance.repository

import com.squamed.core.finance.domain.AccountingAdapterConfig
import com.squamed.core.finance.domain.StatutorySubmission
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AccountingAdapterConfigRepository : JpaRepository<AccountingAdapterConfig, UUID> {
  fun findByHospitalIdAndProvider(
    hospitalId: UUID,
    provider: String,
  ): AccountingAdapterConfig?

  fun findByHospitalIdOrderByProviderAsc(hospitalId: UUID): List<AccountingAdapterConfig>
}

interface StatutorySubmissionRepository : JpaRepository<StatutorySubmission, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StatutorySubmission?

  fun findByHospitalIdOrderBySubmittedAtDesc(hospitalId: UUID): List<StatutorySubmission>

  fun findByHospitalIdAndSubmissionTypeOrderBySubmittedAtDesc(
    hospitalId: UUID,
    submissionType: String,
  ): List<StatutorySubmission>
}
