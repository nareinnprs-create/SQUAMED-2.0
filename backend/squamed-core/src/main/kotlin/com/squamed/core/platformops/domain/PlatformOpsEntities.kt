package com.squamed.core.platformops.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "ops_alert_rule", schema = "platform_ops")
class OpsAlertRule(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "code", nullable = false, length = 80)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "metric", nullable = false, length = 160)
  var metric: String,
  @Column(name = "comparison", nullable = false, length = 8)
  var comparison: String = "GT",
  @Column(name = "threshold", nullable = false, precision = 14, scale = 4)
  var threshold: BigDecimal = BigDecimal.ZERO,
  @Column(name = "window_minutes", nullable = false)
  var windowMinutes: Int = 5,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String = "WARNING",
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = true,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_slo", schema = "platform_ops")
class OpsSlo(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "service", nullable = false, length = 80)
  var service: String,
  @Column(name = "indicator", nullable = false, length = 160)
  var indicator: String,
  @Column(name = "target_percent", nullable = false, precision = 6, scale = 3)
  var targetPercent: BigDecimal = BigDecimal("99.900"),
  @Column(name = "window_days", nullable = false)
  var windowDays: Int = 30,
  @Column(name = "error_budget_minutes", nullable = false)
  var errorBudgetMinutes: Int = 43,
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = true,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_error_event", schema = "platform_ops")
class OpsErrorEvent(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "source", nullable = false, length = 80)
  var source: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String = "ERROR",
  @Column(name = "message", nullable = false)
  var message: String,
  @Column(name = "fingerprint", length = 160)
  var fingerprint: String? = null,
  @Column(name = "stack_trace")
  var stackTrace: String? = null,
  @Column(name = "context")
  var context: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "ops_release", schema = "platform_ops")
class OpsRelease(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "release_version", nullable = false, length = 80)
  var releaseVersion: String,
  @Column(name = "environment", nullable = false, length = 40)
  var environment: String = "production",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DEPLOYED",
  @Column(name = "commit_sha", length = 80)
  var commitSha: String? = null,
  @Column(name = "deployed_at", nullable = false)
  var deployedAt: Instant = Instant.now(),
  @Column(name = "canary_percent", nullable = false)
  var canaryPercent: Int = 0,
  @Column(name = "rollback_version", length = 80)
  var rollbackVersion: String? = null,
  @Column(name = "rollback_at")
  var rollbackAt: Instant? = null,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_tenant_onboarding", schema = "platform_ops")
class OpsTenantOnboarding(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "tenant_name", nullable = false, length = 200)
  var tenantName: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "IN_PROGRESS",
  @Column(name = "current_step", length = 120)
  var currentStep: String? = null,
  @Column(name = "checklist")
  var checklist: String? = null,
  @Column(name = "owner", length = 160)
  var owner: String? = null,
  @Column(name = "go_live_date")
  var goLiveDate: LocalDate? = null,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_feature_flag", schema = "platform_ops")
class OpsFeatureFlag(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "flag_key", nullable = false, length = 120)
  var flagKey: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "description")
  var description: String? = null,
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = false,
  @Column(name = "rollout_percent", nullable = false)
  var rolloutPercent: Int = 0,
) : BaseEntity()

@Entity
@Table(name = "ops_usage_meter", schema = "platform_ops")
class OpsUsageMeter(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "metric_key", nullable = false, length = 120)
  var metricKey: String,
  @Column(name = "quantity", nullable = false, precision = 18, scale = 4)
  var quantity: BigDecimal = BigDecimal.ZERO,
  @Column(name = "unit", nullable = false, length = 40)
  var unit: String = "count",
  @Column(name = "period_start", nullable = false)
  var periodStart: LocalDate,
  @Column(name = "period_end", nullable = false)
  var periodEnd: LocalDate,
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "ops_subscription_record", schema = "platform_ops")
class OpsSubscriptionRecord(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "plan_code", nullable = false, length = 60)
  var planCode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "billing_cycle", nullable = false, length = 20)
  var billingCycle: String = "MONTHLY",
  @Column(name = "amount", nullable = false, precision = 14, scale = 2)
  var amount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "currency", nullable = false, length = 8)
  var currency: String = "INR",
  @Column(name = "started_at", nullable = false)
  var startedAt: LocalDate = LocalDate.now(),
  @Column(name = "renews_at")
  var renewsAt: LocalDate? = null,
  @Column(name = "cancelled_at")
  var cancelledAt: LocalDate? = null,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_data_request", schema = "platform_ops")
