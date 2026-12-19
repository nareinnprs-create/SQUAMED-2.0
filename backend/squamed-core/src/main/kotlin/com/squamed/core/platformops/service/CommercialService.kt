package com.squamed.core.platformops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.platformops.api.BillingStatusRequest
import com.squamed.core.platformops.api.ChecklistCreateRequest
import com.squamed.core.platformops.api.ChecklistUpdateRequest
import com.squamed.core.platformops.api.ChecklistView
import com.squamed.core.platformops.api.MarketplaceBillingRequest
import com.squamed.core.platformops.api.MarketplaceBillingView
import com.squamed.core.platformops.api.PartnerOnboardingRequest
import com.squamed.core.platformops.api.PartnerRequest
import com.squamed.core.platformops.api.PartnerView
import com.squamed.core.platformops.api.SandboxConfigRequest
import com.squamed.core.platformops.api.SandboxConfigView
import com.squamed.core.platformops.api.SupportTicketRequest
import com.squamed.core.platformops.api.SupportTicketUpdateRequest
import com.squamed.core.platformops.api.SupportTicketView
import com.squamed.core.platformops.domain.OpsMarketplaceBilling
import com.squamed.core.platformops.domain.OpsPartner
import com.squamed.core.platformops.domain.OpsSandboxConfig
import com.squamed.core.platformops.domain.OpsSupportTicket
import com.squamed.core.platformops.repository.OpsMarketplaceBillingRepository
import com.squamed.core.platformops.repository.OpsPartnerRepository
import com.squamed.core.platformops.repository.OpsSandboxConfigRepository
import com.squamed.core.platformops.repository.OpsSupportTicketRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Service
class CommercialService(
  private val supportTicketRepository: OpsSupportTicketRepository,
  private val sandboxConfigRepository: OpsSandboxConfigRepository,
  private val partnerRepository: OpsPartnerRepository,
  private val marketplaceBillingRepository: OpsMarketplaceBillingRepository,
  private val reliabilityService: ReliabilityService,
) {
  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  @Transactional(readOnly = true)
  fun tickets(hospitalId: UUID?): List<SupportTicketView> =
    supportTicketRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::ticketView)

  @Transactional
  fun createTicket(
    req: SupportTicketRequest,
    hospitalId: UUID,
    requesterId: UUID,
  ): SupportTicketView {
    require(req.subject.isNotBlank()) { "TICKET_SUBJECT_REQUIRED" }
    val priority = req.priority.uppercase()
    val (responseMinutes, resolveMinutes) =
      when (priority) {
        "P1" -> 15L to 240L
        "P2" -> 60L to 480L
        "P3" -> 240L to 1440L
        "P4" -> 1440L to 4320L
        else -> throw IllegalArgumentException("TICKET_PRIORITY_INVALID")
      }
    val now = Instant.now()
    val saved =
      supportTicketRepository.save(
        OpsSupportTicket(
          hospitalId = hospitalId,
          ticketRef =
            "SUP-" +
              UUID
                .randomUUID()
                .toString()
                .take(8)
                .uppercase(),
          subject = req.subject.trim(),
          description = req.description,
          priority = priority,
          category = req.category,
          requesterId = requesterId,
          slaResponseDueAt = now.plus(Duration.ofMinutes(responseMinutes)),
          slaResolveDueAt = now.plus(Duration.ofMinutes(resolveMinutes)),
        ).also { it.createdBy = requesterId },
      )
    return ticketView(saved)
  }

  @Transactional
  fun updateTicket(
    id: UUID,
    req: SupportTicketUpdateRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): SupportTicketView {
    val row = supportTicketRepository.findById(id).orElseThrow { IllegalArgumentException("SUPPORT_TICKET_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    req.status?.let {
      val next = it.uppercase()
      require(next in setOf("OPEN", "IN_PROGRESS", "WAITING", "RESOLVED", "CLOSED")) { "TICKET_STATUS_INVALID" }
      row.status = next
      if (next == "IN_PROGRESS" && row.firstResponseAt == null) row.firstResponseAt = Instant.now()
      if ((next == "RESOLVED" || next == "CLOSED") && row.resolvedAt == null) row.resolvedAt = Instant.now()
    }
    if (req.assignedTo != null) row.assignedTo = req.assignedTo
    if (req.resolution != null) row.resolution = req.resolution
    row.updatedBy = actorId
    return ticketView(supportTicketRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun sandboxConfigs(hospitalId: UUID?): List<SandboxConfigView> =
    sandboxConfigRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::sandboxView)

  @Transactional
  fun upsertSandboxConfig(
    req: SandboxConfigRequest,
    hospitalId: UUID,
    actorId: UUID?,
  ): SandboxConfigView {
    require(req.name.isNotBlank()) { "SANDBOX_NAME_REQUIRED" }
    val existing = sandboxConfigRepository.findAllByOrderByCreatedAtDesc().firstOrNull { it.hospitalId == hospitalId }
    val row = existing ?: OpsSandboxConfig(hospitalId = hospitalId, name = req.name.trim()).also { it.createdBy = actorId }
    row.name = req.name.trim()
    row.baseUrl = req.baseUrl
    row.apiKeyPrefix = req.apiKeyPrefix
    row.dataResetCron = req.dataResetCron
    row.enabled = req.enabled
    row.notes = req.notes
    row.updatedBy = actorId
    return sandboxView(sandboxConfigRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun partners(hospitalId: UUID?): List<PartnerView> =
    partnerRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::partnerView)

  @Transactional
  fun createPartner(
    req: PartnerRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): PartnerView {
    require(req.name.isNotBlank()) { "PARTNER_NAME_REQUIRED" }
    val status = req.status.uppercase()
    require(status in setOf("ACTIVE", "SUSPENDED", "PROSPECT")) { "PARTNER_STATUS_INVALID" }
    val onboarding = req.onboardingStatus.uppercase()
    require(onboarding in setOf("STARTED", "IN_REVIEW", "ONBOARDED", "BLOCKED")) { "PARTNER_ONBOARDING_STATUS_INVALID" }
    val saved =
      partnerRepository.save(
        OpsPartner(
          hospitalId = hospitalId,
          name = req.name.trim(),
          contactEmail = req.contactEmail,
          status = status,
          tier = req.tier,
          onboardingStatus = onboarding,
          region = req.region,
          portalUrl = req.portalUrl,
          notes = req.notes,
          onboardedAt = if (onboarding == "ONBOARDED") Instant.now() else null,
        ).also { it.createdBy = actorId },
      )
    return partnerView(saved)
  }

  @Transactional
  fun updatePartnerOnboarding(
    id: UUID,
    req: PartnerOnboardingRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): PartnerView {
    val row = partnerRepository.findById(id).orElseThrow { IllegalArgumentException("PARTNER_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    val onboarding = req.onboardingStatus.uppercase()
    require(onboarding in setOf("STARTED", "IN_REVIEW", "ONBOARDED", "BLOCKED")) { "PARTNER_ONBOARDING_STATUS_INVALID" }
    row.onboardingStatus = onboarding
    if (onboarding == "ONBOARDED" && row.onboardedAt == null) row.onboardedAt = Instant.now()
    if (req.portalUrl != null) row.portalUrl = req.portalUrl
    if (req.notes != null) row.notes = req.notes
    row.updatedBy = actorId
    return partnerView(partnerRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun marketplaceBilling(hospitalId: UUID?): List<MarketplaceBillingView> =
    marketplaceBillingRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::billingView)

  @Transactional
  fun createMarketplaceBilling(
    req: MarketplaceBillingRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): MarketplaceBillingView {
    require(req.listingCode.isNotBlank()) { "BILLING_LISTING_REQUIRED" }
    require(req.grossAmount >= BigDecimal.ZERO) { "BILLING_AMOUNT_INVALID" }
    require(req.revSharePercent >= BigDecimal.ZERO && req.revSharePercent <= BigDecimal("100")) { "BILLING_REV_SHARE_INVALID" }
    require(!req.periodEnd.isBefore(req.periodStart)) { "BILLING_PERIOD_INVALID" }
    val status = req.status.uppercase()
    require(status in setOf("PENDING", "INVOICED", "PAID", "FAILED")) { "BILLING_STATUS_INVALID" }
    val platformFee = req.grossAmount.multiply(req.revSharePercent).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
    val netPayout = req.grossAmount.subtract(platformFee)
    val saved =
      marketplaceBillingRepository.save(
        OpsMarketplaceBilling(
          hospitalId = hospitalId,
          partnerId = req.partnerId,
          listingCode = req.listingCode.trim(),
          periodStart = req.periodStart,
          periodEnd = req.periodEnd,
          grossAmount = req.grossAmount,
          revSharePercent = req.revSharePercent,
          platformFee = platformFee,
          netPayout = netPayout,
          currency = req.currency.uppercase(),
          status = status,
          invoiceRef = req.invoiceRef,
        ).also { it.createdBy = actorId },
      )
    return billingView(saved)
  }

  @Transactional
  fun updateBillingStatus(
    id: UUID,
    req: BillingStatusRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): MarketplaceBillingView {
    val row = marketplaceBillingRepository.findById(id).orElseThrow { IllegalArgumentException("BILLING_RECORD_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    val status = req.status.uppercase()
    require(status in setOf("PENDING", "INVOICED", "PAID", "FAILED")) { "BILLING_STATUS_INVALID" }
    row.status = status
    if (req.invoiceRef != null) row.invoiceRef = req.invoiceRef
    row.updatedBy = actorId
    return billingView(marketplaceBillingRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun trainingChecklist(hospitalId: UUID?): List<ChecklistView> = reliabilityService.checklist("TRAINING", hospitalId)

  @Transactional
  fun createTrainingItem(
    req: ChecklistCreateRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): ChecklistView = reliabilityService.createChecklistItem(req.copy(checklistType = "TRAINING"), hospitalId, actorId)

  @Transactional
  fun updateTrainingItem(
    id: UUID,
    req: ChecklistUpdateRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): ChecklistView = reliabilityService.updateChecklistItem(id, req, boundHospitalId, actorId)

  private fun ticketView(entity: OpsSupportTicket): SupportTicketView {
    val now = Instant.now()
    val responseDue = entity.slaResponseDueAt
    val resolveDue = entity.slaResolveDueAt
    val responseBreached =
      responseDue != null &&
        (entity.firstResponseAt?.isAfter(responseDue) == true || (entity.firstResponseAt == null && now.isAfter(responseDue)))
    val resolveBreached =
      resolveDue != null &&
        (entity.resolvedAt?.isAfter(resolveDue) == true || (entity.resolvedAt == null && now.isAfter(resolveDue)))
    return SupportTicketView(
      entity.id,
      entity.hospitalId,
      entity.ticketRef,
      entity.subject,
      entity.description,
      entity.priority,
      entity.status,
      entity.category,
      entity.requesterId,
      entity.assignedTo,
      entity.slaResponseDueAt,
      entity.slaResolveDueAt,
      entity.firstResponseAt,
      entity.resolvedAt,
      entity.resolution,
      responseBreached,
      resolveBreached,
    )
  }

  private fun sandboxView(entity: OpsSandboxConfig) =
    SandboxConfigView(
      entity.id,
      entity.hospitalId,
      entity.name,
      entity.baseUrl,
      entity.apiKeyPrefix,
      entity.dataResetCron,
      entity.enabled,
      entity.notes,
    )

  private fun partnerView(entity: OpsPartner) =
    PartnerView(
      entity.id,
      entity.hospitalId,
      entity.name,
      entity.contactEmail,
      entity.status,
      entity.tier,
      entity.onboardingStatus,
      entity.region,
      entity.portalUrl,
      entity.notes,
      entity.onboardedAt,
    )

  private fun billingView(entity: OpsMarketplaceBilling) =
    MarketplaceBillingView(
      entity.id,
      entity.hospitalId,
      entity.partnerId,
      entity.listingCode,
      entity.periodStart,
      entity.periodEnd,
      entity.grossAmount,
      entity.revSharePercent,
      entity.platformFee,
      entity.netPayout,
      entity.currency,
      entity.status,
      entity.invoiceRef,
    )
}
