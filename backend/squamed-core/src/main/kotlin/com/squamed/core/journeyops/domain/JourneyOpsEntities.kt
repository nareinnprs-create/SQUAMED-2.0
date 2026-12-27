package com.squamed.core.journeyops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "journey_definition", schema = "journeyops")
class JourneyOpsDefinition(
  hospitalId: UUID,
  @Column(name = "journey_code", nullable = false, length = 40)
  var journeyCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "journey_type", nullable = false, length = 20)
  var journeyType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "journey_step", schema = "journeyops")
class JourneyOpsStep(
  hospitalId: UUID,
  @Column(name = "journey_id")
  var journeyId: UUID? = null,
  @Column(name = "step_order", nullable = false)
  var stepOrder: Int,
  @Column(name = "step_code", nullable = false, length = 40)
  var stepCode: String,
  @Column(name = "step_name", nullable = false, length = 160)
  var stepName: String,
  @Column(name = "route_path", length = 240)
  var routePath: String? = null,
  @Column(name = "role_scope", length = 60)
  var roleScope: String? = null,
  @Column(name = "sla_minutes")
  var slaMinutes: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "journey_run", schema = "journeyops")
class JourneyOpsRun(
  hospitalId: UUID,
  @Column(name = "journey_id")
  var journeyId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "current_step_order", nullable = false)
  var currentStepOrder: Int = 1,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "IN_PROGRESS",
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "journey_run_step", schema = "journeyops")
class JourneyOpsRunStep(
  hospitalId: UUID,
  @Column(name = "run_id")
  var runId: UUID? = null,
  @Column(name = "step_id")
  var stepId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "completed_by")
  var completedBy: UUID? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "journey_event", schema = "journeyops")
class JourneyOpsEvent(
  hospitalId: UUID,
  @Column(name = "run_id")
  var runId: UUID? = null,
  @Column(name = "event_type", nullable = false, length = 60)
  var eventType: String,
  @Column(name = "detail", columnDefinition = "text")
  var detail: String? = null,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "journey_bottleneck", schema = "journeyops")
class JourneyOpsBottleneck(
  hospitalId: UUID,
  @Column(name = "journey_id")
  var journeyId: UUID? = null,
  @Column(name = "step_code", nullable = false, length = 40)
  var stepCode: String,
  @Column(name = "avg_minutes", nullable = false, precision = 10, scale = 2)
  var avgMinutes: BigDecimal = BigDecimal.ZERO,
  @Column(name = "breach_count", nullable = false)
  var breachCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "measured_at", nullable = false)
  var measuredAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
