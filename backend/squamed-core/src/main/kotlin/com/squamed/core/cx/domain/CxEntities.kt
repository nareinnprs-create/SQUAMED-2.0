package com.squamed.core.cx.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "contact_interaction", schema = "cx")
class ContactInteraction(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "channel", nullable = false, length = 20) var channel: String,
  @Column(name = "direction", nullable = false, length = 20) var direction: String,
  @Column(name = "subject", nullable = false, length = 300) var subject: String,
  @Column(name = "agent_id") var agentId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "resolution", length = 600) var resolution: String? = null,
  @Column(name = "ai_suggested_reply", length = 600) var aiSuggestedReply: String? = null,
  @Column(name = "closed_at") var closedAt: Instant? = null,
  @Column(name = "caller_number", length = 40) var callerNumber: String? = null,
  @Column(name = "queue_name", length = 80) var queueName: String? = null,
  @Column(name = "wait_seconds") var waitSeconds: Int? = null,
  @Column(name = "talk_seconds") var talkSeconds: Int? = null,
  @Column(name = "disposition", length = 60) var disposition: String? = null,
  @Column(name = "follow_up_at") var followUpAt: Instant? = null,
  @Column(name = "recording_ref", length = 200) var recordingRef: String? = null,
) : BaseEntity()

@Entity
@Table(name = "intl_case", schema = "cx")
class IntlCase(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "country", nullable = false, length = 80) var country: String,
  @Column(name = "language", nullable = false, length = 40) var language: String,
  @Column(name = "interpreter_needed", nullable = false) var interpreterNeeded: Boolean = false,
  @Column(name = "coordinator_id") var coordinatorId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "notes", length = 600) var notes: String? = null,
  @Column(name = "closed_at") var closedAt: Instant? = null,
  @Column(name = "visa_support_needed", nullable = false) var visaSupportNeeded: Boolean = false,
  @Column(name = "visa_status", nullable = false, length = 30) var visaStatus: String = "NOT_REQUIRED",
  @Column(name = "visa_notes", length = 600) var visaNotes: String? = null,
  @Column(name = "translator_language", length = 60) var translatorLanguage: String? = null,
  @Column(name = "translator_assigned", length = 160) var translatorAssigned: String? = null,
  @Column(name = "translator_contact", length = 120) var translatorContact: String? = null,
  @Column(name = "airport_pickup_required", nullable = false) var airportPickupRequired: Boolean = false,
  @Column(name = "airport_pickup_at") var airportPickupAt: Instant? = null,
  @Column(name = "airport_pickup_details", length = 400) var airportPickupDetails: String? = null,
  @Column(name = "package_estimate_needed", nullable = false) var packageEstimateNeeded: Boolean = false,
  @Column(name = "package_estimate_inr", precision = 12, scale = 2) var packageEstimateInr: java.math.BigDecimal? = null,
  @Column(name = "package_notes", length = 600) var packageNotes: String? = null,
  @Column(name = "records_requested") var recordsRequested: String? = null,
  @Column(name = "records_status", nullable = false, length = 30) var recordsStatus: String = "NOT_REQUESTED",
  @Column(name = "records_shared_at") var recordsSharedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "feedback", schema = "cx")
class PatientFeedback(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "score", nullable = false) var score: Int,
  @Column(name = "category", nullable = false, length = 60) var category: String,
  @Column(name = "comment", length = 1000) var comment: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "NEW",
  @Column(name = "followup_task_id") var followupTaskId: UUID? = null,
  @Column(name = "resolution", length = 600) var resolution: String? = null,
  @Column(name = "resolved_at") var resolvedAt: Instant? = null,
) : BaseEntity()
