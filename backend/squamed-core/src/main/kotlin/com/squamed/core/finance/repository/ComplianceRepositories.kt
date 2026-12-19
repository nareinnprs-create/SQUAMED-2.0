package com.squamed.core.finance.repository

import com.squamed.core.finance.domain.AccountingExport
import com.squamed.core.finance.domain.TdsRecord
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AccountingExportRepository : JpaRepository<AccountingExport, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AccountingExport?

  fun findByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): List<AccountingExport>

  fun findByHospitalIdAndPeriodOrderByGeneratedAtDesc(
    hospitalId: UUID,
    period: String,
  ): List<AccountingExport>
}

interface TdsRecordRepository : JpaRepository<TdsRecord, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TdsRecord?

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<TdsRecord>

  fun findByHospitalIdAndPeriodOrderByCreatedAtDesc(
    hospitalId: UUID,
    period: String,
  ): List<TdsRecord>
}
