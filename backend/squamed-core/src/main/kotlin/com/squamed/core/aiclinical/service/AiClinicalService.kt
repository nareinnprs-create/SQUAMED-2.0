package com.squamed.core.aiclinical.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.ai.service.PromptRedactor
import com.squamed.core.aiclinical.api.AiClinicalSummaryView
import com.squamed.core.aiclinical.api.AuditEventView
import com.squamed.core.aiclinical.api.DraftApproveRequest
import com.squamed.core.aiclinical.api.DraftEditRequest
import com.squamed.core.aiclinical.api.DraftGenerateRequest
import com.squamed.core.aiclinical.api.DraftRejectRequest
import com.squamed.core.aiclinical.api.DraftView
import com.squamed.core.aiclinical.api.EvaluationCreateRequest
import com.squamed.core.aiclinical.api.EvaluationView
import com.squamed.core.aiclinical.domain.AiAuditEvent
import com.squamed.core.aiclinical.domain.AiEvaluation
import com.squamed.core.aiclinical.domain.ClinicalAiDraft
import com.squamed.core.aiclinical.repository.AiAuditEventRepository
import com.squamed.core.aiclinical.repository.AiEvaluationRepository
import com.squamed.core.aiclinical.repository.ClinicalAiDraftRepository
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

@Service
class AiClinicalService(
  private val draftRepository: ClinicalAiDraftRepository,
  private val evaluationRepository: AiEvaluationRepository,
  private val auditRepository: AiAuditEventRepository,
  private val redactor: PromptRedactor,
  private val objectMapper: ObjectMapper,
  private val eventPublisher: DomainEventPublisher,
) {
  @Transactional
  fun generateDraft(
    dto: DraftGenerateRequest,
    hospitalId: UUID,
    actorId: UUID,
  ): DraftView {
    val draftType =
      dto.draftType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("AICLINICAL_DRAFT_TYPE_REQUIRED")
    if (draftType !in DRAFT_TYPES) throw IllegalArgumentException("AICLINICAL_DRAFT_TYPE_INVALID")
    val patientId = dto.patientId ?: throw IllegalArgumentException("AICLINICAL_PATIENT_REQUIRED")

    val rawSource = dto.sourceText?.trim().orEmpty()
    val sourceRedaction = redactor.redact(rawSource)
    val redactedText = sourceRedaction.text.trim()
    val outputNode = objectMapper.valueToTree<JsonNode>(buildOutput(draftType, redactedText))
    val outputRedaction = redactNode(outputNode)
    val phiRedacted = sourceRedaction.redacted || outputRedaction.redacted

    val row =
      draftRepository.save(
        ClinicalAiDraft(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = dto.encounterId,
          draftType = draftType,
          status = "DRAFT",
          sourceText = if (rawSource.isBlank()) null else sourceRedaction.text,
          output = outputRedaction.node,
          modelName = MODEL_NAME,
          confidence = CONFIDENCE,
          phiRedacted = phiRedacted,
        ).also {
          it.createdBy = actorId
          it.updatedBy = actorId
        },
      )

    recordAudit(
      draftId = row.id,
      hospitalId = hospitalId,
      eventType = "GENERATED",
      actorId = actorId,
      modelName = MODEL_NAME,
      details =
        mapOf(
          "draftType" to draftType,
          "confidence" to CONFIDENCE,
          "phiRedacted" to phiRedacted,
        ),
    )
    if (sourceRedaction.redacted || outputRedaction.redacted) {
      recordAudit(
        draftId = row.id,
        hospitalId = hospitalId,
        eventType = "REDACTED",
        actorId = actorId,
        modelName = MODEL_NAME,
        details =
          mapOf(
            "sourceHits" to sourceRedaction.hits,
            "outputHits" to outputRedaction.hits,
          ),
      )
    }
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "aiclinical.draft_generated",
        occurredAt = Instant.now(),
        source = "ai-clinical-service",
        entityType = "clinical_ai_draft",
        entityId = row.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "draftType" to draftType,
            "location" to "AI",
            "patientId" to patientId.toString(),
            "modelName" to MODEL_NAME,
            "phiRedacted" to phiRedacted,
          ),
      ),
    )
    return DraftView.from(row)
  }

  @Transactional(readOnly = true)
  fun listDrafts(
    draftType: String?,
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<DraftView> {
    val normalizedType = draftType?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedType != null && normalizedType !in DRAFT_TYPES) {
      throw IllegalArgumentException("AICLINICAL_DRAFT_TYPE_INVALID")
    }
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in DRAFT_STATUSES) {
      throw IllegalArgumentException("AICLINICAL_STATUS_INVALID")
    }
    return draftRepository.search(hospitalId, normalizedType, normalizedStatus, patientId).map { DraftView.from(it) }
  }

  @Transactional(readOnly = true)
  fun getDraft(
    id: UUID,
    hospitalId: UUID?,
  ): DraftView = DraftView.from(findDraft(id, hospitalId))

  @Transactional
  fun editDraft(
    id: UUID,
    dto: DraftEditRequest,
    actorId: UUID,
    hospitalId: UUID?,
  ): DraftView {
    val row = findDraft(id, hospitalId)
    var outputRedacted = false
    var outputHits = 0
    dto.output?.let { node ->
      val redaction = redactNode(node)
      row.output = redaction.node
      outputRedacted = redaction.redacted
      outputHits = redaction.hits
      if (redaction.redacted) row.phiRedacted = true
    }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    draftRepository.save(row)
    recordAudit(
      draftId = row.id,
      hospitalId = row.hospitalId,
      eventType = "EDITED",
      actorId = actorId,
      modelName = row.modelName,
      details =
        mapOf(
          "outputUpdated" to (dto.output != null),
          "notesUpdated" to (dto.notes != null),
        ),
    )
    if (outputRedacted) {
      recordAudit(
        draftId = row.id,
        hospitalId = row.hospitalId,
        eventType = "REDACTED",
        actorId = actorId,
        modelName = row.modelName,
        details = mapOf("outputHits" to outputHits),
      )
    }
    return DraftView.from(row)
  }

  @Transactional
  fun approveDraft(
    id: UUID,
    dto: DraftApproveRequest,
    actorId: UUID,
    hospitalId: UUID?,
  ): DraftView {
    val row = findDraft(id, hospitalId)
    row.status = "APPROVED"
    row.humanReviewedBy = actorId
    row.reviewedAt = Instant.now()
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    draftRepository.save(row)
    recordAudit(
      draftId = row.id,
      hospitalId = row.hospitalId,
      eventType = "APPROVED",
      actorId = actorId,
      modelName = row.modelName,
      details = mapOf("notes" to row.notes),
    )
    return DraftView.from(row)
  }

  @Transactional
  fun rejectDraft(
    id: UUID,
    dto: DraftRejectRequest,
    actorId: UUID,
    hospitalId: UUID?,
  ): DraftView {
    val row = findDraft(id, hospitalId)
    val reason = (dto.reason ?: dto.notes)?.trim()?.ifEmpty { null }
    row.status = "REJECTED"
    if (reason != null) row.notes = reason
    row.updatedBy = actorId
    draftRepository.save(row)
    recordAudit(
      draftId = row.id,
      hospitalId = row.hospitalId,
      eventType = "REJECTED",
      actorId = actorId,
      modelName = row.modelName,
      details = mapOf("reason" to reason),
    )
    return DraftView.from(row)
  }

  @Transactional(readOnly = true)
  fun listEvaluations(hospitalId: UUID?): List<EvaluationView> = evaluationRepository.search(hospitalId).map { EvaluationView.from(it) }

  @Transactional
  fun createEvaluation(
    dto: EvaluationCreateRequest,
    hospitalId: UUID,
  ): EvaluationView {
    val modelName =
      dto.modelName
        ?.trim()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("AICLINICAL_EVALUATION_MODEL_REQUIRED")
    val taskType =
      dto.taskType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("AICLINICAL_EVALUATION_TASK_REQUIRED")
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "REVIEW"
    if (status !in EVALUATION_STATUSES) throw IllegalArgumentException("AICLINICAL_EVALUATION_STATUS_INVALID")
    listOfNotNull(
      dto.accuracy,
      dto.precisionScore,
      dto.recallScore,
      dto.f1Score,
    ).forEach { score ->
      if (score < 0.0 || score > 100.0) throw IllegalArgumentException("AICLINICAL_EVALUATION_SCORE_INVALID")
    }
    dto.sampleSize?.let { if (it < 0) throw IllegalArgumentException("AICLINICAL_EVALUATION_SAMPLE_SIZE_INVALID") }

    val row =
      evaluationRepository.save(
        AiEvaluation(
          hospitalId = hospitalId,
          modelName = modelName,
          taskType = taskType,
          datasetReference = dto.datasetReference?.trim()?.ifEmpty { null },
          accuracy = dto.accuracy,
          precisionScore = dto.precisionScore,
          recallScore = dto.recallScore,
          f1Score = dto.f1Score,
          sampleSize = dto.sampleSize,
          evaluatedAt = Instant.now(),
          status = status,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ),
      )
    return EvaluationView.from(row)
  }

  @Transactional(readOnly = true)
  fun listAuditEvents(
    draftId: UUID?,
    eventType: String?,
    hospitalId: UUID?,
  ): List<AuditEventView> {
    val normalizedType = eventType?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedType != null && normalizedType !in AUDIT_EVENT_TYPES) {
      throw IllegalArgumentException("AICLINICAL_AUDIT_EVENT_TYPE_INVALID")
    }
    return auditRepository.search(hospitalId, draftId, normalizedType).map { AuditEventView.from(it) }
  }

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): AiClinicalSummaryView {
    val drafts = draftRepository.search(hospitalId, null, null, null)
    val counts = DRAFT_STATUSES.associateWith { status -> drafts.count { it.status == status }.toLong() }
    val totalDrafts = drafts.size.toLong()
    val approved = counts["APPROVED"] ?: 0L
    val approvedRate =
      if (totalDrafts == 0L) {
        0.0
      } else {
        BigDecimal
          .valueOf(approved.toDouble() / totalDrafts.toDouble())
          .setScale(4, RoundingMode.HALF_UP)
          .toDouble()
      }
    val evaluations = evaluationRepository.search(hospitalId)
    return AiClinicalSummaryView(
      totalDrafts = totalDrafts,
      draftsByStatus = counts,
      approvedRate = approvedRate,
      totalEvaluations = evaluations.size.toLong(),
      evaluationsPassCount = evaluations.count { it.status == "PASS" }.toLong(),
      auditEvents = auditRepository.search(hospitalId, null, null).size.toLong(),
    )
  }

  private fun findDraft(
    id: UUID,
    hospitalId: UUID?,
  ): ClinicalAiDraft {
    val row = draftRepository.findById(id).orElseThrow { IllegalArgumentException("AICLINICAL_DRAFT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    return row
  }

  private fun recordAudit(
    draftId: UUID?,
    hospitalId: UUID,
    eventType: String,
    actorId: UUID?,
    modelName: String?,
    details: Map<String, Any?>,
  ) {
    auditRepository.save(
      AiAuditEvent(
        hospitalId = hospitalId,
        draftId = draftId,
        eventType = eventType,
        actorId = actorId,
        modelName = modelName,
        details = objectMapper.valueToTree(details),
        occurredAt = Instant.now(),
      ),
    )
  }

  private data class NodeRedaction(
    val node: JsonNode,
    val redacted: Boolean,
    val hits: Int,
  )

  private fun redactNode(node: JsonNode): NodeRedaction {
    val raw = objectMapper.writeValueAsString(node)
    val result = redactor.redact(raw)
    val sanitized = if (result.redacted) objectMapper.readTree(result.text) else node
    return NodeRedaction(sanitized, result.redacted, result.hits)
  }

  private fun buildOutput(
    draftType: String,
    text: String,
  ): Map<String, Any?> {
    val snippet = collapse(text)
    return when (draftType) {
      "AMBIENT_NOTE" -> {
        mapOf(
          "subjective" to if (snippet.isNotBlank()) "Patient-reported history: ${snippet.take(500)}" else "No source text provided.",
          "objective" to "Objective findings pending clinician review.",
          "assessment" to "Assessment to be confirmed by the reviewing clinician.",
          "plan" to "Management plan to be finalised by the reviewing clinician.",
          "disclaimer" to DISCLAIMER,
        )
      }

      "DISCHARGE_SUMMARY" -> {
        mapOf(
          "diagnosis" to if (snippet.isNotBlank()) "Working diagnosis from documented notes: ${snippet.take(240)}" else "Diagnosis to be confirmed.",
          "course" to
            if (snippet.isNotBlank()) {
              "Hospital course summarised from ${text.length} characters of redacted clinical text."
            } else {
              "No hospital course documented."
            },
          "medications" to "Reconcile and continue medications as ordered by the treating clinician.",
          "followUp" to "Outpatient review within 7 days or earlier if symptoms worsen.",
          "disclaimer" to DISCLAIMER,
        )
      }

      "CLAIM_SCRUB" -> {
        claimScrub(snippet)
      }

      "PRIOR_AUTH" -> {
        mapOf(
          "clinicalSummary" to if (snippet.isNotBlank()) snippet.take(600) else "No source text provided.",
          "justification" to "Medical necessity justification to be completed by the treating clinician from the documented findings.",
          "documents" to listOf("Clinical notes", "Diagnostic reports", "Treatment plan"),
          "disclaimer" to DISCLAIMER,
        )
      }

      "REFERRAL" -> {
        mapOf(
          "reason" to
            if (snippet.isNotBlank()) {
              "Referral based on documented clinical findings: ${snippet.take(
                240,
              )}"
            } else {
              "Referral reason to be confirmed by the treating clinician."
            },
          "summary" to if (snippet.isNotBlank()) snippet.take(600) else "No source text provided.",
          "urgency" to if (URGENT_PATTERN.containsMatchIn(text)) "URGENT" else "ROUTINE",
          "disclaimer" to DISCLAIMER,
        )
      }

      else -> {
        throw IllegalArgumentException("AICLINICAL_DRAFT_TYPE_INVALID")
      }
    }
  }

  private fun claimScrub(text: String): Map<String, Any?> {
    val lower = text.lowercase()
    val issues = mutableListOf<String>()
    if (text.isBlank()) issues.add("No clinical source text provided for claim scrub.")
    if (lower.isNotBlank() && !lower.contains("diagnos")) issues.add("Diagnosis documentation not evidenced in source text.")
    if (lower.isNotBlank() && !lower.contains("medic")) issues.add("Medication details not documented in source text.")
    if (lower.isNotBlank() && !lower.contains("discharge")) issues.add("Discharge summary reference not found in source text.")
    if (issues.isEmpty()) issues.add("No documentation gaps detected by rules engine.")
    val suggestions =
      buildList {
        if (text.isBlank()) add("Provide clinical notes before scrubbing the claim.")
        add("Attach supporting clinical documentation before submission.")
        add("Verify diagnosis and procedure codes against the medical record.")
      }
    return mapOf(
      "issues" to issues,
      "suggestions" to suggestions,
      "disclaimer" to DISCLAIMER,
    )
  }

  private fun collapse(text: String): String = text.replace(Regex("\\s+"), " ").trim()

  companion object {
    const val MODEL_NAME = "rules-engine-v1"
    const val CONFIDENCE = 0.7
    const val DISCLAIMER = "AI-generated draft for clinician review only; not a substitute for clinical judgement."
    val DRAFT_TYPES = setOf("AMBIENT_NOTE", "DISCHARGE_SUMMARY", "CLAIM_SCRUB", "PRIOR_AUTH", "REFERRAL")
    val DRAFT_STATUSES = setOf("DRAFT", "PENDING_REVIEW", "APPROVED", "REJECTED")
    val EVALUATION_STATUSES = setOf("PASS", "FAIL", "REVIEW")
    val AUDIT_EVENT_TYPES = setOf("GENERATED", "EDITED", "APPROVED", "REJECTED", "REDACTED")
    private val URGENT_PATTERN = Regex("\\b(emergency|urgent|stat|critical)\\b", RegexOption.IGNORE_CASE)
  }
}
