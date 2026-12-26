package com.squamed.core.dataplus.repository

import com.squamed.core.dataplus.domain.DataPlusDqRule
import com.squamed.core.dataplus.domain.DataPlusDqRun
import com.squamed.core.dataplus.domain.DataPlusEmpiCandidate
import com.squamed.core.dataplus.domain.DataPlusLineage
import com.squamed.core.dataplus.domain.DataPlusPopulationMetric
import com.squamed.core.dataplus.domain.DataPlusRegistryExport
import com.squamed.core.dataplus.domain.DataPlusResearchExtract
import com.squamed.core.dataplus.domain.DataPlusTenantCheck
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DataPlusLineageRepository : JpaRepository<DataPlusLineage, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DataPlusLineage>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DataPlusLineage?
}

interface DataPlusDqRuleRepository : JpaRepository<DataPlusDqRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DataPlusDqRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DataPlusDqRule?
}

interface DataPlusDqRunRepository : JpaRepository<DataPlusDqRun, UUID> {
  fun findByHospitalIdOrderByRanAtDesc(hospitalId: UUID): List<DataPlusDqRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DataPlusDqRun?
}

interface DataPlusPopulationMetricRepository : JpaRepository<DataPlusPopulationMetric, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DataPlusPopulationMetric>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DataPlusPopulationMetric?
}

interface DataPlusResearchExtractRepository : JpaRepository<DataPlusResearchExtract, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DataPlusResearchExtract>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DataPlusResearchExtract?
}

interface DataPlusRegistryExportRepository : JpaRepository<DataPlusRegistryExport, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DataPlusRegistryExport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DataPlusRegistryExport?
}

interface DataPlusEmpiCandidateRepository : JpaRepository<DataPlusEmpiCandidate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DataPlusEmpiCandidate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DataPlusEmpiCandidate?
}

interface DataPlusTenantCheckRepository : JpaRepository<DataPlusTenantCheck, UUID> {
  fun findByHospitalIdOrderByCheckedAtDesc(hospitalId: UUID): List<DataPlusTenantCheck>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DataPlusTenantCheck?
}
