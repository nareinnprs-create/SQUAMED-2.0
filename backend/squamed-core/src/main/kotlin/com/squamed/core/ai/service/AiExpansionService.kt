package com.squamed.core.ai.service

import com.squamed.core.ai.domain.BedOccupancyForecast
import com.squamed.core.ai.domain.CodingSuggestion
import com.squamed.core.ai.domain.DenialPrediction
import com.squamed.core.ai.domain.InventoryForecast
import com.squamed.core.ai.domain.NoShowPrediction
import com.squamed.core.ai.domain.RevenueLeakageFinding
import com.squamed.core.ai.repository.BedOccupancyForecastRepository
import com.squamed.core.ai.repository.CodingSuggestionRepository
import com.squamed.core.ai.repository.DenialPredictionRepository
import com.squamed.core.ai.repository.InventoryForecastRepository
import com.squamed.core.ai.repository.NoShowPredictionRepository
import com.squamed.core.ai.repository.RevenueLeakageFindingRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.encounter.repository.DiagnosisRepository
import com.squamed.core.hospitalconfig.repository.BedRepository
import com.squamed.core.insurance.repository.ClaimRepository
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.pharmacy.repository.DispensationRepository
import com.squamed.core.pharmacy.repository.PharmacyStockRepository
import com.squamed.core.scheduling.repository.AppointmentRepository
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.util.UUID
import kotlin.math.ceil

