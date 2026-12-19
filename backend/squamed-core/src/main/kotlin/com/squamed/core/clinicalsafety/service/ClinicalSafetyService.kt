package com.squamed.core.clinicalsafety.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.clinicalsafety.api.ApplyTemplateDto
import com.squamed.core.clinicalsafety.api.ClinicalAuditCompleteDto
import com.squamed.core.clinicalsafety.api.ClinicalAuditCreateDto
import com.squamed.core.clinicalsafety.api.ClinicalAuditView
import com.squamed.core.clinicalsafety.api.ClinicalContextSummaryView
import com.squamed.core.clinicalsafety.api.CriticalResultActionDto
import com.squamed.core.clinicalsafety.api.CriticalResultEscalationView
import com.squamed.core.clinicalsafety.api.CriticalResultWorkflowView
import com.squamed.core.clinicalsafety.api.GrowthPointView
import com.squamed.core.clinicalsafety.api.HistoryEntryCreateDto
import com.squamed.core.clinicalsafety.api.HistoryEntryView
import com.squamed.core.clinicalsafety.api.ImmunizationSummaryView
import com.squamed.core.clinicalsafety.api.OrderSetCreateDto
import com.squamed.core.clinicalsafety.api.OrderSetItemDto
import com.squamed.core.clinicalsafety.api.OrderSetView
import com.squamed.core.clinicalsafety.api.PathwayCreateDto
import com.squamed.core.clinicalsafety.api.PathwayView
import com.squamed.core.clinicalsafety.api.ProblemCreateDto
import com.squamed.core.clinicalsafety.api.ProblemStatusDto
import com.squamed.core.clinicalsafety.api.ProblemView
import com.squamed.core.clinicalsafety.api.SmartOrderSuggestionView
import com.squamed.core.clinicalsafety.domain.ClinicalSafetyAudit
import com.squamed.core.clinicalsafety.domain.CriticalResultEscalation
import com.squamed.core.clinicalsafety.domain.OrderSetItem
import com.squamed.core.clinicalsafety.domain.OrderSetTemplate
import com.squamed.core.clinicalsafety.domain.PathwayTemplate
import com.squamed.core.clinicalsafety.domain.PatientHistoryEntry
import com.squamed.core.clinicalsafety.domain.ProblemListEntry
import com.squamed.core.clinicalsafety.repository.ClinicalSafetyAuditRepository
import com.squamed.core.clinicalsafety.repository.CriticalResultEscalationRepository
import com.squamed.core.clinicalsafety.repository.OrderSetItemRepository
import com.squamed.core.clinicalsafety.repository.OrderSetTemplateRepository
import com.squamed.core.clinicalsafety.repository.PathwayTemplateRepository
import com.squamed.core.clinicalsafety.repository.PatientHistoryEntryRepository
import com.squamed.core.clinicalsafety.repository.ProblemListRepository
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.encounter.api.OrderRequestDto
import com.squamed.core.encounter.api.OrderView
import com.squamed.core.encounter.repository.EncounterRepository
import com.squamed.core.encounter.service.EncounterService
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.laboratory.domain.CriticalResult
import com.squamed.core.laboratory.domain.CriticalResultAck
import com.squamed.core.laboratory.repository.CriticalResultAckRepository
import com.squamed.core.laboratory.repository.CriticalResultRepository
import com.squamed.core.masterdata.repository.DrugRepository
import com.squamed.core.paediatrics.repository.ImmunisationRecordRepository
import com.squamed.core.paediatrics.repository.PaediatricOpdVisitRepository
import com.squamed.core.patient.repository.MedicalHistoryRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class ClinicalSafetyService(
  private val problemListRepository: ProblemListRepository,
  private val patientHistoryEntryRepository: PatientHistoryEntryRepository,
  private val orderSetTemplateRepository: OrderSetTemplateRepository,
  private val orderSetItemRepository: OrderSetItemRepository,
  private val pathwayTemplateRepository: PathwayTemplateRepository,
  private val clinicalAuditRepository: ClinicalSafetyAuditRepository,
  private val criticalResultEscalationRepository: CriticalResultEscalationRepository,
  private val medicalHistoryRepository: MedicalHistoryRepository,
  private val paediatricOpdVisitRepository: PaediatricOpdVisitRepository,
  private val immunisationRecordRepository: ImmunisationRecordRepository,
  private val encounterRepository: EncounterRepository,
  private val encounterService: EncounterService,
  private val patientRecordRepository: PatientRecordRepository,
  private val drugRepository: DrugRepository,
  private val criticalResultRepository: CriticalResultRepository,
  private val criticalResultAckRepository: CriticalResultAckRepository,
) {
  private val mapper = ObjectMapper()

  // -- M1 structured context -------------------------------------------------

  @Transactional(readOnly = true)
  fun contextSummary(
    patientId: UUID,
    hospitalId: UUID?,
  ): ClinicalContextSummaryView {
    val problems = problemListRepository.listForPatient(patientId, hospitalId).map { ProblemView.from(it) }
    val structured = patientHistoryEntryRepository.listForPatient(patientId, hospitalId).map { HistoryEntryView.from(it) }
    val legacy =
      medicalHistoryRepository.findByPatientId(patientId).map { row ->
        HistoryEntryView(
          id = row.id,
          patientId = row.patientId,
          historyType = "medical",
          category = row.diagnosisCode,
          description = row.conditionName,
          onsetDate = row.onsetDate,
          status = if (row.resolvedDate != null) "resolved" else "active",
          notes = row.notes,
          source = "medical_history",
          recordedAt = row.createdAt,
        )
      }
    val immunizations =
      immunisationRecordRepository.list(hospitalId, patientId).map { row ->
        ImmunizationSummaryView(
          id = row.id,
          vaccineCode = row.vaccineCode,
          vaccineName = row.vaccineName,
          scheduleType = row.scheduleType,
          doseNumber = row.doseNumber,
          dueDate = row.dueDate,
          administeredDate = row.administeredDate,
          status = row.status,
        )
      }
    val growth =
      paediatricOpdVisitRepository.list(hospitalId, patientId).map { row ->
        GrowthPointView(
          visitDate = row.visitDate,
          ageMonths = row.ageMonths,
          weightKg = row.weightKg,
          heightCm = row.heightCm,
          headCircumferenceCm = row.headCircumferenceCm,
          bmi = row.bmi,
          weightForAgePercentile = row.weightForAgePercentile,
          heightForAgePercentile = row.heightForAgePercentile,
          bmiPercentile = row.bmiPercentile,
          growthStatus = row.growthStatus,
        )
      }
    return ClinicalContextSummaryView(patientId, problems, structured + legacy, immunizations, growth)
  }

  @Transactional
  fun createProblem(
    patientId: UUID,
    dto: ProblemCreateDto,
    hospitalId: UUID,
    actorId: UUID,
  ): ProblemView {
    val description = dto.description.trim()
    if (description.isEmpty()) throw IllegalArgumentException("PROBLEM_DESCRIPTION_REQUIRED")
    val priority = (dto.priority ?: "primary").trim().lowercase()
    if (priority !in setOf("primary", "secondary", "chronic")) throw IllegalArgumentException("PROBLEM_PRIORITY_INVALID")
    val row =
      problemListRepository.save(
        ProblemListEntry(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = dto.encounterId,
          code = dto.code?.trim()?.takeIf { it.isNotEmpty() },
          system = dto.system?.trim()?.takeIf { it.isNotEmpty() } ?: "ICD-10",
          description = description,
          onsetDate = dto.onsetDate,
          priority = priority,
          notes = dto.notes,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return ProblemView.from(row)
  }

  @Transactional
  fun updateProblemStatus(
    id: UUID,
    dto: ProblemStatusDto,
    hospitalId: UUID?,
    actorId: UUID,
  ): ProblemView {
    val row = problemListRepository.findById(id).orElseThrow { IllegalArgumentException("PROBLEM_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = dto.status.trim().lowercase()
    if (status !in setOf("active", "resolved", "inactive")) throw IllegalArgumentException("PROBLEM_STATUS_INVALID")
    row.status = status
    row.resolvedAt = if (status == "resolved") Instant.now() else null
    row.updatedBy = actorId
    problemListRepository.save(row)
    return ProblemView.from(row)
  }

  @Transactional
  fun createHistory(
    patientId: UUID,
    dto: HistoryEntryCreateDto,
    hospitalId: UUID,
    actorId: UUID,
  ): HistoryEntryView {
    val type = dto.historyType.trim().lowercase()
    if (type !in setOf("medical", "surgical", "family", "social")) throw IllegalArgumentException("HISTORY_TYPE_INVALID")
    val description = dto.description.trim()
    if (description.isEmpty()) throw IllegalArgumentException("HISTORY_DESCRIPTION_REQUIRED")
    val row =
      patientHistoryEntryRepository.save(
        PatientHistoryEntry(
          hospitalId = hospitalId,
          patientId = patientId,
          historyType = type,
          category = dto.category?.trim()?.takeIf { it.isNotEmpty() },
          description = description,
          onsetDate = dto.onsetDate,
          status = dto.status?.trim()?.lowercase() ?: "active",
          notes = dto.notes,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return HistoryEntryView.from(row)
  }

  // -- M2 order sets + pathways + smart search -------------------------------

  @Transactional(readOnly = true)
  fun listOrderSets(hospitalId: UUID?): List<OrderSetView> =
    orderSetTemplateRepository.listActive(hospitalId).map { template ->
      OrderSetView.from(template, orderSetItemRepository.findByTemplateIdOrderBySortOrderAsc(template.id!!))
    }

  @Transactional(readOnly = true)
  fun getOrderSet(
    id: UUID,
    hospitalId: UUID?,
  ): OrderSetView {
    val template = findOrderSet(id, hospitalId)
    return OrderSetView.from(template, orderSetItemRepository.findByTemplateIdOrderBySortOrderAsc(id))
  }

  @Transactional
  fun createOrderSet(
    dto: OrderSetCreateDto,
    hospitalId: UUID,
    actorId: UUID,
  ): OrderSetView {
    if (dto.code.isBlank() || dto.name.isBlank()) throw IllegalArgumentException("ORDER_SET_FIELDS_REQUIRED")
    if (dto.items.isEmpty() || dto.items.any { it.orderType.isBlank() || it.orderName.isBlank() }) {
      throw IllegalArgumentException("ORDER_SET_ITEMS_REQUIRED")
    }
    val template =
      orderSetTemplateRepository.save(
        OrderSetTemplate(
          hospitalId = hospitalId,
          code = dto.code.trim(),
          name = dto.name.trim(),
          description = dto.description,
          category = dto.category,
          isActive = true,
        ).also { it.createdBy = actorId },
      )
    val items =
      dto.items.mapIndexed { index, item ->
        orderSetItemRepository.save(
          OrderSetItem(
            templateId = template.id!!,
            orderType = item.orderType.trim(),
            orderCode = item.orderCode?.trim()?.takeIf { it.isNotEmpty() },
            orderName = item.orderName.trim(),
            defaultPriority = item.priority?.trim() ?: "routine",
            defaultInstructions = item.instructions,
            sortOrder = index + 1,
          ).also { it.createdBy = actorId },
        )
      }
    return OrderSetView.from(template, items)
  }

  @Transactional
  fun applyOrderSet(
    id: UUID,
    dto: ApplyTemplateDto,
    principal: SquamedPrincipal,
    hospitalId: UUID?,
  ): List<OrderView> {
    val template = findOrderSet(id, hospitalId)
    val items = orderSetItemRepository.findByTemplateIdOrderBySortOrderAsc(template.id!!)
    return applyOrders(
      items.map { OrderSetItemDto(it.orderType, it.orderCode, it.orderName, it.defaultPriority, it.defaultInstructions) },
      dto,
      principal,
      hospitalId,
    )
  }

  @Transactional(readOnly = true)
  fun listPathways(hospitalId: UUID?): List<PathwayView> =
    pathwayTemplateRepository.listActive(hospitalId).map { PathwayView.from(it, parseSteps(it.stepsJson)) }

  @Transactional
  fun createPathway(
    dto: PathwayCreateDto,
    hospitalId: UUID,
    actorId: UUID,
  ): PathwayView {
    if (dto.code.isBlank() || dto.name.isBlank()) throw IllegalArgumentException("PATHWAY_FIELDS_REQUIRED")
    if (dto.steps.isEmpty() || dto.steps.any { it.orderType.isBlank() || it.orderName.isBlank() }) {
      throw IllegalArgumentException("PATHWAY_STEPS_REQUIRED")
    }
    val row =
      pathwayTemplateRepository.save(
        PathwayTemplate(
          hospitalId = hospitalId,
          code = dto.code.trim(),
          name = dto.name.trim(),
          description = dto.description,
          conditionName = dto.conditionName,
          stepsJson = mapper.writeValueAsString(dto.steps),
          isActive = true,
        ).also { it.createdBy = actorId },
      )
    return PathwayView.from(row, dto.steps)
  }

  @Transactional
  fun applyPathway(
    id: UUID,
    dto: ApplyTemplateDto,
    principal: SquamedPrincipal,
    hospitalId: UUID?,
  ): List<OrderView> {
    val pathway = pathwayTemplateRepository.findById(id).orElseThrow { IllegalArgumentException("PATHWAY_NOT_FOUND") }
    if (!pathway.isActive) throw IllegalArgumentException("PATHWAY_INACTIVE")
    if (hospitalId != null && pathway.hospitalId != null && pathway.hospitalId != hospitalId) {
      throw AccessDeniedException("TENANT_FORBIDDEN")
    }
    return applyOrders(parseSteps(pathway.stepsJson), dto, principal, hospitalId)
  }

  @Transactional(readOnly = true)
  fun smartOrderSearch(
    query: String,
    hospitalId: UUID?,
  ): List<SmartOrderSuggestionView> {
    val term = query.trim().lowercase()
    if (term.length < 2) return emptyList()
    val out = mutableListOf<SmartOrderSuggestionView>()
    val templates = orderSetTemplateRepository.listActive(hospitalId).associateBy { it.id }
    for (item in orderSetItemRepository.findAll().sortedBy { it.orderName }) {
      val template = templates[item.templateId] ?: continue
      val haystack = listOfNotNull(item.orderType, item.orderCode, item.orderName, item.defaultInstructions).joinToString(" ").lowercase()
      if (haystack.contains(term)) {
        out +=
          SmartOrderSuggestionView(
            source = "order_set",
            orderType = item.orderType,
            orderCode = item.orderCode,
            orderName = item.orderName,
            priority = item.defaultPriority,
            instructions = item.defaultInstructions,
            detail = template.name,
          )
      }
    }
    for (drug in drugRepository.findByIsActiveTrue()) {
      val haystack = listOfNotNull(drug.code, drug.name, drug.genericName, drug.brandName).joinToString(" ").lowercase()
      if (haystack.contains(term)) {
        out +=
          SmartOrderSuggestionView(
            source = "drug_catalog",
            orderType = "medication",
            orderCode = drug.code,
            orderName = drug.name,
            priority = "routine",
            instructions = listOfNotNull(drug.strength, drug.route).joinToString(" ").takeIf { it.isNotBlank() },
            detail = drug.genericName,
          )
      }
    }
    return out.distinctBy { Triple(it.orderType, it.orderCode, it.orderName) }.take(25)
  }

  private fun applyOrders(
    items: List<OrderSetItemDto>,
    dto: ApplyTemplateDto,
    principal: SquamedPrincipal,
    hospitalId: UUID?,
  ): List<OrderView> {
    val encounter = encounterRepository.findById(dto.encounterId).orElseThrow { IllegalArgumentException("ENCOUNTER_NOT_FOUND") }
    requireSameHospital(hospitalId, encounter.hospitalId)
    if (encounter.status == "completed") throw IllegalStateException("ENCOUNTER_COMPLETED")
    val mrn =
      patientRecordRepository.findById(encounter.patientId).orElse(null)?.mrn
        ?: dto.patientMrn
        ?: throw IllegalArgumentException("PATIENT_MRN_REQUIRED")
    return items.map { item ->
      encounterService.placeOrder(
        encounter.id!!,
        OrderRequestDto(
          orderType = item.orderType,
          orderCode = item.orderCode,
          orderName = item.orderName,
          priority = item.priority ?: "routine",
          instructions = item.instructions,
          patientMrn = mrn,
        ),
        principal,
        hospitalId,
      )
    }
  }

  private fun findOrderSet(
    id: UUID,
    hospitalId: UUID?,
  ): OrderSetTemplate {
    val template = orderSetTemplateRepository.findById(id).orElseThrow { IllegalArgumentException("ORDER_SET_NOT_FOUND") }
    if (!template.isActive) throw IllegalArgumentException("ORDER_SET_INACTIVE")
    if (hospitalId != null && template.hospitalId != null && template.hospitalId != hospitalId) {
      throw AccessDeniedException("TENANT_FORBIDDEN")
    }
    return template
  }

  private fun parseSteps(raw: String): List<OrderSetItemDto> =
    try {
      mapper.readTree(raw).map { node ->
        OrderSetItemDto(
          orderType = node["orderType"]?.asText() ?: "",
          orderCode = node["orderCode"]?.asText()?.takeIf { it.isNotBlank() },
          orderName = node["orderName"]?.asText() ?: "",
          priority = node["priority"]?.asText()?.takeIf { it.isNotBlank() },
          instructions = node["instructions"]?.asText()?.takeIf { it.isNotBlank() },
        )
      }
    } catch (ex: Exception) {
      throw IllegalArgumentException("PATHWAY_STEPS_INVALID")
    }

  // -- G5 clinical audit / peer review ---------------------------------------

  @Transactional
  fun createAudit(
    dto: ClinicalAuditCreateDto,
    hospitalId: UUID,
    actorId: UUID,
  ): ClinicalAuditView {
    val title = dto.title.trim()
    if (title.isEmpty()) throw IllegalArgumentException("AUDIT_TITLE_REQUIRED")
    val type = if ((dto.reviewType ?: "audit").lowercase().contains("peer")) "peer_review" else "audit"
    val row =
      clinicalAuditRepository.save(
        ClinicalSafetyAudit(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          encounterId = dto.encounterId,
          reviewType = type,
          title = title,
          criteria = dto.criteria,
          dueDate = dto.dueDate,
        ).also { it.createdBy = actorId },
      )
    return ClinicalAuditView.from(row)
  }

  @Transactional(readOnly = true)
  fun listAudits(
    hospitalId: UUID?,
    status: String?,
    reviewType: String?,
  ): List<ClinicalAuditView> =
    clinicalAuditRepository
      .listForHospital(hospitalId)
      .filter { status.isNullOrBlank() || it.outcome.equals(status, ignoreCase = true) }
      .filter { reviewType.isNullOrBlank() || it.reviewType.equals(reviewType, ignoreCase = true) }
      .map { ClinicalAuditView.from(it) }

  @Transactional
  fun completeAudit(
    id: UUID,
    dto: ClinicalAuditCompleteDto,
    hospitalId: UUID?,
    actorId: UUID,
  ): ClinicalAuditView {
    val row = clinicalAuditRepository.findById(id).orElseThrow { IllegalArgumentException("AUDIT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    row.findings = dto.findings ?: row.findings
    row.recommendations = dto.recommendations ?: row.recommendations
    row.score = dto.score ?: row.score
    row.outcome = dto.outcome?.trim()?.lowercase() ?: "completed"
    row.reviewerId = actorId
    row.reviewedAt = Instant.now()
    row.updatedBy = actorId
    clinicalAuditRepository.save(row)
    return ClinicalAuditView.from(row)
  }

  // -- G5 critical result escalation + acknowledgement -----------------------

  @Transactional(readOnly = true)
  fun listCriticalResults(
    hospitalId: UUID?,
    status: String?,
  ): List<CriticalResultWorkflowView> =
    criticalResultRepository
      .findAllForHospital(hospitalId)
      .filter { status.isNullOrBlank() || it.status.equals(status, ignoreCase = true) }
      .map { toWorkflowView(it) }

  @Transactional
  fun escalateCriticalResult(
    id: UUID,
    dto: CriticalResultActionDto,
    principal: SquamedPrincipal,
    hospitalId: UUID?,
  ): CriticalResultWorkflowView {
    val cr = findCriticalResult(id, hospitalId)
    if (cr.status == "ACKNOWLEDGED") throw IllegalStateException("CRITICAL_RESULT_ALREADY_ACKNOWLEDGED")
    val level = (dto.level ?: (cr.escalatedLevel + 1)).coerceAtLeast(1)
    cr.escalatedLevel = maxOf(cr.escalatedLevel, level)
    cr.updatedBy = principal.userId
    criticalResultRepository.save(cr)
    logEscalation(cr, "escalated", level, dto, principal.userId)
    return toWorkflowView(cr)
  }

  @Transactional
  fun acknowledgeCriticalResult(
    id: UUID,
    dto: CriticalResultActionDto,
    principal: SquamedPrincipal,
    hospitalId: UUID?,
  ): CriticalResultWorkflowView {
    val cr = findCriticalResult(id, hospitalId)
    val now = Instant.now()
    if (cr.status != "ACKNOWLEDGED") {
      cr.status = "ACKNOWLEDGED"
      cr.ackedBy = principal.userId
      cr.ackedAt = now
      cr.updatedBy = principal.userId
      criticalResultRepository.save(cr)
    }
    logEscalation(cr, "acknowledged", maxOf(1, cr.escalatedLevel), dto, principal.userId)
    criticalResultAckRepository.save(
      CriticalResultAck(
        criticalResultId = cr.id!!,
        actorId = principal.userId,
        note = dto.notes ?: "Acknowledged via clinical safety workflow",
        occurredAt = now,
      ).also { it.createdBy = principal.userId },
    )
    return toWorkflowView(cr)
  }

  @Transactional(readOnly = true)
  fun listCriticalResultEscalations(
    id: UUID,
    hospitalId: UUID?,
  ): List<CriticalResultEscalationView> {
    val cr = findCriticalResult(id, hospitalId)
    return criticalResultEscalationRepository.findByCriticalResultIdOrderByOccurredAtDesc(cr.id!!).map { CriticalResultEscalationView.from(it) }
  }

  private fun findCriticalResult(
    id: UUID,
    hospitalId: UUID?,
  ): CriticalResult {
    val cr = criticalResultRepository.findById(id).orElseThrow { IllegalArgumentException("CRITICAL_RESULT_NOT_FOUND") }
    requireSameHospital(hospitalId, cr.hospitalId)
    return cr
  }

  private fun logEscalation(
    cr: CriticalResult,
    action: String,
    level: Int,
    dto: CriticalResultActionDto,
    actorId: UUID,
  ) {
    criticalResultEscalationRepository.save(
      CriticalResultEscalation(
        hospitalId = cr.hospitalId,
        criticalResultId = cr.id!!,
        patientId = cr.patientId,
        level = level,
        action = action,
        notifiedTo = dto.notifiedTo,
        channel = dto.channel,
        notes = dto.notes,
        actorId = actorId,
      ).also { it.createdBy = actorId },
    )
  }

  private fun toWorkflowView(cr: CriticalResult): CriticalResultWorkflowView =
    CriticalResultWorkflowView(
      id = cr.id,
      hospitalId = cr.hospitalId,
      patientId = cr.patientId,
      labOrderId = cr.labOrderId,
      labTestRequestId = cr.labTestRequestId,
      testCode = cr.testCode,
      testName = cr.testName,
      resultValue = cr.resultValue,
      criticality = cr.criticality,
      status = cr.status,
      escalatedLevel = cr.escalatedLevel,
      slaMinutes = cr.slaMinutes,
      ackedBy = cr.ackedBy,
      ackedAt = cr.ackedAt,
      createdAt = cr.createdAt,
      escalations =
        cr.id
          ?.let { criticalResultEscalationRepository.findByCriticalResultIdOrderByOccurredAtDesc(it) }
          ?.map { CriticalResultEscalationView.from(it) } ?: emptyList(),
    )
}
