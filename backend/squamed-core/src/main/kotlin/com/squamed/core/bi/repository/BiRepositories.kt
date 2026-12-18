package com.squamed.core.bi.repository

import com.squamed.core.bi.domain.KpiSnapshot
import com.squamed.core.bi.domain.MartSync
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface MartSyncRepository : JpaRepository<MartSync, UUID> {
  fun findByHospitalId(hospitalId: UUID): MartSync?
}

interface KpiSnapshotRepository : JpaRepository<KpiSnapshot, UUID> {
  fun findByHospitalIdAndPeriodOrderByMetricAsc(
    hospitalId: UUID,
    period: String,
  ): List<KpiSnapshot>
}
