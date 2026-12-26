package com.squamed.core.enterpriseplus.service

import com.squamed.core.enterpriseplus.api.EntPlusBenchmarkMetricDto
import com.squamed.core.enterpriseplus.api.EntPlusBenchmarkMetricRequest
import com.squamed.core.enterpriseplus.api.EntPlusConfigDriftDto
import com.squamed.core.enterpriseplus.api.EntPlusConfigDriftRequest
import com.squamed.core.enterpriseplus.api.EntPlusFranchiseBillingDto
import com.squamed.core.enterpriseplus.api.EntPlusFranchiseBillingRequest
import com.squamed.core.enterpriseplus.api.EntPlusInterBranchTransferDto
import com.squamed.core.enterpriseplus.api.EntPlusInterBranchTransferRequest
import com.squamed.core.enterpriseplus.api.EntPlusMfaPolicyDto
import com.squamed.core.enterpriseplus.api.EntPlusMfaPolicyRequest
import com.squamed.core.enterpriseplus.api.EntPlusPamSessionDto
import com.squamed.core.enterpriseplus.api.EntPlusPamSessionRequest
import com.squamed.core.enterpriseplus.api.EntPlusReleaseRingDto
import com.squamed.core.enterpriseplus.api.EntPlusReleaseRingRequest
import com.squamed.core.enterpriseplus.api.EntPlusScimSyncDto
import com.squamed.core.enterpriseplus.api.EntPlusScimSyncRequest
import com.squamed.core.enterpriseplus.api.EntPlusSharedServiceDto
import com.squamed.core.enterpriseplus.api.EntPlusSharedServiceRequest
import com.squamed.core.enterpriseplus.api.EntPlusSsoConfigDto
import com.squamed.core.enterpriseplus.api.EntPlusSsoConfigRequest
import com.squamed.core.enterpriseplus.api.EntPlusStatusRequest
import com.squamed.core.enterpriseplus.api.EntPlusSummaryDto
import com.squamed.core.enterpriseplus.api.EntPlusTransferPricingRequest
import com.squamed.core.enterpriseplus.api.EntPlusTransferPricingRuleDto
import com.squamed.core.enterpriseplus.domain.EntPlusBenchmarkMetric
import com.squamed.core.enterpriseplus.domain.EntPlusConfigDrift
import com.squamed.core.enterpriseplus.domain.EntPlusFranchiseBilling
import com.squamed.core.enterpriseplus.domain.EntPlusInterBranchTransfer
import com.squamed.core.enterpriseplus.domain.EntPlusMfaPolicy
import com.squamed.core.enterpriseplus.domain.EntPlusPamSession
import com.squamed.core.enterpriseplus.domain.EntPlusReleaseRing
import com.squamed.core.enterpriseplus.domain.EntPlusScimSync
import com.squamed.core.enterpriseplus.domain.EntPlusSharedService
import com.squamed.core.enterpriseplus.domain.EntPlusSsoConfig
import com.squamed.core.enterpriseplus.domain.EntPlusTransferPricingRule
import com.squamed.core.enterpriseplus.repository.EntPlusBenchmarkMetricRepository
import com.squamed.core.enterpriseplus.repository.EntPlusConfigDriftRepository
import com.squamed.core.enterpriseplus.repository.EntPlusFranchiseBillingRepository
import com.squamed.core.enterpriseplus.repository.EntPlusInterBranchTransferRepository
import com.squamed.core.enterpriseplus.repository.EntPlusMfaPolicyRepository
import com.squamed.core.enterpriseplus.repository.EntPlusPamSessionRepository
import com.squamed.core.enterpriseplus.repository.EntPlusReleaseRingRepository
import com.squamed.core.enterpriseplus.repository.EntPlusScimSyncRepository
import com.squamed.core.enterpriseplus.repository.EntPlusSharedServiceRepository
import com.squamed.core.enterpriseplus.repository.EntPlusSsoConfigRepository
import com.squamed.core.enterpriseplus.repository.EntPlusTransferPricingRuleRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class EntPlusService(
  private val sharedServiceRepository: EntPlusSharedServiceRepository,
  private val transferRepository: EntPlusInterBranchTransferRepository,
  private val pricingRepository: EntPlusTransferPricingRuleRepository,
  private val ssoConfigRepository: EntPlusSsoConfigRepository,
  private val scimSyncRepository: EntPlusScimSyncRepository,
  private val mfaPolicyRepository: EntPlusMfaPolicyRepository,
  private val pamSessionRepository: EntPlusPamSessionRepository,
  private val releaseRingRepository: EntPlusReleaseRingRepository,
  private val configDriftRepository: EntPlusConfigDriftRepository,
  private val benchmarkRepository: EntPlusBenchmarkMetricRepository,
  private val franchiseRepository: EntPlusFranchiseBillingRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  companion object {
    val SHARED_SERVICE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val TRANSFER_STATUSES = setOf("REQUESTED", "IN_TRANSIT", "COMPLETED", "CANCELLED")
    val PRICING_STATUSES = setOf("ACTIVE", "RETIRED")
    val SSO_STATUSES = setOf("ACTIVE", "INACTIVE")
    val SCIM_STATUSES = setOf("SUCCESS", "FAILED")
    val MFA_STATUSES = setOf("ACTIVE", "INACTIVE")
    val PAM_STATUSES = setOf("ACTIVE", "ENDED", "REVOKED")
    val RELEASE_STATUSES = setOf("PLANNED", "IN_PROGRESS", "COMPLETED", "ROLLED_BACK")
    val DRIFT_STATUSES = setOf("OPEN", "RESOLVED", "ACCEPTED")
    val BENCHMARK_STATUSES = setOf("PUBLISHED")
    val FRANCHISE_STATUSES = setOf("DRAFT", "APPROVED", "INVOICED", "PAID")
    val SSO_PROTOCOLS = setOf("SAML", "OIDC")
  }

  private fun String?.trimOrNull(): String? = this?.trim()?.ifEmpty { null }

  private fun requireText(
    raw: String?,
    maxLength: Int,
    code: String,
  ): String {
    val value = raw.trimOrNull() ?: throw IllegalArgumentException(code)
    require(value.length <= maxLength) { code }
    return value
  }

  private fun optionalText(
    raw: String?,
    maxLength: Int,
  ): String? = raw?.trim()?.take(maxLength)?.ifEmpty { null }

  private fun requireStatus(
    raw: String?,
    allowed: Set<String>,
    code: String,
    default: String? = null,
  ): String {
    val value = raw.trimOrNull()?.uppercase() ?: default ?: throw IllegalArgumentException(code)
    require(value in allowed) { code }
    return value
  }

  private fun validateFilterStatus(
    raw: String?,
    allowed: Set<String>,
    code: String,
  ): String? {
    val value = raw.trimOrNull()?.uppercase()
    if (value != null) require(value in allowed) { code }
    return value
  }

  private fun UUID?.matchesScope(rowHospitalId: UUID?): Boolean = this == null || rowHospitalId == null || rowHospitalId == this

  private fun requireScope(
    rowHospitalId: UUID?,
    scopeHospitalId: UUID?,
    code: String,
  ) {
    require(scopeHospitalId == null || rowHospitalId == scopeHospitalId) { code }
  }

  private fun publishEvent(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID?,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "enterpriseplus",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "ENTERPRISE_PLUS"),
      ),
    )
  }

  // --- Shared services -----------------------------------------------------
  @Transactional(readOnly = true)
  fun sharedServices(
    status: String?,
    groupId: UUID?,
    hospitalId: UUID?,
  ): List<EntPlusSharedServiceDto> {
    val st = validateFilterStatus(status, SHARED_SERVICE_STATUSES, "ENTPLUS_SHARED_SERVICE_STATUS_INVALID")
    val rows =
      if (groupId != null) {
        sharedServiceRepository.findByGroupIdOrderByCreatedAtDesc(groupId)
      } else {
        sharedServiceRepository.findAllByOrderByCreatedAtDesc()
      }
    return rows
      .filter { st == null || it.status == st }
      .filter { hospitalId.matchesScope(it.hospitalId) }
      .map { EntPlusSharedServiceDto.from(it) }
  }

  @Transactional
  fun createSharedService(
    req: EntPlusSharedServiceRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): EntPlusSharedServiceDto {
    val serviceCode = requireText(req.serviceCode, 60, "ENTPLUS_SHARED_SERVICE_CODE_INVALID").uppercase()
    val serviceName = requireText(req.serviceName, 200, "ENTPLUS_SHARED_SERVICE_NAME_INVALID")
    val status = requireStatus(req.status, SHARED_SERVICE_STATUSES, "ENTPLUS_SHARED_SERVICE_STATUS_INVALID", "ACTIVE")
    val saved =
      sharedServiceRepository.save(
        EntPlusSharedService(
          groupId = req.groupId,
          hospitalId = hospitalId,
          serviceCode = serviceCode,
          serviceName = serviceName,
          ownerDepartment = optionalText(req.ownerDepartment, 120),
          status = status,
        ).also { it.createdBy = actorId },
      )
    return EntPlusSharedServiceDto.from(saved)
  }

  @Transactional
  fun updateSharedServiceStatus(
    id: UUID,
    req: EntPlusStatusRequest,
    scopeHospitalId: UUID?,
    actorId: UUID?,
  ): EntPlusSharedServiceDto {
    val status = requireStatus(req.status, SHARED_SERVICE_STATUSES, "ENTPLUS_SHARED_SERVICE_STATUS_INVALID")
    val entity =
      sharedServiceRepository.findById(id).orElseThrow { IllegalArgumentException("ENTPLUS_SHARED_SERVICE_NOT_FOUND") }
    requireScope(entity.hospitalId, scopeHospitalId, "ENTPLUS_SHARED_SERVICE_NOT_FOUND")
    entity.status = status
    entity.updatedBy = actorId
    return EntPlusSharedServiceDto.from(sharedServiceRepository.save(entity))
  }

  // --- Inter-branch transfers ----------------------------------------------
  @Transactional(readOnly = true)
  fun transfers(
    status: String?,
    groupId: UUID?,
    scopeHospitalId: UUID?,
  ): List<EntPlusInterBranchTransferDto> {
    val st = validateFilterStatus(status, TRANSFER_STATUSES, "ENTPLUS_TRANSFER_STATUS_INVALID")
    val rows = if (groupId != null) transferRepository.findByGroupIdOrderByRequestedAtDesc(groupId) else transferRepository.findAllByOrderByRequestedAtDesc()
    return rows
      .filter { st == null || it.status == st }
      .filter { scopeHospitalId == null || it.fromHospitalId == scopeHospitalId || it.toHospitalId == scopeHospitalId }
      .map { EntPlusInterBranchTransferDto.from(it) }
  }

  @Transactional
  fun createTransfer(
    req: EntPlusInterBranchTransferRequest,
    fromHospitalId: UUID?,
    actorId: UUID?,
  ): EntPlusInterBranchTransferDto {
    val from = fromHospitalId ?: throw IllegalArgumentException("ENTPLUS_TRANSFER_FROM_REQUIRED")
    val to = req.toHospitalId ?: throw IllegalArgumentException("ENTPLUS_TRANSFER_TO_REQUIRED")
    require(from != to) { "ENTPLUS_TRANSFER_SAME_HOSPITAL" }
    val itemName = requireText(req.itemName, 200, "ENTPLUS_TRANSFER_ITEM_INVALID")
    val quantity = req.quantity ?: throw IllegalArgumentException("ENTPLUS_TRANSFER_QUANTITY_REQUIRED")
    require(quantity.signum() > 0) { "ENTPLUS_TRANSFER_QUANTITY_INVALID" }
    val value = req.valueInr ?: throw IllegalArgumentException("ENTPLUS_TRANSFER_VALUE_REQUIRED")
    require(value.signum() >= 0) { "ENTPLUS_TRANSFER_VALUE_INVALID" }
    val saved =
      transferRepository.save(
        EntPlusInterBranchTransfer(
          groupId = req.groupId,
          fromHospitalId = from,
          toHospitalId = to,
          itemName = itemName,
          quantity = quantity,
          valueInr = value,
          status = "REQUESTED",
          requestedAt = Instant.now(),
        ).also { it.createdBy = actorId },
      )
    return EntPlusInterBranchTransferDto.from(saved)
  }

  @Transactional
  fun updateTransferStatus(
    id: UUID,
    req: EntPlusStatusRequest,
    scopeHospitalId: UUID?,
    actorId: UUID?,
  ): EntPlusInterBranchTransferDto {
    val status = requireStatus(req.status, TRANSFER_STATUSES, "ENTPLUS_TRANSFER_STATUS_INVALID")
    val entity =
      transferRepository.findById(id).orElseThrow { IllegalArgumentException("ENTPLUS_TRANSFER_NOT_FOUND") }
    require(scopeHospitalId == null || entity.fromHospitalId == scopeHospitalId || entity.toHospitalId == scopeHospitalId) {
      "ENTPLUS_TRANSFER_NOT_FOUND"
    }
    val wasCompleted = entity.status == "COMPLETED"
    entity.status = status
    entity.completedAt = if (status == "COMPLETED") entity.completedAt ?: Instant.now() else null
    entity.updatedBy = actorId
    val saved = transferRepository.save(entity)
    if (status == "COMPLETED" && !wasCompleted) {
      publishEvent(
        eventType = "enterpriseplus.transfer_completed",
        entityType = "inter_branch_transfer",
        entityId = saved.id,
        hospitalId = saved.fromHospitalId,
        payload =
          mapOf(
            "transferId" to saved.id,
            "groupId" to saved.groupId,
            "fromHospitalId" to saved.fromHospitalId,
            "toHospitalId" to saved.toHospitalId,
            "itemName" to saved.itemName,
            "quantity" to saved.quantity,
            "valueInr" to saved.valueInr,
            "status" to saved.status,
          ),
      )
    }
    return EntPlusInterBranchTransferDto.from(saved)
  }

  // --- Transfer pricing ----------------------------------------------------
  @Transactional(readOnly = true)
  fun pricingRules(
    status: String?,
    groupId: UUID?,
    serviceCode: String?,
  ): List<EntPlusTransferPricingRuleDto> {
    val st = validateFilterStatus(status, PRICING_STATUSES, "ENTPLUS_PRICING_STATUS_INVALID")
    val code = serviceCode.trimOrNull()?.uppercase()
    val rows = if (groupId != null) pricingRepository.findByGroupIdOrderByCreatedAtDesc(groupId) else pricingRepository.findAllByOrderByCreatedAtDesc()
    return rows
      .filter { st == null || it.status == st }
      .filter { code == null || it.serviceCode == code }
      .map { EntPlusTransferPricingRuleDto.from(it) }
  }

  @Transactional
  fun createPricingRule(
    req: EntPlusTransferPricingRequest,
    actorId: UUID?,
  ): EntPlusTransferPricingRuleDto {
    val serviceCode = requireText(req.serviceCode, 60, "ENTPLUS_PRICING_SERVICE_CODE_INVALID").uppercase()
    val method = requireText(req.pricingMethod, 40, "ENTPLUS_PRICING_METHOD_INVALID").uppercase()
    val rate = req.ratePct ?: throw IllegalArgumentException("ENTPLUS_PRICING_RATE_REQUIRED")
    require(rate.signum() >= 0) { "ENTPLUS_PRICING_RATE_INVALID" }
    val status = requireStatus(req.status, PRICING_STATUSES, "ENTPLUS_PRICING_STATUS_INVALID", "ACTIVE")
    val saved =
      pricingRepository.save(
        EntPlusTransferPricingRule(
          groupId = req.groupId,
          serviceCode = serviceCode,
          pricingMethod = method,
          ratePct = rate,
          status = status,
        ).also { it.createdBy = actorId },
      )
    return EntPlusTransferPricingRuleDto.from(saved)
  }

  @Transactional
  fun updatePricingRuleStatus(
    id: UUID,
    req: EntPlusStatusRequest,
    actorId: UUID?,
  ): EntPlusTransferPricingRuleDto {
    val status = requireStatus(req.status, PRICING_STATUSES, "ENTPLUS_PRICING_STATUS_INVALID")
    val entity =
      pricingRepository.findById(id).orElseThrow { IllegalArgumentException("ENTPLUS_PRICING_NOT_FOUND") }
    entity.status = status
    entity.updatedBy = actorId
    return EntPlusTransferPricingRuleDto.from(pricingRepository.save(entity))
  }

  // --- SSO configs ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun ssoConfigs(
    hospitalId: UUID,
    status: String?,
  ): List<EntPlusSsoConfigDto> {
    val st = validateFilterStatus(status, SSO_STATUSES, "ENTPLUS_SSO_STATUS_INVALID")
    return ssoConfigRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EntPlusSsoConfigDto.from(it) }
  }

  @Transactional
  fun createSsoConfig(
    hospitalId: UUID,
    req: EntPlusSsoConfigRequest,
    actorId: UUID?,
  ): EntPlusSsoConfigDto {
    val providerName = requireText(req.providerName, 160, "ENTPLUS_SSO_PROVIDER_INVALID")
    val protocol = requireStatus(req.protocol, SSO_PROTOCOLS, "ENTPLUS_SSO_PROTOCOL_INVALID")
    val entityId = optionalText(req.entityId, 255)
    val metadataUrl = optionalText(req.metadataUrl, 500)
    val status = requireStatus(req.status, SSO_STATUSES, "ENTPLUS_SSO_STATUS_INVALID", "ACTIVE")
    val saved =
      ssoConfigRepository.save(
        EntPlusSsoConfig(
          hospitalId = hospitalId,
          providerName = providerName,
          protocol = protocol,
          entityId = entityId,
          metadataUrl = metadataUrl,
          status = status,
        ).also { it.createdBy = actorId },
      )
    return EntPlusSsoConfigDto.from(saved)
  }

  @Transactional
  fun updateSsoConfigStatus(
    id: UUID,
    hospitalId: UUID,
    req: EntPlusStatusRequest,
    actorId: UUID?,
  ): EntPlusSsoConfigDto {
    val status = requireStatus(req.status, SSO_STATUSES, "ENTPLUS_SSO_STATUS_INVALID")
    val entity =
      ssoConfigRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ENTPLUS_SSO_NOT_FOUND")
    entity.status = status
    entity.updatedBy = actorId
    return EntPlusSsoConfigDto.from(ssoConfigRepository.save(entity))
  }

  // --- SCIM syncs ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun scimSyncs(
    hospitalId: UUID,
    status: String?,
  ): List<EntPlusScimSyncDto> {
    val st = validateFilterStatus(status, SCIM_STATUSES, "ENTPLUS_SCIM_STATUS_INVALID")
    return scimSyncRepository
      .findByHospitalIdOrderBySyncedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EntPlusScimSyncDto.from(it) }
  }

  @Transactional
  fun createScimSync(
    hospitalId: UUID,
    req: EntPlusScimSyncRequest,
    actorId: UUID?,
  ): EntPlusScimSyncDto {
    val providerName = requireText(req.providerName, 160, "ENTPLUS_SCIM_PROVIDER_INVALID")
    val users = req.usersSynced ?: 0
    require(users >= 0) { "ENTPLUS_SCIM_USERS_INVALID" }
    val groups = req.groupsSynced ?: 0
    require(groups >= 0) { "ENTPLUS_SCIM_GROUPS_INVALID" }
    val status = requireStatus(req.status, SCIM_STATUSES, "ENTPLUS_SCIM_STATUS_INVALID", "SUCCESS")
    val saved =
      scimSyncRepository.save(
        EntPlusScimSync(
          hospitalId = hospitalId,
          providerName = providerName,
          usersSynced = users,
          groupsSynced = groups,
          status = status,
          syncedAt = Instant.now(),
        ).also { it.createdBy = actorId },
      )
    return EntPlusScimSyncDto.from(saved)
  }

  // --- MFA policies --------------------------------------------------------
  @Transactional(readOnly = true)
  fun mfaPolicies(
    hospitalId: UUID,
    status: String?,
    roleCode: String?,
  ): List<EntPlusMfaPolicyDto> {
    val st = validateFilterStatus(status, MFA_STATUSES, "ENTPLUS_MFA_STATUS_INVALID")
    val role = roleCode.trimOrNull()?.uppercase()
    return mfaPolicyRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { role == null || it.roleCode == role }
      .map { EntPlusMfaPolicyDto.from(it) }
  }

  @Transactional
  fun createMfaPolicy(
    hospitalId: UUID,
    req: EntPlusMfaPolicyRequest,
    actorId: UUID?,
  ): EntPlusMfaPolicyDto {
    val roleCode = requireText(req.roleCode, 60, "ENTPLUS_MFA_ROLE_INVALID").uppercase()
    val status = requireStatus(req.status, MFA_STATUSES, "ENTPLUS_MFA_STATUS_INVALID", "ACTIVE")
    val saved =
      mfaPolicyRepository.save(
        EntPlusMfaPolicy(
          hospitalId = hospitalId,
          roleCode = roleCode,
          mfaRequired = req.mfaRequired ?: true,
          methods = optionalText(req.methods, 200),
          status = status,
        ).also { it.createdBy = actorId },
      )
    return EntPlusMfaPolicyDto.from(saved)
  }

  @Transactional
  fun updateMfaPolicyStatus(
    id: UUID,
    hospitalId: UUID,
    req: EntPlusStatusRequest,
    actorId: UUID?,
  ): EntPlusMfaPolicyDto {
    val status = requireStatus(req.status, MFA_STATUSES, "ENTPLUS_MFA_STATUS_INVALID")
    val entity =
      mfaPolicyRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ENTPLUS_MFA_NOT_FOUND")
    entity.status = status
    entity.updatedBy = actorId
    return EntPlusMfaPolicyDto.from(mfaPolicyRepository.save(entity))
  }

  // --- PAM sessions --------------------------------------------------------
  @Transactional(readOnly = true)
  fun pamSessions(
    hospitalId: UUID,
    status: String?,
  ): List<EntPlusPamSessionDto> {
    val st = validateFilterStatus(status, PAM_STATUSES, "ENTPLUS_PAM_STATUS_INVALID")
    return pamSessionRepository
      .findByHospitalIdOrderByStartedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EntPlusPamSessionDto.from(it) }
  }

  @Transactional
  fun createPamSession(
    hospitalId: UUID,
    req: EntPlusPamSessionRequest,
    actorId: UUID?,
  ): EntPlusPamSessionDto {
    val resourceName = requireText(req.resourceName, 200, "ENTPLUS_PAM_RESOURCE_INVALID")
    val saved =
      pamSessionRepository.save(
        EntPlusPamSession(
          hospitalId = hospitalId,
          userId = req.userId,
          resourceName = resourceName,
          reason = req.reason.trimOrNull(),
          status = "ACTIVE",
          startedAt = Instant.now(),
          approvedBy = req.approvedBy,
        ).also { it.createdBy = actorId },
      )
    publishEvent(
      eventType = "enterpriseplus.pam_started",
      entityType = "pam_session",
      entityId = saved.id,
      hospitalId = saved.hospitalId,
      payload =
        mapOf(
          "pamSessionId" to saved.id,
          "hospitalId" to saved.hospitalId,
          "userId" to saved.userId,
          "resourceName" to saved.resourceName,
          "reason" to saved.reason,
          "approvedBy" to saved.approvedBy,
          "status" to saved.status,
        ),
    )
    return EntPlusPamSessionDto.from(saved)
  }

  @Transactional
  fun updatePamSessionStatus(
    id: UUID,
    hospitalId: UUID,
    req: EntPlusStatusRequest,
    actorId: UUID?,
  ): EntPlusPamSessionDto {
    val status = requireStatus(req.status, PAM_STATUSES, "ENTPLUS_PAM_STATUS_INVALID")
    val entity =
      pamSessionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ENTPLUS_PAM_NOT_FOUND")
    entity.status = status
    entity.endedAt = if (status == "ACTIVE") null else entity.endedAt ?: Instant.now()
    entity.updatedBy = actorId
    return EntPlusPamSessionDto.from(pamSessionRepository.save(entity))
  }

  // --- Release rings -------------------------------------------------------
  @Transactional(readOnly = true)
  fun releaseRings(
    status: String?,
    groupId: UUID?,
  ): List<EntPlusReleaseRingDto> {
    val st = validateFilterStatus(status, RELEASE_STATUSES, "ENTPLUS_RELEASE_STATUS_INVALID")
    val rows = if (groupId != null) releaseRingRepository.findByGroupIdOrderByCreatedAtDesc(groupId) else releaseRingRepository.findAllByOrderByCreatedAtDesc()
    return rows
      .filter { st == null || it.status == st }
      .map { EntPlusReleaseRingDto.from(it) }
  }

  @Transactional
  fun createReleaseRing(
    req: EntPlusReleaseRingRequest,
    actorId: UUID?,
  ): EntPlusReleaseRingDto {
    val ringName = requireText(req.ringName, 120, "ENTPLUS_RELEASE_RING_NAME_INVALID")
    val version = requireText(req.version, 60, "ENTPLUS_RELEASE_VERSION_INVALID")
    val status = requireStatus(req.status, RELEASE_STATUSES, "ENTPLUS_RELEASE_STATUS_INVALID", "PLANNED")
    val saved =
      releaseRingRepository.save(
        EntPlusReleaseRing(
          groupId = req.groupId,
          ringName = ringName,
          releaseVersion = version,
          status = status,
          rolledOutAt = if (status == "COMPLETED") Instant.now() else null,
        ).also { it.createdBy = actorId },
      )
    if (status == "COMPLETED") publishReleaseCompleted(saved)
    return EntPlusReleaseRingDto.from(saved)
  }

  @Transactional
  fun updateReleaseRingStatus(
    id: UUID,
    req: EntPlusStatusRequest,
    actorId: UUID?,
  ): EntPlusReleaseRingDto {
    val status = requireStatus(req.status, RELEASE_STATUSES, "ENTPLUS_RELEASE_STATUS_INVALID")
    val entity =
      releaseRingRepository.findById(id).orElseThrow { IllegalArgumentException("ENTPLUS_RELEASE_NOT_FOUND") }
    val wasCompleted = entity.status == "COMPLETED"
    entity.status = status
    entity.rolledOutAt = if (status == "COMPLETED") entity.rolledOutAt ?: Instant.now() else null
    entity.updatedBy = actorId
    val saved = releaseRingRepository.save(entity)
    if (status == "COMPLETED" && !wasCompleted) publishReleaseCompleted(saved)
    return EntPlusReleaseRingDto.from(saved)
  }

  private fun publishReleaseCompleted(ring: EntPlusReleaseRing) {
    publishEvent(
      eventType = "enterpriseplus.release_completed",
      entityType = "release_ring",
      entityId = ring.id,
      hospitalId = null,
      payload =
        mapOf(
          "releaseRingId" to ring.id,
          "groupId" to ring.groupId,
          "ringName" to ring.ringName,
          "version" to ring.releaseVersion,
          "status" to ring.status,
        ),
    )
  }

  // --- Config drift --------------------------------------------------------
  @Transactional(readOnly = true)
  fun configDrift(
    hospitalId: UUID,
    status: String?,
  ): List<EntPlusConfigDriftDto> {
    val st = validateFilterStatus(status, DRIFT_STATUSES, "ENTPLUS_DRIFT_STATUS_INVALID")
    return configDriftRepository
      .findByHospitalIdOrderByDetectedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EntPlusConfigDriftDto.from(it) }
  }

  @Transactional
  fun createConfigDrift(
    hospitalId: UUID,
    req: EntPlusConfigDriftRequest,
    actorId: UUID?,
  ): EntPlusConfigDriftDto {
    val configKey = requireText(req.configKey, 200, "ENTPLUS_DRIFT_CONFIG_KEY_INVALID")
    val saved =
      configDriftRepository.save(
        EntPlusConfigDrift(
          hospitalId = hospitalId,
          configKey = configKey,
          expectedValue = req.expectedValue.trimOrNull(),
          actualValue = req.actualValue.trimOrNull(),
          status = "OPEN",
          detectedAt = Instant.now(),
        ).also { it.createdBy = actorId },
      )
    publishEvent(
      eventType = "enterpriseplus.config_drift_detected",
      entityType = "config_drift",
      entityId = saved.id,
      hospitalId = saved.hospitalId,
      payload =
        mapOf(
          "configDriftId" to saved.id,
          "hospitalId" to saved.hospitalId,
          "configKey" to saved.configKey,
          "expectedValue" to saved.expectedValue,
          "actualValue" to saved.actualValue,
          "status" to saved.status,
        ),
    )
    return EntPlusConfigDriftDto.from(saved)
  }

  @Transactional
  fun updateConfigDriftStatus(
    id: UUID,
    hospitalId: UUID,
    req: EntPlusStatusRequest,
    actorId: UUID?,
  ): EntPlusConfigDriftDto {
    val status = requireStatus(req.status, DRIFT_STATUSES, "ENTPLUS_DRIFT_STATUS_INVALID")
    val entity =
      configDriftRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ENTPLUS_DRIFT_NOT_FOUND")
    entity.status = status
    entity.resolvedAt = if (status == "RESOLVED") entity.resolvedAt ?: Instant.now() else null
    entity.updatedBy = actorId
    return EntPlusConfigDriftDto.from(configDriftRepository.save(entity))
  }

  // --- Benchmarks ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun benchmarks(
    metricCode: String?,
    hospitalId: UUID?,
    groupId: UUID?,
    period: String?,
  ): List<EntPlusBenchmarkMetricDto> {
    val code = metricCode.trimOrNull()?.uppercase()
    val periodFilter = period.trimOrNull()
    val rows = if (groupId != null) benchmarkRepository.findByGroupIdOrderByCreatedAtDesc(groupId) else benchmarkRepository.findAllByOrderByCreatedAtDesc()
    return rows
      .filter { code == null || it.metricCode == code }
      .filter { periodFilter == null || it.period == periodFilter }
      .filter { hospitalId.matchesScope(it.hospitalId) }
      .map { EntPlusBenchmarkMetricDto.from(it) }
  }

  @Transactional
  fun createBenchmark(
    req: EntPlusBenchmarkMetricRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): EntPlusBenchmarkMetricDto {
    val metricCode = requireText(req.metricCode, 80, "ENTPLUS_BENCHMARK_METRIC_CODE_INVALID").uppercase()
    val period = requireText(req.period, 40, "ENTPLUS_BENCHMARK_PERIOD_INVALID")
    val value = req.value ?: throw IllegalArgumentException("ENTPLUS_BENCHMARK_VALUE_REQUIRED")
    val percentile = req.percentile
    if (percentile != null) {
      require(percentile >= BigDecimal.ZERO && percentile <= BigDecimal(100)) { "ENTPLUS_BENCHMARK_PERCENTILE_INVALID" }
    }
    val saved =
      benchmarkRepository.save(
        EntPlusBenchmarkMetric(
          groupId = req.groupId,
          metricCode = metricCode,
          hospitalId = hospitalId,
          period = period,
          value = value,
          percentile = percentile,
          status = "PUBLISHED",
        ).also { it.createdBy = actorId },
      )
    return EntPlusBenchmarkMetricDto.from(saved)
  }

  // --- Franchise billing ---------------------------------------------------
  @Transactional(readOnly = true)
  fun franchiseBilling(
    status: String?,
    hospitalId: UUID?,
    groupId: UUID?,
    period: String?,
  ): List<EntPlusFranchiseBillingDto> {
    val st = validateFilterStatus(status, FRANCHISE_STATUSES, "ENTPLUS_FRANCHISE_STATUS_INVALID")
    val periodFilter = period.trimOrNull()
    val rows = if (groupId != null) franchiseRepository.findByGroupIdOrderByCreatedAtDesc(groupId) else franchiseRepository.findAllByOrderByCreatedAtDesc()
    return rows
      .filter { st == null || it.status == st }
      .filter { periodFilter == null || it.period == periodFilter }
      .filter { hospitalId.matchesScope(it.hospitalId) }
      .map { EntPlusFranchiseBillingDto.from(it) }
  }

  @Transactional
  fun createFranchiseBilling(
    req: EntPlusFranchiseBillingRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): EntPlusFranchiseBillingDto {
    val franchiseName = requireText(req.franchiseName, 200, "ENTPLUS_FRANCHISE_NAME_INVALID")
    val feePct = req.feePct ?: throw IllegalArgumentException("ENTPLUS_FRANCHISE_FEE_REQUIRED")
    require(feePct >= BigDecimal.ZERO && feePct <= BigDecimal(100)) { "ENTPLUS_FRANCHISE_FEE_INVALID" }
    val period = requireText(req.period, 40, "ENTPLUS_FRANCHISE_PERIOD_INVALID")
    val amount = req.amountInr ?: throw IllegalArgumentException("ENTPLUS_FRANCHISE_AMOUNT_REQUIRED")
    require(amount.signum() >= 0) { "ENTPLUS_FRANCHISE_AMOUNT_INVALID" }
    val status = requireStatus(req.status, FRANCHISE_STATUSES, "ENTPLUS_FRANCHISE_STATUS_INVALID", "DRAFT")
    val saved =
      franchiseRepository.save(
        EntPlusFranchiseBilling(
          groupId = req.groupId,
          franchiseName = franchiseName,
          hospitalId = hospitalId,
          feePct = feePct,
          period = period,
          amountInr = amount,
          status = status,
        ).also { it.createdBy = actorId },
      )
    return EntPlusFranchiseBillingDto.from(saved)
  }

  @Transactional
  fun updateFranchiseBillingStatus(
    id: UUID,
    req: EntPlusStatusRequest,
    scopeHospitalId: UUID?,
    actorId: UUID?,
  ): EntPlusFranchiseBillingDto {
    val status = requireStatus(req.status, FRANCHISE_STATUSES, "ENTPLUS_FRANCHISE_STATUS_INVALID")
    val entity =
      franchiseRepository.findById(id).orElseThrow { IllegalArgumentException("ENTPLUS_FRANCHISE_NOT_FOUND") }
    requireScope(entity.hospitalId, scopeHospitalId, "ENTPLUS_FRANCHISE_NOT_FOUND")
    entity.status = status
    entity.updatedBy = actorId
    return EntPlusFranchiseBillingDto.from(franchiseRepository.save(entity))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): EntPlusSummaryDto {
    val sharedServices = sharedServiceRepository.findAll()
    val transfers = transferRepository.findAll()
    val pricingRules = pricingRepository.findAll()
    val ssoConfigs = ssoConfigRepository.findAll()
    val scimSyncs = scimSyncRepository.findAll()
    val mfaPolicies = mfaPolicyRepository.findAll()
    val pamSessions = pamSessionRepository.findAll()
    val releaseRings = releaseRingRepository.findAll()
    val drifts = configDriftRepository.findAll()
    val benchmarks = benchmarkRepository.findAll()
    val franchiseBills = franchiseRepository.findAll()
    return EntPlusSummaryDto(
      activeSharedServices = sharedServices.count { it.status == "ACTIVE" && hospitalId.matchesScope(it.hospitalId) }.toLong(),
      openTransfers =
        transfers
          .count {
            (it.status == "REQUESTED" || it.status == "IN_TRANSIT") &&
              (hospitalId == null || it.fromHospitalId == hospitalId || it.toHospitalId == hospitalId)
          }.toLong(),
      activePricingRules = pricingRules.count { it.status == "ACTIVE" }.toLong(),
      activeSsoConfigs = ssoConfigs.count { it.status == "ACTIVE" && hospitalId.matchesScope(it.hospitalId) }.toLong(),
      successfulScimSyncs = scimSyncs.count { it.status == "SUCCESS" && hospitalId.matchesScope(it.hospitalId) }.toLong(),
      activeMfaPolicies = mfaPolicies.count { it.status == "ACTIVE" && hospitalId.matchesScope(it.hospitalId) }.toLong(),
      activePamSessions = pamSessions.count { it.status == "ACTIVE" && hospitalId.matchesScope(it.hospitalId) }.toLong(),
      openReleaseRings = releaseRings.count { it.status == "PLANNED" || it.status == "IN_PROGRESS" }.toLong(),
      openConfigDrift = drifts.count { it.status == "OPEN" && hospitalId.matchesScope(it.hospitalId) }.toLong(),
      publishedBenchmarks = benchmarks.count { it.status == "PUBLISHED" && hospitalId.matchesScope(it.hospitalId) }.toLong(),
      unpaidFranchiseBills = franchiseBills.count { it.status != "PAID" && hospitalId.matchesScope(it.hospitalId) }.toLong(),
    )
  }
}
