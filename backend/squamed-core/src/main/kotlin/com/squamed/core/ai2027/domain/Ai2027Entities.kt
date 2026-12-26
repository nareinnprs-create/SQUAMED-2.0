package com.squamed.core.ai2027.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "ambient_session", schema = "ai2027")
class Ai2027AmbientSession(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDING",
  @Column(name = "transcript", columnDefinition = "text")
  var transcript: String? = null,
  @Column(name = "clinician_attested", nullable = false)
  var clinicianAttested: Boolean = false,
  @Column(name = "attested_by")
  var attestedBy: UUID? = null,
  @Column(name = "attested_at")
  var attestedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "copilot_query", schema = "ai2027")
class Ai2027CopilotQuery(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "question", nullable = false, columnDefinition = "text")
  var question: String,
  @Column(name = "answer", columnDefinition = "text")
  var answer: String? = null,
  @Column(name = "citations", columnDefinition = "text")
  var citations: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ANSWERED",
  @Column(name = "asked_by")
  var askedBy: UUID? = null,
  @Column(name = "asked_at", nullable = false)
  var askedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "handover_summary", schema = "ai2027")
class Ai2027HandoverSummary(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "ward", length = 80)
  var ward: String? = null,
  @Column(name = "shift", length = 40)
  var shift: String? = null,
  @Column(name = "summary", columnDefinition = "text")
  var summary: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "triage_prediction", schema = "ai2027")
class Ai2027TriagePrediction(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "input_summary", columnDefinition = "text")
  var inputSummary: String? = null,
  @Column(name = "predicted_level", nullable = false, length = 20)
  var predictedLevel: String,
  @Column(name = "confidence", precision = 5, scale = 2)
  var confidence: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SUGGESTED",
  @Column(name = "reviewed_by")
  var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sepsis_score", schema = "ai2027")
class Ai2027SepsisScore(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "score", nullable = false, precision = 5, scale = 2)
  var score: BigDecimal,
  @Column(name = "risk", nullable = false, length = 20)
  var risk: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPUTED",
  @Column(name = "reviewed_by")
  var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "clinical_letter_draft", schema = "ai2027")
class Ai2027ClinicalLetterDraft(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "letter_type", nullable = false, length = 20)
  var letterType: String,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "content", columnDefinition = "text")
  var content: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_engagement_run", schema = "ai2027")
class Ai2027PatientEngagementRun(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "campaign_type", nullable = false, length = 40)
  var campaignType: String,
  @Column(name = "channel", nullable = false, length = 20)
  var channel: String,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "scheduled_at")
  var scheduledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "trial_match", schema = "ai2027")
class Ai2027TrialMatch(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "trial_code", nullable = false, length = 60)
  var trialCode: String,
  @Column(name = "criteria_summary", columnDefinition = "text")
  var criteriaSummary: String? = null,
  @Column(name = "match_score", precision = 5, scale = 2)
  var matchScore: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SUGGESTED",
  @Column(name = "reviewed_by")
  var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "imaging_ai_route", schema = "ai2027")
class Ai2027ImagingAiRoute(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "study_uid", length = 120)
  var studyUid: String? = null,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String,
  @Column(name = "model_code", length = 60)
  var modelCode: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "routed_at")
  var routedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
