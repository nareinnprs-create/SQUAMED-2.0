package com.squamed.core.payerops.repository

import com.squamed.core.payerops.domain.PayerOpsClaimSubmission
import com.squamed.core.payerops.domain.PayerOpsDenialRecord
import com.squamed.core.payerops.domain.PayerOpsPayerScheme
import com.squamed.core.payerops.domain.PayerOpsPreauthRequest
import com.squamed.core.payerops.domain.PayerOpsPriceEstimate
import com.squamed.core.payerops.domain.PayerOpsSchemePackage
import com.squamed.core.payerops.domain.PayerOpsSettlementRecord
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PayerOpsPayerSchemeRepository : JpaRepository<PayerOpsPayerScheme, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PayerOpsPayerScheme>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PayerOpsPayerScheme?
}

interface PayerOpsSchemePackageRepository : JpaRepository<PayerOpsSchemePackage, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PayerOpsSchemePackage>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PayerOpsSchemePackage?
}

interface PayerOpsPreauthRequestRepository : JpaRepository<PayerOpsPreauthRequest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PayerOpsPreauthRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PayerOpsPreauthRequest?
}

interface PayerOpsClaimSubmissionRepository : JpaRepository<PayerOpsClaimSubmission, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PayerOpsClaimSubmission>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PayerOpsClaimSubmission?
}

interface PayerOpsDenialRecordRepository : JpaRepository<PayerOpsDenialRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PayerOpsDenialRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PayerOpsDenialRecord?
}

interface PayerOpsSettlementRecordRepository : JpaRepository<PayerOpsSettlementRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PayerOpsSettlementRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PayerOpsSettlementRecord?
}

interface PayerOpsPriceEstimateRepository : JpaRepository<PayerOpsPriceEstimate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PayerOpsPriceEstimate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PayerOpsPriceEstimate?
}
