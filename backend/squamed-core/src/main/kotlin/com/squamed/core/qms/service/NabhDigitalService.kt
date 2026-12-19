package com.squamed.core.qms.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.consent.domain.Consent
import com.squamed.core.consent.repository.ConsentRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.laboratory.repository.CriticalResultRepository
import com.squamed.core.qms.domain.Capa
import com.squamed.core.qms.domain.MockAudit
import com.squamed.core.qms.domain.MockAuditItem
import com.squamed.core.qms.domain.NabhEvidence
import com.squamed.core.qms.domain.NabhIndicatorValue
import com.squamed.core.qms.repository.CapaActionRepository
import com.squamed.core.qms.repository.CapaRepository
import com.squamed.core.qms.repository.ClinicalAuditRepository
import com.squamed.core.qms.repository.HandHygieneRepository
import com.squamed.core.qms.repository.InfectionCaseRepository
import com.squamed.core.qms.repository.MockAuditItemRepository
import com.squamed.core.qms.repository.MockAuditRepository
import com.squamed.core.qms.repository.NabhEvidenceRepository
import com.squamed.core.qms.repository.NabhIndicatorRepository
import com.squamed.core.qms.repository.NabhIndicatorValueRepository
import com.squamed.core.qms.repository.QmsIncidentRepository
import com.squamed.core.qms.repository.QmsIndicatorRepository
import com.squamed.core.qms.repository.SopDocumentRepository
import com.squamed.core.qms.repository.TrainingRecordRepository
import com.squamed.core.statutory.service.StatutoryFormats
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID

data class NabhEvidenceCreateDto(
  val indicatorCode: String? = null,
  val sourceType: String? = null,
  val sourceId: UUID? = null,
  val title: String? = null,
  val detail: String? = null,
  val period: String? = null,
  val fileRef: String? = null,
)

data class NabhGapCapaDto(
  val dueOn: LocalDate? = null,
  val owner: String? = null,
  val rootCause: String? = null,
  val correctiveAction: String? = null,
  val preventiveAction: String? = null,
)

data class NabhGapCloseDto(
  val action: String? = null,
  val finding: String? = null,
)

data class NabhInspectionCloseDto(
  val closureNotes: String? = null,
)

