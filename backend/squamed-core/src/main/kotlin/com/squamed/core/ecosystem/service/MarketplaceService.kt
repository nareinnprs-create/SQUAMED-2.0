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
  val developerId: UUID,
  val description: String?,
  val version: String,
  val status: String,
  val securityGate: String,
  val securityNotes: String?,
  val certifiedAt: Instant?,
  val publishedAt: Instant?,
  val revokedReason: String?,
  val linkedAgentCode: String?,
  val countryCode: String?,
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
  val installedVersion: String?,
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
  private val hospitalRepository: com.squamed.core.hospitalconfig.repository.HospitalRepository,
  private val certificationService: CertificationService,
) {
  companion object {
    private val TYPES = setOf("AI_AGENT", "SPECIALTY_PACK", "DEVICE_CONNECTOR", "PAYMENT_INTEGRATION", "ANALYTICS_PACK", "COUNTRY_MODULE", "IMAGING_AI")
  }

  fun listings(
    status: String?,
    listingType: String?,
    query: String?,
  ): List<ListingView> {
    val all = status?.let { listingRepository.findByStatusOrderByCreatedAtDesc(it.uppercase()) } ?: listingRepository.findAllByOrderByCreatedAtDesc()
    val needle = query?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    return all
      .filter { listingType == null || it.listingType == listingType.uppercase() }
      .filter {
        needle == null ||
          it.name.lowercase().contains(needle) ||
          it.code.lowercase().contains(needle) ||
          (it.description?.lowercase()?.contains(needle) == true)
      }.map(::view)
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
    countryCode: String? = null,
    feeCurrency: String,
    actorId: UUID?,
  ): ListingView {
    val type = listingType.uppercase()
    require(type in TYPES) { "LISTING_TYPE_INVALID" }
    val cleanCode = code.trim()
    val cleanName = name.trim()
    val cleanVersion = version.trim().ifBlank { "1.0.0" }
    require(cleanCode.isNotBlank() && cleanName.isNotBlank()) { "LISTING_DETAILS_INVALID" }
    require(listingFee.signum() >= 0) { "LISTING_FEE_INVALID" }
    val developer = developerRepository.findById(developerId).orElseThrow { IllegalArgumentException("DEVELOPER_NOT_FOUND") }
    require(developer.status == "ACTIVE") { "DEVELOPER_SUSPENDED" }
    require(listingRepository.findByCodeAndListingVersion(cleanCode, cleanVersion) == null) { "LISTING_VERSION_EXISTS" }
    val listing =
      listingRepository.save(
        MarketplaceListing(
          code = cleanCode,
          name = cleanName,
          listingType = type,
          developerId = developerId,
          description = description,
          listingVersion = cleanVersion,
          status = "IN_REVIEW",
          linkedAgentCode = linkedAgentCode,
          listingFee = listingFee,
          countryCode = countryCode?.uppercase(),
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
    // 08.01/08.03: a certificate covers one version; publishing v2 on v1's certificate is how a
    // regression ships under an old approval.
    require(certificationService.isCertified(listing.id!!, listing.listingVersion)) { "LISTING_CERTIFICATION_REQUIRED" }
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
    if (listing.listingType == "COUNTRY_MODULE") {
      val wanted = listing.countryCode ?: throw IllegalStateException("LISTING_COUNTRY_REQUIRED")
      val hospital = hospitalRepository.findById(hospitalId).orElseThrow { IllegalArgumentException("HOSPITAL_NOT_FOUND") }
      require(hospital.country.equals(wanted, ignoreCase = true)) { "LISTING_COUNTRY_MISMATCH: $wanted" }
    }
    val existing = installRepository.findByListingIdAndHospitalId(listingId, hospitalId)
    if (existing != null && existing.status == "ACTIVE") return view(existing)
    val install =
      existing ?: ListingInstall(listingId = listingId, hospitalId = hospitalId).also { it.createdBy = actorId }
    install.status = "ACTIVE"
    install.revokedAt = null
    // Flat fee, charged once per install; 0% revenue share, so there is no commission row.
    install.feeCharged = listing.listingFee
    install.installedVersion = listing.listingVersion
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

  /** Upgrading is deliberate: same code, higher version, published. The old install keeps its row. */
  @Transactional
  fun upgrade(
    installId: UUID,
    listingId: UUID?,
    hospitalId: UUID,
    actorId: UUID?,
  ): InstallView {
    val install = installRepository.findById(installId).orElseThrow { IllegalArgumentException("INSTALL_NOT_FOUND") }
    require(install.hospitalId == hospitalId) { "INSTALL_NOT_FOUND" }
    require(install.status == "ACTIVE") { "INSTALL_NOT_ACTIVE" }
    val current = find(install.listingId)
    val target =
      listingId?.let(::find) ?: (
        listingRepository
          .findAllByOrderByCreatedAtDesc()
          .filter { it.code == current.code && it.status == "PUBLISHED" }
          .maxWithOrNull(Comparator { a, b -> compareVersions(a.listingVersion, b.listingVersion) })
          ?: throw IllegalArgumentException("LISTING_NOT_PUBLISHED")
      )
    require(target.code == current.code) { "INSTALL_UPGRADE_CODE_MISMATCH" }
    require(target.status == "PUBLISHED") { "LISTING_NOT_PUBLISHED" }
    require(compareVersions(target.listingVersion, install.installedVersion ?: current.listingVersion) > 0) { "INSTALL_UPGRADE_NOT_NEWER" }
    install.listingId = target.id!!
    install.installedVersion = target.listingVersion
    install.feeCharged = target.listingFee
    install.feeCurrency = target.feeCurrency
    install.updatedBy = actorId
    return view(installRepository.save(install))
  }

  private fun compareVersions(
    left: String,
    right: String,
  ): Int {
    val a = left.split(".").map { it.toIntOrNull() ?: 0 }
    val b = right.split(".").map { it.toIntOrNull() ?: 0 }
    for (index in 0 until maxOf(a.size, b.size)) {
      val diff = (a.getOrNull(index) ?: 0) - (b.getOrNull(index) ?: 0)
      if (diff != 0) return diff
    }
    return 0
  }

  private fun find(id: UUID): MarketplaceListing = listingRepository.findById(id).orElseThrow { IllegalArgumentException("LISTING_NOT_FOUND") }

  private fun view(listing: MarketplaceListing): ListingView =
    ListingView(
      id = listing.id,
      code = listing.code,
      name = listing.name,
      listingType = listing.listingType,
      developerId = listing.developerId,
      description = listing.description,
      version = listing.listingVersion,
      status = listing.status,
      securityGate = listing.securityGate,
      securityNotes = listing.securityNotes,
      certifiedAt = listing.certifiedAt,
      publishedAt = listing.publishedAt,
      revokedReason = listing.revokedReason,
      linkedAgentCode = listing.linkedAgentCode,
      countryCode = listing.countryCode,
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
      installedVersion = install.installedVersion,
      revokedAt = install.revokedAt,
    )
}
