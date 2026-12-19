package com.squamed.core.receptionqueue.repository

import com.squamed.core.receptionqueue.domain.EmergencyDutyRoster
import com.squamed.core.receptionqueue.domain.ExternalReferral
import com.squamed.core.receptionqueue.domain.ExternalReferralCommission
import com.squamed.core.receptionqueue.domain.OpdCasePaper
import com.squamed.core.receptionqueue.domain.OpdFeeRule
import com.squamed.core.receptionqueue.domain.OpdSession
import com.squamed.core.receptionqueue.domain.VisitingConsultant
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDate
import java.util.UUID

interface OpdFeeRuleRepository : JpaRepository<OpdFeeRule, UUID> {
  fun findByHospitalIdOrderByCaseTypeAscCreatedAtAsc(hospitalId: UUID): List<OpdFeeRule>

  fun findByHospitalIdAndActiveTrue(hospitalId: UUID): List<OpdFeeRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpdFeeRule?
}

interface OpdCasePaperRepository : JpaRepository<OpdCasePaper, UUID> {
  fun findByHospitalIdAndVisitId(
    hospitalId: UUID,
    visitId: UUID,
  ): OpdCasePaper?

  fun findByHospitalIdAndPatientIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    patientId: UUID,
  ): List<OpdCasePaper>
}

interface ExternalReferralRepository : JpaRepository<ExternalReferral, UUID> {
  @Query(
    "select r from ExternalReferral r where r.hospitalId = :hid " +
      "and (:status is null or r.status = :status) " +
      "and (:patientId is null or r.patientId = :patientId) order by r.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
  ): List<ExternalReferral>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ExternalReferral?

  fun findTopByHospitalIdAndReferralNumberStartingWithOrderByReferralNumberDesc(
    hospitalId: UUID,
    prefix: String,
  ): ExternalReferral?
}

interface ExternalReferralCommissionRepository : JpaRepository<ExternalReferralCommission, UUID> {
  fun findByHospitalIdAndReferralIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    referralId: UUID,
  ): List<ExternalReferralCommission>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ExternalReferralCommission?

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ExternalReferralCommission>
}

interface OpdSessionRepository : JpaRepository<OpdSession, UUID> {
  fun findByHospitalIdOrderByWeekdayAscStartTimeAsc(hospitalId: UUID): List<OpdSession>

  fun findByHospitalIdAndActiveTrue(hospitalId: UUID): List<OpdSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpdSession?
}

interface VisitingConsultantRepository : JpaRepository<VisitingConsultant, UUID> {
  fun findByHospitalIdOrderByFullNameAsc(hospitalId: UUID): List<VisitingConsultant>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VisitingConsultant?
}

interface EmergencyDutyRosterRepository : JpaRepository<EmergencyDutyRoster, UUID> {
  fun findByHospitalIdAndDutyDateBetweenOrderByDutyDateAscShiftAsc(
    hospitalId: UUID,
    from: LocalDate,
    to: LocalDate,
  ): List<EmergencyDutyRoster>

  fun findByHospitalIdOrderByDutyDateDesc(hospitalId: UUID): List<EmergencyDutyRoster>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmergencyDutyRoster?
}
