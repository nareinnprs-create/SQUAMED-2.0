package com.squamed.core.emergency.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "brought_dead_record", schema = "emergency")
class BroughtDeadRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "registration_id") var registrationId: UUID? = null,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "record_type", nullable = false, length = 30) var recordType: String = "brought_dead",
  @Column(name = "brought_by_name", length = 160) var broughtByName: String? = null,
  @Column(name = "brought_from", length = 240) var broughtFrom: String? = null,
  @Column(name = "brought_by_phone", length = 40) var broughtByPhone: String? = null,
  @Column(name = "declared_at", nullable = false) var declaredAt: Instant = Instant.now(),
  @Column(name = "declared_by") var declaredBy: UUID? = null,
  @Column(name = "police_case", nullable = false) var policeCase: Boolean = false,
  @Column(name = "mlc_record_id") var mlcRecordId: UUID? = null,
  @Column(name = "death_register_id") var deathRegisterId: UUID? = null,
  @Column(name = "death_certificate_number", length = 80) var deathCertificateNumber: String? = null,
  @Column(name = "death_certificate_issued_at") var deathCertificateIssuedAt: Instant? = null,
  @Column(name = "death_certificate_issued_by") var deathCertificateIssuedBy: UUID? = null,
  @Column(name = "mrd_reference", length = 80) var mrdReference: String? = null,
  @Column(name = "mrd_status", nullable = false, length = 20) var mrdStatus: String = "pending",
  @Column(name = "mrd_notified_at") var mrdNotifiedAt: Instant? = null,
  @Column(name = "mrd_notified_by") var mrdNotifiedBy: UUID? = null,
  @Column(name = "cause_of_death", length = 255) var causeOfDeath: String? = null,
  @Column(name = "antecedent_cause", length = 255) var antecedentCause: String? = null,
  @Column(name = "manner", length = 40) var manner: String? = null,
  @Column(name = "informant", length = 160) var informant: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "open",
) : BaseEntity()

@Entity
@Table(name = "protocol", schema = "emergency")
class EmergencyProtocol(
  @Column(name = "hospital_id") var hospitalId: UUID? = null,
  @Column(name = "code", nullable = false, length = 60) var code: String,
  @Column(name = "name", nullable = false, length = 200) var name: String,
  @Column(name = "category", length = 80) var category: String? = null,
  @Column(name = "summary") var summary: String? = null,
  @Column(name = "steps") var steps: String? = null,
  @Column(name = "linked_order_set_code", length = 60) var linkedOrderSetCode: String? = null,
  @Column(name = "stock_keywords", length = 400) var stockKeywords: String? = null,
  @Column(name = "is_active", nullable = false) var isActive: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "protocol_application", schema = "emergency")
class ProtocolApplication(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "protocol_id", nullable = false) var protocolId: UUID,
  @Column(name = "registration_id") var registrationId: UUID? = null,
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "linked_order_set_id") var linkedOrderSetId: UUID? = null,
  @Column(name = "linked_order_set_code", length = 60) var linkedOrderSetCode: String? = null,
  @Column(name = "orders_placed", nullable = false) var ordersPlaced: Int = 0,
  @Column(name = "applied_by") var appliedBy: UUID? = null,
  @Column(name = "applied_at", nullable = false) var appliedAt: Instant = Instant.now(),
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "stock_alert", schema = "emergency")
class EmergencyStockAlert(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "alert_key", nullable = false, length = 120) var alertKey: String,
  @Column(name = "alert_type", nullable = false, length = 40) var alertType: String,
  @Column(name = "item_keyword", length = 120) var itemKeyword: String? = null,
  @Column(name = "stock_id") var stockId: UUID? = null,
  @Column(name = "drug_name", length = 255) var drugName: String? = null,
  @Column(name = "quantity_on_hand", nullable = false) var quantityOnHand: Int = 0,
  @Column(name = "reorder_level", nullable = false) var reorderLevel: Int = 0,
  @Column(name = "status", nullable = false, length = 20) var status: String = "open",
  @Column(name = "acknowledged_by") var acknowledgedBy: UUID? = null,
  @Column(name = "acknowledged_at") var acknowledgedAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "equipment_check", schema = "emergency")
class EmergencyEquipmentCheck(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "equipment_type", nullable = false, length = 40) var equipmentType: String,
  @Column(name = "equipment_name", nullable = false, length = 200) var equipmentName: String,
  @Column(name = "location", length = 160) var location: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ok",
  @Column(name = "checklist_items") var checklistItems: String? = null,
  @Column(name = "findings") var findings: String? = null,
  @Column(name = "corrective_action") var correctiveAction: String? = null,
  @Column(name = "checked_by") var checkedBy: UUID? = null,
  @Column(name = "checked_at", nullable = false) var checkedAt: Instant = Instant.now(),
  @Column(name = "next_due_at") var nextDueAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "ambulance", schema = "emergency")
class Ambulance(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "vehicle_number", nullable = false, length = 40) var vehicleNumber: String,
  @Column(name = "call_sign", length = 60) var callSign: String? = null,
  @Column(name = "type", nullable = false, length = 40) var type: String = "BLS",
  @Column(name = "make_model", length = 120) var makeModel: String? = null,
  @Column(name = "capacity") var capacity: Int? = null,
  @Column(name = "status", nullable = false, length = 30) var status: String = "available",
  @Column(name = "driver_name", length = 120) var driverName: String? = null,
  @Column(name = "driver_phone", length = 40) var driverPhone: String? = null,
  @Column(name = "last_lat") var lastLat: Double? = null,
  @Column(name = "last_lng") var lastLng: Double? = null,
  @Column(name = "last_location_label", length = 240) var lastLocationLabel: String? = null,
  @Column(name = "last_location_at") var lastLocationAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "emt", schema = "emergency")
