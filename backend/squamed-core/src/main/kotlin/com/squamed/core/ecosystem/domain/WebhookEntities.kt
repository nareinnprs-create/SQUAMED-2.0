package com.squamed.core.ecosystem.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.util.UUID

// 08.01: an endpoint subscribes an app to catalog event types. The signing secret must be readable
// to compute the HMAC, so it is stored as-is; at-rest encryption via a KMS is owed.
@Entity
@Table(name = "webhook_endpoint", schema = "ecosystem")
class WebhookEndpoint(
  @Column(name = "app_id", nullable = false)
  var appId: UUID,
  @Column(name = "url", nullable = false, length = 500)
  var url: String,
  @Column(name = "signing_secret", nullable = false, length = 120)
  var signingSecret: String,
  @Column(name = "event_types", nullable = false, columnDefinition = "TEXT")
  var eventTypes: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : BaseEntity()

@Entity
@Table(name = "webhook_delivery", schema = "ecosystem")
class WebhookDelivery(
  @Column(name = "endpoint_id", nullable = false)
  var endpointId: UUID,
  @Column(name = "event_id", nullable = false)
  var eventId: UUID,
  @Column(name = "event_type", nullable = false, length = 120)
  var eventType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "attempts", nullable = false)
  var attempts: Int = 0,
  @Column(name = "last_error", length = 400)
  var lastError: String? = null,
) : BaseEntity()
