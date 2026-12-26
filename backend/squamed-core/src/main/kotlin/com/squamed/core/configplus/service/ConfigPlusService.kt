package com.squamed.core.configplus.service

import com.squamed.core.configplus.api.ConfigPlusConfigVersionDto
import com.squamed.core.configplus.api.ConfigPlusConfigVersionRequest
import com.squamed.core.configplus.api.ConfigPlusCutoverPlanDto
import com.squamed.core.configplus.api.ConfigPlusCutoverPlanRequest
import com.squamed.core.configplus.api.ConfigPlusCutoverTaskDto
import com.squamed.core.configplus.api.ConfigPlusCutoverTaskRequest
import com.squamed.core.configplus.api.ConfigPlusExtensionDto
import com.squamed.core.configplus.api.ConfigPlusExtensionRequest
import com.squamed.core.configplus.api.ConfigPlusFormDto
import com.squamed.core.configplus.api.ConfigPlusFormRequest
import com.squamed.core.configplus.api.ConfigPlusHelpArticleDto
import com.squamed.core.configplus.api.ConfigPlusHelpArticleRequest
import com.squamed.core.configplus.api.ConfigPlusHypercareDto
import com.squamed.core.configplus.api.ConfigPlusHypercareRequest
import com.squamed.core.configplus.api.ConfigPlusPilotCriterionDto
import com.squamed.core.configplus.api.ConfigPlusPilotCriterionRequest
import com.squamed.core.configplus.api.ConfigPlusPrintTemplateDto
import com.squamed.core.configplus.api.ConfigPlusPrintTemplateRequest
import com.squamed.core.configplus.api.ConfigPlusReleaseNoteDto
import com.squamed.core.configplus.api.ConfigPlusReleaseNoteRequest
import com.squamed.core.configplus.api.ConfigPlusRoiMetricDto
import com.squamed.core.configplus.api.ConfigPlusRoiMetricRequest
import com.squamed.core.configplus.api.ConfigPlusRuleDto
import com.squamed.core.configplus.api.ConfigPlusRuleRequest
import com.squamed.core.configplus.api.ConfigPlusSlaTicketDto
import com.squamed.core.configplus.api.ConfigPlusSlaTicketRequest
import com.squamed.core.configplus.api.ConfigPlusSopMappingDto
import com.squamed.core.configplus.api.ConfigPlusSopMappingRequest
import com.squamed.core.configplus.api.ConfigPlusStatusRequest
import com.squamed.core.configplus.api.ConfigPlusSuperUserDto
import com.squamed.core.configplus.api.ConfigPlusSuperUserRequest
import com.squamed.core.configplus.api.ConfigPlusTrainingAssignmentDto
import com.squamed.core.configplus.api.ConfigPlusTrainingAssignmentRequest
import com.squamed.core.configplus.api.ConfigPlusTrainingCourseDto
import com.squamed.core.configplus.api.ConfigPlusTrainingCourseRequest
import com.squamed.core.configplus.api.ConfigPlusWorkflowDto
import com.squamed.core.configplus.api.ConfigPlusWorkflowRequest
import com.squamed.core.configplus.domain.ConfigPlusConfigVersion
import com.squamed.core.configplus.domain.ConfigPlusCutoverPlan
import com.squamed.core.configplus.domain.ConfigPlusCutoverTask
import com.squamed.core.configplus.domain.ConfigPlusFormDefinition
import com.squamed.core.configplus.domain.ConfigPlusHelpArticle
import com.squamed.core.configplus.domain.ConfigPlusHypercareTicket
import com.squamed.core.configplus.domain.ConfigPlusMarketplaceExtension
import com.squamed.core.configplus.domain.ConfigPlusPilotSuccessCriterion
import com.squamed.core.configplus.domain.ConfigPlusPrintTemplate
import com.squamed.core.configplus.domain.ConfigPlusReleaseNote
import com.squamed.core.configplus.domain.ConfigPlusRoiMetric
import com.squamed.core.configplus.domain.ConfigPlusRuleDefinition
import com.squamed.core.configplus.domain.ConfigPlusSlaTicket
import com.squamed.core.configplus.domain.ConfigPlusSopMapping
import com.squamed.core.configplus.domain.ConfigPlusSuperUserCertification
import com.squamed.core.configplus.domain.ConfigPlusTrainingAssignment
import com.squamed.core.configplus.domain.ConfigPlusTrainingCourse
import com.squamed.core.configplus.domain.ConfigPlusWorkflowDefinition
import com.squamed.core.configplus.repository.ConfigPlusConfigVersionRepository
import com.squamed.core.configplus.repository.ConfigPlusCutoverPlanRepository
import com.squamed.core.configplus.repository.ConfigPlusCutoverTaskRepository
import com.squamed.core.configplus.repository.ConfigPlusFormDefinitionRepository
import com.squamed.core.configplus.repository.ConfigPlusHelpArticleRepository
import com.squamed.core.configplus.repository.ConfigPlusHypercareTicketRepository
import com.squamed.core.configplus.repository.ConfigPlusMarketplaceExtensionRepository
import com.squamed.core.configplus.repository.ConfigPlusPilotSuccessCriterionRepository
import com.squamed.core.configplus.repository.ConfigPlusPrintTemplateRepository
import com.squamed.core.configplus.repository.ConfigPlusReleaseNoteRepository
import com.squamed.core.configplus.repository.ConfigPlusRoiMetricRepository
import com.squamed.core.configplus.repository.ConfigPlusRuleDefinitionRepository
import com.squamed.core.configplus.repository.ConfigPlusSlaTicketRepository
import com.squamed.core.configplus.repository.ConfigPlusSopMappingRepository
import com.squamed.core.configplus.repository.ConfigPlusSuperUserCertificationRepository
import com.squamed.core.configplus.repository.ConfigPlusTrainingAssignmentRepository
import com.squamed.core.configplus.repository.ConfigPlusTrainingCourseRepository
import com.squamed.core.configplus.repository.ConfigPlusWorkflowDefinitionRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class ConfigPlusService(
  private val formRepository: ConfigPlusFormDefinitionRepository,
  private val ruleRepository: ConfigPlusRuleDefinitionRepository,
  private val printTemplateRepository: ConfigPlusPrintTemplateRepository,
  private val workflowRepository: ConfigPlusWorkflowDefinitionRepository,
  private val configVersionRepository: ConfigPlusConfigVersionRepository,
  private val sopMappingRepository: ConfigPlusSopMappingRepository,
  private val trainingCourseRepository: ConfigPlusTrainingCourseRepository,
  private val trainingAssignmentRepository: ConfigPlusTrainingAssignmentRepository,
  private val superUserRepository: ConfigPlusSuperUserCertificationRepository,
  private val cutoverPlanRepository: ConfigPlusCutoverPlanRepository,
  private val cutoverTaskRepository: ConfigPlusCutoverTaskRepository,
  private val hypercareRepository: ConfigPlusHypercareTicketRepository,
  private val releaseNoteRepository: ConfigPlusReleaseNoteRepository,
  private val helpArticleRepository: ConfigPlusHelpArticleRepository,
  private val slaTicketRepository: ConfigPlusSlaTicketRepository,
  private val extensionRepository: ConfigPlusMarketplaceExtensionRepository,
  private val roiMetricRepository: ConfigPlusRoiMetricRepository,
  private val pilotCriterionRepository: ConfigPlusPilotSuccessCriterionRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val DEFINITION_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val CONFIG_VERSION_STATUSES = setOf("DRAFT", "PUBLISHED", "ROLLED_BACK")
    val SOP_STATUSES = setOf("DRAFT", "MAPPED", "APPROVED")
    val COURSE_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val ASSIGNMENT_STATUSES = setOf("ASSIGNED", "IN_PROGRESS", "COMPLETED", "FAILED")
    val SUPER_USER_STATUSES = setOf("PENDING", "CERTIFIED", "EXPIRED")
    val CUTOVER_PLAN_STATUSES = setOf("DRAFT", "APPROVED", "IN_PROGRESS", "COMPLETED")
    val CUTOVER_TASK_STATUSES = setOf("OPEN", "IN_PROGRESS", "DONE", "BLOCKED")
    val HYPERCARE_STATUSES = setOf("OPEN", "RESOLVED")
    val RELEASE_NOTE_STATUSES = setOf("DRAFT", "PUBLISHED")
    val HELP_ARTICLE_STATUSES = setOf("PUBLISHED", "DRAFT")
    val SLA_STATUSES = setOf("OPEN", "IN_PROGRESS", "RESOLVED", "BREACHED")
    val EXTENSION_STATUSES = setOf("DRAFT", "PUBLISHED", "INSTALLED")
    val ROI_STATUSES = setOf("PUBLISHED")
    val PILOT_STATUSES = setOf("PENDING", "MET", "NOT_MET")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")

    private fun String?.trimOrNull(): String? = this?.trim()?.ifEmpty { null }

    private fun String?.normalized(): String = this?.trim()?.uppercase().orEmpty()
  }

  private fun required(
    value: String?,
    code: String,
    max: Int,
  ): String {
    val text = value.trimOrNull() ?: throw IllegalArgumentException(code)
    require(text.length <= max) { code }
    return text
  }

  private fun optional(
    value: String?,
    code: String,
    max: Int,
  ): String? {
    val text = value.trimOrNull() ?: return null
    require(text.length <= max) { code }
    return text
  }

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
        source = "configplus",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  // --- Forms ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun forms(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusFormDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in DEFINITION_STATUSES) { "CONFIGPLUS_FORM_STATUS_INVALID" }
    return formRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusFormDto.from(it) }
  }

  @Transactional
  fun createForm(
    hospitalId: UUID,
    req: ConfigPlusFormRequest,
  ): ConfigPlusFormDto {
    val saved =
      formRepository.save(
        ConfigPlusFormDefinition(
          hospitalId = hospitalId,
          formCode = required(req.formCode, "CONFIGPLUS_FORM_CODE_INVALID", 80),
          name = required(req.name, "CONFIGPLUS_FORM_NAME_INVALID", 200),
          schemaJson = req.schemaJson.trimOrNull(),
        ),
      )
    return ConfigPlusFormDto.from(saved)
  }

  @Transactional
  fun updateFormStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
  ): ConfigPlusFormDto {
    val status = req.status.normalized()
    require(status in DEFINITION_STATUSES) { "CONFIGPLUS_FORM_STATUS_INVALID" }
    val entity =
      formRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_FORM_NOT_FOUND")
    entity.status = status
    return ConfigPlusFormDto.from(formRepository.save(entity))
  }

  // --- Rules ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun rules(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusRuleDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in DEFINITION_STATUSES) { "CONFIGPLUS_RULE_STATUS_INVALID" }
    return ruleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusRuleDto.from(it) }
  }

  @Transactional
  fun createRule(
    hospitalId: UUID,
    req: ConfigPlusRuleRequest,
  ): ConfigPlusRuleDto {
    val saved =
      ruleRepository.save(
        ConfigPlusRuleDefinition(
          hospitalId = hospitalId,
          ruleCode = required(req.ruleCode, "CONFIGPLUS_RULE_CODE_INVALID", 80),
          name = required(req.name, "CONFIGPLUS_RULE_NAME_INVALID", 200),
          expression = req.expression.trimOrNull(),
        ),
      )
    return ConfigPlusRuleDto.from(saved)
  }

  @Transactional
  fun updateRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
  ): ConfigPlusRuleDto {
    val status = req.status.normalized()
    require(status in DEFINITION_STATUSES) { "CONFIGPLUS_RULE_STATUS_INVALID" }
    val entity =
      ruleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_RULE_NOT_FOUND")
    entity.status = status
    return ConfigPlusRuleDto.from(ruleRepository.save(entity))
  }

  // --- Print templates -----------------------------------------------------
  @Transactional(readOnly = true)
  fun printTemplates(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusPrintTemplateDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in DEFINITION_STATUSES) { "CONFIGPLUS_PRINT_TEMPLATE_STATUS_INVALID" }
    return printTemplateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusPrintTemplateDto.from(it) }
  }

  @Transactional
  fun createPrintTemplate(
    hospitalId: UUID,
    req: ConfigPlusPrintTemplateRequest,
  ): ConfigPlusPrintTemplateDto {
    val format = req.format.trimOrNull()?.uppercase() ?: "HTML"
    require(format.length <= 20) { "CONFIGPLUS_PRINT_TEMPLATE_FORMAT_INVALID" }
    val saved =
      printTemplateRepository.save(
        ConfigPlusPrintTemplate(
          hospitalId = hospitalId,
          templateCode = required(req.templateCode, "CONFIGPLUS_PRINT_TEMPLATE_CODE_INVALID", 80),
          name = required(req.name, "CONFIGPLUS_PRINT_TEMPLATE_NAME_INVALID", 200),
          format = format,
        ),
      )
    return ConfigPlusPrintTemplateDto.from(saved)
  }

  @Transactional
  fun updatePrintTemplateStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
  ): ConfigPlusPrintTemplateDto {
    val status = req.status.normalized()
    require(status in DEFINITION_STATUSES) { "CONFIGPLUS_PRINT_TEMPLATE_STATUS_INVALID" }
    val entity =
      printTemplateRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_PRINT_TEMPLATE_NOT_FOUND")
    entity.status = status
    return ConfigPlusPrintTemplateDto.from(printTemplateRepository.save(entity))
  }

  // --- Workflows -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun workflows(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusWorkflowDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in DEFINITION_STATUSES) { "CONFIGPLUS_WORKFLOW_STATUS_INVALID" }
    return workflowRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusWorkflowDto.from(it) }
  }

  @Transactional
  fun createWorkflow(
    hospitalId: UUID,
    req: ConfigPlusWorkflowRequest,
  ): ConfigPlusWorkflowDto {
    val saved =
      workflowRepository.save(
        ConfigPlusWorkflowDefinition(
          hospitalId = hospitalId,
          workflowCode = required(req.workflowCode, "CONFIGPLUS_WORKFLOW_CODE_INVALID", 80),
          name = required(req.name, "CONFIGPLUS_WORKFLOW_NAME_INVALID", 200),
          states = req.states.trimOrNull(),
        ),
      )
    return ConfigPlusWorkflowDto.from(saved)
  }

  @Transactional
  fun updateWorkflowStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
  ): ConfigPlusWorkflowDto {
    val status = req.status.normalized()
    require(status in DEFINITION_STATUSES) { "CONFIGPLUS_WORKFLOW_STATUS_INVALID" }
    val entity =
      workflowRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_WORKFLOW_NOT_FOUND")
    entity.status = status
    return ConfigPlusWorkflowDto.from(workflowRepository.save(entity))
  }

  // --- Config versions -----------------------------------------------------
  @Transactional(readOnly = true)
  fun configVersions(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusConfigVersionDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in CONFIG_VERSION_STATUSES) { "CONFIGPLUS_CONFIG_VERSION_STATUS_INVALID" }
    return configVersionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusConfigVersionDto.from(it) }
  }

  @Transactional
  fun createConfigVersion(
    hospitalId: UUID,
    req: ConfigPlusConfigVersionRequest,
  ): ConfigPlusConfigVersionDto {
    val version = req.version ?: 1
    require(version >= 1) { "CONFIGPLUS_CONFIG_VERSION_INVALID" }
    val saved =
      configVersionRepository.save(
        ConfigPlusConfigVersion(
          hospitalId = hospitalId,
          configType = required(req.configType, "CONFIGPLUS_CONFIG_TYPE_INVALID", 40).uppercase(),
          configCode = required(req.configCode, "CONFIGPLUS_CONFIG_CODE_INVALID", 80),
          version = version,
        ),
      )
    return ConfigPlusConfigVersionDto.from(saved)
  }

  @Transactional
  fun updateConfigVersionStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
    actorId: UUID?,
  ): ConfigPlusConfigVersionDto {
    val status = req.status.normalized()
    require(status in CONFIG_VERSION_STATUSES) { "CONFIGPLUS_CONFIG_VERSION_STATUS_INVALID" }
    val entity =
      configVersionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_CONFIG_VERSION_NOT_FOUND")
    val wasPublished = entity.status == "PUBLISHED"
    entity.status = status
    if (status == "PUBLISHED") {
      entity.publishedBy = actorId ?: entity.publishedBy
      entity.publishedAt = entity.publishedAt ?: Instant.now()
    }
    val saved = configVersionRepository.save(entity)
    if (status == "PUBLISHED" && !wasPublished) {
      publish(
        eventType = "configplus.config_published",
        entityType = "config_version",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "configVersionId" to saved.id,
            "configType" to saved.configType,
            "configCode" to saved.configCode,
            "version" to saved.version,
            "status" to saved.status,
            "publishedBy" to saved.publishedBy,
            "publishedAt" to saved.publishedAt,
          ),
      )
    }
    return ConfigPlusConfigVersionDto.from(saved)
  }

  // --- SOP mapping ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun sopMappings(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusSopMappingDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in SOP_STATUSES) { "CONFIGPLUS_SOP_STATUS_INVALID" }
    return sopMappingRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusSopMappingDto.from(it) }
  }

  @Transactional
  fun createSopMapping(
    hospitalId: UUID,
    req: ConfigPlusSopMappingRequest,
  ): ConfigPlusSopMappingDto {
    val saved =
      sopMappingRepository.save(
        ConfigPlusSopMapping(
          hospitalId = hospitalId,
          sopCode = required(req.sopCode, "CONFIGPLUS_SOP_CODE_INVALID", 80),
          processName = required(req.processName, "CONFIGPLUS_SOP_PROCESS_NAME_INVALID", 200),
          moduleCode = optional(req.moduleCode, "CONFIGPLUS_SOP_MODULE_CODE_INVALID", 80),
          owner = optional(req.owner, "CONFIGPLUS_SOP_OWNER_INVALID", 160),
        ),
      )
    return ConfigPlusSopMappingDto.from(saved)
  }

  @Transactional
  fun updateSopMappingStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
    actorId: UUID?,
  ): ConfigPlusSopMappingDto {
    val status = req.status.normalized()
    require(status in SOP_STATUSES) { "CONFIGPLUS_SOP_STATUS_INVALID" }
    val entity =
      sopMappingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_SOP_NOT_FOUND")
    val wasApproved = entity.status == "APPROVED"
    entity.status = status
    if (status == "MAPPED" || status == "APPROVED") {
      entity.mappedBy = entity.mappedBy ?: actorId
      entity.mappedAt = entity.mappedAt ?: Instant.now()
    }
    val saved = sopMappingRepository.save(entity)
    if (status == "APPROVED" && !wasApproved) {
      publish(
        eventType = "configplus.sop_approved",
        entityType = "sop_mapping",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "sopMappingId" to saved.id,
            "sopCode" to saved.sopCode,
            "processName" to saved.processName,
            "moduleCode" to saved.moduleCode,
            "owner" to saved.owner,
            "status" to saved.status,
            "mappedBy" to saved.mappedBy,
          ),
      )
    }
    return ConfigPlusSopMappingDto.from(saved)
  }

  // --- Training courses ----------------------------------------------------
  @Transactional(readOnly = true)
  fun trainingCourses(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusTrainingCourseDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in COURSE_STATUSES) { "CONFIGPLUS_COURSE_STATUS_INVALID" }
    return trainingCourseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusTrainingCourseDto.from(it) }
  }

  @Transactional
  fun createTrainingCourse(
    hospitalId: UUID,
    req: ConfigPlusTrainingCourseRequest,
  ): ConfigPlusTrainingCourseDto {
    val saved =
      trainingCourseRepository.save(
        ConfigPlusTrainingCourse(
          hospitalId = hospitalId,
          courseCode = required(req.courseCode, "CONFIGPLUS_COURSE_CODE_INVALID", 80),
          title = required(req.title, "CONFIGPLUS_COURSE_TITLE_INVALID", 200),
          roleCode = optional(req.roleCode, "CONFIGPLUS_COURSE_ROLE_CODE_INVALID", 80),
        ),
      )
    return ConfigPlusTrainingCourseDto.from(saved)
  }

  @Transactional
  fun updateTrainingCourseStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
  ): ConfigPlusTrainingCourseDto {
    val status = req.status.normalized()
    require(status in COURSE_STATUSES) { "CONFIGPLUS_COURSE_STATUS_INVALID" }
    val entity =
      trainingCourseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_COURSE_NOT_FOUND")
    entity.status = status
    return ConfigPlusTrainingCourseDto.from(trainingCourseRepository.save(entity))
  }

  // --- Training assignments ------------------------------------------------
  @Transactional(readOnly = true)
  fun trainingAssignments(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusTrainingAssignmentDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in ASSIGNMENT_STATUSES) { "CONFIGPLUS_ASSIGNMENT_STATUS_INVALID" }
    return trainingAssignmentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusTrainingAssignmentDto.from(it) }
  }

  @Transactional
  fun createTrainingAssignment(
    hospitalId: UUID,
    req: ConfigPlusTrainingAssignmentRequest,
  ): ConfigPlusTrainingAssignmentDto {
    req.courseId?.let {
      trainingCourseRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_COURSE_NOT_FOUND")
    }
    req.scorePct?.let { require(it in 0..100) { "CONFIGPLUS_ASSIGNMENT_SCORE_INVALID" } }
    val saved =
      trainingAssignmentRepository.save(
        ConfigPlusTrainingAssignment(
          hospitalId = hospitalId,
          courseId = req.courseId,
          staffName = required(req.staffName, "CONFIGPLUS_ASSIGNMENT_STAFF_NAME_INVALID", 160),
          scorePct = req.scorePct,
        ),
      )
    return ConfigPlusTrainingAssignmentDto.from(saved)
  }

  @Transactional
  fun updateTrainingAssignmentStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
  ): ConfigPlusTrainingAssignmentDto {
    val status = req.status.normalized()
    require(status in ASSIGNMENT_STATUSES) { "CONFIGPLUS_ASSIGNMENT_STATUS_INVALID" }
    val entity =
      trainingAssignmentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_ASSIGNMENT_NOT_FOUND")
    val wasCompleted = entity.status == "COMPLETED"
    req.scorePct?.let {
      require(it in 0..100) { "CONFIGPLUS_ASSIGNMENT_SCORE_INVALID" }
      entity.scorePct = it
    }
    entity.status = status
    if (status == "COMPLETED") {
      entity.completedAt = entity.completedAt ?: Instant.now()
    } else {
      entity.completedAt = null
    }
    val saved = trainingAssignmentRepository.save(entity)
    if (status == "COMPLETED" && !wasCompleted) {
      publish(
        eventType = "configplus.training_completed",
        entityType = "training_assignment",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "assignmentId" to saved.id,
            "courseId" to saved.courseId,
            "staffName" to saved.staffName,
            "scorePct" to saved.scorePct,
            "status" to saved.status,
            "completedAt" to saved.completedAt,
          ),
      )
    }
    return ConfigPlusTrainingAssignmentDto.from(saved)
  }

  // --- Super users ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun superUsers(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusSuperUserDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in SUPER_USER_STATUSES) { "CONFIGPLUS_SUPER_USER_STATUS_INVALID" }
    return superUserRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusSuperUserDto.from(it) }
  }

  @Transactional
  fun createSuperUser(
    hospitalId: UUID,
    req: ConfigPlusSuperUserRequest,
  ): ConfigPlusSuperUserDto {
    val saved =
      superUserRepository.save(
        ConfigPlusSuperUserCertification(
          hospitalId = hospitalId,
          staffName = required(req.staffName, "CONFIGPLUS_SUPER_USER_STAFF_NAME_INVALID", 160),
          roleCode = required(req.roleCode, "CONFIGPLUS_SUPER_USER_ROLE_CODE_INVALID", 80).uppercase(),
        ),
      )
    return ConfigPlusSuperUserDto.from(saved)
  }

  @Transactional
  fun updateSuperUserStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
    actorId: UUID?,
  ): ConfigPlusSuperUserDto {
    val status = req.status.normalized()
    require(status in SUPER_USER_STATUSES) { "CONFIGPLUS_SUPER_USER_STATUS_INVALID" }
    val entity =
      superUserRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_SUPER_USER_NOT_FOUND")
    entity.status = status
    if (status == "CERTIFIED") {
      entity.certifiedBy = entity.certifiedBy ?: actorId
      entity.certifiedAt = entity.certifiedAt ?: Instant.now()
    }
    return ConfigPlusSuperUserDto.from(superUserRepository.save(entity))
  }

  // --- Cutover plans -------------------------------------------------------
  @Transactional(readOnly = true)
  fun cutoverPlans(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusCutoverPlanDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in CUTOVER_PLAN_STATUSES) { "CONFIGPLUS_CUTOVER_PLAN_STATUS_INVALID" }
    return cutoverPlanRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusCutoverPlanDto.from(it) }
  }

  @Transactional
  fun createCutoverPlan(
    hospitalId: UUID,
    req: ConfigPlusCutoverPlanRequest,
  ): ConfigPlusCutoverPlanDto {
    val saved =
      cutoverPlanRepository.save(
        ConfigPlusCutoverPlan(
          hospitalId = hospitalId,
          planName = required(req.planName, "CONFIGPLUS_CUTOVER_PLAN_NAME_INVALID", 200),
          goLiveDate = req.goLiveDate,
        ),
      )
    return ConfigPlusCutoverPlanDto.from(saved)
  }

  @Transactional
  fun updateCutoverPlanStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
    actorId: UUID?,
  ): ConfigPlusCutoverPlanDto {
    val status = req.status.normalized()
    require(status in CUTOVER_PLAN_STATUSES) { "CONFIGPLUS_CUTOVER_PLAN_STATUS_INVALID" }
    val entity =
      cutoverPlanRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_CUTOVER_PLAN_NOT_FOUND")
    val wasApproved = entity.status == "APPROVED"
    entity.status = status
    if (status == "APPROVED") {
      entity.approvedBy = entity.approvedBy ?: actorId
      entity.approvedAt = entity.approvedAt ?: Instant.now()
    }
    val saved = cutoverPlanRepository.save(entity)
    if (status == "APPROVED" && !wasApproved) {
      publish(
        eventType = "configplus.cutover_approved",
        entityType = "cutover_plan",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "cutoverPlanId" to saved.id,
            "planName" to saved.planName,
            "goLiveDate" to saved.goLiveDate,
            "status" to saved.status,
            "approvedBy" to saved.approvedBy,
            "approvedAt" to saved.approvedAt,
          ),
      )
    }
    return ConfigPlusCutoverPlanDto.from(saved)
  }

  // --- Cutover tasks -------------------------------------------------------
  @Transactional(readOnly = true)
  fun cutoverTasks(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusCutoverTaskDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in CUTOVER_TASK_STATUSES) { "CONFIGPLUS_CUTOVER_TASK_STATUS_INVALID" }
    return cutoverTaskRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusCutoverTaskDto.from(it) }
  }

  @Transactional
  fun createCutoverTask(
    hospitalId: UUID,
    req: ConfigPlusCutoverTaskRequest,
  ): ConfigPlusCutoverTaskDto {
    req.cutoverPlanId?.let {
      cutoverPlanRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_CUTOVER_PLAN_NOT_FOUND")
    }
    val saved =
      cutoverTaskRepository.save(
        ConfigPlusCutoverTask(
          hospitalId = hospitalId,
          cutoverPlanId = req.cutoverPlanId,
          taskName = required(req.taskName, "CONFIGPLUS_CUTOVER_TASK_NAME_INVALID", 200),
          owner = optional(req.owner, "CONFIGPLUS_CUTOVER_TASK_OWNER_INVALID", 160),
          dueDate = req.dueDate,
        ),
      )
    return ConfigPlusCutoverTaskDto.from(saved)
  }

  @Transactional
  fun updateCutoverTaskStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
  ): ConfigPlusCutoverTaskDto {
    val status = req.status.normalized()
    require(status in CUTOVER_TASK_STATUSES) { "CONFIGPLUS_CUTOVER_TASK_STATUS_INVALID" }
    val entity =
      cutoverTaskRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_CUTOVER_TASK_NOT_FOUND")
    entity.status = status
    return ConfigPlusCutoverTaskDto.from(cutoverTaskRepository.save(entity))
  }

  // --- Hypercare -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun hypercare(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusHypercareDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in HYPERCARE_STATUSES) { "CONFIGPLUS_HYPERCARE_STATUS_INVALID" }
    return hypercareRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusHypercareDto.from(it) }
  }

  @Transactional
  fun createHypercare(
    hospitalId: UUID,
    req: ConfigPlusHypercareRequest,
  ): ConfigPlusHypercareDto {
    val severity = req.severity.trimOrNull()?.uppercase() ?: "MEDIUM"
    require(severity.length <= 20) { "CONFIGPLUS_HYPERCARE_SEVERITY_INVALID" }
    val saved =
      hypercareRepository.save(
        ConfigPlusHypercareTicket(
          hospitalId = hospitalId,
          title = required(req.title, "CONFIGPLUS_HYPERCARE_TITLE_INVALID", 200),
          severity = severity,
        ),
      )
    return ConfigPlusHypercareDto.from(saved)
  }

  @Transactional
  fun updateHypercareStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
  ): ConfigPlusHypercareDto {
    val status = req.status.normalized()
    require(status in HYPERCARE_STATUSES) { "CONFIGPLUS_HYPERCARE_STATUS_INVALID" }
    val entity =
      hypercareRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_HYPERCARE_NOT_FOUND")
    entity.status = status
    entity.resolvedAt = if (status == "RESOLVED") entity.resolvedAt ?: Instant.now() else null
    return ConfigPlusHypercareDto.from(hypercareRepository.save(entity))
  }

  // --- Release notes -------------------------------------------------------
  @Transactional(readOnly = true)
  fun releaseNotes(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusReleaseNoteDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in RELEASE_NOTE_STATUSES) { "CONFIGPLUS_RELEASE_NOTE_STATUS_INVALID" }
    return releaseNoteRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusReleaseNoteDto.from(it) }
  }

  @Transactional
  fun createReleaseNote(
    hospitalId: UUID,
    req: ConfigPlusReleaseNoteRequest,
  ): ConfigPlusReleaseNoteDto {
    val saved =
      releaseNoteRepository.save(
        ConfigPlusReleaseNote(
          hospitalId = hospitalId,
          releaseVersion = required(req.version, "CONFIGPLUS_RELEASE_NOTE_VERSION_INVALID", 60),
          title = required(req.title, "CONFIGPLUS_RELEASE_NOTE_TITLE_INVALID", 200),
          body = req.body.trimOrNull(),
        ),
      )
    return ConfigPlusReleaseNoteDto.from(saved)
  }

  @Transactional
  fun updateReleaseNoteStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
  ): ConfigPlusReleaseNoteDto {
    val status = req.status.normalized()
    require(status in RELEASE_NOTE_STATUSES) { "CONFIGPLUS_RELEASE_NOTE_STATUS_INVALID" }
    val entity =
      releaseNoteRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_RELEASE_NOTE_NOT_FOUND")
    entity.status = status
    entity.publishedAt = if (status == "PUBLISHED") entity.publishedAt ?: Instant.now() else null
    return ConfigPlusReleaseNoteDto.from(releaseNoteRepository.save(entity))
  }

  // --- Help articles -------------------------------------------------------
  @Transactional(readOnly = true)
  fun helpArticles(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusHelpArticleDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in HELP_ARTICLE_STATUSES) { "CONFIGPLUS_HELP_ARTICLE_STATUS_INVALID" }
    return helpArticleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusHelpArticleDto.from(it) }
  }

  @Transactional
  fun createHelpArticle(
    hospitalId: UUID,
    req: ConfigPlusHelpArticleRequest,
  ): ConfigPlusHelpArticleDto {
    val language = req.languageCode.trimOrNull()?.lowercase() ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "CONFIGPLUS_HELP_ARTICLE_LANGUAGE_INVALID" }
    val saved =
      helpArticleRepository.save(
        ConfigPlusHelpArticle(
          hospitalId = hospitalId,
          slug = required(req.slug, "CONFIGPLUS_HELP_ARTICLE_SLUG_INVALID", 120),
          title = required(req.title, "CONFIGPLUS_HELP_ARTICLE_TITLE_INVALID", 200),
          body = req.body.trimOrNull(),
          languageCode = language,
        ),
      )
    return ConfigPlusHelpArticleDto.from(saved)
  }

  @Transactional
  fun updateHelpArticleStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
  ): ConfigPlusHelpArticleDto {
    val status = req.status.normalized()
    require(status in HELP_ARTICLE_STATUSES) { "CONFIGPLUS_HELP_ARTICLE_STATUS_INVALID" }
    val entity =
      helpArticleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_HELP_ARTICLE_NOT_FOUND")
    entity.status = status
    return ConfigPlusHelpArticleDto.from(helpArticleRepository.save(entity))
  }

  // --- SLA tickets ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun slaTickets(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusSlaTicketDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in SLA_STATUSES) { "CONFIGPLUS_SLA_STATUS_INVALID" }
    return slaTicketRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusSlaTicketDto.from(it) }
  }

  @Transactional
  fun createSlaTicket(
    hospitalId: UUID,
    req: ConfigPlusSlaTicketRequest,
  ): ConfigPlusSlaTicketDto {
    val priority = req.priority.trimOrNull()?.uppercase() ?: "MEDIUM"
    require(priority.length <= 20) { "CONFIGPLUS_SLA_PRIORITY_INVALID" }
    val slaHours = req.slaHours
    if (slaHours != null) require(slaHours > 0) { "CONFIGPLUS_SLA_HOURS_INVALID" }
    val dueAt = req.dueAt ?: slaHours?.let { Instant.now().plus(it.toLong(), ChronoUnit.HOURS) }
    val saved =
      slaTicketRepository.save(
        ConfigPlusSlaTicket(
          hospitalId = hospitalId,
          ticketNo = required(req.ticketNo, "CONFIGPLUS_SLA_TICKET_NO_INVALID", 60),
          subject = required(req.subject, "CONFIGPLUS_SLA_SUBJECT_INVALID", 200),
          priority = priority,
          slaHours = slaHours,
          dueAt = dueAt,
        ),
      )
    return ConfigPlusSlaTicketDto.from(saved)
  }

  @Transactional
  fun updateSlaTicketStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
  ): ConfigPlusSlaTicketDto {
    val status = req.status.normalized()
    require(status in SLA_STATUSES) { "CONFIGPLUS_SLA_STATUS_INVALID" }
    val entity =
      slaTicketRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_SLA_TICKET_NOT_FOUND")
    entity.status = status
    entity.resolvedAt = if (status == "RESOLVED") entity.resolvedAt ?: Instant.now() else null
    return ConfigPlusSlaTicketDto.from(slaTicketRepository.save(entity))
  }

  // --- Marketplace extensions ----------------------------------------------
  @Transactional(readOnly = true)
  fun extensions(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusExtensionDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in EXTENSION_STATUSES) { "CONFIGPLUS_EXTENSION_STATUS_INVALID" }
    return extensionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusExtensionDto.from(it) }
  }

  @Transactional
  fun createExtension(
    hospitalId: UUID,
    req: ConfigPlusExtensionRequest,
  ): ConfigPlusExtensionDto {
    val saved =
      extensionRepository.save(
        ConfigPlusMarketplaceExtension(
          hospitalId = hospitalId,
          extensionCode = required(req.extensionCode, "CONFIGPLUS_EXTENSION_CODE_INVALID", 80),
          name = required(req.name, "CONFIGPLUS_EXTENSION_NAME_INVALID", 200),
          category = optional(req.category, "CONFIGPLUS_EXTENSION_CATEGORY_INVALID", 80),
        ),
      )
    return ConfigPlusExtensionDto.from(saved)
  }

  @Transactional
  fun updateExtensionStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
  ): ConfigPlusExtensionDto {
    val status = req.status.normalized()
    require(status in EXTENSION_STATUSES) { "CONFIGPLUS_EXTENSION_STATUS_INVALID" }
    val entity =
      extensionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_EXTENSION_NOT_FOUND")
    entity.status = status
    if (status == "INSTALLED") entity.installedAt = entity.installedAt ?: Instant.now()
    return ConfigPlusExtensionDto.from(extensionRepository.save(entity))
  }

  // --- ROI metrics ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun roiMetrics(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusRoiMetricDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in ROI_STATUSES) { "CONFIGPLUS_ROI_STATUS_INVALID" }
    return roiMetricRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusRoiMetricDto.from(it) }
  }

  @Transactional
  fun createRoiMetric(
    hospitalId: UUID,
    req: ConfigPlusRoiMetricRequest,
  ): ConfigPlusRoiMetricDto {
    val baseline: BigDecimal? = req.baselineValue
    val current: BigDecimal? = req.currentValue
    val saved =
      roiMetricRepository.save(
        ConfigPlusRoiMetric(
          hospitalId = hospitalId,
          metricCode = required(req.metricCode, "CONFIGPLUS_ROI_METRIC_CODE_INVALID", 80),
          baselineValue = baseline,
          currentValue = current,
          period = required(req.period, "CONFIGPLUS_ROI_PERIOD_INVALID", 40),
        ),
      )
    return ConfigPlusRoiMetricDto.from(saved)
  }

  // --- Pilot criteria ------------------------------------------------------
  @Transactional(readOnly = true)
  fun pilotCriteria(
    hospitalId: UUID,
    status: String?,
  ): List<ConfigPlusPilotCriterionDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in PILOT_STATUSES) { "CONFIGPLUS_PILOT_STATUS_INVALID" }
    return pilotCriterionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConfigPlusPilotCriterionDto.from(it) }
  }

  @Transactional
  fun createPilotCriterion(
    hospitalId: UUID,
    req: ConfigPlusPilotCriterionRequest,
  ): ConfigPlusPilotCriterionDto {
    val saved =
      pilotCriterionRepository.save(
        ConfigPlusPilotSuccessCriterion(
          hospitalId = hospitalId,
          criterion = required(req.criterion, "CONFIGPLUS_PILOT_CRITERION_INVALID", 240),
          targetValue = optional(req.targetValue, "CONFIGPLUS_PILOT_TARGET_INVALID", 120),
          actualValue = optional(req.actualValue, "CONFIGPLUS_PILOT_ACTUAL_INVALID", 120),
        ),
      )
    return ConfigPlusPilotCriterionDto.from(saved)
  }

  @Transactional
  fun updatePilotCriterionStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConfigPlusStatusRequest,
  ): ConfigPlusPilotCriterionDto {
    val status = req.status.normalized()
    require(status in PILOT_STATUSES) { "CONFIGPLUS_PILOT_STATUS_INVALID" }
    val entity =
      pilotCriterionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONFIGPLUS_PILOT_CRITERION_NOT_FOUND")
    req.actualValue?.let {
      entity.actualValue = optional(it, "CONFIGPLUS_PILOT_ACTUAL_INVALID", 120)
    }
    entity.status = status
    return ConfigPlusPilotCriterionDto.from(pilotCriterionRepository.save(entity))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val forms = formRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val rules = ruleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val templates = printTemplateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val workflows = workflowRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val configVersions = configVersionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val sops = sopMappingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val courses = trainingCourseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val assignments = trainingAssignmentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val superUsers = superUserRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val cutoverPlans = cutoverPlanRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val cutoverTasks = cutoverTaskRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val hypercare = hypercareRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val releaseNotes = releaseNoteRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val helpArticles = helpArticleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val slaTickets = slaTicketRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val extensions = extensionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val roiMetrics = roiMetricRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val pilotCriteria = pilotCriterionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeForms" to forms.count { it.status == "ACTIVE" },
      "activeRules" to rules.count { it.status == "ACTIVE" },
      "activePrintTemplates" to templates.count { it.status == "ACTIVE" },
      "activeWorkflows" to workflows.count { it.status == "ACTIVE" },
      "publishedConfigVersions" to configVersions.count { it.status == "PUBLISHED" },
      "approvedSops" to sops.count { it.status == "APPROVED" },
      "activeCourses" to courses.count { it.status == "ACTIVE" },
      "completedAssignments" to assignments.count { it.status == "COMPLETED" },
      "certifiedSuperUsers" to superUsers.count { it.status == "CERTIFIED" },
      "approvedCutoverPlans" to cutoverPlans.count { it.status == "APPROVED" || it.status == "IN_PROGRESS" || it.status == "COMPLETED" },
      "openCutoverTasks" to cutoverTasks.count { it.status != "DONE" },
      "openHypercare" to hypercare.count { it.status == "OPEN" },
      "publishedReleaseNotes" to releaseNotes.count { it.status == "PUBLISHED" },
      "publishedHelpArticles" to helpArticles.count { it.status == "PUBLISHED" },
      "openSlaTickets" to slaTickets.count { it.status != "RESOLVED" },
      "installedExtensions" to extensions.count { it.status == "INSTALLED" },
      "roiMetrics" to roiMetrics.size,
      "metPilotCriteria" to pilotCriteria.count { it.status == "MET" },
    )
  }
}
