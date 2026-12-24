package com.squamed.core.revenueintegrity.repository

import com.squamed.core.revenueintegrity.domain.DailyReconciliation
import com.squamed.core.revenueintegrity.domain.LeakageAlert
import com.squamed.core.revenueintegrity.domain.SchemeDeduction
import com.squamed.core.revenueintegrity.domain.WaiverRequest
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDate
import java.util.UUID

interface DailyReconciliationRepository : JpaRepository<DailyReconciliation, UUID> {
  fun findByHospitalIdAndBusinessDate(
    hospitalId: UUID,
    businessDate: LocalDate,
  ): DailyReconciliation?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DailyReconciliation?

  fun findByHospitalIdOrderByBusinessDateDesc(hospitalId: UUID): List<DailyReconciliation>
}

interface WaiverRequestRepository : JpaRepository<WaiverRequest, UUID> {
  fun findByHospitalIdOrderByRequestedAtDesc(hospitalId: UUID): List<WaiverRequest>

  fun findByHospitalIdAndStatusOrderByRequestedAtDesc(
    hospitalId: UUID,
    status: String,
  ): List<WaiverRequest>

  fun findByHospitalIdAndPatientIdOrderByRequestedAtDesc(
    hospitalId: UUID,
    patientId: UUID,
  ): List<WaiverRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WaiverRequest?

  fun findByHospitalIdAndStatus(
    hospitalId: UUID,
    status: String,
  ): List<WaiverRequest>
}

interface LeakageAlertRepository : JpaRepository<LeakageAlert, UUID> {
  fun findByHospitalId(hospitalId: UUID): List<LeakageAlert>

  fun findByHospitalIdOrderByDetectedAtDesc(hospitalId: UUID): List<LeakageAlert>

  fun findByHospitalIdAndStatusOrderByDetectedAtDesc(
    hospitalId: UUID,
    status: String,
  ): List<LeakageAlert>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LeakageAlert?

  fun findByHospitalIdAndStatus(
    hospitalId: UUID,
    status: String,
  ): List<LeakageAlert>

  fun findFirstByHospitalIdAndAlertTypeAndReferenceTypeAndReferenceIdOrderByDetectedAtDesc(
    hospitalId: UUID,
    alertType: String,
    referenceType: String,
    referenceId: UUID,
  ): LeakageAlert?
}

interface SchemeDeductionRepository : JpaRepository<SchemeDeduction, UUID> {
  fun findByHospitalId(hospitalId: UUID): List<SchemeDeduction>

  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<SchemeDeduction>

  fun findByHospitalIdAndInvoiceIdOrderByRecordedAtDesc(
    hospitalId: UUID,
    invoiceId: UUID,
  ): List<SchemeDeduction>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SchemeDeduction?
}
