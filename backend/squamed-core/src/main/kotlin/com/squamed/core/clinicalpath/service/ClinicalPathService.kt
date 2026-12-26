package com.squamed.core.clinicalpath.service

import com.squamed.core.clinicalpath.api.ClinPathCdsOverrideDto
import com.squamed.core.clinicalpath.api.ClinPathCdsOverrideRequest
import com.squamed.core.clinicalpath.api.ClinPathCdsRuleDto
import com.squamed.core.clinicalpath.api.ClinPathCdsRuleRequest
import com.squamed.core.clinicalpath.api.ClinPathHazardDto
import com.squamed.core.clinicalpath.api.ClinPathHazardRequest
import com.squamed.core.clinicalpath.api.ClinPathNoteTemplateDto
import com.squamed.core.clinicalpath.api.ClinPathNoteTemplateRequest
import com.squamed.core.clinicalpath.api.ClinPathOrderSetDto
import com.squamed.core.clinicalpath.api.ClinPathOrderSetLineDto
import com.squamed.core.clinicalpath.api.ClinPathOrderSetLineRequest
import com.squamed.core.clinicalpath.api.ClinPathOrderSetRequest
import com.squamed.core.clinicalpath.api.ClinPathPathwayDto
import com.squamed.core.clinicalpath.api.ClinPathPathwayRequest
import com.squamed.core.clinicalpath.api.ClinPathPmsDto
import com.squamed.core.clinicalpath.api.ClinPathPmsRequest
import com.squamed.core.clinicalpath.api.ClinPathSafetyCaseDto
import com.squamed.core.clinicalpath.api.ClinPathSafetyCaseRequest
import com.squamed.core.clinicalpath.api.ClinPathStatusRequest
import com.squamed.core.clinicalpath.api.ClinPathStepDto
import com.squamed.core.clinicalpath.api.ClinPathStepRequest
import com.squamed.core.clinicalpath.domain.ClinPathCdsOverrideLog
import com.squamed.core.clinicalpath.domain.ClinPathCdsRule
import com.squamed.core.clinicalpath.domain.ClinPathClinicalPathway
import com.squamed.core.clinicalpath.domain.ClinPathHazardLog
import com.squamed.core.clinicalpath.domain.ClinPathNoteTemplate
import com.squamed.core.clinicalpath.domain.ClinPathOrderSetLine
import com.squamed.core.clinicalpath.domain.ClinPathOrderSetTemplate
import com.squamed.core.clinicalpath.domain.ClinPathPathwayStep
import com.squamed.core.clinicalpath.domain.ClinPathPostMarketSurveillance
import com.squamed.core.clinicalpath.domain.ClinPathSafetyCase
import com.squamed.core.clinicalpath.repository.ClinPathCdsOverrideLogRepository
import com.squamed.core.clinicalpath.repository.ClinPathCdsRuleRepository
import com.squamed.core.clinicalpath.repository.ClinPathClinicalPathwayRepository
import com.squamed.core.clinicalpath.repository.ClinPathHazardLogRepository
import com.squamed.core.clinicalpath.repository.ClinPathNoteTemplateRepository
import com.squamed.core.clinicalpath.repository.ClinPathOrderSetLineRepository
import com.squamed.core.clinicalpath.repository.ClinPathOrderSetTemplateRepository
import com.squamed.core.clinicalpath.repository.ClinPathPathwayStepRepository
import com.squamed.core.clinicalpath.repository.ClinPathPostMarketSurveillanceRepository
import com.squamed.core.clinicalpath.repository.ClinPathSafetyCaseRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class ClinPathService(
  private val pathwayRepository: ClinPathClinicalPathwayRepository,
  private val stepRepository: ClinPathPathwayStepRepository,
  private val orderSetRepository: ClinPathOrderSetTemplateRepository,
  private val orderSetLineRepository: ClinPathOrderSetLineRepository,
  private val cdsRuleRepository: ClinPathCdsRuleRepository,
  private val cdsOverrideRepository: ClinPathCdsOverrideLogRepository,
  private val safetyCaseRepository: ClinPathSafetyCaseRepository,
  private val hazardRepository: ClinPathHazardLogRepository,
  private val pmsRepository: ClinPathPostMarketSurveillanceRepository,
  private val noteTemplateRepository: ClinPathNoteTemplateRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val PATHWAY_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val STEP_STATUSES = setOf("ACTIVE", "INACTIVE")
    val ORDER_SET_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val LINE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val CDS_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val OVERRIDE_STATUSES = setOf("LOGGED", "REVIEWED")
    val SAFETY_CASE_STATUSES = setOf("DRAFT", "APPROVED", "RETIRED")
    val HAZARD_STATUSES = setOf("OPEN", "MITIGATED", "CLOSED")
    val PMS_STATUSES = setOf("DRAFT", "SUBMITTED", "REVIEWED")
    val NOTE_TEMPLATE_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- Pathways ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun pathways(
    hospitalId: UUID,
    status: String?,
  ): List<ClinPathPathwayDto> {
    val st = optionalStatus(status, PATHWAY_STATUSES, "CLINPATH_PATHWAY_STATUS_INVALID")
    return pathwayRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ClinPathPathwayDto.from(it) }
  }

  @Transactional
  fun createPathway(
    hospitalId: UUID,
    req: ClinPathPathwayRequest,
  ): ClinPathPathwayDto {
    val saved =
      pathwayRepository.save(
        ClinPathClinicalPathway(
          hospitalId = hospitalId,
          pathwayCode = requiredText(req.pathwayCode, "CLINPATH_PATHWAY_CODE_INVALID", 60),
          name = requiredText(req.name, "CLINPATH_PATHWAY_NAME_INVALID", 200),
          specialty = clean(req.specialty, 120),
          pathwayVersion = clean(req.version, 40),
          status = "DRAFT",
        ),
      )
    return ClinPathPathwayDto.from(saved)
  }

  @Transactional
  fun updatePathwayStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinPathStatusRequest,
    actorId: UUID?,
  ): ClinPathPathwayDto {
    val status = normalizedStatus(req.status, PATHWAY_STATUSES, "CLINPATH_PATHWAY_STATUS_INVALID")
    val pathway =
      pathwayRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINPATH_PATHWAY_NOT_FOUND")
    val previous = pathway.status
    pathway.status = status
    when (status) {
      "ACTIVE" -> {
        pathway.approvedBy = actorId ?: pathway.approvedBy
        pathway.approvedAt = pathway.approvedAt ?: Instant.now()
      }

      "DRAFT" -> {
        pathway.approvedBy = null
        pathway.approvedAt = null
      }
    }
    val saved = pathwayRepository.save(pathway)
    if (status == "ACTIVE" && previous != "ACTIVE") {
      publish(
        eventType = "clinicalpath.pathway_approved",
        entityType = "clinical_pathway",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "pathwayId" to saved.id,
            "pathwayCode" to saved.pathwayCode,
            "name" to saved.name,
            "version" to saved.pathwayVersion,
            "status" to saved.status,
          ),
      )
    }
    return ClinPathPathwayDto.from(saved)
  }

  // --- Pathway steps -------------------------------------------------------
  @Transactional(readOnly = true)
  fun pathwaySteps(
    hospitalId: UUID,
    pathwayId: UUID?,
    status: String?,
  ): List<ClinPathStepDto> {
    val st = optionalStatus(status, STEP_STATUSES, "CLINPATH_STEP_STATUS_INVALID")
    return stepRepository
      .findByHospitalIdOrderByStepOrderAsc(hospitalId)
      .filter { pathwayId == null || it.pathwayId == pathwayId }
      .filter { st == null || it.status == st }
      .map { ClinPathStepDto.from(it) }
  }

  @Transactional
  fun createPathwayStep(
    hospitalId: UUID,
    req: ClinPathStepRequest,
  ): ClinPathStepDto {
    val stepOrder = req.stepOrder ?: throw IllegalArgumentException("CLINPATH_STEP_ORDER_REQUIRED")
    require(stepOrder > 0) { "CLINPATH_STEP_ORDER_INVALID" }
    req.pathwayId?.let { pathwayId ->
      pathwayRepository.findByIdAndHospitalId(pathwayId, hospitalId)
        ?: throw IllegalArgumentException("CLINPATH_PATHWAY_NOT_FOUND")
    }
    val saved =
      stepRepository.save(
        ClinPathPathwayStep(
          hospitalId = hospitalId,
          pathwayId = req.pathwayId,
          stepOrder = stepOrder,
          stepName = requiredText(req.stepName, "CLINPATH_STEP_NAME_INVALID", 200),
          description = clean(req.description, 4000),
          status = "ACTIVE",
        ),
      )
    return ClinPathStepDto.from(saved)
  }

  @Transactional
  fun updatePathwayStepStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinPathStatusRequest,
  ): ClinPathStepDto {
    val status = normalizedStatus(req.status, STEP_STATUSES, "CLINPATH_STEP_STATUS_INVALID")
    val step =
      stepRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINPATH_STEP_NOT_FOUND")
    step.status = status
    return ClinPathStepDto.from(stepRepository.save(step))
  }

  // --- Order sets ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun orderSets(
    hospitalId: UUID,
    status: String?,
  ): List<ClinPathOrderSetDto> {
    val st = optionalStatus(status, ORDER_SET_STATUSES, "CLINPATH_ORDER_SET_STATUS_INVALID")
    return orderSetRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ClinPathOrderSetDto.from(it) }
  }

  @Transactional
  fun createOrderSet(
    hospitalId: UUID,
    req: ClinPathOrderSetRequest,
  ): ClinPathOrderSetDto {
    val saved =
      orderSetRepository.save(
        ClinPathOrderSetTemplate(
          hospitalId = hospitalId,
          code = requiredText(req.code, "CLINPATH_ORDER_SET_CODE_INVALID", 60),
          name = requiredText(req.name, "CLINPATH_ORDER_SET_NAME_INVALID", 200),
          specialty = clean(req.specialty, 120),
          status = "DRAFT",
        ),
      )
    return ClinPathOrderSetDto.from(saved)
  }

  @Transactional
  fun updateOrderSetStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinPathStatusRequest,
  ): ClinPathOrderSetDto {
    val status = normalizedStatus(req.status, ORDER_SET_STATUSES, "CLINPATH_ORDER_SET_STATUS_INVALID")
    val orderSet =
      orderSetRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINPATH_ORDER_SET_NOT_FOUND")
    orderSet.status = status
    return ClinPathOrderSetDto.from(orderSetRepository.save(orderSet))
  }

  // --- Order set lines -----------------------------------------------------
  @Transactional(readOnly = true)
  fun orderSetLines(
    hospitalId: UUID,
    orderSetTemplateId: UUID?,
    status: String?,
  ): List<ClinPathOrderSetLineDto> {
    val st = optionalStatus(status, LINE_STATUSES, "CLINPATH_ORDER_SET_LINE_STATUS_INVALID")
    return orderSetLineRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { orderSetTemplateId == null || it.orderSetTemplateId == orderSetTemplateId }
      .filter { st == null || it.status == st }
      .map { ClinPathOrderSetLineDto.from(it) }
  }

  @Transactional
  fun createOrderSetLine(
    hospitalId: UUID,
    req: ClinPathOrderSetLineRequest,
  ): ClinPathOrderSetLineDto {
    req.orderSetTemplateId?.let { templateId ->
      orderSetRepository.findByIdAndHospitalId(templateId, hospitalId)
        ?: throw IllegalArgumentException("CLINPATH_ORDER_SET_NOT_FOUND")
    }
    val saved =
      orderSetLineRepository.save(
        ClinPathOrderSetLine(
          hospitalId = hospitalId,
          orderSetTemplateId = req.orderSetTemplateId,
          orderType = requiredText(req.orderType, "CLINPATH_ORDER_SET_LINE_TYPE_INVALID", 40).uppercase(),
          itemName = requiredText(req.itemName, "CLINPATH_ORDER_SET_LINE_ITEM_INVALID", 200),
          dose = clean(req.dose, 120),
          route = clean(req.route, 80),
          frequency = clean(req.frequency, 80),
          status = "ACTIVE",
        ),
      )
    return ClinPathOrderSetLineDto.from(saved)
  }

  @Transactional
  fun updateOrderSetLineStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinPathStatusRequest,
  ): ClinPathOrderSetLineDto {
    val status = normalizedStatus(req.status, LINE_STATUSES, "CLINPATH_ORDER_SET_LINE_STATUS_INVALID")
    val line =
      orderSetLineRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINPATH_ORDER_SET_LINE_NOT_FOUND")
    line.status = status
    return ClinPathOrderSetLineDto.from(orderSetLineRepository.save(line))
  }

  // --- CDS rules -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun cdsRules(
    hospitalId: UUID,
    status: String?,
  ): List<ClinPathCdsRuleDto> {
    val st = optionalStatus(status, CDS_STATUSES, "CLINPATH_CDS_RULE_STATUS_INVALID")
    return cdsRuleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ClinPathCdsRuleDto.from(it) }
  }

  @Transactional
  fun createCdsRule(
    hospitalId: UUID,
    req: ClinPathCdsRuleRequest,
  ): ClinPathCdsRuleDto {
    val saved =
      cdsRuleRepository.save(
        ClinPathCdsRule(
          hospitalId = hospitalId,
          ruleCode = requiredText(req.ruleCode, "CLINPATH_CDS_RULE_CODE_INVALID", 60),
          name = requiredText(req.name, "CLINPATH_CDS_RULE_NAME_INVALID", 200),
          triggerType = clean(req.triggerType, 80),
          conditionSummary = clean(req.conditionSummary, 4000),
          actionSummary = clean(req.actionSummary, 4000),
          severity = clean(req.severity, 20)?.uppercase() ?: "INFO",
          status = "DRAFT",
        ),
      )
    return ClinPathCdsRuleDto.from(saved)
  }

  @Transactional
  fun updateCdsRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinPathStatusRequest,
  ): ClinPathCdsRuleDto {
    val status = normalizedStatus(req.status, CDS_STATUSES, "CLINPATH_CDS_RULE_STATUS_INVALID")
    val rule =
      cdsRuleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINPATH_CDS_RULE_NOT_FOUND")
    rule.status = status
    return ClinPathCdsRuleDto.from(cdsRuleRepository.save(rule))
  }

  // --- CDS overrides -------------------------------------------------------
  @Transactional(readOnly = true)
  fun cdsOverrides(
    hospitalId: UUID,
    patientId: UUID?,
    cdsRuleId: UUID?,
    status: String?,
  ): List<ClinPathCdsOverrideDto> {
    val st = optionalStatus(status, OVERRIDE_STATUSES, "CLINPATH_CDS_OVERRIDE_STATUS_INVALID")
    return cdsOverrideRepository
      .findByHospitalIdOrderByOverriddenAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { cdsRuleId == null || it.cdsRuleId == cdsRuleId }
      .filter { st == null || it.status == st }
      .map { ClinPathCdsOverrideDto.from(it) }
  }

  @Transactional
  fun createCdsOverride(
    hospitalId: UUID,
    req: ClinPathCdsOverrideRequest,
    actorId: UUID?,
  ): ClinPathCdsOverrideDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    req.cdsRuleId?.let { ruleId ->
      cdsRuleRepository.findByIdAndHospitalId(ruleId, hospitalId)
        ?: throw IllegalArgumentException("CLINPATH_CDS_RULE_NOT_FOUND")
    }
    val saved =
      cdsOverrideRepository.save(
        ClinPathCdsOverrideLog(
          hospitalId = hospitalId,
          patientId = req.patientId,
          cdsRuleId = req.cdsRuleId,
          overrideReason = clean(req.overrideReason, 4000),
          overriddenBy = actorId,
          overriddenAt = Instant.now(),
          status = "LOGGED",
        ),
      )
    publish(
      eventType = "clinicalpath.cds_override_logged",
      entityType = "cds_override_log",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "overrideId" to saved.id,
          "patientId" to saved.patientId,
          "cdsRuleId" to saved.cdsRuleId,
          "overrideReason" to saved.overrideReason,
          "overriddenBy" to saved.overriddenBy,
          "status" to saved.status,
        ),
    )
    return ClinPathCdsOverrideDto.from(saved)
  }

  @Transactional
  fun updateCdsOverrideStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinPathStatusRequest,
  ): ClinPathCdsOverrideDto {
    val status = normalizedStatus(req.status, OVERRIDE_STATUSES, "CLINPATH_CDS_OVERRIDE_STATUS_INVALID")
    val override =
      cdsOverrideRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINPATH_CDS_OVERRIDE_NOT_FOUND")
    override.status = status
    return ClinPathCdsOverrideDto.from(cdsOverrideRepository.save(override))
  }

  // --- Safety cases --------------------------------------------------------
  @Transactional(readOnly = true)
  fun safetyCases(
    hospitalId: UUID,
    status: String?,
  ): List<ClinPathSafetyCaseDto> {
    val st = optionalStatus(status, SAFETY_CASE_STATUSES, "CLINPATH_SAFETY_CASE_STATUS_INVALID")
    return safetyCaseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ClinPathSafetyCaseDto.from(it) }
  }

  @Transactional
  fun createSafetyCase(
    hospitalId: UUID,
    req: ClinPathSafetyCaseRequest,
  ): ClinPathSafetyCaseDto {
    val saved =
      safetyCaseRepository.save(
        ClinPathSafetyCase(
          hospitalId = hospitalId,
          caseCode = requiredText(req.caseCode, "CLINPATH_SAFETY_CASE_CODE_INVALID", 60),
          title = requiredText(req.title, "CLINPATH_SAFETY_CASE_TITLE_INVALID", 200),
          hazardSummary = clean(req.hazardSummary, 4000),
          mitigation = clean(req.mitigation, 4000),
          status = "DRAFT",
        ),
      )
    return ClinPathSafetyCaseDto.from(saved)
  }

  @Transactional
  fun updateSafetyCaseStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinPathStatusRequest,
    actorId: UUID?,
  ): ClinPathSafetyCaseDto {
    val status = normalizedStatus(req.status, SAFETY_CASE_STATUSES, "CLINPATH_SAFETY_CASE_STATUS_INVALID")
    val safetyCase =
      safetyCaseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINPATH_SAFETY_CASE_NOT_FOUND")
    val previous = safetyCase.status
    safetyCase.status = status
    when (status) {
      "APPROVED" -> {
        safetyCase.approvedBy = actorId ?: safetyCase.approvedBy
        safetyCase.approvedAt = safetyCase.approvedAt ?: Instant.now()
      }

      "DRAFT" -> {
        safetyCase.approvedBy = null
        safetyCase.approvedAt = null
      }
    }
    val saved = safetyCaseRepository.save(safetyCase)
    if (status == "APPROVED" && previous != "APPROVED") {
      publish(
        eventType = "clinicalpath.safety_case_approved",
        entityType = "clinical_safety_case",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "safetyCaseId" to saved.id,
            "caseCode" to saved.caseCode,
            "title" to saved.title,
            "status" to saved.status,
          ),
      )
    }
    return ClinPathSafetyCaseDto.from(saved)
  }

  // --- Hazard log ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun hazards(
    hospitalId: UUID,
    status: String?,
  ): List<ClinPathHazardDto> {
    val st = optionalStatus(status, HAZARD_STATUSES, "CLINPATH_HAZARD_STATUS_INVALID")
    return hazardRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ClinPathHazardDto.from(it) }
  }

  @Transactional
  fun createHazard(
    hospitalId: UUID,
    req: ClinPathHazardRequest,
  ): ClinPathHazardDto {
    req.riskScore?.let { require(it >= 0) { "CLINPATH_HAZARD_RISK_SCORE_INVALID" } }
    val saved =
      hazardRepository.save(
        ClinPathHazardLog(
          hospitalId = hospitalId,
          hazardCode = requiredText(req.hazardCode, "CLINPATH_HAZARD_CODE_INVALID", 60),
          description = clean(req.description, 4000),
          severity = clean(req.severity, 20)?.uppercase() ?: "MEDIUM",
          likelihood = clean(req.likelihood, 20)?.uppercase(),
          riskScore = req.riskScore,
          status = "OPEN",
          owner = clean(req.owner, 160),
        ),
      )
    return ClinPathHazardDto.from(saved)
  }

  @Transactional
  fun updateHazardStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinPathStatusRequest,
  ): ClinPathHazardDto {
    val status = normalizedStatus(req.status, HAZARD_STATUSES, "CLINPATH_HAZARD_STATUS_INVALID")
    val hazard =
      hazardRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINPATH_HAZARD_NOT_FOUND")
    hazard.status = status
    return ClinPathHazardDto.from(hazardRepository.save(hazard))
  }

  // --- Post-market surveillance -------------------------------------------
  @Transactional(readOnly = true)
  fun pmsRecords(
    hospitalId: UUID,
    status: String?,
  ): List<ClinPathPmsDto> {
    val st = optionalStatus(status, PMS_STATUSES, "CLINPATH_PMS_STATUS_INVALID")
    return pmsRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ClinPathPmsDto.from(it) }
  }

  @Transactional
  fun createPms(
    hospitalId: UUID,
    req: ClinPathPmsRequest,
  ): ClinPathPmsDto {
    val adverseEvents = req.adverseEvents ?: 0
    require(adverseEvents >= 0) { "CLINPATH_PMS_ADVERSE_EVENTS_INVALID" }
    val saved =
      pmsRepository.save(
        ClinPathPostMarketSurveillance(
          hospitalId = hospitalId,
          productOrModule = requiredText(req.productOrModule, "CLINPATH_PMS_PRODUCT_INVALID", 200),
          period = requiredText(req.period, "CLINPATH_PMS_PERIOD_INVALID", 40),
          adverseEvents = adverseEvents,
          status = "DRAFT",
        ),
      )
    return ClinPathPmsDto.from(saved)
  }

  @Transactional
  fun updatePmsStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinPathStatusRequest,
    actorId: UUID?,
  ): ClinPathPmsDto {
    val status = normalizedStatus(req.status, PMS_STATUSES, "CLINPATH_PMS_STATUS_INVALID")
    val record =
      pmsRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINPATH_PMS_NOT_FOUND")
    record.status = status
    if (status == "REVIEWED") {
      record.reviewedBy = actorId ?: record.reviewedBy
      record.reviewedAt = record.reviewedAt ?: Instant.now()
    }
    return ClinPathPmsDto.from(pmsRepository.save(record))
  }

  // --- Note templates ------------------------------------------------------
  @Transactional(readOnly = true)
  fun noteTemplates(
    hospitalId: UUID,
    status: String?,
  ): List<ClinPathNoteTemplateDto> {
    val st = optionalStatus(status, NOTE_TEMPLATE_STATUSES, "CLINPATH_NOTE_TEMPLATE_STATUS_INVALID")
    return noteTemplateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ClinPathNoteTemplateDto.from(it) }
  }

  @Transactional
  fun createNoteTemplate(
    hospitalId: UUID,
    req: ClinPathNoteTemplateRequest,
  ): ClinPathNoteTemplateDto {
    val language =
      req.languageCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "CLINPATH_LANGUAGE_INVALID" }
    val saved =
      noteTemplateRepository.save(
        ClinPathNoteTemplate(
          hospitalId = hospitalId,
          templateCode = requiredText(req.templateCode, "CLINPATH_NOTE_TEMPLATE_CODE_INVALID", 60),
          name = requiredText(req.name, "CLINPATH_NOTE_TEMPLATE_NAME_INVALID", 200),
          specialty = clean(req.specialty, 120),
          languageCode = language,
          status = "DRAFT",
        ),
      )
    return ClinPathNoteTemplateDto.from(saved)
  }

  @Transactional
  fun updateNoteTemplateStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinPathStatusRequest,
  ): ClinPathNoteTemplateDto {
    val status = normalizedStatus(req.status, NOTE_TEMPLATE_STATUSES, "CLINPATH_NOTE_TEMPLATE_STATUS_INVALID")
    val template =
      noteTemplateRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINPATH_NOTE_TEMPLATE_NOT_FOUND")
    template.status = status
    return ClinPathNoteTemplateDto.from(noteTemplateRepository.save(template))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val pathways = pathwayRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val orderSets = orderSetRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val cdsRules = cdsRuleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val overrides = cdsOverrideRepository.findByHospitalIdOrderByOverriddenAtDesc(hospitalId)
    val safetyCases = safetyCaseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val hazards = hazardRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val pms = pmsRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val templates = noteTemplateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activePathways" to pathways.count { it.status == "ACTIVE" },
      "totalPathways" to pathways.size,
      "activeOrderSets" to orderSets.count { it.status == "ACTIVE" },
      "activeCdsRules" to cdsRules.count { it.status == "ACTIVE" },
      "loggedOverrides" to overrides.count { it.status == "LOGGED" },
      "approvedSafetyCases" to safetyCases.count { it.status == "APPROVED" },
      "openHazards" to hazards.count { it.status == "OPEN" },
      "submittedPms" to pms.count { it.status == "SUBMITTED" },
      "activeNoteTemplates" to templates.count { it.status == "ACTIVE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "clinicalpath",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "CLINICAL_PATH"),
      ),
    )
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("CLINPATH_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "CLINPATH_PATIENT_NOT_FOUND" }
  }

  private fun clean(
    value: String?,
    max: Int,
  ): String? = value?.trim()?.take(max)?.ifEmpty { null }

  private fun requiredText(
    value: String?,
    code: String,
    max: Int,
  ): String {
    val text = value?.trim().orEmpty()
    require(text.isNotEmpty() && text.length <= max) { code }
    return text
  }

  private fun normalizedStatus(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String {
    val status = value?.trim()?.uppercase().orEmpty()
    require(status in allowed) { code }
    return status
  }

  private fun optionalStatus(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String? {
    val status = value?.trim()?.uppercase()?.ifEmpty { null } ?: return null
    require(status in allowed) { code }
    return status
  }
}
