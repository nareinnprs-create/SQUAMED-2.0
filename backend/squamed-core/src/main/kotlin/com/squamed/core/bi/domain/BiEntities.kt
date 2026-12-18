package com.squamed.core.bi.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "mart_sync", schema = "bi")
class MartSync(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "last_event_at") var lastEventAt: Instant? = null,
  @Column(name = "last_synced_at") var lastSyncedAt: Instant? = null,
  @Column(name = "events_synced", nullable = false) var eventsSynced: Long = 0,
  @Column(name = "status", nullable = false, length = 20) var status: String = "NEVER",
) : BaseEntity()

@Entity
@Table(name = "kpi_snapshot", schema = "bi")
class KpiSnapshot(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "period", nullable = false, length = 7) var period: String,
  @Column(name = "metric", nullable = false, length = 60) var metric: String,
  @Column(name = "value", nullable = false, precision = 18, scale = 2) var value: BigDecimal,
  @Column(name = "generated_at", nullable = false) var generatedAt: Instant = Instant.now(),
) : BaseEntity()
