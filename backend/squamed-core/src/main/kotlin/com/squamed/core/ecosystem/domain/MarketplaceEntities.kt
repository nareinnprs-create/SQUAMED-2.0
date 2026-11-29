package com.squamed.core.ecosystem.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

// 08.03: a marketplace listing. `versionLock` is the optimistic lock; `version` is the listing's
// semantic version, which is what buyers install.
@Entity
@Table(name = "marketplace_listing", schema = "ecosystem")
class MarketplaceListing(
  @Column(name = "code", nullable = false, length = 80)
  var code: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "listing_type", nullable = false, length = 30)
  var listingType: String,
  @Column(name = "developer_id", nullable = false)
  var developerId: UUID,
  @Column(name = "description", length = 600)
  var description: String? = null,
  @Column(name = "listing_version", nullable = false, length = 20)
  var listingVersion: String = "1.0.0",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "security_gate", nullable = false, length = 20)
  var securityGate: String = "PENDING",
  @Column(name = "security_notes", length = 400)
  var securityNotes: String? = null,
  @Column(name = "certified_at")
  var certifiedAt: Instant? = null,
  @Column(name = "published_at")
  var publishedAt: Instant? = null,
  @Column(name = "revoked_reason", length = 300)
  var revokedReason: String? = null,
  @Column(name = "linked_agent_code", length = 80)
  var linkedAgentCode: String? = null,
  @Column(name = "country_code", length = 10)
  var countryCode: String? = null,
  @Column(name = "listing_fee", nullable = false, precision = 10, scale = 2)
  var listingFee: BigDecimal = BigDecimal.ZERO,
  @Column(name = "fee_currency", nullable = false, length = 10)
  var feeCurrency: String = "USD",
) : BaseEntity()

@Entity
@Table(name = "listing_install", schema = "ecosystem")
class ListingInstall(
  @Column(name = "listing_id", nullable = false)
  var listingId: UUID,
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "fee_charged", nullable = false, precision = 10, scale = 2)
  var feeCharged: BigDecimal = BigDecimal.ZERO,
  @Column(name = "fee_currency", nullable = false, length = 10)
  var feeCurrency: String = "USD",
  @Column(name = "installed_version", length = 20)
  var installedVersion: String? = null,
  @Column(name = "revoked_at")
  var revokedAt: Instant? = null,
) : BaseEntity()
