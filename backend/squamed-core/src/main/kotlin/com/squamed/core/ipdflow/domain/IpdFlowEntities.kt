package com.squamed.core.ipdflow.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "ipd_admission_case", schema = "ipdflow")
class IpdFlowAdmissionCase(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "ward", length = 80)
  var ward: String? = null,
  @Column(name = "bed_code", length = 40)
  var bedCode: String? = null,
  @Column(name = "doctor_id")
  var doctorId: UUID? = null,
  @Column(name = "nurse_id")
  var nurseId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ADMITTED",
  @Column(name = "admitted_at", nullable = false)
  var admittedAt: Instant = Instant.now(),
  @Column(name = "expected_discharge_at")
  var expectedDischargeAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "nursing_task_item", schema = "ipdflow")
class IpdFlowNursingTaskItem(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "task_type", nullable = false, length = 40)
  var taskType: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "due_at")
  var dueAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "emar_dose", schema = "ipdflow")
class IpdFlowEmarDose(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 160)
  var drugName: String,
  @Column(name = "dose", nullable = false, length = 80)
  var dose: String,
  @Column(name = "due_at", nullable = false)
  var dueAt: Instant,
  @Column(name = "barcode_verified", nullable = false)
  var barcodeVerified: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DUE",
  @Column(name = "administered_by")
  var administeredBy: UUID? = null,
  @Column(name = "administered_at")
  var administeredAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "discharge_workflow", schema = "ipdflow")
class IpdFlowDischargeWorkflow(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "checklist_json", columnDefinition = "text")
  var checklistJson: String? = null,
  @Column(name = "tto_json", columnDefinition = "text")
  var ttoJson: String? = null,
  @Column(name = "final_bill_inr", precision = 14, scale = 2)
  var finalBillInr: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "bed_transfer_event", schema = "ipdflow")
class IpdFlowBedTransferEvent(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "from_bed", length = 40)
  var fromBed: String? = null,
  @Column(name = "to_bed", length = 40)
  var toBed: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ward_round_note", schema = "ipdflow")
class IpdFlowWardRoundNote(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "note", columnDefinition = "text")
  var note: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "recorded_by")
  var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
