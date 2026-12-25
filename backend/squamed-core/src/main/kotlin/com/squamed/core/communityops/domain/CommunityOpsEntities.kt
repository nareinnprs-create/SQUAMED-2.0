package com.squamed.core.communityops.domain

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.JsonNodeFactory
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
@Table(name = "outreach_camp", schema = "communityops")
class OutreachCamp(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "camp_code", nullable = false, length = 60) var campCode: String,
  @Column(name = "title", nullable = false, length = 255) var title: String,
  @Column(name = "camp_type", nullable = false, length = 20) var campType: String,
  @Column(name = "location", length = 255) var location: String? = null,
  @Column(name = "village_or_ward", length = 150) var villageOrWard: String? = null,
  @Column(name = "planned_date") var plannedDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "PLANNED",
  @Column(name = "expected_beneficiaries") var expectedBeneficiaries: Int? = null,
  @Column(name = "actual_beneficiaries") var actualBeneficiaries: Int? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "screening_record", schema = "communityops")
class ScreeningRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "camp_id") var campId: UUID? = null,
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "name", nullable = false, length = 255) var name: String,
  @Column(name = "age") var age: Int? = null,
  @Column(name = "gender", length = 30) var gender: String? = null,
  @Column(name = "phone", length = 30) var phone: String? = null,
  @Column(name = "screening_type", nullable = false, length = 20) var screeningType: String,
  @Column(name = "findings") var findings: String? = null,
  @Column(name = "risk_level", nullable = false, length = 20) var riskLevel: String = "LOW",
  @Column(name = "referred", nullable = false) var referred: Boolean = false,
  @Column(name = "referral_id") var referralId: UUID? = null,
  @Column(name = "screened_at", nullable = false) var screenedAt: Instant = Instant.now(),
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "home_care_visit", schema = "communityops")
class HomeCareVisit(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "visit_date", nullable = false) var visitDate: LocalDate = LocalDate.now(),
  @Column(name = "care_type", nullable = false, length = 20) var careType: String,
  @Column(name = "caregiver_name", length = 255) var caregiverName: String? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "vitals", columnDefinition = "jsonb", nullable = false)
  var vitals: JsonNode = JsonNodeFactory.instance.objectNode(),
  @Column(name = "services_provided") var servicesProvided: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "SCHEDULED",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "referral_partner", schema = "communityops")
class ReferralPartner(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "name", nullable = false, length = 255) var name: String,
  @Column(name = "partner_type", nullable = false, length = 20) var partnerType: String,
  @Column(name = "contact_person", length = 255) var contactPerson: String? = null,
  @Column(name = "phone", length = 30) var phone: String? = null,
  @Column(name = "address") var address: String? = null,
  @Column(name = "city", length = 120) var city: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ACTIVE",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "referral_tracking", schema = "communityops")
class ReferralTracking(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "partner_id") var partnerId: UUID? = null,
  @Column(name = "direction", nullable = false, length = 20) var direction: String,
  @Column(name = "reason") var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "CREATED",
  @Column(name = "referred_at", nullable = false) var referredAt: Instant = Instant.now(),
  @Column(name = "accepted_at") var acceptedAt: Instant? = null,
  @Column(name = "completed_at") var completedAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
