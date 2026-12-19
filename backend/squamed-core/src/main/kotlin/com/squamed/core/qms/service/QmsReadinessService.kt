package com.squamed.core.qms.service

import com.squamed.core.qms.domain.AuditTemplate
import com.squamed.core.qms.domain.AuditTemplateItem
import com.squamed.core.qms.domain.ClinicalAudit
import com.squamed.core.qms.domain.MockAudit
import com.squamed.core.qms.domain.MockAuditItem
import com.squamed.core.qms.domain.SopDocument
import com.squamed.core.qms.domain.TrainingRecord
import com.squamed.core.qms.repository.AuditTemplateItemRepository
import com.squamed.core.qms.repository.AuditTemplateRepository
import com.squamed.core.qms.repository.CapaRepository
import com.squamed.core.qms.repository.ClinicalAuditRepository
import com.squamed.core.qms.repository.MockAuditItemRepository
import com.squamed.core.qms.repository.MockAuditRepository
import com.squamed.core.qms.repository.NabhIndicatorRepository
import com.squamed.core.qms.repository.QmsAuditRepository
import com.squamed.core.qms.repository.QmsIncidentRepository
import com.squamed.core.qms.repository.QmsIndicatorRepository
import com.squamed.core.qms.repository.SopDocumentRepository
import com.squamed.core.qms.repository.TrainingRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class AuditTemplateItemDto(
  val section: String? = null,
  val item: String? = null,
  val weight: Int? = null,
)

data class AuditTemplateCreateDto(
  val code: String? = null,
  val name: String? = null,
  val standard: String? = null,
  val templateVersion: Int? = null,
  val items: List<AuditTemplateItemDto>? = null,
)

data class MockAuditCreateDto(
  val templateId: UUID? = null,
  val title: String? = null,
  val standard: String? = null,
  val scheduledOn: LocalDate? = null,
  val inspector: String? = null,
)

data class MockAuditUpdateDto(
  val title: String? = null,
  val scheduledOn: LocalDate? = null,
  val status: String? = null,
  val findings: String? = null,
  val inspector: String? = null,
  val closureNotes: String? = null,
)

data class MockAuditItemUpdateDto(
  val compliant: Boolean? = null,
  val score: Int? = null,
  val finding: String? = null,
  val action: String? = null,
)

data class SopCreateDto(
  val code: String? = null,
  val title: String? = null,
  val category: String? = null,
  val status: String? = null,
  val effectiveOn: LocalDate? = null,
  val reviewDueOn: LocalDate? = null,
  val owner: String? = null,
  val body: String? = null,
  val publish: Boolean? = null,
)

data class TrainingCreateDto(
  val staffUserId: UUID? = null,
  val staffName: String? = null,
  val topic: String? = null,
  val trainingType: String? = null,
  val completedOn: LocalDate? = null,
  val validUntil: LocalDate? = null,
  val score: BigDecimal? = null,
  val trainer: String? = null,
  val status: String? = null,
)

data class ClinicalAuditCreateDto(
  val title: String? = null,
  val auditType: String? = null,
  val department: String? = null,
  val period: String? = null,
  val casesReviewed: Int? = null,
  val casesCompliant: Int? = null,
  val findings: String? = null,
  val recommendations: String? = null,
  val reviewedOn: LocalDate? = null,
)

data class ClinicalAuditUpdateDto(
  val status: String? = null,
  val findings: String? = null,
  val recommendations: String? = null,
  val casesReviewed: Int? = null,
  val casesCompliant: Int? = null,
)

