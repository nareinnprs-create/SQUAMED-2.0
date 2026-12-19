package com.squamed.core.notification.api

import com.squamed.core.notification.domain.Notification
import com.squamed.core.notification.domain.NotificationRequest
import java.time.Instant
import java.util.UUID

data class NotificationView(
  val id: UUID?,
  val hospitalId: UUID?,
  val recipientId: UUID,
  val channel: String,
  val type: String,
  val title: String,
  val body: String?,
  val payload: String?,
  val readAt: Instant?,
  val deliveredAt: Instant?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: Notification) =
      NotificationView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        recipientId = entity.recipientId,
        channel = entity.channel,
        type = entity.type,
        title = entity.title,
        body = entity.body,
        payload = entity.payload,
        readAt = entity.readAt,
        deliveredAt = entity.deliveredAt,
        createdAt = entity.createdAt,
      )
  }
}

/** Chunk-00 item 12 `/notifications:send`: outbound dispatch request. */
data class NotificationDispatchDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val recipientId: UUID? = null,
  val recipientAddress: String? = null,
  val channel: String? = null,
  val type: String? = null,
  val title: String? = null,
  val body: String? = null,
  val payload: String? = null,
  val templateCode: String? = null,
  val variables: Map<String, String>? = null,
)

/** Dispatch ledger view: one outbound attempt with its gate outcome (consent/DND/provider). */
data class NotificationRequestView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val recipientId: UUID?,
  val recipientAddress: String?,
  val channel: String,
  val type: String,
  val title: String,
  val body: String?,
  val status: String,
  val providerRef: String?,
  val errorMessage: String?,
  val templateCode: String? = null,
  val provider: String? = null,
  val attemptCount: Int = 0,
  val maxAttempts: Int = 8,
  val lastAttemptAt: Instant? = null,
  val nextAttemptAt: Instant? = null,
  val deliveredAt: Instant? = null,
  val receiptStatus: String? = null,
  val createdAt: Instant?,
) {
  companion object {
    fun from(request: NotificationRequest): NotificationRequestView =
      NotificationRequestView(
        id = request.id,
        hospitalId = request.hospitalId,
        patientId = request.patientId,
        recipientId = request.recipientId,
        recipientAddress = request.recipientAddress,
        channel = request.channel,
        type = request.type,
        title = request.title,
        body = request.body,
        status = request.status,
        providerRef = request.providerRef,
        errorMessage = request.errorMessage,
        templateCode = request.templateCode,
        provider = request.provider,
        attemptCount = request.attemptCount,
        maxAttempts = request.maxAttempts,
        lastAttemptAt = request.lastAttemptAt,
        nextAttemptAt = request.nextAttemptAt,
        deliveredAt = request.deliveredAt,
        receiptStatus = request.receiptStatus,
        createdAt = request.createdAt,
      )
  }
}

data class ProviderConfigUpsertDto(
  val provider: String? = null,
  val enabled: Boolean? = null,
  val config: Map<String, String>? = null,
  val failoverProvider: String? = null,
  val failoverConfig: Map<String, String>? = null,
)

data class ProviderConfigView(
  val channel: String,
  val provider: String,
  val enabled: Boolean,
  /** LIVE | SANDBOX | DISABLED */
  val mode: String,
  val liveReady: Boolean,
  val config: Map<String, String?>,
  val secretsConfigured: List<String>,
  val supportedProviders: List<String>,
  val failoverProvider: String? = null,
  val failoverMode: String? = null,
  val failoverConfig: Map<String, String?> = emptyMap(),
  val failoverSecretsConfigured: List<String> = emptyList(),
  val updatedAt: Instant?,
)

data class NotificationPreferenceUpsertDto(
  val patientId: UUID? = null,
  val userId: UUID? = null,
  val category: String? = null,
  val channel: String,
  val enabled: Boolean = true,
  val quietStartHour: Int? = null,
  val quietEndHour: Int? = null,
)

data class DeliveryReceiptDto(
  val requestId: UUID? = null,
  val providerRef: String? = null,
  val provider: String? = null,
  val status: String,
  val detail: String? = null,
)

data class TemplatePreviewDto(
  val variables: Map<String, String>? = null,
)

data class ProviderTestDto(
  val to: String? = null,
  val subject: String? = null,
  val body: String? = null,
)

data class NotificationTemplateView(
  val id: UUID?,
  val code: String,
  val name: String,
  val subject: String?,
  val body: String,
  val enabled: Boolean,
  val hospitalOverride: Boolean,
)

data class NotificationTemplateUpsertDto(
  val name: String? = null,
  val subject: String? = null,
  val body: String? = null,
  val enabled: Boolean? = null,
)
