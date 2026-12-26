package com.squamed.core.resilops.repository

import com.squamed.core.resilops.domain.ResilOpsBackupRun
import com.squamed.core.resilops.domain.ResilOpsBreachDrill
import com.squamed.core.resilops.domain.ResilOpsChaosExperiment
import com.squamed.core.resilops.domain.ResilOpsDrDrill
import com.squamed.core.resilops.domain.ResilOpsDrPlan
import com.squamed.core.resilops.domain.ResilOpsIncidentRunbook
import com.squamed.core.resilops.domain.ResilOpsLoadTestRun
import com.squamed.core.resilops.domain.ResilOpsRestoreTest
import com.squamed.core.resilops.domain.ResilOpsSloDefinition
import com.squamed.core.resilops.domain.ResilOpsSloMeasurement
import com.squamed.core.resilops.domain.ResilOpsStatusPageComponent
import com.squamed.core.resilops.domain.ResilOpsTenantIsolationTest
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ResilOpsBackupRunRepository : JpaRepository<ResilOpsBackupRun, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ResilOpsBackupRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ResilOpsBackupRun?
}

interface ResilOpsRestoreTestRepository : JpaRepository<ResilOpsRestoreTest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ResilOpsRestoreTest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ResilOpsRestoreTest?
}

interface ResilOpsDrPlanRepository : JpaRepository<ResilOpsDrPlan, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ResilOpsDrPlan>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ResilOpsDrPlan?
}

interface ResilOpsDrDrillRepository : JpaRepository<ResilOpsDrDrill, UUID> {
  fun findByHospitalIdOrderByDrillDateDesc(hospitalId: UUID): List<ResilOpsDrDrill>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ResilOpsDrDrill?
}

interface ResilOpsChaosExperimentRepository : JpaRepository<ResilOpsChaosExperiment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ResilOpsChaosExperiment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ResilOpsChaosExperiment?
}

interface ResilOpsLoadTestRunRepository : JpaRepository<ResilOpsLoadTestRun, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ResilOpsLoadTestRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ResilOpsLoadTestRun?
}

interface ResilOpsTenantIsolationTestRepository : JpaRepository<ResilOpsTenantIsolationTest, UUID> {
  fun findByHospitalIdOrderByExecutedAtDesc(hospitalId: UUID): List<ResilOpsTenantIsolationTest>
}

interface ResilOpsSloDefinitionRepository : JpaRepository<ResilOpsSloDefinition, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ResilOpsSloDefinition>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ResilOpsSloDefinition?
}

interface ResilOpsSloMeasurementRepository : JpaRepository<ResilOpsSloMeasurement, UUID> {
  fun findByHospitalIdOrderByMeasuredAtDesc(hospitalId: UUID): List<ResilOpsSloMeasurement>
}

interface ResilOpsIncidentRunbookRepository : JpaRepository<ResilOpsIncidentRunbook, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ResilOpsIncidentRunbook>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ResilOpsIncidentRunbook?
}

interface ResilOpsStatusPageComponentRepository : JpaRepository<ResilOpsStatusPageComponent, UUID> {
  fun findByHospitalIdOrderByComponentNameAsc(hospitalId: UUID): List<ResilOpsStatusPageComponent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ResilOpsStatusPageComponent?
}

interface ResilOpsBreachDrillRepository : JpaRepository<ResilOpsBreachDrill, UUID> {
  fun findByHospitalIdOrderByDrillDateDesc(hospitalId: UUID): List<ResilOpsBreachDrill>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ResilOpsBreachDrill?
}
