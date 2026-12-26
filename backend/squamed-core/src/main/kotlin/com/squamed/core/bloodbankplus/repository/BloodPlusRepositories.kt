package com.squamed.core.bloodbankplus.repository

import com.squamed.core.bloodbankplus.domain.BloodPlusComponent
import com.squamed.core.bloodbankplus.domain.BloodPlusCrossmatch
import com.squamed.core.bloodbankplus.domain.BloodPlusDonorAppointment
import com.squamed.core.bloodbankplus.domain.BloodPlusDonorCamp
import com.squamed.core.bloodbankplus.domain.BloodPlusEraktkoshSubmission
import com.squamed.core.bloodbankplus.domain.BloodPlusHemovigilanceReport
import com.squamed.core.bloodbankplus.domain.BloodPlusIssue
import com.squamed.core.bloodbankplus.domain.BloodPlusLicenceRegister
import com.squamed.core.bloodbankplus.domain.BloodPlusNatTest
import com.squamed.core.bloodbankplus.domain.BloodPlusReactionReport
import com.squamed.core.bloodbankplus.domain.BloodPlusReturn
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface BloodPlusDonorCampRepository : JpaRepository<BloodPlusDonorCamp, UUID> {
  fun findByHospitalIdOrderByCampDateDesc(hospitalId: UUID): List<BloodPlusDonorCamp>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BloodPlusDonorCamp?
}

interface BloodPlusDonorAppointmentRepository : JpaRepository<BloodPlusDonorAppointment, UUID> {
  fun findByHospitalIdOrderByAppointmentAtDesc(hospitalId: UUID): List<BloodPlusDonorAppointment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BloodPlusDonorAppointment?
}

interface BloodPlusComponentRepository : JpaRepository<BloodPlusComponent, UUID> {
  fun findByHospitalIdOrderByExpiryDateAsc(hospitalId: UUID): List<BloodPlusComponent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BloodPlusComponent?
}

interface BloodPlusNatTestRepository : JpaRepository<BloodPlusNatTest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<BloodPlusNatTest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BloodPlusNatTest?
}

interface BloodPlusCrossmatchRepository : JpaRepository<BloodPlusCrossmatch, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<BloodPlusCrossmatch>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BloodPlusCrossmatch?
}

interface BloodPlusIssueRepository : JpaRepository<BloodPlusIssue, UUID> {
  fun findByHospitalIdOrderByIssuedAtDesc(hospitalId: UUID): List<BloodPlusIssue>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BloodPlusIssue?
}

interface BloodPlusReturnRepository : JpaRepository<BloodPlusReturn, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<BloodPlusReturn>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BloodPlusReturn?
}

interface BloodPlusReactionReportRepository : JpaRepository<BloodPlusReactionReport, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<BloodPlusReactionReport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BloodPlusReactionReport?
}

interface BloodPlusHemovigilanceReportRepository : JpaRepository<BloodPlusHemovigilanceReport, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<BloodPlusHemovigilanceReport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BloodPlusHemovigilanceReport?
}

interface BloodPlusEraktkoshSubmissionRepository : JpaRepository<BloodPlusEraktkoshSubmission, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<BloodPlusEraktkoshSubmission>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BloodPlusEraktkoshSubmission?
}

interface BloodPlusLicenceRegisterRepository : JpaRepository<BloodPlusLicenceRegister, UUID> {
  fun findByHospitalIdOrderByValidUntilAsc(hospitalId: UUID): List<BloodPlusLicenceRegister>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BloodPlusLicenceRegister?
}
