package com.squamed.core.ai.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.ai.domain.AiForecastInsight
import com.squamed.core.ai.domain.AiOutputRecord
import com.squamed.core.ai.domain.BedOccupancyForecast
import com.squamed.core.ai.domain.DenialPrediction
import com.squamed.core.ai.domain.HitlApproval
import com.squamed.core.ai.domain.InventoryForecast
import com.squamed.core.ai.domain.NoShowPrediction
import com.squamed.core.ai.repository.AiForecastInsightRepository
import com.squamed.core.ai.repository.AiOutputRecordRepository
import com.squamed.core.ai.repository.BedOccupancyForecastRepository
import com.squamed.core.ai.repository.DenialPredictionRepository
import com.squamed.core.ai.repository.HitlApprovalRepository
import com.squamed.core.ai.repository.InventoryForecastRepository
import com.squamed.core.ai.repository.ModelConfigRepository
import com.squamed.core.ai.repository.NoShowPredictionRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.emergency.repository.EmergencyRegistrationRepository
import com.squamed.core.emergency.repository.TriageAssessmentRepository
import com.squamed.core.encounter.domain.Diagnosis
import com.squamed.core.encounter.domain.Prescription
import com.squamed.core.encounter.repository.DiagnosisRepository
import com.squamed.core.encounter.repository.EncounterRepository
import com.squamed.core.encounter.repository.PrescriptionRepository
import com.squamed.core.encounter.repository.VitalSignRepository
import com.squamed.core.hospitalconfig.repository.BedRepository
import com.squamed.core.insurance.domain.Claim
import com.squamed.core.insurance.domain.ClaimScrubRun
import com.squamed.core.insurance.domain.InsurancePolicy
import com.squamed.core.insurance.domain.Preauth
import com.squamed.core.insurance.repository.ClaimLineRepository
import com.squamed.core.insurance.repository.ClaimRepository
import com.squamed.core.insurance.repository.ClaimScrubRunRepository
import com.squamed.core.insurance.repository.InsurancePolicyRepository
import com.squamed.core.insurance.repository.PayerRepository
import com.squamed.core.insurance.repository.PreauthRepository
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.ipd.repository.DischargeSummaryRepository
import com.squamed.core.patient.repository.PatientDocumentRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.pharmacy.repository.DispensationRepository
import com.squamed.core.pharmacy.repository.PharmacyStockRepository
import com.squamed.core.scheduling.repository.AppointmentRepository
import com.squamed.core.surgery.repository.OtRoomRepository
import com.squamed.core.surgery.repository.SurgeryScheduleRepository
import com.squamed.core.task.api.TaskCreateDto
import com.squamed.core.task.api.TaskLinkDto
import com.squamed.core.task.service.TaskService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.min

data class AiOutputView(
  val id: UUID?,
  val hospitalId: UUID,
  val outputType: String,
  val sourceType: String?,
  val sourceId: UUID?,
  val patientId: UUID?,
  val encounterId: UUID?,
  val admissionId: UUID?,
  val modelKey: String,
  val modelVersion: String,
  val promptVersion: String,
  val provider: String,
  val language: String,
  val riskClass: String,
  val confidence: BigDecimal?,
  val inputSummary: String?,
  val outputText: String?,
  val structured: JsonNode?,
  val humanReviewStatus: String,
  val reviewedBy: UUID?,
  val reviewedAt: Instant?,
  val reviewNotes: String?,
  val taskId: UUID?,
  val worklist: String?,
  val worklistStatus: String?,
  val linkedAt: Instant?,
  val approvalId: UUID?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(
      entity: AiOutputRecord,
      objectMapper: ObjectMapper,
    ): AiOutputView =
      AiOutputView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        outputType = entity.outputType,
        sourceType = entity.sourceType,
        sourceId = entity.sourceId,
        patientId = entity.patientId,
        encounterId = entity.encounterId,
        admissionId = entity.admissionId,
        modelKey = entity.modelKey,
        modelVersion = entity.modelVersion,
        promptVersion = entity.promptVersion,
        provider = entity.provider,
        language = entity.language,
        riskClass = entity.riskClass,
        confidence = entity.confidence,
        inputSummary = entity.inputSummary,
        outputText = entity.outputText,
        structured = entity.structuredJson?.let { runCatching { objectMapper.readTree(it) }.getOrNull() },
        humanReviewStatus = entity.humanReviewStatus,
        reviewedBy = entity.reviewedBy,
        reviewedAt = entity.reviewedAt,
        reviewNotes = entity.reviewNotes,
        taskId = entity.taskId,
        worklist = entity.worklist,
        worklistStatus = entity.worklistStatus,
        linkedAt = entity.linkedAt,
        approvalId = entity.approvalId,
        createdAt = entity.createdAt,
      )
  }
}

data class PickerOption(
  val id: UUID,
  val label: String,
  val detail: String? = null,
)

data class EdTriageSuggestionView(
  val output: AiOutputView,
  val registrationId: UUID,
  val patientId: UUID,
  val patientName: String?,
  val suggestedEsi: Int,
  val currentEsi: Int?,
  val deteriorationRisk: String,
  val deteriorationScore: Int,
  val confidence: BigDecimal,
  val factors: List<String>,
  val recommendations: List<String>,
  val missingData: List<String>,
  val localizedSummary: String,
)

data class DischargeSummaryDraftView(
  val output: AiOutputView,
  val admissionId: UUID,
  val patientId: UUID,
  val patientName: String?,
  val language: String,
  val languageName: String,
  val summaryText: String,
  val sections: Map<String, String>,
)

data class ScrubFinding(
  val code: String,
  val severity: String,
  val message: String,
  val preventionHook: String,
)

data class ClaimScrubView(
  val output: AiOutputView,
  val claimId: UUID,
  val invoiceId: UUID?,
  val claimNumber: String,
  val score: Int,
  val riskScore: Int,
  val riskBand: String,
  val readyToSubmit: Boolean,
  val findings: List<ScrubFinding>,
  val preventionActions: List<String>,
  val confidence: BigDecimal,
)

data class PriorAuthCheckView(
  val output: AiOutputView,
  val preauthId: UUID,
  val patientId: UUID,
  val patientName: String?,
  val readinessScore: Int,
  val status: String,
  val requiredDocuments: List<String>,
  val providedDocuments: List<String>,
  val missingDocuments: List<String>,
  val warnings: List<String>,
  val suggestions: List<String>,
  val confidence: BigDecimal,
)

data class ForecastInsightView(
  val id: UUID?,
  val forecastType: String,
  val horizonHours: Int,
  val generatedAt: Instant,
  val summary: String,
  val explanation: List<String>,
  val confidence: BigDecimal,
  val metrics: JsonNode?,
  val basis: List<String>,
  val modelVersion: String,
  val promptVersion: String,
)

data class WorkflowTaskLinkInput(
  val title: String? = null,
  val description: String? = null,
  val assigneeId: UUID? = null,
  val priority: String? = null,
  val dueAt: Instant? = null,
)

