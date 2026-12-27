package com.squamed.core.setupwizard.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.setupwizard.api.SetupWizardChecklistItemDto
import com.squamed.core.setupwizard.api.SetupWizardChecklistItemRequest
import com.squamed.core.setupwizard.api.SetupWizardChecklistStatusRequest
import com.squamed.core.setupwizard.api.SetupWizardPrintTaskDto
import com.squamed.core.setupwizard.api.SetupWizardPrintTaskRequest
import com.squamed.core.setupwizard.api.SetupWizardPrintTaskStatusRequest
import com.squamed.core.setupwizard.api.SetupWizardProjectDto
import com.squamed.core.setupwizard.api.SetupWizardProjectRequest
import com.squamed.core.setupwizard.api.SetupWizardProjectStatusRequest
import com.squamed.core.setupwizard.api.SetupWizardReadinessDto
import com.squamed.core.setupwizard.api.SetupWizardReadinessRequest
import com.squamed.core.setupwizard.api.SetupWizardReadinessStatusRequest
import com.squamed.core.setupwizard.api.SetupWizardRoleTaskDto
import com.squamed.core.setupwizard.api.SetupWizardRoleTaskRequest
import com.squamed.core.setupwizard.api.SetupWizardRoleTaskStatusRequest
import com.squamed.core.setupwizard.api.SetupWizardStepDto
import com.squamed.core.setupwizard.api.SetupWizardStepRequest
import com.squamed.core.setupwizard.api.SetupWizardStepStatusRequest
import com.squamed.core.setupwizard.domain.SetupWizardChecklistItem
import com.squamed.core.setupwizard.domain.SetupWizardGoLiveReadiness
import com.squamed.core.setupwizard.domain.SetupWizardPrintTask
import com.squamed.core.setupwizard.domain.SetupWizardProject
import com.squamed.core.setupwizard.domain.SetupWizardRoleTask
import com.squamed.core.setupwizard.domain.SetupWizardStep
import com.squamed.core.setupwizard.repository.SetupWizardChecklistItemRepository
import com.squamed.core.setupwizard.repository.SetupWizardGoLiveReadinessRepository
import com.squamed.core.setupwizard.repository.SetupWizardPrintTaskRepository
import com.squamed.core.setupwizard.repository.SetupWizardProjectRepository
import com.squamed.core.setupwizard.repository.SetupWizardRoleTaskRepository
import com.squamed.core.setupwizard.repository.SetupWizardStepRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class SetupWizardService(
  private val projectRepository: SetupWizardProjectRepository,
  private val stepRepository: SetupWizardStepRepository,
  private val checklistRepository: SetupWizardChecklistItemRepository,
  private val roleTaskRepository: SetupWizardRoleTaskRepository,
  private val printTaskRepository: SetupWizardPrintTaskRepository,
  private val readinessRepository: SetupWizardGoLiveReadinessRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val PROJECT_STATUSES = setOf("DRAFT", "IN_PROGRESS", "COMPLETED")
    val STEP_STATUSES = setOf("PENDING", "IN_PROGRESS", "COMPLETED", "BLOCKED")
    val CHECKLIST_STATUSES = setOf("PENDING", "COMPLETED")
    val CHECKLIST_CATEGORIES = setOf("MASTER", "ROLE", "PRINT", "INTEGRATION", "TRAINING")
    val ROLE_TASK_STATUSES = setOf("PENDING", "COMPLETED")
    val PRINT_TASK_STATUSES = setOf("PENDING", "COMPLETED")
    val READINESS_STATUSES = setOf("NOT_READY", "READY", "BLOCKED")
  }

  // --- Projects ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun projects(
    hospitalId: UUID,
    status: String?,
  ): List<SetupWizardProjectDto> {
    val st = normalizeOptional(status)
    if (st != null) require(st in PROJECT_STATUSES) { "SETUPWIZARD_PROJECT_STATUS_INVALID" }
    return projectRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SetupWizardProjectDto.from(it) }
  }

  @Transactional
  fun createProject(
    hospitalId: UUID,
    req: SetupWizardProjectRequest,
    actorId: UUID?,
  ): SetupWizardProjectDto {
    val code =
      req.projectCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "SETUPWIZARD_PROJECT_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "SETUPWIZARD_PROJECT_NAME_INVALID" }
    val saved =
      projectRepository.save(
        SetupWizardProject(
          hospitalId = hospitalId,
          projectCode = code,
          name = name,
          status = "DRAFT",
          currentStep = 1,
          startedBy = req.startedBy ?: actorId,
          startedAt = Instant.now(),
        ),
      )
    return SetupWizardProjectDto.from(saved)
  }

  @Transactional
  fun updateProjectStatus(
    id: UUID,
    hospitalId: UUID,
    req: SetupWizardProjectStatusRequest,
  ): SetupWizardProjectDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PROJECT_STATUSES) { "SETUPWIZARD_PROJECT_STATUS_INVALID" }
    val project =
      projectRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SETUPWIZARD_PROJECT_NOT_FOUND")
    req.currentStep?.let {
      require(it >= 1) { "SETUPWIZARD_PROJECT_STEP_INVALID" }
      project.currentStep = it
    }
    val wasCompleted = project.status == "COMPLETED"
    project.status = status
    if (status == "COMPLETED") {
      if (project.completedAt == null) project.completedAt = Instant.now()
    } else {
      project.completedAt = null
    }
    val saved = projectRepository.save(project)
    if (status == "COMPLETED" && !wasCompleted) publishProjectCompleted(saved)
    return SetupWizardProjectDto.from(saved)
  }

  private fun publishProjectCompleted(project: SetupWizardProject) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "setupwizard.project_completed",
        occurredAt = Instant.now(),
        source = "setupwizard",
        entityType = "setup_project",
        entityId = project.id,
        hospitalId = project.hospitalId,
        payload =
          mapOf(
            "projectId" to project.id,
            "projectCode" to project.projectCode,
            "name" to project.name,
            "status" to project.status,
            "location" to "SETUP_WIZARD",
          ),
      ),
    )
  }

  // --- Steps ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun steps(
    hospitalId: UUID,
    projectId: UUID?,
    status: String?,
  ): List<SetupWizardStepDto> {
    val st = normalizeOptional(status)
    if (st != null) require(st in STEP_STATUSES) { "SETUPWIZARD_STEP_STATUS_INVALID" }
    return stepRepository
      .findByHospitalIdOrderByStepOrderAsc(hospitalId)
      .filter { projectId == null || it.projectId == projectId }
      .filter { st == null || it.status == st }
      .map { SetupWizardStepDto.from(it) }
  }

  @Transactional
  fun createStep(
    hospitalId: UUID,
    req: SetupWizardStepRequest,
  ): SetupWizardStepDto {
    req.projectId?.let { findProject(hospitalId, it) }
    val stepOrder = req.stepOrder ?: throw IllegalArgumentException("SETUPWIZARD_STEP_ORDER_INVALID")
    require(stepOrder >= 1) { "SETUPWIZARD_STEP_ORDER_INVALID" }
    val code =
      req.stepCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "SETUPWIZARD_STEP_CODE_INVALID" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "SETUPWIZARD_STEP_TITLE_INVALID" }
    val saved =
      stepRepository.save(
        SetupWizardStep(
          hospitalId = hospitalId,
          projectId = req.projectId,
          stepOrder = stepOrder,
          stepCode = code,
          title = title,
          routePath =
            req.routePath
              ?.trim()
              ?.take(240)
              ?.ifEmpty { null },
          mandatory = req.mandatory ?: true,
          status = "PENDING",
        ),
      )
    return SetupWizardStepDto.from(saved)
  }

  @Transactional
  fun updateStepStatus(
    id: UUID,
    hospitalId: UUID,
    req: SetupWizardStepStatusRequest,
    actorId: UUID?,
  ): SetupWizardStepDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in STEP_STATUSES) { "SETUPWIZARD_STEP_STATUS_INVALID" }
    val step =
      stepRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SETUPWIZARD_STEP_NOT_FOUND")
    step.status = status
    if (status == "COMPLETED") {
      step.completedAt = Instant.now()
      step.completedBy = req.completedBy ?: actorId
    } else {
      step.completedAt = null
      step.completedBy = null
    }
    return SetupWizardStepDto.from(stepRepository.save(step))
  }

  // --- Checklist -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun checklist(
    hospitalId: UUID,
    projectId: UUID?,
    status: String?,
  ): List<SetupWizardChecklistItemDto> {
    val st = normalizeOptional(status)
    if (st != null) require(st in CHECKLIST_STATUSES) { "SETUPWIZARD_CHECKLIST_STATUS_INVALID" }
    return checklistRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { projectId == null || it.projectId == projectId }
      .filter { st == null || it.status == st }
      .map { SetupWizardChecklistItemDto.from(it) }
  }

  @Transactional
  fun createChecklistItem(
    hospitalId: UUID,
    req: SetupWizardChecklistItemRequest,
  ): SetupWizardChecklistItemDto {
    req.projectId?.let { findProject(hospitalId, it) }
    val category =
      req.category
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(category in CHECKLIST_CATEGORIES) { "SETUPWIZARD_CHECKLIST_CATEGORY_INVALID" }
    val itemName = req.itemName?.trim().orEmpty()
    require(itemName.isNotEmpty() && itemName.length <= 200) { "SETUPWIZARD_CHECKLIST_ITEM_INVALID" }
    val saved =
      checklistRepository.save(
        SetupWizardChecklistItem(
          hospitalId = hospitalId,
          projectId = req.projectId,
          category = category,
          itemName = itemName,
          status = "PENDING",
          evidenceRef =
            req.evidenceRef
              ?.trim()
              ?.take(240)
              ?.ifEmpty { null },
        ),
      )
    return SetupWizardChecklistItemDto.from(saved)
  }

  @Transactional
  fun updateChecklistStatus(
    id: UUID,
    hospitalId: UUID,
    req: SetupWizardChecklistStatusRequest,
  ): SetupWizardChecklistItemDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CHECKLIST_STATUSES) { "SETUPWIZARD_CHECKLIST_STATUS_INVALID" }
    val item =
      checklistRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SETUPWIZARD_CHECKLIST_NOT_FOUND")
    item.status = status
    req.evidenceRef?.let { item.evidenceRef = it.trim().take(240).ifEmpty { null } }
    return SetupWizardChecklistItemDto.from(checklistRepository.save(item))
  }

  // --- Role tasks ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun roleTasks(
    hospitalId: UUID,
    projectId: UUID?,
    status: String?,
  ): List<SetupWizardRoleTaskDto> {
    val st = normalizeOptional(status)
    if (st != null) require(st in ROLE_TASK_STATUSES) { "SETUPWIZARD_ROLE_TASK_STATUS_INVALID" }
    return roleTaskRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { projectId == null || it.projectId == projectId }
      .filter { st == null || it.status == st }
      .map { SetupWizardRoleTaskDto.from(it) }
  }

  @Transactional
  fun createRoleTask(
    hospitalId: UUID,
    req: SetupWizardRoleTaskRequest,
  ): SetupWizardRoleTaskDto {
    req.projectId?.let { findProject(hospitalId, it) }
    val roleCode =
      req.roleCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(roleCode.isNotEmpty() && roleCode.length <= 60) { "SETUPWIZARD_ROLE_CODE_INVALID" }
    val taskName = req.taskName?.trim().orEmpty()
    require(taskName.isNotEmpty() && taskName.length <= 200) { "SETUPWIZARD_ROLE_TASK_NAME_INVALID" }
    val saved =
      roleTaskRepository.save(
        SetupWizardRoleTask(
          hospitalId = hospitalId,
          projectId = req.projectId,
          roleCode = roleCode,
          taskName = taskName,
          status = "PENDING",
          assignedTo = req.assignedTo,
        ),
      )
    return SetupWizardRoleTaskDto.from(saved)
  }

  @Transactional
  fun updateRoleTaskStatus(
    id: UUID,
    hospitalId: UUID,
    req: SetupWizardRoleTaskStatusRequest,
  ): SetupWizardRoleTaskDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ROLE_TASK_STATUSES) { "SETUPWIZARD_ROLE_TASK_STATUS_INVALID" }
    val task =
      roleTaskRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SETUPWIZARD_ROLE_TASK_NOT_FOUND")
    task.status = status
    req.assignedTo?.let { task.assignedTo = it }
    return SetupWizardRoleTaskDto.from(roleTaskRepository.save(task))
  }

  // --- Print tasks ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun printTasks(
    hospitalId: UUID,
    projectId: UUID?,
    status: String?,
  ): List<SetupWizardPrintTaskDto> {
    val st = normalizeOptional(status)
    if (st != null) require(st in PRINT_TASK_STATUSES) { "SETUPWIZARD_PRINT_TASK_STATUS_INVALID" }
    return printTaskRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { projectId == null || it.projectId == projectId }
      .filter { st == null || it.status == st }
      .map { SetupWizardPrintTaskDto.from(it) }
  }

  @Transactional
  fun createPrintTask(
    hospitalId: UUID,
    req: SetupWizardPrintTaskRequest,
  ): SetupWizardPrintTaskDto {
    req.projectId?.let { findProject(hospitalId, it) }
    val templateCode =
      req.templateCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(templateCode.isNotEmpty() && templateCode.length <= 80) { "SETUPWIZARD_PRINT_TEMPLATE_INVALID" }
    val saved =
      printTaskRepository.save(
        SetupWizardPrintTask(
          hospitalId = hospitalId,
          projectId = req.projectId,
          templateCode = templateCode,
          status = "PENDING",
        ),
      )
    return SetupWizardPrintTaskDto.from(saved)
  }

  @Transactional
  fun updatePrintTaskStatus(
    id: UUID,
    hospitalId: UUID,
    req: SetupWizardPrintTaskStatusRequest,
    actorId: UUID?,
  ): SetupWizardPrintTaskDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PRINT_TASK_STATUSES) { "SETUPWIZARD_PRINT_TASK_STATUS_INVALID" }
    val task =
      printTaskRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SETUPWIZARD_PRINT_TASK_NOT_FOUND")
    task.status = status
    if (status == "COMPLETED") {
      task.configuredAt = Instant.now()
      task.configuredBy = req.configuredBy ?: actorId
    } else {
      task.configuredAt = null
      task.configuredBy = null
    }
    return SetupWizardPrintTaskDto.from(printTaskRepository.save(task))
  }

  // --- Go-live readiness ---------------------------------------------------
  @Transactional(readOnly = true)
  fun readiness(
    hospitalId: UUID,
    projectId: UUID?,
    status: String?,
  ): List<SetupWizardReadinessDto> {
    val st = normalizeOptional(status)
    if (st != null) require(st in READINESS_STATUSES) { "SETUPWIZARD_READINESS_STATUS_INVALID" }
    return readinessRepository
      .findByHospitalIdOrderByAssessedAtDesc(hospitalId)
      .filter { projectId == null || it.projectId == projectId }
      .filter { st == null || it.status == st }
      .map { SetupWizardReadinessDto.from(it) }
  }

  @Transactional
  fun createReadiness(
    hospitalId: UUID,
    req: SetupWizardReadinessRequest,
  ): SetupWizardReadinessDto {
    req.projectId?.let { findProject(hospitalId, it) }
    val pct = req.readinessPct ?: BigDecimal.ZERO
    validatePct(pct)
    val saved =
      readinessRepository.save(
        SetupWizardGoLiveReadiness(
          hospitalId = hospitalId,
          projectId = req.projectId,
          readinessPct = pct,
          blockersJson = req.blockersJson?.trim()?.ifEmpty { null },
          status = "NOT_READY",
          assessedAt = Instant.now(),
        ),
      )
    return SetupWizardReadinessDto.from(saved)
  }

  @Transactional
  fun updateReadinessStatus(
    id: UUID,
    hospitalId: UUID,
    req: SetupWizardReadinessStatusRequest,
  ): SetupWizardReadinessDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in READINESS_STATUSES) { "SETUPWIZARD_READINESS_STATUS_INVALID" }
    val readiness =
      readinessRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SETUPWIZARD_READINESS_NOT_FOUND")
    req.readinessPct?.let {
      validatePct(it)
      readiness.readinessPct = it
    }
    req.blockersJson?.let { readiness.blockersJson = it.trim().ifEmpty { null } }
    val wasReady = readiness.status == "READY"
    readiness.status = status
    readiness.assessedAt = Instant.now()
    val saved = readinessRepository.save(readiness)
    if (status == "READY" && !wasReady) publishGoLiveReady(saved)
    return SetupWizardReadinessDto.from(saved)
  }

  private fun publishGoLiveReady(readiness: SetupWizardGoLiveReadiness) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "setupwizard.golive_ready",
        occurredAt = Instant.now(),
        source = "setupwizard",
        entityType = "golive_readiness",
        entityId = readiness.id,
        hospitalId = readiness.hospitalId,
        payload =
          mapOf(
            "readinessId" to readiness.id,
            "projectId" to readiness.projectId,
            "readinessPct" to readiness.readinessPct,
            "status" to readiness.status,
            "location" to "SETUP_WIZARD",
          ),
      ),
    )
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val projects = projectRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val steps = stepRepository.findByHospitalIdOrderByStepOrderAsc(hospitalId)
    val checklist = checklistRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val roleTasks = roleTaskRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val printTasks = printTaskRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val latestReadiness = readinessRepository.findByHospitalIdOrderByAssessedAtDesc(hospitalId).firstOrNull()
    val nextStep = steps.firstOrNull { it.status != "COMPLETED" }
    return mapOf(
      "projects" to projects.size,
      "activeProjects" to projects.count { it.status == "IN_PROGRESS" },
      "completedProjects" to projects.count { it.status == "COMPLETED" },
      "steps" to steps.size,
      "completedSteps" to steps.count { it.status == "COMPLETED" },
      "blockedSteps" to steps.count { it.status == "BLOCKED" },
      "checklistTotal" to checklist.size,
      "checklistCompleted" to checklist.count { it.status == "COMPLETED" },
      "roleTasksTotal" to roleTasks.size,
      "roleTasksCompleted" to roleTasks.count { it.status == "COMPLETED" },
      "printTasksTotal" to printTasks.size,
      "printTasksCompleted" to printTasks.count { it.status == "COMPLETED" },
      "readinessStatus" to (latestReadiness?.status ?: "NOT_READY"),
      "readinessPct" to (latestReadiness?.readinessPct ?: BigDecimal.ZERO),
      "nextStep" to
        nextStep?.let {
          mapOf(
            "id" to it.id,
            "stepCode" to it.stepCode,
            "title" to it.title,
            "routePath" to it.routePath,
          )
        },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalizeOptional(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun validatePct(pct: BigDecimal) {
    require(pct >= BigDecimal.ZERO && pct <= BigDecimal.valueOf(100)) { "SETUPWIZARD_READINESS_PCT_INVALID" }
  }

  private fun findProject(
    hospitalId: UUID,
    projectId: UUID,
  ): SetupWizardProject =
    projectRepository.findByIdAndHospitalId(projectId, hospitalId)
      ?: throw IllegalArgumentException("SETUPWIZARD_PROJECT_NOT_FOUND")
}
