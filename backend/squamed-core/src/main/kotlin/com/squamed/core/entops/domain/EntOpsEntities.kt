package com.squamed.core.entops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "sso_provider", schema = "entops")
class EntOpsSsoProvider(
  hospitalId: UUID,
  @Column(name = "provider_name", nullable = false, length = 160)
  var providerName: String,
  @Column(name = "protocol", nullable = false, length = 20)
  var protocol: String,
  @Column(name = "metadata_url", length = 500)
  var metadataUrl: String? = null,
  @Column(name = "client_id", length = 200)
  var clientId: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "scim_sync_log", schema = "entops")
class EntOpsScimSyncLog(
  hospitalId: UUID,
  @Column(name = "provider_name", nullable = false, length = 160)
  var providerName: String,
  @Column(name = "users_synced", nullable = false)
  var usersSynced: Int = 0,
  @Column(name = "groups_synced", nullable = false)
  var groupsSynced: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SUCCESS",
  @Column(name = "synced_at", nullable = false)
  var syncedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mfa_enrollment", schema = "entops")
class EntOpsMfaEnrollment(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "method", nullable = false, length = 20)
  var method: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "enrolled_at")
  var enrolledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "pam_session", schema = "entops")
class EntOpsPamSession(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "resource_name", nullable = false, length = 200)
  var resourceName: String,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "ended_at")
  var endedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "break_glass_access", schema = "entops")
class EntOpsBreakGlassAccess(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "expires_at")
  var expiresAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "shared_service", schema = "entops")
class EntOpsSharedService(
  hospitalId: UUID,
  @Column(name = "service_code", nullable = false, length = 80)
  var serviceCode: String,
  @Column(name = "service_name", nullable = false, length = 200)
  var serviceName: String,
  @Column(name = "owner_department", length = 160)
  var ownerDepartment: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "transfer_order", schema = "entops")
class EntOpsTransferOrder(
  hospitalId: UUID,
  @Column(name = "from_hospital", length = 200)
  var fromHospital: String? = null,
  @Column(name = "to_hospital", length = 200)
  var toHospital: String? = null,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "franchise_invoice", schema = "entops")
class EntOpsFranchiseInvoice(
  hospitalId: UUID,
  @Column(name = "franchise_name", nullable = false, length = 200)
  var franchiseName: String,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "fee_pct", nullable = false, precision = 6, scale = 2)
  var feePct: BigDecimal,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "benchmark_metric", schema = "entops")
class EntOpsBenchmarkMetric(
  hospitalId: UUID,
  @Column(name = "metric_code", nullable = false, length = 80)
  var metricCode: String,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "value", nullable = false, precision = 14, scale = 2)
  var value: BigDecimal,
  @Column(name = "percentile", precision = 5, scale = 2)
  var percentile: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PUBLISHED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "release_ring", schema = "entops")
class EntOpsReleaseRing(
  hospitalId: UUID,
  @Column(name = "ring_name", nullable = false, length = 120)
  var ringName: String,
  @Column(name = "release_version", nullable = false, length = 80)
  var releaseVersion: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "rolled_out_at")
  var rolledOutAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "config_drift", schema = "entops")
class EntOpsConfigDrift(
  hospitalId: UUID,
  @Column(name = "config_key", nullable = false, length = 200)
  var configKey: String,
  @Column(name = "expected_value", columnDefinition = "text")
  var expectedValue: String? = null,
  @Column(name = "actual_value", columnDefinition = "text")
  var actualValue: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
