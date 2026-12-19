package com.squamed.core.admissionrcm.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "admission_consent", schema = "ipd")
class AdmissionConsent(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "consent_type", nullable = false, length = 40)
  var consentType: String = "admission",
  @Column(name = "language", nullable = false, length = 10)
  var language: String = "en",
  @Column(name = "signed_by_name", length = 200)
  var signedByName: String? = null,
  @Column(name = "relationship", length = 80)
  var relationship: String? = null,
  @Column(name = "witness_name", length = 200)
  var witnessName: String? = null,
  @Column(name = "witness_relationship", length = 80)
  var witnessRelationship: String? = null,
  @Column(name = "signature_data", columnDefinition = "TEXT")
  var signatureData: String? = null,
  @Column(name = "notes", columnDefinition = "TEXT")
  var notes: String? = null,
  @Column(name = "signed_at")
  var signedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "admission_package", schema = "ipd")
class AdmissionPackageLink(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "package_id")
  var packageId: UUID? = null,
  @Column(name = "package_version_id")
  var packageVersionId: UUID? = null,
  @Column(name = "package_code", nullable = false, length = 50)
  var packageCode: String,
  @Column(name = "package_name", nullable = false, length = 200)
  var packageName: String,
  @Column(name = "package_type", length = 30)
  var packageType: String? = null,
  @Column(name = "scheme", length = 20)
  var scheme: String? = null,
  @Column(name = "package_price", nullable = false, precision = 12, scale = 2)
  var packagePrice: BigDecimal = BigDecimal.ZERO,
  @Column(name = "package_days", nullable = false)
  var packageDays: Int = 0,
  @Column(name = "inclusions", columnDefinition = "TEXT")
  var inclusions: String? = null,
  @Column(name = "exclusions", columnDefinition = "TEXT")
  var exclusions: String? = null,
  @Column(name = "room_category", length = 50)
  var roomCategory: String? = null,
  @Column(name = "allowed_room_categories", length = 200)
  var allowedRoomCategories: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "deviation_allowed", nullable = false)
  var deviationAllowed: Boolean = false,
  @Column(name = "deviation_amount", nullable = false, precision = 12, scale = 2)
  var deviationAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "deviation_reason", length = 400)
  var deviationReason: String? = null,
  @Column(name = "selected_by")
  var selectedBy: UUID? = null,
  @Column(name = "selected_at", nullable = false)
  var selectedAt: Instant = Instant.now(),
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "admission_deposit", schema = "ipd")
class AdmissionDepositLink(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "deposit_id")
  var depositId: UUID? = null,
  @Column(name = "receipt_number", nullable = false, length = 50)
  var receiptNumber: String,
  @Column(name = "amount", nullable = false, precision = 12, scale = 2)
  var amount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "method", nullable = false, length = 30)
  var method: String,
  @Column(name = "reference", length = 120)
  var reference: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "HELD",
  @Column(name = "received_by")
  var receivedBy: UUID? = null,
  @Column(name = "received_at", nullable = false)
  var receivedAt: Instant = Instant.now(),
  @Column(name = "applied_invoice_id")
  var appliedInvoiceId: UUID? = null,
  @Column(name = "applied_at")
  var appliedAt: Instant? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "credit_patient", schema = "ipd")
class CreditPatient(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "credit_limit", nullable = false, precision = 12, scale = 2)
  var creditLimit: BigDecimal = BigDecimal.ZERO,
  @Column(name = "outstanding", nullable = false, precision = 12, scale = 2)
  var outstanding: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "credit_ledger_entry", schema = "ipd")
class CreditLedgerEntry(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "credit_patient_id", nullable = false)
  var creditPatientId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "entry_type", nullable = false, length = 20)
  var entryType: String,
  @Column(name = "amount", nullable = false, precision = 12, scale = 2)
  var amount: BigDecimal,
  @Column(name = "balance_after", nullable = false, precision = 12, scale = 2)
  var balanceAfter: BigDecimal = BigDecimal.ZERO,
  @Column(name = "reference", length = 120)
  var reference: String? = null,
  @Column(name = "note", length = 400)
  var note: String? = null,
  @Column(name = "recorded_by")
  var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "treating_team", schema = "ipd")
class TreatingTeamMember(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "doctor_id", nullable = false)
  var doctorId: UUID,
  @Column(name = "doctor_name", length = 200)
  var doctorName: String? = null,
  @Column(name = "role", nullable = false, length = 30)
  var role: String,
  @Column(name = "department", length = 120)
  var department: String? = null,
  @Column(name = "referral_from", length = 200)
  var referralFrom: String? = null,
  @Column(name = "referral_reason", length = 400)
  var referralReason: String? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
  @Column(name = "added_by")
  var addedBy: UUID? = null,
  @Column(name = "added_at", nullable = false)
  var addedAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "doctor_visit_charge", schema = "ipd")
