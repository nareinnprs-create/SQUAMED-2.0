package com.squamed.core.patient.repository

import com.squamed.core.patient.domain.PatientDocument
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PatientDocumentRepository : JpaRepository<PatientDocument, UUID> {
  fun findByPatientIdOrderByCreatedAtDesc(patientId: UUID): List<PatientDocument>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientDocument>

  fun findByHospitalIdAndPatientIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    patientId: UUID,
  ): List<PatientDocument>

  fun findByHospitalIdAndOcrStatusOrderByCreatedAtDesc(
    hospitalId: UUID,
    ocrStatus: String,
  ): List<PatientDocument>
}
