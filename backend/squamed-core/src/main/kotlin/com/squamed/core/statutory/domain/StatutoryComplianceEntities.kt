package com.squamed.core.statutory.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Portal submission log for statutory registers (PCPNDT, MLC, BMW, AERB, NDPS, municipal, IDSP). */
@Entity
@Table(name = "portal_submission", schema = "statutory")
class StatutoryPortalSubmission(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "register_type", nullable = false, length = 40)
  var registerType: String,
  @Column(name = "record_id")
  var recordId: UUID? = null,
  @Column(name = "portal_name", nullable = false, length = 80)
  var portalName: String,
  @Column(name = "endpoint_url", length = 500)
  var endpointUrl: String? = null,
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String = "SANDBOX",
  @Column(name = "status", nullable = false, length = 30)
  var status: String = "PENDING",
  @Column(name = "acknowledgement_no", length = 120)
  var acknowledgementNo: String? = null,
  @Column(name = "request_payload", columnDefinition = "text")
  var requestPayload: String? = null,
  @Column(name = "response_detail", columnDefinition = "text")
  var responseDetail: String? = null,
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
  @Column(name = "submitted_by")
  var submittedBy: UUID? = null,
) : BaseEntity()

/** Generic statutory licence register used for expiry alerting across all six licence families. */
@Entity
@Table(name = "licence", schema = "statutory")
class StatutoryLicence(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "licence_type", nullable = false, length = 40)
  var licenceType: String,
  @Column(name = "licence_number", nullable = false, length = 120)
  var licenceNumber: String,
  @Column(name = "authority", length = 200)
  var authority: String? = null,
  @Column(name = "holder_name", length = 200)
  var holderName: String? = null,
  @Column(name = "issued_on")
  var issuedOn: LocalDate? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "reminder_days_before", nullable = false)
  var reminderDaysBefore: Int = 60,
  @Column(name = "document_ref", length = 200)
  var documentRef: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
  @Column(name = "last_alerted_at")
  var lastAlertedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "licence_alert", schema = "statutory")
class StatutoryLicenceAlert(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "licence_id", nullable = false)
  var licenceId: UUID,
  @Column(name = "alert_type", nullable = false, length = 30)
  var alertType: String,
  @Column(name = "due_on")
  var dueOn: LocalDate? = null,
  @Column(name = "days_remaining")
  var daysRemaining: Int? = null,
  @Column(name = "message", nullable = false, length = 400)
  var message: String,
  @Column(name = "acknowledged", nullable = false)
  var acknowledged: Boolean = false,
) : BaseEntity()

@Entity
@Table(name = "transplant_licence", schema = "statutory")
class TransplantLicence(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "licence_number", nullable = false, length = 120)
  var licenceNumber: String,
  @Column(name = "licence_type", nullable = false, length = 40)
  var licenceType: String = "TRANSPLANT_CENTRE",
  @Column(name = "authority", length = 200)
  var authority: String? = null,
  @Column(name = "valid_from")
  var validFrom: LocalDate? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "transplant_coordinator", schema = "statutory")
class TransplantCoordinator(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "full_name", nullable = false, length = 200)
  var fullName: String,
  @Column(name = "role", nullable = false, length = 60)
  var role: String = "TRANSPLANT_COORDINATOR",
  @Column(name = "registration_no", length = 120)
  var registrationNo: String? = null,
  @Column(name = "contact_phone", length = 40)
  var contactPhone: String? = null,
  @Column(name = "email", length = 200)
  var email: String? = null,
  @Column(name = "training_completed_on")
  var trainingCompletedOn: LocalDate? = null,
  @Column(name = "appointment_order_no", length = 120)
  var appointmentOrderNo: String? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "bmw_bin", schema = "statutory")
class BmwBin(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "bin_code", nullable = false, length = 60)
  var binCode: String,
  @Column(name = "color", nullable = false, length = 20)
  var color: String,
  @Column(name = "category", nullable = false, length = 80)
  var category: String,
  @Column(name = "department", length = 120)
  var department: String? = null,
  @Column(name = "location", length = 160)
  var location: String? = null,
  @Column(name = "capacity_kg", precision = 10, scale = 3)
  var capacityKg: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "last_collected_at")
  var lastCollectedAt: Instant? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "bmw_manifest", schema = "statutory")
class BmwManifest(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "manifest_number", nullable = false, length = 80)
  var manifestNumber: String,
  @Column(name = "cbwtf_name", nullable = false, length = 200)
  var cbwtfName: String,
  @Column(name = "cbwtf_authorization_no", length = 120)
  var cbwtfAuthorizationNo: String? = null,
  @Column(name = "period_from")
  var periodFrom: LocalDate? = null,
  @Column(name = "period_to")
  var periodTo: LocalDate? = null,
  @Column(name = "total_weight_kg", nullable = false, precision = 12, scale = 3)
  var totalWeightKg: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "generated_at")
  var generatedAt: Instant? = null,
  @Column(name = "handed_over_at")
  var handedOverAt: Instant? = null,
  @Column(name = "received_by", length = 200)
  var receivedBy: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "bmw_collection", schema = "statutory")
class BmwCollection(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "bin_id")
  var binId: UUID? = null,
  @Column(name = "bin_code", length = 60)
  var binCode: String? = null,
  @Column(name = "department", length = 120)
  var department: String? = null,
  @Column(name = "color", nullable = false, length = 20)
  var color: String,
  @Column(name = "category", nullable = false, length = 80)
  var category: String,
  @Column(name = "weight_kg", nullable = false, precision = 10, scale = 3)
  var weightKg: BigDecimal,
  @Column(name = "collected_at", nullable = false)
  var collectedAt: Instant = Instant.now(),
  @Column(name = "collected_by", length = 160)
  var collectedBy: String? = null,
  @Column(name = "barcode", length = 80)
  var barcode: String? = null,
  @Column(name = "manifest_id")
  var manifestId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COLLECTED",
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "bmw_transport", schema = "statutory")
class BmwTransport(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "manifest_id", nullable = false)
  var manifestId: UUID,
  @Column(name = "vehicle_number", nullable = false, length = 80)
  var vehicleNumber: String,
  @Column(name = "driver_name", length = 160)
  var driverName: String? = null,
  @Column(name = "transporter_name", length = 200)
  var transporterName: String? = null,
  @Column(name = "destination_cbwtf", length = 200)
  var destinationCbwtf: String? = null,
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "reached_at")
  var reachedAt: Instant? = null,
  @Column(name = "weight_kg", precision = 12, scale = 3)
  var weightKg: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "IN_TRANSIT",
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()
