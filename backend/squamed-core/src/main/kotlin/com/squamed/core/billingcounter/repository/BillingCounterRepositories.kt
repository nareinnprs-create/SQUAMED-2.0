package com.squamed.core.billingcounter.repository

import com.squamed.core.billingcounter.domain.BillingCounterBill
import com.squamed.core.billingcounter.domain.BillingCounterCashHandover
import com.squamed.core.billingcounter.domain.BillingCounterEstimate
import com.squamed.core.billingcounter.domain.BillingCounterPrint
import com.squamed.core.billingcounter.domain.BillingCounterRefundWaiverRequest
import com.squamed.core.billingcounter.domain.BillingCounterSplitPayment
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface BillingCounterBillRepository : JpaRepository<BillingCounterBill, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<BillingCounterBill>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BillingCounterBill?
}

interface BillingCounterSplitPaymentRepository : JpaRepository<BillingCounterSplitPayment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<BillingCounterSplitPayment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BillingCounterSplitPayment?
}

interface BillingCounterEstimateRepository : JpaRepository<BillingCounterEstimate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<BillingCounterEstimate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BillingCounterEstimate?
}

interface BillingCounterRefundWaiverRequestRepository : JpaRepository<BillingCounterRefundWaiverRequest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<BillingCounterRefundWaiverRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BillingCounterRefundWaiverRequest?
}

interface BillingCounterCashHandoverRepository : JpaRepository<BillingCounterCashHandover, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<BillingCounterCashHandover>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BillingCounterCashHandover?
}

interface BillingCounterPrintRepository : JpaRepository<BillingCounterPrint, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<BillingCounterPrint>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BillingCounterPrint?
}
