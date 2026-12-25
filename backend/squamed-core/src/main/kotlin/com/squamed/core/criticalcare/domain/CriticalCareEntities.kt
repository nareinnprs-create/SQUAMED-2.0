package com.squamed.core.criticalcare.domain

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "icu_flow_sheet", schema = "criticalcare")
class IcuFlowSheet(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "shift", nullable = false, length = 20) var shift: String,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
  @Column(name = "gcs") var gcs: Int? = null,
  @Column(name = "map_mmhg") var mapMmhg: Int? = null,
  @Column(name = "heart_rate") var heartRate: Int? = null,
  @Column(name = "spo2") var spo2: Int? = null,
  @Column(name = "respiratory_rate") var respiratoryRate: Int? = null,
  @Column(name = "temperature_c") var temperatureC: Double? = null,
  @Column(name = "urine_output_ml") var urineOutputMl: Double? = null,
  @Column(name = "fluid_balance_ml") var fluidBalanceMl: Double? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ventilator_record", schema = "criticalcare")
class VentilatorRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "mode", nullable = false, length = 50) var mode: String,
  @Column(name = "fio2_pct") var fio2Pct: Double? = null,
  @Column(name = "peep_cmh2o") var peepCmh2o: Double? = null,
  @Column(name = "tidal_volume_ml") var tidalVolumeMl: Int? = null,
  @Column(name = "respiratory_rate") var respiratoryRate: Int? = null,
  @Column(name = "plateau_pressure") var plateauPressure: Double? = null,
  @Column(name = "spo2") var spo2: Int? = null,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "infusion_record", schema = "criticalcare")
class CriticalInfusionRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "drug_name", nullable = false, length = 255) var drugName: String,
  @Column(name = "dose", length = 100) var dose: String? = null,
  @Column(name = "unit", length = 40) var unit: String? = null,
  @Column(name = "rate_ml_hr") var rateMlHr: Double? = null,
  @Column(name = "start_time", nullable = false) var startTime: Instant = Instant.now(),
  @Column(name = "end_time") var endTime: Instant? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "RUNNING",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "news_score", schema = "criticalcare")
class NewsScore(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "score", nullable = false) var score: Int,
  @Column(name = "risk_level", nullable = false, length = 10) var riskLevel: String,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "triggers", columnDefinition = "jsonb", nullable = false)
  var triggers: JsonNode = JsonNodeFactory.instance.arrayNode(),
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
  @Column(name = "acknowledged", nullable = false) var acknowledged: Boolean = false,
  @Column(name = "acknowledged_by") var acknowledgedBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "code_blue_event", schema = "criticalcare")
class CodeBlueEvent(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "location", nullable = false, length = 200) var location: String = "ICU",
  @Column(name = "called_at", nullable = false) var calledAt: Instant = Instant.now(),
  @Column(name = "arrived_at") var arrivedAt: Instant? = null,
  @Column(name = "rosc_at") var roscAt: Instant? = null,
  @Column(name = "outcome", nullable = false, length = 20) var outcome: String = "ONGOING",
  @Column(name = "team_lead", length = 200) var teamLead: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
