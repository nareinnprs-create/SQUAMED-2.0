package com.squamed.core.admissionrcm.repository

import com.squamed.core.admissionrcm.domain.AdmissionBillingLink
import com.squamed.core.admissionrcm.domain.AdmissionConsent
import com.squamed.core.admissionrcm.domain.AdmissionDepositLink
import com.squamed.core.admissionrcm.domain.AdmissionEstimate
import com.squamed.core.admissionrcm.domain.AdmissionPackageLink
import com.squamed.core.admissionrcm.domain.AttendantPass
import com.squamed.core.admissionrcm.domain.ClaimDeduction
import com.squamed.core.admissionrcm.domain.CreditLedgerEntry
import com.squamed.core.admissionrcm.domain.CreditPatient
import com.squamed.core.admissionrcm.domain.DischargeClaimPacket
import com.squamed.core.admissionrcm.domain.DischargeException
import com.squamed.core.admissionrcm.domain.DoctorVisitCharge
import com.squamed.core.admissionrcm.domain.FinalBillReconciliation
import com.squamed.core.admissionrcm.domain.TreatingTeamMember
import com.squamed.core.admissionrcm.domain.WardStockIssue
import com.squamed.core.admissionrcm.domain.WardStockItem
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDate
import java.util.UUID

interface AdmissionConsentRepository : JpaRepository<AdmissionConsent, UUID> {
  fun findByAdmissionIdOrderByCreatedAtDesc(admissionId: UUID): List<AdmissionConsent>

  fun findFirstByAdmissionIdAndConsentTypeOrderByCreatedAtDesc(
    admissionId: UUID,
    consentType: String,
  ): AdmissionConsent?
}

interface AdmissionPackageRepository : JpaRepository<AdmissionPackageLink, UUID> {
  fun findByAdmissionIdOrderBySelectedAtDesc(admissionId: UUID): List<AdmissionPackageLink>

  fun findFirstByAdmissionIdAndStatusOrderBySelectedAtDesc(
    admissionId: UUID,
    status: String,
  ): AdmissionPackageLink?
}

interface AdmissionDepositRepository : JpaRepository<AdmissionDepositLink, UUID> {
  fun findByAdmissionIdOrderByReceivedAtDesc(admissionId: UUID): List<AdmissionDepositLink>

  fun findByAdmissionIdAndStatus(
    admissionId: UUID,
    status: String,
  ): List<AdmissionDepositLink>

  fun findByIdAndAdmissionId(
    id: UUID,
    admissionId: UUID,
  ): AdmissionDepositLink?

  fun findByDepositId(depositId: UUID): AdmissionDepositLink?
}

interface CreditPatientRepository : JpaRepository<CreditPatient, UUID> {
  fun findByHospitalIdAndPatientId(
    hospitalId: UUID,
    patientId: UUID,
  ): CreditPatient?

  fun findByHospitalIdOrderByOutstandingDesc(hospitalId: UUID): List<CreditPatient>
}

interface CreditLedgerEntryRepository : JpaRepository<CreditLedgerEntry, UUID> {
  fun findByHospitalIdAndPatientIdOrderByRecordedAtDesc(
    hospitalId: UUID,
    patientId: UUID,
  ): List<CreditLedgerEntry>

  fun findByCreditPatientIdOrderByRecordedAtDesc(creditPatientId: UUID): List<CreditLedgerEntry>

  fun findFirstByAdmissionIdAndEntryTypeAndReference(
    admissionId: UUID,
    entryType: String,
    reference: String,
  ): CreditLedgerEntry?
}

interface TreatingTeamRepository : JpaRepository<TreatingTeamMember, UUID> {
  fun findByAdmissionIdOrderByAddedAtAsc(admissionId: UUID): List<TreatingTeamMember>

  fun findByAdmissionIdAndActiveTrueOrderByAddedAtAsc(admissionId: UUID): List<TreatingTeamMember>

  fun findByIdAndAdmissionId(
    id: UUID,
    admissionId: UUID,
  ): TreatingTeamMember?

  fun findFirstByAdmissionIdAndDoctorIdAndRoleAndActiveTrue(
    admissionId: UUID,
    doctorId: UUID,
    role: String,
  ): TreatingTeamMember?
}

interface DoctorVisitChargeRepository : JpaRepository<DoctorVisitCharge, UUID> {
  fun findByAdmissionIdOrderByVisitDateDescBilledAtDesc(admissionId: UUID): List<DoctorVisitCharge>

