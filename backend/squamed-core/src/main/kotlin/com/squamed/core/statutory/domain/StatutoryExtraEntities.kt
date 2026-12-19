package com.squamed.core.statutory.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** H3: PCPNDT Act register (Form F / Form C declarations). */
@Entity
@Table(name = "pcpndt_register", schema = "statutory")
class PcpndtRegister(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "form_type", nullable = false, length = 30)
  var formType: String = "FORM_F",
  @Column(name = "registration_number", nullable = false, length = 60)
  var registrationNumber: String,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "patient_name", length = 200)
  var patientName: String? = null,
  @Column(name = "referring_doctor", length = 200)
  var referringDoctor: String? = null,
  @Column(name = "procedure_name", nullable = false, length = 200)
  var procedureName: String,
  @Column(name = "gestational_weeks")
  var gestationalWeeks: Int? = null,
  @Column(name = "performed_at", nullable = false)
  var performedAt: Instant = Instant.now(),
  @Column(name = "declared_by", length = 200)
  var declaredBy: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

/** H3: AERB / radiation safety register. */
@Entity
@Table(name = "radiation_register", schema = "statutory")
class RadiationRegister(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "equipment_name", nullable = false, length = 200)
  var equipmentName: String,
  @Column(name = "registration_number", length = 80)
  var registrationNumber: String? = null,
  @Column(name = "modality", nullable = false, length = 60)
  var modality: String = "XRAY",
  @Column(name = "operator_name", length = 200)
  var operatorName: String? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "exposure_date", nullable = false)
  var exposureDate: LocalDate = LocalDate.now(),
  @Column(name = "dose_value", precision = 12, scale = 3)
  var doseValue: BigDecimal? = null,
  @Column(name = "dose_unit", length = 20)
  var doseUnit: String? = "mGy",
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

/** H3: Clinical Establishments Act register (licence, staff, equipment, services). */
@Entity
@Table(name = "clinical_establishment_register", schema = "statutory")
class ClinicalEstablishmentRegister(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "register_type", nullable = false, length = 40)
  var registerType: String,
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "reference_no", length = 120)
  var referenceNo: String? = null,
  @Column(name = "authority", length = 200)
  var authority: String? = null,
  @Column(name = "entry_date", nullable = false)
  var entryDate: LocalDate = LocalDate.now(),
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

/** H3: NDPS Act register for controlled narcotic drugs. */
@Entity
@Table(name = "ndps_register", schema = "statutory")
class NdpsRegister(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "drug_name", nullable = false, length = 200)
  var drugName: String,
  @Column(name = "batch_number", length = 80)
  var batchNumber: String? = null,
  @Column(name = "transaction_type", nullable = false, length = 20)
  var transactionType: String = "RECEIPT",
  @Column(name = "quantity_in", nullable = false, precision = 12, scale = 3)
  var quantityIn: BigDecimal = BigDecimal.ZERO,
  @Column(name = "quantity_out", nullable = false, precision = 12, scale = 3)
  var quantityOut: BigDecimal = BigDecimal.ZERO,
  @Column(name = "balance", nullable = false, precision = 12, scale = 3)
  var balance: BigDecimal = BigDecimal.ZERO,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "prescriber", length = 200)
  var prescriber: String? = null,
  @Column(name = "witness_name", length = 200)
  var witnessName: String? = null,
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

/** H3: fire safety inspections, drills and equipment checks. */
@Entity
@Table(name = "fire_safety_register", schema = "statutory")
class FireSafetyRegister(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "check_type", nullable = false, length = 40)
  var checkType: String = "INSPECTION",
  @Column(name = "performed_on", nullable = false)
  var performedOn: LocalDate = LocalDate.now(),
  @Column(name = "next_due_on")
  var nextDueOn: LocalDate? = null,
  @Column(name = "performed_by", length = 200)
  var performedBy: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLIANT",
  @Column(name = "observations", columnDefinition = "text")
  var observations: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

/** H3: organ donation / retrieval register. */
@Entity
@Table(name = "organ_donation_register", schema = "statutory")
class OrganDonationRegister(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "donor_patient_id")
  var donorPatientId: UUID? = null,
  @Column(name = "donor_name", length = 200)
  var donorName: String? = null,
  @Column(name = "recipient_ref", length = 200)
  var recipientRef: String? = null,
  @Column(name = "organ", nullable = false, length = 80)
  var organ: String,
  @Column(name = "consent_ref", length = 120)
  var consentRef: String? = null,
  @Column(name = "authorized_by", length = 200)
  var authorizedBy: String? = null,
  @Column(name = "status", nullable = false, length = 30)
  var status: String = "PLEDGE",
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()