@Service
class NabhDigitalService(
  private val nabhIndicatorRepository: NabhIndicatorRepository,
  private val indicatorValueRepository: NabhIndicatorValueRepository,
  private val evidenceRepository: NabhEvidenceRepository,
  private val handHygieneRepository: HandHygieneRepository,
  private val infectionCaseRepository: InfectionCaseRepository,
  private val incidentRepository: QmsIncidentRepository,
  private val capaRepository: CapaRepository,
  private val capaActionRepository: CapaActionRepository,
  private val indicatorRepository: QmsIndicatorRepository,
  private val consentRepository: ConsentRepository,
  private val criticalResultRepository: CriticalResultRepository,
  private val trainingRepository: TrainingRecordRepository,
  private val clinicalAuditRepository: ClinicalAuditRepository,
  private val mockAuditRepository: MockAuditRepository,
  private val mockAuditItemRepository: MockAuditItemRepository,
  private val sopRepository: SopDocumentRepository,
  private val readinessService: QmsReadinessService,
  private val admissionRepository: AdmissionRepository,
  private val hospitalRepository: HospitalRepository,
  private val objectMapper: ObjectMapper,
) {
  // --- Live indicator computation -------------------------------------------
  @Transactional(readOnly = true)
  fun liveIndicators(hospitalId: UUID): List<Map<String, Any?>> = compute(hospitalId)

  @Transactional
  fun computeAndStore(
    hospitalId: UUID,
    actorId: UUID?,
  ): Map<String, Any?> {
    val period = YearMonth.now().toString()
    val computed = compute(hospitalId)
    val stored =
      computed.map { row ->
        val code = row["code"] as String
        val name = row["name"] as String
        val target = row["target"] as BigDecimal
        val actual = row["actual"] as BigDecimal
        val status = row["status"] as String
        val basis = row["basis"] as String
        indicatorValueRepository.save(
          NabhIndicatorValue(
            hospitalId = hospitalId,
            indicatorCode = code,
            indicatorName = name,
            period = period,
            target = target,
            actual = actual,
            status = status,
            basis = basis,
            sourceData = objectMapper.writeValueAsString(row["source"] ?: emptyMap<String, Any?>()),
            computedAt = Instant.now(),
          ).also { it.createdBy = actorId },
        )
        val qms =
          indicatorRepository.findByHospitalIdAndCodeAndPeriod(hospitalId, code.take(40), period)
            ?: com.squamed.core.qms.domain
              .QmsIndicator(
                hospitalId = hospitalId,
                code = code.take(40),
                name = name,
                period = period,
              ).also { it.createdBy = actorId }
        qms.name = name
        qms.target = target
        qms.actual = actual
        qms.status = status
        qms.updatedBy = actorId
        indicatorRepository.save(qms)
        row
      }
    return mapOf("hospitalId" to hospitalId, "period" to period, "computedAt" to Instant.now().toString(), "indicators" to stored)
  }

  @Transactional(readOnly = true)
  fun latestIndicatorValues(hospitalId: UUID): List<NabhIndicatorValue> {
    val rows = indicatorValueRepository.findByHospitalIdOrderByComputedAtDesc(hospitalId)
    return rows.groupBy { it.indicatorCode }.values.mapNotNull { it.firstOrNull() }
  }

  private fun compute(hospitalId: UUID): List<Map<String, Any?>> {
    val library = nabhIndicatorRepository.findByActiveTrueOrderByCodeAsc()
    val now = Instant.now()
    val period = YearMonth.now().toString()
    val handHygiene = handHygieneRepository.findByHospitalIdOrderByPeriodDesc(hospitalId)
    val hygieneOpps = handHygiene.sumOf { it.opportunities }
    val hygieneCompliant = handHygiene.sumOf { it.compliant }
    val infections = infectionCaseRepository.findByHospitalIdOrderByIdentifiedOnDesc(hospitalId)
    val cautiCases = infections.count { it.infectionType.uppercase().contains("CAUTI") }
    val incidents = incidentRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    val fallIncidents = incidents.count { isFall(it.incidentType, it.title, it.description) }
    val medErrors = incidents.count { isMedication(it.incidentType, it.title, it.description) }
    val admissions = admissionRepository.findAllByHospital(hospitalId)
    val patientDays =
      admissions.sumOf { a ->
        val start = a.admittedAt ?: a.createdAt ?: now
        val end = a.dischargedAt ?: now
        val minutes = Duration.between(start, end).toMinutes().coerceAtLeast(0L)
        minutes / 1440.0
      }
    val fallsRate =
      if (patientDays > 0.0) {
        BigDecimal.valueOf(fallIncidents.toDouble() * 1000.0 / patientDays).setScale(2, RoundingMode.HALF_UP)
      } else {
        BigDecimal.valueOf(fallIncidents.toLong())
      }
    val consents = consentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val procedureConsents = consents.filter { it.consentType in setOf("procedure", "anesthesia", "blood") }
    val completeConsents =
      procedureConsents.count {
        val effective = Consent.effectiveStatus(it.status, it.expiresAt, it.withdrawnAt, now, it.revokedAt)
        effective == "granted" && !it.signatureData.isNullOrBlank()
      }
    val consentPct = pct(completeConsents, procedureConsents.size)
    val critical = criticalResultRepository.findAllForHospital(hospitalId)
    val acked = critical.filter { it.status == "ACKNOWLEDGED" }
    val withinSla =
      acked.count { result ->
        val ackedAt = result.ackedAt ?: return@count false
        val createdAt = result.createdAt ?: return@count false
        Duration.between(createdAt, ackedAt).toMinutes() <= result.slaMinutes
      }
    val criticalPct = pct(withinSla, acked.size)
    val capas = capaRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val closedCapas = capas.filter { it.status == "CLOSED" && it.closedAt != null }
    val onTimeCapas =
      closedCapas.count { c ->
        val due = c.dueOn ?: return@count true
        val closedDate = c.closedAt!!.atZone(ZoneId.of("Asia/Kolkata")).toLocalDate()
        !closedDate.isAfter(due)
      }
    val capaPct = pct(onTimeCapas, closedCapas.size)
    val trainings = trainingRepository.findByHospitalIdOrderByCompletedOnDesc(hospitalId)
    val today = LocalDate.now()
    val validTrainings = trainings.count { it.validUntil == null || !it.validUntil!!.isBefore(today) }
    val trainingPct = pct(validTrainings, trainings.size)
    val clinicalAudits = clinicalAuditRepository.findByHospitalIdOrderByReviewedOnDesc(hospitalId)

    fun row(
      code: String,
      name: String,
      category: String,
      unit: String,
      target: BigDecimal,
      actual: BigDecimal,
      basis: String,
      source: Map<String, Any?>,
    ): Map<String, Any?> {
      val status =
        if (target.signum() == 0) {
          if (actual.signum() <= 0) "ON_TRACK" else "OFF_TRACK"
        } else {
          if (actual >= target) "ON_TRACK" else "OFF_TRACK"
        }
      return mapOf(
        "code" to code,
        "name" to name,
        "category" to category,
        "unit" to unit,
        "target" to target,
        "actual" to actual,
        "status" to status,
        "basis" to basis,
        "period" to period,
        "computedAt" to now.toString(),
        "source" to source,
      )
    }

    val computedByCode: Map<String, Map<String, Any?>> =
      mapOf(
        "NABH-IPC-01" to
          row(
            "NABH-IPC-01",
            "Hand hygiene compliance",
            "Infection Control",
            "%",
            BigDecimal("90.0"),
            pct(hygieneCompliant, hygieneOpps),
            "$hygieneCompliant of $hygieneOpps observed hand-hygiene opportunities were compliant across ${handHygiene.size} record(s).",
            mapOf("records" to handHygiene.size, "opportunities" to hygieneOpps, "compliant" to hygieneCompliant),
          ),
        "NABH-IPC-02" to
          row(
            "NABH-IPC-02",
            "CAUTI rate per 1000 catheter days",
            "Infection Control",
            "cases",
            BigDecimal.ZERO,
            BigDecimal.valueOf(cautiCases.toLong()),
            "$cautiCases CAUTI infection case(s) recorded; catheter-day denominator is not captured in the source register.",
            mapOf("cautiCases" to cautiCases, "totalInfectionCases" to infections.size),
          ),
        "NABH-PS-01" to
          row(
            "NABH-PS-01",
            "Patient falls per 1000 patient days",
            "Patient Safety",
            if (patientDays > 0.0) "rate" else "count",
            BigDecimal.ZERO,
            fallsRate,
            "$fallIncidents fall incident(s) over ${BigDecimal.valueOf(
              patientDays,
            ).setScale(1, RoundingMode.HALF_UP)} patient-day(s) from ${admissions.size} admission(s).",
            mapOf("falls" to fallIncidents, "patientDays" to patientDays, "admissions" to admissions.size),
          ),
        "NABH-PS-02" to
          row(
            "NABH-PS-02",
            "Medication errors reported",
            "Patient Safety",
            "count",
            BigDecimal.ZERO,
            BigDecimal.valueOf(medErrors.toLong()),
            "$medErrors medication-error incident(s) recorded in the incident register.",
            mapOf("medicationIncidents" to medErrors, "totalIncidents" to incidents.size),
          ),
        "NABH-CS-01" to
          row(
            "NABH-CS-01",
            "Consent completeness before procedure",
            "Care Standards",
            "%",
            BigDecimal("100.0"),
            consentPct,
            "$completeConsents of ${procedureConsents.size} procedure/anaesthesia/blood consent(s) are signed and granted.",
            mapOf("complete" to completeConsents, "total" to procedureConsents.size),
          ),
        "NABH-CS-02" to
          row(
            "NABH-CS-02",
            "Critical result acknowledgement within SLA",
            "Care Standards",
            "%",
            BigDecimal("95.0"),
            criticalPct,
            "$withinSla of ${acked.size} acknowledged critical result(s) met the SLA.",
            mapOf("withinSla" to withinSla, "acknowledged" to acked.size, "open" to critical.count { it.status == "OPEN" }),
          ),
        "NABH-QM-01" to
          row(
            "NABH-QM-01",
            "CAPA closure within due date",
            "Quality Management",
            "%",
            BigDecimal("90.0"),
            capaPct,
            "$onTimeCapas of ${closedCapas.size} closed CAPA(s) were closed within their due date.",
            mapOf("onTime" to onTimeCapas, "closed" to closedCapas.size, "open" to capas.count { it.status != "CLOSED" }),
          ),
        "NABH-QM-02" to
          row(
            "NABH-QM-02",
            "Staff trained on patient safety",
            "Quality Management",
            "%",
            BigDecimal("95.0"),
            trainingPct,
            "$validTrainings of ${trainings.size} training record(s) are currently valid; ${clinicalAudits.size} clinical audit(s) recorded.",
            mapOf("validTrainings" to validTrainings, "totalTrainings" to trainings.size, "clinicalAudits" to clinicalAudits.size),
          ),
      )
    return library.map { indicator ->
      computedByCode[indicator.code]
        ?: row(
          indicator.code,
          indicator.name,
          indicator.category,
          indicator.unit,
          indicator.target,
          BigDecimal.ZERO,
          "No live data source is mapped for ${indicator.code}; value requires manual QMS indicator entry.",
          emptyMap<String, Any?>(),
        )
    }
  }

  private fun pct(
    numerator: Int,
    denominator: Int,
  ): BigDecimal =
    if (denominator <= 0) {
      BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP)
    } else {
      BigDecimal
        .valueOf(numerator.toLong() * 100)
        .divide(BigDecimal.valueOf(denominator.toLong()), 1, RoundingMode.HALF_UP)
    }

  private fun isFall(
    type: String?,
    title: String?,
    description: String?,
  ): Boolean {
    val text = listOfNotNull(type, title, description).joinToString(" ").lowercase()
    return text.contains("fall") || text.contains("slip")
  }

  private fun isMedication(
    type: String?,
    title: String?,
    description: String?,
  ): Boolean {
    val text = listOfNotNull(type, title, description).joinToString(" ").lowercase()
    return text.contains("medication") || text.contains("drug error") || text.contains("adverse drug")
  }

  // --- Evidence register -----------------------------------------------------
  @Transactional
  fun addEvidence(
    hospitalId: UUID,
    dto: NabhEvidenceCreateDto,
    actorId: UUID?,
  ): NabhEvidence {
    val sourceType = (dto.sourceType ?: throw IllegalArgumentException("NABH_EVIDENCE_SOURCE_TYPE_REQUIRED")).trim().uppercase()
    if (sourceType !in EVIDENCE_SOURCE_TYPES) throw IllegalArgumentException("NABH_EVIDENCE_SOURCE_TYPE_INVALID")
    val title = dto.title?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("NABH_EVIDENCE_TITLE_REQUIRED")
    return evidenceRepository.save(
      NabhEvidence(
        hospitalId = hospitalId,
        indicatorCode =
          dto.indicatorCode
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null },
        sourceType = sourceType,
        sourceId = dto.sourceId,
        title = title,
        detail = dto.detail?.trim()?.ifEmpty { null },
        period = dto.period?.trim()?.ifEmpty { null },
        fileRef = dto.fileRef?.trim()?.ifEmpty { null },
        capturedAt = Instant.now(),
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun evidenceList(
    hospitalId: UUID,
    indicatorCode: String?,
  ): List<NabhEvidence> =
    if (indicatorCode.isNullOrBlank()) {
      evidenceRepository.findByHospitalIdOrderByCapturedAtDesc(hospitalId)
    } else {
      evidenceRepository.findByHospitalIdAndIndicatorCodeOrderByCapturedAtDesc(hospitalId, indicatorCode.trim().uppercase())
    }

  // --- NABH Digital evidence pack -------------------------------------------
  @Transactional(readOnly = true)
  fun digitalEvidence(hospitalId: UUID): Map<String, Any?> {
    val live = liveIndicators(hospitalId)
    val values = latestIndicatorValues(hospitalId)
    val evidence = evidenceRepository.findByHospitalIdOrderByCapturedAtDesc(hospitalId)
    val mockAudits = mockAuditRepository.findByHospitalIdOrderByScheduledOnDesc(hospitalId)
    val inspections =
      mockAudits.map { audit ->
        val items = mockAuditItemRepository.findByMockAuditIdOrderByCreatedAtAsc(audit.id!!)
        mapOf(
          "audit" to audit,
          "totalItems" to items.size,
          "compliant" to items.count { it.compliant == true },
          "gaps" to items.count { it.compliant == false },
          "gapsClosed" to items.count { it.compliant == false && it.closureStatus == "CLOSED" },
          "gapsOpen" to items.count { it.compliant == false && it.closureStatus != "CLOSED" },
        )
      }
    val sops = sopRepository.findByHospitalIdOrderByCodeAscDocVersionDesc(hospitalId)
    val trainings = trainingRepository.findByHospitalIdOrderByCompletedOnDesc(hospitalId)
    val clinicalAudits = clinicalAuditRepository.findByHospitalIdOrderByReviewedOnDesc(hospitalId)
    val capas = capaRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val openGapItems =
      mockAudits.flatMap { audit ->
        mockAuditItemRepository
          .findByMockAuditIdOrderByCreatedAtAsc(audit.id!!)
          .filter { it.compliant == false && it.closureStatus != "CLOSED" }
          .map {
            mapOf(
              "auditId" to audit.id,
              "auditTitle" to audit.title,
              "itemId" to it.id,
              "item" to it.item,
              "capaId" to it.capaId,
              "closureStatus" to it.closureStatus,
            )
          }
      }
    return mapOf(
      "hospitalId" to hospitalId,
      "hospitalName" to hospitalRepository.findById(hospitalId).map { it.name }.orElse("Hospital"),
      "standard" to "NABH 5th Edition / NABH Digital",
      "generatedAt" to Instant.now().toString(),
      "liveIndicators" to live,
      "latestIndicatorValues" to values,
      "evidence" to evidence,
      "mockInspections" to inspections,
      "openGapItems" to openGapItems,
      "sopsActive" to sops.count { it.status == "ACTIVE" },
      "trainingsValid" to trainings.count { it.validUntil == null || !it.validUntil!!.isBefore(LocalDate.now()) },
      "clinicalAudits" to clinicalAudits.size,
      "capaOpen" to capas.count { it.status != "CLOSED" },
      "capaClosed" to capas.count { it.status == "CLOSED" },
      "readiness" to readinessService.readiness(hospitalId),
    )
  }

  @Transactional(readOnly = true)
  fun digitalEvidenceHtml(hospitalId: UUID): String {
    val pack = digitalEvidence(hospitalId)

    @Suppress("UNCHECKED_CAST")
    val live = pack["liveIndicators"] as List<Map<String, Any?>>

    @Suppress("UNCHECKED_CAST")
    val inspections = pack["mockInspections"] as List<Map<String, Any?>>
    val body =
      buildString {
        append("<h1>NABH Digital Evidence Pack</h1>")
        append(
          "<p class=\"muted\">${StatutoryFormats.escape(
            pack["hospitalName"] as String? ?: "",
          )} - ${StatutoryFormats.escape(pack["standard"] as String? ?: "")} - generated ${StatutoryFormats.formatInstant(Instant.now())}</p>",
        )
        append("<h2>Live computed indicators</h2><table><tr><th>Code</th><th>Indicator</th><th>Target</th><th>Actual</th><th>Status</th><th>Basis</th></tr>")
        live.forEach {
          append(
            "<tr><td>${StatutoryFormats.escape(it["code"] as String? ?: "")}</td><td>${StatutoryFormats.escape(it["name"] as String? ?: "")}</td>" +
              "<td>${it["target"]}</td><td>${it["actual"]} ${StatutoryFormats.escape(
                it["unit"] as String? ?: "",
              )}</td><td>${StatutoryFormats.escape(it["status"] as String? ?: "")}</td><td>${StatutoryFormats.escape(it["basis"] as String? ?: "")}</td></tr>",
          )
        }
        append("</table>")
        append(
          "<h2>Mock inspections &amp; closure loop</h2><table><tr><th>Inspection</th><th>Status</th><th>Score</th><th>Gaps</th><th>Gaps closed</th><th>Closure</th></tr>",
        )
        inspections.forEach { row ->
          val audit = row["audit"] as MockAudit
          append(
            "<tr><td>${StatutoryFormats.escape(
              audit.title,
            )}</td><td>${StatutoryFormats.escape(audit.status)}</td><td>${audit.score ?: 0}/${audit.maxScore ?: 0}</td>" +
              "<td>${row["gaps"]}</td><td>${row["gapsClosed"]}</td><td>${StatutoryFormats.escape(audit.closureStatus)}</td></tr>",
          )
        }
        append("</table>")
        append("<h2>Evidence register</h2><table><tr><th>Source</th><th>Indicator</th><th>Title</th><th>Period</th><th>File ref</th><th>Captured</th></tr>")
        (pack["evidence"] as? List<*>)?.filterIsInstance<NabhEvidence>().orEmpty().forEach {
          append(
            "<tr><td>${StatutoryFormats.escape(
              it.sourceType,
            )}</td><td>${StatutoryFormats.escape(it.indicatorCode ?: "")}</td><td>${StatutoryFormats.escape(it.title)}</td>" +
              "<td>${StatutoryFormats.escape(
                it.period ?: "",
              )}</td><td>${StatutoryFormats.escape(it.fileRef ?: "")}</td><td>${StatutoryFormats.formatInstant(it.capturedAt)}</td></tr>",
          )
        }
        append("</table>")
        append(
          "<p class=\"note\">SOPs active: ${pack["sopsActive"]}; trainings valid: ${pack["trainingsValid"]}; clinical audits: ${pack["clinicalAudits"]}; open CAPAs: ${pack["capaOpen"]}; closed CAPAs: ${pack["capaClosed"]}.</p>",
        )
        append(
          "<div class=\"sign\"><div>Date: ${StatutoryFormats.formatInstant(Instant.now())}</div><div>NABH Coordinator / Medical Superintendent</div></div>",
        )
      }
    return StatutoryFormats.htmlDocument("NABH Digital Evidence Pack", body)
  }

  // --- Mock inspection closure loop -----------------------------------------
  @Transactional
  fun createCapaForGap(
    auditId: UUID,
    itemId: UUID,
    hospitalId: UUID,
    dto: NabhGapCapaDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val audit = mockAuditRepository.findByIdAndHospitalId(auditId, hospitalId) ?: throw IllegalArgumentException("MOCK_AUDIT_NOT_FOUND")
    val item = mockAuditItemRepository.findByIdAndHospitalId(itemId, hospitalId) ?: throw IllegalArgumentException("MOCK_AUDIT_ITEM_NOT_FOUND")
    if (item.mockAuditId != auditId) throw IllegalArgumentException("MOCK_AUDIT_ITEM_NOT_FOUND")
    if (item.compliant != false) throw IllegalArgumentException("MOCK_AUDIT_ITEM_NOT_A_GAP")
    if (item.capaId != null) throw IllegalStateException("MOCK_AUDIT_GAP_CAPA_EXISTS")
    val code = "NABH-" + auditId.toString().take(6).uppercase() + "-" + itemId.toString().take(4).uppercase()
    if (capaRepository.findByHospitalIdAndCode(hospitalId, code) != null) throw IllegalStateException("CAPA_CODE_EXISTS")
    val action = dto.correctiveAction?.trim()?.ifEmpty { null } ?: item.action ?: "Close NABH mock inspection gap: ${item.item}".take(600)
    val capa =
      capaRepository.save(
        Capa(
          hospitalId = hospitalId,
          code = code,
          title = "Gap closure: ${item.item}".take(200),
          rootCause = dto.rootCause?.trim()?.ifEmpty { null } ?: item.finding,
          action = action.take(600),
          dueOn = dto.dueOn,
          correctiveAction = dto.correctiveAction?.trim()?.ifEmpty { null } ?: item.action,
          preventiveAction = dto.preventiveAction?.trim()?.ifEmpty { null },
          severity = "HIGH",
        ).also { it.createdBy = actorId },
      )
    if (!dto.owner.isNullOrBlank()) {
      capaActionRepository.save(
        com.squamed.core.qms.domain
          .CapaAction(
            hospitalId = hospitalId,
            capaId = capa.id!!,
            description = "Own gap closure action for ${item.item}".take(600),
            owner = dto.owner.trim(),
            dueOn = dto.dueOn,
          ).also { it.createdBy = actorId },
      )
    }
    item.capaId = capa.id
    item.action = action.take(800)
    item.closureStatus = "CAPA_OPEN"
    item.updatedBy = actorId
    mockAuditItemRepository.save(item)
    return mapOf("capa" to capa, "item" to item)
  }

  @Transactional
  fun closeGap(
    auditId: UUID,
    itemId: UUID,
    hospitalId: UUID,
    dto: NabhGapCloseDto,
    actorId: UUID?,
  ): MockAuditItem {
    val audit = mockAuditRepository.findByIdAndHospitalId(auditId, hospitalId) ?: throw IllegalArgumentException("MOCK_AUDIT_NOT_FOUND")
    val item = mockAuditItemRepository.findByIdAndHospitalId(itemId, hospitalId) ?: throw IllegalArgumentException("MOCK_AUDIT_ITEM_NOT_FOUND")
    if (item.mockAuditId != auditId) throw IllegalArgumentException("MOCK_AUDIT_ITEM_NOT_FOUND")
    if (item.compliant != false) throw IllegalArgumentException("MOCK_AUDIT_ITEM_NOT_A_GAP")
    val action = dto.action?.trim()?.ifEmpty { null } ?: item.action?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("NABH_GAP_ACTION_REQUIRED")
    item.capaId?.let { capaId ->
      val capa = capaRepository.findByIdAndHospitalId(capaId, hospitalId) ?: throw IllegalArgumentException("CAPA_NOT_FOUND")
      if (capa.status != "CLOSED") throw IllegalStateException("NABH_GAP_CAPA_NOT_CLOSED")
      if (capa.effectivenessResult == "NOT_EFFECTIVE") throw IllegalStateException("NABH_GAP_CAPA_NOT_EFFECTIVE")
    }
    item.action = action.take(800)
    dto.finding?.let { item.finding = it.trim().ifEmpty { null } }
    item.closureStatus = "CLOSED"
    item.closedAt = Instant.now()
    item.verifiedBy = actorId
    item.verifiedAt = Instant.now()
    item.updatedBy = actorId
    return mockAuditItemRepository.save(item)
  }

  @Transactional
  fun closeMockInspection(
    auditId: UUID,
    hospitalId: UUID,
    dto: NabhInspectionCloseDto,
    actorId: UUID?,
  ): MockAudit {
    val audit = mockAuditRepository.findByIdAndHospitalId(auditId, hospitalId) ?: throw IllegalArgumentException("MOCK_AUDIT_NOT_FOUND")
    if (audit.status != "COMPLETED") throw IllegalStateException("MOCK_AUDIT_NOT_COMPLETED")
    if (audit.closureStatus == "CLOSED") throw IllegalStateException("MOCK_AUDIT_ALREADY_CLOSED")
    val items = mockAuditItemRepository.findByMockAuditIdOrderByCreatedAtAsc(auditId)
    val openGaps = items.count { it.compliant == false && it.closureStatus != "CLOSED" }
    if (openGaps > 0) throw IllegalStateException("MOCK_AUDIT_OPEN_GAPS: $openGaps")
    audit.closureStatus = "CLOSED"
    audit.closedAt = Instant.now()
    dto.closureNotes?.let { audit.closureNotes = it.trim().ifEmpty { null } }
    audit.updatedBy = actorId
    return mockAuditRepository.save(audit)
  }

  companion object {
    private val EVIDENCE_SOURCE_TYPES =
      setOf("INDICATOR", "MOCK_AUDIT", "CLINICAL_AUDIT", "SOP", "TRAINING", "CAPA", "CONSENT", "STATUTORY")
  }
}
