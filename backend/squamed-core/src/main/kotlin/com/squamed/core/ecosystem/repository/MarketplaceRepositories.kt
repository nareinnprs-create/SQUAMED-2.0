package com.squamed.core.ecosystem.repository

import com.squamed.core.ecosystem.domain.ListingInstall
import com.squamed.core.ecosystem.domain.MarketplaceListing
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface MarketplaceListingRepository : JpaRepository<MarketplaceListing, UUID> {
  fun findByCodeAndListingVersion(
    code: String,
    listingVersion: String,
  ): MarketplaceListing?

  fun findByStatusOrderByCreatedAtDesc(status: String): List<MarketplaceListing>

  fun findAllByOrderByCreatedAtDesc(): List<MarketplaceListing>
}

interface ListingInstallRepository : JpaRepository<ListingInstall, UUID> {
  fun findByListingIdAndHospitalId(
    listingId: UUID,
    hospitalId: UUID,
  ): ListingInstall?

  fun findByListingId(listingId: UUID): List<ListingInstall>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ListingInstall>
}
