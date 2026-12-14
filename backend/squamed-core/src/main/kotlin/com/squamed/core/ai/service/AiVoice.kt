package com.squamed.core.ai.service

import com.squamed.core.ai.domain.VoiceCommand
import com.squamed.core.ai.repository.VoiceCommandRepository
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.util.UUID

data class VoiceCommandView(
  val id: UUID?,
  val transcript: String,
  val locale: String,
  val screen: String?,
  val intent: String,
  val confidence: BigDecimal,
  val riskClass: String,
  val status: String,
  val voiceApprovalAllowed: Boolean,
  val response: String?,
  val target: String?,
  val searchTerm: String?,
  val escalatedReason: String?,
  val actionDraftId: UUID?,
) {
  companion object {
    fun from(entity: VoiceCommand) =
      VoiceCommandView(
        entity.id,
        entity.transcript,
        entity.locale,
        entity.screen,
        entity.intent,
        entity.confidence,
        entity.riskClass,
        entity.status,
        entity.voiceApprovalAllowed,
        entity.response,
        entity.target,
        entity.searchTerm,
        entity.escalatedReason,
        entity.actionDraftId,
      )
  }
}

// 07.02: voice commands are parsed deterministically and gated by risk class. Low-risk navigation,
// search and task drafts may be approved by voice; clinical orders, discharge and financial actions
// are hard-excluded and require the approval UI (§8 rule 4).
@Service
class AiVoiceService(
  private val commandRepository: VoiceCommandRepository,
  private val actionService: AiActionService,
) {
  companion object {
    private val HIGH_RISK =
      listOf(
        "order",
        "prescribe",
        "medication",
        "medicine",
        "drug",
        "dawa",
        "दवा",
        "மருந்து",
        "discharge",
        "chutti",
        "छुट्टी",
        "வெளியேறு",
        "payment",
        "refund",
        "invoice",
        "collect cash",
        "discount",
        "பணம்",
      )

    // H3.1: one keyword table per language, so a Hindi or Tamil command parses without a model.
    private val PAGES =
      linkedMapOf(
        "laboratory" to listOf("laboratory", "lab", "प्रयोगशाला", "ஆய்வகம்"),
        "billing" to listOf("billing", "invoice screen", "बिल", "பில்லிங்"),
        "patients" to listOf("patients", "patient list", "मरीज़", "நோயாளி"),
        "appointments" to listOf("appointments", "schedule", "अपॉइंटमेंट", "சந்திப்பு"),
        "queue" to listOf("queue", "token", "कतार", "வரிசை"),
        "pharmacy" to listOf("pharmacy", "फार्मेसी", "மருந்தகம்"),
        "emergency" to listOf("emergency", "er", "आपातकाल", "அவசரம்"),
        "ipd" to listOf("ward", "ipd", "admissions", "वार्ड", "வார்டு"),
      )

    private val OPEN_WORDS = listOf("open", "go to", "show", "kholo", "खोलो", "திற", "காட்டு")
    private val SEARCH_WORDS = listOf("search", "find", "khojo", "खोजो", "தேடு")
    private val TASK_WORDS = listOf("create task", "new task", "remind", "task banao", "काम", "பணி")
    private val HELP_WORDS = listOf("help", "what can you do", "madad", "मदद", "உதவி")

    // H3.1: the spoken reply follows the language the command came in.
    private val REPLIES: Map<String, Map<String, String>> =
      mapOf(
        "en" to
          mapOf(
            "help" to "I can open screens, search patients and draft tasks. Clinical and financial actions need the approval UI.",
            "opening" to "Opening %s.",
            "alreadyThere" to "You are already on %s.",
            "searching" to "Searching for %s.",
            "taskDraft" to "Task draft ready. Say approve to create it.",
            "highRisk" to "This action is hard-excluded from voice approval. Use the approval UI.",
          ),
        "hi" to
          mapOf(
            "help" to "मैं स्क्रीन खोल सकता हूँ, मरीज़ खोज सकता हूँ और काम का मसौदा बना सकता हूँ। दवा, छुट्टी और भुगतान के लिए स्वीकृति स्क्रीन चाहिए।",
            "opening" to "%s खोल रहा हूँ।",
            "alreadyThere" to "आप %s पर पहले से हैं।",
            "searching" to "%s खोज रहा हूँ।",
            "taskDraft" to "काम का मसौदा तैयार है। बनाने के लिए स्वीकृति कहें।",
            "highRisk" to "यह काम आवाज़ से स्वीकृत नहीं हो सकता। स्वीकृति स्क्रीन का उपयोग करें।",
          ),
        "ta" to
          mapOf(
            "help" to "நான் திரைகளைத் திறக்கலாம், நோயாளிகளைத் தேடலாம், பணி வரைவு செய்யலாம். மருந்து, வெளியேற்றம், பணம் ஆகியவை ஒப்புதல் திரையில் மட்டுமே.",
            "opening" to "%s திறக்கிறேன்.",
            "alreadyThere" to "நீங்கள் ஏற்கனவே %s பக்கத்தில் உள்ளீர்கள்.",
            "searching" to "%s தேடுகிறேன்.",
            "taskDraft" to "பணி வரைவு தயார். உருவாக்க ஒப்புதல் என்று சொல்லுங்கள்.",
            "highRisk" to "இந்தச் செயலைக் குரலால் ஒப்புதல் செய்ய முடியாது. ஒப்புதல் திரையைப் பயன்படுத்துங்கள்.",
          ),
      )

    private fun say(
      locale: String,
      key: String,
      arg: String? = null,
    ): String {
      val language =
        if (locale.lowercase().startsWith("hi")) {
          "hi"
        } else if (locale.lowercase().startsWith("ta")) {
          "ta"
        } else {
          "en"
        }
      val template = REPLIES[language]?.get(key) ?: REPLIES.getValue("en").getValue(key)
      return if (arg == null) template else template.replace("%s", arg)
    }
  }

  @Transactional
  fun command(
    principal: SquamedPrincipal,
    hospitalId: UUID,
    transcript: String,
    locale: String,
    screen: String?,
    patientId: UUID?,
  ): VoiceCommandView {
    if (transcript.isBlank()) throw IllegalArgumentException("VOICE_TRANSCRIPT_REQUIRED")
    val text = transcript.trim()
    val normalized = text.lowercase()
    val row =
      VoiceCommand(
        hospitalId = hospitalId,
        userId = principal.userId,
        transcript = text.take(600),
        locale =
          locale
            .trim()
            .lowercase()
            .ifBlank { "en" }
            .take(10),
        screen = screen?.trim()?.lowercase()?.take(80),
        patientId = patientId,
        intent = "unrecognised",
      ).also { it.createdBy = principal.userId }

    when {
      HIGH_RISK.any { normalized.contains(it) } -> {
        row.intent = "high_risk_action"
        row.confidence = BigDecimal("0.95")
        row.riskClass = "HIGH"
        row.status = "PENDING_APPROVAL"
        row.voiceApprovalAllowed = false
        row.response = say(row.locale, "highRisk")
        row.escalatedReason = "high-risk category"
      }

      HELP_WORDS.any { normalized.contains(it) } -> {
        row.intent = "help"
        row.confidence = BigDecimal("0.99")
        row.riskClass = "LOW"
        row.status = "EXECUTED"
        row.voiceApprovalAllowed = true
        row.response = say(row.locale, "help")
      }

      OPEN_WORDS.any { normalized.contains(it) } -> {
        val target = PAGES.entries.firstOrNull { (_, words) -> words.any { normalized.contains(it) } }?.key
        if (target == null) {
          escalate(row, "no screen matched")
        } else {
          row.intent = "navigate"
          row.target = target
          row.confidence = BigDecimal("0.95")
          row.riskClass = "LOW"
          row.status = "EXECUTED"
          row.voiceApprovalAllowed = true
          row.response =
            if (row.screen == target) say(row.locale, "alreadyThere", target) else say(row.locale, "opening", target)
        }
      }

      SEARCH_WORDS.any { normalized.contains(it) } -> {
        val term = stripAny(normalized, SEARCH_WORDS)
        if (term.isBlank()) {
          escalate(row, "search term missing")
        } else {
          row.intent = "search"
          row.searchTerm = term.take(200)
          row.confidence = BigDecimal("0.92")
          row.riskClass = "LOW"
          row.status = "EXECUTED"
          row.voiceApprovalAllowed = true
          row.response = say(row.locale, "searching", term)
        }
      }

      TASK_WORDS.any { normalized.contains(it) } -> {
        val title = stripAny(text, TASK_WORDS)
        if (title.isBlank()) {
          escalate(row, "task title missing")
        } else {
          val draft =
            actionService.propose(
              principal,
              hospitalId,
              "create_task",
              mapOf("title" to title.take(200), "description" to "Created by voice command", "relatedType" to "VOICE"),
            )
          row.intent = "create_task"
          row.confidence = BigDecimal("0.92")
          row.riskClass = "LOW"
          row.status = "PENDING_APPROVAL"
          row.voiceApprovalAllowed = true
          row.response = say(row.locale, "taskDraft")
          row.actionDraftId = draft.id
        }
      }

      else -> {
        escalate(row, "intent not recognised")
      }
    }
    return VoiceCommandView.from(commandRepository.save(row))
  }

  @Transactional
  fun approveByVoice(
    id: UUID,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): VoiceCommandView {
    val command = find(id, hospitalId)
    if (command.status != "PENDING_APPROVAL") throw IllegalStateException("VOICE_COMMAND_NOT_PENDING")
    if (!command.voiceApprovalAllowed) throw AccessDeniedException("VOICE_HIGH_RISK_APPROVAL_FORBIDDEN")
    val draftId = command.actionDraftId ?: throw IllegalArgumentException("VOICE_ACTION_MISSING")
    val result = actionService.approve(draftId, principal, hospitalId)
    command.status = "EXECUTED"
    command.response = "Approved and executed (${result.resultRef ?: "done"})."
    command.updatedBy = principal.userId
    return VoiceCommandView.from(commandRepository.save(command))
  }

  @Transactional
  fun reject(
    id: UUID,
    principal: SquamedPrincipal,
    hospitalId: UUID,
    reason: String?,
  ): VoiceCommandView {
    val command = find(id, hospitalId)
    if (command.status != "PENDING_APPROVAL") throw IllegalStateException("VOICE_COMMAND_NOT_PENDING")
    command.actionDraftId?.let { actionService.reject(it, principal, hospitalId, reason) }
    command.status = "REJECTED"
    command.response = "Rejected."
    command.escalatedReason = reason?.trim()?.take(300)
    command.updatedBy = principal.userId
    return VoiceCommandView.from(commandRepository.save(command))
  }

  @Transactional(readOnly = true)
  fun list(hospitalId: UUID): List<VoiceCommandView> = commandRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map(VoiceCommandView::from)

  private fun escalate(
    row: VoiceCommand,
    reason: String,
  ) {
    row.intent = "unrecognised"
    row.confidence = BigDecimal("0.40")
    row.riskClass = "UNKNOWN"
    row.status = "ESCALATED"
    row.voiceApprovalAllowed = false
    row.response = "I did not catch that. Escalating to a human."
    row.escalatedReason = reason
  }

  private fun stripAny(
    text: String,
    words: List<String>,
  ): String {
    var result = text
    words.forEach { result = result.replace(it, " ", ignoreCase = true) }
    return result.replace(Regex("\\s+"), " ").trim().trim('.', ',', '!', '?')
  }

  private fun find(
    id: UUID,
    hospitalId: UUID,
  ): VoiceCommand = commandRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("VOICE_COMMAND_NOT_FOUND")
}
