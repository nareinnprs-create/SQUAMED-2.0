package com.squamed.core.infection.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "hai_surveillance", schema = "ipc")
class HaiSurveillance(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "infection_type", nullable = false, length = 60) var infectionType: String,
  @Column(name = "site", length = 80) var site: String? = null,
  @Column(name = "organism", length = 120) var organism: String? = null,
  @Column(name = "multidrug_resistant", nullable = false) var multidrugResistant: Boolean = false,
  @Column(name = "device_associated", nullable = false) var deviceAssociated: Boolean = false,
  @Column(name = "device_type", length = 60) var deviceType: String? = null,
  @Column(name = "identified_on", nullable = false) var identifiedOn: LocalDate = LocalDate.now(),
  @Column(name = "status", nullable = false, length = 20) var status: String = "active",
  @Column(name = "resolved_on") var resolvedOn: LocalDate? = null,
  @Column(name = "isolation_required", nullable = false) var isolationRequired: Boolean = false,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "isolation_management", schema = "ipc")
class IsolationManagement(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "isolation_type", nullable = false, length = 30) var isolationType: String,
  @Column(name = "reason", length = 200) var reason: String? = null,
  @Column(name = "start_date", nullable = false) var startDate: LocalDate = LocalDate.now(),
  @Column(name = "end_date") var endDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "active",
  @Column(name = "bed_label", length = 60) var bedLabel: String? = null,
  @Column(name = "precautions") var precautions: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "antibiotic_stewardship", schema = "ipc")
class AntibioticStewardship(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "antibiotic", nullable = false, length = 150) var antibiotic: String,
  @Column(name = "indication", length = 200) var indication: String? = null,
  @Column(name = "dose", length = 80) var dose: String? = null,
  @Column(name = "route", length = 30) var route: String? = null,
  @Column(name = "start_date", nullable = false) var startDate: LocalDate = LocalDate.now(),
  @Column(name = "planned_end_date") var plannedEndDate: LocalDate? = null,
  @Column(name = "actual_end_date") var actualEndDate: LocalDate? = null,
  @Column(name = "culture_sent", nullable = false) var cultureSent: Boolean = false,
  @Column(name = "culture_result", length = 200) var cultureResult: String? = null,
  @Column(name = "de_escalation", length = 200) var deEscalation: String? = null,
  @Column(name = "approval_status", nullable = false, length = 20) var approvalStatus: String = "pending",
  @Column(name = "approved_by") var approvedBy: UUID? = null,
  @Column(name = "review_notes") var reviewNotes: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "active",
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()
