package com.squamed.core.maternalchild.repository

import com.squamed.core.maternalchild.domain.MatChildCtgRecord
import com.squamed.core.maternalchild.domain.MatChildDeliveryRecord
import com.squamed.core.maternalchild.domain.MatChildGrowthChartEntry
import com.squamed.core.maternalchild.domain.MatChildHighRiskPregnancy
import com.squamed.core.maternalchild.domain.MatChildImnciAssessment
import com.squamed.core.maternalchild.domain.MatChildKmcRecord
import com.squamed.core.maternalchild.domain.MatChildMalnutritionRecord
import com.squamed.core.maternalchild.domain.MatChildMcpCardEntry
import com.squamed.core.maternalchild.domain.MatChildMtpCase
import com.squamed.core.maternalchild.domain.MatChildNicuAdmission
import com.squamed.core.maternalchild.domain.MatChildPaediatricDoseCheck
import com.squamed.core.maternalchild.domain.MatChildPartogram
import com.squamed.core.maternalchild.domain.MatChildPcpndtForm
import com.squamed.core.maternalchild.domain.MatChildReferralTransport
import com.squamed.core.maternalchild.domain.MatChildUipImmunization
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface MatChildHighRiskPregnancyRepository : JpaRepository<MatChildHighRiskPregnancy, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildHighRiskPregnancy>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildHighRiskPregnancy?
}

interface MatChildPartogramRepository : JpaRepository<MatChildPartogram, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildPartogram>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildPartogram?
}

interface MatChildCtgRecordRepository : JpaRepository<MatChildCtgRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildCtgRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildCtgRecord?
}

interface MatChildDeliveryRecordRepository : JpaRepository<MatChildDeliveryRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildDeliveryRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildDeliveryRecord?
}

interface MatChildMtpCaseRepository : JpaRepository<MatChildMtpCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildMtpCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildMtpCase?
}

interface MatChildPcpndtFormRepository : JpaRepository<MatChildPcpndtForm, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildPcpndtForm>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildPcpndtForm?
}

interface MatChildNicuAdmissionRepository : JpaRepository<MatChildNicuAdmission, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildNicuAdmission>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildNicuAdmission?
}

interface MatChildKmcRecordRepository : JpaRepository<MatChildKmcRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildKmcRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildKmcRecord?
}

interface MatChildMcpCardEntryRepository : JpaRepository<MatChildMcpCardEntry, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildMcpCardEntry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildMcpCardEntry?
}

interface MatChildReferralTransportRepository : JpaRepository<MatChildReferralTransport, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildReferralTransport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildReferralTransport?
}

interface MatChildImnciAssessmentRepository : JpaRepository<MatChildImnciAssessment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildImnciAssessment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildImnciAssessment?
}

interface MatChildMalnutritionRecordRepository : JpaRepository<MatChildMalnutritionRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildMalnutritionRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildMalnutritionRecord?
}

interface MatChildUipImmunizationRepository : JpaRepository<MatChildUipImmunization, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildUipImmunization>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildUipImmunization?
}

interface MatChildGrowthChartEntryRepository : JpaRepository<MatChildGrowthChartEntry, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildGrowthChartEntry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildGrowthChartEntry?
}

interface MatChildPaediatricDoseCheckRepository : JpaRepository<MatChildPaediatricDoseCheck, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MatChildPaediatricDoseCheck>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MatChildPaediatricDoseCheck?
}
