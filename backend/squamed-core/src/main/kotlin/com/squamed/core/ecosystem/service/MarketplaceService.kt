package com.squamed.core.ecosystem.service

import com.squamed.core.ai.repository.EvalRunRepository
import com.squamed.core.ecosystem.domain.ListingInstall
import com.squamed.core.ecosystem.domain.MarketplaceListing
import com.squamed.core.ecosystem.repository.AppRegistrationRepository
import com.squamed.core.ecosystem.repository.DeveloperAccountRepository
import com.squamed.core.ecosystem.repository.ListingInstallRepository
import com.squamed.core.ecosystem.repository.MarketplaceListingRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class ListingView(
  val id: UUID?,
  val code: String,
  val name: String,
  val listingType: String,
  val version: String,
  val status: String,
  val securityGate: String,
  val securityNotes: String?,
  val certifiedAt: Instant?,
  val publishedAt: Instant?,
  val revokedReason: String?,
  val linkedAgentCode: String?,
  val listingFee: BigDecimal,
  val feeCurrency: String,
)

data class InstallView(
  val id: UUID?,
  val listingId: UUID,
  val hospitalId: UUID,
  val status: String,
  val feeCharged: BigDecimal,
  val feeCurrency: String,
  val revokedAt: Instant?,
)

/**
 * 08.03: the marketplace. The commercial model is the owner's decision of 2026-11-29: a flat
 * listing fee and **0% revenue share**, so nothing here computes a commission.
 *
 * Certification is a real gate: a security result must be recorded, and an AI-agent listing must
 * also have a passing eval run. Revocation is immediate and cascades to every install and to the
 * linked agent's kill switch, which is how the section's "<1 h platform-wide revocation" is met.
 */
