package com.squamed.core.imaging.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.util.UUID

// 08.07: a route says "for this modality at this hospital, hand the study to this installed
// imaging-AI listing". The destination is the connector's DICOM peer.
@Entity
@Table(name = "ai_route", schema = "imaging")
class ImagingAiRoute(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "listing_id", nullable = false)
  var listingId: UUID,
  @Column(name = "modality", nullable = false, length = 16)
  var modality: String,
  @Column(name = "destination_ae", nullable = false, length = 64)
  var destinationAe: String,
  @Column(name = "destination_host", nullable = false, length = 120)
  var destinationHost: String,
  @Column(name = "destination_port", nullable = false)
  var destinationPort: Int,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "ai_dispatch", schema = "imaging")
class ImagingAiDispatch(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "rad_order_id", nullable = false)
  var radOrderId: UUID,
  @Column(name = "route_id", nullable = false)
  var routeId: UUID,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "detail", length = 400)
  var detail: String? = null,
  @Column(name = "priority", nullable = false, length = 10)
  var priority: String = "routine",
) : BaseEntity()

// 08.07: what the connector reported back. The platform stores it; it does not interpret the image.
@Entity
@Table(name = "ai_finding", schema = "imaging")
class ImagingAiFinding(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "dispatch_id", nullable = false)
  var dispatchId: UUID,
  @Column(name = "rad_order_id", nullable = false)
  var radOrderId: UUID,
  @Column(name = "summary", nullable = false, length = 2000)
  var summary: String,
  @Column(name = "confidence", precision = 5, scale = 4)
  var confidence: java.math.BigDecimal? = null,
  @Column(name = "critical", nullable = false)
  var critical: Boolean = false,
) : BaseEntity()
