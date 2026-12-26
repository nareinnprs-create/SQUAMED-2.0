package com.squamed.core.icuops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "hdu_flow_sheet", schema = "icuops")
class IcuOpsHduFlowSheet(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "shift", length = 20)
  var shift: String? = null,
  @Column(name = "gcs")
  var gcs: Int? = null,
  @Column(name = "map_mmhg")
  var mapMmhg: Int? = null,
  @Column(name = "urine_ml")
  var urineMl: Int? = null,
  @Column(name = "fluid_balance_ml")
  var fluidBalanceMl: Int? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "recorded_by")
  var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "vent_weaning", schema = "icuops")
class IcuOpsVentWeaning(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "mode", nullable = false, length = 40)
  var mode: String,
  @Column(name = "fio2_pct")
  var fio2Pct: Int? = null,
  @Column(name = "peep_cmh2o")
  var peepCmh2o: Int? = null,
  @Column(name = "tidal_volume_ml")
  var tidalVolumeMl: Int? = null,
  @Column(name = "rsbi", precision = 8, scale = 2)
  var rsbi: BigDecimal? = null,
  @Column(name = "weaning_readiness", nullable = false, length = 20)
  var weaningReadiness: String = "IN_PROGRESS",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "IN_PROGRESS",
  @Column(name = "assessed_by")
  var assessedBy: UUID? = null,
  @Column(name = "assessed_at", nullable = false)
  var assessedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "infusion_pump", schema = "icuops")
class IcuOpsInfusionPump(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "drug_name", nullable = false, length = 160)
  var drugName: String,
  @Column(name = "rate_ml_hr", nullable = false, precision = 10, scale = 2)
  var rateMlHr: BigDecimal,
  @Column(name = "dose", length = 120)
  var dose: String? = null,
  @Column(name = "pump_code", length = 80)
  var pumpCode: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RUNNING",
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "stopped_at")
  var stoppedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "news_mews_score", schema = "icuops")
class IcuOpsNewsMewsScore(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "score", nullable = false)
  var score: Int,
  @Column(name = "risk_level", nullable = false, length = 20)
  var riskLevel: String = "LOW",
  @Column(name = "respiration")
  var respiration: Int? = null,
  @Column(name = "spo2")
  var spo2: Int? = null,
  @Column(name = "bp_sys")
  var bpSys: Int? = null,
  @Column(name = "pulse")
  var pulse: Int? = null,
  @Column(name = "temperature", precision = 4, scale = 1)
  var temperature: BigDecimal? = null,
  @Column(name = "consciousness", length = 40)
  var consciousness: String? = null,
  @Column(name = "escalated", nullable = false)
  var escalated: Boolean = false,
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "code_blue_event", schema = "icuops")
class IcuOpsCodeBlueEvent(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "location", nullable = false, length = 200)
  var location: String,
  @Column(name = "called_at", nullable = false)
  var calledAt: Instant = Instant.now(),
  @Column(name = "team_lead")
  var teamLead: UUID? = null,
  @Column(name = "outcome", length = 80)
  var outcome: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "ended_at")
  var endedAt: Instant? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "tele_icu_consult", schema = "icuops")
class IcuOpsTeleIcuConsult(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "requesting_hospital", length = 200)
  var requestingHospital: String? = null,
  @Column(name = "specialist_name", length = 160)
  var specialistName: String? = null,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "responded_at")
  var respondedAt: Instant? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "device_telemetry", schema = "icuops")
class IcuOpsDeviceTelemetry(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "device_code", nullable = false, length = 80)
  var deviceCode: String,
  @Column(name = "device_type", nullable = false, length = 60)
  var deviceType: String,
  @Column(name = "metric_name", nullable = false, length = 80)
  var metricName: String,
  @Column(name = "metric_value", nullable = false, precision = 12, scale = 3)
  var metricValue: BigDecimal,
  @Column(name = "unit", length = 40)
  var unit: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ONLINE",
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
