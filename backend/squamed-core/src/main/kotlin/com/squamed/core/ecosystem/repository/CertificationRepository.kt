package com.squamed.core.ecosystem.repository

import com.squamed.core.ecosystem.domain.Certification
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface CertificationRepository : JpaRepository<Certification, UUID> {
  fun findByListingIdAndListingVersion(
    listingId: UUID,
    listingVersion: String,
  ): Certification?

  fun findByListingIdOrderByCertifiedAtDesc(listingId: UUID): List<Certification>
}
