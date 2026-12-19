package com.squamed.core.encounter.api

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class PrescriptionPrintHospitalView(
  val name: String,
  val legalName: String? = null,
  val addressLine1: String? = null,
  val addressLine2: String? = null,
  val city: String? = null,
  val region: String? = null,
  val postalCode: String? = null,
  val phone: String? = null,
  val email: String? = null,
  val licenseNumber: String? = null,
)

data class PrescriptionPrintPatientView(
  val patientId: UUID,
  val mrn: String,
  val name: String,
  val ageYears: Int? = null,
  val dateOfBirth: LocalDate? = null,
  val dobEstimated: Boolean = false,
  val gender: String? = null,
  val phone: String? = null,
)

data class PrescriptionPrintDoctorView(
  val doctorId: UUID? = null,
  val name: String? = null,
  val registrationNumber: String? = null,
  val qualification: String? = null,
)

data class PrescriptionPrintItemView(
  val id: UUID?,
  val drugName: String,
  val genericName: String? = null,
  val brandName: String? = null,
  val strength: String? = null,
  val form: String? = null,
  val dose: String? = null,
  val frequency: String? = null,
  val frequencyCode: String? = null,
  val route: String? = null,
  val duration: String? = null,
  val quantity: Int? = null,
  val instructions: String? = null,
  val isPrn: Boolean = false,
  val scheduleClass: String? = null,
  val scheduleNotation: String? = null,
  val highAlert: Boolean = false,
  val chemo: Boolean = false,
  val secondCheckerName: String? = null,
)

data class PrescriptionPrintView(
  val encounterId: UUID,
  val hospital: PrescriptionPrintHospitalView,
  val patient: PrescriptionPrintPatientView,
  val doctor: PrescriptionPrintDoctorView,
  val encounterDate: Instant? = null,
  val diagnosisSummary: String? = null,
  val items: List<PrescriptionPrintItemView> = emptyList(),
  val scheduleHNotation: String? = null,
  val followUpDate: LocalDate? = null,
  val followUpAdvice: String? = null,
  val signatureLabel: String = "Signature of Registered Medical Practitioner",
  val printedAt: Instant = Instant.now(),
)
