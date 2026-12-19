package com.squamed.core.platformops.api

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// ---- G10 observability ----

data class AlertRuleRequest(
  val hospitalId: UUID? = null,
  val code: String,
  val name: String,
  val metric: String,
  val comparison: String = "GT",
  val threshold: BigDecimal = BigDecimal.ZERO,
  val windowMinutes: Int = 5,
  val severity: String = "WARNING",
  val enabled: Boolean = true,
  val notes: String? = null,
)

data class AlertRuleView(
  val id: UUID?,
  val hospitalId: UUID?,
  val code: String,
  val name: String,
  val metric: String,
  val comparison: String,
  val threshold: BigDecimal,
  val windowMinutes: Int,
  val severity: String,
  val enabled: Boolean,
  val notes: String?,
)

data class SloRequest(
  val hospitalId: UUID? = null,
  val service: String,
  val indicator: String,
  val targetPercent: BigDecimal = BigDecimal("99.900"),
  val windowDays: Int = 30,
  val errorBudgetMinutes: Int = 43,
  val enabled: Boolean = true,
  val notes: String? = null,
)

data class SloView(
  val id: UUID?,
  val hospitalId: UUID?,
  val service: String,
  val indicator: String,
  val targetPercent: BigDecimal,
  val windowDays: Int,
  val errorBudgetMinutes: Int,
  val enabled: Boolean,
  val notes: String?,
)

data class ErrorEventRequest(
  val hospitalId: UUID? = null,
  val source: String,
  val severity: String = "ERROR",
  val message: String,
  val fingerprint: String? = null,
  val stackTrace: String? = null,
  val context: Map<String, Any?> = emptyMap(),
  val occurredAt: Instant? = null,
)

data class ErrorEventView(
  val id: UUID?,
  val hospitalId: UUID?,
  val source: String,
  val severity: String,
  val message: String,
  val fingerprint: String?,
  val status: String,
  val occurredAt: Instant,
  val createdAt: Instant?,
)

data class ErrorEventStatusRequest(
  val status: String,
)

data class ReleaseRequest(
  val hospitalId: UUID? = null,
  val version: String,
  val environment: String = "production",
  val status: String = "DEPLOYED",
  val commitSha: String? = null,
  val deployedAt: Instant? = null,
  val canaryPercent: Int = 0,
  val rollbackVersion: String? = null,
  val notes: String? = null,
)

data class ReleaseView(
  val id: UUID?,
  val hospitalId: UUID?,
  val version: String,
  val environment: String,
  val status: String,
  val commitSha: String?,
  val deployedAt: Instant,
  val canaryPercent: Int,
  val rollbackVersion: String?,
  val rollbackAt: Instant?,
  val notes: String?,
)

data class CanaryRequest(
  val canaryPercent: Int,
  val status: String? = null,
)

data class RollbackRequest(
  val rollbackVersion: String? = null,
  val notes: String? = null,
)

data class TraceHookRequest(
  val name: String,
  val attributes: Map<String, Any?> = emptyMap(),
  val durationMs: Double? = null,
)

data class TraceHookView(
  val name: String,
  val recorded: Boolean,
  val traceId: String?,
  val metric: String,
)

data class MetricsView(
  val counters: Map<String, Double>,
  val gauges: Map<String, Double>,
)

data class HealthMetadataView(
  val service: String,
  val version: String,
  val environment: String,
  val deploymentMode: String,
  val status: String,
  val timestamp: Instant,
  val latestRelease: ReleaseView?,
  val canary: CanaryView?,
)

data class CanaryView(
  val releaseId: UUID?,
  val version: String,
  val environment: String,
  val canaryPercent: Int,
  val status: String,
  val rollbackVersion: String?,
  val deployedAt: Instant,
)

// ---- M28 tenant onboarding, flags, metering ----