// E2: rule/statistical AI expansion models. Deterministic and explainable; no external LLM required.
@Service
class AiExpansionService(
  private val codingSuggestionRepository: CodingSuggestionRepository,
  private val denialPredictionRepository: DenialPredictionRepository,
  private val noShowPredictionRepository: NoShowPredictionRepository,
  private val bedForecastRepository: BedOccupancyForecastRepository,
  private val inventoryForecastRepository: InventoryForecastRepository,
  private val leakageRepository: RevenueLeakageFindingRepository,
  private val diagnosisRepository: DiagnosisRepository,
  private val invoiceRepository: InvoiceRepository,
  private val claimRepository: ClaimRepository,
  private val appointmentRepository: AppointmentRepository,
  private val bedRepository: BedRepository,
  private val admissionRepository: AdmissionRepository,
  private val pharmacyStockRepository: PharmacyStockRepository,
  private val dispensationRepository: DispensationRepository,
) {
  companion object {
    private data class CodingRule(
      val keywords: List<String>,
      val code: String,
      val description: String,
    )

    private val CODING_RULES =
      listOf(
        CodingRule(listOf("diabetes", "diabetic", "hyperglycemia"), "E11.9", "Type 2 diabetes mellitus without complications"),
        CodingRule(listOf("hypertension", "high blood pressure", "htn"), "I10", "Essential (primary) hypertension"),
        CodingRule(listOf("asthma", "wheeze", "wheezing"), "J45.9", "Asthma, unspecified"),
        CodingRule(listOf("pneumonia", "consolidation"), "J18.9", "Pneumonia, unspecified organism"),
        CodingRule(listOf("cough", "upper respiratory", "common cold", "uri"), "J06.9", "Acute upper respiratory infection, unspecified"),
        CodingRule(listOf("fever", "pyrexia", "febrile"), "R50.9", "Fever, unspecified"),
        CodingRule(listOf("chest pain"), "R07.9", "Chest pain, unspecified"),
        CodingRule(listOf("fracture"), "S82.9", "Fracture of lower leg, part unspecified"),
        CodingRule(listOf("appendicitis", "appendectomy"), "K37", "Unspecified appendicitis"),
        CodingRule(listOf("gastritis", "abdominal pain", "epigastric"), "K29.7", "Gastritis, unspecified"),
        CodingRule(listOf("anemia", "anaemia", "low hemoglobin"), "D64.9", "Anaemia, unspecified"),
        CodingRule(listOf("migraine", "headache"), "G43.9", "Migraine, unspecified"),
        CodingRule(listOf("uti", "urinary tract", "dysuria"), "N39.0", "Urinary tract infection, site not specified"),
        CodingRule(listOf("pregnancy", "antenatal", "prenatal"), "Z34.9", "Supervision of normal pregnancy, unspecified"),
        CodingRule(listOf("covid", "sars-cov-2"), "U07.1", "COVID-19"),
        CodingRule(listOf("dengue"), "A97.9", "Dengue fever, unspecified"),
        CodingRule(listOf("typhoid"), "A01.0", "Typhoid fever"),
        CodingRule(listOf("malaria"), "B54", "Unspecified malaria"),
        CodingRule(listOf("laceration", "open wound", "injury"), "T14.1", "Open wound of unspecified body region"),
        CodingRule(listOf("osteoarthritis", "knee pain", "joint pain"), "M17.9", "Osteoarthritis of knee, unspecified"),
        CodingRule(listOf("copd", "emphysema", "chronic bronchitis"), "J44.9", "Chronic obstructive pulmonary disease, unspecified"),
        CodingRule(listOf("heart failure", "cardiac failure"), "I50.9", "Heart failure, unspecified"),
        CodingRule(listOf("stroke", "cerebral infarct"), "I63.9", "Cerebral infarction, unspecified"),
        CodingRule(listOf("sepsis", "septic"), "A41.9", "Sepsis, unspecified organism"),
        CodingRule(listOf("tonsillitis", "sore throat"), "J03.9", "Acute tonsillitis, unspecified"),
        CodingRule(listOf("otitis", "ear pain"), "H66.9", "Otitis media, unspecified"),
        CodingRule(listOf("conjunctivitis", "eye redness"), "H10.9", "Unspecified conjunctivitis"),
        CodingRule(listOf("dermatitis", "rash"), "L30.9", "Dermatitis, unspecified"),
        CodingRule(listOf("back pain", "lumbago"), "M54.5", "Low back pain"),
        CodingRule(listOf("hypothyroid"), "E03.9", "Hypothyroidism, unspecified"),
        CodingRule(listOf("obesity"), "E66.9", "Obesity, unspecified"),
        CodingRule(listOf("tuberculosis", "pulmonary tb"), "A15.9", "Respiratory tuberculosis, unspecified"),
      )
  }

  @Transactional
  fun codingAssist(
    hospitalId: UUID,
    encounterId: UUID?,
    clinicalText: String?,
    actorId: UUID?,
  ): List<CodingSuggestion> {
    val diagnosisText =
      encounterId
        ?.let { diagnosisRepository.findByEncounterIdAndIsActiveTrue(it) }
        ?.joinToString(" ") { "${it.name} ${it.code}" }
        .orEmpty()
    val text = listOfNotNull(clinicalText, diagnosisText).joinToString(" ").trim()
    require(text.isNotBlank()) { "AI_CODING_TEXT_REQUIRED" }
    val normalized = text.lowercase()
    val matches =
      CODING_RULES.mapNotNull { rule ->
        val hits = rule.keywords.filter { normalized.contains(it) }
        if (hits.isEmpty()) null else Triple(rule, hits, hits.size)
      }
    val suggestions = mutableListOf<CodingSuggestion>()
    matches.forEach { (rule, hits, hitCount) ->
      val confidence = BigDecimal.valueOf((0.78 + 0.04 * (hitCount - 1)).coerceAtMost(0.95)).setScale(2, RoundingMode.HALF_UP)
      suggestions +=
        CodingSuggestion(
          hospitalId = hospitalId,
          encounterId = encounterId,
          clinicalText = text.take(4000),
          suggestedCode = rule.code,
          codeSystem = "ICD-10",
          description = rule.description,
          confidence = confidence,
          rationale = "matched keywords: ${hits.joinToString(", ")}",
        ).also { it.createdBy = actorId }
    }
    if (encounterId != null) {
      diagnosisRepository
        .findByEncounterIdAndIsActiveTrue(encounterId)
        .filter { existing -> suggestions.none { it.suggestedCode == existing.code } }
        .forEach { existing ->
          suggestions +=
            CodingSuggestion(
              hospitalId = hospitalId,
              encounterId = encounterId,
              clinicalText = text.take(4000),
              suggestedCode = existing.code,
              codeSystem = existing.system.ifBlank { "ICD-10" },
              description = existing.name,
              confidence = BigDecimal("0.99"),
              rationale = "already documented on the encounter",
            ).also { it.createdBy = actorId }
        }
    }
    if (suggestions.isEmpty()) {
      suggestions +=
        CodingSuggestion(
          hospitalId = hospitalId,
          encounterId = encounterId,
          clinicalText = text.take(4000),
          suggestedCode = "R69",
          codeSystem = "ICD-10",
          description = "Illness, unspecified",
          confidence = BigDecimal("0.35"),
          rationale = "no specific keyword matched; coder review required",
        ).also { it.createdBy = actorId }
    }
    return codingSuggestionRepository.saveAll(suggestions)
  }

  @Transactional(readOnly = true)
  fun codingSuggestions(hospitalId: UUID): List<CodingSuggestion> = codingSuggestionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)

  @Transactional
  fun reviewCodingSuggestion(
    id: UUID,
    hospitalId: UUID,
    decision: String,
    actorId: UUID?,
  ): CodingSuggestion {
    val suggestion = codingSuggestionRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("AI_CODING_SUGGESTION_NOT_FOUND")
    suggestion.status =
      when (decision.trim().uppercase()) {
        "ACCEPT", "ACCEPTED" -> "ACCEPTED"
        "REJECT", "REJECTED" -> "REJECTED"
        else -> throw IllegalArgumentException("AI_CODING_DECISION_INVALID")
      }
    suggestion.reviewedBy = actorId
    suggestion.reviewedAt = Instant.now()
    suggestion.updatedBy = actorId
    return codingSuggestionRepository.save(suggestion)
  }

  @Transactional
  fun scanDenialPredictions(
    hospitalId: UUID,
    actorId: UUID?,
  ): List<DenialPrediction> {
    val invoices = invoiceRepository.findAllForHospital(hospitalId)
    val claims = claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).associateBy { it.invoiceId }
    val now = Instant.now()
    val rows =
      invoices.mapNotNull { invoice ->
        val invoiceId = invoice.id ?: return@mapNotNull null
        val claim = claims[invoiceId]
        val relevant =
          invoice.status in setOf("unpaid", "partially_paid", "issued") || (claim != null && claim.status !in setOf("SETTLED", "PAID", "CANCELLED"))
        if (!relevant) return@mapNotNull null
        var score = 0
        val factors = mutableListOf<String>()
        if (invoice.amountDueInr > BigDecimal.ZERO) {
          score += 20
          factors += "amount due ${invoice.amountDueInr}"
          if (invoice.totalInr > BigDecimal.ZERO) {
            val dueRatio = invoice.amountDueInr.divide(invoice.totalInr, 2, RoundingMode.HALF_UP)
            score += dueRatio.multiply(BigDecimal(20)).toInt()
            factors += "due ratio ${dueRatio.multiply(BigDecimal(100)).toInt()}%"
          }
        }
        if (invoice.status == "unpaid") {
          score += 15
          factors += "invoice unpaid"
        }
        if (invoice.insuranceClaimStatus.isNullOrBlank() && claim == null) {
          score += 10
          factors += "no claim assembled"
        }
        if (claim != null) {
          if (claim.icdCodes.isNullOrBlank()) {
            score += 15
            factors += "claim missing diagnosis codes"
          }
          if (claim.status == "DENIED") {
            score += 35
            factors += "claim denied"
          }
          if (claim.submittedAt == null) {
            score += 10
            factors += "claim not submitted"
          }
          if (claim.denialRisk >= 50) {
            score += claim.denialRisk / 2
            factors += "existing claim denial risk ${claim.denialRisk}"
          }
        }
        if (invoice.amountDueInr > BigDecimal.ZERO && Duration.between(invoice.issuedAt, now).toDays() > 30) {
          score += 15
          factors += "aged receivable over 30 days"
        }
        if (invoice.totalInr >= BigDecimal("50000")) {
          score += 5
          factors += "high value invoice"
        }
        val bounded = score.coerceIn(0, 99)
        DenialPrediction(
          hospitalId = hospitalId,
          invoiceId = invoiceId,
          claimId = claim?.id,
          riskScore = bounded,
          riskBand = band(bounded, 60, 30),
          factors = factors.joinToString("; ").ifBlank { "no risk factors detected" },
          predictedAt = now,
        ).also { it.createdBy = actorId }
      }
    return denialPredictionRepository.saveAll(rows)
  }

  @Transactional(readOnly = true)
  fun denialPredictions(hospitalId: UUID): List<DenialPrediction> = denialPredictionRepository.findByHospitalIdOrderByRiskScoreDescPredictedAtDesc(hospitalId)

  @Transactional
  fun scanNoShowPredictions(
    hospitalId: UUID,
    actorId: UUID?,
  ): List<NoShowPrediction> {
    val now = Instant.now()
    val appointments = appointmentRepository.pageFirst(hospitalId, null, null, null, PageRequest.of(0, 500))
    val rows =
      appointments
        .filter { it.scheduledStart.isAfter(now) && it.status in setOf("scheduled", "confirmed") }
        .map { appointment ->
          var score = 0
          val factors = mutableListOf<String>()
          val priorNoShows = appointmentRepository.countByPatientIdAndStatus(appointment.patientId, "no-show")
          if (priorNoShows > 0) {
            score += (priorNoShows.toInt() * 12).coerceAtMost(36)
            factors += "prior no-shows $priorNoShows"
          }
          val leadDays = Duration.between(now, appointment.scheduledStart).toDays()
          if (leadDays > 14) {
            score += 10
            factors += "booked more than 14 days ahead"
          }
          if (appointment.appointmentType.contains("follow", ignoreCase = true)) {
            score += 5
            factors += "follow-up appointment"
          }
          if (appointment.telemedicine) {
            score -= 5
            factors += "telemedicine visit"
          }
          if (appointment.reason.isNullOrBlank()) {
            score += 5
            factors += "no reason recorded"
          }
          val createdAt = appointment.createdAt
          if (createdAt != null && Duration.between(createdAt, now).toDays() > 7) {
            score += 8
            factors += "booked over a week ago"
          }
          if (appointment.priority.equals("routine", ignoreCase = true)) {
            score += 3
          }
          val bounded = score.coerceIn(0, 99)
          NoShowPrediction(
            hospitalId = hospitalId,
            appointmentId = appointment.id!!,
            riskScore = bounded,
            riskBand = band(bounded, 50, 25),
            factors = factors.joinToString("; ").ifBlank { "no risk factors detected" },
            predictedAt = now,
          ).also { it.createdBy = actorId }
        }
    return noShowPredictionRepository.saveAll(rows)
  }

  @Transactional(readOnly = true)
  fun noShowPredictions(hospitalId: UUID): List<NoShowPrediction> = noShowPredictionRepository.findByHospitalIdOrderByRiskScoreDescPredictedAtDesc(hospitalId)

  @Transactional
  fun forecastBeds(
    hospitalId: UUID,
    horizonHours: Int,
    actorId: UUID?,
  ): BedOccupancyForecast {
    val horizon = horizonHours.coerceIn(1, 168)
    val beds = bedRepository.findByHospitalId(hospitalId)
    val total = beds.size
    val occupied = beds.count { it.status.equals("occupied", ignoreCase = true) }
    val admissions = admissionRepository.findAllByHospital(hospitalId)
    val now = Instant.now()
    val windowStart = now.minus(Duration.ofDays(7))
    val recentAdmissions = admissions.count { it.admittedAt != null && it.admittedAt!!.isAfter(windowStart) }
    val avgDailyAdmissions = BigDecimal.valueOf(recentAdmissions.toLong()).divide(BigDecimal.valueOf(7), 4, RoundingMode.HALF_UP)
    val admissionsExpected =
      avgDailyAdmissions
        .multiply(BigDecimal.valueOf(horizon.toLong()))
        .divide(BigDecimal.valueOf(24), 2, RoundingMode.HALF_UP)
    val dischargesExpected =
      admissions
        .count { admission ->
          admission.status == "admitted" &&
            admission.expectedDischargeAt != null &&
            admission.expectedDischargeAt!!.isAfter(now) &&
            admission.expectedDischargeAt!!.isBefore(now.plus(Duration.ofHours(horizon.toLong())))
        }.let { BigDecimal.valueOf(it.toLong()).setScale(2, RoundingMode.HALF_UP) }
    val forecastOccupied =
      BigDecimal
        .valueOf(occupied.toLong())
        .add(admissionsExpected)
        .subtract(dischargesExpected)
        .setScale(0, RoundingMode.HALF_UP)
        .toInt()
        .coerceIn(0, total)
    val pct =
      if (total == 0) {
        BigDecimal.ZERO
      } else {
        BigDecimal
          .valueOf(forecastOccupied.toLong() * 100)
          .divide(BigDecimal.valueOf(total.toLong()), 2, RoundingMode.HALF_UP)
      }
    val saved =
      BedOccupancyForecast(
        hospitalId = hospitalId,
        generatedAt = now,
        horizonHours = horizon,
        bedsTotal = total,
        bedsOccupiedNow = occupied,
        forecastOccupied = forecastOccupied,
        forecastOccupancyPct = pct,
        admissionsExpected = admissionsExpected,
        dischargesExpected = dischargesExpected,
        basis =
          "7-day admission run-rate ${avgDailyAdmissions.setScale(2, RoundingMode.HALF_UP)}/day over ${horizon}h; " +
            "expected discharges from discharge plans inside the horizon; current occupancy $occupied/$total",
      ).also { it.createdBy = actorId }
    return bedForecastRepository.save(saved)
  }

  @Transactional(readOnly = true)
  fun latestBedForecast(hospitalId: UUID): BedOccupancyForecast? = bedForecastRepository.findTopByHospitalIdOrderByGeneratedAtDesc(hospitalId)

  @Transactional
  fun forecastInventory(
    hospitalId: UUID,
    actorId: UUID?,
  ): List<InventoryForecast> {
    val now = Instant.now()
    val since = now.minus(Duration.ofDays(30))
    val stock = pharmacyStockRepository.findByIsActiveTrue(hospitalId)
    val usageByName =
      dispensationRepository
        .findAllForHospital(hospitalId)
        .filter { it.dispensedAt != null && it.dispensedAt!!.isAfter(since) && it.status != "cancelled" }
        .groupBy { it.drugName.trim().lowercase() }
        .mapValues { (_, rows) -> rows.sumOf { it.quantity } }
    val byDrug = stock.groupBy { it.drugName.trim() }
    val rows =
      byDrug.map { (drugName, batches) ->
        val currentStock = batches.sumOf { it.quantityOnHand }
        val reorderLevel = batches.maxOfOrNull { it.reorderLevel } ?: 10
        val itemRef = batches.firstNotNullOfOrNull { it.drugId?.toString() ?: it.drugCode } ?: drugName.take(160)
        val usageTotal = usageByName[drugName.lowercase()] ?: 0
        val avgDaily = BigDecimal.valueOf(usageTotal.toLong()).divide(BigDecimal.valueOf(30), 2, RoundingMode.HALF_UP)
        val daysToStockout =
          if (avgDaily > BigDecimal.ZERO) {
            BigDecimal.valueOf(currentStock.toLong()).divide(avgDaily, 2, RoundingMode.HALF_UP)
          } else {
            null
          }
        val risk =
          when {
            currentStock <= reorderLevel || (daysToStockout != null && daysToStockout <= BigDecimal("7")) -> "HIGH"
            daysToStockout != null && daysToStockout <= BigDecimal("14") -> "MEDIUM"
            else -> "LOW"
          }
        val target = avgDaily.multiply(BigDecimal.valueOf(14))
        val suggested = ceil(target.subtract(BigDecimal.valueOf(currentStock.toLong())).toDouble()).toInt().coerceAtLeast(0)
        InventoryForecast(
          hospitalId = hospitalId,
          generatedAt = now,
          itemRef = itemRef.take(160),
          itemName = drugName.take(255),
          currentStock = currentStock,
          avgDailyUsage = avgDaily,
          daysToStockout = daysToStockout,
          reorderSuggestedQty = suggested,
          risk = risk,
          basis = "30-day dispensing usage $usageTotal units; reorder level $reorderLevel; 14-day cover target",
        ).also { it.createdBy = actorId }
      }
    return inventoryForecastRepository.saveAll(rows)
  }

  @Transactional(readOnly = true)
  fun inventoryForecasts(hospitalId: UUID): List<InventoryForecast> =
    inventoryForecastRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId).sortedWith(compareBy({ riskRank(it.risk) }, { it.itemName }))

  @Transactional
  fun scanRevenueLeakage(
    hospitalId: UUID,
    actorId: UUID?,
  ): List<RevenueLeakageFinding> {
    leakageRepository.deleteByHospitalIdAndStatus(hospitalId, "OPEN")
    val now = Instant.now()
    val findings = mutableListOf<RevenueLeakageFinding>()
    val invoices = invoiceRepository.findAllForHospital(hospitalId)
    invoices.forEach { invoice ->
      if (invoice.amountDueInr > BigDecimal.ZERO && Duration.between(invoice.issuedAt, now).toDays() > 30) {
        findings +=
          RevenueLeakageFinding(
            hospitalId = hospitalId,
            findingType = "AGED_RECEIVABLE",
            severity = if (invoice.amountDueInr >= BigDecimal("25000")) "HIGH" else "MEDIUM",
            amountInr = invoice.amountDueInr,
            referenceId = invoice.id,
            referenceRef = invoice.invoiceNumber,
            summary = "Invoice ${invoice.invoiceNumber} has ${invoice.amountDueInr} due for over 30 days",
            detail = "status=${invoice.status}, issuedAt=${invoice.issuedAt}",
          ).also { it.createdBy = actorId }
      }
      if (invoice.discountInr > BigDecimal.ZERO && invoice.discountReason.isNullOrBlank()) {
        findings +=
          RevenueLeakageFinding(
            hospitalId = hospitalId,
            findingType = "UNAPPROVED_DISCOUNT",
            severity = "HIGH",
            amountInr = invoice.discountInr,
            referenceId = invoice.id,
            referenceRef = invoice.invoiceNumber,
            summary = "Invoice ${invoice.invoiceNumber} carries a discount with no reason",
            detail = "discount=${invoice.discountInr}",
          ).also { it.createdBy = actorId }
      }
      if (invoice.status.equals("cancelled", ignoreCase = true) && invoice.amountPaidInr > BigDecimal.ZERO) {
        findings +=
          RevenueLeakageFinding(
            hospitalId = hospitalId,
            findingType = "CANCELLED_PAID_INVOICE",
            severity = "HIGH",
            amountInr = invoice.amountPaidInr,
            referenceId = invoice.id,
            referenceRef = invoice.invoiceNumber,
            summary = "Cancelled invoice ${invoice.invoiceNumber} still holds a payment",
            detail = "amountPaid=${invoice.amountPaidInr}; refund or credit review required",
          ).also { it.createdBy = actorId }
      }
    }
    claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).forEach { claim ->
      if (claim.status == "DENIED") {
        findings +=
          RevenueLeakageFinding(
            hospitalId = hospitalId,
            findingType = "DENIED_CLAIM_UNRECOVERED",
            severity = "HIGH",
            amountInr = claim.totalAmount,
            referenceId = claim.id,
            referenceRef = claim.claimNumber,
            summary = "Claim ${claim.claimNumber} denied without recovery",
            detail = "claim status DENIED; total=${claim.totalAmount}",
          ).also { it.createdBy = actorId }
      }
      val claimCreatedAt = claim.createdAt
      if (claim.status == "ASSEMBLED" && claim.submittedAt == null && claimCreatedAt != null && Duration.between(claimCreatedAt, now).toDays() > 7) {
        findings +=
          RevenueLeakageFinding(
            hospitalId = hospitalId,
            findingType = "UNSUBMITTED_CLAIM",
            severity = "MEDIUM",
            amountInr = claim.totalAmount,
            referenceId = claim.id,
            referenceRef = claim.claimNumber,
            summary = "Claim ${claim.claimNumber} assembled over 7 days ago and not submitted",
            detail = "total=${claim.totalAmount}",
          ).also { it.createdBy = actorId }
      }
    }
    return leakageRepository.saveAll(findings)
  }

  @Transactional(readOnly = true)
  fun leakageFindings(
    hospitalId: UUID,
    status: String?,
  ): List<RevenueLeakageFinding> =
    if (status.isNullOrBlank()) {
      leakageRepository.findByHospitalIdOrderByDetectedAtDesc(hospitalId)
    } else {
      leakageRepository.findByHospitalIdAndStatusOrderByDetectedAtDesc(hospitalId, status.uppercase())
    }

  @Transactional
  fun updateLeakageFinding(
    id: UUID,
    hospitalId: UUID,
    status: String,
    actorId: UUID?,
  ): RevenueLeakageFinding {
    val finding = leakageRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("AI_LEAKAGE_FINDING_NOT_FOUND")
    val next = status.trim().uppercase()
    require(next in setOf("OPEN", "ACKNOWLEDGED", "RESOLVED")) { "AI_LEAKAGE_STATUS_INVALID" }
    finding.status = next
    finding.updatedBy = actorId
    return leakageRepository.save(finding)
  }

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

  private fun riskRank(risk: String): Int =
    when (risk) {
      "HIGH" -> 0
      "MEDIUM" -> 1
      else -> 2
    }
}
