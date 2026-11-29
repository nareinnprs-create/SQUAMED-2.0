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
  val detail: String?,
  val destinationAe: String?,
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
    require(modality.isNotBlank() && destinationAe.isNotBlank() && destinationHost.isNotBlank()) { "IMAGING_AI_ROUTE_INCOMPLETE" }
    require(destinationPort in 1..65535) { "IMAGING_AI_ROUTE_PORT_INVALID" }
    val listing = listingRepository.findById(listingId).orElseThrow { IllegalArgumentException("LISTING_NOT_FOUND") }
    require(listing.listingType == LISTING_TYPE) { "LISTING_NOT_IMAGING_AI" }
    require(listing.status == "PUBLISHED") { "LISTING_NOT_PUBLISHED" }
    // A route to a listing the hospital has not installed would send studies to a vendor with no
    // contract; the install is the proof of entitlement.
    val install = installRepository.findByListingIdAndHospitalId(listingId, hospitalId)
    require(install != null && install.status == "ACTIVE") { "LISTING_NOT_INSTALLED" }
    val route =
      routeRepository.save(
        ImagingAiRoute(
          hospitalId = hospitalId,
          listingId = listingId,
          modality = modality.uppercase(),
          destinationAe = destinationAe,
          destinationHost = destinationHost,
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
    ).map(::view)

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
        ImagingAiDispatch(hospitalId = hospitalId, radOrderId = radOrderId, routeId = route.id!!).also {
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
      detail = dispatch.detail,
      destinationAe = ae,
    )
  }
}