data class OnboardingRequest(
  val hospitalId: UUID? = null,
  val tenantName: String,
  val status: String = "IN_PROGRESS",
  val currentStep: String? = null,
  val checklist: String? = null,
  val owner: String? = null,
  val goLiveDate: LocalDate? = null,
  val notes: String? = null,
)

data class OnboardingView(
  val id: UUID?,
  val hospitalId: UUID,
  val tenantName: String,
  val status: String,
  val currentStep: String?,
  val checklist: String?,
  val owner: String?,
  val goLiveDate: LocalDate?,
  val notes: String?,
)

data class FeatureFlagRequest(
  val hospitalId: UUID? = null,
  val flagKey: String,
  val name: String,
  val description: String? = null,
  val enabled: Boolean = false,
  val rolloutPercent: Int = 0,
)

data class FeatureFlagView(
  val id: UUID?,
  val hospitalId: UUID?,
  val flagKey: String,
  val name: String,
  val description: String?,
  val enabled: Boolean,
  val rolloutPercent: Int,
)

data class FeatureFlagEvaluateView(
  val flagKey: String,
  val hospitalId: UUID?,
  val enabled: Boolean,
  val rolloutPercent: Int,
  val source: String,
)

data class UsageRecordRequest(
  val hospitalId: UUID? = null,
  val metricKey: String,
  val quantity: BigDecimal,
  val unit: String = "count",
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
)

data class UsageMeterView(
  val id: UUID?,
  val hospitalId: UUID,
  val metricKey: String,
  val quantity: BigDecimal,
  val unit: String,
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val recordedAt: Instant,
)

data class UsageSummaryView(
  val hospitalId: UUID,
  val metricKey: String,
  val totalQuantity: BigDecimal,
  val unit: String,
  val entries: Int,
)

data class SubscriptionRecordRequest(
  val hospitalId: UUID? = null,
  val planCode: String,
  val status: String = "ACTIVE",
  val billingCycle: String = "MONTHLY",
  val amount: BigDecimal = BigDecimal.ZERO,
  val currency: String = "INR",
  val startedAt: LocalDate = LocalDate.now(),
  val renewsAt: LocalDate? = null,
  val notes: String? = null,
)

data class SubscriptionRecordView(
  val id: UUID?,
  val hospitalId: UUID,
  val planCode: String,
  val status: String,
  val billingCycle: String,
  val amount: BigDecimal,
  val currency: String,
  val startedAt: LocalDate,
  val renewsAt: LocalDate?,
  val cancelledAt: LocalDate?,
  val notes: String?,
)

data class DataRequestCreateRequest(
  val hospitalId: UUID? = null,
  val requestType: String,
  val subjectType: String,
  val subjectRef: String,
  val reason: String? = null,
  val dueAt: Instant? = null,
)

data class DataRequestView(
  val id: UUID?,
  val hospitalId: UUID,
  val requestType: String,
  val subjectType: String,
  val subjectRef: String,
  val status: String,
  val reason: String?,
  val requestedBy: UUID?,
  val dueAt: Instant?,
  val completedAt: Instant?,
  val resolution: String?,
)

data class DataRequestUpdateRequest(
  val status: String,
  val resolution: String? = null,
)

// ---- H5 security ----

data class BreakGlassCreateRequest(
  val hospitalId: UUID? = null,
  val reason: String,
  val scope: String,
  val expiresAt: Instant? = null,
)

data class BreakGlassDecisionRequest(
  val note: String? = null,
)

data class BreakGlassView(
  val id: UUID?,
  val hospitalId: UUID,
  val requesterId: UUID,
  val approverId: UUID?,
  val reason: String,
  val scope: String,
  val status: String,
  val requestedAt: Instant,
  val approvedAt: Instant?,
  val expiresAt: Instant?,
  val revokedAt: Instant?,
  val decisionNote: String?,
  val active: Boolean,
)

data class KmsRotationRequest(
  val hospitalId: UUID? = null,
  val keyAlias: String,
  val provider: String = "LOCAL_KMS",
  val keyVersion: Int = 1,
  val nextRotationAt: Instant? = null,
  val notes: String? = null,
  val kmsKeyId: String? = null,
  val rotationMechanism: String = "MANUAL",
)

