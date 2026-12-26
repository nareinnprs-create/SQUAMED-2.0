package com.squamed.core.adapterhub.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "adapter_config", schema = "adapterhub")
class AdapterConfig(
  hospitalId: UUID,
  @Column(name = "adapter_code", nullable = false, length = 40)
  var adapterCode: String,
  @Column(name = "adapter_name", nullable = false, length = 160)
  var adapterName: String,
  @Column(name = "category", nullable = false, length = 20)
  var category: String,
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String = "SANDBOX",
  @Column(name = "endpoint_url", length = 300)
  var endpointUrl: String? = null,
  @Column(name = "credential_status", nullable = false, length = 20)
  var credentialStatus: String = "PENDING",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "adapter_run", schema = "adapterhub")
class AdapterRun(
  hospitalId: UUID,
  @Column(name = "adapter_id")
  var adapterId: UUID? = null,
  @Column(name = "direction", nullable = false, length = 20)
  var direction: String,
  @Column(name = "request_ref", length = 160)
  var requestRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SUCCESS",
  @Column(name = "attempt", nullable = false)
  var attempt: Int = 1,
  @Column(name = "latency_ms")
  var latencyMs: Int? = null,
  @Column(name = "error_message", columnDefinition = "text")
  var errorMessage: String? = null,
  @Column(name = "ran_at", nullable = false)
  var ranAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "dlq_message", schema = "adapterhub")
class AdapterDlqMessage(
  hospitalId: UUID,
  @Column(name = "adapter_code", nullable = false, length = 40)
  var adapterCode: String,
  @Column(name = "payload", columnDefinition = "text")
  var payload: String? = null,
  @Column(name = "error_reason", columnDefinition = "text")
  var errorReason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "retry_count", nullable = false)
  var retryCount: Int = 0,
  @Column(name = "next_retry_at")
  var nextRetryAt: Instant? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "replay_job", schema = "adapterhub")
class AdapterReplayJob(
  hospitalId: UUID,
  @Column(name = "dlq_message_id")
  var dlqMessageId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "requested_by")
  var requestedBy: UUID? = null,
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "webhook_subscription", schema = "adapterhub")
class AdapterWebhookSubscription(
  hospitalId: UUID,
  @Column(name = "event_type", nullable = false, length = 120)
  var eventType: String,
  @Column(name = "callback_url", nullable = false, length = 300)
  var callbackUrl: String,
  @Column(name = "secret_ref", length = 160)
  var secretRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "webhook_delivery", schema = "adapterhub")
class AdapterWebhookDelivery(
  hospitalId: UUID,
  @Column(name = "subscription_id")
  var subscriptionId: UUID? = null,
  @Column(name = "event_id", length = 120)
  var eventId: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "attempts", nullable = false)
  var attempts: Int = 0,
  @Column(name = "delivered_at")
  var deliveredAt: Instant? = null,
  @Column(name = "last_error", columnDefinition = "text")
  var lastError: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "api_client", schema = "adapterhub")
class AdapterApiClient(
  hospitalId: UUID,
  @Column(name = "client_name", nullable = false, length = 160)
  var clientName: String,
  @Column(name = "client_id", nullable = false, length = 120)
  var clientId: String,
  @Column(name = "scopes", length = 600)
  var scopes: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "certification_record", schema = "adapterhub")
class AdapterCertificationRecord(
  hospitalId: UUID,
  @Column(name = "adapter_code", nullable = false, length = 40)
  var adapterCode: String,
  @Column(name = "certification_type", nullable = false, length = 80)
  var certificationType: String,
  @Column(name = "certificate_ref", length = 160)
  var certificateRef: String? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "verified_at")
  var verifiedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
