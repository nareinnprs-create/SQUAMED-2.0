package com.squamed.core.patientengage.domain

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "message_template", schema = "patientengage")
class MessageTemplate(
  hospitalId: UUID,
  @Column(name = "template_key", nullable = false, length = 80)
  var templateKey: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "channel", nullable = false, length = 20)
  var channel: String,
  @Column(name = "category", nullable = false, length = 30)
  var category: String,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "dlt_template_id", length = 80)
  var dltTemplateId: String? = null,
  @Column(name = "body", nullable = false, columnDefinition = "text")
  var body: String,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "variables", columnDefinition = "jsonb", nullable = false)
  var variables: JsonNode,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "engagement_campaign", schema = "patientengage")
class EngagementCampaign(
  hospitalId: UUID,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "channel", nullable = false, length = 20)
  var channel: String,
  @Column(name = "category", nullable = false, length = 30)
  var category: String,
  @Column(name = "template_key", nullable = false, length = 80)
  var templateKey: String,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "target_filter", columnDefinition = "jsonb", nullable = false)
  var targetFilter: JsonNode,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "scheduled_at")
  var scheduledAt: Instant? = null,
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "total_recipients", nullable = false)
  var totalRecipients: Int = 0,
  @Column(name = "sent_count", nullable = false)
  var sentCount: Int = 0,
  @Column(name = "failed_count", nullable = false)
  var failedCount: Int = 0,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "engagement_message", schema = "patientengage")
class EngagementMessage(
  hospitalId: UUID,
  @Column(name = "campaign_id")
  var campaignId: UUID? = null,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "channel", nullable = false, length = 20)
  var channel: String,
  @Column(name = "recipient_address", length = 200)
  var recipientAddress: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "template_key", length = 80)
  var templateKey: String? = null,
  @Column(name = "body", nullable = false, columnDefinition = "text")
  var body: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "provider_reference", length = 120)
  var providerReference: String? = null,
  @Column(name = "scheduled_at")
  var scheduledAt: Instant? = null,
  @Column(name = "sent_at")
  var sentAt: Instant? = null,
  @Column(name = "delivered_at")
  var deliveredAt: Instant? = null,
  @Column(name = "error_message", length = 1000)
  var errorMessage: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_preference", schema = "patientengage")
class PatientPreference(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "preferred_language", nullable = false, length = 12)
  var preferredLanguage: String = "en",
  @Column(name = "preferred_channel", nullable = false, length = 20)
  var preferredChannel: String = "WHATSAPP",
  @Column(name = "whatsapp_opt_in", nullable = false)
  var whatsappOptIn: Boolean = true,
  @Column(name = "sms_opt_in", nullable = false)
  var smsOptIn: Boolean = true,
  @Column(name = "ivr_opt_in", nullable = false)
  var ivrOptIn: Boolean = true,
  @Column(name = "dnd", nullable = false)
  var dnd: Boolean = false,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "feedback_response", schema = "patientengage")
class FeedbackResponse(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "nps_score")
  var npsScore: Int? = null,
  @Column(name = "rating")
  var rating: Int? = null,
  @Column(name = "comments", columnDefinition = "text")
  var comments: String? = null,
  @Column(name = "category", length = 60)
  var category: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "NEW",
) : HospitalScopedEntity(hospitalId)
