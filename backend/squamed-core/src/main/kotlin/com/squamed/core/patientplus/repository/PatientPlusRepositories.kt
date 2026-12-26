package com.squamed.core.patientplus.repository

import com.squamed.core.patientplus.domain.PatientPlusAttendantPass
import com.squamed.core.patientplus.domain.PatientPlusHomeCareRequest
import com.squamed.core.patientplus.domain.PatientPlusInternationalDeskCase
import com.squamed.core.patientplus.domain.PatientPlusPatientEducationItem
import com.squamed.core.patientplus.domain.PatientPlusPriceTransparencyItem
import com.squamed.core.patientplus.domain.PatientPlusQueueWaitCommunication
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PatientPlusAttendantPassRepository : JpaRepository<PatientPlusAttendantPass, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientPlusAttendantPass>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientPlusAttendantPass?
}

interface PatientPlusInternationalDeskCaseRepository : JpaRepository<PatientPlusInternationalDeskCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientPlusInternationalDeskCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientPlusInternationalDeskCase?
}

interface PatientPlusPriceTransparencyItemRepository : JpaRepository<PatientPlusPriceTransparencyItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientPlusPriceTransparencyItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientPlusPriceTransparencyItem?
}

interface PatientPlusQueueWaitCommunicationRepository : JpaRepository<PatientPlusQueueWaitCommunication, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientPlusQueueWaitCommunication>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientPlusQueueWaitCommunication?
}

interface PatientPlusPatientEducationItemRepository : JpaRepository<PatientPlusPatientEducationItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientPlusPatientEducationItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientPlusPatientEducationItem?
}

interface PatientPlusHomeCareRequestRepository : JpaRepository<PatientPlusHomeCareRequest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientPlusHomeCareRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientPlusHomeCareRequest?
}
