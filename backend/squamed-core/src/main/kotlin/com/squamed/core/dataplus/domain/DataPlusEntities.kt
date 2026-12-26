package com.squamed.core.dataplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "data_lineage", schema = "dataplus")
class DataPlusLineage(
  hospitalId: UUID,
  @Column(name = "source_entity", nullable = false, length = 160)
  var sourceEntity: String,
  @Column(name = "target_entity", nullable = false, length = 160)
  var targetEntity: String,
  @Column(name = "transform_rule", columnDefinition = "text")
  var transformRule: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "dq_rule", schema = "dataplus")
class DataPlusDqRule(
  hospitalId: UUID,
  @Column(name = "rule_code", nullable = false, length = 80)
  var ruleCode: String,
  @Column(name = "dataset", nullable = false, length = 120)
  var dataset: String,
  @Column(name = "rule_sql", columnDefinition = "text")
  var ruleSql: String? = null,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String = "MEDIUM",
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "dq_run", schema = "dataplus")
class DataPlusDqRun(
  hospitalId: UUID,
  @Column(name = "rule_id")
  var ruleId: UUID? = null,
  @Column(name = "dataset", nullable = false, length = 120)
  var dataset: String,
  @Column(name = "passed_rows", nullable = false)
  var passedRows: Int = 0,
  @Column(name = "failed_rows", nullable = false)
  var failedRows: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PASS",
  @Column(name = "ran_at", nullable = false)
  var ranAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "population_metric", schema = "dataplus")
class DataPlusPopulationMetric(
  hospitalId: UUID,
  @Column(name = "metric_code", nullable = false, length = 80)
  var metricCode: String,
  @Column(name = "district", length = 120)
  var district: String? = null,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "value", nullable = false, precision = 14, scale = 2)
  var value: BigDecimal,
  @Column(name = "unit", length = 40)
  var unit: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PUBLISHED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "research_extract", schema = "dataplus")
class DataPlusResearchExtract(
  hospitalId: UUID,
  @Column(name = "study_code", nullable = false, length = 80)
  var studyCode: String,
  @Column(name = "title", nullable = false, length = 240)
  var title: String,
  @Column(name = "consent_required", nullable = false)
  var consentRequired: Boolean = true,
  @Column(name = "deidentified", nullable = false)
  var deidentified: Boolean = true,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "registry_export", schema = "dataplus")
class DataPlusRegistryExport(
  hospitalId: UUID,
  @Column(name = "registry_code", nullable = false, length = 80)
  var registryCode: String,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "row_count", nullable = false)
  var rowCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "exported_at")
  var exportedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "empi_match_candidate", schema = "dataplus")
class DataPlusEmpiCandidate(
  hospitalId: UUID,
  @Column(name = "left_patient_id")
  var leftPatientId: UUID? = null,
  @Column(name = "right_patient_id")
  var rightPatientId: UUID? = null,
  @Column(name = "match_score", nullable = false, precision = 5, scale = 2)
  var matchScore: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "reviewed_by")
  var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "tenant_isolation_check", schema = "dataplus")
class DataPlusTenantCheck(
  hospitalId: UUID,
  @Column(name = "check_name", nullable = false, length = 160)
  var checkName: String,
  @Column(name = "result", nullable = false, length = 20)
  var result: String = "PASS",
  @Column(name = "details", columnDefinition = "text")
  var details: String? = null,
  @Column(name = "checked_at", nullable = false)
  var checkedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
