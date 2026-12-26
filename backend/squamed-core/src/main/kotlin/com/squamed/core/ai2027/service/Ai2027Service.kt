package com.squamed.core.ai2027.service

import com.squamed.core.ai2027.api.Ai2027AmbientSessionDto
import com.squamed.core.ai2027.api.Ai2027AmbientSessionRequest
import com.squamed.core.ai2027.api.Ai2027AmbientStatusRequest
import com.squamed.core.ai2027.api.Ai2027ClinicalLetterDraftDto
import com.squamed.core.ai2027.api.Ai2027ClinicalLetterDraftRequest
import com.squamed.core.ai2027.api.Ai2027ClinicalLetterStatusRequest
import com.squamed.core.ai2027.api.Ai2027CopilotQueryDto
import com.squamed.core.ai2027.api.Ai2027CopilotQueryRequest
import com.squamed.core.ai2027.api.Ai2027HandoverStatusRequest
import com.squamed.core.ai2027.api.Ai2027HandoverSummaryDto
import com.squamed.core.ai2027.api.Ai2027HandoverSummaryRequest
import com.squamed.core.ai2027.api.Ai2027ImagingAiRouteDto
import com.squamed.core.ai2027.api.Ai2027ImagingRouteRequest
import com.squamed.core.ai2027.api.Ai2027ImagingStatusRequest
import com.squamed.core.ai2027.api.Ai2027PatientEngagementRunDto
import com.squamed.core.ai2027.api.Ai2027PatientEngagementRunRequest
import com.squamed.core.ai2027.api.Ai2027PatientEngagementStatusRequest
import com.squamed.core.ai2027.api.Ai2027SepsisScoreDto
import com.squamed.core.ai2027.api.Ai2027SepsisScoreRequest
import com.squamed.core.ai2027.api.Ai2027SepsisStatusRequest
import com.squamed.core.ai2027.api.Ai2027TriagePredictionDto
import com.squamed.core.ai2027.api.Ai2027TriagePredictionRequest
import com.squamed.core.ai2027.api.Ai2027TriageStatusRequest
import com.squamed.core.ai2027.api.Ai2027TrialMatchDto
import com.squamed.core.ai2027.api.Ai2027TrialMatchRequest
import com.squamed.core.ai2027.api.Ai2027TrialStatusRequest
import com.squamed.core.ai2027.domain.Ai2027AmbientSession
import com.squamed.core.ai2027.domain.Ai2027ClinicalLetterDraft
import com.squamed.core.ai2027.domain.Ai2027CopilotQuery
import com.squamed.core.ai2027.domain.Ai2027HandoverSummary
import com.squamed.core.ai2027.domain.Ai2027ImagingAiRoute
import com.squamed.core.ai2027.domain.Ai2027PatientEngagementRun
import com.squamed.core.ai2027.domain.Ai2027SepsisScore
import com.squamed.core.ai2027.domain.Ai2027TriagePrediction
import com.squamed.core.ai2027.domain.Ai2027TrialMatch
import com.squamed.core.ai2027.repository.Ai2027AmbientSessionRepository
import com.squamed.core.ai2027.repository.Ai2027ClinicalLetterDraftRepository
import com.squamed.core.ai2027.repository.Ai2027CopilotQueryRepository
import com.squamed.core.ai2027.repository.Ai2027HandoverSummaryRepository
import com.squamed.core.ai2027.repository.Ai2027ImagingAiRouteRepository
import com.squamed.core.ai2027.repository.Ai2027PatientEngagementRunRepository
import com.squamed.core.ai2027.repository.Ai2027SepsisScoreRepository
import com.squamed.core.ai2027.repository.Ai2027TriagePredictionRepository
import com.squamed.core.ai2027.repository.Ai2027TrialMatchRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class Ai2027Service(
  private val ambientRepository: Ai2027AmbientSessionRepository,
  private val copilotRepository: Ai2027CopilotQueryRepository,
  private val handoverRepository: Ai2027HandoverSummaryRepository,
  private val triageRepository: Ai2027TriagePredictionRepository,
  private val sepsisRepository: Ai2027SepsisScoreRepository,
  private val letterRepository: Ai2027ClinicalLetterDraftRepository,
  private val engagementRepository: Ai2027PatientEngagementRunRepository,
  private val trialRepository: Ai2027TrialMatchRepository,
  private val imagingRepository: Ai2027ImagingAiRouteRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val AMBIENT_STATUSES = setOf("RECORDING", "TRANSCRIBED", "ATTESTED", "REJECTED")
    val QUERY_STATUSES = setOf("ANSWERED", "ESCALATED")
    val HANDOVER_STATUSES = setOf("DRAFT", "APPROVED", "REJECTED")
    val TRIAGE_LEVELS = setOf("EMERGENCY", "URGENT", "STANDARD", "LOW")
    val TRIAGE_STATUSES = setOf("SUGGESTED", "ACCEPTED", "OVERRIDDEN")
    val SEPSIS_STATUSES = setOf("COMPUTED", "REVIEWED", "ESCALATED")
    val LETTER_TYPES = setOf("DISCHARGE", "REFERRAL")
    val LETTER_STATUSES = setOf("DRAFT", "APPROVED", "REJECTED")
    val CAMPAIGN_TYPES = setOf("APPOINTMENT_REMINDER", "MEDICATION_ADHERENCE", "SCREENING", "FOLLOW_UP", "VACCINATION")
    val CHANNELS = setOf("WHATSAPP", "SMS", "IVR", "APP")
    val ENGAGEMENT_STATUSES = setOf("QUEUED", "SENT", "FAILED")
    val TRIAL_STATUSES = setOf("SUGGESTED", "ENROLLED", "REJECTED")
    val IMAGING_PRIORITIES = setOf("ROUTINE", "URGENT", "STAT")
    val IMAGING_STATUSES = setOf("QUEUED", "ROUTED", "REPORTED")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
    private val EMERGENCY_KEYWORDS = listOf("chest pain", "unconscious", "severe bleeding", "breathless", "stroke", "seizure")
    private val URGENT_KEYWORDS = listOf("fever", "vomiting", "fracture", "abdominal pain", "dehydration")
    private val LOW_KEYWORDS = listOf("cough", "cold", "mild", "routine")
  }

  // --- Ambient sessions -----------------------------------------------------
  @Transactional(readOnly = true)
  fun ambientSessions(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<Ai2027AmbientSessionDto> {
    val st = optionalStatus(status, AMBIENT_STATUSES, "AI2027_AMBIENT_STATUS_INVALID")
    return ambientRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { Ai2027AmbientSessionDto.from(it) }
  }

  @Transactional
  fun createAmbientSession(
    hospitalId: UUID,
    req: Ai2027AmbientSessionRequest,
  ): Ai2027AmbientSessionDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val saved =
      ambientRepository.save(
        Ai2027AmbientSession(
          hospitalId = hospitalId,
          patientId = req.patientId,
          encounterId = req.encounterId,
          languageCode = normalizeLanguage(req.languageCode),
          status = "RECORDING",
          transcript = req.transcript?.trim()?.ifEmpty { null },
        ),
      )
    return Ai2027AmbientSessionDto.from(saved)
  }

  @Transactional
  fun updateAmbientStatus(
    id: UUID,
    hospitalId: UUID,
    req: Ai2027AmbientStatusRequest,
  ): Ai2027AmbientSessionDto {
    val status = requireStatus(req.status, AMBIENT_STATUSES, "AI2027_AMBIENT_STATUS_INVALID")
    val session =
      ambientRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AI2027_AMBIENT_SESSION_NOT_FOUND")
    req.transcript?.let { session.transcript = it.trim().ifEmpty { null } }
    val wasAttested = session.status == "ATTESTED"
    if (status == "ATTESTED") {
      require(req.clinicianAttested == true && req.attestedBy != null) { "AI2027_ATTESTATION_REQUIRED" }
      session.clinicianAttested = true
      session.attestedBy = req.attestedBy
      session.attestedAt = Instant.now()
    } else if (req.clinicianAttested != null) {
      session.clinicianAttested = req.clinicianAttested
    }
    session.status = status
    val saved = ambientRepository.save(session)
    if (status == "ATTESTED" && !wasAttested) {
      publish(
        eventType = "ai2027.session_attested",
        entityType = "ambient_session",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "sessionId" to saved.id,
            "patientId" to saved.patientId,
            "languageCode" to saved.languageCode,
            "status" to saved.status,
            "location" to "AI_2027",
          ),
      )
    }
    return Ai2027AmbientSessionDto.from(saved)
  }

  // --- Copilot queries ------------------------------------------------------
  @Transactional(readOnly = true)
  fun copilotQueries(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<Ai2027CopilotQueryDto> {
    val st = optionalStatus(status, QUERY_STATUSES, "AI2027_QUERY_STATUS_INVALID")
    return copilotRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { Ai2027CopilotQueryDto.from(it) }
  }

  @Transactional
  fun createCopilotQuery(
    hospitalId: UUID,
    actorId: UUID,
    req: Ai2027CopilotQueryRequest,
  ): Ai2027CopilotQueryDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val question = req.question?.trim().orEmpty()
    require(question.isNotEmpty()) { "AI2027_QUESTION_REQUIRED" }
    val lower = question.lowercase()
    val (answer, citations) =
      when {
        "sepsis" in lower -> {
          "Rule-based suggestion: follow the sepsis bundle (lactate, cultures, antibiotics within 1 hour); clinician review required." to
            "Sepsis Bundle Protocol; ICU Escalation Policy"
        }

        "discharge" in lower -> {
          "Rule-based suggestion: verify discharge medications, follow-up appointment and summary attestation; clinician review required." to
            "Discharge Summary Policy"
        }

        "handover" in lower -> {
          "Rule-based suggestion: include active issues, pending investigations and escalation criteria in the shift handover; clinician approval required." to
            "Shift Handover SOP"
        }

        else -> {
          "Rule-based suggestion: review patient chart, recent observations and pending orders before acting; clinician review required." to
            "Clinical Documentation Policy"
        }
      }
    val status = if ("escalat" in lower) "ESCALATED" else "ANSWERED"
    val saved =
      copilotRepository.save(
        Ai2027CopilotQuery(
          hospitalId = hospitalId,
          patientId = req.patientId,
          question = question,
          answer = answer,
          citations = citations,
          status = status,
          askedBy = actorId,
          askedAt = Instant.now(),
        ),
      )
    return Ai2027CopilotQueryDto.from(saved)
  }

  // --- Handover summaries ---------------------------------------------------
  @Transactional(readOnly = true)
  fun handoverSummaries(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<Ai2027HandoverSummaryDto> {
    val st = optionalStatus(status, HANDOVER_STATUSES, "AI2027_HANDOVER_STATUS_INVALID")
    return handoverRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { Ai2027HandoverSummaryDto.from(it) }
  }

  @Transactional
  fun createHandoverSummary(
    hospitalId: UUID,
    req: Ai2027HandoverSummaryRequest,
  ): Ai2027HandoverSummaryDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val ward =
      req.ward
        ?.trim()
        ?.take(80)
        ?.ifEmpty { null }
    val shift =
      req.shift
        ?.trim()
        ?.take(40)
        ?.ifEmpty { null }
    val summary =
      req.summary?.trim()?.ifEmpty { null }
        ?: (
          "Rule-based handover summary for ward ${ward ?: "Unassigned"} (${shift ?: "Current"} shift): " +
            "review active issues, pending investigations and escalation criteria. Requires clinician approval."
        )
    val saved =
      handoverRepository.save(
        Ai2027HandoverSummary(
          hospitalId = hospitalId,
          patientId = req.patientId,
          ward = ward,
          shift = shift,
          summary = summary,
          status = "DRAFT",
        ),
      )
    return Ai2027HandoverSummaryDto.from(saved)
  }

  @Transactional
  fun updateHandoverStatus(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID,
    req: Ai2027HandoverStatusRequest,
  ): Ai2027HandoverSummaryDto {
    val status = requireStatus(req.status, HANDOVER_STATUSES, "AI2027_HANDOVER_STATUS_INVALID")
    val row =
      handoverRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AI2027_HANDOVER_NOT_FOUND")
    req.summary?.let { row.summary = it.trim().ifEmpty { null } }
    val wasApproved = row.status == "APPROVED"
    if (status == "APPROVED") {
      row.approvedBy = req.approvedBy ?: actorId
      row.approvedAt = Instant.now()
    }
    row.status = status
    val saved = handoverRepository.save(row)
    if (status == "APPROVED" && !wasApproved) {
      publish(
        eventType = "ai2027.handover_approved",
        entityType = "handover_summary",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "handoverId" to saved.id,
            "patientId" to saved.patientId,
            "ward" to saved.ward,
            "shift" to saved.shift,
            "status" to saved.status,
            "location" to "AI_2027",
          ),
      )
    }
    return Ai2027HandoverSummaryDto.from(saved)
  }

  // --- Triage predictions ---------------------------------------------------
  @Transactional(readOnly = true)
  fun triagePredictions(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<Ai2027TriagePredictionDto> {
    val st = optionalStatus(status, TRIAGE_STATUSES, "AI2027_TRIAGE_STATUS_INVALID")
    return triageRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { Ai2027TriagePredictionDto.from(it) }
  }

  @Transactional
  fun createTriagePrediction(
    hospitalId: UUID,
    req: Ai2027TriagePredictionRequest,
  ): Ai2027TriagePredictionDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val summary = req.inputSummary?.trim()?.ifEmpty { null }
    val lower = summary?.lowercase().orEmpty()
    val (level, confidence) =
      when {
        EMERGENCY_KEYWORDS.any { it in lower } -> "EMERGENCY" to BigDecimal("92.00")
        URGENT_KEYWORDS.any { it in lower } -> "URGENT" to BigDecimal("78.00")
        LOW_KEYWORDS.any { it in lower } -> "LOW" to BigDecimal("55.00")
        else -> "STANDARD" to BigDecimal("65.00")
      }
    val saved =
      triageRepository.save(
        Ai2027TriagePrediction(
          hospitalId = hospitalId,
          patientId = req.patientId,
          inputSummary = summary,
          predictedLevel = level,
          confidence = confidence,
          status = "SUGGESTED",
        ),
      )
    return Ai2027TriagePredictionDto.from(saved)
  }

  @Transactional
  fun updateTriageStatus(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID,
    req: Ai2027TriageStatusRequest,
  ): Ai2027TriagePredictionDto {
    val status = requireStatus(req.status, TRIAGE_STATUSES, "AI2027_TRIAGE_STATUS_INVALID")
    val row =
      triageRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AI2027_TRIAGE_NOT_FOUND")
    req.predictedLevel?.let {
      val level = it.trim().uppercase()
      require(level in TRIAGE_LEVELS) { "AI2027_TRIAGE_LEVEL_INVALID" }
      row.predictedLevel = level
    }
    if (status == "ACCEPTED" || status == "OVERRIDDEN") {
      row.reviewedBy = req.reviewedBy ?: actorId
      row.reviewedAt = Instant.now()
    }
    row.status = status
    return Ai2027TriagePredictionDto.from(triageRepository.save(row))
  }

  // --- Sepsis scores --------------------------------------------------------
  @Transactional(readOnly = true)
  fun sepsisScores(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<Ai2027SepsisScoreDto> {
    val st = optionalStatus(status, SEPSIS_STATUSES, "AI2027_SEPSIS_STATUS_INVALID")
    return sepsisRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { Ai2027SepsisScoreDto.from(it) }
  }

  @Transactional
  fun createSepsisScore(
    hospitalId: UUID,
    req: Ai2027SepsisScoreRequest,
  ): Ai2027SepsisScoreDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val score = req.score ?: throw IllegalArgumentException("AI2027_SEPSIS_SCORE_REQUIRED")
    require(score >= BigDecimal.ZERO) { "AI2027_SEPSIS_SCORE_INVALID" }
    val risk =
      when {
        score >= BigDecimal("8") -> "HIGH"
        score >= BigDecimal("4") -> "MODERATE"
        else -> "LOW"
      }
    val saved =
      sepsisRepository.save(
        Ai2027SepsisScore(
          hospitalId = hospitalId,
          patientId = req.patientId,
          score = score,
          risk = risk,
          status = "COMPUTED",
        ),
      )
    return Ai2027SepsisScoreDto.from(saved)
  }

  @Transactional
  fun updateSepsisStatus(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID,
    req: Ai2027SepsisStatusRequest,
  ): Ai2027SepsisScoreDto {
    val status = requireStatus(req.status, SEPSIS_STATUSES, "AI2027_SEPSIS_STATUS_INVALID")
    val row =
      sepsisRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AI2027_SEPSIS_NOT_FOUND")
    val wasEscalated = row.status == "ESCALATED"
    if (status == "REVIEWED" || status == "ESCALATED") {
      row.reviewedBy = req.reviewedBy ?: actorId
      row.reviewedAt = Instant.now()
    }
    row.status = status
    val saved = sepsisRepository.save(row)
    if (status == "ESCALATED" && !wasEscalated) {
      publish(
        eventType = "ai2027.sepsis_escalated",
        entityType = "sepsis_score",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "sepsisScoreId" to saved.id,
            "patientId" to saved.patientId,
            "score" to saved.score,
            "risk" to saved.risk,
            "status" to saved.status,
            "location" to "AI_2027",
          ),
      )
    }
    return Ai2027SepsisScoreDto.from(saved)
  }

  // --- Clinical letter drafts -----------------------------------------------
  @Transactional(readOnly = true)
  fun letterDrafts(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<Ai2027ClinicalLetterDraftDto> {
    val st = optionalStatus(status, LETTER_STATUSES, "AI2027_LETTER_STATUS_INVALID")
    return letterRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { Ai2027ClinicalLetterDraftDto.from(it) }
  }

  @Transactional
  fun createLetterDraft(
    hospitalId: UUID,
    req: Ai2027ClinicalLetterDraftRequest,
  ): Ai2027ClinicalLetterDraftDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val type =
      req.letterType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in LETTER_TYPES) { "AI2027_LETTER_TYPE_INVALID" }
    val language = normalizeLanguage(req.languageCode)
    val content =
      req.content?.trim()?.ifEmpty { null }
        ?: (
          "Rule-based $type letter draft ($language) for patient ${req.patientId ?: "unassigned"}: " +
            "summarize diagnosis, treatment course, medications and follow-up plan. " +
            "Requires clinician review and approval before issue."
        )
    val saved =
      letterRepository.save(
        Ai2027ClinicalLetterDraft(
          hospitalId = hospitalId,
          patientId = req.patientId,
          letterType = type,
          languageCode = language,
          content = content,
          status = "DRAFT",
        ),
      )
    return Ai2027ClinicalLetterDraftDto.from(saved)
  }

  @Transactional
  fun updateLetterStatus(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID,
    req: Ai2027ClinicalLetterStatusRequest,
  ): Ai2027ClinicalLetterDraftDto {
    val status = requireStatus(req.status, LETTER_STATUSES, "AI2027_LETTER_STATUS_INVALID")
    val row =
      letterRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AI2027_LETTER_NOT_FOUND")
    req.content?.let { row.content = it.trim().ifEmpty { null } }
    val wasApproved = row.status == "APPROVED"
    if (status == "APPROVED") {
      row.approvedBy = req.approvedBy ?: actorId
      row.approvedAt = Instant.now()
    }
    row.status = status
    val saved = letterRepository.save(row)
    if (status == "APPROVED" && !wasApproved) {
      publish(
        eventType = "ai2027.letter_approved",
        entityType = "clinical_letter_draft",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "letterId" to saved.id,
            "patientId" to saved.patientId,
            "letterType" to saved.letterType,
            "languageCode" to saved.languageCode,
            "status" to saved.status,
            "location" to "AI_2027",
          ),
      )
    }
    return Ai2027ClinicalLetterDraftDto.from(saved)
  }

  // --- Patient engagement runs ----------------------------------------------
  @Transactional(readOnly = true)
  fun engagementRuns(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<Ai2027PatientEngagementRunDto> {
    val st = optionalStatus(status, ENGAGEMENT_STATUSES, "AI2027_ENGAGEMENT_STATUS_INVALID")
    return engagementRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { Ai2027PatientEngagementRunDto.from(it) }
  }

  @Transactional
  fun createEngagementRun(
    hospitalId: UUID,
    req: Ai2027PatientEngagementRunRequest,
  ): Ai2027PatientEngagementRunDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val campaign =
      req.campaignType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(campaign in CAMPAIGN_TYPES) { "AI2027_CAMPAIGN_TYPE_INVALID" }
    val channel =
      req.channel
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(channel in CHANNELS) { "AI2027_CHANNEL_INVALID" }
    val saved =
      engagementRepository.save(
        Ai2027PatientEngagementRun(
          hospitalId = hospitalId,
          patientId = req.patientId,
          campaignType = campaign,
          channel = channel,
          languageCode = normalizeLanguage(req.languageCode),
          status = "QUEUED",
          scheduledAt = req.scheduledAt,
        ),
      )
    return Ai2027PatientEngagementRunDto.from(saved)
  }

  @Transactional
  fun updateEngagementStatus(
    id: UUID,
    hospitalId: UUID,
    req: Ai2027PatientEngagementStatusRequest,
  ): Ai2027PatientEngagementRunDto {
    val status = requireStatus(req.status, ENGAGEMENT_STATUSES, "AI2027_ENGAGEMENT_STATUS_INVALID")
    val row =
      engagementRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AI2027_ENGAGEMENT_NOT_FOUND")
    req.scheduledAt?.let { row.scheduledAt = it }
    row.status = status
    return Ai2027PatientEngagementRunDto.from(engagementRepository.save(row))
  }

  // --- Trial matches --------------------------------------------------------
  @Transactional(readOnly = true)
  fun trialMatches(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<Ai2027TrialMatchDto> {
    val st = optionalStatus(status, TRIAL_STATUSES, "AI2027_TRIAL_STATUS_INVALID")
    return trialRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { Ai2027TrialMatchDto.from(it) }
  }

  @Transactional
  fun createTrialMatch(
    hospitalId: UUID,
    req: Ai2027TrialMatchRequest,
  ): Ai2027TrialMatchDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val code = req.trialCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "AI2027_TRIAL_CODE_INVALID" }
    val criteria = req.criteriaSummary?.trim()?.ifEmpty { null }
    val matchScore =
      req.matchScore
        ?: run {
          val lower = criteria?.lowercase().orEmpty()
          when {
            "excluded" in lower || "contraindicat" in lower -> BigDecimal("20.00")
            "eligible" in lower || "met" in lower -> BigDecimal("80.00")
            criteria == null -> BigDecimal("50.00")
            else -> BigDecimal("60.00")
          }
        }
    require(matchScore >= BigDecimal.ZERO && matchScore <= BigDecimal("100")) { "AI2027_MATCH_SCORE_INVALID" }
    val saved =
      trialRepository.save(
        Ai2027TrialMatch(
          hospitalId = hospitalId,
          patientId = req.patientId,
          trialCode = code,
          criteriaSummary = criteria,
          matchScore = matchScore,
          status = "SUGGESTED",
        ),
      )
    return Ai2027TrialMatchDto.from(saved)
  }

  @Transactional
  fun updateTrialStatus(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID,
    req: Ai2027TrialStatusRequest,
  ): Ai2027TrialMatchDto {
    val status = requireStatus(req.status, TRIAL_STATUSES, "AI2027_TRIAL_STATUS_INVALID")
    val row =
      trialRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AI2027_TRIAL_NOT_FOUND")
    if (status == "ENROLLED" || status == "REJECTED") {
      row.reviewedBy = req.reviewedBy ?: actorId
      row.reviewedAt = Instant.now()
    }
    row.status = status
    return Ai2027TrialMatchDto.from(trialRepository.save(row))
  }

  // --- Imaging AI routes ----------------------------------------------------
  @Transactional(readOnly = true)
  fun imagingRoutes(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<Ai2027ImagingAiRouteDto> {
    val st = optionalStatus(status, IMAGING_STATUSES, "AI2027_IMAGING_STATUS_INVALID")
    return imagingRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { Ai2027ImagingAiRouteDto.from(it) }
  }

  @Transactional
  fun createImagingRoute(
    hospitalId: UUID,
    req: Ai2027ImagingRouteRequest,
  ): Ai2027ImagingAiRouteDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val priority =
      req.priority
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(priority in IMAGING_PRIORITIES) { "AI2027_IMAGING_PRIORITY_INVALID" }
    val modelCode =
      req.modelCode
        ?.trim()
        ?.take(60)
        ?.ifEmpty { null }
        ?: when (priority) {
          "STAT" -> "AI2027-STAT-TRIAGE"
          "URGENT" -> "AI2027-URGENT-TRIAGE"
          else -> "AI2027-ROUTINE-TRIAGE"
        }
    val now = Instant.now()
    val saved =
      imagingRepository.save(
        Ai2027ImagingAiRoute(
          hospitalId = hospitalId,
          patientId = req.patientId,
          studyUid =
            req.studyUid
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          priority = priority,
          modelCode = modelCode,
          status = "QUEUED",
          routedAt = now,
        ),
      )
    return Ai2027ImagingAiRouteDto.from(saved)
  }

  @Transactional
  fun updateImagingStatus(
    id: UUID,
    hospitalId: UUID,
    req: Ai2027ImagingStatusRequest,
  ): Ai2027ImagingAiRouteDto {
    val status = requireStatus(req.status, IMAGING_STATUSES, "AI2027_IMAGING_STATUS_INVALID")
    val row =
      imagingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AI2027_IMAGING_NOT_FOUND")
    req.modelCode?.let { row.modelCode = it.trim().take(60).ifEmpty { null } }
    if (status == "ROUTED" || status == "REPORTED") {
      row.routedAt = req.routedAt ?: row.routedAt ?: Instant.now()
    } else if (req.routedAt != null) {
      row.routedAt = req.routedAt
    }
    row.status = status
    return Ai2027ImagingAiRouteDto.from(imagingRepository.save(row))
  }

  // --- Summary --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val ambient = ambientRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val queries = copilotRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val handovers = handoverRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val triage = triageRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val sepsis = sepsisRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val letters = letterRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val runs = engagementRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val trials = trialRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val routes = imagingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "ambientSessions" to ambient.size,
      "attestedSessions" to ambient.count { it.status == "ATTESTED" },
      "copilotQueries" to queries.size,
      "escalatedQueries" to queries.count { it.status == "ESCALATED" },
      "handoverDrafts" to handovers.count { it.status == "DRAFT" },
      "approvedHandovers" to handovers.count { it.status == "APPROVED" },
      "triageSuggestions" to triage.count { it.status == "SUGGESTED" },
      "sepsisComputed" to sepsis.count { it.status == "COMPUTED" },
      "sepsisEscalated" to sepsis.count { it.status == "ESCALATED" },
      "letterDrafts" to letters.count { it.status == "DRAFT" },
      "approvedLetters" to letters.count { it.status == "APPROVED" },
      "engagementQueued" to runs.count { it.status == "QUEUED" },
      "trialMatches" to trials.count { it.status == "SUGGESTED" },
      "imagingQueued" to routes.count { it.status == "QUEUED" },
    )
  }

  // --- Helpers --------------------------------------------------------------
  private fun requireStatus(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String {
    val status = value?.trim()?.uppercase().orEmpty()
    require(status in allowed) { code }
    return status
  }

  private fun optionalStatus(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String? {
    val status = value?.trim()?.uppercase()?.ifEmpty { null } ?: return null
    require(status in allowed) { code }
    return status
  }

  private fun normalizeLanguage(value: String?): String {
    val language = value?.trim()?.lowercase()?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "AI2027_LANGUAGE_INVALID" }
    return language
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("AI2027_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "AI2027_PATIENT_NOT_FOUND" }
    return patient
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "ai2027",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
