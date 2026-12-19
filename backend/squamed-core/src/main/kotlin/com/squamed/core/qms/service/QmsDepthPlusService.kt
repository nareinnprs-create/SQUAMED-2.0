package com.squamed.core.qms.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.qms.api.AuditChecklistCreateDto
import com.squamed.core.qms.domain.Capa
import com.squamed.core.qms.domain.CapaAction
import com.squamed.core.qms.domain.RegulatoryPack
import com.squamed.core.qms.repository.AuditTemplateItemRepository
import com.squamed.core.qms.repository.AuditTemplateRepository
import com.squamed.core.qms.repository.CapaActionRepository
import com.squamed.core.qms.repository.CapaRepository
import com.squamed.core.qms.repository.QmsAuditChecklistItemRepository
import com.squamed.core.qms.repository.QmsAuditRepository
import com.squamed.core.qms.repository.QmsIncidentRepository
import com.squamed.core.qms.repository.QmsIndicatorRepository
import com.squamed.core.qms.repository.RegulatoryPackRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.util.UUID

data class CapaActionCreateDto(
  val description: String? = null,
  val owner: String? = null,
  val dueOn: LocalDate? = null,
)

data class CapaActionUpdateDto(
  val status: String? = null,
  val owner: String? = null,
  val dueOn: LocalDate? = null,
  val description: String? = null,
)

data class CapaVerifyDto(
  val effectivenessCheck: String? = null,
  val effectivenessResult: String? = null,
  val verificationDueOn: LocalDate? = null,
)

data class RegulatoryPackGenerateDto(
  val packType: String? = null,
  val title: String? = null,
  val periodFrom: LocalDate? = null,
  val periodTo: LocalDate? = null,
)

data class RegulatoryPackUpdateDto(
  val status: String? = null,
  val referenceNo: String? = null,
  val notes: String? = null,
)

