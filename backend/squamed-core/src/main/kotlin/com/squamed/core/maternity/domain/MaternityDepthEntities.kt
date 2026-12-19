package com.squamed.core.maternity.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "labour_stage", schema = "maternity")
class LabourStage(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "labour_admission_id", nullable = false) var labourAdmissionId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "stage", nullable = false, length = 20) var stage: String,
  @Column(name = "started_at", nullable = false) var startedAt: Instant = Instant.now(),
  @Column(name = "ended_at") var endedAt: Instant? = null,
  @Column(name = "duration_min") var durationMin: Int? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "ctg_tracing", schema = "maternity")
class CtgTracing(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "labour_admission_id", nullable = false) var labourAdmissionId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
  @Column(name = "baseline_fhr") var baselineFhr: Int? = null,
  @Column(name = "variability", length = 20) var variability: String? = null,
  @Column(name = "accelerations") var accelerations: Int? = null,
  @Column(name = "decelerations", length = 60) var decelerations: String? = null,
  @Column(name = "contractions_per_10min") var contractionsPer10Min: Int? = null,
  @Column(name = "category", length = 10) var category: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "nicu_flowsheet", schema = "maternity")
class NicuFlowsheet(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "nicu_admission_id", nullable = false) var nicuAdmissionId: UUID,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
  @Column(name = "shift", length = 20) var shift: String? = null,
  @Column(name = "intake_ml") var intakeMl: Double? = null,
  @Column(name = "output_ml") var outputMl: Double? = null,
  @Column(name = "urine_ml") var urineMl: Double? = null,
  @Column(name = "stool_ml") var stoolMl: Double? = null,
  @Column(name = "phototherapy", length = 60) var phototherapy: String? = null,
  @Column(name = "oxygen_support", length = 60) var oxygenSupport: String? = null,
  @Column(name = "weight_kg") var weightKg: Double? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()
