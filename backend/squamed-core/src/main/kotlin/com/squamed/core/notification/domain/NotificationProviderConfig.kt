package com.squamed.core.notification.domain

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.util.UUID

/** Per-hospital, per-channel outbound provider configuration (V225). Secrets are masked on read. */
@Entity
@Table(name = "provider_config", schema = "notifications")
class NotificationProviderConfig(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "channel", nullable = false, length = 20)
  var channel: String,
  @Column(name = "provider", nullable = false, length = 40)
  var provider: String = "sandbox",
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = true,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "config", columnDefinition = "jsonb", nullable = false)
  var config: JsonNode = JsonNodeFactory.instance.objectNode(),
  @Column(name = "failover_provider", length = 40)
  var failoverProvider: String? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "failover_config", columnDefinition = "jsonb", nullable = false)
  var failoverConfig: JsonNode = JsonNodeFactory.instance.objectNode(),
) : BaseEntity()

/** Global (hospital_id null) or hospital-overridden message template (V225). */
@Entity
@Table(name = "template", schema = "notifications")
class NotificationTemplate(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "code", nullable = false, length = 60)
  var code: String,
  @Column(name = "name", nullable = false, length = 120)
  var name: String,
  @Column(name = "subject", length = 255)
  var subject: String? = null,
  @Column(name = "body", columnDefinition = "text", nullable = false)
  var body: String,
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = true,
) : BaseEntity()
