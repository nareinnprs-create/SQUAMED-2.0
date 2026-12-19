package com.squamed.core.integrationhub.domain

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "ih_integration", schema = "integration_hub")
class IhIntegration(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "code", nullable = false, length = 60)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "category", nullable = false, length = 60)
  var category: String,
  @Column(name = "provider", nullable = false, length = 120)
  var provider: String,
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String = "SANDBOX",
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = true,
  @Column(name = "base_url", length = 500)
  var baseUrl: String? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "config", columnDefinition = "jsonb", nullable = false)
  var config: JsonNode = JsonNodeFactory.instance.objectNode(),
  @Column(name = "secret_ref", length = 200)
  var secretRef: String? = null,
  @Column(name = "health_path", length = 200)
  var healthPath: String? = null,
  @Column(name = "last_probe_at")
  var lastProbeAt: Instant? = null,
  @Column(name = "last_probe_ok")
  var lastProbeOk: Boolean? = null,
  @Column(name = "last_probe_latency_ms")
  var lastProbeLatencyMs: Int? = null,
  @Column(name = "last_error")
  var lastError: String? = null,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ih_probe_log", schema = "integration_hub")
class IhProbeLog(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "integration_code", nullable = false, length = 60)
  var integrationCode: String,
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String,
  @Column(name = "status", nullable = false, length = 30)
  var status: String,
  @Column(name = "http_status")
  var httpStatus: Int? = null,
  @Column(name = "latency_ms")
  var latencyMs: Int? = null,
  @Column(name = "detail")
  var detail: String? = null,
  @Column(name = "probed_at", nullable = false)
  var probedAt: Instant = Instant.now(),
  @Column(name = "probed_by")
  var probedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "ih_residency_policy", schema = "integration_hub")
class IhResidencyPolicy(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "jurisdiction", nullable = false, length = 20)
  var jurisdiction: String = "IN",
  @Column(name = "region", nullable = false, length = 60)
  var region: String = "ap-south-1",
  @Column(name = "deployment_mode", nullable = false, length = 40)
  var deploymentMode: String = "CLOUD",
  @Column(name = "cross_border_allowed", nullable = false)
  var crossBorderAllowed: Boolean = false,
  @Column(name = "retention_days", nullable = false)
  var retentionDays: Int = 3650,
  @Column(name = "encryption_at_rest", nullable = false, length = 60)
  var encryptionAtRest: String = "AES-256",
  @Column(name = "key_reference", length = 200)
  var keyReference: String? = null,
  @Column(name = "backup_region", length = 60)
  var backupRegion: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ih_data_route", schema = "integration_hub")
class IhDataRoute(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "data_class", nullable = false, length = 80)
  var dataClass: String,
  @Column(name = "destination", nullable = false, length = 160)
  var destination: String,
  @Column(name = "region", nullable = false, length = 60)
  var region: String = "ap-south-1",
  @Column(name = "provider", length = 120)
  var provider: String? = null,
  @Column(name = "allowed", nullable = false)
  var allowed: Boolean = true,
  @Column(name = "encryption", nullable = false, length = 60)
  var encryption: String = "TLS1.3+AES-256",
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()
