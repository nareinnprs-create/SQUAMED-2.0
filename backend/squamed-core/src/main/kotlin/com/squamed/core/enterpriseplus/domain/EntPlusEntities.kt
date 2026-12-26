package com.squamed.core.enterpriseplus.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "shared_service", schema = "enterpriseplus")
class EntPlusSharedService(
  @Column(name = "group_id")
  var groupId: UUID? = null,
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "service_code", nullable = false, length = 60)
  var serviceCode: String,
  @Column(name = "service_name", nullable = false, length = 200)
  var serviceName: String,
  @Column(name = "owner_department", length = 120)
  var ownerDepartment: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : BaseEntity()

@Entity
@Table(name = "inter_branch_transfer", schema = "enterpriseplus")
class EntPlusInterBranchTransfer(
  @Column(name = "group_id")
  var groupId: UUID? = null,
  @Column(name = "from_hospital_id", nullable = false)
  var fromHospitalId: UUID,
  @Column(name = "to_hospital_id", nullable = false)
  var toHospitalId: UUID,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "value_inr", nullable = false, precision = 14, scale = 2)
  var valueInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "transfer_pricing_rule", schema = "enterpriseplus")
class EntPlusTransferPricingRule(
  @Column(name = "group_id")
  var groupId: UUID? = null,
  @Column(name = "service_code", nullable = false, length = 60)
  var serviceCode: String,
  @Column(name = "pricing_method", nullable = false, length = 40)
  var pricingMethod: String,
  @Column(name = "rate_pct", nullable = false, precision = 6, scale = 2)
  var ratePct: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : BaseEntity()

@Entity
@Table(name = "sso_config", schema = "enterpriseplus")
class EntPlusSsoConfig(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "provider_name", nullable = false, length = 160)
  var providerName: String,
  @Column(name = "protocol", nullable = false, length = 20)
  var protocol: String,
  @Column(name = "entity_id", length = 255)
  var entityId: String? = null,
  @Column(name = "metadata_url", length = 500)
  var metadataUrl: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : BaseEntity()

@Entity
@Table(name = "scim_sync", schema = "enterpriseplus")
class EntPlusScimSync(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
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
) : BaseEntity()

@Entity
@Table(name = "mfa_policy", schema = "enterpriseplus")
class EntPlusMfaPolicy(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "role_code", nullable = false, length = 60)
  var roleCode: String,
  @Column(name = "mfa_required", nullable = false)
  var mfaRequired: Boolean = true,
  @Column(name = "methods", length = 200)
  var methods: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : BaseEntity()

@Entity
@Table(name = "pam_session", schema = "enterpriseplus")
class EntPlusPamSession(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "resource_name", nullable = false, length = 200)
  var resourceName: String,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "ended_at")
  var endedAt: Instant? = null,
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "release_ring", schema = "enterpriseplus")
class EntPlusReleaseRing(
  @Column(name = "group_id")
  var groupId: UUID? = null,
  @Column(name = "ring_name", nullable = false, length = 120)
  var ringName: String,
  @Column(name = "release_version", nullable = false, length = 60)
  var releaseVersion: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "rolled_out_at")
  var rolledOutAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "config_drift", schema = "enterpriseplus")
class EntPlusConfigDrift(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "config_key", nullable = false, length = 200)
  var configKey: String,
  @Column(name = "expected_value", columnDefinition = "text")
  var expectedValue: String? = null,
  @Column(name = "actual_value", columnDefinition = "text")
  var actualValue: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "detected_at", nullable = false)
  var detectedAt: Instant = Instant.now(),
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "benchmark_metric", schema = "enterpriseplus")
class EntPlusBenchmarkMetric(
  @Column(name = "group_id")
  var groupId: UUID? = null,
  @Column(name = "metric_code", nullable = false, length = 80)
  var metricCode: String,
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "value", nullable = false, precision = 14, scale = 2)
  var value: BigDecimal,
  @Column(name = "percentile", precision = 5, scale = 2)
  var percentile: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PUBLISHED",
) : BaseEntity()

@Entity
@Table(name = "franchise_billing", schema = "enterpriseplus")
class EntPlusFranchiseBilling(
  @Column(name = "group_id")
  var groupId: UUID? = null,
  @Column(name = "franchise_name", nullable = false, length = 200)
  var franchiseName: String,
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "fee_pct", nullable = false, precision = 6, scale = 2)
  var feePct: BigDecimal,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : BaseEntity()
