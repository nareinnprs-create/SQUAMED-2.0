package com.squamed.core.patientaccess.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "abha_link", schema = "patientaccess")
class PatientAccessAbhaLink(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "abha_number", nullable = false, length = 20)
  var abhaNumber: String,
  @Column(name = "abha_address", length = 100)
  var abhaAddress: String? = null,
  @Column(name = "link_status", nullable = false, length = 20)
  var linkStatus: String = "PENDING",
  @Column(name = "verified_at")
  var verifiedAt: Instant? = null,
  @Column(name = "linked_at")
  var linkedAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_appointment", schema = "patientaccess")
class PatientAppointment(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "department", nullable = false, length = 120)
  var department: String,
  @Column(name = "doctor_name", length = 160)
  var doctorName: String? = null,
  @Column(name = "appointment_date", nullable = false)
  var appointmentDate: LocalDate,
  @Column(name = "slot", length = 40)
  var slot: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "source", nullable = false, length = 20)
  var source: String = "APP",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_payment", schema = "patientaccess")
class PatientPayment(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "method", nullable = false, length = 20)
  var method: String,
  @Column(name = "upi_intent_reference", length = 120)
  var upiIntentReference: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "paid_at")
  var paidAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "caregiver_access", schema = "patientaccess")
class CaregiverAccess(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "caregiver_name", nullable = false, length = 160)
  var caregiverName: String,
  @Column(name = "relation", nullable = false, length = 60)
  var relation: String,
  @Column(name = "phone", nullable = false, length = 20)
  var phone: String,
  @Column(name = "access_level", nullable = false, length = 20)
  var accessLevel: String = "VIEW",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "consent_recorded", nullable = false)
  var consentRecorded: Boolean = false,
  @Column(name = "granted_at", nullable = false)
  var grantedAt: Instant = Instant.now(),
  @Column(name = "revoked_at")
  var revokedAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_grievance", schema = "patientaccess")
class PatientGrievance(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "category", nullable = false, length = 20)
  var category: String,
  @Column(name = "subject", nullable = false, length = 200)
  var subject: String,
  @Column(name = "description", nullable = false, columnDefinition = "text")
  var description: String,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "MEDIUM",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
  @Column(name = "resolution_notes", length = 1000)
  var resolutionNotes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_document_access", schema = "patientaccess")
class PatientDocumentAccess(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "document_type", nullable = false, length = 20)
  var documentType: String,
  @Column(name = "document_reference", nullable = false, length = 160)
  var documentReference: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "requested_at")
  var requestedAt: Instant? = null,
  @Column(name = "delivered_at")
  var deliveredAt: Instant? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_consent_pref", schema = "patientaccess")
class PatientConsentPref(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "channel_pref", nullable = false, length = 20)
  var channelPref: String = "WHATSAPP",
  @Column(name = "data_sharing_consent", nullable = false)
  var dataSharingConsent: Boolean = false,
  @Column(name = "marketing_consent", nullable = false)
  var marketingConsent: Boolean = false,
) : HospitalScopedEntity(hospitalId)
