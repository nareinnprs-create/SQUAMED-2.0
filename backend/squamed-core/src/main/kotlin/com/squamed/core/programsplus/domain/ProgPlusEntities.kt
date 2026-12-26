package com.squamed.core.programsplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "hiv_ictc_record", schema = "programsplus")
class ProgPlusHivIctcRecord(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "test_type", nullable = false, length = 60)
  var testType: String,
  @Column(name = "result", nullable = false, length = 20)
  var result: String,
  @Column(name = "linkage_status", length = 40)
  var linkageStatus: String? = null,
  @Column(name = "status", nullable = false, length = 30)
  var status: String = "TESTED",
  @Column(name = "tested_at", nullable = false)
  var testedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "vector_borne_case", schema = "programsplus")
class ProgPlusVectorBorneCase(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "disease", nullable = false, length = 30)
  var disease: String,
  @Column(name = "confirmation", length = 80)
  var confirmation: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SUSPECTED",
  @Column(name = "reported_to_idsp", nullable = false)
  var reportedToIdsp: Boolean = false,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rabies_case", schema = "programsplus")
class ProgPlusRabiesCase(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "exposure_category", nullable = false, length = 20)
  var exposureCategory: String,
  @Column(name = "asv_given", nullable = false)
  var asvGiven: Boolean = false,
  @Column(name = "arv_given", nullable = false)
  var arvGiven: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "TREATING",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "hepatitis_case", schema = "programsplus")
class ProgPlusHepatitisCase(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "hepatitis_type", nullable = false, length = 20)
  var hepatitisType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CONFIRMED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sti_case", schema = "programsplus")
class ProgPlusStiCase(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "syndrome", nullable = false, length = 120)
  var syndrome: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "TREATED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "aefi_record", schema = "programsplus")
class ProgPlusAefiRecord(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "vaccine_code", nullable = false, length = 40)
  var vaccineCode: String,
  @Column(name = "reaction", columnDefinition = "text")
  var reaction: String? = null,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REPORTED",
  @Column(name = "reviewed_by")
  var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "nppcd_screening", schema = "programsplus")
class ProgPlusNppcdScreening(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "hearing_screening", length = 120)
  var hearingScreening: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCREENED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rare_disease_case", schema = "programsplus")
class ProgPlusRareDiseaseCase(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "disease_name", nullable = false, length = 160)
  var diseaseName: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ENROLLED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "hwc_visit", schema = "programsplus")
class ProgPlusHwcVisit(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "hwc_code", nullable = false, length = 60)
  var hwcCode: String,
  @Column(name = "services", columnDefinition = "text")
  var services: String? = null,
  @Column(name = "visit_date", nullable = false)
  var visitDate: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "nikshay_submission", schema = "programsplus")
class ProgPlusNikshaySubmission(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "nikshay_ref", length = 80)
  var nikshayRef: String? = null,
  @Column(name = "period", nullable = false, length = 20)
  var period: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "telemanas_followup", schema = "programsplus")
class ProgPlusTelemanasFollowup(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "contact_date", nullable = false)
  var contactDate: LocalDate,
  @Column(name = "outcome", length = 200)
  var outcome: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "outbreak_alert", schema = "programsplus")
class ProgPlusOutbreakAlert(
  hospitalId: UUID,
  @Column(name = "disease", nullable = false, length = 80)
  var disease: String,
  @Column(name = "location", length = 160)
  var location: String? = null,
  @Column(name = "cases_count", nullable = false)
  var casesCount: Int,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "reported_at", nullable = false)
  var reportedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
