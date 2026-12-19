package com.squamed.core.laboratory.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "calibration_record", schema = "laboratory")
class LabCalibrationRecord(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "instrument", nullable = false, length = 120)
  var instrument: String,
  @Column(name = "test_code", nullable = false, length = 50)
  var testCode: String,
  @Column(name = "calibration_type", nullable = false, length = 40)
  var calibrationType: String = "ROUTINE",
  @Column(name = "standard_lot", length = 80)
  var standardLot: String? = null,
  @Column(name = "expected_value")
  var expectedValue: BigDecimal? = null,
  @Column(name = "measured_value")
  var measuredValue: BigDecimal? = null,
  @Column(name = "unit", length = 30)
  var unit: String? = null,
  @Column(name = "acceptance_limit_pct", nullable = false)
  var acceptanceLimitPct: Double = 2.0,
  @Column(name = "deviation_pct")
  var deviationPct: Double? = null,
  /** PASS | FAIL */
  @Column(name = "result", nullable = false, length = 10)
  var result: String,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
  @Column(name = "performed_by")
  var performedBy: UUID? = null,
  @Column(name = "performed_at", nullable = false)
  var performedAt: Instant = Instant.now(),
  @Column(name = "next_due_at")
  var nextDueAt: Instant? = null,
) : BaseEntity()
