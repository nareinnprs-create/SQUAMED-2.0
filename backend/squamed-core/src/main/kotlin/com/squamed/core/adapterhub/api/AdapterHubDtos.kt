package com.squamed.core.adapterhub.api

import com.squamed.core.adapterhub.domain.AdapterApiClient
import com.squamed.core.adapterhub.domain.AdapterCertificationRecord
import com.squamed.core.adapterhub.domain.AdapterConfig
import com.squamed.core.adapterhub.domain.AdapterDlqMessage
import com.squamed.core.adapterhub.domain.AdapterReplayJob
import com.squamed.core.adapterhub.domain.AdapterRun
import com.squamed.core.adapterhub.domain.AdapterWebhookDelivery
import com.squamed.core.adapterhub.domain.AdapterWebhookSubscription
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class AdapterConfigDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val adapterCode: String,
  val adapterName: String,
  val category: String,
  val mode: String,
  val endpointUrl: String?,
  val credentialStatus: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdapterConfig) =
      AdapterConfigDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        adapterCode = entity.adapterCode,
        adapterName = entity.adapterName,
        category = entity.category,
        mode = entity.mode,
        endpointUrl = entity.endpointUrl,
        credentialStatus = entity.credentialStatus,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AdapterConfigRequest(
  val adapterCode: String? = null,
  val adapterName: String? = null,
  val category: String? = null,
  val mode: String? = null,
  val endpointUrl: String? = null,
  val credentialStatus: String? = null,
  val status: String? = null,
)

data class AdapterStatusRequest(
  val status: String? = null,
)

data class AdapterRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val adapterId: UUID?,
  val direction: String,
  val requestRef: String?,
  val status: String,
  val attempt: Int,
  val latencyMs: Int?,
  val errorMessage: String?,
  val ranAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdapterRun) =
      AdapterRunDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        adapterId = entity.adapterId,
        direction = entity.direction,
        requestRef = entity.requestRef,
        status = entity.status,
        attempt = entity.attempt,
        latencyMs = entity.latencyMs,
        errorMessage = entity.errorMessage,
        ranAt = entity.ranAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AdapterRunRequest(
  val adapterId: UUID? = null,
  val direction: String? = null,
  val requestRef: String? = null,
  val status: String? = null,
  val attempt: Int? = null,
  val latencyMs: Int? = null,
  val errorMessage: String? = null,
  val ranAt: Instant? = null,
)

data class DlqMessageDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val adapterCode: String,
  val payload: String?,
  val errorReason: String?,
  val status: String,
  val retryCount: Int,
  val nextRetryAt: Instant?,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdapterDlqMessage) =
      DlqMessageDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        adapterCode = entity.adapterCode,
        payload = entity.payload,
        errorReason = entity.errorReason,
        status = entity.status,
        retryCount = entity.retryCount,
        nextRetryAt = entity.nextRetryAt,
        resolvedAt = entity.resolvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DlqMessageRequest(
  val adapterCode: String? = null,
  val payload: String? = null,
  val errorReason: String? = null,
  val status: String? = null,
  val nextRetryAt: Instant? = null,
)

data class DlqStatusRequest(
  val status: String? = null,
  val nextRetryAt: Instant? = null,
  val errorReason: String? = null,
)

data class ReplayJobDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val dlqMessageId: UUID?,
  val status: String,
  val requestedBy: UUID?,
  val requestedAt: Instant?,
  val completedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdapterReplayJob) =
      ReplayJobDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        dlqMessageId = entity.dlqMessageId,
        status = entity.status,
        requestedBy = entity.requestedBy,
        requestedAt = entity.requestedAt,
        completedAt = entity.completedAt,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ReplayJobRequest(
  val dlqMessageId: UUID? = null,
  val notes: String? = null,
)

data class ReplayStatusRequest(
  val status: String? = null,
  val notes: String? = null,
)

data class WebhookSubscriptionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val eventType: String,
  val callbackUrl: String,
  val secretRef: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdapterWebhookSubscription) =
      WebhookSubscriptionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        eventType = entity.eventType,
        callbackUrl = entity.callbackUrl,
        secretRef = entity.secretRef,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WebhookSubscriptionRequest(
  val eventType: String? = null,
  val callbackUrl: String? = null,
  val secretRef: String? = null,
  val status: String? = null,
)

data class WebhookDeliveryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val subscriptionId: UUID?,
  val eventId: String?,
  val status: String,
  val attempts: Int,
  val deliveredAt: Instant?,
  val lastError: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdapterWebhookDelivery) =
      WebhookDeliveryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        subscriptionId = entity.subscriptionId,
        eventId = entity.eventId,
        status = entity.status,
        attempts = entity.attempts,
        deliveredAt = entity.deliveredAt,
        lastError = entity.lastError,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WebhookDeliveryRequest(
  val subscriptionId: UUID? = null,
  val eventId: String? = null,
  val status: String? = null,
  val attempts: Int? = null,
  val deliveredAt: Instant? = null,
  val lastError: String? = null,
)

data class ApiClientDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val clientName: String,
  val clientId: String,
  val scopes: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdapterApiClient) =
      ApiClientDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        clientName = entity.clientName,
        clientId = entity.clientId,
        scopes = entity.scopes,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ApiClientRequest(
  val clientName: String? = null,
  val clientId: String? = null,
  val scopes: String? = null,
  val status: String? = null,
)

data class CertificationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val adapterCode: String,
  val certificationType: String,
  val certificateRef: String?,
  val validUntil: LocalDate?,
  val status: String,
  val verifiedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdapterCertificationRecord) =
      CertificationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        adapterCode = entity.adapterCode,
        certificationType = entity.certificationType,
        certificateRef = entity.certificateRef,
        validUntil = entity.validUntil,
        status = entity.status,
        verifiedAt = entity.verifiedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CertificationRequest(
  val adapterCode: String? = null,
  val certificationType: String? = null,
  val certificateRef: String? = null,
  val validUntil: LocalDate? = null,
  val status: String? = null,
)

data class CertificationStatusRequest(
  val status: String? = null,
  val certificateRef: String? = null,
  val validUntil: LocalDate? = null,
)
