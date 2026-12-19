package com.squamed.core.insurance.repository

import com.squamed.core.insurance.domain.Claim
import com.squamed.core.insurance.domain.ClaimDenial
import com.squamed.core.insurance.domain.ClaimLine
import com.squamed.core.insurance.domain.ClaimStatusHistory
import com.squamed.core.insurance.domain.InsurancePolicy
import com.squamed.core.insurance.domain.Payer
import com.squamed.core.insurance.domain.Preauth
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface PayerRepository : JpaRepository<Payer, UUID> {
  fun findByHospitalIdOrderByCodeAsc(hospitalId: UUID): List<Payer>

  fun findByHospitalIdAndCode(
    hospitalId: UUID,
    code: String,
  ): Payer?
}

interface InsurancePolicyRepository : JpaRepository<InsurancePolicy, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InsurancePolicy?

  fun findByHospitalIdAndPatientIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    patientId: UUID,
  ): List<InsurancePolicy>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InsurancePolicy>

  fun findByHospitalIdAndPolicyNumber(
    hospitalId: UUID,
    policyNumber: String,
  ): InsurancePolicy?
}

interface PreauthRepository : JpaRepository<Preauth, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Preauth?

  fun findByHospitalIdOrderByRequestedAtDesc(hospitalId: UUID): List<Preauth>

  fun findByPolicyIdAndStatus(
    policyId: UUID,
    status: String,
  ): List<Preauth>
}

interface ClaimRepository : JpaRepository<Claim, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Claim?

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Claim>

  fun findByInvoiceId(invoiceId: UUID): Claim?
}

interface ClaimLineRepository : JpaRepository<ClaimLine, UUID> {
  fun findByClaimIdOrderByOrdinalAsc(claimId: UUID): List<ClaimLine>
}

interface ClaimStatusHistoryRepository : JpaRepository<ClaimStatusHistory, UUID> {
  fun findByClaimIdOrderByChangedAtAsc(claimId: UUID): List<ClaimStatusHistory>
}

interface ClaimDenialRepository : JpaRepository<ClaimDenial, UUID> {
  fun findByClaimIdOrderByCreatedAtDesc(claimId: UUID): List<ClaimDenial>

  @Query("select d from ClaimDenial d, Claim c where d.claimId = c.id and c.hospitalId = :hid order by d.createdAt desc")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID,
  ): List<ClaimDenial>

  @Query("select d from ClaimDenial d, Claim c where d.claimId = c.id and d.id = :id and c.hospitalId = :hid")
  fun findByIdForHospital(
    @Param("id") id: UUID,
    @Param("hid") hospitalId: UUID,
  ): ClaimDenial?
}
