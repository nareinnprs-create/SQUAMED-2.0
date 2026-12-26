package com.squamed.core.erpadapter.repository

import com.squamed.core.erpadapter.domain.ErpAdapterConnection
import com.squamed.core.erpadapter.domain.ErpAdapterExportBatch
import com.squamed.core.erpadapter.domain.ErpAdapterFilingAttempt
import com.squamed.core.erpadapter.domain.ErpAdapterGstSubmission
import com.squamed.core.erpadapter.domain.ErpAdapterIrpAttempt
import com.squamed.core.erpadapter.domain.ErpAdapterReconciliation
import com.squamed.core.erpadapter.domain.ErpAdapterTdsSubmission
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ErpAdapterConnectionRepository : JpaRepository<ErpAdapterConnection, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ErpAdapterConnection>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ErpAdapterConnection?
}

interface ErpAdapterExportBatchRepository : JpaRepository<ErpAdapterExportBatch, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ErpAdapterExportBatch>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ErpAdapterExportBatch?
}

interface ErpAdapterGstSubmissionRepository : JpaRepository<ErpAdapterGstSubmission, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ErpAdapterGstSubmission>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ErpAdapterGstSubmission?
}

interface ErpAdapterIrpAttemptRepository : JpaRepository<ErpAdapterIrpAttempt, UUID> {
  fun findByHospitalIdOrderByAttemptedAtDesc(hospitalId: UUID): List<ErpAdapterIrpAttempt>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ErpAdapterIrpAttempt?

  fun countByHospitalIdAndGstSubmissionId(
    hospitalId: UUID,
    gstSubmissionId: UUID,
  ): Long
}

interface ErpAdapterTdsSubmissionRepository : JpaRepository<ErpAdapterTdsSubmission, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ErpAdapterTdsSubmission>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ErpAdapterTdsSubmission?
}

interface ErpAdapterFilingAttemptRepository : JpaRepository<ErpAdapterFilingAttempt, UUID> {
  fun findByHospitalIdOrderByAttemptedAtDesc(hospitalId: UUID): List<ErpAdapterFilingAttempt>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ErpAdapterFilingAttempt?
}

interface ErpAdapterReconciliationRepository : JpaRepository<ErpAdapterReconciliation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ErpAdapterReconciliation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ErpAdapterReconciliation?
}