@Service
class QmsDepthPlusService(
  private val capaRepository: CapaRepository,
  private val capaActionRepository: CapaActionRepository,
  private val incidentRepository: QmsIncidentRepository,
  private val indicatorRepository: QmsIndicatorRepository,
  private val auditRepository: QmsAuditRepository,
  private val checklistRepository: QmsAuditChecklistItemRepository,
  private val auditTemplateRepository: AuditTemplateRepository,
  private val auditTemplateItemRepository: AuditTemplateItemRepository,
  private val regulatoryPackRepository: RegulatoryPackRepository,
  private val readinessService: QmsReadinessService,
  private val objectMapper: ObjectMapper,
) {
  // --- CAPA workflow: actions + effectiveness verification ------------------
  @Transactional(readOnly = true)
  fun capaActions(
    capaId: UUID,
    hospitalId: UUID,
  ): List<CapaAction> {
    capaRepository.findByIdAndHospitalId(capaId, hospitalId) ?: throw IllegalArgumentException("CAPA_NOT_FOUND")
    return capaActionRepository.findByCapaIdOrderByCreatedAtAsc(capaId)
  }

  @Transactional
  fun createCapaAction(
    capaId: UUID,
    hospitalId: UUID,
    dto: CapaActionCreateDto,
    actorId: UUID?,
  ): CapaAction {
    val capa = capaRepository.findByIdAndHospitalId(capaId, hospitalId) ?: throw IllegalArgumentException("CAPA_NOT_FOUND")
    if (capa.status == "CLOSED") throw IllegalStateException("CAPA_ALREADY_CLOSED")
    val description = dto.description?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CAPA_ACTION_DESCRIPTION_REQUIRED")
    return capaActionRepository.save(
      CapaAction(
        hospitalId = hospitalId,
        capaId = capaId,
        description = description,
        owner = dto.owner?.trim()?.ifEmpty { null },
        dueOn = dto.dueOn,
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun updateCapaAction(
    actionId: UUID,
    hospitalId: UUID,
    dto: CapaActionUpdateDto,
    actorId: UUID?,
  ): CapaAction {
    val action = capaActionRepository.findByIdAndHospitalId(actionId, hospitalId) ?: throw IllegalArgumentException("CAPA_ACTION_NOT_FOUND")
    dto.description?.let { action.description = it.trim().ifEmpty { throw IllegalArgumentException("CAPA_ACTION_DESCRIPTION_REQUIRED") } }
    dto.owner?.let { action.owner = it.trim().ifEmpty { null } }
    dto.dueOn?.let { action.dueOn = it }
    dto.status?.let {
      val next = it.trim().uppercase()
      if (next !in setOf("OPEN", "IN_PROGRESS", "COMPLETED", "CANCELLED")) throw IllegalArgumentException("CAPA_ACTION_STATUS_INVALID")
      action.status = next
      action.completedAt = if (next == "COMPLETED") (action.completedAt ?: Instant.now()) else null
    }
    action.updatedBy = actorId
    return capaActionRepository.save(action)
  }

  @Transactional
  fun verifyCapa(
    capaId: UUID,
    hospitalId: UUID,
    dto: CapaVerifyDto,
    actorId: UUID?,
  ): Capa {
    val capa = capaRepository.findByIdAndHospitalId(capaId, hospitalId) ?: throw IllegalArgumentException("CAPA_NOT_FOUND")
    val result = (
      dto.effectivenessResult
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "EFFECTIVE"
    )
    if (result !in setOf("EFFECTIVE", "NOT_EFFECTIVE", "PENDING")) throw IllegalArgumentException("CAPA_EFFECTIVENESS_RESULT_INVALID")
    val check = dto.effectivenessCheck?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CAPA_EFFECTIVENESS_CHECK_REQUIRED")
    capa.effectivenessCheck = check
    capa.effectivenessResult = result
    capa.verifiedBy = actorId
    capa.verifiedAt = Instant.now()
    dto.verificationDueOn?.let { capa.verificationDueOn = it }
    if (result == "NOT_EFFECTIVE") {
      capa.status = "OPEN"
      capa.closedAt = null
    } else if (result == "EFFECTIVE") {
      capa.status = "CLOSED"
      capa.closedAt = capa.closedAt ?: Instant.now()
    }
    capa.updatedBy = actorId
    return capaRepository.save(capa)
  }

  // --- incident trends -------------------------------------------------------
  @Transactional(readOnly = true)
  fun incidentTrends(
    hospitalId: UUID,
    months: Int,
  ): Map<String, Any?> {
    val window = months.coerceIn(1, 24)
    val incidents = incidentRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    val start = YearMonth.now().minusMonths((window - 1).toLong())
    val monthly = LinkedHashMap<String, Int>()
    for (i in 0 until window) {
      monthly[start.plusMonths(i.toLong()).toString()] = 0
    }
    incidents.forEach { incident ->
      val ym = YearMonth.from(incident.occurredAt.atZone(ZoneOffset.UTC))
      val key = ym.toString()
      if (monthly.containsKey(key)) monthly[key] = (monthly[key] ?: 0) + 1
    }
    val capas = capaRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val closedCapas = capas.count { it.status == "CLOSED" }
    return mapOf(
      "hospitalId" to hospitalId,
      "months" to window,
      "monthly" to monthly,
      "byType" to incidents.groupingBy { it.incidentType ?: "UNCLASSIFIED" }.eachCount(),
      "bySeverity" to incidents.groupingBy { it.severity }.eachCount(),
      "byStatus" to incidents.groupingBy { it.status }.eachCount(),
      "totalIncidents" to incidents.size,
      "openIncidents" to incidents.count { it.status != "CLOSED" },
      "capaTotal" to capas.size,
      "capaClosed" to closedCapas,
      "capaClosurePct" to if (capas.isEmpty()) 0 else (closedCapas * 100) / capas.size,
      "capaVerifiedEffective" to capas.count { it.effectivenessResult == "EFFECTIVE" },
      "capaNotEffective" to capas.count { it.effectivenessResult == "NOT_EFFECTIVE" },
    )
  }

  // --- audit template application -------------------------------------------
  @Transactional
  fun applyAuditTemplate(
    auditId: UUID,
    templateId: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): List<com.squamed.core.qms.domain.QmsAuditChecklistItem> {
    val audit = auditRepository.findByIdAndHospitalId(auditId, hospitalId) ?: throw IllegalArgumentException("AUDIT_NOT_FOUND")
    if (audit.status == "COMPLETED") throw IllegalStateException("AUDIT_ALREADY_COMPLETED")
    val template =
      auditTemplateRepository.findByIdAndHospitalIdIsNullOrHospitalId(templateId, hospitalId)
        ?: throw IllegalArgumentException("AUDIT_TEMPLATE_NOT_FOUND")
    val items = auditTemplateItemRepository.findByTemplateIdOrderByCreatedAtAsc(template.id!!)
    if (items.isEmpty()) throw IllegalArgumentException("AUDIT_TEMPLATE_EMPTY")
    return items.map { templateItem ->
      checklistRepository.save(
        com.squamed.core.qms.domain
          .QmsAuditChecklistItem(
            hospitalId = hospitalId,
            auditId = auditId,
            item = templateItem.item,
          ).also { it.createdBy = actorId },
      )
    }
  }

  @Transactional
  fun addChecklistItemsBulk(
    auditId: UUID,
    hospitalId: UUID,
    items: List<AuditChecklistCreateDto>,
    actorId: UUID?,
  ): List<com.squamed.core.qms.domain.QmsAuditChecklistItem> {
    val audit = auditRepository.findByIdAndHospitalId(auditId, hospitalId) ?: throw IllegalArgumentException("AUDIT_NOT_FOUND")
    if (audit.status == "COMPLETED") throw IllegalStateException("AUDIT_ALREADY_COMPLETED")
    if (items.isEmpty()) throw IllegalArgumentException("AUDIT_CHECKLIST_ITEMS_REQUIRED")
    return items.map { dto ->
      val text = dto.item.trim().ifEmpty { throw IllegalArgumentException("AUDIT_CHECKLIST_ITEM_REQUIRED") }
      checklistRepository.save(
        com.squamed.core.qms.domain
          .QmsAuditChecklistItem(
            hospitalId = hospitalId,
            auditId = auditId,
            item = text,
            compliant = dto.compliant,
            finding = dto.finding?.trim()?.ifEmpty { null },
            action = dto.action?.trim()?.ifEmpty { null },
          ).also { it.createdBy = actorId },
      )
    }
  }

  // --- regulatory submission packs ------------------------------------------
  @Transactional
  fun generateRegulatoryPack(
    hospitalId: UUID,
    dto: RegulatoryPackGenerateDto,
    actorId: UUID?,
  ): RegulatoryPack {
    val type =
      dto.packType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("REGULATORY_PACK_TYPE_REQUIRED")
    if (type !in PACK_TYPES) throw IllegalArgumentException("REGULATORY_PACK_TYPE_INVALID: $type")
    val from = dto.periodFrom
    val to = dto.periodTo
    if (from != null && to != null && to.isBefore(from)) throw IllegalArgumentException("REGULATORY_PACK_PERIOD_INVALID")
    val title = dto.title?.trim()?.ifEmpty { null } ?: "$type submission pack ${LocalDate.now()}"
    val indicators = indicatorRepository.findByHospitalIdOrderByCodeAsc(hospitalId)
    val incidents = incidentRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    val capas = capaRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val audits = auditRepository.findByHospitalIdOrderByScheduledOnDesc(hospitalId)
    val readiness = readinessService.readiness(hospitalId)
    val content: Map<String, Any?> =
      mapOf(
        "packType" to type,
        "hospitalId" to hospitalId.toString(),
        "periodFrom" to from?.toString(),
        "periodTo" to to?.toString(),
        "generatedAt" to Instant.now().toString(),
        "indicators" to
          indicators.map {
            mapOf("code" to it.code, "name" to it.name, "period" to it.period, "target" to it.target, "actual" to it.actual, "status" to it.status)
          },
        "incidentSummary" to
          mapOf(
            "total" to incidents.size,
            "open" to incidents.count { it.status != "CLOSED" },
            "bySeverity" to incidents.groupingBy { it.severity }.eachCount(),
            "byType" to incidents.groupingBy { it.incidentType ?: "UNCLASSIFIED" }.eachCount(),
          ),
        "capaSummary" to
          mapOf(
            "total" to capas.size,
            "closed" to capas.count { it.status == "CLOSED" },
            "overdue" to capas.count { it.status != "CLOSED" && it.dueOn != null && it.dueOn!!.isBefore(LocalDate.now()) },
          ),
        "auditSummary" to
          mapOf(
            "total" to audits.size,
            "completed" to audits.count { it.status == "COMPLETED" },
            "findings" to audits.mapNotNull { it.findings }.take(20),
          ),
        "readiness" to readiness,
      )
    val pack =
      RegulatoryPack(
        hospitalId = hospitalId,
        packType = type,
        title = title,
        periodFrom = from,
        periodTo = to,
        content = objectMapper.valueToTree(content),
      ).also { it.createdBy = actorId }
    return regulatoryPackRepository.save(pack)
  }

  @Transactional(readOnly = true)
  fun regulatoryPacks(hospitalId: UUID): List<RegulatoryPack> = regulatoryPackRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId)

  @Transactional(readOnly = true)
  fun regulatoryPack(
    id: UUID,
    hospitalId: UUID,
  ): RegulatoryPack = regulatoryPackRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("REGULATORY_PACK_NOT_FOUND")

  @Transactional
  fun updateRegulatoryPack(
    id: UUID,
    hospitalId: UUID,
    dto: RegulatoryPackUpdateDto,
    actorId: UUID?,
  ): RegulatoryPack {
    val pack = regulatoryPack(id, hospitalId)
    dto.status?.let {
      val next = it.trim().uppercase()
      if (next !in setOf("DRAFT", "READY", "SUBMITTED", "ARCHIVED")) throw IllegalArgumentException("REGULATORY_PACK_STATUS_INVALID")
      pack.status = next
      pack.submittedAt = if (next == "SUBMITTED") (pack.submittedAt ?: Instant.now()) else null
    }
    dto.referenceNo?.let { pack.referenceNo = it.trim().ifEmpty { null } }
    dto.notes?.let { pack.notes = it.trim().ifEmpty { null } }
    pack.updatedBy = actorId
    return regulatoryPackRepository.save(pack)
  }

  companion object {
    private val PACK_TYPES = setOf("NABH", "DPDP", "BMW", "CLINICAL_ESTABLISHMENT", "PCPNDT", "AERB", "NDPS", "FIRE_SAFETY", "QMS_ANNUAL")
  }
}
