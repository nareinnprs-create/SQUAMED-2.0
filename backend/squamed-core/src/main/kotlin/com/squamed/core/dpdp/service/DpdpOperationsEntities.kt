package com.squamed.core.dpdp.service

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "breach_event", schema = "dpdp")
class DpdpBreachEvent(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "breach_id", nullable = false)
  var breachId: UUID,
  @Column(name = "event_type", nullable = false, length = 40)
  var eventType: String,
  @Column(name = "detail", length = 600)
  var detail: String? = null,
  @Column(name = "actor_id")
  var actorId: UUID? = null,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "retention_run", schema = "dpdp")
class DpdpRetentionRun(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "rule_id")
  var ruleId: UUID? = null,
  @Column(name = "record_type", nullable = false, length = 120)
  var recordType: String,
  @Column(name = "disposition", nullable = false, length = 200)
  var disposition: String,
  @Column(name = "cutoff_date")
  var cutoffDate: Instant? = null,
  @Column(name = "candidates", nullable = false)
  var candidates: Int = 0,
  @Column(name = "processed", nullable = false)
  var processed: Int = 0,
  @Column(name = "status", nullable = false, length = 30)
  var status: String = "COMPLETED",
  @Column(name = "detail", length = 600)
  var detail: String? = null,
  @Column(name = "triggered_by", nullable = false, length = 20)
  var triggeredBy: String = "MANUAL",
  @Column(name = "run_at", nullable = false)
  var runAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "consent_manager_sync", schema = "dpdp")
class DpdpConsentManagerSync(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "consent_id", nullable = false)
  var consentId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "external_ref", length = 120)
  var externalRef: String? = null,
  @Column(name = "action", nullable = false, length = 30)
  var action: String = "REGISTER",
  @Column(name = "status", nullable = false, length = 30)
  var status: String = "PENDING",
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String = "SANDBOX",
  @Column(name = "http_status")
  var httpStatus: Int? = null,
  @Column(name = "detail", length = 600)
  var detail: String? = null,
  @Column(name = "synced_at")
  var syncedAt: Instant? = null,
) : BaseEntity()
