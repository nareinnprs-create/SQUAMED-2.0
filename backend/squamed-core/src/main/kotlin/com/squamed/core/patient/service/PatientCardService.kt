package com.squamed.core.patient.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.dpdp.service.AadhaarMask
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.patient.api.PatientCardHospitalView
import com.squamed.core.patient.api.PatientCardView
import com.squamed.core.patient.repository.PatientIdentifierRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.util.UUID

/** Patient identity card payload with barcode/QR for front-desk printing. */
@Service
class PatientCardService(
  private val patientRecordRepository: PatientRecordRepository,
  private val patientIdentifierRepository: PatientIdentifierRepository,
  private val hospitalRepository: HospitalRepository,
) {
  @Transactional(readOnly = true)
  fun card(
    patientId: UUID,
    hospitalId: UUID?,
  ): PatientCardView {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }
    requireSameHospital(hospitalId, patient.hospitalId)
    val hospital = patient.hospitalId?.let { hospitalRepository.findById(it).orElse(null) }
    val age =
      patient.ageYears ?: runCatching {
        Period.between(patient.dateOfBirth, LocalDate.now()).years.coerceAtLeast(0)
      }.getOrDefault(0)
    val address =
      listOfNotNull(patient.addressLine1, patient.addressLine2, patient.city, patient.postalCode)
        .filter { it.isNotBlank() }
        .joinToString(", ")
        .ifEmpty { null }
    val identifiers =
      patientIdentifierRepository.findByPatientId(patientId).map {
        "${it.idType}: ${AadhaarMask.mask(it.idType, it.idValue)}"
      }
    val name =
      listOfNotNull(patient.title, patient.firstName, patient.middleName, patient.lastName)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { patient.mrn }
    val barcodeValue = patient.mrn
    val qrPayload = "SQM-PAT:${hospital?.code.orEmpty()}:${patient.mrn}:${patient.id}"
    return PatientCardView(
      patientId = patientId,
      mrn = patient.mrn,
      name = name,
      firstName = patient.firstName,
      lastName = patient.lastName,
      dateOfBirth = patient.dateOfBirth,
      ageYears = age,
      gender = patient.gender,
      bloodGroup = patient.bloodGroup,
      phone = patient.phone,
      address = address,
      city = patient.city,
      qid = patient.qid,
      fatherName = patient.fatherName,
      spouseName = patient.spouseName,
      identifiers = identifiers,
      hospital =
        hospital?.let {
          PatientCardHospitalView(
            id = it.id,
            name = it.name,
            code = it.code,
            addressLine1 = it.addressLine1,
            addressLine2 = it.addressLine2,
            city = it.city,
            phone = it.phone,
            email = it.email,
            licenseNumber = it.licenseNumber,
          )
        },
      barcodeValue = barcodeValue,
      qrPayload = qrPayload,
      issuedAt = Instant.now(),
    )
  }
}
