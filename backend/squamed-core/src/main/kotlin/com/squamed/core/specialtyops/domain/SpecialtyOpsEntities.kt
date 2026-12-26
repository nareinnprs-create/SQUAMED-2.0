package com.squamed.core.specialtyops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "specialty_clinic", schema = "specialtyops")
class SpecialtyClinic(
  hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 60)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "department", nullable = false, length = 120)
  var department: String,
  @Column(name = "head_doctor", length = 160)
  var headDoctor: String? = null,
  @Column(name = "room", length = 80)
  var room: String? = null,
  @Column(name = "schedule_summary", length = 200)
  var scheduleSummary: String? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "specialty_referral", schema = "specialtyops")
class SpecialtyReferral(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "from_department", length = 120)
  var fromDepartment: String? = null,
  @Column(name = "to_specialty", nullable = false, length = 120)
  var toSpecialty: String,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "ROUTINE",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REFERRED",
  @Column(name = "referred_by")
  var referredBy: UUID? = null,
  @Column(name = "referred_at", nullable = false)
  var referredAt: Instant = Instant.now(),
  @Column(name = "accepted_by")
  var acceptedBy: UUID? = null,
  @Column(name = "accepted_at")
  var acceptedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "specialty_protocol", schema = "specialtyops")
class SpecialtyProtocol(
  hospitalId: UUID,
  @Column(name = "specialty_code", nullable = false, length = 60)
  var specialtyCode: String,
  @Column(name = "protocol_code", nullable = false, length = 80)
  var protocolCode: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "protocol_version", nullable = false, length = 40)
  var protocolVersion: String,
  @Column(name = "summary", columnDefinition = "text")
  var summary: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "specialty_visit", schema = "specialtyops")
class SpecialtyVisit(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "clinic_id")
  var clinicId: UUID? = null,
  @Column(name = "specialty_code", nullable = false, length = 60)
  var specialtyCode: String,
  @Column(name = "visit_date", nullable = false)
  var visitDate: LocalDate,
  @Column(name = "chief_complaint", columnDefinition = "text")
  var chiefComplaint: String? = null,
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
@Table(name = "chronic_care_plan", schema = "specialtyops")
class SpecialtyChronicCarePlan(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "condition_name", nullable = false, length = 160)
  var conditionName: String,
  @Column(name = "goals", columnDefinition = "text")
  var goals: String? = null,
  @Column(name = "medications", columnDefinition = "text")
  var medications: String? = null,
  @Column(name = "monitoring_plan", columnDefinition = "text")
  var monitoringPlan: String? = null,
  @Column(name = "next_review_date")
  var nextReviewDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "registry_entry", schema = "specialtyops")
class SpecialtyRegistryEntry(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "registry_code", nullable = false, length = 80)
  var registryCode: String,
  @Column(name = "specialty_code", length = 60)
  var specialtyCode: String? = null,
  @Column(name = "enrollment_date", nullable = false)
  var enrollmentDate: LocalDate,
  @Column(name = "data_summary", columnDefinition = "text")
  var dataSummary: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ENROLLED",
) : HospitalScopedEntity(hospitalId)