class DoctorVisitCharge(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "doctor_id")
  var doctorId: UUID? = null,
  @Column(name = "doctor_name", length = 200)
  var doctorName: String? = null,
  @Column(name = "visit_date", nullable = false)
  var visitDate: LocalDate,
  @Column(name = "visit_type", nullable = false, length = 30)
  var visitType: String = "DAILY_ROUND",
  @Column(name = "visit_charge", nullable = false, precision = 12, scale = 2)
  var visitCharge: BigDecimal = BigDecimal.ZERO,
  @Column(name = "charge_id")
  var chargeId: UUID? = null,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
  @Column(name = "billed_by")
  var billedBy: UUID? = null,
  @Column(name = "billed_at", nullable = false)
  var billedAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "attendant_pass", schema = "ipd")
class AttendantPass(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "pass_number", nullable = false, length = 40)
  var passNumber: String,
  @Column(name = "attendant_name", nullable = false, length = 150)
  var attendantName: String,
  @Column(name = "relationship", length = 50)
  var relationship: String? = null,
  @Column(name = "phone", length = 30)
  var phone: String? = null,
  @Column(name = "id_proof_type", length = 40)
  var idProofType: String? = null,
  @Column(name = "id_proof_number", length = 80)
  var idProofNumber: String? = null,
  @Column(name = "valid_from", nullable = false)
  var validFrom: Instant = Instant.now(),
  @Column(name = "valid_until")
  var validUntil: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "issued_by")
  var issuedBy: UUID? = null,
  @Column(name = "issued_at", nullable = false)
  var issuedAt: Instant = Instant.now(),
  @Column(name = "returned_at")
  var returnedAt: Instant? = null,
  @Column(name = "returned_by")
  var returnedBy: UUID? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "admission_billing_link", schema = "ipd")
class AdmissionBillingLink(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "charge_id")
  var chargeId: UUID? = null,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "package_version_id")
  var packageVersionId: UUID? = null,
  @Column(name = "category", length = 50)
  var category: String? = null,
  @Column(name = "description", length = 255)
  var description: String? = null,
  @Column(name = "amount", nullable = false, precision = 12, scale = 2)
  var amount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "included_in_package", nullable = false)
  var includedInPackage: Boolean = false,
  @Column(name = "deviation", nullable = false)
  var deviation: Boolean = false,
) : BaseEntity()

@Entity
@Table(name = "admission_estimate", schema = "ipd")
class AdmissionEstimate(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "estimate_number", nullable = false, length = 50)
  var estimateNumber: String,
  @Column(name = "package_amount", nullable = false, precision = 12, scale = 2)
  var packageAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "room_amount", nullable = false, precision = 12, scale = 2)
  var roomAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "doctor_amount", nullable = false, precision = 12, scale = 2)
  var doctorAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "other_amount", nullable = false, precision = 12, scale = 2)
  var otherAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total", nullable = false, precision = 12, scale = 2)
  var total: BigDecimal = BigDecimal.ZERO,
  @Column(name = "items_json", columnDefinition = "TEXT")
  var itemsJson: String? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ward_stock_item", schema = "ipd")
class WardStockItem(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "ward_id")
  var wardId: UUID? = null,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "category", length = 60)
  var category: String? = null,
  @Column(name = "unit", nullable = false, length = 30)
  var unit: String = "unit",
  @Column(name = "quantity_on_hand", nullable = false)
  var quantityOnHand: Int = 0,
  @Column(name = "reorder_level", nullable = false)
  var reorderLevel: Int = 0,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ward_stock_issue", schema = "ipd")
class WardStockIssue(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "ward_id")
  var wardId: UUID? = null,
  @Column(name = "item_id", nullable = false)
  var itemId: UUID,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "quantity", nullable = false)
  var quantity: Int = 1,
  @Column(name = "issued_by")
  var issuedBy: UUID? = null,
  @Column(name = "issued_at", nullable = false)
  var issuedAt: Instant = Instant.now(),
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "discharge_claim_packet", schema = "ipd")
class DischargeClaimPacket(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "packet_number", nullable = false, length = 50)
  var packetNumber: String,
  @Column(name = "policy_id")
  var policyId: UUID? = null,
  @Column(name = "preauth_id")
  var preauthId: UUID? = null,
  @Column(name = "preauth_closure_status", nullable = false, length = 30)
  var preauthClosureStatus: String = "PENDING",
  @Column(name = "preauth_closure_ref", length = 120)
  var preauthClosureRef: String? = null,
  @Column(name = "preauth_closure_amount", precision = 12, scale = 2)
  var preauthClosureAmount: BigDecimal? = null,
  @Column(name = "preauth_closure_at")
  var preauthClosureAt: Instant? = null,
  @Column(name = "claim_id")
  var claimId: UUID? = null,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "gross_amount", nullable = false, precision = 12, scale = 2)
  var grossAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "package_amount", nullable = false, precision = 12, scale = 2)
  var packageAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "deduction_amount", nullable = false, precision = 12, scale = 2)
  var deductionAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "short_payment_amount", nullable = false, precision = 12, scale = 2)
  var shortPaymentAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "insurer_share", nullable = false, precision = 12, scale = 2)
  var insurerShare: BigDecimal = BigDecimal.ZERO,
  @Column(name = "patient_share", nullable = false, precision = 12, scale = 2)
  var patientShare: BigDecimal = BigDecimal.ZERO,
  @Column(name = "net_payable", nullable = false, precision = 12, scale = 2)
  var netPayable: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "payload_json", columnDefinition = "TEXT")
  var payloadJson: String? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
  @Column(name = "assembled_by")
  var assembledBy: UUID? = null,
  @Column(name = "assembled_at")
  var assembledAt: Instant? = null,
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
  @Column(name = "settled_at")
  var settledAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "claim_deduction", schema = "ipd")
