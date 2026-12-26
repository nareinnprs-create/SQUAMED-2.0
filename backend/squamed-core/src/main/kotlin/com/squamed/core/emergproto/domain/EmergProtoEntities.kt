package com.squamed.core.emergproto.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "protocol_case", schema = "emergproto")
class EmergProtoCase(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "protocol_code", nullable = false, length = 40)
  var protocolCode: String,
  @Column(name = "severity", length = 20)
  var severity: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "protocol_step_log", schema = "emergproto")
class EmergProtoStepLog(
  hospitalId: UUID,
  @Column(name = "protocol_case_id")
  var protocolCaseId: UUID? = null,
  @Column(name = "step_code", nullable = false, length = 60)
  var stepCode: String,
  @Column(name = "step_name", nullable = false, length = 200)
  var stepName: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "performed_by")
  var performedBy: UUID? = null,
  @Column(name = "performed_at")
  var performedAt: Instant? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "antivenom_arv_record", schema = "emergproto")
class EmergProtoAntivenomRecord(
  hospitalId: UUID,
  @Column(name = "protocol_case_id")
  var protocolCaseId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "product_type", nullable = false, length = 20)
  var productType: String,
  @Column(name = "dose", length = 120)
  var dose: String? = null,
  @Column(name = "batch_no", length = 80)
  var batchNo: String? = null,
  @Column(name = "administered_by")
  var administeredBy: UUID? = null,
  @Column(name = "administered_at", nullable = false)
  var administeredAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "GIVEN",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "triage_esi_record", schema = "emergproto")
class EmergProtoTriageRecord(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "esi_level", nullable = false)
  var esiLevel: Int,
  @Column(name = "chief_complaint", columnDefinition = "text")
  var chiefComplaint: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "TRIAGED",
  @Column(name = "triaged_by")
  var triagedBy: UUID? = null,
  @Column(name = "triaged_at", nullable = false)
  var triagedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ed_observation_chart", schema = "emergproto")
class EmergProtoObservationChart(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "protocol_case_id")
  var protocolCaseId: UUID? = null,
  @Column(name = "vitals_summary", columnDefinition = "text")
  var vitalsSummary: String? = null,
  @Column(name = "gcs")
  var gcs: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OBSERVING",
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "disaster_activation", schema = "emergproto")
class EmergProtoDisasterActivation(
  hospitalId: UUID,
  @Column(name = "activation_code", nullable = false, length = 80)
  var activationCode: String,
  @Column(name = "incident_type", nullable = false, length = 120)
  var incidentType: String,
  @Column(name = "declared_by")
  var declaredBy: UUID? = null,
  @Column(name = "declared_at", nullable = false)
  var declaredAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "deactivated_at")
  var deactivatedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mlc_record", schema = "emergproto")
class EmergProtoMlcRecord(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "mlc_no", nullable = false, length = 80)
  var mlcNo: String,
  @Column(name = "police_station", length = 160)
  var policeStation: String? = null,
  @Column(name = "fir_no", length = 80)
  var firNo: String? = null,
  @Column(name = "injury_type", length = 120)
  var injuryType: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REGISTERED",
  @Column(name = "reported_at", nullable = false)
  var reportedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