class OpsDataRequest(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "request_type", nullable = false, length = 20)
  var requestType: String,
  @Column(name = "subject_type", nullable = false, length = 60)
  var subjectType: String,
  @Column(name = "subject_ref", nullable = false, length = 160)
  var subjectRef: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "reason")
  var reason: String? = null,
  @Column(name = "requested_by")
  var requestedBy: UUID? = null,
  @Column(name = "due_at")
  var dueAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "resolution")
  var resolution: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_break_glass_request", schema = "platform_ops")
class OpsBreakGlassRequest(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "requester_id", nullable = false)
  var requesterId: UUID,
  @Column(name = "approver_id")
  var approverId: UUID? = null,
  @Column(name = "reason", nullable = false)
  var reason: String,
  @Column(name = "scope", nullable = false, length = 400)
  var scope: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "expires_at")
  var expiresAt: Instant? = null,
  @Column(name = "revoked_at")
  var revokedAt: Instant? = null,
  @Column(name = "decision_note")
  var decisionNote: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_kms_rotation", schema = "platform_ops")
class OpsKmsRotation(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "key_alias", nullable = false, length = 160)
  var keyAlias: String,
  @Column(name = "provider", nullable = false, length = 60)
  var provider: String = "LOCAL_KMS",
  @Column(name = "key_version", nullable = false)
  var keyVersion: Int = 1,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "rotated_at", nullable = false)
  var rotatedAt: Instant = Instant.now(),
  @Column(name = "next_rotation_at")
  var nextRotationAt: Instant? = null,
  @Column(name = "notes")
  var notes: String? = null,
  @Column(name = "kms_key_id", length = 200)
  var kmsKeyId: String? = null,
  @Column(name = "rotation_mechanism", nullable = false, length = 60)
  var rotationMechanism: String = "MANUAL",
  @Column(name = "last_verified_at")
  var lastVerifiedAt: Instant? = null,
  @Column(name = "external_ref", length = 200)
  var externalRef: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_dr_config", schema = "platform_ops")
class OpsDrConfig(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "rto_minutes", nullable = false)
  var rtoMinutes: Int = 60,
  @Column(name = "rpo_minutes", nullable = false)
  var rpoMinutes: Int = 15,
  @Column(name = "primary_region", length = 80)
  var primaryRegion: String? = null,
  @Column(name = "dr_region", length = 80)
  var drRegion: String? = null,
  @Column(name = "backup_cron", nullable = false, length = 80)
  var backupCron: String = "0 0 2 * * *",
  @Column(name = "backup_type", nullable = false, length = 20)
  var backupType: String = "FULL",
  @Column(name = "retention_days", nullable = false)
  var retentionDays: Int = 30,
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = true,
  @Column(name = "next_run_at")
  var nextRunAt: Instant? = null,
  @Column(name = "last_drill_at")
  var lastDrillAt: Instant? = null,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_backup_drill", schema = "platform_ops")
class OpsBackupDrill(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "backup_type", nullable = false, length = 20)
  var backupType: String = "FULL",
  @Column(name = "backup_at", nullable = false)
  var backupAt: Instant,
  @Column(name = "restore_started_at")
  var restoreStartedAt: Instant? = null,
  @Column(name = "restore_completed_at")
  var restoreCompletedAt: Instant? = null,
  @Column(name = "rto_minutes")
  var rtoMinutes: Int? = null,
  @Column(name = "rpo_minutes")
  var rpoMinutes: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "verified_by")
  var verifiedBy: UUID? = null,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_checklist_item", schema = "platform_ops")
class OpsChecklistItem(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "checklist_type", nullable = false, length = 30)
  var checklistType: String,
  @Column(name = "item_key", nullable = false, length = 80)
  var itemKey: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "description")
  var description: String? = null,
  @Column(name = "owner", length = 160)
  var owner: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "sort_order", nullable = false)
  var sortOrder: Int = 0,
  @Column(name = "due_date")
  var dueDate: LocalDate? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "last_checked_at")
  var lastCheckedAt: Instant? = null,
  @Column(name = "notes")
  var notes: String? = null,
  @Column(name = "category", length = 40)
  var category: String? = null,
  @Column(name = "target_rps")
  var targetRps: Int? = null,
  @Column(name = "duration_minutes")
  var durationMinutes: Int? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_support_ticket", schema = "platform_ops")
class OpsSupportTicket(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "ticket_ref", nullable = false, length = 40)
  var ticketRef: String,
  @Column(name = "subject", nullable = false, length = 240)
  var subject: String,
  @Column(name = "description")
  var description: String? = null,
  @Column(name = "priority", nullable = false, length = 8)
  var priority: String = "P3",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "category", length = 60)
  var category: String? = null,
  @Column(name = "requester_id")
  var requesterId: UUID? = null,
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
  @Column(name = "sla_response_due_at")
  var slaResponseDueAt: Instant? = null,
  @Column(name = "sla_resolve_due_at")
  var slaResolveDueAt: Instant? = null,
  @Column(name = "first_response_at")
  var firstResponseAt: Instant? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
  @Column(name = "resolution")
  var resolution: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_sandbox_config", schema = "platform_ops")