data class KmsRotationView(
  val id: UUID?,
  val hospitalId: UUID?,
  val keyAlias: String,
  val provider: String,
  val keyVersion: Int,
  val status: String,
  val rotatedAt: Instant,
  val nextRotationAt: Instant?,
  val notes: String?,
  val kmsKeyId: String? = null,
  val rotationMechanism: String = "MANUAL",
  val lastVerifiedAt: Instant? = null,
  val externalRef: String? = null,
)

data class WormCheckView(
  val hospitalId: UUID?,
  val checkedAt: Instant,
  val verdict: String,
  val auditRows: Long,
  val chainedRows: Long,
  val unchainedRows: Long,
  val chainHeads: Long,
  val exportCursorLastAt: Instant?,
  val retentionYears: Int,
  val detail: String,
)

data class TenantIsolationCheckItem(
  val name: String,
  val passed: Boolean,
  val detail: String,
)

data class TenantIsolationCheckView(
  val hospitalId: UUID?,
  val checkedAt: Instant,
  val verdict: String,
  val checks: List<TenantIsolationCheckItem>,
)

// ---- H6 HA/DR and queue ----

data class DrConfigRequest(
  val hospitalId: UUID? = null,
  val rtoMinutes: Int = 60,
  val rpoMinutes: Int = 15,
  val primaryRegion: String? = null,
  val drRegion: String? = null,
  val backupCron: String = "0 0 2 * * *",
  val backupType: String = "FULL",
  val retentionDays: Int = 30,
  val enabled: Boolean = true,
  val nextRunAt: Instant? = null,
  val notes: String? = null,
)

data class DrConfigView(
  val id: UUID?,
  val hospitalId: UUID?,
  val rtoMinutes: Int,
  val rpoMinutes: Int,
  val primaryRegion: String?,
  val drRegion: String?,
  val backupCron: String,
  val backupType: String,
  val retentionDays: Int,
  val enabled: Boolean,
  val nextRunAt: Instant?,
  val lastDrillAt: Instant?,
  val notes: String?,
)

data class BackupDrillRequest(
  val hospitalId: UUID? = null,
  val backupType: String = "FULL",
  val backupAt: Instant,
  val restoreStartedAt: Instant? = null,
  val restoreCompletedAt: Instant? = null,
  val rtoMinutes: Int? = null,
  val rpoMinutes: Int? = null,
  val status: String = "PENDING",
  val notes: String? = null,
)

data class BackupDrillView(
  val id: UUID?,
  val hospitalId: UUID?,
  val backupType: String,
  val backupAt: Instant,
  val restoreStartedAt: Instant?,
  val restoreCompletedAt: Instant?,
  val rtoMinutes: Int?,
  val rpoMinutes: Int?,
  val status: String,
  val verifiedBy: UUID?,
  val notes: String?,
)

data class BackupDrillCompleteRequest(
  val restoreStartedAt: Instant? = null,
  val restoreCompletedAt: Instant? = null,
  val rtoMinutes: Int? = null,
  val rpoMinutes: Int? = null,
  val status: String = "PASS",
  val notes: String? = null,
)

data class ChecklistCreateRequest(
  val hospitalId: UUID? = null,
  val checklistType: String,
  val itemKey: String,
  val title: String,
  val description: String? = null,
  val owner: String? = null,
  val sortOrder: Int = 0,
  val dueDate: LocalDate? = null,
  val category: String? = null,
  val targetRps: Int? = null,
  val durationMinutes: Int? = null,
  val notes: String? = null,
)

data class ChecklistUpdateRequest(
  val status: String? = null,
  val notes: String? = null,
  val owner: String? = null,
  val dueDate: LocalDate? = null,
)

