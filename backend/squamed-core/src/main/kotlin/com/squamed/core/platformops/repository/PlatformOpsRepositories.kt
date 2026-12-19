package com.squamed.core.platformops.repository

import com.squamed.core.platformops.domain.OpsAlertEval
import com.squamed.core.platformops.domain.OpsAlertRule
import com.squamed.core.platformops.domain.OpsAlertRunbook
import com.squamed.core.platformops.domain.OpsApiVersion
import com.squamed.core.platformops.domain.OpsBackupDrill
import com.squamed.core.platformops.domain.OpsBreakGlassRequest
import com.squamed.core.platformops.domain.OpsChecklistItem
import com.squamed.core.platformops.domain.OpsCostRecord
import com.squamed.core.platformops.domain.OpsDataRequest
import com.squamed.core.platformops.domain.OpsDevApiKey
import com.squamed.core.platformops.domain.OpsDrConfig
import com.squamed.core.platformops.domain.OpsErrorEvent
import com.squamed.core.platformops.domain.OpsFeatureFlag
import com.squamed.core.platformops.domain.OpsIncident
import com.squamed.core.platformops.domain.OpsIncidentEvent
import com.squamed.core.platformops.domain.OpsKmsRotation
import com.squamed.core.platformops.domain.OpsListingVersion
import com.squamed.core.platformops.domain.OpsMarketplaceBilling
import com.squamed.core.platformops.domain.OpsPartner
import com.squamed.core.platformops.domain.OpsRelease
import com.squamed.core.platformops.domain.OpsSandboxConfig
import com.squamed.core.platformops.domain.OpsSlo
import com.squamed.core.platformops.domain.OpsSubscriptionRecord
import com.squamed.core.platformops.domain.OpsSupportTicket
import com.squamed.core.platformops.domain.OpsTenantOnboarding
import com.squamed.core.platformops.domain.OpsUsageMeter
import com.squamed.core.platformops.domain.OpsVaptFinding
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface OpsAlertRuleRepository : JpaRepository<OpsAlertRule, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsAlertRule>
}

interface OpsSloRepository : JpaRepository<OpsSlo, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsSlo>
}

interface OpsErrorEventRepository : JpaRepository<OpsErrorEvent, UUID> {
  fun findAllByOrderByOccurredAtDesc(): List<OpsErrorEvent>
}

interface OpsReleaseRepository : JpaRepository<OpsRelease, UUID> {
  fun findAllByOrderByDeployedAtDesc(): List<OpsRelease>
}

interface OpsTenantOnboardingRepository : JpaRepository<OpsTenantOnboarding, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsTenantOnboarding>
}

interface OpsFeatureFlagRepository : JpaRepository<OpsFeatureFlag, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsFeatureFlag>
}

interface OpsUsageMeterRepository : JpaRepository<OpsUsageMeter, UUID> {
  fun findAllByOrderByRecordedAtDesc(): List<OpsUsageMeter>
}

interface OpsSubscriptionRecordRepository : JpaRepository<OpsSubscriptionRecord, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsSubscriptionRecord>
}

interface OpsDataRequestRepository : JpaRepository<OpsDataRequest, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsDataRequest>
}

interface OpsBreakGlassRequestRepository : JpaRepository<OpsBreakGlassRequest, UUID> {
  fun findAllByOrderByRequestedAtDesc(): List<OpsBreakGlassRequest>
}

interface OpsKmsRotationRepository : JpaRepository<OpsKmsRotation, UUID> {
  fun findAllByOrderByRotatedAtDesc(): List<OpsKmsRotation>
}

interface OpsDrConfigRepository : JpaRepository<OpsDrConfig, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsDrConfig>
}

interface OpsBackupDrillRepository : JpaRepository<OpsBackupDrill, UUID> {
  fun findAllByOrderByBackupAtDesc(): List<OpsBackupDrill>
}

interface OpsChecklistItemRepository : JpaRepository<OpsChecklistItem, UUID> {
  fun findAllByOrderBySortOrderAsc(): List<OpsChecklistItem>
}

interface OpsSupportTicketRepository : JpaRepository<OpsSupportTicket, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsSupportTicket>
}

interface OpsSandboxConfigRepository : JpaRepository<OpsSandboxConfig, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsSandboxConfig>
}

interface OpsPartnerRepository : JpaRepository<OpsPartner, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsPartner>
}

interface OpsMarketplaceBillingRepository : JpaRepository<OpsMarketplaceBilling, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsMarketplaceBilling>
}

interface OpsDevApiKeyRepository : JpaRepository<OpsDevApiKey, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsDevApiKey>
}

interface OpsApiVersionRepository : JpaRepository<OpsApiVersion, UUID> {
  fun findAllByOrderByReleasedAtDesc(): List<OpsApiVersion>
}

interface OpsListingVersionRepository : JpaRepository<OpsListingVersion, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsListingVersion>
}

interface OpsAlertRunbookRepository : JpaRepository<OpsAlertRunbook, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsAlertRunbook>
}

interface OpsCostRecordRepository : JpaRepository<OpsCostRecord, UUID> {
  fun findAllByOrderByPeriodStartDesc(): List<OpsCostRecord>
}

interface OpsIncidentRepository : JpaRepository<OpsIncident, UUID> {
  fun findAllByOrderByDetectedAtDesc(): List<OpsIncident>
}

interface OpsIncidentEventRepository : JpaRepository<OpsIncidentEvent, UUID> {
  fun findByIncidentIdOrderByOccurredAtAsc(incidentId: UUID): List<OpsIncidentEvent>
}

interface OpsAlertEvalRepository : JpaRepository<OpsAlertEval, UUID> {
  fun findAllByOrderByEvaluatedAtDesc(): List<OpsAlertEval>
}

interface OpsVaptFindingRepository : JpaRepository<OpsVaptFinding, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<OpsVaptFinding>
}
