package com.squamed.core.specclinic.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "specialty_clinic_visit", schema = "specclinic")
class SpecClinicVisit(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "specialty_code", nullable = false, length = 60)
  var specialtyCode: String,
  @Column(name = "clinic_code", length = 60)
  var clinicCode: String? = null,
  @Column(name = "visit_date", nullable = false)
  var visitDate: LocalDate,
  @Column(name = "chief_complaint", columnDefinition = "text")
  var chiefComplaint: String? = null,
  @Column(name = "structured_notes", columnDefinition = "text")
  var structuredNotes: String? = null,
  @Column(name = "assessment", columnDefinition = "text")
  var assessment: String? = null,
  @Column(name = "plan", columnDefinition = "text")
  var plan: String? = null,
  @Column(name = "follow_up_date")
  var followUpDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "doctor_id")
  var doctorId: UUID? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "specialty_score", schema = "specclinic")
class SpecClinicScore(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "specialty_code", nullable = false, length = 60)
  var specialtyCode: String,
  @Column(name = "score_type", nullable = false, length = 30)
  var scoreType: String,
  @Column(name = "score_value", nullable = false, precision = 8, scale = 2)
  var scoreValue: BigDecimal,
  @Column(name = "risk_level", length = 40)
  var riskLevel: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "recorded_by")
  var recordedBy: UUID? = null,
  @Column(name = "recorded_at")
  var recordedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "specialty_screening", schema = "specclinic")
class SpecClinicScreening(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "specialty_code", nullable = false, length = 60)
  var specialtyCode: String,
  @Column(name = "screening_type", nullable = false, length = 30)
  var screeningType: String,
  @Column(name = "result", length = 120)
  var result: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCREENED",
  @Column(name = "screened_at")
  var screenedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "specialty_procedure", schema = "specclinic")
class SpecClinicProcedure(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "specialty_code", nullable = false, length = 60)
  var specialtyCode: String,
  @Column(name = "procedure_name", nullable = false, length = 200)
  var procedureName: String,
  @Column(name = "procedure_date", nullable = false)
  var procedureDate: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "performed_by")
  var performedBy: UUID? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "specialty_followup", schema = "specclinic")
class SpecClinicFollowup(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "specialty_code", nullable = false, length = 60)
  var specialtyCode: String,
  @Column(name = "due_date", nullable = false)
  var dueDate: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "specialty_registry", schema = "specclinic")
class SpecClinicRegistry(
  hospitalId: UUID,
  @Column(name = "specialty_code", nullable = false, length = 60)
  var specialtyCode: String,
  @Column(name = "registry_code", nullable = false, length = 80)
  var registryCode: String,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "enrolled_on", nullable = false)
  var enrolledOn: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ENROLLED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "specialty_clinic_page", schema = "specclinic")
class SpecClinicPage(
  hospitalId: UUID,
  @Column(name = "specialty_code", nullable = false, length = 60)
  var specialtyCode: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "description", columnDefinition = "text")
  var description: String? = null,
  @Column(name = "sections", columnDefinition = "text")
  var sections: String? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : HospitalScopedEntity(hospitalId)