data class ChecklistView(
  val id: UUID?,
  val hospitalId: UUID?,
  val checklistType: String,
  val itemKey: String,
  val title: String,
  val description: String?,
  val owner: String?,
  val status: String,
  val sortOrder: Int,
  val dueDate: LocalDate?,
  val completedAt: Instant?,
  val lastCheckedAt: Instant?,
  val notes: String?,
  val category: String?,
  val targetRps: Int?,
  val durationMinutes: Int?,
)

data class QueueItemView(
  val id: UUID?,
  val hospitalId: UUID,
  val module: String,
  val operation: String,
  val idempotencyKey: String,
  val status: String,
  val resolution: String?,
  val occurredAt: Instant,
)

data class DeadLetterRequest(
  val reason: String? = null,
)

data class IdempotencyCheckRequest(
  val hospitalId: UUID? = null,
  val idempotencyKey: String,
)

data class IdempotencyCheckView(
  val hospitalId: UUID,
  val idempotencyKey: String,
  val queued: Boolean,
  val queuedStatus: String?,
  val replayed: Boolean,
  val duplicate: Boolean,
)

// ---- H7 commercial / support ----

data class SupportTicketRequest(
  val hospitalId: UUID? = null,
  val subject: String,
  val description: String? = null,
  val priority: String = "P3",
  val category: String? = null,
)

data class SupportTicketView(
  val id: UUID?,
  val hospitalId: UUID,
  val ticketRef: String,
  val subject: String,
  val description: String?,
  val priority: String,
  val status: String,
  val category: String?,
  val requesterId: UUID?,
  val assignedTo: UUID?,
  val slaResponseDueAt: Instant?,
  val slaResolveDueAt: Instant?,
  val firstResponseAt: Instant?,
  val resolvedAt: Instant?,
  val resolution: String?,
  val slaResponseBreached: Boolean,
  val slaResolveBreached: Boolean,
)

data class SupportTicketUpdateRequest(
  val status: String? = null,
  val assignedTo: UUID? = null,
  val resolution: String? = null,
)

data class SandboxConfigRequest(
  val hospitalId: UUID? = null,
  val name: String,
  val baseUrl: String? = null,
  val apiKeyPrefix: String? = null,
  val dataResetCron: String? = null,
  val enabled: Boolean = true,
  val notes: String? = null,
)

data class SandboxConfigView(
  val id: UUID?,
  val hospitalId: UUID,
  val name: String,
  val baseUrl: String?,
  val apiKeyPrefix: String?,
  val dataResetCron: String?,
  val enabled: Boolean,
  val notes: String?,
)

data class PartnerRequest(
  val hospitalId: UUID? = null,
  val name: String,
  val contactEmail: String? = null,
  val status: String = "ACTIVE",
  val tier: String? = null,
  val onboardingStatus: String = "STARTED",
  val region: String? = null,
  val portalUrl: String? = null,
  val notes: String? = null,
)

data class PartnerView(
  val id: UUID?,
  val hospitalId: UUID?,
  val name: String,
  val contactEmail: String?,
  val status: String,
  val tier: String?,
  val onboardingStatus: String,
  val region: String?,
  val portalUrl: String?,
  val notes: String?,
  val onboardedAt: Instant?,
)

data class PartnerOnboardingRequest(
  val onboardingStatus: String,
  val portalUrl: String? = null,
  val notes: String? = null,
)

data class MarketplaceBillingRequest(
  val hospitalId: UUID? = null,
  val partnerId: UUID? = null,
  val listingCode: String,
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val grossAmount: BigDecimal,
  val revSharePercent: BigDecimal = BigDecimal("20.00"),
  val currency: String = "USD",
  val status: String = "PENDING",
  val invoiceRef: String? = null,
)

data class MarketplaceBillingView(
  val id: UUID?,
  val hospitalId: UUID?,
  val partnerId: UUID?,
  val listingCode: String,
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val grossAmount: BigDecimal,
  val revSharePercent: BigDecimal,
  val platformFee: BigDecimal,
  val netPayout: BigDecimal,
  val currency: String,
  val status: String,
  val invoiceRef: String?,
)