  @Query(
    """
    select c from DoctorVisitCharge c
    where c.admissionId = :admissionId and c.visitDate = :visitDate and c.visitType = :visitType
      and c.doctorId = :doctorId
    """,
  )
  fun findExisting(
    @Param("admissionId") admissionId: UUID,
    @Param("visitDate") visitDate: LocalDate,
    @Param("visitType") visitType: String,
    @Param("doctorId") doctorId: UUID,
  ): List<DoctorVisitCharge>
}

interface AttendantPassRepository : JpaRepository<AttendantPass, UUID> {
  fun findByAdmissionIdOrderByIssuedAtDesc(admissionId: UUID): List<AttendantPass>

  fun findByIdAndAdmissionId(
    id: UUID,
    admissionId: UUID,
  ): AttendantPass?

  fun findByAdmissionIdAndStatus(
    admissionId: UUID,
    status: String,
  ): List<AttendantPass>
}

interface AdmissionBillingLinkRepository : JpaRepository<AdmissionBillingLink, UUID> {
  fun findByAdmissionIdOrderByCreatedAtDesc(admissionId: UUID): List<AdmissionBillingLink>

  fun findByChargeId(chargeId: UUID): List<AdmissionBillingLink>

  fun findByAdmissionIdAndDeviationTrue(admissionId: UUID): List<AdmissionBillingLink>
}

interface AdmissionEstimateRepository : JpaRepository<AdmissionEstimate, UUID> {
  fun findByAdmissionIdOrderByCreatedAtDesc(admissionId: UUID): List<AdmissionEstimate>

  fun findFirstByAdmissionIdOrderByCreatedAtDesc(admissionId: UUID): AdmissionEstimate?
}

interface WardStockItemRepository : JpaRepository<WardStockItem, UUID> {
  fun findByHospitalIdOrderByItemNameAsc(hospitalId: UUID): List<WardStockItem>

  fun findByHospitalIdAndWardIdOrderByItemNameAsc(
    hospitalId: UUID,
    wardId: UUID,
  ): List<WardStockItem>

  fun findByHospitalIdAndWardIdAndItemCode(
    hospitalId: UUID,
    wardId: UUID,
    itemCode: String,
  ): WardStockItem?

  fun findByHospitalIdAndWardIdIsNullAndItemCode(
    hospitalId: UUID,
    itemCode: String,
  ): WardStockItem?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WardStockItem?
}

interface WardStockIssueRepository : JpaRepository<WardStockIssue, UUID> {
  fun findByAdmissionIdOrderByIssuedAtDesc(admissionId: UUID): List<WardStockIssue>

  fun findByIdAndAdmissionId(
    id: UUID,
    admissionId: UUID,
  ): WardStockIssue?
}

interface DischargeClaimPacketRepository : JpaRepository<DischargeClaimPacket, UUID> {
  fun findByAdmissionId(admissionId: UUID): DischargeClaimPacket?

  fun findByAdmissionIdAndHospitalId(
    admissionId: UUID,
    hospitalId: UUID,
  ): DischargeClaimPacket?

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DischargeClaimPacket>
}

interface ClaimDeductionRepository : JpaRepository<ClaimDeduction, UUID> {
  fun findByAdmissionIdOrderByRecordedAtDesc(admissionId: UUID): List<ClaimDeduction>

  fun findByPacketIdOrderByRecordedAtDesc(packetId: UUID): List<ClaimDeduction>

  fun findByIdAndAdmissionId(
    id: UUID,
    admissionId: UUID,
  ): ClaimDeduction?
}

interface FinalBillReconciliationRepository : JpaRepository<FinalBillReconciliation, UUID> {
  fun findByAdmissionId(admissionId: UUID): FinalBillReconciliation?

  fun findByAdmissionIdAndHospitalId(
    admissionId: UUID,
    hospitalId: UUID,
  ): FinalBillReconciliation?

  fun findByHospitalIdOrderByReconciledAtDesc(hospitalId: UUID): List<FinalBillReconciliation>
}

interface DischargeExceptionRepository : JpaRepository<DischargeException, UUID> {
  fun findByAdmissionId(admissionId: UUID): DischargeException?

  fun findByAdmissionIdAndHospitalId(
    admissionId: UUID,
    hospitalId: UUID,
  ): DischargeException?
}
