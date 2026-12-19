package com.squamed.core.imaging.service

import com.squamed.core.ecosystem.repository.ListingInstallRepository
import com.squamed.core.ecosystem.repository.MarketplaceListingRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.imaging.domain.ImagingAiDispatch
import com.squamed.core.imaging.domain.ImagingAiRoute
import com.squamed.core.imaging.repository.ImagingAiDispatchRepository
import com.squamed.core.imaging.repository.ImagingAiRouteRepository
import com.squamed.core.radiology.repository.RadOrderRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

data class FindingView(
  val id: UUID?,
  val dispatchId: UUID,
  val radOrderId: UUID,
  val summary: String,
  val confidence: java.math.BigDecimal?,
  val critical: Boolean,
  val recordedAt: Instant?,
)

data class RouteView(
  val id: UUID?,
  val hospitalId: UUID,
  val listingId: UUID,
  val modality: String,
  val destinationAe: String,
  val destinationHost: String,
  val destinationPort: Int,
  val active: Boolean,
)

data class DispatchView(
  val id: UUID?,
  val hospitalId: UUID,
  val radOrderId: UUID,
  val routeId: UUID,
  val status: String,
  val priority: String?,
  val detail: String?,
  val destinationAe: String?,
)

data class ConnectorStatusView(
  val routeId: UUID?,
  val listingId: UUID,
  val listingName: String?,
  val listingVersion: String?,
  val listingStatus: String?,
  val installStatus: String?,
  val modality: String,
  val destinationAe: String,
  val destinationHost: String,
  val destinationPort: Int,
  val active: Boolean,
  val status: String,
  val issues: List<String>,
  val queued: Long,
  val sent: Long,
  val failed: Long,
  val lastDispatchAt: Instant?,
  val lastFindingAt: Instant?,
)

/**
 * 08.07: the platform decides *which* installed imaging-AI connector gets *which* study, and hands
 * it over. Squamed builds no imaging models and moves no pixels: the connector performs the DICOM
 * transfer and reports back, which is why a dispatch is a queued work item rather than an inline call.
 */