class Emt(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "full_name", nullable = false, length = 160) var fullName: String,
  @Column(name = "role", nullable = false, length = 40) var role: String = "EMT",
  @Column(name = "certification_no", length = 80) var certificationNo: String? = null,
  @Column(name = "certification_expiry") var certificationExpiry: LocalDate? = null,
  @Column(name = "phone", length = 40) var phone: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "active",
  @Column(name = "ambulance_id") var ambulanceId: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ambulance_dispatch", schema = "emergency")
class AmbulanceDispatch(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "dispatch_number", nullable = false, length = 50) var dispatchNumber: String,
  @Column(name = "ambulance_id", nullable = false) var ambulanceId: UUID,
  @Column(name = "emt_lead_id") var emtLeadId: UUID? = null,
  @Column(name = "call_type", nullable = false, length = 30) var callType: String = "emergency",
  @Column(name = "priority", nullable = false, length = 20) var priority: String = "routine",
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "registration_id") var registrationId: UUID? = null,
  @Column(name = "pickup_location", length = 300) var pickupLocation: String? = null,
  @Column(name = "pickup_lat") var pickupLat: Double? = null,
  @Column(name = "pickup_lng") var pickupLng: Double? = null,
  @Column(name = "drop_location", length = 300) var dropLocation: String? = null,
  @Column(name = "destination_hospital", length = 200) var destinationHospital: String? = null,
  @Column(name = "request_source", length = 80) var requestSource: String? = null,
  @Column(name = "requester_name", length = 160) var requesterName: String? = null,
  @Column(name = "requester_phone", length = 40) var requesterPhone: String? = null,
  @Column(name = "status", nullable = false, length = 30) var status: String = "requested",
  @Column(name = "dispatched_at") var dispatchedAt: Instant? = null,
  @Column(name = "en_route_at") var enRouteAt: Instant? = null,
  @Column(name = "on_scene_at") var onSceneAt: Instant? = null,
  @Column(name = "patient_picked_at") var patientPickedAt: Instant? = null,
  @Column(name = "arrived_at") var arrivedAt: Instant? = null,
  @Column(name = "handover_at") var handoverAt: Instant? = null,
  @Column(name = "cancelled_at") var cancelledAt: Instant? = null,
  @Column(name = "current_lat") var currentLat: Double? = null,
  @Column(name = "current_lng") var currentLng: Double? = null,
  @Column(name = "last_ping_at") var lastPingAt: Instant? = null,
  @Column(name = "tracking_label", length = 240) var trackingLabel: String? = null,
  @Column(name = "handover_id") var handoverId: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "cashless_authorization", schema = "emergency")
class EmergencyCashlessAuthorization(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "registration_id") var registrationId: UUID? = null,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "scheme_type", nullable = false, length = 30) var schemeType: String = "pmjay",
  @Column(name = "scheme_name", length = 160) var schemeName: String? = null,
  @Column(name = "scheme_code", length = 60) var schemeCode: String? = null,
  @Column(name = "beneficiary_id", length = 120) var beneficiaryId: String? = null,
  @Column(name = "package_code", length = 80) var packageCode: String? = null,
  @Column(name = "package_name", length = 200) var packageName: String? = null,
  @Column(name = "preauth_reference", length = 120) var preauthReference: String? = null,
  @Column(name = "requested_amount_inr", nullable = false, precision = 12, scale = 2) var requestedAmountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "approved_amount_inr", precision = 12, scale = 2) var approvedAmountInr: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "requested",
  @Column(name = "requested_by") var requestedBy: UUID? = null,
  @Column(name = "requested_at", nullable = false) var requestedAt: Instant = Instant.now(),
  @Column(name = "decided_by") var decidedBy: UUID? = null,
  @Column(name = "decided_at") var decidedAt: Instant? = null,
  @Column(name = "decision_notes") var decisionNotes: String? = null,
  @Column(name = "valid_until") var validUntil: Instant? = null,
  @Column(name = "documents_notes") var documentsNotes: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "deposit_waiver", schema = "emergency")
class EmergencyDepositWaiver(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "registration_id") var registrationId: UUID? = null,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "amount_inr", nullable = false, precision = 12, scale = 2) var amountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "waiver_type", nullable = false, length = 40) var waiverType: String = "emergency_free_treatment",
  @Column(name = "reason", length = 400) var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "requested",
  @Column(name = "requested_by") var requestedBy: UUID? = null,
  @Column(name = "requested_at", nullable = false) var requestedAt: Instant = Instant.now(),
  @Column(name = "approved_by") var approvedBy: UUID? = null,
  @Column(name = "approved_at") var approvedAt: Instant? = null,
  @Column(name = "linked_cashless_id") var linkedCashlessId: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "activation_worklist", schema = "emergency")
class EmergencyActivationWorklist(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "incident_id") var incidentId: UUID? = null,
  @Column(name = "trauma_id") var traumaId: UUID? = null,
  @Column(name = "registration_id") var registrationId: UUID? = null,
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "action_type", nullable = false, length = 30) var actionType: String,
  @Column(name = "status", nullable = false, length = 20) var status: String = "pending",
  @Column(name = "reference_id") var referenceId: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "error_message") var errorMessage: String? = null,
  @Column(name = "triggered_by") var triggeredBy: UUID? = null,
  @Column(name = "triggered_at", nullable = false) var triggeredAt: Instant = Instant.now(),
  @Column(name = "completed_at") var completedAt: Instant? = null,
) : BaseEntity()