data class BillingStatusRequest(
  val status: String,
  val invoiceRef: String? = null,
)

// ---- E10 developer platform ----

data class DevApiKeyRequest(
  val hospitalId: UUID? = null,
  val developerName: String,
  val keyName: String,
  val scopes: List<String>,
  val environment: String = "SANDBOX",
  val expiresAt: Instant? = null,
)

data class DevApiKeyView(
  val id: UUID?,
  val hospitalId: UUID?,
  val developerName: String,
  val keyName: String,
  val keyPrefix: String,
  val scopes: List<String>,
  val environment: String,
  val status: String,
  val expiresAt: Instant?,
  val lastUsedAt: Instant?,
  val revokedAt: Instant?,
  val createdAt: Instant?,
)

data class IssuedDevApiKeyView(
  val key: DevApiKeyView,
  val secret: String,
)

data class ApiVersionRequest(
  val hospitalId: UUID? = null,
  val version: String,
  val status: String = "CURRENT",
  val releasedAt: Instant? = null,
  val sunsetAt: Instant? = null,
  val notes: String? = null,
)

data class ApiVersionView(
  val id: UUID?,
  val hospitalId: UUID?,
  val version: String,
  val status: String,
  val releasedAt: Instant,
  val sunsetAt: Instant?,
  val notes: String?,
)

data class ListingVersionRequest(
  val hospitalId: UUID? = null,
  val listingCode: String,
  val version: String,
  val changelog: String? = null,
  val securityGatePassed: Boolean = false,
  val sandboxKeyPrefix: String? = null,
)

data class ListingVersionView(
  val id: UUID?,
  val hospitalId: UUID?,
  val listingCode: String,
  val version: String,
  val status: String,
  val changelog: String?,
  val releasedAt: Instant?,
  val securityGatePassed: Boolean,
  val sandboxKeyPrefix: String?,
)

data class ListingVersionStatusRequest(
  val status: String,
)

data class ApiDocsMetadataView(
  val service: String,
  val version: String,
  val openapiUrl: String,
  val swaggerUrl: String,
  val fhirBase: String,
  val currentVersion: String?,
  val supportedVersions: List<ApiVersionView>,
  val rateLimitPolicy: String,
  val authMethods: List<String>,
  val scopes: List<String>,
  val documents: List<String>,
)

// ---- E14 automation ----

data class RunbookRequest(
  val hospitalId: UUID? = null,
  val alertCode: String,
  val title: String,
  val steps: String,
  val owner: String? = null,
  val escalationContact: String? = null,
)

data class RunbookView(
  val id: UUID?,
  val hospitalId: UUID?,
  val alertCode: String,
  val title: String,
  val steps: String,
  val owner: String?,
  val escalationContact: String?,
  val lastReviewedAt: Instant?,
)

data class CostRecordRequest(
  val hospitalId: UUID? = null,
  val category: String,
  val provider: String? = null,
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val amount: BigDecimal,
  val currency: String = "USD",
  val notes: String? = null,
)

data class CostRecordView(
  val id: UUID?,
  val hospitalId: UUID?,
  val category: String,
  val provider: String?,
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val amount: BigDecimal,
  val currency: String,
  val notes: String?,
)

data class CostSummaryView(
  val hospitalId: UUID?,
  val totalAmount: BigDecimal,
  val currency: String,
  val byCategory: Map<String, BigDecimal>,
  val records: Int,
)

// ---- G4 security assurance ----

data class IncidentRequest(
  val hospitalId: UUID? = null,
  val title: String,
  val severity: String = "SEV3",
  val category: String = "SECURITY",
  val detectedAt: Instant? = null,
  val commander: String? = null,
  val summary: String? = null,
  val linkedAlertCode: String? = null,
)