@Service
class ImagingAiService(
  private val routeRepository: ImagingAiRouteRepository,
  private val dispatchRepository: ImagingAiDispatchRepository,
  private val findingRepository: com.squamed.core.imaging.repository.ImagingAiFindingRepository,
  private val radOrderRepository: RadOrderRepository,
  private val listingRepository: MarketplaceListingRepository,
  private val installRepository: ListingInstallRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  companion object {
    private const val LISTING_TYPE = "IMAGING_AI"
    private val DISPATCH_STATUSES = setOf("SENT", "FAILED")
  }

  fun routes(hospitalId: UUID): List<RouteView> = routeRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map(::view)

  /** Validation + live queue status for each configured connector route (no network probe). */
  @Transactional(readOnly = true)
  fun connectorStatuses(hospitalId: UUID): List<ConnectorStatusView> {
    val routes = routeRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val dispatches = dispatchRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val findings = findingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return routes.map { route ->
      val listing = listingRepository.findById(route.listingId).orElse(null)
      val install = installRepository.findByListingIdAndHospitalId(route.listingId, hospitalId)
      val issues = mutableListOf<String>()
      if (listing == null) {
        issues += "LISTING_NOT_FOUND"
      } else {
        if (listing.listingType != LISTING_TYPE) issues += "LISTING_NOT_IMAGING_AI"
        if (listing.status != "PUBLISHED") issues += "LISTING_NOT_PUBLISHED"
      }
      if (install == null) {
        issues += "LISTING_NOT_INSTALLED"
      } else if (install.status != "ACTIVE") {
        issues += "INSTALL_NOT_ACTIVE"
      }
      if (route.destinationAe.isBlank() || route.destinationAe.length > 16) issues += "AE_TITLE_INVALID"
      if (route.destinationHost.isBlank() || route.destinationHost.any { it.isWhitespace() }) issues += "HOST_INVALID"
      if (route.destinationPort !in 1..65535) issues += "PORT_INVALID"
      if (!route.active) issues += "ROUTE_INACTIVE"
      val routeDispatches = dispatches.filter { it.routeId == route.id }
      val orderIds = routeDispatches.map { it.radOrderId }.toSet()
      val failed = routeDispatches.count { it.status == "FAILED" }.toLong()
      val status =
        when {
          !route.active -> "INACTIVE"
          issues.isNotEmpty() -> "ERROR"
          failed > 0 -> "WARNING"
          else -> "READY"
        }
      ConnectorStatusView(
        routeId = route.id,
        listingId = route.listingId,
        listingName = listing?.name,
        listingVersion = listing?.listingVersion,
        listingStatus = listing?.status,
        installStatus = install?.status,
        modality = route.modality,
        destinationAe = route.destinationAe,
        destinationHost = route.destinationHost,
        destinationPort = route.destinationPort,
        active = route.active,
        status = status,
        issues = issues,
        queued = routeDispatches.count { it.status == "QUEUED" }.toLong(),
        sent = routeDispatches.count { it.status == "SENT" }.toLong(),
        failed = failed,
        lastDispatchAt = routeDispatches.mapNotNull { it.createdAt }.maxOrNull(),
        lastFindingAt = findings.firstOrNull { it.radOrderId in orderIds }?.createdAt,
      )
    }
  }

  @Transactional
  fun configureRoute(
    hospitalId: UUID,
    listingId: UUID,
    modality: String,
    destinationAe: String,
    destinationHost: String,
    destinationPort: Int,
    actorId: UUID?,
  ): RouteView {
    val normalizedModality = modality.trim().uppercase()
    val ae = destinationAe.trim().uppercase()
    val host = destinationHost.trim()
    require(normalizedModality.isNotBlank() && ae.isNotBlank() && host.isNotBlank()) { "IMAGING_AI_ROUTE_INCOMPLETE" }
    require(normalizedModality.length <= 16) { "IMAGING_AI_ROUTE_MODALITY_INVALID" }
    // DICOM AE titles are at most 16 characters; a longer value would be rejected by the peer.
    require(ae.length <= 16) { "IMAGING_AI_ROUTE_AE_INVALID" }
    require(host.none { it.isWhitespace() }) { "IMAGING_AI_ROUTE_HOST_INVALID" }
    require(destinationPort in 1..65535) { "IMAGING_AI_ROUTE_PORT_INVALID" }
    val listing = listingRepository.findById(listingId).orElseThrow { IllegalArgumentException("LISTING_NOT_FOUND") }
    require(listing.listingType == LISTING_TYPE) { "LISTING_NOT_IMAGING_AI" }
    require(listing.status == "PUBLISHED") { "LISTING_NOT_PUBLISHED" }
    // A route to a listing the hospital has not installed would send studies to a vendor with no
    // contract; the install is the proof of entitlement.
    val install = installRepository.findByListingIdAndHospitalId(listingId, hospitalId)
    require(install != null && install.status == "ACTIVE") { "LISTING_NOT_INSTALLED" }
    // One active route per (hospital, modality, listing); a duplicate is a 409, not a constraint 500.
    if (routeRepository.findByHospitalIdAndModalityAndListingId(hospitalId, normalizedModality, listingId) != null) {
      throw IllegalStateException("IMAGING_AI_ROUTE_EXISTS")
    }
    val route =
      routeRepository.save(
        ImagingAiRoute(
          hospitalId = hospitalId,
          listingId = listingId,
          modality = normalizedModality,
          destinationAe = ae,
          destinationHost = host,
          destinationPort = destinationPort,
        ).also { it.createdBy = actorId },
      )
    return view(route)
  }

  fun dispatches(
    hospitalId: UUID,
    status: String?,
  ): List<DispatchView> =
    (
      status?.let { dispatchRepository.findByHospitalIdAndStatusOrderByCreatedAtAsc(hospitalId, it.uppercase()) }
        ?: dispatchRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    ).sortedWith(compareBy({ if (it.priority == "stat") 0 else 1 }, { it.createdAt })).map(::view)

  /** Called when a study completes: queue the hand-off, once per order. */
  @Transactional
  fun dispatch(
    hospitalId: UUID,
    radOrderId: UUID,
    actorId: UUID?,
  ): DispatchView {
    val order = radOrderRepository.findById(radOrderId).orElseThrow { IllegalArgumentException("RAD_ORDER_NOT_FOUND") }
    require(order.hospitalId == hospitalId) { "RAD_ORDER_NOT_FOUND" }
    dispatchRepository.findByRadOrderId(radOrderId)?.let { return view(it) }
    val route =
      routeRepository.findByHospitalIdAndModalityAndActiveTrue(hospitalId, order.modality.uppercase()).firstOrNull()
        ?: throw IllegalArgumentException("IMAGING_AI_NO_ROUTE: ${order.modality}")
    val dispatch =
      dispatchRepository.save(
        ImagingAiDispatch(
          hospitalId = hospitalId,
          radOrderId = radOrderId,
          routeId = route.id!!,
          priority = order.priority,
        ).also {
          it.createdBy = actorId
        },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "imaging.ai_dispatch_queued",
        occurredAt = Instant.now(),
        source = "imaging-ai",
        entityType = "ImagingAiDispatch",
        entityId = dispatch.id,
        hospitalId = hospitalId,
        payload = mapOf("radOrderId" to radOrderId, "modality" to order.modality, "accession" to order.accession),
        actorId = actorId,
      ),
    )
    return view(dispatch)
  }

  /** The connector reports what happened; the platform does not assume delivery. */
  @Transactional
  fun recordResult(
    dispatchId: UUID,
    hospitalId: UUID,
    status: String,
    detail: String?,
    actorId: UUID?,
  ): DispatchView {
    val next = status.uppercase()
    require(next in DISPATCH_STATUSES) { "IMAGING_AI_DISPATCH_STATUS_INVALID" }
    val dispatch =
      dispatchRepository.findById(dispatchId).orElseThrow { IllegalArgumentException("IMAGING_AI_DISPATCH_NOT_FOUND") }
    require(dispatch.hospitalId == hospitalId) { "IMAGING_AI_DISPATCH_NOT_FOUND" }
    require(dispatch.status == "QUEUED") { "IMAGING_AI_DISPATCH_CLOSED" }
    dispatch.status = next
    dispatch.detail = detail?.take(400)
    dispatch.updatedBy = actorId
    return view(dispatchRepository.save(dispatch))
  }

  /** The connector reports what its model found; the platform stores it, unaltered. */
  @Transactional
  fun recordFinding(
    dispatchId: UUID,
    hospitalId: UUID,
    summary: String,
    confidence: java.math.BigDecimal?,
    critical: Boolean,
    actorId: UUID?,
  ): FindingView {
    require(summary.isNotBlank()) { "IMAGING_AI_FINDING_SUMMARY_REQUIRED" }
    require(confidence == null || (confidence >= java.math.BigDecimal.ZERO && confidence <= java.math.BigDecimal.ONE)) {
      "IMAGING_AI_FINDING_CONFIDENCE_INVALID"
    }
    val dispatch =
      dispatchRepository.findById(dispatchId).orElseThrow { IllegalArgumentException("IMAGING_AI_DISPATCH_NOT_FOUND") }
    require(dispatch.hospitalId == hospitalId) { "IMAGING_AI_DISPATCH_NOT_FOUND" }
    require(dispatch.status == "SENT") { "IMAGING_AI_FINDING_BEFORE_DELIVERY" }
    val finding =
      findingRepository.save(
        com.squamed.core.imaging.domain
          .ImagingAiFinding(
            hospitalId = hospitalId,
            dispatchId = dispatchId,
            radOrderId = dispatch.radOrderId,
            summary = summary.take(2000),
            confidence = confidence,
            critical = critical,
          ).also { it.createdBy = actorId },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "imaging.ai_finding_recorded",
        occurredAt = Instant.now(),
        source = "imaging-ai",
        entityType = "ImagingAiFinding",
        entityId = finding.id,
        hospitalId = hospitalId,
        payload = mapOf("radOrderId" to dispatch.radOrderId, "critical" to critical),
        actorId = actorId,
      ),
    )
    return view(finding)
  }

  fun findings(
    dispatchId: UUID,
    hospitalId: UUID,
  ): List<FindingView> {
    val dispatch =
      dispatchRepository.findById(dispatchId).orElseThrow { IllegalArgumentException("IMAGING_AI_DISPATCH_NOT_FOUND") }
    require(dispatch.hospitalId == hospitalId) { "IMAGING_AI_DISPATCH_NOT_FOUND" }
    return findingRepository.findByDispatchIdOrderByCreatedAtDesc(dispatchId).map(::view)
  }

  private fun view(finding: com.squamed.core.imaging.domain.ImagingAiFinding): FindingView =
    FindingView(finding.id, finding.dispatchId, finding.radOrderId, finding.summary, finding.confidence, finding.critical, finding.createdAt)

  private fun view(route: ImagingAiRoute): RouteView =
    RouteView(
      id = route.id,
      hospitalId = route.hospitalId,
      listingId = route.listingId,
      modality = route.modality,
      destinationAe = route.destinationAe,
      destinationHost = route.destinationHost,
      destinationPort = route.destinationPort,
      active = route.active,
    )

  private fun view(dispatch: ImagingAiDispatch): DispatchView {
    val ae = routeRepository.findById(dispatch.routeId).orElse(null)?.destinationAe
    return DispatchView(
      id = dispatch.id,
      hospitalId = dispatch.hospitalId,
      radOrderId = dispatch.radOrderId,
      routeId = dispatch.routeId,
      status = dispatch.status,
      priority = dispatch.priority,
      detail = dispatch.detail,
      destinationAe = ae,
    )
  }
}
