package com.squamed.core.medsafety.service

import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.encounter.repository.PrescriptionRepository
import com.squamed.core.encounter.repository.VitalSignRepository
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.laboratory.repository.LabTestRequestRepository
import com.squamed.core.masterdata.domain.Drug
import com.squamed.core.masterdata.repository.DrugRepository
import com.squamed.core.medsafety.api.CpoeCheckDto
import com.squamed.core.medsafety.api.CpoeCheckResultView
import com.squamed.core.medsafety.api.DrugSearchView
import com.squamed.core.medsafety.api.MedSafetyCheckDto
import com.squamed.core.medsafety.api.MedSafetyFindingView
import com.squamed.core.medsafety.api.MedSafetyOverrideDto
import com.squamed.core.medsafety.api.MedSafetyOverrideView
import com.squamed.core.medsafety.api.MedSafetyResultView
import com.squamed.core.medsafety.api.OverrideKpiRowView
import com.squamed.core.medsafety.api.PaediatricDoseView
import com.squamed.core.medsafety.api.RenalDoseAdjustmentView
import com.squamed.core.medsafety.api.ResolvedDrugView
import com.squamed.core.medsafety.domain.IndiaDrugRules
import com.squamed.core.medsafety.repository.AllergenClassMapRepository
import com.squamed.core.medsafety.repository.DoseRuleRepository
import com.squamed.core.medsafety.repository.DrugAliasRepository
import com.squamed.core.medsafety.repository.InteractionRuleRepository
import com.squamed.core.medsafety.repository.SafetyOverrideRepository
import com.squamed.core.patient.domain.Allergy
import com.squamed.core.patient.repository.AllergyRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.util.UUID

