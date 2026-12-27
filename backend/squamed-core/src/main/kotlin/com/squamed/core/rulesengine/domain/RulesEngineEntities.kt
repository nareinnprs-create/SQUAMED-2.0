package com.squamed.core.rulesengine.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EntityListeners
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.UuidGenerator
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "rule_set", schema = "rulesengine")
class RulesEngineRuleSet(
  hospitalId: UUID,
  @Column(name = "set_code", nullable = false, length = 80)
  var setCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "domain", nullable = false, length = 20)
  var domain: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

// rule_definition.version is the business rule version (INT DEFAULT 1), distinct from the BIGINT audit version.
@Entity
@Table(name = "rule_definition", schema = "rulesengine")
@EntityListeners(AuditingEntityListener::class)
class RulesEngineRuleDefinition(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "rule_code", nullable = false, length = 80)
  var ruleCode: String,
  @Column(name = "set_id")
  var setId: UUID? = null,
  @Column(name = "condition_json", columnDefinition = "text")
  var conditionJson: String? = null,
  @Column(name = "action_json", columnDefinition = "text")
  var actionJson: String? = null,
  @Column(name = "priority", nullable = false)
  var priority: Int = 100,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Id
  @GeneratedValue
  @UuidGenerator
  @Column(name = "id", updatable = false, nullable = false)
  var id: UUID? = null,
  @CreatedDate
  @Column(name = "created_at", nullable = false, updatable = false)
  var createdAt: Instant? = null,
  @LastModifiedDate
  @Column(name = "updated_at", nullable = false)
  var updatedAt: Instant? = null,
  @CreatedBy
  @Column(name = "created_by", updatable = false)
  var createdBy: UUID? = null,
  @LastModifiedBy
  @Column(name = "updated_by")
  var updatedBy: UUID? = null,
  @Column(name = "version", nullable = false)
  var version: Int = 1,
)

@Entity
@Table(name = "rule_evaluation", schema = "rulesengine")
class RulesEngineRuleEvaluation(
  hospitalId: UUID,
  @Column(name = "set_code", nullable = false, length = 80)
  var setCode: String,
  @Column(name = "input_json", columnDefinition = "text")
  var inputJson: String? = null,
  @Column(name = "output_json", columnDefinition = "text")
  var outputJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "EVALUATED",
  @Column(name = "evaluated_by")
  var evaluatedBy: UUID? = null,
  @Column(name = "evaluated_at")
  var evaluatedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

// rule_version_history.version is the published version number (INT), distinct from the BIGINT audit version.
@Entity
@Table(name = "rule_version_history", schema = "rulesengine")
@EntityListeners(AuditingEntityListener::class)
class RulesEngineRuleVersionHistory(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "version", nullable = false)
  var version: Int = 1,
  @Column(name = "rule_id")
  var ruleId: UUID? = null,
  @Column(name = "snapshot_json", columnDefinition = "text")
  var snapshotJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PUBLISHED",
  @Column(name = "published_by")
  var publishedBy: UUID? = null,
  @Column(name = "published_at")
  var publishedAt: Instant? = null,
  @Id
  @GeneratedValue
  @UuidGenerator
  @Column(name = "id", updatable = false, nullable = false)
  var id: UUID? = null,
  @CreatedDate
  @Column(name = "created_at", nullable = false, updatable = false)
  var createdAt: Instant? = null,
  @LastModifiedDate
  @Column(name = "updated_at", nullable = false)
  var updatedAt: Instant? = null,
  @CreatedBy
  @Column(name = "created_by", updatable = false)
  var createdBy: UUID? = null,
  @LastModifiedBy
  @Column(name = "updated_by")
  var updatedBy: UUID? = null,
)

@Entity
@Table(name = "rule_test_case", schema = "rulesengine")
class RulesEngineRuleTestCase(
  hospitalId: UUID,
  @Column(name = "set_id")
  var setId: UUID? = null,
  @Column(name = "input_json", columnDefinition = "text")
  var inputJson: String? = null,
  @Column(name = "expected_json", columnDefinition = "text")
  var expectedJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rule_test_result", schema = "rulesengine")
class RulesEngineRuleTestResult(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "result", nullable = false, length = 20)
  var result: String,
  @Column(name = "actual_json", columnDefinition = "text")
  var actualJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "ran_at")
  var ranAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
