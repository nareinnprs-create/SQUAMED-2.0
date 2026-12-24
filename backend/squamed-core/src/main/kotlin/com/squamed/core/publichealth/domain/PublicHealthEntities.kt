package com.squamed.core.publichealth.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "notifiable_disease_master", schema = "publichealth")
class NotifiableDiseaseMaster(
  @Id
  @Column(name = "code", length = 60)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "category", length = 80)
  var category: String? = null,
  @Column(name = "authority", length = 200)
  var authority: String? = null,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
  @Column(name = "sort_order", nullable = false)
  var sortOrder: Int = 0,
)

@Entity
@Table(name = "notifiable_case", schema = "publichealth")
class NotifiableCase(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "disease_code", nullable = false, length = 60)
  var diseaseCode: String,
  @Column(name = "disease_name", nullable = false, length = 200)
  var diseaseName: String,
  @Column(name = "severity", length = 40)
  var severity: String? = null,
  @Column(name = "status", nullable = false, length = 30)
  var status: String = "REPORTED",
  @Column(name = "notification_status", nullable = false, length = 30)
  var notificationStatus: String = "PENDING",
  @Column(name = "notified_at")
  var notifiedAt: Instant? = null,
  @Column(name = "authority", length = 200)
  var authority: String? = null,
  @Column(name = "idsp_reference", length = 120)
  var idspReference: String? = null,
  @Column(name = "ihihp_reference", length = 120)
  var ihihpReference: String? = null,
  @Column(name = "outcome", length = 200)
  var outcome: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
  @Column(name = "reported_by")
  var reportedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "outbreak_alert", schema = "publichealth")
class OutbreakAlert(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "disease_code", nullable = false, length = 60)
  var diseaseCode: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "area", length = 200)
  var area: String? = null,
  @Column(name = "cases_count", nullable = false)
  var casesCount: Int = 0,
  @Column(name = "status", nullable = false, length = 30)
  var status: String = "OPEN",
  @Column(name = "detected_at", nullable = false)
  var detectedAt: Instant = Instant.now(),
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "national_program_master", schema = "publichealth")
class NationalProgramMaster(
  @Id
  @Column(name = "code", length = 60)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "authority", length = 200)
  var authority: String? = null,
  @Column(name = "description", columnDefinition = "text")
  var description: String? = null,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
  @Column(name = "sort_order", nullable = false)
  var sortOrder: Int = 0,
)

@Entity
@Table(name = "program_enrollment", schema = "publichealth")
class ProgramEnrollment(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "program_code", nullable = false, length = 60)
  var programCode: String,
  @Column(name = "program_name", nullable = false, length = 200)
  var programName: String,
  @Column(name = "enrollment_number", length = 120)
  var enrollmentNumber: String? = null,
  @Column(name = "status", nullable = false, length = 30)
  var status: String = "ACTIVE",
  @Column(name = "start_date")
  var startDate: LocalDate? = null,
  @Column(name = "next_review_date")
  var nextReviewDate: LocalDate? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()
