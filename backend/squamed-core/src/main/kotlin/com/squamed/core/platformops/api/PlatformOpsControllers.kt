package com.squamed.core.platformops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.platformops.service.AutomationService
import com.squamed.core.platformops.service.CommercialService
import com.squamed.core.platformops.service.DeveloperOpsService
import com.squamed.core.platformops.service.ObservabilityService
import com.squamed.core.platformops.service.ReliabilityService
import com.squamed.core.platformops.service.SecurityService
import com.squamed.core.platformops.service.TenancyService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/platform-ops/observability")
class ObservabilityController(
  private val service: ObservabilityService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/alert-rules")
  @RequiresPermission("platform-ops:read:observability")
  fun alertRules(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AlertRuleView>> = ApiResponse.ok(service.alertRules(tenantResolver.pin(principal, null)))

  @PostMapping("/alert-rules")
  @RequiresPermission("platform-ops:manage:observability")
  fun upsertAlertRule(
    @RequestBody req: AlertRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AlertRuleView> = ApiResponse.ok(service.upsertAlertRule(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @GetMapping("/slos")
  @RequiresPermission("platform-ops:read:observability")
  fun slos(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SloView>> = ApiResponse.ok(service.slos(tenantResolver.pin(principal, null)))

  @PostMapping("/slos")
  @RequiresPermission("platform-ops:manage:observability")
  fun upsertSlo(
    @RequestBody req: SloRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SloView> = ApiResponse.ok(service.upsertSlo(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PostMapping("/errors")
  @RequiresPermission("platform-ops:manage:observability")
  fun recordError(
    @RequestBody req: ErrorEventRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ErrorEventView> = ApiResponse.ok(service.recordError(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @GetMapping("/errors")
  @RequiresPermission("platform-ops:read:observability")
  fun errors(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ErrorEventView>> = ApiResponse.ok(service.errors(tenantResolver.pin(principal, null), status))

  @PostMapping("/errors/{id}/status")
  @RequiresPermission("platform-ops:manage:observability")
  fun updateErrorStatus(
    @PathVariable id: UUID,
    @RequestBody req: ErrorEventStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ErrorEventView> = ApiResponse.ok(service.updateErrorStatus(id, req.status, principal.hospitalId, principal.userId))

  @GetMapping("/releases")
  @RequiresPermission("platform-ops:read:observability")
  fun releases(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReleaseView>> = ApiResponse.ok(service.releases(tenantResolver.pin(principal, null)))

  @PostMapping("/releases")
  @RequiresPermission("platform-ops:manage:observability")
  fun createRelease(
    @RequestBody req: ReleaseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReleaseView> = ApiResponse.ok(service.createRelease(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PostMapping("/releases/{id}/canary")
  @RequiresPermission("platform-ops:manage:observability")
  fun updateCanary(
    @PathVariable id: UUID,
    @RequestBody req: CanaryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReleaseView> = ApiResponse.ok(service.updateCanary(id, req, principal.hospitalId, principal.userId))

  @PostMapping("/releases/{id}/rollback")
  @RequiresPermission("platform-ops:manage:observability")
  fun rollback(
    @PathVariable id: UUID,
    @RequestBody req: RollbackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReleaseView> = ApiResponse.ok(service.rollback(id, req, principal.hospitalId, principal.userId))

  @PostMapping("/traces")
  @RequiresPermission("platform-ops:manage:observability")
  fun traceHook(
    @RequestBody req: TraceHookRequest,
  ): ApiResponse<TraceHookView> = ApiResponse.ok(service.traceHook(req))

  @GetMapping("/metrics")
  @RequiresPermission("platform-ops:read:observability")
  fun metrics(): ApiResponse<MetricsView> = ApiResponse.ok(service.metrics())

  @GetMapping("/health-metadata")
  @RequiresPermission("platform-ops:read:observability")
  fun healthMetadata(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HealthMetadataView> = ApiResponse.ok(service.healthMetadata(tenantResolver.pin(principal, null)))
}

@RestController
@RequestMapping("/api/v1/platform-ops/onboarding")
class TenancyController(
  private val service: TenancyService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/tenants")
  @RequiresPermission("platform-ops:read:onboarding")
  fun onboardings(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OnboardingView>> = ApiResponse.ok(service.onboardings(tenantResolver.pin(principal, null)))

  @PostMapping("/tenants")
  @RequiresPermission("platform-ops:manage:onboarding")
  fun upsertOnboarding(
    @RequestBody req: OnboardingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OnboardingView> = ApiResponse.ok(service.upsertOnboarding(req, tenantResolver.pinOrDefault(principal, req.hospitalId), principal.userId))

  @GetMapping("/feature-flags")
  @RequiresPermission("platform-ops:read:onboarding")
  fun featureFlags(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FeatureFlagView>> = ApiResponse.ok(service.featureFlags(tenantResolver.pin(principal, null)))

  @PostMapping("/feature-flags")
  @RequiresPermission("platform-ops:manage:onboarding")
  fun upsertFeatureFlag(
    @RequestBody req: FeatureFlagRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FeatureFlagView> = ApiResponse.ok(service.upsertFeatureFlag(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @GetMapping("/feature-flags/{key}/evaluate")
  @RequiresPermission("platform-ops:read:onboarding")
  fun evaluateFeatureFlag(
    @PathVariable key: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FeatureFlagEvaluateView> = ApiResponse.ok(service.evaluateFeatureFlag(key, tenantResolver.pin(principal, null)))

  @PostMapping("/usage")
  @RequiresPermission("platform-ops:manage:onboarding")
  fun recordUsage(
    @RequestBody req: UsageRecordRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UsageMeterView> = ApiResponse.ok(service.recordUsage(req, tenantResolver.pinOrDefault(principal, req.hospitalId), principal.userId))

  @GetMapping("/usage")
  @RequiresPermission("platform-ops:read:onboarding")
  fun usage(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<UsageMeterView>> = ApiResponse.ok(service.usage(tenantResolver.pin(principal, null)))

  @GetMapping("/usage/summary")
  @RequiresPermission("platform-ops:read:onboarding")
  fun usageSummary(
    @RequestParam(name = "metricKey") metricKey: String,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UsageSummaryView> = ApiResponse.ok(service.usageSummary(tenantResolver.pinOrDefault(principal, hospitalId), metricKey))

  @GetMapping("/subscriptions")
  @RequiresPermission("platform-ops:read:onboarding")
  fun subscriptions(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SubscriptionRecordView>> = ApiResponse.ok(service.subscriptionRecords(tenantResolver.pin(principal, null)))

  @PostMapping("/subscriptions")
  @RequiresPermission("platform-ops:manage:onboarding")
  fun createSubscription(
    @RequestBody req: SubscriptionRecordRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SubscriptionRecordView> =
    ApiResponse.ok(service.createSubscriptionRecord(req, tenantResolver.pinOrDefault(principal, req.hospitalId), principal.userId))

  @GetMapping("/data-requests")
  @RequiresPermission("platform-ops:read:onboarding")
  fun dataRequests(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DataRequestView>> = ApiResponse.ok(service.dataRequests(tenantResolver.pin(principal, null)))

  @PostMapping("/data-requests")
  @RequiresPermission("platform-ops:manage:onboarding")
  fun createDataRequest(
    @RequestBody req: DataRequestCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataRequestView> = ApiResponse.ok(service.createDataRequest(req, tenantResolver.pinOrDefault(principal, req.hospitalId), principal.userId))

  @PostMapping("/data-requests/{id}/status")
  @RequiresPermission("platform-ops:manage:onboarding")
  fun updateDataRequest(
    @PathVariable id: UUID,
    @RequestBody req: DataRequestUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataRequestView> = ApiResponse.ok(service.updateDataRequest(id, req, principal.hospitalId, principal.userId))
}

@RestController
@RequestMapping("/api/v1/platform-ops/security")
class SecurityOpsController(
  private val service: SecurityService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/break-glass")
  @RequiresPermission("platform-ops:read:security")
  fun breakGlass(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BreakGlassView>> = ApiResponse.ok(service.breakGlassRequests(tenantResolver.pin(principal, null)))

  @PostMapping("/break-glass")
  @RequiresPermission("platform-ops:manage:security")
  fun requestBreakGlass(
    @RequestBody req: BreakGlassCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BreakGlassView> = ApiResponse.ok(service.requestBreakGlass(req, tenantResolver.pinOrDefault(principal, req.hospitalId), principal.userId))

  @PostMapping("/break-glass/{id}/approve")
  @RequiresPermission("platform-ops:approve:security")
  fun approveBreakGlass(
    @PathVariable id: UUID,
    @RequestBody req: BreakGlassDecisionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BreakGlassView> = ApiResponse.ok(service.approveBreakGlass(id, req, principal.hospitalId, principal.userId))

  @PostMapping("/break-glass/{id}/reject")
  @RequiresPermission("platform-ops:approve:security")
  fun rejectBreakGlass(
    @PathVariable id: UUID,
    @RequestBody req: BreakGlassDecisionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BreakGlassView> = ApiResponse.ok(service.rejectBreakGlass(id, req, principal.hospitalId, principal.userId))

  @PostMapping("/break-glass/{id}/revoke")
  @RequiresPermission("platform-ops:manage:security")
  fun revokeBreakGlass(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BreakGlassView> = ApiResponse.ok(service.revokeBreakGlass(id, principal.hospitalId, principal.userId))

  @GetMapping("/kms-rotations")
  @RequiresPermission("platform-ops:read:security")
  fun kmsRotations(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<KmsRotationView>> = ApiResponse.ok(service.kmsRotations(tenantResolver.pin(principal, null)))

  @PostMapping("/kms-rotations")
  @RequiresPermission("platform-ops:manage:security")
  fun recordKmsRotation(
    @RequestBody req: KmsRotationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<KmsRotationView> = ApiResponse.ok(service.recordKmsRotation(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @GetMapping("/worm-check")
  @RequiresPermission("platform-ops:read:security")
  fun wormCheck(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WormCheckView> = ApiResponse.ok(service.wormCheck(tenantResolver.pin(principal, null)))

  @GetMapping("/tenant-isolation-check")
  @RequiresPermission("platform-ops:read:security")
  fun tenantIsolationCheck(
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TenantIsolationCheckView> =
    ApiResponse.ok(
      service.tenantIsolationCheck(
        tenantResolver.pinOrDefault(principal, hospitalId),
        principal.hospitalId,
      ),
    )
}

@RestController
@RequestMapping("/api/v1/platform-ops/reliability")
class ReliabilityController(
  private val service: ReliabilityService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/dr-config")
  @RequiresPermission("platform-ops:read:reliability")
  fun drConfigs(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DrConfigView>> = ApiResponse.ok(service.drConfigs(tenantResolver.pin(principal, null)))

  @PostMapping("/dr-config")
  @RequiresPermission("platform-ops:manage:reliability")
  fun upsertDrConfig(
    @RequestBody req: DrConfigRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DrConfigView> = ApiResponse.ok(service.upsertDrConfig(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @GetMapping("/backup-drills")
  @RequiresPermission("platform-ops:read:reliability")
  fun backupDrills(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BackupDrillView>> = ApiResponse.ok(service.backupDrills(tenantResolver.pin(principal, null)))

  @PostMapping("/backup-drills")
  @RequiresPermission("platform-ops:manage:reliability")
  fun createBackupDrill(
    @RequestBody req: BackupDrillRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BackupDrillView> = ApiResponse.ok(service.createBackupDrill(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PostMapping("/backup-drills/{id}/complete")
  @RequiresPermission("platform-ops:manage:reliability")
  fun completeBackupDrill(
    @PathVariable id: UUID,
    @RequestBody req: BackupDrillCompleteRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BackupDrillView> = ApiResponse.ok(service.completeBackupDrill(id, req, principal.hospitalId, principal.userId))

  @GetMapping("/checklists")
  @RequiresPermission("platform-ops:read:reliability")
  fun checklist(
    @RequestParam(name = "type", defaultValue = "FAILOVER") type: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChecklistView>> = ApiResponse.ok(service.checklist(type, tenantResolver.pin(principal, null)))

  @PostMapping("/checklists")
  @RequiresPermission("platform-ops:manage:reliability")
  fun createChecklistItem(
    @RequestBody req: ChecklistCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChecklistView> = ApiResponse.ok(service.createChecklistItem(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PatchMapping("/checklists/{id}")
  @RequiresPermission("platform-ops:manage:reliability")
  fun updateChecklistItem(
    @PathVariable id: UUID,
    @RequestBody req: ChecklistUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChecklistView> = ApiResponse.ok(service.updateChecklistItem(id, req, principal.hospitalId, principal.userId))

  @GetMapping("/queue")
  @RequiresPermission("platform-ops:read:reliability")
  fun queue(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<QueueItemView>> = ApiResponse.ok(service.queue(tenantResolver.pinOrDefault(principal, null), status))

  @GetMapping("/dlq")
  @RequiresPermission("platform-ops:read:reliability")
  fun dlq(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<QueueItemView>> = ApiResponse.ok(service.queue(tenantResolver.pinOrDefault(principal, null), "DEAD_LETTER"))

  @PostMapping("/queue/{id}/dead-letter")
  @RequiresPermission("platform-ops:manage:reliability")
  fun deadLetter(
    @PathVariable id: UUID,
    @RequestBody req: DeadLetterRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<QueueItemView> = ApiResponse.ok(service.deadLetter(id, req, principal.hospitalId, principal.userId))

  @PostMapping("/queue/{id}/retry")
  @RequiresPermission("platform-ops:manage:reliability")
  fun retry(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<QueueItemView> = ApiResponse.ok(service.retry(id, principal.hospitalId, principal.userId))

  @PostMapping("/idempotency/check")
  @RequiresPermission("platform-ops:read:reliability")
  fun checkIdempotency(
    @RequestBody req: IdempotencyCheckRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IdempotencyCheckView> = ApiResponse.ok(service.checkIdempotency(req, tenantResolver.pinOrDefault(principal, req.hospitalId)))
}

@RestController
@RequestMapping("/api/v1/platform-ops/commercial")
class CommercialController(
  private val service: CommercialService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/support-tickets")
  @RequiresPermission("platform-ops:read:commercial")
  fun tickets(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SupportTicketView>> = ApiResponse.ok(service.tickets(tenantResolver.pin(principal, null)))

  @PostMapping("/support-tickets")
  @RequiresPermission("platform-ops:manage:commercial")
  fun createTicket(
    @RequestBody req: SupportTicketRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SupportTicketView> = ApiResponse.ok(service.createTicket(req, tenantResolver.pinOrDefault(principal, req.hospitalId), principal.userId))

  @PatchMapping("/support-tickets/{id}")
  @RequiresPermission("platform-ops:manage:commercial")
  fun updateTicket(
    @PathVariable id: UUID,
    @RequestBody req: SupportTicketUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SupportTicketView> = ApiResponse.ok(service.updateTicket(id, req, principal.hospitalId, principal.userId))

  @GetMapping("/training")
  @RequiresPermission("platform-ops:read:commercial")
  fun training(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChecklistView>> = ApiResponse.ok(service.trainingChecklist(tenantResolver.pin(principal, null)))

  @PostMapping("/training")
  @RequiresPermission("platform-ops:manage:commercial")
  fun createTraining(
    @RequestBody req: ChecklistCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChecklistView> = ApiResponse.ok(service.createTrainingItem(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PatchMapping("/training/{id}")
  @RequiresPermission("platform-ops:manage:commercial")
  fun updateTraining(
    @PathVariable id: UUID,
    @RequestBody req: ChecklistUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChecklistView> = ApiResponse.ok(service.updateTrainingItem(id, req, principal.hospitalId, principal.userId))

  @GetMapping("/sandbox-config")
  @RequiresPermission("platform-ops:read:commercial")
  fun sandboxConfig(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SandboxConfigView>> = ApiResponse.ok(service.sandboxConfigs(tenantResolver.pin(principal, null)))

  @PostMapping("/sandbox-config")
  @RequiresPermission("platform-ops:manage:commercial")
  fun upsertSandbox(
    @RequestBody req: SandboxConfigRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SandboxConfigView> = ApiResponse.ok(service.upsertSandboxConfig(req, tenantResolver.pinOrDefault(principal, req.hospitalId), principal.userId))

  @GetMapping("/partners")
  @RequiresPermission("platform-ops:read:commercial")
  fun partners(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PartnerView>> = ApiResponse.ok(service.partners(tenantResolver.pin(principal, null)))

  @PostMapping("/partners")
  @RequiresPermission("platform-ops:manage:commercial")
  fun createPartner(
    @RequestBody req: PartnerRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PartnerView> = ApiResponse.ok(service.createPartner(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PostMapping("/partners/{id}/onboarding")
  @RequiresPermission("platform-ops:manage:commercial")
  fun updatePartnerOnboarding(
    @PathVariable id: UUID,
    @RequestBody req: PartnerOnboardingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PartnerView> = ApiResponse.ok(service.updatePartnerOnboarding(id, req, principal.hospitalId, principal.userId))

  @GetMapping("/marketplace-billing")
  @RequiresPermission("platform-ops:read:commercial")
  fun billing(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MarketplaceBillingView>> = ApiResponse.ok(service.marketplaceBilling(tenantResolver.pin(principal, null)))

  @PostMapping("/marketplace-billing")
  @RequiresPermission("platform-ops:manage:commercial")
  fun createBilling(
    @RequestBody req: MarketplaceBillingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MarketplaceBillingView> =
    ApiResponse.ok(service.createMarketplaceBilling(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PatchMapping("/marketplace-billing/{id}/status")
  @RequiresPermission("platform-ops:manage:commercial")
  fun updateBillingStatus(
    @PathVariable id: UUID,
    @RequestBody req: BillingStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MarketplaceBillingView> = ApiResponse.ok(service.updateBillingStatus(id, req, principal.hospitalId, principal.userId))
}

@RestController
@RequestMapping("/api/v1/platform-ops/developer")
class DeveloperOpsController(
  private val service: DeveloperOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/api-keys")
  @RequiresPermission("platform-ops:read:developer")
  fun apiKeys(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DevApiKeyView>> = ApiResponse.ok(service.apiKeys(tenantResolver.pin(principal, null)))

  @PostMapping("/api-keys")
  @RequiresPermission("platform-ops:manage:developer")
  fun issueApiKey(
    @RequestBody req: DevApiKeyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IssuedDevApiKeyView> = ApiResponse.ok(service.issueApiKey(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PostMapping("/api-keys/{id}/revoke")
  @RequiresPermission("platform-ops:manage:developer")
  fun revokeApiKey(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DevApiKeyView> = ApiResponse.ok(service.revokeApiKey(id, principal.hospitalId, principal.userId))

  @GetMapping("/api-versions")
  @RequiresPermission("platform-ops:read:developer")
  fun apiVersions(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ApiVersionView>> = ApiResponse.ok(service.apiVersions(tenantResolver.pin(principal, null)))

  @PostMapping("/api-versions")
  @RequiresPermission("platform-ops:manage:developer")
  fun upsertApiVersion(
    @RequestBody req: ApiVersionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ApiVersionView> = ApiResponse.ok(service.upsertApiVersion(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @GetMapping("/listing-versions")
  @RequiresPermission("platform-ops:read:developer")
  fun listingVersions(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ListingVersionView>> = ApiResponse.ok(service.listingVersions(tenantResolver.pin(principal, null)))

  @PostMapping("/listing-versions")
  @RequiresPermission("platform-ops:manage:developer")
  fun createListingVersion(
    @RequestBody req: ListingVersionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ListingVersionView> = ApiResponse.ok(service.createListingVersion(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PatchMapping("/listing-versions/{id}/status")
  @RequiresPermission("platform-ops:manage:developer")
  fun updateListingVersionStatus(
    @PathVariable id: UUID,
    @RequestBody req: ListingVersionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ListingVersionView> = ApiResponse.ok(service.updateListingVersionStatus(id, req, principal.hospitalId, principal.userId))

  @GetMapping("/api-docs/metadata")
  @RequiresPermission("platform-ops:read:developer")
  fun apiDocsMetadata(): ApiResponse<ApiDocsMetadataView> = ApiResponse.ok(service.apiDocsMetadata())
}

@RestController
@RequestMapping("/api/v1/platform-ops/automation")
class AutomationController(
  private val service: AutomationService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/runbooks")
  @RequiresPermission("platform-ops:read:automation")
  fun runbooks(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RunbookView>> = ApiResponse.ok(service.runbooks(tenantResolver.pin(principal, null)))

  @PostMapping("/runbooks")
  @RequiresPermission("platform-ops:manage:automation")
  fun upsertRunbook(
    @RequestBody req: RunbookRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RunbookView> = ApiResponse.ok(service.upsertRunbook(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @GetMapping("/costs")
  @RequiresPermission("platform-ops:read:automation")
  fun costs(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CostRecordView>> = ApiResponse.ok(service.costRecords(tenantResolver.pin(principal, null)))

  @PostMapping("/costs")
  @RequiresPermission("platform-ops:manage:automation")
  fun createCost(
    @RequestBody req: CostRecordRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CostRecordView> = ApiResponse.ok(service.createCostRecord(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @GetMapping("/costs/summary")
  @RequiresPermission("platform-ops:read:automation")
  fun costSummary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CostSummaryView> = ApiResponse.ok(service.costSummary(tenantResolver.pin(principal, null)))

  @GetMapping("/load-chaos")
  @RequiresPermission("platform-ops:read:automation")
  fun loadChaos(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChecklistView>> = ApiResponse.ok(service.loadChaosChecklist(tenantResolver.pin(principal, null)))

  @PostMapping("/load-chaos")
  @RequiresPermission("platform-ops:manage:automation")
  fun createLoadChaos(
    @RequestBody req: ChecklistCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChecklistView> = ApiResponse.ok(service.createLoadChaosItem(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PatchMapping("/load-chaos/{id}")
  @RequiresPermission("platform-ops:manage:automation")
  fun updateLoadChaos(
    @PathVariable id: UUID,
    @RequestBody req: ChecklistUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChecklistView> = ApiResponse.ok(service.updateLoadChaosItem(id, req, principal.hospitalId, principal.userId))
}