@Service
class AiWorkflowService(
  private val outputRepository: AiOutputRecordRepository,
  private val forecastInsightRepository: AiForecastInsightRepository,
  private val governanceService: AiGovernanceService,
  private val redactor: PromptRedactor,
  private val objectMapper: ObjectMapper,
  private val modelConfigRepository: ModelConfigRepository,
  private val aiModelRouter: AiModelRouter,
  private val taskService: TaskService,
  private val hitlApprovalRepository: HitlApprovalRepository,
  private val emergencyRepository: EmergencyRegistrationRepository,
  private val triageAssessmentRepository: TriageAssessmentRepository,
  private val vitalSignRepository: VitalSignRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val admissionRepository: AdmissionRepository,
  private val dischargeSummaryRepository: DischargeSummaryRepository,
  private val prescriptionRepository: PrescriptionRepository,
  private val diagnosisRepository: DiagnosisRepository,
  private val encounterRepository: EncounterRepository,
  private val claimRepository: ClaimRepository,
  private val claimLineRepository: ClaimLineRepository,
  private val claimScrubRunRepository: ClaimScrubRunRepository,
  private val denialPredictionRepository: DenialPredictionRepository,
  private val preauthRepository: PreauthRepository,
  private val insurancePolicyRepository: InsurancePolicyRepository,
  private val payerRepository: PayerRepository,
  private val patientDocumentRepository: PatientDocumentRepository,
  private val invoiceRepository: InvoiceRepository,
  private val appointmentRepository: AppointmentRepository,
  private val bedRepository: BedRepository,
  private val otRoomRepository: OtRoomRepository,
  private val surgeryScheduleRepository: SurgeryScheduleRepository,
  private val pharmacyStockRepository: PharmacyStockRepository,
  private val dispensationRepository: DispensationRepository,
  private val bedForecastRepository: BedOccupancyForecastRepository,
  private val inventoryForecastRepository: InventoryForecastRepository,
  private val noShowPredictionRepository: NoShowPredictionRepository,
) {
  private val logger = KotlinLogging.logger {}

  private data class LlmResult(
    val text: String,
    val modelKey: String,
    val modelVersion: String,
    val provider: String,
  )

  companion object {
    private val IST: ZoneId = ZoneId.of("Asia/Kolkata")
    private val RISK_ORDER = mapOf("LOW" to 0, "MEDIUM" to 1, "HIGH" to 2, "CRITICAL" to 3)
  }

  // ---------------------------------------------------------------------------
  // 1. ED triage / deterioration suggestion
  // ---------------------------------------------------------------------------
  @Transactional
  fun edTriageSuggestion(
    hospitalId: UUID,
    registrationId: UUID,
    locale: String?,
    actorId: UUID?,
  ): EdTriageSuggestionView {
    governanceService.assertAllowed(hospitalId, "chat")
    val registration =
      emergencyRepository.findById(registrationId).orElse(null)
        ?: throw IllegalArgumentException("AI_ED_REGISTRATION_NOT_FOUND")
    if (registration.hospitalId != hospitalId) throw IllegalArgumentException("AI_ED_REGISTRATION_NOT_FOUND")
    val patient = patientRecordRepository.findById(registration.patientId).orElse(null)
    val patientName = patient?.let { "${it.firstName} ${it.lastName}".trim() }
    val age = patient?.ageYears ?: patient?.dateOfBirth?.let { Period.between(it, LocalDate.now(IST)).years }
    val vitals = vitalSignRepository.findTopByPatientIdOrderByRecordedAtDesc(registration.patientId)
    val complaint = registration.presentingComplaint.orEmpty().lowercase()
    val factors = mutableListOf<String>()
    val missing = mutableListOf<String>()
    var score = 0

    fun flag(
      points: Int,
      text: String,
    ) {
      if (points != 0) {
        score += points
        factors += text
      }
    }

    if (vitals == null) {
      missing += "vital signs"
    } else {
      val spo2 = vitals.spo2Percent
      when {
        spo2 == null -> missing += "SpO2"
        spo2 < 90 -> flag(5, "SpO2 $spo2% (<90%)")
        spo2 <= 93 -> flag(3, "SpO2 $spo2% (90-93%)")
        spo2 <= 95 -> flag(1, "SpO2 $spo2% (94-95%)")
      }
      val rr = vitals.respiratoryRate
      when {
        rr == null -> missing += "respiratory rate"
        rr > 30 -> flag(4, "respiratory rate $rr/min (>30)")
        rr >= 25 -> flag(2, "respiratory rate $rr/min (25-30)")
        rr < 8 -> flag(5, "respiratory rate $rr/min (<8)")
      }
      val hr = vitals.heartRate
      when {
        hr == null -> missing += "heart rate"
        hr > 130 -> flag(4, "heart rate $hr/min (>130)")
        hr >= 111 -> flag(2, "heart rate $hr/min (111-130)")
        hr < 50 -> flag(3, "heart rate $hr/min (<50)")
      }
      val sbp = vitals.bloodPressureSystolic
      when {
        sbp == null -> missing += "blood pressure"
        sbp < 90 -> flag(4, "systolic BP $sbp mmHg (<90)")
        sbp < 100 -> flag(2, "systolic BP $sbp mmHg (<100)")
        sbp > 180 -> flag(2, "systolic BP $sbp mmHg (>180)")
      }
      val temp = vitals.temperatureC
      when {
        temp == null -> missing += "temperature"
        temp > BigDecimal("39.5") -> flag(2, "temperature ${temp}C (>39.5)")
        temp < BigDecimal("35.0") -> flag(3, "temperature ${temp}C (<35.0)")
      }
    }
    if (complaint.isBlank()) missing += "presenting complaint"
    if (age != null && (age >= 65 || age <= 5)) flag(1, "age $age years (extremes of age)")
    val redFlagWords =
      mapOf(
        "chest pain" to 2,
        "breathless" to 2,
        "shortness of breath" to 2,
        "unconscious" to 3,
        "not breathing" to 3,
        "seizure" to 3,
        "bleeding" to 3,
        "stroke" to 3,
        "poison" to 3,
        "snake bite" to 3,
        "fever" to 1,
        "dengue" to 1,
        "malaria" to 1,
      )
    redFlagWords.forEach { (word, points) ->
      if (complaint.contains(word)) flag(points, "complaint mentions '$word'")
    }

    val criticalComplaint =
      listOf("arrest", "unconscious", "not breathing", "no pulse").any { complaint.contains(it) }
    val severeComplaint =
      listOf("chest pain", "breathless", "shortness of breath", "stroke", "seizure", "bleeding", "snake bite", "poison")
        .any { complaint.contains(it) }
    val spo2 = vitals?.spo2Percent
    val sbp = vitals?.bloodPressureSystolic
    val rr = vitals?.respiratoryRate
    val suggestedEsi =
      when {
        criticalComplaint || score >= 12 || (spo2 != null && spo2 < 90) || (sbp != null && sbp < 90) || (rr != null && rr > 30) -> 1
        score >= 8 || severeComplaint -> 2
        score >= 4 -> 3
        score >= 1 -> 4
        else -> 4
      }
    val risk =
      when {
        suggestedEsi == 1 -> "CRITICAL"
        suggestedEsi == 2 || score >= 8 -> "HIGH"
        suggestedEsi == 3 || score >= 4 -> "MEDIUM"
        else -> "LOW"
      }
    val presentVitals =
      listOfNotNull(vitals?.spo2Percent, vitals?.respiratoryRate, vitals?.heartRate, vitals?.bloodPressureSystolic, vitals?.temperatureC).size
    val confidence =
      (0.58 + 0.035 * presentVitals + (if (complaint.isNotBlank()) 0.06 else 0.0) - (if (age == null) 0.03 else 0.0))
        .coerceIn(0.5, 0.94)
        .let { BigDecimal.valueOf(it).setScale(2, RoundingMode.HALF_UP) }
    val recommendations =
      when (suggestedEsi) {
        1 -> listOf("Immediate resuscitation bay and senior ED clinician", "Start monitoring, IV access and emergency workup", "Inform on-call physician / ICU")
        2 -> listOf("See within 10 minutes", "Recheck vitals and start focused workup", "Escalate if any deterioration")
        3 -> listOf("See within 30 minutes", "Recheck vitals after initial assessment")
        4 -> listOf("Routine ED review", "Reassess if symptoms worsen")
        else -> listOf("Routine care")
      } + listOf("Final ESI and disposition remain the treating clinician's decision")
    val labels = IndianLanguages.labels(locale)
    val localizedSummary =
      "ED triage suggestion: ESI $suggestedEsi, deterioration risk $risk (score $score). " +
        "Factors: ${factors.joinToString("; ").ifBlank { "no abnormal vitals or red-flag complaints recorded" }}. " +
        labels.getValue("disclaimer")
    val structured =
      mapOf(
        "suggestedEsi" to suggestedEsi,
        "deteriorationRisk" to risk,
        "deteriorationScore" to score,
        "factors" to factors,
        "recommendations" to recommendations,
        "missingData" to missing,
        "redFlags" to factors.filter { it.contains("complaint mentions") || it.contains("SpO2") || it.contains("BP") },
      )
    val vitalsSummary =
      vitals?.let {
        "HR ${it.heartRate}, RR ${it.respiratoryRate}, BP ${it.bloodPressureSystolic}/${it.bloodPressureDiastolic}, " +
          "SpO2 ${it.spo2Percent}, T ${it.temperatureC}"
      } ?: "none"
    val inputSummary =
      "ED registration ${registration.id} ESI triage: complaint=${registration.presentingComplaint ?: "-"}; vitals=$vitalsSummary"
    val output =
      saveOutput(
        hospitalId = hospitalId,
        outputType = "ED_TRIAGE",
        sourceType = "EMERGENCY_REGISTRATION",
        sourceId = registration.id,
        patientId = registration.patientId,
        encounterId = null,
        admissionId = null,
        modelKey = "in-ed-triage-rules",
        modelVersion = "1.0",
        promptVersion = IndianPromptTemplates.ED_TRIAGE_PROMPT_VERSION,
        provider = "ECHO",
        language = IndianLanguages.normalize(locale),
        riskClass = risk,
        confidence = confidence,
        inputSummary = inputSummary,
        redactedInput = redactor.redact(inputSummary).text,
        outputText = localizedSummary,
        structured = structured,
        actorId = actorId,
      )
    return EdTriageSuggestionView(
      output = AiOutputView.from(output, objectMapper),
      registrationId = registration.id!!,
      patientId = registration.patientId,
      patientName = patientName,
      suggestedEsi = suggestedEsi,
      currentEsi = registration.triageEsi ?: triageAssessmentRepository.findByRegistrationId(registration.id!!).maxByOrNull { it.assessedAt }?.esiLevel,
      deteriorationRisk = risk,
      deteriorationScore = score,
      confidence = confidence,
      factors = factors,
      recommendations = recommendations,
      missingData = missing,
      localizedSummary = localizedSummary,
    )
  }

  // ---------------------------------------------------------------------------
  // 2. Discharge summary in local language
  // ---------------------------------------------------------------------------
  @Transactional
  fun dischargeSummary(
    hospitalId: UUID,
    admissionId: UUID,
    language: String?,
    actorId: UUID?,
  ): DischargeSummaryDraftView {
    governanceService.assertAllowed(hospitalId, "chat")
    val admission =
      admissionRepository.findById(admissionId).orElse(null)
        ?: throw IllegalArgumentException("AI_ADMISSION_NOT_FOUND")
    if (admission.hospitalId != hospitalId) throw IllegalArgumentException("AI_ADMISSION_NOT_FOUND")
    val locale = IndianLanguages.normalize(language)
    val labels = IndianLanguages.labels(locale)
    val patient = patientRecordRepository.findById(admission.patientId).orElse(null)
    val patientName = patient?.let { "${it.firstName} ${it.lastName}".trim() }
    val age = patient?.ageYears ?: patient?.dateOfBirth?.let { Period.between(it, LocalDate.now(IST)).years }
    val encounters = encounterRepository.findByPatientId(admission.patientId).filter { it.hospitalId == hospitalId || it.hospitalId == null }
    val latestEncounter = encounters.maxByOrNull { it.startedAt ?: it.createdAt ?: Instant.EPOCH }
    val diagnoses: List<Diagnosis> =
      (latestEncounter?.id?.let { diagnosisRepository.findByEncounterIdAndIsActiveTrue(it) }.orEmpty())
        .ifEmpty { diagnosisRepository.findByPatientId(admission.patientId).filter { it.isActive }.takeLast(5) }
    val prescriptions: List<Prescription> =
      (latestEncounter?.id?.let { prescriptionRepository.findByEncounterId(it) }.orEmpty())
        .ifEmpty { prescriptionRepository.findByPatientId(admission.patientId).takeLast(10) }
    val existingSummary = dischargeSummaryRepository.findByAdmissionId(admissionId).orElse(null)
    val diagnosisText =
      diagnoses.joinToString("; ") { "${it.name} (${it.code})" }.ifBlank { admission.admissionDiagnosis ?: "-" }
    val medicationText =
      prescriptions
        .joinToString("; ") { rx ->
          listOfNotNull(rx.drugName, rx.strength, rx.dose, rx.frequency ?: rx.frequencyCode, rx.duration).joinToString(" ")
        }.ifBlank { existingSummary?.medicationsAtDischarge ?: "-" }
    val courseText =
      listOfNotNull(
        existingSummary?.summaryText,
        admission.admissionDiagnosis?.let { "Admitted with $it" },
        admission.dischargeType?.let { "Discharge type: $it" },
        admission.dischargeNotes,
      ).joinToString("\n").ifBlank { "Inpatient care from ${admission.admittedAt ?: "admission"} to ${admission.dischargedAt ?: "current"}." }
    val followUpText = existingSummary?.followUpPlan?.ifBlank { null } ?: "Review in 7 days or earlier if symptoms worsen."
    val instructionsText = existingSummary?.instructions?.ifBlank { null } ?: "Take medications as prescribed. Return immediately for red-flag symptoms."
    val sections =
      linkedMapOf(
        "patient" to "${patientName ?: "Patient"}${age?.let { ", $it yrs" } ?: ""}${patient?.gender?.let { ", $it" } ?: ""}",
        "admission" to "Admission ${admission.id?.toString()?.take(8)} · ${admission.admissionType} · ${admission.admittedAt ?: "-"}",
        "diagnosis" to diagnosisText,
        "course" to courseText,
        "medications" to medicationText,
        "followUp" to followUpText,
        "instructions" to instructionsText,
      )
    val localSummary =
      buildString {
        appendLine("${labels.getValue("title")} (${IndianLanguages.name(locale)})")
        appendLine()
        sections.forEach { (key, value) -> appendLine("${labels[key] ?: key}: $value") }
        appendLine()
        appendLine(labels.getValue("disclaimer"))
        appendLine(labels.getValue("reviewPending"))
      }.trim()
    val providerContext =
      mapOf(
        "language" to locale,
        "languageName" to IndianLanguages.name(locale),
        "ageYears" to age,
        "gender" to patient?.gender,
        "admissionType" to admission.admissionType,
        "admittedAt" to admission.admittedAt?.toString(),
        "dischargedAt" to admission.dischargedAt?.toString(),
        "diagnoses" to diagnosisText,
        "course" to courseText,
        "medications" to medicationText,
        "followUp" to followUpText,
        "instructions" to instructionsText,
      )
    val contextJson = objectMapper.writeValueAsString(providerContext)
    val llm =
      tryLlm(
        system = IndianPromptTemplates.systemPrompt(locale),
        user = IndianPromptTemplates.dischargeSummaryUserPrompt(locale, redactor.redact(contextJson).text),
        structured = false,
        hospitalId = hospitalId,
      )
    val summaryText = llm?.text ?: localSummary
    val modelKey = llm?.modelKey ?: "local-discharge-template"
    val modelVersion = llm?.modelVersion ?: "1.0"
    val provider = llm?.provider ?: "ECHO"
    val baseConfidence = 0.82 - (if (diagnoses.isEmpty()) 0.12 else 0.0) - (if (prescriptions.isEmpty()) 0.06 else 0.0)
    val confidence = BigDecimal.valueOf((if (llm != null) baseConfidence + 0.02 else baseConfidence).coerceIn(0.45, 0.9)).setScale(2, RoundingMode.HALF_UP)
    val output =
      saveOutput(
        hospitalId = hospitalId,
        outputType = "DISCHARGE_SUMMARY",
        sourceType = "ADMISSION",
        sourceId = admissionId,
        patientId = admission.patientId,
        encounterId = latestEncounter?.id,
        admissionId = admissionId,
        modelKey = modelKey,
        modelVersion = modelVersion,
        promptVersion = IndianPromptTemplates.DISCHARGE_SUMMARY_PROMPT_VERSION,
        provider = provider,
        language = locale,
        riskClass = "HIGH",
        confidence = confidence,
        inputSummary =
          "Discharge summary draft for admission $admissionId in ${IndianLanguages.name(locale)}; " +
            "diagnoses=${diagnoses.size}, medications=${prescriptions.size}",
        redactedInput = redactor.redact(contextJson).text,
        outputText = summaryText,
        structured = mapOf("sections" to sections, "language" to locale, "languageName" to IndianLanguages.name(locale), "fallbackUsed" to (llm == null)),
        actorId = actorId,
      )
    return DischargeSummaryDraftView(
      output = AiOutputView.from(output, objectMapper),
      admissionId = admissionId,
      patientId = admission.patientId,
      patientName = patientName,
      language = locale,
      languageName = IndianLanguages.name(locale),
      summaryText = summaryText,
      sections = sections,
    )
  }

  // ---------------------------------------------------------------------------
  // 3. Claim scrubbing / denial prevention hook
  // ---------------------------------------------------------------------------
  @Transactional
  fun claimScrub(
    hospitalId: UUID,
    claimId: UUID?,
    invoiceId: UUID?,
    actorId: UUID?,
  ): ClaimScrubView {
    governanceService.assertAllowed(hospitalId, "report")
    val claim: Claim =
      when {
        claimId != null -> {
          claimRepository.findByIdAndHospitalId(claimId, hospitalId) ?: throw IllegalArgumentException("AI_CLAIM_NOT_FOUND")
        }

        invoiceId != null -> {
          val found = claimRepository.findByInvoiceId(invoiceId) ?: throw IllegalArgumentException("AI_CLAIM_NOT_FOUND")
          if (found.hospitalId != hospitalId) throw IllegalArgumentException("AI_CLAIM_NOT_FOUND")
          found
        }

        else -> {
          throw IllegalArgumentException("AI_CLAIM_OR_INVOICE_REQUIRED")
        }
      }
    val invoice = invoiceRepository.findById(claim.invoiceId).orElse(null)?.takeIf { it.hospitalId == hospitalId || it.hospitalId == null }
    val policy: InsurancePolicy? = insurancePolicyRepository.findByIdAndHospitalId(claim.policyId, hospitalId)
    val payer = policy?.let { payerRepository.findById(it.payerId).orElse(null) }
    val lines = claimLineRepository.findByClaimIdOrderByOrdinalAsc(claim.id!!)
    val findings = mutableListOf<ScrubFinding>()
    val actions = mutableListOf<String>()

    fun add(
      code: String,
      severity: String,
      message: String,
      hook: String,
    ) {
      findings += ScrubFinding(code, severity, message, hook)
      actions += hook
    }

    if (lines.isEmpty()) add("NO_LINES", "HIGH", "Claim has no line items", "Add service line items before submission")
    if (claim.totalAmount.signum() <= 0) add("ZERO_TOTAL", "HIGH", "Claim total must be positive", "Correct claim amount")
    if (claim.icdCodes.isNullOrBlank()) {
      add("ICD_MISSING", "HIGH", "No ICD-10 diagnosis codes attached", "Run AI coding assist and attach ICD codes before submission")
    }
    if (policy == null) {
      add("POLICY_MISSING", "HIGH", "Policy not found for this hospital", "Link the patient's policy to this claim")
    } else {
      if (policy.status != "ACTIVE") add("POLICY_INACTIVE", "HIGH", "Policy status is ${policy.status}", "Verify active policy / scheme enrolment")
      if (claim.patientId != policy.patientId) add("PATIENT_MISMATCH", "HIGH", "Claim patient does not match policy patient", "Correct patient-policy mapping")
      val today = LocalDate.now(IST)
      if (today.isBefore(policy.validFrom) || (policy.validTo != null && today.isAfter(policy.validTo))) {
        add("POLICY_EXPIRED", "HIGH", "Policy is outside its validity window", "Collect current policy or scheme authorisation")
      }
    }
    val approvedPreauth =
      preauthRepository.findByPolicyIdAndStatus(claim.policyId, "APPROVED").fold(BigDecimal.ZERO) { acc, p ->
        acc + (p.approvedAmount ?: BigDecimal.ZERO)
      }
    val schemePayer = payer?.schemeCode?.uppercase() in setOf("PMJAY", "CGHS", "ESIC", "STATE_SCHEME")
    if ((claim.totalAmount >= BigDecimal("25000") || schemePayer) && approvedPreauth < claim.totalAmount) {
      add(
        "PREAUTH_MISSING",
        if (schemePayer) "HIGH" else "MEDIUM",
        "No approved pre-authorisation covering ${claim.totalAmount}",
        "Complete pre-authorisation and upload the approval letter",
      )
    }
    if (invoice == null) {
      add("INVOICE_MISSING", "HIGH", "Linked invoice not found", "Link the invoice to the claim")
    } else if (invoice.status.equals("cancelled", ignoreCase = true)) {
      add("INVOICE_CANCELLED", "HIGH", "Linked invoice is cancelled", "Re-issue invoice or cancel the claim")
    } else if (invoice.totalInr.subtract(claim.totalAmount).abs() > BigDecimal("1.00")) {
      add(
        "INVOICE_TOTAL_MISMATCH",
        "MEDIUM",
        "Invoice total ${invoice.totalInr} differs from claim total ${claim.totalAmount}",
        "Reconcile invoice and claim lines",
      )
    }
    val lineTotal = lines.fold(BigDecimal.ZERO) { acc, line -> acc + line.totalAmount }
    if (lines.isNotEmpty() && lineTotal.subtract(claim.totalAmount).abs() > BigDecimal("1.00")) {
      add(
        "LINE_TOTAL_MISMATCH",
        "MEDIUM",
        "Claim lines total $lineTotal does not match claim total ${claim.totalAmount}",
        "Correct line totals before submission",
      )
    }
    val duplicates = lines.groupBy { Triple(it.description.trim().lowercase(), it.quantity, it.unitPrice) }.filter { it.value.size > 1 }
    if (duplicates.isNotEmpty()) add("DUPLICATE_LINES", "MEDIUM", "${duplicates.size} duplicate line group(s)", "Remove duplicate charges")
    if (lines.any { it.quantity <= 0 }) add("INVALID_LINE_QTY", "MEDIUM", "One or more lines have non-positive quantity", "Fix line quantities")
    val docs = patientDocumentRepository.findByHospitalIdAndPatientIdOrderByCreatedAtDesc(hospitalId, claim.patientId)
    if (docs.isEmpty()) {
      add(
        "CLINICAL_DOCS_MISSING",
        "MEDIUM",
        "No supporting clinical documents uploaded for the patient",
        "Upload clinical notes, investigation reports and policy card",
      )
    }
    if (claim.status == "DENIED") add("CLAIM_DENIED", "HIGH", "Claim is already denied", "Review denial reason and file appeal / re-submission")
    if (claim.denialRisk >= 60) {
      add("HIGH_DENIAL_RISK", "MEDIUM", "Predicted denial risk is ${claim.denialRisk}/100", "Clear high-risk findings before re-submission")
    }
    val payerClaims = claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).filter { it.payerId == claim.payerId }
    val deniedClaims = payerClaims.count { it.status == "DENIED" }
    val denialRate = if (payerClaims.isEmpty()) 0.0 else deniedClaims.toDouble() / payerClaims.size
    if (payerClaims.size >= 5 && denialRate >= 0.2) {
      add(
        "PAYER_DENIAL_HISTORY",
        "MEDIUM",
        "Payer denial history $deniedClaims/${payerClaims.size} claims (${(denialRate * 100).toInt()}%)",
        "Pre-check payer-specific rules and attach supporting documents",
      )
    }
    if (claim.totalAmount >= BigDecimal("100000")) {
      add("HIGH_VALUE_REVIEW", "LOW", "High-value claim ${claim.totalAmount} needs senior review", "Queue for billing supervisor review before submission")
    }
    val deduction =
      findings.fold(0) { acc, finding ->
        acc +
          when (finding.severity) {
            "HIGH" -> 35
            "MEDIUM" -> 15
            else -> 5
          }
      }
    val score = (100 - deduction).coerceIn(0, 100)
    val riskScore = (100 - score).coerceIn(0, 99)
    val riskBand = band(riskScore, 60, 30)
    val readyToSubmit = findings.none { it.severity == "HIGH" }
    val confidence = (0.68 + 0.04 * min(4, lines.size) + (if (policy != null) 0.06 else 0.0) + (if (docs.isNotEmpty()) 0.04 else 0.0)).coerceIn(0.55, 0.94)
    val confidenceValue = BigDecimal.valueOf(confidence).setScale(2, RoundingMode.HALF_UP)
    val issueRows =
      findings.map {
        mapOf("code" to it.code, "severity" to it.severity, "message" to it.message, "preventionHook" to it.preventionHook)
      }
    val issuesJson = objectMapper.valueToTree<JsonNode>(issueRows)
    val scrubStatus =
      if (findings.any { it.severity == "HIGH" }) {
        "FAILED"
      } else if (findings.isNotEmpty()) {
        "WARN"
      } else {
        "PASSED"
      }
    claimScrubRunRepository.save(
      ClaimScrubRun(
        hospitalId = hospitalId,
        claimId = claim.id!!,
        status = scrubStatus,
        score = score,
        issues = issuesJson,
        scrubbedBy = actorId,
        scrubbedAt = Instant.now(),
      ).also { it.createdBy = actorId },
    )
    denialPredictionRepository.save(
      DenialPrediction(
        hospitalId = hospitalId,
        invoiceId = claim.invoiceId,
        claimId = claim.id,
        riskScore = riskScore,
        riskBand = riskBand,
        factors = findings.joinToString("; ") { "${it.code}: ${it.message}" }.ifBlank { "no denial risk factors detected" },
        predictedAt = Instant.now(),
      ).also { it.createdBy = actorId },
    )
    val structured =
      mapOf(
        "score" to score,
        "riskScore" to riskScore,
        "riskBand" to riskBand,
        "readyToSubmit" to readyToSubmit,
        "findings" to findings,
        "preventionActions" to actions.distinct(),
        "scrubStatus" to scrubStatus,
      )
    val output =
      saveOutput(
        hospitalId = hospitalId,
        outputType = "CLAIM_SCRUB",
        sourceType = "CLAIM",
        sourceId = claim.id,
        patientId = claim.patientId,
        encounterId = null,
        admissionId = null,
        modelKey = "in-claim-scrub-rules",
        modelVersion = "1.0",
        promptVersion = IndianPromptTemplates.CLAIM_SCRUB_PROMPT_VERSION,
        provider = "ECHO",
        language = "en",
        riskClass =
          if (riskBand == "HIGH") {
            "HIGH"
          } else if (riskBand == "MEDIUM") {
            "MEDIUM"
          } else {
            "LOW"
          },
        confidence = confidenceValue,
        inputSummary = "Claim ${claim.claimNumber} scrub: total=${claim.totalAmount}, lines=${lines.size}, payer=${payer?.name ?: "-"}",
        redactedInput = redactor.redact("Claim ${claim.claimNumber} total=${claim.totalAmount} lines=${lines.size}").text,
        outputText =
          "Claim ${claim.claimNumber} scrub score $score/100 ($riskBand denial risk). " +
            findings.joinToString("; ") { "${it.code}: ${it.message}" }.ifBlank { "No gaps found." },
        structured = structured,
        actorId = actorId,
      )
    return ClaimScrubView(
      output = AiOutputView.from(output, objectMapper),
      claimId = claim.id!!,
      invoiceId = claim.invoiceId,
      claimNumber = claim.claimNumber,
      score = score,
      riskScore = riskScore,
      riskBand = riskBand,
      readyToSubmit = readyToSubmit,
      findings = findings,
      preventionActions = actions.distinct(),
      confidence = confidenceValue,
    )
  }

  // ---------------------------------------------------------------------------
  // 4. Prior-authorisation document check
  // ---------------------------------------------------------------------------
  @Transactional
  fun priorAuthDocumentCheck(
    hospitalId: UUID,
    preauthId: UUID,
    providedDocumentTypes: List<String>?,
    actorId: UUID?,
  ): PriorAuthCheckView {
    governanceService.assertAllowed(hospitalId, "report")
    val preauth: Preauth =
      preauthRepository.findByIdAndHospitalId(preauthId, hospitalId) ?: throw IllegalArgumentException("AI_PREAUTH_NOT_FOUND")
    val policy = insurancePolicyRepository.findByIdAndHospitalId(preauth.policyId, hospitalId)
    val payer = policy?.let { payerRepository.findById(it.payerId).orElse(null) }
    val patient = patientRecordRepository.findById(preauth.patientId).orElse(null)
    val patientName = patient?.let { "${it.firstName} ${it.lastName}".trim() }
    val docs = patientDocumentRepository.findByHospitalIdAndPatientIdOrderByCreatedAtDesc(hospitalId, preauth.patientId)
    val docTokens =
      (
        docs.mapNotNull { it.documentType }.map { it.lowercase() } +
          docs.map { it.category.lowercase() } +
          docs.map { it.name.lowercase() } +
          providedDocumentTypes.orEmpty().map { it.lowercase() }
      )
    val scheme = payer?.schemeCode?.uppercase() ?: ""
    val required =
      linkedMapOf(
        "Patient ID proof" to listOf("id proof", "aadhaar", "abha", "patient_id", "identity", "pan", "passport"),
        "Policy / scheme card" to listOf("policy", "card", "insurance", "scheme", "pmjay", "cghs", "esic"),
        "Clinical notes / consultation" to listOf("clinical", "note", "consultation", "prescription"),
        "Investigation reports" to listOf("investigation", "lab", "report", "radiology", "x-ray", "ct", "mri", "usg"),
        "Cost estimate" to listOf("estimate", "cost", "quote", "bill"),
      )
    if (preauth.requestedAmount >= BigDecimal("100000")) {
      required["Implant / stent quote"] = listOf("implant", "stent", "quote", "implant_quote")
    }
    if (scheme in setOf("PMJAY", "CGHS", "ESIC", "STATE_SCHEME")) {
      required["Scheme package justification"] = listOf("package", "scheme", "justification", "pmjay", "cghs", "esic")
    }
    val provided =
      required.filterValues { keywords -> keywords.any { keyword -> docTokens.any { it.contains(keyword) } } }.keys.toList()
    val missing = required.keys.filter { it !in provided }
    val warnings = mutableListOf<String>()
    if (preauth.status == "APPROVED") warnings += "Pre-authorisation is already approved"
    if (preauth.status == "DENIED") warnings += "Pre-authorisation was denied; check appeal route"
    if (policy == null) {
      warnings += "Policy not found for this hospital"
    } else {
      if (policy.status != "ACTIVE") warnings += "Policy status is ${policy.status}"
      if (policy.validTo != null && policy.validTo!!.isBefore(LocalDate.now(IST))) warnings += "Policy expired on ${policy.validTo}"
      if (preauth.requestedAmount > policy.coverageLimit) {
        warnings += "Requested amount ${preauth.requestedAmount} exceeds coverage limit ${policy.coverageLimit}"
      }
      if (preauth.patientId != policy.patientId) warnings += "Pre-authorisation patient does not match policy patient"
    }
    if (docs.isEmpty() && providedDocumentTypes.isNullOrEmpty()) warnings += "No patient documents uploaded in the system"
    val readiness = if (required.isEmpty()) 100 else ((provided.size * 100) / required.size).coerceIn(0, 100)
    val highWarning = warnings.any { it.contains("not found") || it.contains("status") || it.contains("expired") || it.contains("exceeds") }
    val status = if (missing.isEmpty() && !highWarning) "READY" else "INCOMPLETE"
    val suggestions =
      buildList {
        if (missing.isNotEmpty()) add("Upload missing documents: ${missing.joinToString(", ")}")
        if (highWarning) add("Resolve policy/pre-authorisation warnings before submission")
        if (preauth.status == "REQUESTED") add("Submit to ${payer?.name ?: "payer"} once documents are complete")
        if (scheme in setOf("PMJAY", "CGHS", "ESIC", "STATE_SCHEME")) add("Attach $scheme package code and justification")
        add("Clinician / billing review remains mandatory before payer submission")
      }
    val confidence = (0.66 + 0.04 * min(4, docs.size) + (if (policy != null) 0.08 else 0.0)).coerceIn(0.55, 0.94)
    val confidenceValue = BigDecimal.valueOf(confidence).setScale(2, RoundingMode.HALF_UP)
    val structured =
      mapOf(
        "readinessScore" to readiness,
        "status" to status,
        "requiredDocuments" to required.keys.toList(),
        "providedDocuments" to provided,
        "missingDocuments" to missing,
        "warnings" to warnings,
        "suggestions" to suggestions,
        "payer" to payer?.name,
        "schemeCode" to payer?.schemeCode,
      )
    val output =
      saveOutput(
        hospitalId = hospitalId,
        outputType = "PRIOR_AUTH_CHECK",
        sourceType = "PREAUTH",
        sourceId = preauth.id,
        patientId = preauth.patientId,
        encounterId = preauth.encounterId,
        admissionId = null,
        modelKey = "in-prior-auth-doc-check",
        modelVersion = "1.0",
        promptVersion = IndianPromptTemplates.PRIOR_AUTH_PROMPT_VERSION,
        provider = "ECHO",
        language = "en",
        riskClass = if (status == "INCOMPLETE") "MEDIUM" else "LOW",
        confidence = confidenceValue,
        inputSummary = "Prior-auth ${preauth.id} check: amount=${preauth.requestedAmount}, status=${preauth.status}, payer=${payer?.name ?: "-"}",
        redactedInput = redactor.redact("Prior-auth amount=${preauth.requestedAmount} status=${preauth.status}").text,
        outputText =
          "Prior-auth readiness $readiness% ($status). " +
            (if (missing.isEmpty()) "All required documents present." else "Missing: ${missing.joinToString(", ")}.") +
            (if (warnings.isEmpty()) "" else " Warnings: ${warnings.joinToString("; ")}."),
        structured = structured,
        actorId = actorId,
      )
    return PriorAuthCheckView(
      output = AiOutputView.from(output, objectMapper),
      preauthId = preauth.id!!,
      patientId = preauth.patientId,
      patientName = patientName,
      readinessScore = readiness,
      status = status,
      requiredDocuments = required.keys.toList(),
      providedDocuments = provided,
      missingDocuments = missing,
      warnings = warnings,
      suggestions = suggestions,
      confidence = confidenceValue,
    )
  }

  // ---------------------------------------------------------------------------
  // 5. Bed / OT / inventory / no-show forecasts with explanation + confidence
  // ---------------------------------------------------------------------------
  @Transactional
  fun forecast(
    hospitalId: UUID,
    forecastType: String,
    horizonHours: Int,
    actorId: UUID?,
  ): ForecastInsightView {
    governanceService.assertAllowed(hospitalId, "report")
    val type = forecastType.trim().uppercase()
    if (type !in setOf("BED", "OT", "INVENTORY", "NO_SHOW")) throw IllegalArgumentException("AI_FORECAST_TYPE_INVALID")
    val horizon = horizonHours.coerceIn(1, 168)
    val now = Instant.now()
    val fraction = BigDecimal.valueOf(horizon.toLong()).divide(BigDecimal.valueOf(24), 4, RoundingMode.HALF_UP)
    val horizonEnd = now.plus(Duration.ofHours(horizon.toLong()))
    val summary: String
    val explanation: List<String>
    val confidence: BigDecimal
    val metrics: Map<String, Any?>
    val basis: List<String>
    when (type) {
      "BED" -> {
        val beds = bedRepository.findByHospitalId(hospitalId)
        val total = beds.size
        val occupied = beds.count { it.status.equals("occupied", ignoreCase = true) }
        val available = beds.count { it.status.equals("available", ignoreCase = true) }
        val admissions = admissionRepository.findAllByHospital(hospitalId)
        val weekAgo = now.minus(Duration.ofDays(7))
        val recentAdmissions = admissions.count { it.admittedAt != null && it.admittedAt!!.isAfter(weekAgo) }
        val avgDaily = BigDecimal.valueOf(recentAdmissions.toLong()).divide(BigDecimal.valueOf(7), 4, RoundingMode.HALF_UP)
        val expectedAdmissions = avgDaily.multiply(fraction).setScale(2, RoundingMode.HALF_UP)
        val expectedDischarges =
          BigDecimal
            .valueOf(
              admissions
                .count { a ->
                  a.status == "admitted" && a.expectedDischargeAt != null && a.expectedDischargeAt!!.isAfter(now) &&
                    a.expectedDischargeAt!!.isBefore(horizonEnd)
                }.toLong(),
            ).setScale(2, RoundingMode.HALF_UP)
        val projected =
          BigDecimal
            .valueOf(occupied.toLong())
            .add(expectedAdmissions)
            .subtract(expectedDischarges)
            .setScale(0, RoundingMode.HALF_UP)
            .toInt()
            .coerceIn(0, total)
        val pct =
          if (total == 0) {
            BigDecimal.ZERO
          } else {
            BigDecimal.valueOf(projected.toLong() * 100).divide(BigDecimal.valueOf(total.toLong()), 2, RoundingMode.HALF_UP)
          }
        val risk =
          when {
            pct >= BigDecimal("85") -> "HIGH"
            pct >= BigDecimal("75") -> "MEDIUM"
            else -> "LOW"
          }
        explanation =
          listOf(
            "Current occupancy is $occupied/$total beds ($available available).",
            "7-day admission run-rate is ${avgDaily.setScale(2, RoundingMode.HALF_UP)}/day, projecting $expectedAdmissions admissions over ${horizon}h.",
            "Planned discharges inside the horizon: $expectedDischarges.",
            "Projected occupancy $projected/$total ($pct%) => capacity risk $risk.",
          )
        val conf = (0.6 + min(0.25, total * 0.01) + min(0.08, recentAdmissions * 0.01) - if (total == 0) 0.25 else 0.0).coerceIn(0.4, 0.93)
        confidence = BigDecimal.valueOf(conf).setScale(2, RoundingMode.HALF_UP)
        basis = explanation
        summary = "Beds projected $projected/$total ($pct%) in ${horizon}h; capacity risk $risk."
        metrics =
          mapOf(
            "bedsTotal" to total,
            "bedsOccupiedNow" to occupied,
            "bedsAvailableNow" to available,
            "expectedAdmissions" to expectedAdmissions,
            "expectedDischarges" to expectedDischarges,
            "projectedOccupied" to projected,
            "projectedOccupancyPct" to pct,
            "capacityRisk" to risk,
            "admissionRunRatePerDay" to avgDaily.setScale(2, RoundingMode.HALF_UP),
          )
        bedForecastRepository.save(
          BedOccupancyForecast(
            hospitalId = hospitalId,
            generatedAt = now,
            horizonHours = horizon,
            bedsTotal = total,
            bedsOccupiedNow = occupied,
            forecastOccupied = projected,
            forecastOccupancyPct = pct,
            admissionsExpected = expectedAdmissions,
            dischargesExpected = expectedDischarges,
            basis = explanation.joinToString(" | "),
          ).also { it.createdBy = actorId },
        )
      }

      "OT" -> {
        val rooms = otRoomRepository.findByHospitalId(hospitalId)
        val operational = rooms.count { it.status == "operational" }
        val surgeries =
          surgeryScheduleRepository
            .findAllForHospital(hospitalId)
            .filter { it.status !in setOf("cancelled", "completed") && !it.scheduledStartAt.isAfter(horizonEnd) }
        val scheduledMinutes =
          surgeries.sumOf { schedule ->
            val end = schedule.scheduledEndAt ?: schedule.scheduledStartAt.plusSeconds(3600)
            Duration.between(schedule.scheduledStartAt, end).toMinutes().coerceAtLeast(0)
          }
        val capacityMinutes = (operational.coerceAtLeast(1) * 480 * maxOf(1, ceil(horizon / 24.0).toInt()))
        val utilPct = ((scheduledMinutes.toDouble() / capacityMinutes) * 100).toInt().coerceIn(0, 200)
        val risk =
          when {
            utilPct >= 85 -> "HIGH"
            utilPct >= 65 -> "MEDIUM"
            else -> "LOW"
          }
        explanation =
          listOf(
            "$operational operational OT rooms provide $capacityMinutes minutes of capacity over ${horizon}h.",
            "${surgeries.size} scheduled cases need $scheduledMinutes minutes inside the horizon.",
            "Projected theatre utilisation is $utilPct% => load risk $risk.",
            if (operational == 0) {
              "No operational OT room is configured; validate room master data."
            } else {
              "Add emergency/obstetric buffer when utilisation is above 85%."
            },
          )
        val conf = (0.62 + (if (operational > 0) 0.12 else -0.15) + min(0.18, surgeries.size * 0.03)).coerceIn(0.4, 0.92)
        confidence = BigDecimal.valueOf(conf).setScale(2, RoundingMode.HALF_UP)
        basis = explanation
        summary = "OT load projected $utilPct% over ${horizon}h (${surgeries.size} cases, $operational rooms); risk $risk."
        metrics =
          mapOf(
            "operationalRooms" to operational,
            "totalRooms" to rooms.size,
            "scheduledCasesInHorizon" to surgeries.size,
            "scheduledMinutes" to scheduledMinutes,
            "capacityMinutes" to capacityMinutes,
            "projectedUtilizationPct" to utilPct,
            "loadRisk" to risk,
          )
      }

      "INVENTORY" -> {
        val stock = pharmacyStockRepository.findByIsActiveTrue(hospitalId)
        val since = now.minus(Duration.ofDays(30))
        val usageByName =
          dispensationRepository
            .findAllForHospital(hospitalId)
            .filter { it.dispensedAt != null && it.dispensedAt!!.isAfter(since) && it.status != "cancelled" }
            .groupBy { it.drugName.trim().lowercase() }
            .mapValues { (_, rows) -> rows.sumOf { it.quantity } }
        val grouped = stock.groupBy { it.drugName.trim() }
        val items =
          grouped.map { (drugName, batches) ->
            val current = batches.sumOf { it.quantityOnHand }
            val reorderLevel = batches.maxOfOrNull { it.reorderLevel } ?: 10
            val itemRef = batches.firstNotNullOfOrNull { it.drugId?.toString() ?: it.drugCode } ?: drugName.take(160)
            val usageTotal = usageByName[drugName.lowercase()] ?: 0
            val avgDaily = BigDecimal.valueOf(usageTotal.toLong()).divide(BigDecimal.valueOf(30), 2, RoundingMode.HALF_UP)
            val daysToStockout =
              if (avgDaily > BigDecimal.ZERO) BigDecimal.valueOf(current.toLong()).divide(avgDaily, 2, RoundingMode.HALF_UP) else null
            val risk =
              when {
                current <= 0 || (daysToStockout != null && daysToStockout <= BigDecimal("7")) -> "HIGH"
                current <= reorderLevel || (daysToStockout != null && daysToStockout <= BigDecimal("14")) -> "MEDIUM"
                else -> "LOW"
              }
            val suggested = ceil(avgDaily.multiply(BigDecimal.valueOf(14)).subtract(BigDecimal.valueOf(current.toLong())).toDouble()).toInt().coerceAtLeast(0)
            InventoryForecast(
              hospitalId = hospitalId,
              generatedAt = now,
              itemRef = itemRef.take(160),
              itemName = drugName.take(255),
              currentStock = current,
              avgDailyUsage = avgDaily,
              daysToStockout = daysToStockout,
              reorderSuggestedQty = suggested,
              risk = risk,
              basis = "30-day dispensing usage $usageTotal units; reorder level $reorderLevel; 14-day cover target",
            ).also { it.createdBy = actorId }
          }
        val highRisk = items.count { it.risk == "HIGH" }
        val mediumRisk = items.count { it.risk == "MEDIUM" }
        val top = items.sortedWith(compareBy({ -RISK_ORDER.getOrDefault(it.risk, 0) }, { it.daysToStockout ?: BigDecimal("9999") })).take(15)
        explanation =
          listOf(
            "${stock.size} active stock batches across ${grouped.size} medicines were assessed.",
            "30-day dispensing history was used to estimate daily usage; items with no usage rely on reorder level only.",
            "$highRisk item(s) are high risk (stockout within 7 days or out of stock) and $mediumRisk medium risk.",
            "Reorder suggestion covers 14 days of usage and brings stock above reorder level.",
          )
        val conf = (0.58 + min(0.2, grouped.size * 0.01) + min(0.12, usageByName.size * 0.02)).coerceIn(0.45, 0.92)
        confidence = BigDecimal.valueOf(conf).setScale(2, RoundingMode.HALF_UP)
        basis = explanation
        summary = "Inventory: $highRisk high-risk and $mediumRisk medium-risk items across ${grouped.size} medicines."
        metrics = mapOf("itemsAssessed" to grouped.size, "highRiskCount" to highRisk, "mediumRiskCount" to mediumRisk, "items" to top)
        inventoryForecastRepository.saveAll(top)
      }

      else -> {
        val allAppointments = appointmentRepository.findAll().filter { it.hospitalId == hospitalId }
        val upcoming =
          allAppointments
            .filter { it.status in setOf("scheduled", "confirmed") && it.scheduledStart.isAfter(now) && it.scheduledStart.isBefore(horizonEnd) }
            .take(500)
        val historyByPatient = allAppointments.groupBy { it.patientId }
        val items =
          upcoming.map { appointment ->
            val history = historyByPatient[appointment.patientId].orEmpty()
            val priorNoShows = history.count { it.status == "no-show" }
            val completed = history.count { it.status == "completed" }
            var score = 15
            val factors = mutableListOf<String>()
            if (priorNoShows > 0) {
              val points = (priorNoShows * 25).coerceAtMost(50)
              score += points
              factors += "prior no-shows $priorNoShows"
            }
            if (priorNoShows == 0 && completed == 0) {
              score += 10
              factors += "new patient with no attendance history"
            }
            if (appointment.telemedicine) {
              score -= 10
              factors += "telemedicine visit"
            }
            val leadDays = Duration.between(now, appointment.scheduledStart).toDays()
            if (leadDays > 7) {
              score += 5
              factors += "booked more than 7 days ahead"
            }
            if (appointment.reason.isNullOrBlank()) {
              score += 5
              factors += "no reason recorded"
            }
            if (appointment.appointmentType.contains("follow", ignoreCase = true)) {
              score += 5
              factors += "follow-up appointment"
            }
            val bounded = score.coerceIn(0, 99)
            NoShowPrediction(
              hospitalId = hospitalId,
              appointmentId = appointment.id!!,
              riskScore = bounded,
              riskBand = band(bounded, 60, 30),
              factors = factors.joinToString("; ").ifBlank { "no risk factors detected" },
              predictedAt = now,
            ).also { it.createdBy = actorId }
          }
        val top = items.sortedByDescending { it.riskScore }.take(20)
        noShowPredictionRepository.saveAll(top)
        val highRisk = items.count { it.riskBand == "HIGH" }
        val mediumRisk = items.count { it.riskBand == "MEDIUM" }
        explanation =
          listOf(
            "${upcoming.size} upcoming appointment(s) fall inside the ${horizon}h horizon.",
            "Risk score starts at 15 and adds prior no-shows, new-patient status, long lead time, " +
              "missing reason and follow-up type; telemedicine reduces risk.",
            "$highRisk appointment(s) are high risk and $mediumRisk medium risk.",
            "Use reminder calls / SMS for high-risk appointments; scores are advisory.",
          )
        val conf = (0.52 + min(0.25, upcoming.size * 0.015) + min(0.12, allAppointments.size * 0.002)).coerceIn(0.4, 0.9)
        confidence = BigDecimal.valueOf(conf).setScale(2, RoundingMode.HALF_UP)
        basis = explanation
        summary = "No-show forecast: $highRisk high-risk and $mediumRisk medium-risk of ${upcoming.size} upcoming appointments."
        metrics =
          mapOf(
            "upcomingCount" to upcoming.size,
            "highRiskCount" to highRisk,
            "mediumRiskCount" to mediumRisk,
            "appointments" to
              top.map {
                mapOf(
                  "appointmentId" to it.appointmentId,
                  "riskScore" to it.riskScore,
                  "riskBand" to it.riskBand,
                  "factors" to it.factors,
                )
              },
          )
      }
    }
    val saved =
      forecastInsightRepository.save(
        AiForecastInsight(
          hospitalId = hospitalId,
          forecastType = type,
          horizonHours = horizon,
          generatedAt = now,
          summary = summary.take(500),
          explanation = explanation.joinToString("\n"),
          confidence = confidence,
          metricsJson = objectMapper.writeValueAsString(metrics),
          basisJson = objectMapper.writeValueAsString(basis),
          modelVersion = "1.0",
          promptVersion = IndianPromptTemplates.FORECAST_PROMPT_VERSION,
        ).also { it.createdBy = actorId },
      )
    return viewInsight(saved)
  }

  @Transactional(readOnly = true)
  fun latestForecast(
    hospitalId: UUID,
    forecastType: String,
  ): ForecastInsightView? =
    forecastInsightRepository
      .findTopByHospitalIdAndForecastTypeOrderByGeneratedAtDesc(hospitalId, forecastType.trim().uppercase())
      ?.let(::viewInsight)

  @Transactional(readOnly = true)
  fun forecastHistory(
    hospitalId: UUID,
    forecastType: String?,
  ): List<ForecastInsightView> =
    if (forecastType.isNullOrBlank()) {
      forecastInsightRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId).take(50).map(::viewInsight)
    } else {
      forecastInsightRepository.findByHospitalIdAndForecastTypeOrderByGeneratedAtDesc(hospitalId, forecastType.trim().uppercase()).take(50).map(::viewInsight)
    }

  // ---------------------------------------------------------------------------
  // Searchable pickers (replace raw UUID inputs in owned screens)
  // ---------------------------------------------------------------------------
  @Transactional(readOnly = true)
  fun pickerPatients(
    hospitalId: UUID,
    query: String?,
  ): List<PickerOption> {
    val q = query?.trim()?.lowercase().orEmpty()
    return patientRecordRepository
      .findByHospitalId(hospitalId)
      .filter { it.mergedInto == null }
      .filter { p ->
        q.isBlank() ||
          "${p.firstName} ${p.lastName}".lowercase().contains(q) ||
          p.mrn.lowercase().contains(q) ||
          (p.phone?.lowercase()?.contains(q) == true)
      }.take(25)
      .map { p ->
        val name = "${p.firstName} ${p.lastName}".trim()
        val age = p.ageYears ?: Period.between(p.dateOfBirth, LocalDate.now(IST)).years
        PickerOption(p.id!!, "$name · ${p.mrn}", "$age yrs · ${p.gender}${p.phone?.let { " · $it" } ?: ""}")
      }
  }

  @Transactional(readOnly = true)
  fun pickerEdRegistrations(hospitalId: UUID): List<PickerOption> =
    emergencyRepository
      .findAllForHospital(hospitalId)
      .sortedByDescending { it.arrivalAt }
      .take(50)
      .map { r ->
        val name = patientName(r.patientId) ?: r.patientId.toString().take(8)
        PickerOption(
          r.id!!,
          "$name · ${r.presentingComplaint?.take(50) ?: "no complaint"}",
          "ESI ${r.triageEsi ?: "-"} · ${r.status} · ${r.arrivalAt}",
        )
      }

  @Transactional(readOnly = true)
  fun pickerEncounters(hospitalId: UUID): List<PickerOption> =
    encounterRepository
      .findByHospitalId(hospitalId)
      .sortedByDescending { it.startedAt ?: it.createdAt ?: Instant.EPOCH }
      .take(50)
      .map { e ->
        val name = patientName(e.patientId) ?: e.patientId.toString().take(8)
        PickerOption(
          e.id!!,
          "$name · ${e.encounterType}",
          "${e.status} · ${e.chiefComplaint?.take(50) ?: e.reason ?: "no reason"}",
        )
      }

  @Transactional(readOnly = true)
  fun pickerAdmissions(hospitalId: UUID): List<PickerOption> =
    admissionRepository
      .findAllByHospital(hospitalId)
      .sortedByDescending { it.admittedAt ?: it.createdAt ?: Instant.EPOCH }
      .take(50)
      .map { a ->
        val name = patientName(a.patientId) ?: a.patientId.toString().take(8)
        PickerOption(a.id!!, "$name · ${a.admissionType}", "${a.status} · ${a.admissionDiagnosis?.take(50) ?: "no diagnosis"}")
      }

  @Transactional(readOnly = true)
  fun pickerClaims(hospitalId: UUID): List<PickerOption> =
    claimRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .take(50)
      .map { c ->
        val name = patientName(c.patientId) ?: c.patientId.toString().take(8)
        PickerOption(c.id!!, "${c.claimNumber} · $name", "${c.status} · INR ${c.totalAmount}")
      }

  @Transactional(readOnly = true)
  fun pickerPreauths(hospitalId: UUID): List<PickerOption> =
    preauthRepository
      .findByHospitalIdOrderByRequestedAtDesc(hospitalId)
      .take(50)
      .map { p ->
        val name = patientName(p.patientId) ?: p.patientId.toString().take(8)
        PickerOption(p.id!!, "$name · ${p.status}", "INR ${p.requestedAmount} · requested ${p.requestedAt}")
      }

  // ---------------------------------------------------------------------------
  // Output review / task / worklist linking
  // ---------------------------------------------------------------------------
  @Transactional(readOnly = true)
  fun outputs(
    hospitalId: UUID,
    outputType: String?,
    status: String?,
    worklist: String?,
    limit: Int = 100,
  ): List<AiOutputView> {
    val rows =
      when {
        !worklist.isNullOrBlank() -> outputRepository.findByHospitalIdAndWorklistOrderByCreatedAtDesc(hospitalId, worklist.trim())
        !outputType.isNullOrBlank() -> outputRepository.findByHospitalIdAndOutputTypeOrderByCreatedAtDesc(hospitalId, outputType.trim().uppercase())
        !status.isNullOrBlank() -> outputRepository.findByHospitalIdAndHumanReviewStatusOrderByCreatedAtDesc(hospitalId, status.trim().uppercase())
        else -> outputRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      }
    return rows
      .filter { outputType.isNullOrBlank() || it.outputType.equals(outputType.trim(), ignoreCase = true) }
      .filter { status.isNullOrBlank() || it.humanReviewStatus.equals(status.trim(), ignoreCase = true) }
      .take(limit.coerceIn(1, 500))
      .map { AiOutputView.from(it, objectMapper) }
  }

  @Transactional(readOnly = true)
  fun output(
    id: UUID,
    hospitalId: UUID,
  ): AiOutputView = AiOutputView.from(findOutput(id, hospitalId), objectMapper)

  @Transactional
  fun reviewOutput(
    id: UUID,
    hospitalId: UUID,
    status: String,
    notes: String?,
    editedOutputText: String?,
    actorId: UUID?,
  ): AiOutputView {
    val output = findOutput(id, hospitalId)
    val next =
      when (status.trim().uppercase()) {
        "APPROVED", "APPROVE" -> "APPROVED"
        "REJECTED", "REJECT" -> "REJECTED"
        "EDITED", "EDIT" -> "EDITED"
        else -> throw IllegalArgumentException("AI_OUTPUT_REVIEW_STATUS_INVALID")
      }
    if (next == "REJECTED" && notes.isNullOrBlank()) throw IllegalArgumentException("AI_OUTPUT_REJECT_REASON_REQUIRED")
    if (next == "EDITED") {
      val edited = editedOutputText?.trim()
      if (edited.isNullOrBlank()) throw IllegalArgumentException("AI_OUTPUT_EDITED_TEXT_REQUIRED")
      output.outputText = edited.take(20000)
    }
    output.humanReviewStatus = next
    output.reviewedBy = actorId
    output.reviewedAt = Instant.now()
    output.reviewNotes = notes?.trim()?.take(400)
    output.updatedBy = actorId
    val saved = outputRepository.save(output)
    // Keep the linked HITL approval row in sync so both queues tell the same story.
    val approval =
      saved.approvalId?.let { hitlApprovalRepository.findById(it).orElse(null) }
        ?: hitlApprovalRepository.findFirstByHospitalIdAndSubjectTypeAndSubjectRefOrderByCreatedAtDesc(hospitalId, "ai_output", saved.id.toString())
    if (approval != null && approval.status == "PENDING") {
      approval.status = if (next == "REJECTED") "REJECTED" else "APPROVED"
      approval.decidedBy = actorId
      approval.decidedAt = Instant.now()
      approval.decisionReason = notes?.trim()?.take(400) ?: "reviewed via AI output audit"
      approval.updatedBy = actorId
      hitlApprovalRepository.save(approval)
    }
    return AiOutputView.from(saved, objectMapper)
  }

  @Transactional
  fun linkTask(
    id: UUID,
    hospitalId: UUID,
    input: WorkflowTaskLinkInput,
    actorId: UUID,
  ): Map<String, Any?> {
    val output = findOutput(id, hospitalId)
    val title = input.title?.trim()?.takeIf { it.isNotBlank() } ?: "Review AI ${output.outputType.lowercase().replace('_', ' ')}"
    val description =
      input.description?.trim()?.takeIf { it.isNotBlank() }
        ?: listOfNotNull(
          output.outputText?.take(600),
          "AI output ${output.id} · model ${output.modelKey}@${output.modelVersion} · prompt ${output.promptVersion} · confidence ${output.confidence ?: "-"}",
        ).joinToString("\n")
    val task =
      taskService.createTask(
        TaskCreateDto(
          hospitalId = hospitalId,
          title = title,
          description = description,
          assigneeId = input.assigneeId,
          assignerId = actorId,
          priority =
            input.priority
              ?.trim()
              ?.lowercase()
              ?.takeIf { it in setOf("low", "normal", "high", "urgent", "critical") } ?: "normal",
          dueAt = input.dueAt,
          relatedType = "AI_OUTPUT",
          relatedId = output.id,
          links = listOf(TaskLinkDto(subjectType = "ai_output", subjectId = output.id)),
        ),
        actorId,
      )
    output.taskId = task.id
    output.linkedAt = Instant.now()
    output.updatedBy = actorId
    val saved = outputRepository.save(output)
    return mapOf("output" to AiOutputView.from(saved, objectMapper), "task" to task)
  }

  @Transactional
  fun assignWorklist(
    id: UUID,
    hospitalId: UUID,
    worklist: String,
    status: String?,
    actorId: UUID?,
  ): AiOutputView {
    val output = findOutput(id, hospitalId)
    val name = worklist.trim().take(80)
    if (name.isBlank()) throw IllegalArgumentException("AI_WORKLIST_REQUIRED")
    val nextStatus = (status?.trim()?.uppercase() ?: output.worklistStatus ?: "OPEN")
    if (nextStatus !in setOf("OPEN", "IN_PROGRESS", "DONE")) throw IllegalArgumentException("AI_WORKLIST_STATUS_INVALID")
    output.worklist = name
    output.worklistStatus = nextStatus
    output.linkedAt = Instant.now()
    output.updatedBy = actorId
    return AiOutputView.from(outputRepository.save(output), objectMapper)
  }

  @Transactional(readOnly = true)
  fun worklist(
    hospitalId: UUID,
    name: String,
  ): List<AiOutputView> =
    outputRepository.findByHospitalIdAndWorklistOrderByCreatedAtDesc(hospitalId, name.trim().take(80)).map { AiOutputView.from(it, objectMapper) }

  @Transactional(readOnly = true)
  fun printHtml(
    id: UUID,
    hospitalId: UUID,
  ): String {
    val view = output(id, hospitalId)
    val title = view.outputType.replace('_', ' ')
    val meta =
      listOf(
        "Model: ${view.modelKey}@${view.modelVersion}",
        "Prompt: ${view.promptVersion}",
        "Provider: ${view.provider}",
        "Language: ${IndianLanguages.name(view.language)}",
        "Confidence: ${view.confidence ?: "-"}%",
        "Risk: ${view.riskClass}",
        "Human review: ${view.humanReviewStatus}",
        "Worklist: ${view.worklist ?: "-"} · Task: ${view.taskId ?: "-"}",
        "Created: ${view.createdAt ?: "-"}",
      ).joinToString(" · ")
    val body = escapeHtml(view.outputText ?: view.structured?.toString() ?: "")
    return """
      <!doctype html>
      <html lang="${escapeHtml(view.language)}">
      <head>
        <meta charset="utf-8" />
        <title>${escapeHtml(title)}</title>
        <style>
          body { font-family: Arial, sans-serif; margin: 32px; color: #111; line-height: 1.5; }
          h1 { font-size: 20px; margin-bottom: 4px; }
          .meta { font-size: 12px; color: #555; border-bottom: 1px solid #ccc; padding-bottom: 10px; margin-bottom: 18px; }
          pre { white-space: pre-wrap; font-family: inherit; font-size: 14px; }
          .disclaimer { margin-top: 24px; font-size: 12px; color: #555; border-top: 1px solid #ccc; padding-top: 10px; }
          @media print { button { display: none; } }
        </style>
      </head>
      <body>
        <button onclick="window.print()">Print</button>
        <h1>${escapeHtml(title)}</h1>
        <div class="meta">${escapeHtml(meta)}</div>
        <pre>$body</pre>
        <div class="disclaimer">AI-generated draft stored in the audit trail. Clinician / authorised reviewer
        sign-off is required before clinical or financial use.</div>
      </body>
      </html>
      """.trimIndent()
  }

  @Transactional(readOnly = true)
  fun exportCsv(
    hospitalId: UUID,
    outputType: String?,
  ): String {
    val rows = outputs(hospitalId, outputType, null, null, 500)
    val header =
      "id,createdAt,outputType,sourceType,sourceId,modelKey,modelVersion,promptVersion,provider," +
        "confidence,riskClass,humanReviewStatus,worklist,taskId,outputText"
    val lines =
      rows.map { row ->
        listOf(
          row.id?.toString() ?: "",
          row.createdAt?.toString() ?: "",
          row.outputType,
          row.sourceType ?: "",
          row.sourceId?.toString() ?: "",
          row.modelKey,
          row.modelVersion,
          row.promptVersion,
          row.provider,
          row.confidence?.toString() ?: "",
          row.riskClass,
          row.humanReviewStatus,
          row.worklist ?: "",
          row.taskId?.toString() ?: "",
          row.outputText ?: "",
        ).joinToString(",") { csvCell(it) }
      }
    return (listOf(header) + lines).joinToString("\n")
  }

  // ---------------------------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------------------------
  private fun findOutput(
    id: UUID,
    hospitalId: UUID,
  ): AiOutputRecord = outputRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("AI_OUTPUT_NOT_FOUND")

  private fun patientName(patientId: UUID?): String? =
    patientId
      ?.let { patientRecordRepository.findById(it).orElse(null) }
      ?.let { "${it.firstName} ${it.lastName}".trim().takeIf { name -> name.isNotBlank() } }

  private fun saveOutput(
    hospitalId: UUID,
    outputType: String,
    sourceType: String?,
    sourceId: UUID?,
    patientId: UUID?,
    encounterId: UUID?,
    admissionId: UUID?,
    modelKey: String,
    modelVersion: String,
    promptVersion: String,
    provider: String,
    language: String,
    riskClass: String,
    confidence: BigDecimal,
    inputSummary: String?,
    redactedInput: String?,
    outputText: String,
    structured: Any?,
    actorId: UUID?,
  ): AiOutputRecord {
    val saved =
      outputRepository.save(
        AiOutputRecord(
          hospitalId = hospitalId,
          outputType = outputType,
          sourceType = sourceType,
          sourceId = sourceId,
          patientId = patientId,
          encounterId = encounterId,
          admissionId = admissionId,
          modelKey = modelKey,
          modelVersion = modelVersion,
          promptVersion = promptVersion,
          provider = provider,
          language = language,
          riskClass = riskClass,
          confidence = confidence.setScale(2, RoundingMode.HALF_UP),
          inputSummary = inputSummary?.take(1000),
          redactedInput = redactedInput?.take(4000),
          outputText = outputText.take(20000),
          structuredJson = structured?.let { if (it is String) it else objectMapper.writeValueAsString(it) },
          humanReviewStatus = "PENDING",
        ).also { it.createdBy = actorId },
      )
    if (saved.riskClass in setOf("HIGH", "CRITICAL") || saved.outputType == "DISCHARGE_SUMMARY") {
      val approvalRisk = if (saved.riskClass in setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")) saved.riskClass else "MEDIUM"
      val approval =
        hitlApprovalRepository.save(
          HitlApproval(
            hospitalId = hospitalId,
            subjectType = "ai_output",
            subjectRef = saved.id.toString(),
            summary = "Review ${saved.outputType.lowercase().replace('_', ' ')}: ${outputText.replace(Regex("\\s+"), " ").take(320)}",
            riskClass = approvalRisk,
            requestedBy = actorId,
          ).also { it.createdBy = actorId },
        )
      saved.approvalId = approval.id
      return outputRepository.save(saved)
    }
    return saved
  }

  private fun tryLlm(
    system: String,
    user: String,
    structured: Boolean,
    hospitalId: UUID,
  ): LlmResult? {
    val model = modelConfigRepository.findByEnabledAndIsDefaultTrue(true) ?: return null
    if (model.provider.equals("ECHO", ignoreCase = true)) return null
    val provider =
      try {
        aiModelRouter.providerFor(model.provider)
      } catch (_: Exception) {
        return null
      }
    val redacted = redactor.redact(user).text
    return try {
      val intent = AiIntent(AiIntentType.CHAT)
      val completion =
        if (structured) {
          provider.completeStructured(model, system, listOf(AiChatMessage("user", redacted)), intent, redacted, hospitalId)
        } else {
          provider.complete(model, system, listOf(AiChatMessage("user", redacted)), intent, redacted, hospitalId)
        }
      val safe = redactor.redact(completion.text).text.trim()
      if (safe.isBlank()) null else LlmResult(safe, model.name, model.modelName ?: "1.0", provider.id())
    } catch (e: Exception) {
      logger.warn { "AI provider fallback to local template for $hospitalId: ${e.message}" }
      null
    }
  }

  private fun viewInsight(entity: AiForecastInsight): ForecastInsightView =
    ForecastInsightView(
      id = entity.id,
      forecastType = entity.forecastType,
      horizonHours = entity.horizonHours,
      generatedAt = entity.generatedAt,
      summary = entity.summary,
      explanation = entity.explanation?.lines()?.filter { it.isNotBlank() } ?: emptyList(),
      confidence = entity.confidence,
      metrics = entity.metricsJson?.let { runCatching { objectMapper.readTree(it) }.getOrNull() },
      basis = entity.basisJson?.let { runCatching { objectMapper.readTree(it) }.getOrNull()?.map { it.asText() } } ?: emptyList(),
      modelVersion = entity.modelVersion,
      promptVersion = entity.promptVersion,
    )

  private fun band(
    score: Int,
    high: Int,
    medium: Int,
  ): String =
    when {
      score >= high -> "HIGH"
      score >= medium -> "MEDIUM"
      else -> "LOW"
    }

  private fun escapeHtml(value: String): String =
    value
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")

  private fun csvCell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""
}
