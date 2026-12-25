package com.squamed.core.otops.domain

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "preop_checklist", schema = "otops")
class OtPreopChecklist(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "surgery_id") var surgeryId: UUID? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "checklist_items", columnDefinition = "jsonb", nullable = false)
  var checklistItems: JsonNode = JsonNodeFactory.instance.arrayNode(),
  @Column(name = "status", nullable = false, length = 20) var status: String = "PENDING",
  @Column(name = "completed_by") var completedBy: UUID? = null,
  @Column(name = "completed_at") var completedAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "anesthesia_record", schema = "otops")
class OtAnesthesiaRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "surgery_id") var surgeryId: UUID? = null,
  @Column(name = "anesthesia_type", nullable = false, length = 20) var anesthesiaType: String,
  @Column(name = "asa_grade", length = 10) var asaGrade: String? = null,
  @Column(name = "preop_hr") var preopHr: Int? = null,
  @Column(name = "preop_bp_sys") var preopBpSys: Int? = null,
  @Column(name = "preop_bp_dia") var preopBpDia: Int? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "induction_agents", columnDefinition = "jsonb", nullable = false)
  var inductionAgents: JsonNode = JsonNodeFactory.instance.arrayNode(),
  @Column(name = "airway", length = 120) var airway: String? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "intraop_events", columnDefinition = "jsonb", nullable = false)
  var intraopEvents: JsonNode = JsonNodeFactory.instance.arrayNode(),
  @Column(name = "estimated_blood_loss_ml") var estimatedBloodLossMl: Int? = null,
  @Column(name = "fluids_ml") var fluidsMl: Int? = null,
  @Column(name = "urine_output_ml") var urineOutputMl: Int? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "IN_PROGRESS",
  @Column(name = "started_at", nullable = false) var startedAt: Instant = Instant.now(),
  @Column(name = "completed_at") var completedAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "or_implant_use", schema = "otops")
class OrImplantUse(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "surgery_id") var surgeryId: UUID? = null,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "item_code", length = 100) var itemCode: String? = null,
  @Column(name = "item_name", nullable = false, length = 255) var itemName: String,
  @Column(name = "batch_number", length = 100) var batchNumber: String? = null,
  @Column(name = "serial_number", length = 100) var serialNumber: String? = null,
  @Column(name = "quantity", nullable = false) var quantity: Int = 1,
  @Column(name = "unit_price_inr", nullable = false, precision = 12, scale = 2) var unitPriceInr: BigDecimal,
  @Column(name = "gst_rate", nullable = false, precision = 5, scale = 2) var gstRate: BigDecimal = BigDecimal.ZERO,
  @Column(name = "billed", nullable = false) var billed: Boolean = false,
  @Column(name = "charge_id") var chargeId: UUID? = null,
  @Column(name = "used_at", nullable = false) var usedAt: Instant = Instant.now(),
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "recovery_record", schema = "otops")
class OtRecoveryRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "surgery_id") var surgeryId: UUID? = null,
  @Column(name = "aldrete_score") var aldreteScore: Int? = null,
  @Column(name = "bp_systolic") var bpSystolic: Int? = null,
  @Column(name = "bp_diastolic") var bpDiastolic: Int? = null,
  @Column(name = "heart_rate") var heartRate: Int? = null,
  @Column(name = "spo2") var spo2: Int? = null,
  @Column(name = "pain_score") var painScore: Int? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "IN_RECOVERY",
  @Column(name = "admitted_at", nullable = false) var admittedAt: Instant = Instant.now(),
  @Column(name = "discharged_at") var dischargedAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "cssd_cycle", schema = "otops")
class OtCssdCycle(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "cycle_number", nullable = false, length = 60) var cycleNumber: String,
  @Column(name = "load_type", nullable = false, length = 60) var loadType: String,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "items", columnDefinition = "jsonb", nullable = false)
  var items: JsonNode = JsonNodeFactory.instance.arrayNode(),
  @Column(name = "sterilizer", length = 120) var sterilizer: String? = null,
  @Column(name = "cycle_started_at", nullable = false) var cycleStartedAt: Instant = Instant.now(),
  @Column(name = "cycle_completed_at") var cycleCompletedAt: Instant? = null,
  @Column(name = "biological_indicator", nullable = false, length = 20) var biologicalIndicator: String = "PENDING",
  @Column(name = "status", nullable = false, length = 20) var status: String = "IN_PROGRESS",
  @Column(name = "released_by") var releasedBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
