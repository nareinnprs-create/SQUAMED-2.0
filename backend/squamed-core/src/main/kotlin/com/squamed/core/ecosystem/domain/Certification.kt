package com.squamed.core.ecosystem.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

// 08.01/08.03: a certification covers one listing version. A v2 needs its own - inheriting a
// certificate across versions is how a regression ships under an old approval.
@Entity
@Table(name = "certification", schema = "ecosystem")
class Certification(
  @Column(name = "listing_id", nullable = false)
  var listingId: UUID,
  @Column(name = "listing_version", nullable = false, length = 20)
  var listingVersion: String,
  @Column(name = "results", nullable = false, columnDefinition = "TEXT")
  var results: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
  @Column(name = "certified_by")
  var certifiedBy: UUID? = null,
  @Column(name = "certified_at", nullable = false)
  var certifiedAt: Instant = Instant.now(),
) : BaseEntity()
