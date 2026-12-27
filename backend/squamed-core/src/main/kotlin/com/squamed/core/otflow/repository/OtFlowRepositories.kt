package com.squamed.core.otflow.repository

import com.squamed.core.otflow.domain.OtFlowImplantBilling
import com.squamed.core.otflow.domain.OtFlowPacQueueItem
import com.squamed.core.otflow.domain.OtFlowRecoveryBedLog
import com.squamed.core.otflow.domain.OtFlowTheatreBoardCase
import com.squamed.core.otflow.domain.OtFlowTheatreUtilization
import com.squamed.core.otflow.domain.OtFlowWhoSignoff
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface OtFlowTheatreBoardCaseRepository : JpaRepository<OtFlowTheatreBoardCase, UUID> {
  fun findByHospitalIdOrderByScheduledStartAsc(hospitalId: UUID): List<OtFlowTheatreBoardCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtFlowTheatreBoardCase?
}

interface OtFlowPacQueueItemRepository : JpaRepository<OtFlowPacQueueItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OtFlowPacQueueItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtFlowPacQueueItem?
}

interface OtFlowWhoSignoffRepository : JpaRepository<OtFlowWhoSignoff, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OtFlowWhoSignoff>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtFlowWhoSignoff?
}

interface OtFlowRecoveryBedLogRepository : JpaRepository<OtFlowRecoveryBedLog, UUID> {
  fun findByHospitalIdOrderByAdmittedAtDesc(hospitalId: UUID): List<OtFlowRecoveryBedLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtFlowRecoveryBedLog?
}

interface OtFlowImplantBillingRepository : JpaRepository<OtFlowImplantBilling, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OtFlowImplantBilling>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtFlowImplantBilling?
}

interface OtFlowTheatreUtilizationRepository : JpaRepository<OtFlowTheatreUtilization, UUID> {
  fun findByHospitalIdOrderByMeasuredAtDesc(hospitalId: UUID): List<OtFlowTheatreUtilization>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtFlowTheatreUtilization?
}
