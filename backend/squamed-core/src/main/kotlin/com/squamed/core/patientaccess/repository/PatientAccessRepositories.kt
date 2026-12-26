package com.squamed.core.patientaccess.repository

import com.squamed.core.patientaccess.domain.CaregiverAccess
import com.squamed.core.patientaccess.domain.PatientAccessAbhaLink
import com.squamed.core.patientaccess.domain.PatientAppointment
import com.squamed.core.patientaccess.domain.PatientConsentPref
import com.squamed.core.patientaccess.domain.PatientDocumentAccess
import com.squamed.core.patientaccess.domain.PatientGrievance
import com.squamed.core.patientaccess.domain.PatientPayment
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PatientAccessAbhaLinkRepository : JpaRepository<PatientAccessAbhaLink, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientAccessAbhaLink>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientAccessAbhaLink?
}

interface PatientAppointmentRepository : JpaRepository<PatientAppointment, UUID> {
  fun findByHospitalIdOrderByAppointmentDateDesc(hospitalId: UUID): List<PatientAppointment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientAppointment?
}

interface PatientPaymentRepository : JpaRepository<PatientPayment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientPayment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientPayment?

  fun countByHospitalIdAndStatus(
    hospitalId: UUID,
    status: String,
  ): Long
}

interface CaregiverAccessRepository : JpaRepository<CaregiverAccess, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CaregiverAccess>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CaregiverAccess?
}

interface PatientGrievanceRepository : JpaRepository<PatientGrievance, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientGrievance>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientGrievance?
}

interface PatientDocumentAccessRepository : JpaRepository<PatientDocumentAccess, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientDocumentAccess>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientDocumentAccess?
}

interface PatientConsentPrefRepository : JpaRepository<PatientConsentPref, UUID> {
  fun findByHospitalIdOrderByUpdatedAtDesc(hospitalId: UUID): List<PatientConsentPref>

  fun findByHospitalIdAndPatientId(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientConsentPref?
}