class ClaimDeduction(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "packet_id")
  var packetId: UUID? = null,
  @Column(name = "entry_type", nullable = false, length = 20)
  var entryType: String = "DEDUCTION",
  @Column(name = "code", length = 40)
  var code: String? = null,
  @Column(name = "reason", nullable = false, length = 400)
  var reason: String,
  @Column(name = "amount", nullable = false, precision = 12, scale = 2)
  var amount: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "recorded_by")
  var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
  @Column(name = "resolved_by")
  var resolvedBy: UUID? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
  @Column(name = "resolution_note", length = 400)
  var resolutionNote: String? = null,
) : BaseEntity()

@Entity
@Table(name = "final_bill_reconciliation", schema = "ipd")
class FinalBillReconciliation(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "packet_id")
  var packetId: UUID? = null,
  @Column(name = "gross_amount", nullable = false, precision = 12, scale = 2)
  var grossAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "package_amount", nullable = false, precision = 12, scale = 2)
  var packageAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "deviation_amount", nullable = false, precision = 12, scale = 2)
  var deviationAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "deduction_amount", nullable = false, precision = 12, scale = 2)
  var deductionAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "short_payment_amount", nullable = false, precision = 12, scale = 2)
  var shortPaymentAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "insurer_share", nullable = false, precision = 12, scale = 2)
  var insurerShare: BigDecimal = BigDecimal.ZERO,
  @Column(name = "patient_share", nullable = false, precision = 12, scale = 2)
  var patientShare: BigDecimal = BigDecimal.ZERO,
  @Column(name = "deposit_held", nullable = false, precision = 12, scale = 2)
  var depositHeld: BigDecimal = BigDecimal.ZERO,
  @Column(name = "deposit_applied", nullable = false, precision = 12, scale = 2)
  var depositApplied: BigDecimal = BigDecimal.ZERO,
  @Column(name = "amount_paid", nullable = false, precision = 12, scale = 2)
  var amountPaid: BigDecimal = BigDecimal.ZERO,
  @Column(name = "balance_due", nullable = false, precision = 12, scale = 2)
  var balanceDue: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "notes", length = 400)
  var notes: String? = null,
  @Column(name = "reconciled_by")
  var reconciledBy: UUID? = null,
  @Column(name = "reconciled_at", nullable = false)
  var reconciledAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "discharge_exception", schema = "ipd")
class DischargeException(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "discharge_type", nullable = false, length = 30)
  var dischargeType: String,
  @Column(name = "risk_consent_signed", nullable = false)
  var riskConsentSigned: Boolean = false,
  @Column(name = "risk_consent_by", length = 200)
  var riskConsentBy: String? = null,
  @Column(name = "risk_consent_relationship", length = 80)
  var riskConsentRelationship: String? = null,
  @Column(name = "risk_consent_witness", length = 200)
  var riskConsentWitness: String? = null,
  @Column(name = "risk_consent_at")
  var riskConsentAt: Instant? = null,
  @Column(name = "risk_consent_notes", columnDefinition = "TEXT")
  var riskConsentNotes: String? = null,
  @Column(name = "death_summary", columnDefinition = "TEXT")
  var deathSummary: String? = null,
  @Column(name = "cause_of_death", length = 255)
  var causeOfDeath: String? = null,
  @Column(name = "death_datetime")
  var deathDatetime: Instant? = null,
  @Column(name = "brought_dead", nullable = false)
  var broughtDead: Boolean = false,
  @Column(name = "brought_dead_at")
  var broughtDeadAt: Instant? = null,
  @Column(name = "mlc_number", length = 80)
  var mlcNumber: String? = null,
  @Column(name = "body_handover_to", length = 200)
  var bodyHandoverTo: String? = null,
  @Column(name = "body_handover_relationship", length = 80)
  var bodyHandoverRelationship: String? = null,
  @Column(name = "body_handover_id_proof", length = 100)
  var bodyHandoverIdProof: String? = null,
  @Column(name = "body_handover_at")
  var bodyHandoverAt: Instant? = null,
  @Column(name = "body_handover_by")
  var bodyHandoverBy: UUID? = null,
  @Column(name = "statutory_death_record_id")
  var statutoryDeathRecordId: UUID? = null,
  @Column(name = "notes", columnDefinition = "TEXT")
  var notes: String? = null,
) : BaseEntity()
