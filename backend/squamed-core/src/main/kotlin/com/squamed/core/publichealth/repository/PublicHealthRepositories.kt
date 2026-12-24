package com.squamed.core.publichealth.repository

import com.squamed.core.publichealth.domain.NationalProgramMaster
import com.squamed.core.publichealth.domain.NotifiableCase
import com.squamed.core.publichealth.domain.NotifiableDiseaseMaster
import com.squamed.core.publichealth.domain.OutbreakAlert
import com.squamed.core.publichealth.domain.ProgramEnrollment
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface NotifiableDiseaseMasterRepository : JpaRepository<NotifiableDiseaseMaster, String> {
  fun findByIsActiveTrueOrderBySortOrderAscNameAsc(): List<NotifiableDiseaseMaster>
}

interface NotifiableCaseRepository : JpaRepository<NotifiableCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<NotifiableCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): NotifiableCase?
}

interface OutbreakAlertRepository : JpaRepository<OutbreakAlert, UUID> {
  fun findByHospitalIdOrderByDetectedAtDesc(hospitalId: UUID): List<OutbreakAlert>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OutbreakAlert?
}

interface NationalProgramMasterRepository : JpaRepository<NationalProgramMaster, String> {
  fun findByIsActiveTrueOrderBySortOrderAscNameAsc(): List<NationalProgramMaster>
}

interface ProgramEnrollmentRepository : JpaRepository<ProgramEnrollment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ProgramEnrollment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProgramEnrollment?
}
