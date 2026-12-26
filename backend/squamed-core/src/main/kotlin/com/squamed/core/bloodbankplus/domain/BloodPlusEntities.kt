package com.squamed.core.bloodbankplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "donor_camp", schema = "bloodbankplus")
class BloodPlusDonorCamp(
  hospitalId: UUID,
  @Column(name = "camp_name", nullable = false, length = 200)
  var campName: String,
  @Column(name = "location", length = 255)
  var location: String? = null,
  @Column(name = "camp_date", nullable = false)
  var campDate: LocalDate,
  @Column(name = "organizer", length = 200)
  var organizer: String? = null,
  @Column(name = "target_units")
  var targetUnits: Int? = null,
  @Column(name = "collected_units", nullable = false)
  var collectedUnits: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "donor_appointment", schema = "bloodbankplus")
class BloodPlusDonorAppointment(
  hospitalId: UUID,
  @Column(name = "camp_id")
  var campId: UUID? = null,
  @Column(name = "donor_name", nullable = false, length = 160)
  var donorName: String,
  @Column(name = "blood_group", nullable = false, length = 10)
  var bloodGroup: String,
  @Column(name = "phone", length = 20)
  var phone: String? = null,
  @Column(name = "appointment_at", nullable = false)
  var appointmentAt: Instant,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "BOOKED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "blood_component", schema = "bloodbankplus")
class BloodPlusComponent(
  hospitalId: UUID,
  @Column(name = "component_code", nullable = false, length = 80)
  var componentCode: String,
  @Column(name = "blood_group", nullable = false, length = 10)
  var bloodGroup: String,
  @Column(name = "component_type", nullable = false, length = 20)
  var componentType: String,
  @Column(name = "expiry_date", nullable = false)
  var expiryDate: LocalDate,
  @Column(name = "storage_location", length = 120)
  var storageLocation: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "AVAILABLE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "nat_test", schema = "bloodbankplus")
class BloodPlusNatTest(
  hospitalId: UUID,
  @Column(name = "component_id")
  var componentId: UUID? = null,
  @Column(name = "test_type", nullable = false, length = 20)
  var testType: String,
  @Column(name = "result", nullable = false, length = 20)
  var result: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "tested_at")
  var testedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "crossmatch", schema = "bloodbankplus")
class BloodPlusCrossmatch(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "component_id")
  var componentId: UUID? = null,
  @Column(name = "compatibility", nullable = false, length = 20)
  var compatibility: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "performed_by")
  var performedBy: UUID? = null,
  @Column(name = "performed_at")
  var performedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "blood_issue", schema = "bloodbankplus")
class BloodPlusIssue(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "component_id")
  var componentId: UUID? = null,
  @Column(name = "crossmatch_id")
  var crossmatchId: UUID? = null,
  @Column(name = "issued_by")
  var issuedBy: UUID? = null,
  @Column(name = "issued_at", nullable = false)
  var issuedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ISSUED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "blood_return", schema = "bloodbankplus")
class BloodPlusReturn(
  hospitalId: UUID,
  @Column(name = "issue_id")
  var issueId: UUID? = null,
  @Column(name = "reason", length = 300)
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "received_at")
  var receivedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "transfusion_reaction_report", schema = "bloodbankplus")
class BloodPlusReactionReport(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "issue_id")
  var issueId: UUID? = null,
  @Column(name = "reaction_type", length = 120)
  var reactionType: String? = null,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String,
  @Column(name = "description", columnDefinition = "text")
  var description: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REPORTED",
  @Column(name = "reviewed_by")
  var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "hemovigilance_report", schema = "bloodbankplus")
class BloodPlusHemovigilanceReport(
  hospitalId: UUID,
  @Column(name = "reaction_id")
  var reactionId: UUID? = null,
  @Column(name = "authority_ref", length = 120)
  var authorityRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "eraktkosh_submission", schema = "bloodbankplus")
class BloodPlusEraktkoshSubmission(
  hospitalId: UUID,
  @Column(name = "submission_type", nullable = false, length = 80)
  var submissionType: String,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "units_count", nullable = false)
  var unitsCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "blood_licence_register", schema = "bloodbankplus")
class BloodPlusLicenceRegister(
  hospitalId: UUID,
  @Column(name = "licence_no", nullable = false, length = 120)
  var licenceNo: String,
  @Column(name = "valid_until", nullable = false)
  var validUntil: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "VALID",
) : HospitalScopedEntity(hospitalId)