@Service
class MarketplaceService(
  private val listingRepository: MarketplaceListingRepository,
  private val installRepository: ListingInstallRepository,
  private val developerRepository: DeveloperAccountRepository,
  private val appRepository: AppRegistrationRepository,
  private val evalRunRepository: EvalRunRepository,
  private val agentSdkService: AgentSdkService,
) {
  companion object {
    private val TYPES = setOf("AI_AGENT", "SPECIALTY_PACK", "DEVICE_CONNECTOR", "PAYMENT_INTEGRATION", "ANALYTICS_PACK", "COUNTRY_MODULE", "IMAGING_AI")
  }

  fun listings(
    status: String?,
    listingType: String?,
  ): List<ListingView> {
    val all = status?.let { listingRepository.findByStatusOrderByCreatedAtDesc(it.uppercase()) } ?: listingRepository.findAllByOrderByCreatedAtDesc()
    return all.filter { listingType == null || it.listingType == listingType.uppercase() }.map(::view)
  }

  fun listing(id: UUID): ListingView = view(find(id))

  @Transactional
  fun submit(
    code: String,
    name: String,
    listingType: String,
    developerId: UUID,
    description: String?,
    version: String,
    linkedAgentCode: String?,
    listingFee: BigDecimal,
    feeCurrency: String,
    actorId: UUID?,
  ): ListingView {
    val type = listingType.uppercase()
    require(type in TYPES) { "LISTING_TYPE_INVALID" }
    require(code.isNotBlank() && name.isNotBlank()) { "LISTING_DETAILS_INVALID" }
    require(listingFee.signum() >= 0) { "LISTING_FEE_INVALID" }
    val developer = developerRepository.findById(developerId).orElseThrow { IllegalArgumentException("DEVELOPER_NOT_FOUND") }
    require(developer.status == "ACTIVE") { "DEVELOPER_SUSPENDED" }
    require(listingRepository.findByCodeAndListingVersion(code, version) == null) { "LISTING_VERSION_EXISTS" }
    val listing =
      listingRepository.save(
        MarketplaceListing(
          code = code,
          name = name,
          listingType = type,
          developerId = developerId,
          description = description,
          listingVersion = version,
          status = "IN_REVIEW",
          linkedAgentCode = linkedAgentCode,
          listingFee = listingFee,
          feeCurrency = feeCurrency.uppercase(),
        ).also { it.createdBy = actorId },
      )
    return view(listing)
  }

  @Transactional
  fun recordSecurityGate(
    listingId: UUID,
    passed: Boolean,
    notes: String?,
    actorId: UUID?,
  ): ListingView {
    val listing = find(listingId)
    require(listing.status == "IN_REVIEW") { "LISTING_NOT_IN_REVIEW" }
    listing.securityGate = if (passed) "PASSED" else "FAILED"
    listing.securityNotes = notes?.take(400)
    listing.updatedBy = actorId
    return view(listingRepository.save(listing))
  }

  @Transactional
  fun certify(
    listingId: UUID,
    actorId: UUID?,
  ): ListingView {
    val listing = find(listingId)
    require(listing.status == "IN_REVIEW") { "LISTING_NOT_IN_REVIEW" }
    require(listing.securityGate == "PASSED") { "LISTING_SECURITY_GATE_REQUIRED" }
    if (listing.listingType == "AI_AGENT") {
      val code = listing.linkedAgentCode ?: throw IllegalArgumentException("LISTING_AGENT_CODE_REQUIRED")
      val agent = agentSdkService.agentByCode(code) ?: throw IllegalArgumentException("LISTING_AGENT_NOT_FOUND")
      val app = appRepository.findById(agent.appId).orElseThrow { IllegalArgumentException("DEVELOPER_APP_NOT_FOUND") }
      val hospitalId = app.hospitalId ?: throw IllegalStateException("LISTING_AGENT_NOT_TENANT_BOUND")
      val runs = evalRunRepository.findByHospitalIdAndSubjectOrderByRecordedAtDesc(hospitalId, "agent:$code")
      require(runs.any { it.verdict == "PASS" }) { "LISTING_EVAL_REQUIRED" }
    }
    listing.status = "CERTIFIED"
    listing.certifiedAt = Instant.now()
    listing.updatedBy = actorId
    return view(listingRepository.save(listing))
  }

  @Transactional
  fun publish(
    listingId: UUID,
    actorId: UUID?,
  ): ListingView {
    val listing = find(listingId)
    require(listing.status == "CERTIFIED") { "LISTING_NOT_CERTIFIED" }
    listing.status = "PUBLISHED"
    listing.publishedAt = Instant.now()
    listing.updatedBy = actorId
    return view(listingRepository.save(listing))
  }

  @Transactional
  fun install(
    listingId: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): InstallView {
    val listing = find(listingId)
    require(listing.status == "PUBLISHED") { "LISTING_NOT_PUBLISHED" }
    val existing = installRepository.findByListingIdAndHospitalId(listingId, hospitalId)
    if (existing != null && existing.status == "ACTIVE") return view(existing)
    val install =
      existing ?: ListingInstall(listingId = listingId, hospitalId = hospitalId).also { it.createdBy = actorId }
    install.status = "ACTIVE"
    install.revokedAt = null
    // Flat fee, charged once per install; 0% revenue share, so there is no commission row.
    install.feeCharged = listing.listingFee
    install.feeCurrency = listing.feeCurrency
    install.updatedBy = actorId
    return view(installRepository.save(install))
  }

  fun installs(
    listingId: UUID?,
    hospitalId: UUID?,
  ): List<InstallView> =
    when {
      listingId != null -> installRepository.findByListingId(listingId)
      hospitalId != null -> installRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      else -> emptyList()
    }.map(::view)

  /** Revocation is one transaction: the listing, every install, and the linked agent's kill switch. */
  @Transactional
  fun revoke(
    listingId: UUID,
    reason: String,
    actorId: UUID?,
  ): ListingView {
    require(reason.isNotBlank()) { "LISTING_REVOKE_REASON_REQUIRED" }
    val listing = find(listingId)
    listing.status = "REVOKED"
    listing.revokedReason = reason.take(300)
    listing.updatedBy = actorId
    installRepository.findByListingId(listingId).forEach { install ->
      install.status = "REVOKED"
      install.revokedAt = Instant.now()
      install.updatedBy = actorId
      installRepository.save(install)
    }
    listing.linkedAgentCode?.let { code ->
      agentSdkService.agentByCode(code)?.let { agent ->
        agentSdkService.suspend(agent.id!!, "listing revoked: ${reason.take(200)}", actorId)
      }
    }
    return view(listingRepository.save(listing))
  }

  private fun find(id: UUID): MarketplaceListing = listingRepository.findById(id).orElseThrow { IllegalArgumentException("LISTING_NOT_FOUND") }

  private fun view(listing: MarketplaceListing): ListingView =
    ListingView(
      id = listing.id,
      code = listing.code,
      name = listing.name,
      listingType = listing.listingType,
      version = listing.listingVersion,
      status = listing.status,
      securityGate = listing.securityGate,
      securityNotes = listing.securityNotes,
      certifiedAt = listing.certifiedAt,
      publishedAt = listing.publishedAt,
      revokedReason = listing.revokedReason,
      linkedAgentCode = listing.linkedAgentCode,
      listingFee = listing.listingFee,
      feeCurrency = listing.feeCurrency,
    )

  private fun view(install: ListingInstall): InstallView =
    InstallView(
      id = install.id,
      listingId = install.listingId,
      hospitalId = install.hospitalId,
      status = install.status,
      feeCharged = install.feeCharged,
      feeCurrency = install.feeCurrency,
      revokedAt = install.revokedAt,
    )
}
