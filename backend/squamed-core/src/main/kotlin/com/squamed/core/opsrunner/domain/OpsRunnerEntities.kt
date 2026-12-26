package com.squamed.core.opsrunner.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "runner_target", schema = "opsrunner")
class OpsRunnerTarget(
  hospitalId: UUID,
  @Column(name = "target_code", nullable = false, length = 60)
  var targetCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "target_type", nullable = false, length = 20)
  var targetType: String,
  @Column(name = "endpoint_url", length = 400)
  var endpointUrl: String? = null,
  @Column(name = "auth_ref", length = 160)
  var authRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "runner_job", schema = "opsrunner")
class OpsRunnerJob(
  hospitalId: UUID,
  @Column(name = "job_code", nullable = false, length = 60)
  var jobCode: String,
  @Column(name = "job_name", nullable = false, length = 160)
  var jobName: String,
  @Column(name = "target_id")
  var targetId: UUID? = null,
  @Column(name = "job_type", nullable = false, length = 40)
  var jobType: String,
  @Column(name = "payload_json", columnDefinition = "text")
  var payloadJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "requested_by")
  var requestedBy: UUID? = null,
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "runner_step", schema = "opsrunner")
class OpsRunnerStep(
  hospitalId: UUID,
  @Column(name = "job_id")
  var jobId: UUID? = null,
  @Column(name = "step_order", nullable = false)
  var stepOrder: Int,
  @Column(name = "step_name", nullable = false, length = 160)
  var stepName: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "output", columnDefinition = "text")
  var output: String? = null,
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "runner_callback", schema = "opsrunner")
class OpsRunnerCallback(
  hospitalId: UUID,
  @Column(name = "job_id")
  var jobId: UUID? = null,
  @Column(name = "callback_ref", length = 160)
  var callbackRef: String? = null,
  @Column(name = "payload", columnDefinition = "text")
  var payload: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECEIVED",
  @Column(name = "received_at", nullable = false)
  var receivedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "runner_schedule", schema = "opsrunner")
class OpsRunnerSchedule(
  hospitalId: UUID,
  @Column(name = "job_code", nullable = false, length = 60)
  var jobCode: String,
  @Column(name = "cron_expr", length = 120)
  var cronExpr: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "last_run_at")
  var lastRunAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "runner_evidence", schema = "opsrunner")
class OpsRunnerEvidence(
  hospitalId: UUID,
  @Column(name = "job_id")
  var jobId: UUID? = null,
  @Column(name = "evidence_type", nullable = false, length = 60)
  var evidenceType: String,
  @Column(name = "evidence_ref", length = 200)
  var evidenceRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ATTACHED",
  @Column(name = "attached_at", nullable = false)
  var attachedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