class OpsSandboxConfig(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "base_url", length = 400)
  var baseUrl: String? = null,
  @Column(name = "api_key_prefix", length = 40)
  var apiKeyPrefix: String? = null,
  @Column(name = "data_reset_cron", length = 80)
  var dataResetCron: String? = null,
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = true,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_partner", schema = "platform_ops")
class OpsPartner(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "contact_email", length = 200)
  var contactEmail: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "tier", length = 40)
  var tier: String? = null,
  @Column(name = "onboarding_status", nullable = false, length = 30)
  var onboardingStatus: String = "STARTED",
  @Column(name = "region", length = 80)
  var region: String? = null,
  @Column(name = "portal_url", length = 400)
  var portalUrl: String? = null,
  @Column(name = "notes")
  var notes: String? = null,
  @Column(name = "onboarded_at")
  var onboardedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_marketplace_billing", schema = "platform_ops")
class OpsMarketplaceBilling(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "partner_id")
  var partnerId: UUID? = null,
  @Column(name = "listing_code", nullable = false, length = 100)
  var listingCode: String,
  @Column(name = "period_start", nullable = false)
  var periodStart: LocalDate,
  @Column(name = "period_end", nullable = false)
  var periodEnd: LocalDate,
  @Column(name = "gross_amount", nullable = false, precision = 14, scale = 2)
  var grossAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "rev_share_percent", nullable = false, precision = 6, scale = 2)
  var revSharePercent: BigDecimal = BigDecimal("20.00"),
  @Column(name = "platform_fee", nullable = false, precision = 14, scale = 2)
  var platformFee: BigDecimal = BigDecimal.ZERO,
  @Column(name = "net_payout", nullable = false, precision = 14, scale = 2)
  var netPayout: BigDecimal = BigDecimal.ZERO,
  @Column(name = "currency", nullable = false, length = 8)
  var currency: String = "USD",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "invoice_ref", length = 100)
  var invoiceRef: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_dev_api_key", schema = "platform_ops")
class OpsDevApiKey(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "developer_name", nullable = false, length = 160)
  var developerName: String,
  @Column(name = "key_name", nullable = false, length = 160)
  var keyName: String,
  @Column(name = "key_prefix", nullable = false, length = 40)
  var keyPrefix: String,
  @Column(name = "secret_hash", nullable = false, length = 128)
  var secretHash: String,
  @Column(name = "scopes", nullable = false)
  var scopes: String,
  @Column(name = "environment", nullable = false, length = 20)
  var environment: String = "SANDBOX",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "expires_at")
  var expiresAt: Instant? = null,
  @Column(name = "last_used_at")
  var lastUsedAt: Instant? = null,
  @Column(name = "revoked_at")
  var revokedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_api_version", schema = "platform_ops")
class OpsApiVersion(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "api_version", nullable = false, length = 40)
  var apiVersion: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CURRENT",
  @Column(name = "released_at", nullable = false)
  var releasedAt: Instant = Instant.now(),
  @Column(name = "sunset_at")
  var sunsetAt: Instant? = null,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_listing_version", schema = "platform_ops")
class OpsListingVersion(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "listing_code", nullable = false, length = 100)
  var listingCode: String,
  @Column(name = "listing_version", nullable = false, length = 40)
  var listingVersion: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "changelog")
  var changelog: String? = null,
  @Column(name = "released_at")
  var releasedAt: Instant? = null,
  @Column(name = "security_gate_passed", nullable = false)
  var securityGatePassed: Boolean = false,
  @Column(name = "sandbox_key_prefix", length = 40)
  var sandboxKeyPrefix: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_alert_runbook", schema = "platform_ops")
class OpsAlertRunbook(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "alert_code", nullable = false, length = 80)
  var alertCode: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "steps", nullable = false)
  var steps: String,
  @Column(name = "owner", length = 160)
  var owner: String? = null,
  @Column(name = "escalation_contact", length = 200)
  var escalationContact: String? = null,
  @Column(name = "last_reviewed_at")
  var lastReviewedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_cost_record", schema = "platform_ops")
class OpsCostRecord(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "category", nullable = false, length = 40)
  var category: String,
  @Column(name = "provider", length = 100)
  var provider: String? = null,
  @Column(name = "period_start", nullable = false)
  var periodStart: LocalDate,
  @Column(name = "period_end", nullable = false)
  var periodEnd: LocalDate,
  @Column(name = "amount", nullable = false, precision = 14, scale = 2)
  var amount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "currency", nullable = false, length = 8)
  var currency: String = "USD",
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()
