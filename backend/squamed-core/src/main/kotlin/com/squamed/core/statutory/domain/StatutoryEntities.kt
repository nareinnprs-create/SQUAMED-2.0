package com.squamed.core.statutory.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

/** Medico-legal case register: the cases the police must be told about. */
@Entity
@Table(name = "mlc_case", schema = "statutory")
class MlcCase(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "case_number", nullable = false, length = 40)
  var caseNumber: String,
  @Column(name = "police_station", length = 160)
  var policeStation: String? = null,
  @Column(name = "fir_number", length = 60)
  var firNumber: String? = null,
  @Column(name = "brought_by", length = 160)
  var broughtBy: String? = null,
  @Column(name = "injury_type", length = 80)
  var injuryType: String? = null,
  @Column(name = "informed_police_at")
  var informedPoliceAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
  @Column(name = "registered_by")
  var registeredBy: UUID? = null,
  @Column(name = "police_intimation_status", nullable = false, length = 20)
  var policeIntimationStatus: String = "PENDING",
  @Column(name = "police_intimation_ref", length = 120)
  var policeIntimationRef: String? = null,
  @Column(name = "brought_at")
  var broughtAt: Instant? = null,
  @Column(name = "department", length = 120)
  var department: String? = null,
) : BaseEntity()

/** Birth register under the Registration of Births and Deaths Act. */
@Entity
@Table(name = "birth_register", schema = "statutory")
class BirthRegister(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "mother_patient_id", nullable = false)
  var motherPatientId: UUID,
  @Column(name = "registration_number", nullable = false, length = 40)
  var registrationNumber: String,
  @Column(name = "baby_sex", nullable = false, length = 10)
  var babySex: String,
  @Column(name = "birth_at", nullable = false)
  var birthAt: Instant,
  @Column(name = "weight_grams")
  var weightGrams: Int? = null,
  @Column(name = "delivery_type", length = 40)
  var deliveryType: String? = null,
  @Column(name = "informant", length = 160)
  var informant: String? = null,
  @Column(name = "registered_by")
  var registeredBy: UUID? = null,
  @Column(name = "baby_name", length = 200)
  var babyName: String? = null,
  @Column(name = "mother_name", length = 200)
  var motherName: String? = null,
  @Column(name = "father_name", length = 200)
  var fatherName: String? = null,
  @Column(name = "place_of_birth", length = 200)
  var placeOfBirth: String? = null,
  @Column(name = "municipal_registration_no", length = 80)
  var municipalRegistrationNo: String? = null,
  @Column(name = "municipal_status", nullable = false, length = 20)
  var municipalStatus: String = "PENDING",
  @Column(name = "municipal_reported_at")
  var municipalReportedAt: Instant? = null,
) : BaseEntity()

/** Death register. */
@Entity
@Table(name = "death_register", schema = "statutory")
class DeathRegister(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "registration_number", nullable = false, length = 40)
  var registrationNumber: String,
  @Column(name = "death_at", nullable = false)
  var deathAt: Instant,
  @Column(name = "immediate_cause", nullable = false, length = 255)
  var immediateCause: String,
  @Column(name = "antecedent_cause", length = 255)
  var antecedentCause: String? = null,
  @Column(name = "manner", length = 40)
  var manner: String? = null,
  @Column(name = "informant", length = 160)
  var informant: String? = null,
  @Column(name = "registered_by")
  var registeredBy: UUID? = null,
  @Column(name = "age_at_death", length = 40)
  var ageAtDeath: String? = null,
  @Column(name = "sex", length = 20)
  var sex: String? = null,
  @Column(name = "place_of_death", length = 200)
  var placeOfDeath: String? = null,
  @Column(name = "municipal_registration_no", length = 80)
  var municipalRegistrationNo: String? = null,
  @Column(name = "municipal_status", nullable = false, length = 20)
  var municipalStatus: String = "PENDING",
  @Column(name = "municipal_reported_at")
  var municipalReportedAt: Instant? = null,
) : BaseEntity()

/** Bio-medical waste log (BMW Management Rules 2016). */
@Entity
@Table(name = "bmw_log", schema = "statutory")
class BmwLog(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "category", nullable = false, length = 20)
  var category: String,
  @Column(name = "weight_kg", nullable = false, precision = 10, scale = 3)
  var weightKg: BigDecimal,
  @Column(name = "manifest_number", length = 60)
  var manifestNumber: String? = null,
  @Column(name = "handed_to", length = 160)
  var handedTo: String? = null,
  @Column(name = "collected_at", nullable = false)
  var collectedAt: Instant,
  @Column(name = "recorded_by")
  var recordedBy: UUID? = null,
  @Column(name = "bin_color", length = 20)
  var binColor: String? = null,
  @Column(name = "department", length = 120)
  var department: String? = null,
  @Column(name = "barcode", length = 80)
  var barcode: String? = null,
  @Column(name = "cbm_operator", length = 160)
  var cbmOperator: String? = null,
  @Column(name = "transport_vehicle", length = 80)
  var transportVehicle: String? = null,
  @Column(name = "manifest_status", nullable = false, length = 20)
  var manifestStatus: String = "OPEN",
  @Column(name = "manifest_id")
  var manifestId: UUID? = null,
) : BaseEntity()

/** IDSP notification of a notifiable disease. */
@Entity
@Table(name = "idsp_notification", schema = "statutory")
class IdspNotification(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "disease_code", nullable = false, length = 40)
  var diseaseCode: String,
  @Column(name = "notified_at", nullable = false)
  var notifiedAt: Instant,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "NOTIFIED",
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
  @Column(name = "registered_by")
  var registeredBy: UUID? = null,
  @Column(name = "patient_name", length = 200)
  var patientName: String? = null,
  @Column(name = "age", length = 20)
  var age: String? = null,
  @Column(name = "sex", length = 20)
  var sex: String? = null,
  @Column(name = "address", length = 400)
  var address: String? = null,
  @Column(name = "reporting_week", length = 10)
  var reportingWeek: String? = null,
  @Column(name = "facility_code", length = 80)
  var facilityCode: String? = null,
  @Column(name = "portal_reference", length = 120)
  var portalReference: String? = null,
  @Column(name = "reported_to_portal_at")
  var reportedToPortalAt: Instant? = null,
) : BaseEntity()
