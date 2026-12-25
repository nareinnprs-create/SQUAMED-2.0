package com.squamed.core.infectionops.domain

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "hai_surveillance", schema = "infectionops")
class InfectionOpsHai(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "infection_type", nullable = false, length = 20) var infectionType: String,
  @Column(name = "organism", length = 160) var organism: String? = null,
  @Column(name = "specimen_date", nullable = false) var specimenDate: LocalDate = LocalDate.now(),
  @Column(name = "status", nullable = false, length = 20) var status: String = "SUSPECTED",
  @Column(name = "isolation_required", nullable = false) var isolationRequired: Boolean = false,
  @Column(name = "reported_by") var reportedBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "isolation_precaution", schema = "infectionops")
class InfectionOpsIsolation(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "precaution_type", nullable = false, length = 20) var precautionType: String,
  @Column(name = "reason", length = 240) var reason: String? = null,
  @Column(name = "start_date", nullable = false) var startDate: LocalDate = LocalDate.now(),
  @Column(name = "end_date") var endDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ACTIVE",
  @Column(name = "room_or_bed", length = 80) var roomOrBed: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "amr_stewardship", schema = "infectionops")
class InfectionOpsAmr(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "antibiotic_name", nullable = false, length = 160) var antibioticName: String,
  @Column(name = "indication", length = 240) var indication: String? = null,
  @Column(name = "culture_sent", nullable = false) var cultureSent: Boolean = false,
  @Column(name = "de_escalation_planned", nullable = false) var deEscalationPlanned: Boolean = false,
  @Column(name = "duration_days") var durationDays: Int? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "REVIEW",
  @Column(name = "reviewed_by") var reviewedBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "bmw_record", schema = "infectionops")
class InfectionOpsBmw(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "category", nullable = false, length = 20) var category: String,
  @Column(name = "weight_kg", nullable = false) var weightKg: Double,
  @Column(name = "bags_count") var bagsCount: Int? = null,
  @Column(name = "collected_at", nullable = false) var collectedAt: LocalDate = LocalDate.now(),
  @Column(name = "vendor_name", length = 160) var vendorName: String? = null,
  @Column(name = "manifest_number", length = 120) var manifestNumber: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "COLLECTED",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "needle_stick_exposure", schema = "infectionops")
class InfectionOpsNeedleStick(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "staff_name", nullable = false, length = 160) var staffName: String,
  @Column(name = "department", length = 120) var department: String? = null,
  @Column(name = "exposure_date", nullable = false) var exposureDate: LocalDate = LocalDate.now(),
  @Column(name = "source_patient_id") var sourcePatientId: UUID? = null,
  @Column(name = "injury_type", length = 160) var injuryType: String? = null,
  @Column(name = "pep_started", nullable = false) var pepStarted: Boolean = false,
  @Column(name = "status", nullable = false, length = 20) var status: String = "REPORTED",
  @Column(name = "follow_up_date") var followUpDate: LocalDate? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "disinfection_audit", schema = "infectionops")
class InfectionOpsDisinfectionAudit(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "area", nullable = false, length = 160) var area: String,
  @Column(name = "audit_date", nullable = false) var auditDate: LocalDate = LocalDate.now(),
  @Column(name = "score") var score: Double? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "checklist", columnDefinition = "jsonb") var checklist: JsonNode? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "REVIEW",
  @Column(name = "corrective_action") var correctiveAction: String? = null,
  @Column(name = "audited_by") var auditedBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
