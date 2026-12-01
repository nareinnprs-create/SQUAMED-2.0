package com.squamed.core.config.repository

import com.squamed.core.config.domain.CountryProfile
import com.squamed.core.config.domain.GstSlab
import com.squamed.core.config.domain.GstState
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface CountryProfileRepository : JpaRepository<CountryProfile, UUID> {
  fun findByCodeIgnoreCase(code: String): CountryProfile?

  fun findByActiveTrueOrderByCodeAsc(): List<CountryProfile>
}

interface GstSlabRepository : JpaRepository<GstSlab, UUID> {
  fun findByCountryCodeAndSlabCode(
    countryCode: String,
    slabCode: String,
  ): GstSlab?

  fun findByCountryCodeOrderByRatePercentAsc(countryCode: String): List<GstSlab>
}

interface GstStateRepository : JpaRepository<GstState, UUID> {
  fun findByCountryCodeAndCode(
    countryCode: String,
    code: String,
  ): GstState?

  fun findByCountryCodeAndNameIgnoreCase(
    countryCode: String,
    name: String,
  ): GstState?
}