data class IncidentUpdateRequest(
  val status: String? = null,
  val severity: String? = null,
  val commander: String? = null,
  val summary: String? = null,
  val rootCause: String? = null,
  val actions: String? = null,
)

data class IncidentEventRequest(
  val eventType: String = "UPDATE",
  val message: String,
)

data class IncidentEventView(
  val id: UUID?,
  val incidentId: UUID,
  val eventType: String,
  val message: String,
  val actorId: UUID?,
  val occurredAt: Instant,
)

data class IncidentView(
  val id: UUID?,
  val hospitalId: UUID?,
  val incidentRef: String,
  val title: String,
  val severity: String,
  val status: String,
  val category: String,
  val detectedAt: Instant,
  val acknowledgedAt: Instant?,
  val mitigatedAt: Instant?,
  val resolvedAt: Instant?,
  val commander: String?,
  val summary: String?,
  val rootCause: String?,
  val actions: String?,
  val linkedAlertCode: String?,
  val events: List<IncidentEventView> = emptyList(),
)

data class AlertEvaluateRequest(
  val ruleId: UUID? = null,
)

data class AlertEvalView(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleId: UUID,
  val ruleCode: String,
  val metric: String,
  val observedValue: BigDecimal,
  val threshold: BigDecimal,
  val comparison: String,
  val status: String,
  val severity: String,
  val detail: String?,
  val evaluatedAt: Instant,
)

data class VaptFindingRequest(
  val hospitalId: UUID? = null,
  val scanType: String = "VAPT",
  val title: String,
  val severity: String = "MEDIUM",
  val cvss: BigDecimal? = null,
  val component: String? = null,
  val description: String? = null,
  val evidence: String? = null,
  val remediation: String? = null,
  val owner: String? = null,
  val dueDate: LocalDate? = null,
)

data class VaptFindingUpdateRequest(
  val status: String? = null,
  val severity: String? = null,
  val remediation: String? = null,
  val evidence: String? = null,
  val owner: String? = null,
  val dueDate: LocalDate? = null,
)

data class VaptFindingView(
  val id: UUID?,
  val hospitalId: UUID?,
  val scanType: String,
  val title: String,
  val severity: String,
  val status: String,
  val cvss: BigDecimal?,
  val component: String?,
  val description: String?,
  val evidence: String?,
  val remediation: String?,
  val owner: String?,
  val dueDate: LocalDate?,
  val closedAt: Instant?,
  val createdAt: Instant?,
)

data class KmsRotateRequest(
  val hospitalId: UUID? = null,
  val keyAlias: String,
  val provider: String? = null,
  val kmsKeyId: String? = null,
  val nextRotationAt: Instant? = null,
  val notes: String? = null,
)

data class KmsStatusView(
  val provider: String,
  val endpointConfigured: Boolean,
  val apiKeyConfigured: Boolean,
  val keyIdConfigured: Boolean,
  val mode: String,
  val ready: Boolean,
  val detail: String,
)

data class EncryptionStatusView(
  val checkedAt: Instant,
  val databaseSsl: Boolean,
  val pgcryptoInstalled: Boolean,
  val encryptionAtRest: String,
  val wormRetentionYears: Int,
  val kms: KmsStatusView,
  val controls: List<TenantIsolationCheckItem>,
)

data class AssuranceControlView(
  val code: String,
  val name: String,
  val status: String,
  val detail: String,
)

data class AssuranceSummaryView(
  val hospitalId: UUID?,
  val checkedAt: Instant,
  val verdict: String,
  val controls: List<AssuranceControlView>,
  val openIncidents: Int,
  val openVaptFindings: Int,
  val criticalVaptFindings: Int,
  val kmsKeysDue: Int,
)

data class DrRestoreDrillRequest(
  val hospitalId: UUID? = null,
  val backupType: String = "FULL",
  val notes: String? = null,
)

data class DrRestoreDrillView(
  val drill: BackupDrillView,
  val tablesChecked: List<Map<String, Any?>>,
  val totalRows: Long,
  val detail: String,
)
