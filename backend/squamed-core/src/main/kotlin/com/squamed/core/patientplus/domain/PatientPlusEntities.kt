package com.squamed.core.patientplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "attendant_pass", schema = "patientplus")
class PatientPlusAttendantPass(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "attendant_name", nullable = false, length = 160)
  var attendantName: String,
  @Column(name = "relation", length = 60)
  var relation: String? = null,
  @Column(name = "phone", length = 20)
  var phone: String? = null,
  @Column(name = "pass_code", nullable = false, length = 60)
  var passCode: String,
  @Column(name = "ward", length = 120)
  var ward: String? = null,
  @Column(name = "valid_from", nullable = false)
  var validFrom: Instant = Instant.now(),
  @Column(name = "valid_until", nullable = false)
  var validUntil: Instant,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ISSUED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "international_desk_case", schema = "patientplus")
class PatientPlusInternationalDeskCase(
  hospitalId: UUID,
  @Column(name = "patient_name", nullable = false, length = 160)
  var patientName: String,
  @Column(name = "country", nullable = false, length = 80)
  var country: String,
  @Column(name = "passport_no", length = 40)
  var passportNo: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "service_requested", length = 200)
  var serviceRequested: String? = null,
  @Column(name = "coordinator_id")
  var coordinatorId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "price_transparency_item", schema = "patientplus")
class PatientPlusPriceTransparencyItem(
  hospitalId: UUID,
  @Column(name = "item_or_package", nullable = false, length = 200)
  var itemOrPackage: String,
  @Column(name = "category", length = 80)
  var category: String? = null,
  @Column(name = "indicative_price_inr", nullable = false, precision = 14, scale = 2)
  var indicativePriceInr: BigDecimal,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PUBLISHED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "queue_wait_communication", schema = "patientplus")
class PatientPlusQueueWaitCommunication(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "token_no", length = 40)
  var tokenNo: String? = null,
  @Column(name = "department", nullable = false, length = 120)
  var department: String,
  @Column(name = "estimated_wait_minutes", nullable = false)
  var estimatedWaitMinutes: Int,
  @Column(name = "channel", nullable = false, length = 20)
  var channel: String = "DISPLAY",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "notified_at")
  var notifiedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_education_item", schema = "patientplus")
class PatientPlusPatientEducationItem(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "topic", nullable = false, length = 200)
  var topic: String,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "channel", nullable = false, length = 20)
  var channel: String = "PORTAL",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SENT",
  @Column(name = "sent_at", nullable = false)
  var sentAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "home_care_request", schema = "patientplus")
class PatientPlusHomeCareRequest(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "service_type", nullable = false, length = 30)
  var serviceType: String,
  @Column(name = "address", columnDefinition = "text")
  var address: String? = null,
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
