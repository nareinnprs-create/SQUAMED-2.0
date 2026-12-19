package com.squamed.core.radiology.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "contrast_consent", schema = "radiology")
class ContrastConsent(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "order_id", nullable = false)
  var orderId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "contrast_agent", length = 120)
  var contrastAgent: String? = null,
  @Column(name = "consent_id")
  var consentId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "signed_by_name", length = 200)
  var signedByName: String? = null,
  @Column(name = "witness_name", length = 200)
  var witnessName: String? = null,
  @Column(name = "renal_check_note", length = 400)
  var renalCheckNote: String? = null,
  @Column(name = "allergy_screen", length = 400)
  var allergyScreen: String? = null,
  @Column(name = "signed_at")
  var signedAt: Instant? = null,
  @Column(name = "declined_reason", length = 400)
  var declinedReason: String? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "aerb_licence", schema = "radiology")
class AerbLicence(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "licence_no", nullable = false, length = 120)
  var licenceNo: String,
  @Column(name = "facility_name", nullable = false, length = 200)
  var facilityName: String,
  @Column(name = "scope", length = 300)
  var scope: String? = null,
  @Column(name = "issued_on")
  var issuedOn: LocalDate? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "document_ref", length = 300)
  var documentRef: String? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "equipment_registration", schema = "radiology")
class AerbEquipmentRegistration(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "licence_id")
  var licenceId: UUID? = null,
  @Column(name = "equipment_name", nullable = false, length = 150)
  var equipmentName: String,
  @Column(name = "modality", nullable = false, length = 16)
  var modality: String,
  @Column(name = "model", length = 120)
  var model: String? = null,
  @Column(name = "serial_no", length = 120)
  var serialNo: String? = null,
  @Column(name = "aerb_reg_no", nullable = false, length = 120)
  var aerbRegNo: String,
  @Column(name = "installation_date")
  var installationDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "teleradiologist_credential", schema = "radiology")
class TeleradiologistCredential(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "user_id", nullable = false)
  var userId: UUID,
  @Column(name = "radiologist_name", nullable = false, length = 200)
  var radiologistName: String,
  @Column(name = "registration_no", nullable = false, length = 120)
  var registrationNo: String,
  @Column(name = "council", length = 160)
  var council: String? = null,
  @Column(name = "qualification", length = 160)
  var qualification: String? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "payout_rate_inr")
  var payoutRateInr: BigDecimal? = null,
  @Column(name = "payout_mode", length = 40)
  var payoutMode: String? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "teleradiology_payout", schema = "radiology")
class TeleradiologyPayout(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "assignment_id", nullable = false)
  var assignmentId: UUID,
  @Column(name = "credential_id")
  var credentialId: UUID? = null,
  @Column(name = "teleradiologist_user_id", nullable = false)
  var teleradiologistUserId: UUID,
  @Column(name = "amount_inr", nullable = false)
  var amountInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "period_start")
  var periodStart: LocalDate? = null,
  @Column(name = "period_end")
  var periodEnd: LocalDate? = null,
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "paid_at")
  var paidAt: Instant? = null,
  @Column(name = "payment_reference", length = 120)
  var paymentReference: String? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "critical_finding_communication", schema = "radiology")
class CriticalFindingCommunication(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "critical_finding_id", nullable = false)
  var criticalFindingId: UUID,
  @Column(name = "recipient_type", nullable = false, length = 20)
  var recipientType: String,
  @Column(name = "recipient_id")
  var recipientId: UUID? = null,
  @Column(name = "recipient_name", length = 200)
  var recipientName: String? = null,
  @Column(name = "channel", nullable = false, length = 20)
  var channel: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "NOTIFIED",
  @Column(name = "message", length = 1000)
  var message: String? = null,
  @Column(name = "attempted_by")
  var attemptedBy: UUID? = null,
  @Column(name = "attempted_at", nullable = false)
  var attemptedAt: Instant = Instant.now(),
  @Column(name = "acknowledged_at")
  var acknowledgedAt: Instant? = null,
  @Column(name = "acknowledged_by")
  var acknowledgedBy: UUID? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "connector_check_log", schema = "radiology")
class ConnectorCheckLog(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "connector_type", nullable = false, length = 20)
  var connectorType: String,
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "issues", columnDefinition = "jsonb", nullable = false)
  var issues: List<String> = emptyList(),
  @Column(name = "detail", length = 1000)
  var detail: String? = null,
  @Column(name = "checked_by")
  var checkedBy: UUID? = null,
  @Column(name = "checked_at", nullable = false)
  var checkedAt: Instant = Instant.now(),
) : BaseEntity()
