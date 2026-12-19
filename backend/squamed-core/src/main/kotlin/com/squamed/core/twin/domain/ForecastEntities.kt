package com.squamed.core.twin.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

// E3: operational twin forecast run (beds, ED, theatre over a horizon).
@Entity
@Table(name = "forecast_run", schema = "twin")
class ForecastRun(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "horizon_hours", nullable = false) var horizonHours: Int = 24,
  @Column(name = "generated_at", nullable = false) var generatedAt: Instant = Instant.now(),
  @Column(name = "summary", columnDefinition = "TEXT") var summary: String? = null,
  @Column(name = "forecast_json", nullable = false, columnDefinition = "TEXT") var forecastJson: String,
  @Column(name = "basis_json", columnDefinition = "TEXT") var basisJson: String? = null,
) : BaseEntity()
