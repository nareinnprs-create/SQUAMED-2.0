package com.squamed.core.rcmdepth.repository

import com.squamed.core.rcmdepth.domain.RcmDepthCashierShift
import com.squamed.core.rcmdepth.domain.RcmDepthCostAllocation
import com.squamed.core.rcmdepth.domain.RcmDepthDailyReconciliation
import com.squamed.core.rcmdepth.domain.RcmDepthDoctorPayout
import com.squamed.core.rcmdepth.domain.RcmDepthGstInvoiceExport
import com.squamed.core.rcmdepth.domain.RcmDepthPatientEstimate
import com.squamed.core.rcmdepth.domain.RcmDepthRefundRequest
import com.squamed.core.rcmdepth.domain.RcmDepthWaiverRequest
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface RcmDepthPatientEstimateRepository : JpaRepository<RcmDepthPatientEstimate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RcmDepthPatientEstimate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmDepthPatientEstimate?
}

interface RcmDepthCashierShiftRepository : JpaRepository<RcmDepthCashierShift, UUID> {
  fun findByHospitalIdOrderByOpenedAtDesc(hospitalId: UUID): List<RcmDepthCashierShift>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmDepthCashierShift?
}

interface RcmDepthRefundRequestRepository : JpaRepository<RcmDepthRefundRequest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RcmDepthRefundRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmDepthRefundRequest?
}

interface RcmDepthWaiverRequestRepository : JpaRepository<RcmDepthWaiverRequest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RcmDepthWaiverRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmDepthWaiverRequest?
}

interface RcmDepthGstInvoiceExportRepository : JpaRepository<RcmDepthGstInvoiceExport, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RcmDepthGstInvoiceExport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmDepthGstInvoiceExport?
}

interface RcmDepthDoctorPayoutRepository : JpaRepository<RcmDepthDoctorPayout, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RcmDepthDoctorPayout>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmDepthDoctorPayout?
}

interface RcmDepthCostAllocationRepository : JpaRepository<RcmDepthCostAllocation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RcmDepthCostAllocation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmDepthCostAllocation?
}

interface RcmDepthDailyReconciliationRepository : JpaRepository<RcmDepthDailyReconciliation, UUID> {
  fun findByHospitalIdOrderByBusinessDateDesc(hospitalId: UUID): List<RcmDepthDailyReconciliation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmDepthDailyReconciliation?
}
