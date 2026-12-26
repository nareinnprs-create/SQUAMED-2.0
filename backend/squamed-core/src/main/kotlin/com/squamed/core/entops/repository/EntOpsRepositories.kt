package com.squamed.core.entops.repository

import com.squamed.core.entops.domain.EntOpsBenchmarkMetric
import com.squamed.core.entops.domain.EntOpsBreakGlassAccess
import com.squamed.core.entops.domain.EntOpsConfigDrift
import com.squamed.core.entops.domain.EntOpsFranchiseInvoice
import com.squamed.core.entops.domain.EntOpsMfaEnrollment
import com.squamed.core.entops.domain.EntOpsPamSession
import com.squamed.core.entops.domain.EntOpsReleaseRing
import com.squamed.core.entops.domain.EntOpsScimSyncLog
import com.squamed.core.entops.domain.EntOpsSharedService
import com.squamed.core.entops.domain.EntOpsSsoProvider
import com.squamed.core.entops.domain.EntOpsTransferOrder
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface EntOpsSsoProviderRepository : JpaRepository<EntOpsSsoProvider, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EntOpsSsoProvider>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EntOpsSsoProvider?
}

interface EntOpsScimSyncLogRepository : JpaRepository<EntOpsScimSyncLog, UUID> {
  fun findByHospitalIdOrderBySyncedAtDesc(hospitalId: UUID): List<EntOpsScimSyncLog>
}

interface EntOpsMfaEnrollmentRepository : JpaRepository<EntOpsMfaEnrollment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EntOpsMfaEnrollment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EntOpsMfaEnrollment?
}

interface EntOpsPamSessionRepository : JpaRepository<EntOpsPamSession, UUID> {
  fun findByHospitalIdOrderByStartedAtDesc(hospitalId: UUID): List<EntOpsPamSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EntOpsPamSession?
}

interface EntOpsBreakGlassAccessRepository : JpaRepository<EntOpsBreakGlassAccess, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EntOpsBreakGlassAccess>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EntOpsBreakGlassAccess?
}

interface EntOpsSharedServiceRepository : JpaRepository<EntOpsSharedService, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EntOpsSharedService>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EntOpsSharedService?
}

interface EntOpsTransferOrderRepository : JpaRepository<EntOpsTransferOrder, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EntOpsTransferOrder>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EntOpsTransferOrder?
}

interface EntOpsFranchiseInvoiceRepository : JpaRepository<EntOpsFranchiseInvoice, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EntOpsFranchiseInvoice>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EntOpsFranchiseInvoice?
}

interface EntOpsBenchmarkMetricRepository : JpaRepository<EntOpsBenchmarkMetric, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EntOpsBenchmarkMetric>
}

interface EntOpsReleaseRingRepository : JpaRepository<EntOpsReleaseRing, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EntOpsReleaseRing>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EntOpsReleaseRing?
}

interface EntOpsConfigDriftRepository : JpaRepository<EntOpsConfigDrift, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EntOpsConfigDrift>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EntOpsConfigDrift?
}
