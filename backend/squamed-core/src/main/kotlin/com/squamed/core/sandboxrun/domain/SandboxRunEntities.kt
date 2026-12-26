package com.squamed.core.sandboxrun.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "sandbox_endpoint", schema = "sandboxrun")
class SandboxRunEndpoint(
  hospitalId: UUID,
  @Column(name = "endpoint_code", nullable = false, length = 60)
  var endpointCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "base_url", length = 400)
  var baseUrl: String? = null,
  @Column(name = "auth_ref", length = 160)
  var authRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sandbox_test_case", schema = "sandboxrun")
class SandboxRunTestCase(
  hospitalId: UUID,
  @Column(name = "case_code", nullable = false, length = 60)
  var caseCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "endpoint_id")
  var endpointId: UUID? = null,
  @Column(name = "method", nullable = false, length = 10)
  var method: String = "GET",
  @Column(name = "path", length = 400)
  var path: String? = null,
  @Column(name = "request_body", columnDefinition = "text")
  var requestBody: String? = null,
  @Column(name = "expected_status")
  var expectedStatus: Int? = null,
  @Column(name = "assertions_json", columnDefinition = "text")
  var assertionsJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sandbox_test_run", schema = "sandboxrun")
class SandboxRunTestRun(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "actual_status")
  var actualStatus: Int? = null,
  @Column(name = "response_body", columnDefinition = "text")
  var responseBody: String? = null,
  @Column(name = "duration_ms")
  var durationMs: Int? = null,
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sandbox_evidence", schema = "sandboxrun")
class SandboxRunEvidence(
  hospitalId: UUID,
  @Column(name = "run_id")
  var runId: UUID? = null,
  @Column(name = "evidence_ref", length = 200)
  var evidenceRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ATTACHED",
  @Column(name = "attached_at", nullable = false)
  var attachedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sandbox_schedule", schema = "sandboxrun")
class SandboxRunSchedule(
  hospitalId: UUID,
  @Column(name = "suite_code", nullable = false, length = 60)
  var suiteCode: String,
  @Column(name = "cron_expr", length = 120)
  var cronExpr: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "last_run_at")
  var lastRunAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sandbox_certificate", schema = "sandboxrun")
class SandboxRunCertificate(
  hospitalId: UUID,
  @Column(name = "suite_code", nullable = false, length = 60)
  var suiteCode: String,
  @Column(name = "certificate_ref", length = 200)
  var certificateRef: String? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "issued_by")
  var issuedBy: UUID? = null,
  @Column(name = "issued_at")
  var issuedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
