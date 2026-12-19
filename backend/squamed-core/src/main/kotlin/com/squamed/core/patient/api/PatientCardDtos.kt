package com.squamed.core.patient.api

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class PatientCardHospitalView(
  val id: UUID? = null,
  val name: String,
  val code: String? = null,
  val addressLine1: String? = null,
  val addressLine2: String? = null,
  val city: String? = null,
  val phone: String? = null,
  val email: String? = null,
  val licenseNumber: String? = null,
)

data class PatientCardView(
  val patientId: UUID,
  val mrn: String,
  val name: String,
  val firstName: String,
  val lastName: String,
  val dateOfBirth: LocalDate?,
  val ageYears: Int?,
  val gender: String?,
  val bloodGroup: String?,
  val phone: String?,
  val address: String?,
  val city: String?,
  val qid: String?,
  val fatherName: String?,
  val spouseName: String?,
  val identifiers: List<String> = emptyList(),
  val hospital: PatientCardHospitalView? = null,
  val barcodeValue: String,
  val qrPayload: String,
  val issuedAt: Instant,
)
