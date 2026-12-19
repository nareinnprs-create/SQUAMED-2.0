package com.squamed.core.group.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** H8: shared services a group runs centrally or through a lead hospital (lab, radiology, tele-ICU, billing, CSSD). */
@Entity
@Table(name = "shared_service", schema = "grp")
class GroupSharedService(
  @Column(name = "group_id", nullable = false) var groupId: UUID,
  @Column(name = "hospital_id") var hospitalId: UUID? = null,
  @Column(name = "name", nullable = false, length = 200) var name: String,
  @Column(name = "service_type", nullable = false, length = 60) var serviceType: String = "CLINICAL",
  @Column(name = "lead_hospital_id") var leadHospitalId: UUID? = null,
  @Column(name = "sla_hours") var slaHours: Int? = null,
  @Column(name = "description", length = 800) var description: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ACTIVE",
) : BaseEntity()

/** H8: group-level clinician credentialing and privilege record shared across member hospitals. */
@Entity
@Table(name = "clinician_credential", schema = "grp")
class GroupClinicianCredential(
  @Column(name = "group_id", nullable = false) var groupId: UUID,
  @Column(name = "hospital_id") var hospitalId: UUID? = null,
  @Column(name = "staff_user_id") var staffUserId: UUID? = null,
  @Column(name = "staff_name", nullable = false, length = 200) var staffName: String,
  @Column(name = "credential_type", nullable = false, length = 80) var credentialType: String,
  @Column(name = "registration_no", length = 120) var registrationNo: String? = null,
  @Column(name = "issuing_body", length = 200) var issuingBody: String? = null,
  @Column(name = "issued_on") var issuedOn: LocalDate? = null,
  @Column(name = "expires_on") var expiresOn: LocalDate? = null,
  @Column(name = "privileges", length = 600) var privileges: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ACTIVE",
  @Column(name = "notes", length = 600) var notes: String? = null,
  @Column(name = "verified_by") var verifiedBy: UUID? = null,
  @Column(name = "verified_at") var verifiedAt: Instant? = null,
) : BaseEntity()

/** H8/E12: inter-hospital patient transfer with capacity-aware receiving hospital. */
@Entity
@Table(name = "inter_hospital_transfer", schema = "grp")
class InterHospitalTransfer(
  @Column(name = "group_id", nullable = false) var groupId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "from_hospital_id", nullable = false) var fromHospitalId: UUID,
  @Column(name = "to_hospital_id", nullable = false) var toHospitalId: UUID,
  @Column(name = "transfer_type", nullable = false, length = 30) var transferType: String = "IPD",
  @Column(name = "reason", nullable = false, length = 400) var reason: String,
  @Column(name = "clinical_summary", length = 1000) var clinicalSummary: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "REQUESTED",
  @Column(name = "requested_by") var requestedBy: UUID? = null,
  @Column(name = "accepted_by") var acceptedBy: UUID? = null,
  @Column(name = "accepted_at") var acceptedAt: Instant? = null,
  @Column(name = "completed_at") var completedAt: Instant? = null,
  @Column(name = "notes", length = 600) var notes: String? = null,
) : BaseEntity()