@Service
class MedicationSafetyService(
  private val interactionRuleRepository: InteractionRuleRepository,
  private val doseRuleRepository: DoseRuleRepository,
  private val allergenClassMapRepository: AllergenClassMapRepository,
  private val drugAliasRepository: DrugAliasRepository,
  private val safetyOverrideRepository: SafetyOverrideRepository,
  private val drugRepository: DrugRepository,
  private val allergyRepository: AllergyRepository,
  private val prescriptionRepository: PrescriptionRepository,
  private val vitalSignRepository: VitalSignRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val labTestRequestRepository: LabTestRequestRepository,
  private val tenantResolver: TenantResolver,
  private val meterRegistry: MeterRegistry,
  // §5 risk 2: BLOCK fires only at >= confidence threshold; below it the BLOCK downgrades to WARN.
  @Value("\${squamed.med-safety.block-confidence-threshold:0.90}")
  private val blockConfidenceThreshold: Double,
) {
  private val severityRank = mapOf("NONE" to 0, "INFO" to 1, "WARN" to 2, "BLOCK" to 3)

  private fun maxSeverity(findings: List<MedSafetyFindingView>): String =
    findings.maxOfOrNull { severityRank[it.severity] ?: 0 }?.let { rank -> severityRank.entries.first { it.value == rank }.key } ?: "NONE"

  /** Active master-data drug by id, else by free-text name against code/generic/brand/Indian alias. */
  fun resolveDrug(
    drugId: UUID?,
    name: String?,
  ): Drug? =
    drugId?.let { drugRepository.findById(it).orElse(null)?.takeIf { d -> d.isActive } }
      ?: name?.trim()?.takeIf { it.isNotEmpty() }?.let { n ->
        drugRepository.findFirstByCodeIgnoreCaseAndIsActiveTrue(n)
          ?: drugRepository.findFirstByGenericNameIgnoreCaseAndIsActiveTrue(n)
          ?: drugRepository.findFirstByBrandNameIgnoreCaseAndIsActiveTrue(n)
          ?: drugAliasRepository
            .findFirstByAliasIgnoreCaseAndIsActiveTrue(n)
            ?.let { alias ->
              drugRepository.findFirstByCodeIgnoreCaseAndIsActiveTrue(alias.drugCode)
                ?: drugRepository.findFirstByGenericNameIgnoreCaseAndIsActiveTrue(alias.drugCode)
                ?: drugRepository.findFirstByBrandNameIgnoreCaseAndIsActiveTrue(alias.drugCode)
            }
      }

  fun screenForPrescribing(
    patientId: UUID,
    drugId: UUID,
    indication: String? = null,
    durationDays: Int? = null,
    secondCheckerId: UUID? = null,
    prescriberId: UUID? = null,
  ): MedSafetyResultView =
    check(
      MedSafetyCheckDto(
        patientId = patientId,
        drugIds = listOf(drugId),
        indication = indication,
        durationDays = durationDays,
        secondCheckerId = secondCheckerId,
        prescriberId = prescriberId,
      ),
    )

  fun screenForDispense(
    patientId: UUID,
    drugId: UUID,
    excludePrescriptionId: UUID?,
  ): MedSafetyResultView {
    val rx = excludePrescriptionId?.let { prescriptionRepository.findById(it).orElse(null) }
    return check(
      MedSafetyCheckDto(
        patientId = patientId,
        drugIds = listOf(drugId),
        excludePrescriptionId = excludePrescriptionId,
        indication = rx?.indication,
        durationDays = rx?.durationDays,
        secondCheckerId = rx?.secondCheckerId,
        prescriberId = rx?.prescribedBy,
      ),
    )
  }

  fun scheduleClassFor(drug: Drug?): String = IndiaDrugRules.scheduleClass(drug?.schedule)

  fun isHighAlert(
    drug: Drug?,
    name: String? = null,
  ): Boolean = IndiaDrugRules.isHighAlert(drugText(drug, name))

  fun isChemo(
    drug: Drug?,
    name: String? = null,
  ): Boolean = IndiaDrugRules.isChemo(drugText(drug, name))

  fun isAntibiotic(
    drug: Drug?,
    name: String? = null,
  ): Boolean = IndiaDrugRules.isAntibiotic(drugText(drug, name), drug?.isAntibiotic == true)

  fun isRestrictedAntibiotic(
    drug: Drug?,
    name: String? = null,
  ): Boolean = IndiaDrugRules.isRestrictedAntibiotic(drugText(drug, name))

  private fun drugText(
    drug: Drug?,
    name: String? = null,
  ): String? =
    listOfNotNull(
      name,
      drug?.code,
      drug?.name,
      drug?.genericName,
      drug?.brandName,
      drug?.category,
      drug?.atcCode,
      drug?.ingredients,
    ).joinToString(" ")
      .takeIf { it.isNotBlank() }

  private fun aliasesByCode(): Map<String, List<String>> = drugAliasRepository.findByIsActiveTrue().groupBy({ it.drugCode.trim().lowercase() }, { it.alias })

  private fun resolvedView(
    drug: Drug,
    aliasMap: Map<String, List<String>>,
  ): ResolvedDrugView {
    val aliases = aliasesByCodeMap(drug, aliasMap)
    val text = drugText(drug)
    return ResolvedDrugView(
      id = drug.id,
      code = drug.code,
      name = drug.name,
      genericName = drug.genericName,
      brandName = drug.brandName,
      strength = drug.strength,
      form = drug.form,
      route = drug.route,
      scheduleClass = IndiaDrugRules.scheduleClass(drug.schedule),
      aliases = aliases,
      isAntibiotic = IndiaDrugRules.isAntibiotic(text, drug.isAntibiotic),
      restrictedAntibiotic = IndiaDrugRules.isRestrictedAntibiotic(text),
      isHighAlert = IndiaDrugRules.isHighAlert(text),
      isChemo = IndiaDrugRules.isChemo(text),
    )
  }

  private fun aliasesByCodeMap(
    drug: Drug,
    aliasMap: Map<String, List<String>>,
  ): List<String> = aliasMap[drug.code.trim().lowercase()].orEmpty()

  private fun normalizeKeys(raw: String): List<String> {
    val norm =
      raw
        .trim()
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()
    if (norm.isEmpty()) return emptyList()
    return listOf(norm) + norm.split(" ").filter { it.length >= 4 }
  }

  private fun matchKeys(texts: List<String?>): Set<String> =
    texts
      .filterNotNull()
      .flatMap { normalizeKeys(it) }
      .toSet()

  private fun drugKeys(
    drug: Drug,
    aliasMap: Map<String, List<String>>,
  ): Set<String> = matchKeys(listOf(drug.code, drug.name, drug.genericName, drug.brandName, drug.ingredients) + aliasesByCodeMap(drug, aliasMap))

  @Transactional(readOnly = true)
  fun check(dto: MedSafetyCheckDto): MedSafetyResultView {
    val batch = dto.drugIds.mapNotNull { resolveDrug(it, null) }.distinctBy { it.id }
    val aliasMap = aliasesByCode()
    val findings = mutableListOf<MedSafetyFindingView>()

    // Context: the patient's other active prescriptions (the one being re-checked is excluded
    // so a dispense never fires against itself).
    val contextPrescriptions =
      prescriptionRepository
        .findByPatientId(dto.patientId)
        .filter { it.status == "prescribed" && it.id != dto.excludePrescriptionId }
    val contextDrugs =
      contextPrescriptions
        .mapNotNull { resolveDrug(it.drugId, it.drugName) }
        .distinctBy { it.code }
        .filter { ctx -> batch.none { it.code.equals(ctx.code, ignoreCase = true) } }

    findings += allergyFindings(dto.patientId, batch, aliasMap)
    findings += interactionFindings(batch, contextDrugs, aliasMap)
    findings += duplicateFindings(dto.patientId, dto.excludePrescriptionId, batch, contextDrugs, contextPrescriptions, aliasMap)
    findings += doseFindings(dto, batch, aliasMap)
    findings += renalFindings(dto.patientId, batch, aliasMap)
    findings += stewardshipFindings(dto, batch, contextPrescriptions, aliasMap)
    findings += highAlertFindings(dto, batch, aliasMap)

    return MedSafetyResultView(
      patientId = dto.patientId,
      findings = findings,
      highestSeverity = maxSeverity(findings),
      resolvedDrugs = batch.map { resolvedView(it, aliasMap) },
    )
  }

  @Transactional(readOnly = true)
  fun searchFormulary(query: String): List<DrugSearchView> {
    val term = query.trim().lowercase()
    if (term.length < 2) return emptyList()
    val aliasMap = aliasesByCode()
    return drugRepository
      .findByIsActiveTrue()
      .mapNotNull { drug ->
        val aliases = aliasesByCodeMap(drug, aliasMap)
        val fields =
          listOfNotNull(
            drug.code to "code",
            drug.name to "name",
            drug.genericName to "generic",
            drug.brandName to "brand",
            drug.ingredients to "ingredient",
          ) + aliases.map { it to "indian_brand" }
        val matched = fields.firstOrNull { (value, _) -> value?.lowercase()?.contains(term) == true } ?: return@mapNotNull null
        val text = drugText(drug)
        DrugSearchView(
          id = drug.id,
          code = drug.code,
          name = drug.name,
          genericName = drug.genericName,
          brandName = drug.brandName,
          strength = drug.strength,
          form = drug.form,
          route = drug.route,
          scheduleClass = IndiaDrugRules.scheduleClass(drug.schedule),
          aliases = aliases,
          isAntibiotic = IndiaDrugRules.isAntibiotic(text, drug.isAntibiotic),
          restrictedAntibiotic = IndiaDrugRules.isRestrictedAntibiotic(text),
          isHighAlert = IndiaDrugRules.isHighAlert(text),
          isChemo = IndiaDrugRules.isChemo(text),
          matchReason = matched.second,
        )
      }.sortedWith(compareBy<DrugSearchView> { if (it.code.lowercase().startsWith(term)) 0 else 1 }.thenBy { it.name })
      .take(25)
  }

  // -- India stewardship + high-alert/chemo double-check ---------------------

  private fun stewardshipFindings(
    dto: MedSafetyCheckDto,
    batch: List<Drug>,
    contextPrescriptions: List<com.squamed.core.encounter.domain.Prescription>,
    aliasMap: Map<String, List<String>>,
  ): List<MedSafetyFindingView> {
    if (batch.isEmpty()) return emptyList()
    val out = mutableListOf<MedSafetyFindingView>()
    val activeAntibioticNames =
      contextPrescriptions
        .mapNotNull { rx -> resolveDrug(rx.drugId, rx.drugName) }
        .filter { IndiaDrugRules.isAntibiotic(drugText(it) + " " + aliasesByCodeMap(it, aliasMap).joinToString(" "), it.isAntibiotic) }
        .map { it.code }
    for (drug in batch) {
      val aliasText = aliasesByCodeMap(drug, aliasMap).joinToString(" ")
      val text = listOfNotNull(drugText(drug), aliasText).joinToString(" ")
      if (!IndiaDrugRules.isAntibiotic(text, drug.isAntibiotic)) continue
      val restricted = IndiaDrugRules.isRestrictedAntibiotic(text)
      val label = listOfNotNull(drug.genericName ?: drug.name, drug.brandName).distinct().joinToString(" / ")
      val indication = dto.indication?.trim().orEmpty()
      val duration = dto.durationDays
      if (indication.isEmpty()) {
        out +=
          MedSafetyFindingView(
            type = "STEWARDSHIP",
            severity = if (restricted) "BLOCK" else "WARN",
            drugA = drug.code,
            message =
              if (restricted) {
                "Antibiotic stewardship: indication required for restricted antibiotic $label"
              } else {
                "Antibiotic stewardship: record indication for $label"
              },
          )
      }
      if (duration == null) {
        out +=
          MedSafetyFindingView(
            type = "STEWARDSHIP",
            severity = if (restricted) "BLOCK" else "WARN",
            drugA = drug.code,
            message =
              if (restricted) {
                "Antibiotic stewardship: duration in days required for restricted antibiotic $label"
              } else {
                "Antibiotic stewardship: record duration in days for $label"
              },
          )
      } else if (duration > 7) {
        out +=
          MedSafetyFindingView(
            type = "STEWARDSHIP",
            severity = "WARN",
            drugA = drug.code,
            message = "Antibiotic stewardship: $label course is $duration days (> 7 days); document review",
          )
      }
      if (restricted) {
        out +=
          MedSafetyFindingView(
            type = "STEWARDSHIP",
            severity = "INFO",
            drugA = drug.code,
            message = "Restricted antibiotic $label - stewardship approval/override reason required at prescribing and dispensing",
          )
      }
      if (activeAntibioticNames.isNotEmpty() && activeAntibioticNames.none { it.equals(drug.code, ignoreCase = true) }) {
        out +=
          MedSafetyFindingView(
            type = "STEWARDSHIP",
            severity = "WARN",
            drugA = drug.code,
            message =
              "Antibiotic stewardship: another antibiotic is already active " +
                "(${activeAntibioticNames.joinToString(", ")}); confirm indication for $label",
          )
      }
    }
    return out.distinctBy { Triple(it.type, it.drugA, it.message) }
  }

  private fun highAlertFindings(
    dto: MedSafetyCheckDto,
    batch: List<Drug>,
    aliasMap: Map<String, List<String>>,
  ): List<MedSafetyFindingView> {
    if (batch.isEmpty()) return emptyList()
    val out = mutableListOf<MedSafetyFindingView>()
    val checker = dto.secondCheckerId
    val sameAsPrescriber = checker != null && dto.prescriberId != null && checker == dto.prescriberId
    for (drug in batch) {
      val aliasText = aliasesByCodeMap(drug, aliasMap).joinToString(" ")
      val text = listOfNotNull(drugText(drug), aliasText).joinToString(" ")
      val chemo = IndiaDrugRules.isChemo(text)
      val highAlert = IndiaDrugRules.isHighAlert(text)
      val missingChecker = checker == null || sameAsPrescriber
      if (chemo) {
        out +=
          MedSafetyFindingView(
            type = "CHEMO",
            severity = if (missingChecker) "BLOCK" else "INFO",
            drugA = drug.code,
            message =
              if (missingChecker) {
                "Chemotherapy double-check required: a second checker different from the prescriber is required for ${drug.code}"
              } else {
                "Chemotherapy double-check recorded for ${drug.code}"
              },
          )
      } else if (highAlert) {
        out +=
          MedSafetyFindingView(
            type = "HIGH_ALERT",
            severity = if (missingChecker) "WARN" else "INFO",
            drugA = drug.code,
            message =
              if (missingChecker) {
                "High-alert medication: independent double-check required at prescribing/administration for ${drug.code}"
              } else {
                "High-alert double-check recorded for ${drug.code}"
              },
          )
      }
    }
    return out.distinctBy { Triple(it.type, it.drugA, it.message) }
  }

  // -- allergy: ingredient-level matching on tokens + class expansion + >=4-char substring (01.04 parity) --

  private fun tokensOf(vararg texts: String?): Set<String> =
    texts
      .filterNotNull()
      .flatMap { it.lowercase().split(Regex("[^a-z0-9]+")) }
      .filter { it.length >= 4 }
      .toSet()

  private fun allergyFindings(
    patientId: UUID,
    batch: List<Drug>,
    aliasMap: Map<String, List<String>>,
  ): List<MedSafetyFindingView> {
    if (batch.isEmpty()) return emptyList()
    // SAFETY L49: the NKA sentinel counts as documented and never matches a drug.
    val allergies =
      allergyRepository
        .findByPatientIdAndIsActiveTrue(patientId)
        .filterNot { it.allergen.trim().equals(Allergy.NKA_ALLERGEN, ignoreCase = true) }
    if (allergies.isEmpty()) return emptyList()
    val classMapByToken = allergenClassMapRepository.findAll().groupBy({ it.allergenToken.lowercase() }, { it.ingredientToken.lowercase() })
    return allergies.flatMap { allergy ->
      val allergenRaw = allergy.allergen.trim().lowercase()
      val allergenTokens = tokensOf(allergy.allergen)
      val expanded = allergenTokens.flatMap { classMapByToken[it].orEmpty() }.toSet()
      batch.mapNotNull { drug ->
        val drugTokens =
          tokensOf(drug.code, drug.name, drug.genericName, drug.brandName, drug.ingredients) +
            aliasesByCodeMap(drug, aliasMap).flatMap { tokensOf(it) }
        val matched =
          drugTokens.any { token ->
            token in allergenTokens || token in expanded ||
              (token.length >= 4 && allergenRaw.length >= 4 && (allergenRaw.contains(token) || token.contains(allergenRaw)))
          }
        if (matched) {
          MedSafetyFindingView(
            type = "ALLERGY",
            // §5 rule 4: documented block-severity allergy is not overridable at the gate.
            severity = if (allergy.severity.equals("block", ignoreCase = true)) "BLOCK" else "WARN",
            drugA = drug.code,
            message = "Allergy match: '${allergy.allergen}' vs ${drug.code}",
          )
        } else {
          null
        }
      }
    }
  }

  // -- interactions: pair rules in either orientation, merged across sources --

  private fun interactionFindings(
    batch: List<Drug>,
    contextDrugs: List<Drug>,
    aliasMap: Map<String, List<String>>,
  ): List<MedSafetyFindingView> {
    if (batch.isEmpty()) return emptyList()
    val rules = interactionRuleRepository.findByIsActiveTrue()
    if (rules.isEmpty()) return emptyList()
    val byPair = HashMap<Pair<String, String>, MutableList<InteractionRuleInternal>>()
    for (r in rules) {
      val aKeys = matchKeys(listOf(r.drugACode))
      val bKeys = matchKeys(listOf(r.drugBCode))
      for (a in aKeys) {
        for (b in bKeys) {
          if (a == b) continue
          val key = if (a <= b) a to b else b to a
          val list = byPair.getOrPut(key) { mutableListOf() }
          val internal = InteractionRuleInternal(r.severity, r.confidence, r.source, r.description, r.id)
          if (list.none { it.ruleId == internal.ruleId && it.source == internal.source }) list.add(internal)
        }
      }
    }
    val all = batch + contextDrugs
    val findings = mutableListOf<MedSafetyFindingView>()
    for (i in all.indices) {
      for (j in i + 1 until all.size) {
        val a = all[i]
        val b = all[j]
        if (a.code.equals(b.code, ignoreCase = true)) continue
        // Context-vs-context pairs are not actionable now; only pairs involving a batch drug fire.
        val involvesBatch = i < batch.size || j < batch.size
        if (!involvesBatch) continue
        val aKeys = drugKeys(a, aliasMap)
        val bKeys = drugKeys(b, aliasMap)
        val candidates = mutableListOf<InteractionRuleInternal>()
        for (x in aKeys) {
          for (y in bKeys) {
            if (x == y) continue
            byPair[if (x <= y) x to y else y to x]?.let { candidates += it }
          }
        }
        if (candidates.isEmpty()) continue
        val distinctCandidates = candidates.distinctBy { Triple(it.ruleId, it.source, it.severity) }
        val best = distinctCandidates.maxByOrNull { it.confidence } ?: continue
        var severity = distinctCandidates.maxByOrNull { severityRank[it.severity] ?: 0 }!!.severity
        if (severity == "BLOCK" && best.confidence < blockConfidenceThreshold) severity = "WARN"
        val sources =
          distinctCandidates
            .map { it.source }
            .distinct()
            .sorted()
            .joinToString("+")
        findings +=
          MedSafetyFindingView(
            type = "INTERACTION",
            severity = severity,
            drugA = a.code,
            drugB = b.code,
            message = best.description ?: "Interaction between ${a.code} and ${b.code}",
            source = sources,
            confidence = best.confidence,
            ruleId = best.ruleId,
          )
      }
    }
    return findings.distinctBy { Triple(it.drugA, it.drugB, it.severity) }
  }

  // -- duplicate therapy: same generic or shared ingredient token vs batch/active prescriptions --

  private fun duplicateFindings(
    patientId: UUID,
    excludePrescriptionId: UUID?,
    batch: List<Drug>,
    contextDrugs: List<Drug>,
    contextPrescriptions: List<com.squamed.core.encounter.domain.Prescription>,
    aliasMap: Map<String, List<String>>,
  ): List<MedSafetyFindingView> {
    if (batch.isEmpty()) return emptyList()

    data class Entry(
      val label: String,
      val code: String?,
      val generic: String?,
      val ingredients: Set<String>,
    )

    fun tokensFor(drug: Drug): Set<String> =
      tokensOf(drug.genericName, drug.brandName, drug.ingredients) + aliasesByCodeMap(drug, aliasMap).flatMap { tokensOf(it) }

    val batchEntries = batch.map { Entry(it.code, it.code, it.genericName, tokensFor(it)) }
    val rxEntries =
      contextDrugs
        .filter { ctx -> batch.none { it.code.equals(ctx.code, ignoreCase = true) } }
        .map { Entry(it.code, it.code, it.genericName, tokensFor(it)) } +
        contextPrescriptions
          .filter { rx -> rx.id != excludePrescriptionId && rx.drugId == null }
          .map { Entry(it.drugName, null, null, tokensOf(it.drugName)) }
    val combined = batchEntries + rxEntries
    val findings = mutableListOf<MedSafetyFindingView>()
    for (i in combined.indices) {
      for (j in i + 1 until combined.size) {
        val involvesBatch = i < batchEntries.size || j < batchEntries.size
        if (!involvesBatch) continue
        val a = combined[i]
        val b = combined[j]
        val duplicate =
          (a.code != null && a.code.equals(b.code, ignoreCase = true)) ||
            (!a.generic.isNullOrBlank() && a.generic.equals(b.generic, ignoreCase = true)) ||
            a.ingredients.intersect(b.ingredients).isNotEmpty()
        if (duplicate) {
          findings +=
            MedSafetyFindingView(
              type = "DUPLICATE",
              severity = "WARN",
              drugA = a.label,
              drugB = b.label,
              message = "Duplicate therapy: ${a.label} and ${b.label}",
            )
        }
      }
    }
    return findings.distinctBy { it.drugA to it.drugB }
  }

  // -- max dose: pediatric weight-based cap (age < 12 + latest weight) or adult daily cap --

  private fun doseRuleIndex(): Map<String, com.squamed.core.medsafety.domain.DoseRule> {
    val index = HashMap<String, com.squamed.core.medsafety.domain.DoseRule>()
    for (rule in doseRuleRepository.findByIsActiveTrue()) {
      for (key in matchKeys(listOf(rule.drugCode))) index.putIfAbsent(key, rule)
    }
    return index
  }

  private fun ruleFor(
    index: Map<String, com.squamed.core.medsafety.domain.DoseRule>,
    drug: Drug,
    aliasMap: Map<String, List<String>>,
  ): com.squamed.core.medsafety.domain.DoseRule? = drugKeys(drug, aliasMap).firstNotNullOfOrNull { index[it] }

  private fun doseFindings(
    dto: MedSafetyCheckDto,
    batch: List<Drug>,
    aliasMap: Map<String, List<String>>,
  ): List<MedSafetyFindingView> {
    val dose = dto.doseMgPerDay ?: return emptyList()
    if (batch.isEmpty()) return emptyList()
    val rules = doseRuleIndex()
    val patient = patientRecordRepository.findById(dto.patientId).orElse(null)
    val ageYears = patient?.dateOfBirth?.let { Period.between(it, LocalDate.now()).years }
    val weightKg = vitalSignRepository.findTopByPatientIdOrderByRecordedAtDesc(dto.patientId)?.weightKg?.toDouble()
    return batch.mapNotNull { drug ->
      val rule = ruleFor(rules, drug, aliasMap) ?: return@mapNotNull null
      val pediatricLimit =
        if (ageYears != null && ageYears < 12 && weightKg != null && rule.maxDailyMgPerKg != null) weightKg * rule.maxDailyMgPerKg!! else null
      val limit = pediatricLimit ?: rule.adultMaxDailyMg ?: return@mapNotNull null
      if (dose > limit) {
        MedSafetyFindingView(
          type = "MAX_DOSE",
          severity = "WARN",
          drugA = drug.code,
          message = "Daily dose $dose mg exceeds limit $limit mg for ${drug.code}",
        )
      } else {
        null
      }
    }
  }

  // -- renal: drug flagged for renal adjustment + latest released eGFR below its threshold --

  private fun renalFindings(
    patientId: UUID,
    batch: List<Drug>,
    aliasMap: Map<String, List<String>>,
  ): List<MedSafetyFindingView> {
    if (batch.isEmpty()) return emptyList()
    val rules = doseRuleIndex()
    val flagged = batch.mapNotNull { drug -> ruleFor(rules, drug, aliasMap)?.takeIf { it.renalFlag }?.let { drug to it } }
    if (flagged.isEmpty()) return emptyList()
    val egfr =
      labTestRequestRepository
        .findReleasedResults(patientId, "eGFR")
        .firstOrNull()
        ?.resultValue
        ?.trim()
        ?.toDoubleOrNull() ?: return emptyList()
    return flagged.mapNotNull { (drug, rule) ->
      val threshold = rule.renalEgfrThreshold
      if (threshold != null && egfr < threshold) {
        MedSafetyFindingView(
          type = "RENAL",
          severity = "WARN",
          drugA = drug.code,
          message = "eGFR $egfr below renal threshold $threshold for ${drug.code}",
        )
      } else {
        null
      }
    }
  }

  // -- G5 CPOE CDS: base findings + renal adjustment + paediatric weight-based guidance --

  @Transactional(readOnly = true)
  fun cpoeCheck(dto: CpoeCheckDto): CpoeCheckResultView {
    val batch =
      (dto.drugIds.mapNotNull { resolveDrug(it, null) } + dto.drugNames.mapNotNull { resolveDrug(null, it) })
        .distinctBy { it.id }
    val base =
      check(
        MedSafetyCheckDto(
          patientId = dto.patientId,
          drugIds = batch.mapNotNull { it.id },
          doseMgPerDay = dto.doseMgPerDay,
          excludePrescriptionId = dto.excludePrescriptionId,
          indication = dto.indication,
          durationDays = dto.durationDays,
          secondCheckerId = dto.secondCheckerId,
          prescriberId = dto.prescriberId,
        ),
      )
    val aliasMap = aliasesByCode()
    val rules = doseRuleIndex()
    val patient = patientRecordRepository.findById(dto.patientId).orElse(null)
    val ageYears = patient?.dateOfBirth?.let { Period.between(it, LocalDate.now()).years }
    val weightKg = vitalSignRepository.findTopByPatientIdOrderByRecordedAtDesc(dto.patientId)?.weightKg?.toDouble()
    val egfr =
      labTestRequestRepository
        .findReleasedResults(dto.patientId, "eGFR")
        .firstOrNull()
        ?.resultValue
        ?.trim()
        ?.toDoubleOrNull()

    val renal =
      batch.mapNotNull { drug ->
        val rule = ruleFor(rules, drug, aliasMap) ?: return@mapNotNull null
        if (!rule.renalFlag) return@mapNotNull null
        val threshold = rule.renalEgfrThreshold
        val required = egfr != null && threshold != null && egfr < threshold
        val message =
          when {
            egfr == null -> "Renal dose adjustment flagged for ${drug.code}; obtain latest eGFR"
            required -> "Renal dose adjustment required for ${drug.code}: eGFR $egfr below threshold $threshold"
            threshold != null -> "No renal adjustment needed for ${drug.code} (eGFR $egfr >= $threshold)"
            else -> "Renal dose adjustment flagged for ${drug.code} (eGFR $egfr)"
          }
        RenalDoseAdjustmentView(drug.code, egfr, threshold, required, message, rule.note)
      }

    val paediatric =
      batch.mapNotNull { drug ->
        val rule = ruleFor(rules, drug, aliasMap) ?: return@mapNotNull null
        val perKg = rule.maxDailyMgPerKg ?: return@mapNotNull null
        if (ageYears == null || ageYears >= 12) return@mapNotNull null
        val recommended = weightKg?.let { it * perKg }
        val message =
          if (recommended != null) {
            "Paediatric max daily dose for ${drug.code}: ${"%.1f".format(recommended)} mg ($perKg mg/kg x ${"%.1f".format(weightKg)} kg)"
          } else {
            "Paediatric weight-based dosing applies to ${drug.code} ($perKg mg/kg/day); record weight"
          }
        PaediatricDoseView(drug.code, ageYears, weightKg, perKg, recommended, rule.adultMaxDailyMg, message)
      }

    return CpoeCheckResultView(
      patientId = dto.patientId,
      findings = base.findings,
      highestSeverity = base.highestSeverity,
      renalAdjustments = renal,
      paediatricDoses = paediatric,
      ageYears = ageYears,
      weightKg = weightKg,
      checkedAt = Instant.now(),
      resolvedDrugs = base.resolvedDrugs,
    )
  }

  // -- overrides + KPIs --

  @Transactional
  fun recordOverride(
    dto: MedSafetyOverrideDto,
    overriddenBy: UUID?,
    hospitalId: UUID?,
  ): MedSafetyOverrideView {
    val reason = dto.reason.trim()
    if (reason.isEmpty()) throw IllegalArgumentException("OVERRIDE_REASON_REQUIRED")
    val row =
      safetyOverrideRepository.save(
        com.squamed.core.medsafety.domain.SafetyOverride(
          hospitalId = tenantResolver.pinOrDefault(null, hospitalId),
          patientId = dto.patientId,
          drugCode = dto.drugCode,
          findingType = dto.findingType,
          severity = dto.severity,
          reason = reason,
          overriddenBy = overriddenBy,
        ),
      )
    meterRegistry.counter("squamed.medsafety.overrides", "type", dto.findingType).increment()
    return MedSafetyOverrideView.from(row)
  }

  @Transactional(readOnly = true)
  fun overrideKpis(
    days: Int,
    hospitalId: UUID?,
  ): List<OverrideKpiRowView> {
    val since = Instant.now().minus(Duration.ofDays(days.toLong().coerceAtLeast(1)))
    val rows =
      if (hospitalId != null) {
        safetyOverrideRepository.findByHospitalIdAndOccurredAtAfterOrderByOccurredAtDesc(hospitalId, since)
      } else {
        safetyOverrideRepository.findByOccurredAtAfterOrderByOccurredAtDesc(since)
      }
    return rows
      .groupBy { it.findingType to it.reason }
      .map { (key, group) -> OverrideKpiRowView(key.first, key.second, group.size.toLong()) }
      .sortedByDescending { it.count }
  }

  /** Merged-rule view used only inside the interaction merge. */
  private data class InteractionRuleInternal(
    val severity: String,
    val confidence: Double,
    val source: String,
    val description: String?,
    val ruleId: UUID?,
  )
}
