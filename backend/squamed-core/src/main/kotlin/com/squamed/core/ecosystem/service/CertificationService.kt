package com.squamed.core.ecosystem.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.ecosystem.domain.Certification
import com.squamed.core.ecosystem.repository.CertificationRepository
import com.squamed.core.ecosystem.repository.MarketplaceListingRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

data class CertificationView(
  val listingId: UUID,
  val listingVersion: String,
  val results: Map<String, Boolean>,
  val status: String,
  val notes: String?,
  val certifiedAt: Instant?,
)

/**
 * 08.01/08.03: the certification pipeline. The marketplace's promise is a checklist, so the
 * checklist is what gets recorded - one row per listing version, PASSED only when every criterion is
 * true. `publish` refuses a listing without a PASSED certificate for the version being published.
 */
@Service
class CertificationService(
  private val repository: CertificationRepository,
  private val listingRepository: MarketplaceListingRepository,
  private val objectMapper: ObjectMapper,
) {
  companion object {
    /** The checklist a listing is certified against. Adding a criterion is a deliberate act. */
    val CRITERIA: List<String> =
      listOf(
        "security_review",
        "eval_passed",
        "docs_complete",
        "support_contact",
      )
  }

  fun certification(
    listingId: UUID,
    version: String?,
  ): CertificationView? {
    val target =
      if (version != null) {
        repository.findByListingIdAndListingVersion(listingId, version)
      } else {
        repository.findByListingIdOrderByCertifiedAtDesc(listingId).firstOrNull()
      }
    return target?.let(::view)
  }

  @Transactional
  fun certify(
    listingId: UUID,
    results: Map<String, Boolean>,
    notes: String?,
    actorId: UUID?,
  ): CertificationView {
    val listing = listingRepository.findById(listingId).orElseThrow { IllegalArgumentException("LISTING_NOT_FOUND") }
    val unknown = results.keys.filterNot { it in CRITERIA }
    require(unknown.isEmpty()) { "CERTIFICATION_CRITERION_UNKNOWN: ${unknown.joinToString(",")}" }
    val missing = CRITERIA.filterNot { results[it] == true }
    val status = if (missing.isEmpty()) "PASSED" else "FAILED"
    val existing = repository.findByListingIdAndListingVersion(listingId, listing.listingVersion)
    val record =
      existing ?: Certification(
        listingId = listingId,
        listingVersion = listing.listingVersion,
        results = "{}",
        status = status,
      ).also { it.createdBy = actorId }
    record.results = objectMapper.writeValueAsString(results)
    record.status = status
    record.notes = notes?.take(600)
    record.certifiedBy = actorId
    record.certifiedAt = Instant.now()
    record.updatedBy = actorId
    repository.save(record)
    return view(record)
  }

  fun isCertified(
    listingId: UUID,
    version: String,
  ): Boolean = repository.findByListingIdAndListingVersion(listingId, version)?.status == "PASSED"

  private fun view(record: Certification): CertificationView {
    val parsed =
      runCatching {
        @Suppress("UNCHECKED_CAST")
        objectMapper.readValue(record.results, Map::class.java) as Map<String, Boolean>
      }.getOrDefault(emptyMap())
    return CertificationView(
      listingId = record.listingId,
      listingVersion = record.listingVersion,
      results = parsed,
      status = record.status,
      notes = record.notes,
      certifiedAt = record.certifiedAt,
    )
  }
}
