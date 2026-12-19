package com.squamed.core.bi.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

// E3: scheduled BI exports.
@Entity
@Table(name = "export_schedule", schema = "bi")
class ExportSchedule(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "name", nullable = false, length = 160) var name: String,
  @Column(name = "export_type", nullable = false, length = 40) var exportType: String = "KPI_CSV",
  @Column(name = "period", length = 7) var period: String? = null,
  @Column(name = "cadence", nullable = false, length = 20) var cadence: String = "MONTHLY",
  @Column(name = "recipients", length = 500) var recipients: String? = null,
  @Column(name = "enabled", nullable = false) var enabled: Boolean = true,
  @Column(name = "last_run_at") var lastRunAt: Instant? = null,
  @Column(name = "next_run_at") var nextRunAt: Instant? = null,
) : BaseEntity()

// E3: one generated export payload.
@Entity
@Table(name = "export_run", schema = "bi")
class ExportRun(
  @Column(name = "schedule_id") var scheduleId: UUID? = null,
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "export_type", nullable = false, length = 40) var exportType: String,
  @Column(name = "period", length = 7) var period: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "COMPLETED",
  @Column(name = "row_count", nullable = false) var rowCount: Int = 0,
  @Column(name = "content", columnDefinition = "TEXT") var content: String? = null,
  @Column(name = "generated_at", nullable = false) var generatedAt: Instant = Instant.now(),
) : BaseEntity()

// E3: persisted board pack snapshot.
@Entity
@Table(name = "board_pack", schema = "bi")
class BoardPack(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "period", nullable = false, length = 7) var period: String,
  @Column(name = "title", nullable = false, length = 200) var title: String,
  @Column(name = "html", nullable = false, columnDefinition = "TEXT") var html: String,
  @Column(name = "generated_by") var generatedBy: UUID? = null,
  @Column(name = "generated_at", nullable = false) var generatedAt: Instant = Instant.now(),
) : BaseEntity()
