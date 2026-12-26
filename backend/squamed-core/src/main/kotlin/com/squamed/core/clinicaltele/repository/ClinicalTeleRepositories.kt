package com.squamed.core.clinicaltele.repository

import com.squamed.core.clinicaltele.domain.ClinicalTeleCallback
import com.squamed.core.clinicaltele.domain.ClinicalTeleConsent
import com.squamed.core.clinicaltele.domain.ClinicalTeleMonitoringEnrollment
import com.squamed.core.clinicaltele.domain.ClinicalTeleMonitoringReading
import com.squamed.core.clinicaltele.domain.ClinicalTeleVideoRecording
import com.squamed.core.clinicaltele.domain.ClinicalTeleVideoSession
import com.squamed.core.clinicaltele.domain.ClinicalTelephonyCall
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ClinicalTeleVideoSessionRepository : JpaRepository<ClinicalTeleVideoSession, UUID> {
  fun findByHospitalIdOrderByScheduledAtDesc(hospitalId: UUID): List<ClinicalTeleVideoSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinicalTeleVideoSession?
}

interface ClinicalTelephonyCallRepository : JpaRepository<ClinicalTelephonyCall, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinicalTelephonyCall>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinicalTelephonyCall?
}

interface ClinicalTeleMonitoringEnrollmentRepository : JpaRepository<ClinicalTeleMonitoringEnrollment, UUID> {
  fun findByHospitalIdOrderByEnrolledAtDesc(hospitalId: UUID): List<ClinicalTeleMonitoringEnrollment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinicalTeleMonitoringEnrollment?
}

interface ClinicalTeleMonitoringReadingRepository : JpaRepository<ClinicalTeleMonitoringReading, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<ClinicalTeleMonitoringReading>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinicalTeleMonitoringReading?
}

interface ClinicalTeleVideoRecordingRepository : JpaRepository<ClinicalTeleVideoRecording, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinicalTeleVideoRecording>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinicalTeleVideoRecording?
}

interface ClinicalTeleCallbackRepository : JpaRepository<ClinicalTeleCallback, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinicalTeleCallback>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinicalTeleCallback?
}

interface ClinicalTeleConsentRepository : JpaRepository<ClinicalTeleConsent, UUID> {
  fun findByHospitalIdOrderByCapturedAtDesc(hospitalId: UUID): List<ClinicalTeleConsent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinicalTeleConsent?
}
