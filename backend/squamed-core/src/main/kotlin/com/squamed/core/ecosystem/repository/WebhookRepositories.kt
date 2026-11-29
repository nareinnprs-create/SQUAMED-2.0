package com.squamed.core.ecosystem.repository

import com.squamed.core.ecosystem.domain.WebhookDelivery
import com.squamed.core.ecosystem.domain.WebhookEndpoint
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface WebhookEndpointRepository : JpaRepository<WebhookEndpoint, UUID> {
  fun findByAppIdOrderByCreatedAtDesc(appId: UUID): List<WebhookEndpoint>

  fun findByStatus(status: String): List<WebhookEndpoint>
}

interface WebhookDeliveryRepository : JpaRepository<WebhookDelivery, UUID> {
  fun findByEndpointIdAndEventId(
    endpointId: UUID,
    eventId: UUID,
  ): WebhookDelivery?

  fun findByEndpointIdOrderByCreatedAtDesc(endpointId: UUID): List<WebhookDelivery>

  fun findByStatusAndAttemptsLessThanOrderByCreatedAtAsc(
    status: String,
    attempts: Int,
  ): List<WebhookDelivery>
}
