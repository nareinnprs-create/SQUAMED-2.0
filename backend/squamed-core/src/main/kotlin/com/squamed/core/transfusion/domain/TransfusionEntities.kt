package com.squamed.core.transfusion.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "donor", schema = "transfusion")
class Donor(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "donor_code", nullable = false, length = 30) var donorCode: String,
  @Column(name = "name", nullable = false, length = 255) var name: String,
  @Column(name = "phone", length = 30) var phone: String? = null,
  @Column(name = "blood_group", nullable = false, length = 5) var bloodGroup: String,
  @Column(name = "rh_factor", nullable = false, length = 10) var rhFactor: String,
  @Column(name = "date_of_birth") var dateOfBirth: LocalDate? = null,
  @Column(name = "gender", length = 20) var gender: String? = null,
  @Column(name = "last_donation_date") var lastDonationDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ACTIVE",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "donation", schema = "transfusion")
class Donation(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "donor_id") var donorId: UUID? = null,
  @Column(name = "donation_number", nullable = false, length = 30) var donationNumber: String,
  @Column(name = "blood_group", nullable = false, length = 5) var bloodGroup: String,
  @Column(name = "component_type", nullable = false, length = 20) var componentType: String,
  @Column(name = "collection_date", nullable = false) var collectionDate: LocalDate,
  @Column(name = "expiry_date", nullable = false) var expiryDate: LocalDate,
  @Column(name = "status", nullable = false, length = 20) var status: String = "COLLECTED",
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "screening_results", columnDefinition = "jsonb") var screeningResults: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "component_unit", schema = "transfusion")
class ComponentUnit(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "donation_id", nullable = false) var donationId: UUID,
  @Column(name = "unit_number", nullable = false, length = 30) var unitNumber: String,
  @Column(name = "component_type", nullable = false, length = 20) var componentType: String,
  @Column(name = "blood_group", nullable = false, length = 5) var bloodGroup: String,
  @Column(name = "rh_factor", nullable = false, length = 10) var rhFactor: String,
  @Column(name = "expiry_date", nullable = false) var expiryDate: LocalDate,
  @Column(name = "status", nullable = false, length = 20) var status: String = "AVAILABLE",
  @Column(name = "storage_location", length = 80) var storageLocation: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "crossmatch_request", schema = "transfusion")
class CrossmatchRequest(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "component_unit_id") var componentUnitId: UUID? = null,
  @Column(name = "requested_by") var requestedBy: UUID? = null,
  @Column(name = "urgency", nullable = false, length = 20) var urgency: String = "ROUTINE",
  @Column(name = "status", nullable = false, length = 20) var status: String = "PENDING",
  @Column(name = "crossmatch_result", nullable = false, length = 20) var crossmatchResult: String = "PENDING",
  @Column(name = "requested_at", nullable = false) var requestedAt: Instant = Instant.now(),
  @Column(name = "issued_at") var issuedAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "transfusion_reaction", schema = "transfusion")
class HemovigilanceReaction(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "component_unit_id") var componentUnitId: UUID? = null,
  @Column(name = "reaction_type", nullable = false, length = 20) var reactionType: String,
  @Column(name = "severity", nullable = false, length = 20) var severity: String,
  @Column(name = "symptoms") var symptoms: String? = null,
  @Column(name = "action_taken") var actionTaken: String? = null,
  @Column(name = "reported_at", nullable = false) var reportedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
