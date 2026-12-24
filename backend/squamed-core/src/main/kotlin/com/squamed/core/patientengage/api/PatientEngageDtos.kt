package com.squamed.core.patientengage.api

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.patientengage.domain.EngagementCampaign
import com.squamed.core.patientengage.domain.EngagementMessage
import com.squamed.core.patientengage.domain.FeedbackResponse
import com.squamed.core.patientengage.domain.MessageTemplate
import com.squamed.core.patientengage.domain.PatientPreference
import java.time.Instant
import java.util.UUID

data class MessageTemplateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val templateKey: String,
  val name: String,
  val channel: String,
  val category: String,
  val languageCode: String,
  val dltTemplateId: String?,
  val body: String,
  val variables: JsonNode,
  val isActive: Boolean,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MessageTemplate) =
      MessageTemplateDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        templateKey = entity.templateKey,
        name = entity.name,
        channel = entity.channel,
        category = entity.category,
        languageCode = entity.languageCode,
        dltTemplateId = entity.dltTemplateId,
        body = entity.body,
        variables = entity.variables,
        isActive = entity.isActive,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TemplateRequest(
  val templateKey: String? = null,
  val name: String? = null,
  val channel: String? = null,
  val category: String? = null,
  val languageCode: String? = null,
  val dltTemplateId: String? = null,
  val body: String? = null,
  val variables: JsonNode? = null,
  val isActive: Boolean? = null,
)

data class ActiveRequest(
  val isActive: Boolean? = null,
)

data class PatientPreferenceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val preferredLanguage: String,
  val preferredChannel: String,
  val whatsappOptIn: Boolean,
  val smsOptIn: Boolean,
  val ivrOptIn: Boolean,
  val dnd: Boolean,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientPreference) =
      PatientPreferenceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        preferredLanguage = entity.preferredLanguage,
        preferredChannel = entity.preferredChannel,
        whatsappOptIn = entity.whatsappOptIn,
        smsOptIn = entity.smsOptIn,
        ivrOptIn = entity.ivrOptIn,
        dnd = entity.dnd,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PreferenceRequest(
  val patientId: UUID? = null,
  val preferredLanguage: String? = null,
  val preferredChannel: String? = null,
  val whatsappOptIn: Boolean? = null,
  val smsOptIn: Boolean? = null,
  val ivrOptIn: Boolean? = null,
  val dnd: Boolean? = null,
)

data class EngagementCampaignDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val name: String,
  val channel: String,
  val category: String,
  val templateKey: String,
  val targetFilter: JsonNode,
  val status: String,
  val scheduledAt: Instant?,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val totalRecipients: Int,
  val sentCount: Int,
  val failedCount: Int,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EngagementCampaign) =
      EngagementCampaignDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        name = entity.name,
        channel = entity.channel,
        category = entity.category,
        templateKey = entity.templateKey,
        targetFilter = entity.targetFilter,
        status = entity.status,
        scheduledAt = entity.scheduledAt,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        totalRecipients = entity.totalRecipients,
        sentCount = entity.sentCount,
        failedCount = entity.failedCount,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CampaignRequest(
  val name: String? = null,
  val channel: String? = null,
  val category: String? = null,
  val templateKey: String? = null,
  val targetFilter: JsonNode? = null,
  val scheduledAt: Instant? = null,
  val notes: String? = null,
  val status: String? = null,
)

data class CampaignStatusRequest(
  val status: String? = null,
)

data class CampaignRunResultDto(
  val campaign: EngagementCampaignDto,
  val attempted: Int,
  val queued: Int,
  val failed: Int,
)

data class EngagementMessageDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val campaignId: UUID?,
  val patientId: UUID,
  val channel: String,
  val recipientAddress: String?,
  val languageCode: String,
  val templateKey: String?,
  val body: String,
  val status: String,
  val providerReference: String?,
  val scheduledAt: Instant?,
  val sentAt: Instant?,
  val deliveredAt: Instant?,
  val errorMessage: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EngagementMessage) =
      EngagementMessageDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        campaignId = entity.campaignId,
        patientId = entity.patientId,
        channel = entity.channel,
        recipientAddress = entity.recipientAddress,
        languageCode = entity.languageCode,
        templateKey = entity.templateKey,
        body = entity.body,
        status = entity.status,
        providerReference = entity.providerReference,
        scheduledAt = entity.scheduledAt,
        sentAt = entity.sentAt,
        deliveredAt = entity.deliveredAt,
        errorMessage = entity.errorMessage,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SendMessageRequest(
  val patientId: UUID? = null,
  val channel: String? = null,
  val templateKey: String? = null,
  val languageCode: String? = null,
  val variables: Map<String, Any?>? = null,
)

data class DeliveryRequest(
  val status: String? = null,
  val providerReference: String? = null,
  val errorMessage: String? = null,
)

data class FeedbackResponseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val encounterId: UUID?,
  val npsScore: Int?,
  val rating: Int?,
  val comments: String?,
  val category: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FeedbackResponse) =
      FeedbackResponseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        encounterId = entity.encounterId,
        npsScore = entity.npsScore,
        rating = entity.rating,
        comments = entity.comments,
        category = entity.category,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FeedbackRequest(
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val npsScore: Int? = null,
  val rating: Int? = null,
  val comments: String? = null,
  val category: String? = null,
)

data class FeedbackStatusRequest(
  val status: String? = null,
)