@Service
class QmsReadinessService(
  private val nabhIndicatorRepository: NabhIndicatorRepository,
  private val auditTemplateRepository: AuditTemplateRepository,
  private val auditTemplateItemRepository: AuditTemplateItemRepository,
  private val mockAuditRepository: MockAuditRepository,
  private val mockAuditItemRepository: MockAuditItemRepository,
  private val sopRepository: SopDocumentRepository,
  private val trainingRepository: TrainingRecordRepository,
  private val clinicalAuditRepository: ClinicalAuditRepository,
  private val indicatorRepository: QmsIndicatorRepository,
  private val incidentRepository: QmsIncidentRepository,
  private val capaRepository: CapaRepository,
  private val auditRepository: QmsAuditRepository,
) {
  @Transactional(readOnly = true)
  fun nabhIndicators(): List<com.squamed.core.qms.domain.NabhIndicator> = nabhIndicatorRepository.findByActiveTrueOrderByCodeAsc()

  // --- audit templates -------------------------------------------------------
  @Transactional(readOnly = true)
  fun auditTemplates(hospitalId: UUID): List<AuditTemplate> = auditTemplateRepository.findByHospitalIdIsNullOrHospitalIdOrderByCodeAsc(hospitalId)

  @Transactional(readOnly = true)
  fun auditTemplateDetail(
    id: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> {
    val template =
      auditTemplateRepository.findByIdAndHospitalIdIsNullOrHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AUDIT_TEMPLATE_NOT_FOUND")
    return mapOf("template" to template, "items" to auditTemplateItemRepository.findByTemplateIdOrderByCreatedAtAsc(id))
  }

  @Transactional
  fun createAuditTemplate(
    hospitalId: UUID,
    dto: AuditTemplateCreateDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val code =
      dto.code
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("AUDIT_TEMPLATE_CODE_REQUIRED")
    val name = dto.name?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("AUDIT_TEMPLATE_NAME_REQUIRED")
    val existing = auditTemplateRepository.findByHospitalIdAndCode(hospitalId, code)
    val version = dto.templateVersion ?: ((existing.maxOfOrNull { it.templateVersion } ?: 0) + 1)
    if (existing.any { it.templateVersion == version }) throw IllegalStateException("AUDIT_TEMPLATE_VERSION_EXISTS")
    val template =
      auditTemplateRepository.save(
        AuditTemplate(
          hospitalId = hospitalId,
          code = code,
          name = name,
          standard =
            dto.standard
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "NABH",
          templateVersion = version,
        ).also { it.createdBy = actorId },
      )
    val items =
      (dto.items ?: emptyList()).mapNotNull { item ->
        val text = item.item?.trim()?.ifEmpty { null } ?: return@mapNotNull null
        auditTemplateItemRepository.save(
          AuditTemplateItem(
            templateId = template.id!!,
            section = item.section?.trim()?.ifEmpty { null },
            item = text,
            weight = item.weight ?: 1,
          ).also { it.createdBy = actorId },
        )
      }
    return mapOf("template" to template, "items" to items)
  }

  @Transactional
  fun addAuditTemplateItem(
    templateId: UUID,
    hospitalId: UUID,
    dto: AuditTemplateItemDto,
    actorId: UUID?,
  ): AuditTemplateItem {
    val template =
      auditTemplateRepository.findByIdAndHospitalIdIsNullOrHospitalId(templateId, hospitalId)
        ?: throw IllegalArgumentException("AUDIT_TEMPLATE_NOT_FOUND")
    val text = dto.item?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("AUDIT_TEMPLATE_ITEM_REQUIRED")
    return auditTemplateItemRepository.save(
      AuditTemplateItem(
        templateId = template.id!!,
        section = dto.section?.trim()?.ifEmpty { null },
        item = text,
        weight = dto.weight ?: 1,
      ).also { it.createdBy = actorId },
    )
  }

  // --- mock audits -----------------------------------------------------------
  @Transactional
  fun createMockAudit(
    hospitalId: UUID,
    dto: MockAuditCreateDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val title = dto.title?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("MOCK_AUDIT_TITLE_REQUIRED")
    val template =
      dto.templateId?.let {
        auditTemplateRepository.findByIdAndHospitalIdIsNullOrHospitalId(it, hospitalId)
          ?: throw IllegalArgumentException("AUDIT_TEMPLATE_NOT_FOUND")
      }
    val audit =
      mockAuditRepository.save(
        MockAudit(
          hospitalId = hospitalId,
          templateId = template?.id,
          title = title,
          standard =
            dto.standard
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: template?.standard ?: "NABH",
          scheduledOn = dto.scheduledOn ?: LocalDate.now(),
          inspector = dto.inspector?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    val items =
      template?.let { tpl ->
        auditTemplateItemRepository.findByTemplateIdOrderByCreatedAtAsc(tpl.id!!).map { item ->
          mockAuditItemRepository.save(
            MockAuditItem(
              hospitalId = hospitalId,
              mockAuditId = audit.id!!,
              item = item.item,
              section = item.section,
            ).also { it.createdBy = actorId },
          )
        }
      } ?: emptyList()
    return mapOf("audit" to audit, "items" to items)
  }

  @Transactional(readOnly = true)
  fun mockAudits(hospitalId: UUID): List<MockAudit> = mockAuditRepository.findByHospitalIdOrderByScheduledOnDesc(hospitalId)

  @Transactional(readOnly = true)
  fun mockAuditDetail(
    id: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> {
    val audit = mockAuditRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("MOCK_AUDIT_NOT_FOUND")
    return mapOf("audit" to audit, "items" to mockAuditItemRepository.findByMockAuditIdOrderByCreatedAtAsc(id))
  }

  @Transactional
  fun updateMockAudit(
    id: UUID,
    hospitalId: UUID,
    dto: MockAuditUpdateDto,
    actorId: UUID?,
  ): MockAudit {
    val audit = mockAuditRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("MOCK_AUDIT_NOT_FOUND")
    dto.title?.let { audit.title = it.trim().ifEmpty { throw IllegalArgumentException("MOCK_AUDIT_TITLE_REQUIRED") } }
    dto.scheduledOn?.let { audit.scheduledOn = it }
    dto.findings?.let { audit.findings = it.trim().ifEmpty { null } }
    dto.inspector?.let { audit.inspector = it.trim().ifEmpty { null } }
    dto.closureNotes?.let { audit.closureNotes = it.trim().ifEmpty { null } }
    dto.status?.let {
      val next = it.trim().uppercase()
      if (next !in setOf("PLANNED", "IN_PROGRESS", "COMPLETED")) throw IllegalArgumentException("MOCK_AUDIT_STATUS_INVALID")
      audit.status = next
      audit.completedAt = if (next == "COMPLETED") (audit.completedAt ?: Instant.now()) else null
    }
    audit.updatedBy = actorId
    return mockAuditRepository.save(audit)
  }

  @Transactional
  fun updateMockAuditItem(
    auditId: UUID,
    itemId: UUID,
    hospitalId: UUID,
    dto: MockAuditItemUpdateDto,
    actorId: UUID?,
  ): MockAuditItem {
    val audit = mockAuditRepository.findByIdAndHospitalId(auditId, hospitalId) ?: throw IllegalArgumentException("MOCK_AUDIT_NOT_FOUND")
    if (audit.status == "COMPLETED") throw IllegalStateException("MOCK_AUDIT_ALREADY_COMPLETED")
    val item = mockAuditItemRepository.findByIdAndHospitalId(itemId, hospitalId) ?: throw IllegalArgumentException("MOCK_AUDIT_ITEM_NOT_FOUND")
    if (item.mockAuditId != auditId) throw IllegalArgumentException("MOCK_AUDIT_ITEM_NOT_FOUND")
    dto.compliant?.let {
      item.compliant = it
      if (dto.score == null) item.score = if (it) 1 else 0
      item.closureStatus =
        if (it) {
          "NA"
        } else if (item.closureStatus == "CLOSED") {
          "CLOSED"
        } else {
          "OPEN"
        }
    }
    dto.score?.let {
      if (it < 0) throw IllegalArgumentException("MOCK_AUDIT_SCORE_INVALID")
      item.score = it
    }
    dto.finding?.let { item.finding = it.trim().ifEmpty { null } }
    dto.action?.let { item.action = it.trim().ifEmpty { null } }
    item.updatedBy = actorId
    return mockAuditItemRepository.save(item)
  }

  @Transactional
  fun completeMockAudit(
    id: UUID,
    hospitalId: UUID,
    findings: String?,
    actorId: UUID?,
  ): Map<String, Any?> {
    val audit = mockAuditRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("MOCK_AUDIT_NOT_FOUND")
    if (audit.status == "COMPLETED") throw IllegalStateException("MOCK_AUDIT_ALREADY_COMPLETED")
    val items = mockAuditItemRepository.findByMockAuditIdOrderByCreatedAtAsc(id)
    audit.score = items.sumOf { it.score }
    audit.maxScore = items.size
    audit.status = "COMPLETED"
    audit.completedAt = Instant.now()
    findings?.let { audit.findings = it.trim().ifEmpty { null } }
    val gaps = items.count { it.compliant == false }
    audit.closureStatus = if (gaps > 0) "GAPS_OPEN" else "CLOSED"
    if (gaps == 0) audit.closedAt = Instant.now()
    audit.updatedBy = actorId
    mockAuditRepository.save(audit)
    return mapOf("audit" to audit, "items" to items)
  }

  // --- SOP version control ---------------------------------------------------
  @Transactional(readOnly = true)
  fun sops(hospitalId: UUID): List<SopDocument> = sopRepository.findByHospitalIdOrderByCodeAscDocVersionDesc(hospitalId)

  @Transactional
  fun createSop(
    hospitalId: UUID,
    dto: SopCreateDto,
    actorId: UUID?,
  ): SopDocument {
    val code =
      dto.code
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("SOP_CODE_REQUIRED")
    val title = dto.title?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("SOP_TITLE_REQUIRED")
    val existing = sopRepository.findByHospitalIdAndCodeOrderByDocVersionDesc(hospitalId, code)
    val version = (existing.maxOfOrNull { it.docVersion } ?: 0) + 1
    val status = if (dto.publish == true) "ACTIVE" else normalizeSopStatus(dto.status ?: "DRAFT")
    if (status == "ACTIVE") {
      existing.filter { it.status == "ACTIVE" }.forEach {
        it.status = "SUPERSEDED"
        it.updatedBy = actorId
        sopRepository.save(it)
      }
    }
    return sopRepository.save(
      SopDocument(
        hospitalId = hospitalId,
        code = code,
        title = title,
        category = dto.category?.trim()?.ifEmpty { null },
        docVersion = version,
        status = status,
        effectiveOn = dto.effectiveOn ?: if (status == "ACTIVE") LocalDate.now() else null,
        reviewDueOn = dto.reviewDueOn,
        owner = dto.owner?.trim()?.ifEmpty { null },
        body = dto.body?.trim()?.ifEmpty { null },
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun newSopVersion(
    id: UUID,
    hospitalId: UUID,
    dto: SopCreateDto,
    actorId: UUID?,
  ): SopDocument {
    val source = sopRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("SOP_NOT_FOUND")
    val latest = sopRepository.findByHospitalIdAndCodeOrderByDocVersionDesc(hospitalId, source.code).firstOrNull()
    val nextVersion = (latest?.docVersion ?: source.docVersion) + 1
    val status = if (dto.publish == true) "ACTIVE" else normalizeSopStatus(dto.status ?: "DRAFT")
    if (status == "ACTIVE") {
      sopRepository
        .findByHospitalIdAndCodeOrderByDocVersionDesc(hospitalId, source.code)
        .filter { it.status == "ACTIVE" }
        .forEach {
          it.status = "SUPERSEDED"
          it.updatedBy = actorId
          sopRepository.save(it)
        }
    }
    return sopRepository.save(
      SopDocument(
        hospitalId = hospitalId,
        code = source.code,
        title = dto.title?.trim()?.ifEmpty { null } ?: source.title,
        category = dto.category?.trim()?.ifEmpty { null } ?: source.category,
        docVersion = nextVersion,
        status = status,
        effectiveOn = dto.effectiveOn ?: if (status == "ACTIVE") LocalDate.now() else null,
        reviewDueOn = dto.reviewDueOn ?: source.reviewDueOn,
        owner = dto.owner?.trim()?.ifEmpty { null } ?: source.owner,
        body = dto.body?.trim()?.ifEmpty { null } ?: source.body,
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun updateSopStatus(
    id: UUID,
    hospitalId: UUID,
    status: String?,
    actorId: UUID?,
  ): SopDocument {
    val sop = sopRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("SOP_NOT_FOUND")
    val next = normalizeSopStatus(status ?: throw IllegalArgumentException("SOP_STATUS_REQUIRED"))
    if (next == "ACTIVE") {
      sopRepository
        .findByHospitalIdAndCodeOrderByDocVersionDesc(hospitalId, sop.code)
        .filter { it.id != sop.id && it.status == "ACTIVE" }
        .forEach {
          it.status = "SUPERSEDED"
          it.updatedBy = actorId
          sopRepository.save(it)
        }
      sop.effectiveOn = sop.effectiveOn ?: LocalDate.now()
    }
    sop.status = next
    sop.updatedBy = actorId
    return sopRepository.save(sop)
  }

  // --- training records ------------------------------------------------------
  @Transactional(readOnly = true)
  fun trainings(hospitalId: UUID): List<TrainingRecord> = trainingRepository.findByHospitalIdOrderByCompletedOnDesc(hospitalId)

  @Transactional
  fun createTraining(
    hospitalId: UUID,
    dto: TrainingCreateDto,
    actorId: UUID?,
  ): TrainingRecord {
    val staffName = dto.staffName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("TRAINING_STAFF_REQUIRED")
    val topic = dto.topic?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("TRAINING_TOPIC_REQUIRED")
    return trainingRepository.save(
      TrainingRecord(
        hospitalId = hospitalId,
        staffUserId = dto.staffUserId,
        staffName = staffName,
        topic = topic,
        trainingType =
          dto.trainingType
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "INDUCTION",
        completedOn = dto.completedOn ?: LocalDate.now(),
        validUntil = dto.validUntil,
        score = dto.score,
        trainer = dto.trainer?.trim()?.ifEmpty { null },
        status =
          dto.status
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "COMPLETED",
      ).also { it.createdBy = actorId },
    )
  }

  // --- clinical audit / peer review -----------------------------------------
  @Transactional(readOnly = true)
  fun clinicalAudits(hospitalId: UUID): List<ClinicalAudit> = clinicalAuditRepository.findByHospitalIdOrderByReviewedOnDesc(hospitalId)

  @Transactional
  fun createClinicalAudit(
    hospitalId: UUID,
    dto: ClinicalAuditCreateDto,
    actorId: UUID?,
  ): ClinicalAudit {
    val title = dto.title?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CLINICAL_AUDIT_TITLE_REQUIRED")
    val reviewed = dto.casesReviewed ?: 0
    val compliant = dto.casesCompliant ?: 0
    if (reviewed < 0 || compliant < 0 || compliant > reviewed) throw IllegalArgumentException("CLINICAL_AUDIT_CASES_INVALID")
    val type = (
      dto.auditType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "CLINICAL"
    )
    if (type !in setOf("CLINICAL", "PEER_REVIEW", "MORTALITY", "PRESCRIPTION")) throw IllegalArgumentException("CLINICAL_AUDIT_TYPE_INVALID")
    return clinicalAuditRepository.save(
      ClinicalAudit(
        hospitalId = hospitalId,
        title = title,
        auditType = type,
        department = dto.department?.trim()?.ifEmpty { null },
        period = dto.period?.trim()?.ifEmpty { null },
        casesReviewed = reviewed,
        casesCompliant = compliant,
        findings = dto.findings?.trim()?.ifEmpty { null },
        recommendations = dto.recommendations?.trim()?.ifEmpty { null },
        reviewedOn = dto.reviewedOn ?: LocalDate.now(),
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun updateClinicalAudit(
    id: UUID,
    hospitalId: UUID,
    dto: ClinicalAuditUpdateDto,
    actorId: UUID?,
  ): ClinicalAudit {
    val audit = clinicalAuditRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("CLINICAL_AUDIT_NOT_FOUND")
    dto.status?.let {
      val next = it.trim().uppercase()
      if (next !in setOf("OPEN", "CLOSED")) throw IllegalArgumentException("CLINICAL_AUDIT_STATUS_INVALID")
      audit.status = next
    }
    dto.findings?.let { audit.findings = it.trim().ifEmpty { null } }
    dto.recommendations?.let { audit.recommendations = it.trim().ifEmpty { null } }
    dto.casesReviewed?.let { audit.casesReviewed = it }
    dto.casesCompliant?.let { audit.casesCompliant = it }
    if (audit.casesReviewed < 0 || audit.casesCompliant < 0 || audit.casesCompliant > audit.casesReviewed) {
      throw IllegalArgumentException("CLINICAL_AUDIT_CASES_INVALID")
    }
    audit.updatedBy = actorId
    return clinicalAuditRepository.save(audit)
  }

  // --- readiness summary -----------------------------------------------------
  @Transactional(readOnly = true)
  fun readiness(hospitalId: UUID): Map<String, Any?> {
    val indicators = indicatorRepository.findByHospitalIdOrderByCodeAsc(hospitalId)
    val mockAudits = mockAuditRepository.findByHospitalIdOrderByScheduledOnDesc(hospitalId)
    val completedAudits = mockAudits.filter { it.status == "COMPLETED" && (it.maxScore ?: 0) > 0 }
    val avgAuditPct =
      if (completedAudits.isEmpty()) {
        BigDecimal.ZERO
      } else {
        completedAudits
          .map { BigDecimal.valueOf((it.score ?: 0).toLong() * 100).divide(BigDecimal.valueOf((it.maxScore ?: 1).toLong()), 2, RoundingMode.HALF_UP) }
          .fold(BigDecimal.ZERO, BigDecimal::add)
          .divide(BigDecimal.valueOf(completedAudits.size.toLong()), 1, RoundingMode.HALF_UP)
      }
    val sops = sopRepository.findByHospitalIdOrderByCodeAscDocVersionDesc(hospitalId)
    val activeSops = sops.filter { it.status == "ACTIVE" }
    val trainings = trainingRepository.findByHospitalIdOrderByCompletedOnDesc(hospitalId)
    val clinicalAudits = clinicalAuditRepository.findByHospitalIdOrderByReviewedOnDesc(hospitalId)
    val reviewed = clinicalAudits.sumOf { it.casesReviewed }
    val compliant = clinicalAudits.sumOf { it.casesCompliant }
    val clinicalCompliance =
      if (reviewed == 0) {
        BigDecimal.ZERO
      } else {
        BigDecimal.valueOf(compliant.toLong() * 100).divide(BigDecimal.valueOf(reviewed.toLong()), 1, RoundingMode.HALF_UP)
      }
    val incidents = incidentRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    val capas = capaRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val today = LocalDate.now()
    return mapOf(
      "hospitalId" to hospitalId,
      "nabhIndicatorsDefined" to nabhIndicatorRepository.findByActiveTrueOrderByCodeAsc().size,
      "indicatorsRecorded" to indicators.size,
      "indicatorsOffTrack" to indicators.count { it.status == "OFF_TRACK" },
      "mockAuditsTotal" to mockAudits.size,
      "mockAuditsCompleted" to completedAudits.size,
      "mockAuditAveragePct" to avgAuditPct,
      "activeSops" to activeSops.size,
      "sopsDueReview" to activeSops.count { it.reviewDueOn != null && it.reviewDueOn!!.isBefore(today) },
      "trainingRecords" to trainings.size,
      "trainingsValid" to trainings.count { it.validUntil == null || !it.validUntil!!.isBefore(today) },
      "clinicalAudits" to clinicalAudits.size,
      "peerReviews" to clinicalAudits.count { it.auditType == "PEER_REVIEW" },
      "clinicalCompliancePct" to clinicalCompliance,
      "openIncidents" to incidents.count { it.status != "CLOSED" },
      "openCapas" to capas.count { it.status != "CLOSED" },
      "overdueCapas" to capas.count { it.status != "CLOSED" && it.dueOn != null && it.dueOn!!.isBefore(today) },
      "auditsPlanned" to auditRepository.findByHospitalIdOrderByScheduledOnDesc(hospitalId).count { it.status != "COMPLETED" },
    )
  }

  private fun normalizeSopStatus(raw: String): String {
    val next = raw.trim().uppercase()
    if (next !in setOf("DRAFT", "ACTIVE", "SUPERSEDED", "RETIRED")) throw IllegalArgumentException("SOP_STATUS_INVALID")
    return next
  }
}
