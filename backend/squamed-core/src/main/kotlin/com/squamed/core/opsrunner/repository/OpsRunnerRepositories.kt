package com.squamed.core.opsrunner.repository

import com.squamed.core.opsrunner.domain.OpsRunnerCallback
import com.squamed.core.opsrunner.domain.OpsRunnerEvidence
import com.squamed.core.opsrunner.domain.OpsRunnerJob
import com.squamed.core.opsrunner.domain.OpsRunnerSchedule
import com.squamed.core.opsrunner.domain.OpsRunnerStep
import com.squamed.core.opsrunner.domain.OpsRunnerTarget
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface OpsRunnerTargetRepository : JpaRepository<OpsRunnerTarget, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OpsRunnerTarget>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpsRunnerTarget?

  fun existsByHospitalIdAndTargetCode(
    hospitalId: UUID,
    targetCode: String,
  ): Boolean
}

interface OpsRunnerJobRepository : JpaRepository<OpsRunnerJob, UUID> {
  fun findByHospitalIdOrderByRequestedAtDesc(hospitalId: UUID): List<OpsRunnerJob>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpsRunnerJob?
}

interface OpsRunnerStepRepository : JpaRepository<OpsRunnerStep, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OpsRunnerStep>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpsRunnerStep?

  fun findByHospitalIdAndJobIdOrderByStepOrderAsc(
    hospitalId: UUID,
    jobId: UUID,
  ): List<OpsRunnerStep>
}

interface OpsRunnerCallbackRepository : JpaRepository<OpsRunnerCallback, UUID> {
  fun findByHospitalIdOrderByReceivedAtDesc(hospitalId: UUID): List<OpsRunnerCallback>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpsRunnerCallback?
}

interface OpsRunnerScheduleRepository : JpaRepository<OpsRunnerSchedule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OpsRunnerSchedule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpsRunnerSchedule?
}

interface OpsRunnerEvidenceRepository : JpaRepository<OpsRunnerEvidence, UUID> {
  fun findByHospitalIdOrderByAttachedAtDesc(hospitalId: UUID): List<OpsRunnerEvidence>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpsRunnerEvidence?
}
