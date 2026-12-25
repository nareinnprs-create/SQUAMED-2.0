package com.squamed.core.migrationops.repository

import com.squamed.core.migrationops.domain.CutoverChecklistItem
import com.squamed.core.migrationops.domain.DualRunComparison
import com.squamed.core.migrationops.domain.MigrationBatch
import com.squamed.core.migrationops.domain.MigrationRowError
import com.squamed.core.migrationops.domain.RollbackPlan
import com.squamed.core.migrationops.domain.SourceMapping
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SourceMappingRepository : JpaRepository<SourceMapping, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<SourceMapping>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SourceMapping>
}

interface MigrationBatchRepository : JpaRepository<MigrationBatch, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<MigrationBatch>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MigrationBatch>
}

interface MigrationRowErrorRepository : JpaRepository<MigrationRowError, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<MigrationRowError>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MigrationRowError>
}

interface DualRunComparisonRepository : JpaRepository<DualRunComparison, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<DualRunComparison>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DualRunComparison>
}

interface CutoverChecklistRepository : JpaRepository<CutoverChecklistItem, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<CutoverChecklistItem>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CutoverChecklistItem>
}

interface RollbackPlanRepository : JpaRepository<RollbackPlan, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<RollbackPlan>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RollbackPlan>
}
