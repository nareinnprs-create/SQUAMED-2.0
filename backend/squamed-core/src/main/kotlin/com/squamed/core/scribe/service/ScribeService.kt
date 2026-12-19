package com.squamed.core.scribe.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.consent.repository.ConsentRepository
import com.squamed.core.scribe.domain.DraftCorrection
import com.squamed.core.scribe.domain.ScribeSession
import com.squamed.core.scribe.repository.DraftCorrectionRepository
import com.squamed.core.scribe.repository.ScribeSessionRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class ScribeService(
  private val repository: ScribeSessionRepository,
  private val splitter: SegmentSplitter,
  private val generator: ScribeDraftGenerator,
  private val segmentCodec: SegmentJsonCodec,
  private val sttProvider: SpeechToTextProvider,
  private val consentRepository: ConsentRepository,
  private val correctionRepository: DraftCorrectionRepository,
  // H2.1: a signed draft is the clinical note the coder and the payer work from.
  private val clinicalNoteRepository: com.squamed.core.encounter.repository.ClinicalNoteRepository,
  // Audit item: the hospital AI kill switch / policy must gate scribe transcription and drafting too.
  private val aiGovernanceService: com.squamed.core.ai.service.AiGovernanceService,
) {
  private val logger = KotlinLogging.logger {}

  companion object {
    private val STAGES =
      linkedSetOf(
        "CREATED",
        "TRANSCRIBING",
        "TRANSCRIBED",
        "SPEAKERS_RESOLVED",
        "DRAFTED",
        "SIGNED",
      )
  }

  @Transactional(readOnly = true)
  fun list(hospitalId: UUID?): List<ScribeSession> = repository.findAllByOrderByCreatedAtDesc(hospitalId)

  @Transactional(readOnly = true)
  fun find(
    id: UUID,
    hospitalId: UUID?,
  ): ScribeSession {
    val session = repository.findById(id).orElseThrow { IllegalArgumentException("SCRIBE_SESSION_NOT_FOUND") }
    // 00.04 tenant sweep: session reads (full transcript) are gated on the row's hospital.
    requireSameHospital(hospitalId, session.hospitalId)
    return session
  }

  @Transactional
  fun create(
    patientId: UUID?,
    encounterId: UUID?,
    patientName: String?,
    chiefComplaint: String?,
    hospitalId: UUID?,
    consentId: UUID? = null,
    language: String = "en",
    template: String = "SOAP",
  ): ScribeSession {
    // 05.05: recording a patient conversation needs a granted treatment consent, recorded on the session.
    if (patientId != null) {
      val consent =
        consentId?.let { consentRepository.findById(it).orElse(null) }
          ?: throw IllegalArgumentException("SCRIBE_CONSENT_REQUIRED")
      if (consent.patientId != patientId || consent.status != "granted" || consent.purpose !in setOf("treatment", "data_sharing")) {
        throw IllegalArgumentException("SCRIBE_CONSENT_REQUIRED")
      }
      if (consent.expiresAt != null && consent.expiresAt!!.isBefore(Instant.now())) {
        throw IllegalArgumentException("SCRIBE_CONSENT_EXPIRED")
      }
    }
    val normalizedTemplate = template.trim().uppercase()
    if (normalizedTemplate !in setOf("SOAP", "REFERRAL", "DISCHARGE")) throw IllegalArgumentException("SCRIBE_TEMPLATE_INVALID")
    return repository.save(
      ScribeSession(
        hospitalId = hospitalId,
        patientId = patientId,
        encounterId = encounterId,
        patientName = patientName,
        chiefComplaint = chiefComplaint,
        stage = "CREATED",
        consentId = consentId,
        language =
          language
            .trim()
            .lowercase()
            .ifBlank { "en" }
            .take(10),
        template = normalizedTemplate,
      ),
    )
  }

  @Transactional
  fun setTemplate(
    id: UUID,
    hospitalId: UUID?,
    template: String,
  ): ScribeSession {
    val session = find(id, hospitalId)
    if (session.status == "SIGNED") throw IllegalStateException("SCRIBE_SESSION_SIGNED")
    val normalized = template.trim().uppercase()
    if (normalized !in setOf("SOAP", "REFERRAL", "DISCHARGE")) throw IllegalArgumentException("SCRIBE_TEMPLATE_INVALID")
    session.template = normalized
    return repository.save(session)
  }

  // E2: ambient scribe enhancement - pull vitals, medications and follow-up mentions out of the
  // transcript/draft into structured JSON so the clinician sees them without re-reading the note.
  @Transactional
  fun enhance(
    id: UUID,
    hospitalId: UUID?,
    actorId: UUID? = null,
  ): ScribeSession {
    val session = find(id, hospitalId)
    val text = listOfNotNull(session.draft, session.transcript).joinToString("\n").trim()
    if (text.isBlank()) throw IllegalArgumentException("SCRIBE_TRANSCRIPT_REQUIRED")
    val bp = Regex("""\b(\d{2,3}/\d{2,3})\s*(?:mmhg)?\b""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)
    val temp = Regex("""\b(?:temp|temperature)\s*[:=]?\s*(\d{2,3}(?:\.\d)?)""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)
    val pulse = Regex("""\b(?:pulse|hr|heart rate)\s*[:=]?\s*(\d{2,3})""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)
    val spo2 = Regex("""\b(?:spo2|o2 sat(?:uration)?|saturation)\s*[:=]?\s*(\d{2,3})\s*%?""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)
    val weight = Regex("""\bweight\s*[:=]?\s*(\d{1,3}(?:\.\d)?)\s*kg\b""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)
    val medications =
      text
        .lines()
        .map { it.trim() }
        .filter { line -> Regex("""\b\d+(?:\.\d+)?\s*(?:mg|mcg|ml|units?|tablet|capsule|inhaler|syrup)\b""", RegexOption.IGNORE_CASE).containsMatchIn(line) }
        .map { it.trimStart('-', '*', ' ') }
        .distinct()
        .take(20)
    val followUp =
      Regex("""follow[\s-]?up[^.\n]*""", RegexOption.IGNORE_CASE)
        .findAll(text)
        .map { it.value.trim() }
        .distinct()
        .take(5)
        .toList()
    val json =
      buildString {
        append("{\"bloodPressure\":${jsonString(bp)},\"temperatureC\":${jsonString(temp)},\"pulse\":${jsonString(pulse)},")
        append("\"spo2\":${jsonString(spo2)},\"weightKg\":${jsonString(weight)},")
        append("\"medications\":[${medications.joinToString(",") { jsonString(it) }}],")
        append("\"followUp\":[${followUp.joinToString(",") { jsonString(it) }}],")
        append("\"extractedAt\":${jsonString(Instant.now().toString())}}")
      }
    session.extractedData = json
    session.updatedBy = actorId
    return repository.save(session)
  }

  private fun jsonString(value: String?): String =
    if (value == null) {
      "null"
    } else {
      "\"" +
        value
          .replace("\\", "\\\\")
          .replace("\"", "\\\"")
          .replace("\n", "\\n")
          .replace("\r", "") +
        "\""
    }

  @Transactional
  fun startRecording(
    id: UUID,
    hospitalId: UUID?,
  ): ScribeSession {
    val session = find(id, hospitalId)
    requireStage(session, "CREATED", "TRANSCRIBING")
    session.recordingStartedAt = Instant.now()
    session.stage = "TRANSCRIBING"
    return repository.save(session)
  }

  @Transactional
  fun processAudio(
    id: UUID,
    hospitalId: UUID?,
    audioBytes: ByteArray,
    contentType: String?,
  ): ScribeSession {
    val session = find(id, hospitalId)
    if (session.stage !in setOf("CREATED", "TRANSCRIBING")) {
      requireStage(session, null, "TRANSCRIBED")
    }
    session.hospitalId?.let { aiGovernanceService.assertAllowed(it, "scribe") }
    session.stage = "TRANSCRIBING"
    val transcribed = sttProvider.transcribe(audioBytes, contentType, session.language)
    val text = transcribed.trim().ifEmpty { null }
    if (text != null) {
      applyTranscript(session, text, null)
    } else {
      session.stage = "TRANSCRIBED"
    }
    return repository.save(session)
  }

  @Transactional
  fun stopRecording(
    id: UUID,
    hospitalId: UUID?,
    transcriptText: String?,
    durationSeconds: Int?,
  ): ScribeSession {
    val session = find(id, hospitalId)
    session.durationSeconds = durationSeconds ?: 0
    val text = transcriptText?.trim()?.let { if (it.isEmpty()) null else it }
    if (text != null) {
      applyTranscript(session, text, null)
    } else {
      session.stage = "TRANSCRIBED"
    }
    return repository.save(session)
  }

  @Transactional
  fun setTranscript(
    id: UUID,
    hospitalId: UUID?,
    text: String,
    segments: List<ScribeSegment>?,
  ): ScribeSession {
    val session = find(id, hospitalId)
    applyTranscript(session, text.trim(), segments)
    return repository.save(session)
  }

  @Transactional
  fun generateDraft(
    id: UUID,
    hospitalId: UUID?,
  ): ScribeSession {
    val session = find(id, hospitalId)
    session.hospitalId?.let { aiGovernanceService.assertAllowed(it, "scribe") }
    requireStage(session, null, "DRAFTED")
    if (session.stage == "TRANSCRIBING") {
      session.stage = "TRANSCRIBED"
    }
    val segments =
      segmentCodec
        .decode(session.segmentsJson)
        .ifEmpty { splitter.split(session.transcript ?: "") }
    val draft = generator.generate(session, segments)
    session.draft = draft
    session.stage = "DRAFTED"
    return repository.save(session)
  }

  @Transactional
  fun updateDraft(
    id: UUID,
    hospitalId: UUID?,
    draft: String,
    actorId: UUID? = null,
  ): ScribeSession {
    val session = find(id, hospitalId)
    val previous = session.draft
    // 05.05: a clinician edit of the AI draft is eval data, not a silent overwrite.
    if (previous != null && previous != draft) {
      correctionRepository.save(
        DraftCorrection(
          hospitalId = session.hospitalId,
          sessionId = id,
          originalDraft = previous,
          editedDraft = draft,
          charsChanged = changedChars(previous, draft),
          changedSections = DraftDiff.changedSections(previous, draft).joinToString(",").ifEmpty { null },
          critical = DraftDiff.touchesClinicalMeasure(previous, draft),
        ).also { it.createdBy = actorId },
      )
    }
    session.draft = draft
    if (session.stage in setOf("CREATED", "TRANSCRIBED", "SPEAKERS_RESOLVED")) {
      session.stage = "DRAFTED"
    }
    return repository.save(session)
  }

  @Transactional(readOnly = true)
  fun corrections(
    id: UUID,
    hospitalId: UUID?,
  ): List<DraftCorrection> {
    val session = find(id, hospitalId)
    return correctionRepository.findBySessionIdOrderByCreatedAtDesc(session.id!!)
  }

  // Characters between the shared prefix and shared suffix: a cheap, explainable edit distance.
  private fun changedChars(
    before: String,
    after: String,
  ): Int {
    var prefix = 0
    while (prefix < before.length && prefix < after.length && before[prefix] == after[prefix]) prefix++
    var suffix = 0
    while (suffix < before.length - prefix && suffix < after.length - prefix &&
      before[before.length - 1 - suffix] == after[after.length - 1 - suffix]
    ) {
      suffix++
    }
    return maxOf(before.length - prefix - suffix, after.length - prefix - suffix, 0)
  }

  @Transactional
  fun sign(
    id: UUID,
    hospitalId: UUID?,
    actorId: UUID? = null,
  ): ScribeSession {
    val session = find(id, hospitalId)
    if (session.stage !in setOf("DRAFTED", "TRANSCRIBED", "SPEAKERS_RESOLVED")) {
      requireStage(session, null, "SIGNED")
    }
    if (session.draft.isNullOrBlank()) {
      throw IllegalArgumentException("SCRIBE_DRAFT_REQUIRED")
    }
    val now = Instant.now()
    session.status = "SIGNED"
    session.stage = "SIGNED"
    session.signedAt = now
    val saved = repository.save(session)
    // The draft becomes a signed narrative note on the encounter, so coding and the claim read it.
    val encounterId = session.encounterId
    val patientId = session.patientId
    if (encounterId != null && patientId != null) {
      val note =
        com.squamed.core.encounter.domain.ClinicalNote(
          encounterId = encounterId,
          patientId = patientId,
          noteType = "scribe",
          title = "AI scribe note",
          body = session.draft,
          isSigned = true,
          signedAt = now,
          signedBy = actorId,
          signatureMethod = "SCRIBE_SIGN",
        )
      clinicalNoteRepository.save(note.also { it.createdBy = actorId })
    }
    return saved
  }

  @Transactional
  fun delete(
    id: UUID,
    hospitalId: UUID?,
  ) {
    repository.delete(find(id, hospitalId))
  }

  @Transactional(readOnly = true)
  fun pipeline(): Map<String, Any?> =
    mapOf(
      "stages" to STAGES.toList(),
      "currentStage" to null,
      "sessions" to list(null).size,
    )

  private fun applyTranscript(
    session: ScribeSession,
    text: String,
    segments: List<ScribeSegment>?,
  ) {
    session.transcript = text
    val resolved = segments ?: splitter.split(text)
    if (resolved.isNotEmpty()) {
      session.segmentsJson = segmentCodec.encode(resolved)
      session.speakerMapJson =
        segmentCodec.encodeMaps(
          resolved.map { it.speaker }.distinct().map { speaker ->
            mapOf("speaker" to speaker, "segments" to resolved.count { it.speaker == speaker })
          },
        )
      session.stage = "SPEAKERS_RESOLVED"
    } else {
      session.stage = "TRANSCRIBED"
    }
  }

  private fun requireStage(
    session: ScribeSession,
    from: String?,
    to: String,
  ) {
    if (from != null && session.stage != from) {
      throw IllegalArgumentException("SCRIBE_INVALID_STAGE_TRANSITION from=${session.stage} expected=$from")
    }
    if (STAGES.indexOf(session.stage) > STAGES.indexOf(to)) {
      throw IllegalArgumentException("SCRIBE_STAGE_ALREADY_PASSED stage=${session.stage} target=$to")
    }
  }
}
