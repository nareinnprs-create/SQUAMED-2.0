package com.squamed.core.bi.repository

import com.squamed.core.bi.domain.BoardPack
import com.squamed.core.bi.domain.ExportRun
import com.squamed.core.bi.domain.ExportSchedule
import org.springframework.data.jpa.repository.JpaRepository
import java.time.Instant
import java.util.UUID

interface ExportScheduleRepository : JpaRepository<ExportSchedule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ExportSchedule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ExportSchedule?

  fun findByEnabledTrueAndNextRunAtBefore(now: Instant): List<ExportSchedule>
}

interface ExportRunRepository : JpaRepository<ExportRun, UUID> {
  fun findByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): List<ExportRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ExportRun?
}

interface BoardPackRepository : JpaRepository<BoardPack, UUID> {
  fun findByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): List<BoardPack>

  fun findByHospitalIdAndPeriodOrderByGeneratedAtDesc(
    hospitalId: UUID,
    period: String,
  ): List<BoardPack>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BoardPack?
}
