package com.squamed.core.dpdp.service

import com.squamed.core.patient.domain.PatientRecord

/** DPDP erasure: anonymises direct identifiers on the patient record while keeping the clinical record. */
object DpdpErasure {
  val ANONYMISED_FIELDS =
    listOf(
      "name",
      "phone",
      "alternatePhone",
      "email",
      "address",
      "emergencyContact",
      "identifiers",
      "contactPoints",
      "addresses",
      "abhaLinks",
    )

  fun applyTo(patient: PatientRecord): List<String> {
    patient.firstName = "ERASED"
    patient.middleName = null
    patient.lastName = patient.mrn
    patient.preferredName = null
    patient.externalId = null
    patient.phone = null
    patient.alternatePhone = null
    patient.email = null
    patient.addressLine1 = null
    patient.addressLine2 = null
    patient.city = null
    patient.country = null
    patient.postalCode = null
    patient.emergencyContactName = null
    patient.emergencyContactPhone = null
    patient.emergencyContactRelation = null
    patient.fatherName = null
    patient.spouseName = null
    patient.qid = null
    patient.passportNumber = null
    patient.idType = null
    patient.idNumber = null
    patient.photoUrl = null
    patient.occupation = null
    patient.recordsStatus = "ERASED"
    return ANONYMISED_FIELDS
  }
}
