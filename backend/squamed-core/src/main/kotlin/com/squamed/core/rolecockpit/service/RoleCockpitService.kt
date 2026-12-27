package com.squamed.core.rolecockpit.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.rolecockpit.api.CockpitDefinitionDto
import com.squamed.core.rolecockpit.api.CockpitDefinitionRequest
import com.squamed.core.rolecockpit.api.CockpitMetricDto
import com.squamed.core.rolecockpit.api.CockpitMetricRequest
import com.squamed.core.rolecockpit.api.CockpitPreferenceDto
import com.squamed.core.rolecockpit.api.CockpitPreferenceRequest
import com.squamed.core.rolecockpit.api.CockpitQueueDto
import com.squamed.core.rolecockpit.api.CockpitQueueRequest
import com.squamed.core.rolecockpit.api.CockpitStatusRequest
import com.squamed.core.rolecockpit.api.CockpitTaskDto
import com.squamed.core.rolecockpit.api.CockpitTaskRequest
import com.squamed.core.rolecockpit.api.RoleShortcutDto
import com.squamed.core.rolecockpit.api.RoleShortcutRequest
import com.squamed.core.rolecockpit.domain.RoleCockpitDefinition
import com.squamed.core.rolecockpit.domain.RoleCockpitMetric
import com.squamed.core.rolecockpit.domain.RoleCockpitPreference
import com.squamed.core.rolecockpit.domain.RoleCockpitQueue
import com.squamed.core.rolecockpit.domain.RoleCockpitShortcut
import com.squamed.core.rolecockpit.domain.RoleCockpitTask
import com.squamed.core.rolecockpit.repository.RoleCockpitDefinitionRepository
import com.squamed.core.rolecockpit.repository.RoleCockpitMetricRepository
import com.squamed.core.rolecockpit.repository.RoleCockpitPreferenceRepository
import com.squamed.core.rolecockpit.repository.RoleCockpitQueueRepository
import com.squamed.core.rolecockpit.repository.RoleCockpitShortcutRepository
import com.squamed.core.rolecockpit.repository.RoleCockpitTaskRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class RoleCockpitService(
  private val definitionRepository: RoleCockpitDefinitionRepository,
  private val taskRepository: RoleCockpitTaskRepository,
  private val queueRepository: RoleCockpitQueueRepository,
  private val metricRepository: RoleCockpitMetricRepository,
  private val preferenceRepository: RoleCockpitPreferenceRepository,
  private val shortcutRepository: RoleCockpitShortcutRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val STATUSES = setOf("ACTIVE", "INACTIVE")
  }

  // --- Definitions ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun definitions(
    hospitalId: UUID,
    roleCode: String?,
    status: String?,
  ): List<CockpitDefinitionDto> {
    val st = normalizeStatus(status, "ROLECOCKPIT_DEFINITION_STATUS_INVALID")
    val rc = roleCode?.trim()?.uppercase()?.ifEmpty { null }
    return definitionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { rc == null || it.roleCode == rc }
      .filter { st == null || it.status == st }
      .map { CockpitDefinitionDto.from(it) }
  }

  @Transactional
  fun createDefinition(
    hospitalId: UUID,
    req: CockpitDefinitionRequest,
  ): CockpitDefinitionDto {
    val roleCode = required(req.roleCode, 60, "ROLECOCKPIT_ROLE_CODE_INVALID").uppercase()
    val name = required(req.name, 160, "ROLECOCKPIT_DEFINITION_NAME_INVALID")
    val saved =
      definitionRepository.save(
        RoleCockpitDefinition(
          hospitalId = hospitalId,
          roleCode = roleCode,
          name = name,
          subtitle = optional(req.subtitle, 240),
          primaryActionLabel = optional(req.primaryActionLabel, 120),
          primaryActionRoute = optional(req.primaryActionRoute, 240),
          status = "ACTIVE",
        ),
      )
    publishActivated(saved)
    return CockpitDefinitionDto.from(saved)
  }

  @Transactional
  fun updateDefinitionStatus(
    id: UUID,
    hospitalId: UUID,
    req: CockpitStatusRequest,
  ): CockpitDefinitionDto {
    val status = normalizeStatus(req.status, "ROLECOCKPIT_DEFINITION_STATUS_INVALID")!!
    val definition =
      definitionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ROLECOCKPIT_DEFINITION_NOT_FOUND")
    val wasActive = definition.status == "ACTIVE"
    definition.status = status
    val saved = definitionRepository.save(definition)
    if (status == "ACTIVE" && !wasActive) publishActivated(saved)
    return CockpitDefinitionDto.from(saved)
  }

  private fun publishActivated(definition: RoleCockpitDefinition) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "rolecockpit.cockpit_activated",
        occurredAt = Instant.now(),
        source = "rolecockpit",
        entityType = "cockpit_definition",
        entityId = definition.id,
        hospitalId = definition.hospitalId,
        payload =
          mapOf(
            "cockpitId" to definition.id,
            "roleCode" to definition.roleCode,
            "name" to definition.name,
            "status" to definition.status,
          ),
      ),
    )
  }

  // --- Tasks ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun tasks(
    hospitalId: UUID,
    cockpitId: UUID?,
    status: String?,
  ): List<CockpitTaskDto> {
    val st = normalizeStatus(status, "ROLECOCKPIT_TASK_STATUS_INVALID")
    return taskRepository
      .findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId)
      .filter { cockpitId == null || it.cockpitId == cockpitId }
      .filter { st == null || it.status == st }
      .map { CockpitTaskDto.from(it) }
  }

  @Transactional
  fun createTask(
    hospitalId: UUID,
    req: CockpitTaskRequest,
  ): CockpitTaskDto {
    val saved =
      taskRepository.save(
        RoleCockpitTask(
          hospitalId = hospitalId,
          cockpitId = req.cockpitId,
          taskCode = required(req.taskCode, 80, "ROLECOCKPIT_TASK_CODE_INVALID").uppercase(),
          label = required(req.label, 160, "ROLECOCKPIT_TASK_LABEL_INVALID"),
          routePath = required(req.routePath, 240, "ROLECOCKPIT_TASK_ROUTE_INVALID"),
          icon = optional(req.icon, 60),
          position = req.position ?: 0,
          status = "ACTIVE",
        ),
      )
    return CockpitTaskDto.from(saved)
  }

  @Transactional
  fun updateTaskStatus(
    id: UUID,
    hospitalId: UUID,
    req: CockpitStatusRequest,
  ): CockpitTaskDto {
    val status = normalizeStatus(req.status, "ROLECOCKPIT_TASK_STATUS_INVALID")!!
    val task =
      taskRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ROLECOCKPIT_TASK_NOT_FOUND")
    task.status = status
    return CockpitTaskDto.from(taskRepository.save(task))
  }

  // --- Queues --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun queues(
    hospitalId: UUID,
    cockpitId: UUID?,
    status: String?,
  ): List<CockpitQueueDto> {
    val st = normalizeStatus(status, "ROLECOCKPIT_QUEUE_STATUS_INVALID")
    return queueRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { cockpitId == null || it.cockpitId == cockpitId }
      .filter { st == null || it.status == st }
      .map { CockpitQueueDto.from(it) }
  }

  @Transactional
  fun createQueue(
    hospitalId: UUID,
    req: CockpitQueueRequest,
  ): CockpitQueueDto {
    val saved =
      queueRepository.save(
        RoleCockpitQueue(
          hospitalId = hospitalId,
          cockpitId = req.cockpitId,
          queueCode = required(req.queueCode, 80, "ROLECOCKPIT_QUEUE_CODE_INVALID").uppercase(),
          label = required(req.label, 160, "ROLECOCKPIT_QUEUE_LABEL_INVALID"),
          sourceUrl = required(req.sourceUrl, 240, "ROLECOCKPIT_QUEUE_SOURCE_INVALID"),
          filterJson = req.filterJson?.trim()?.ifEmpty { null },
          status = "ACTIVE",
        ),
      )
    return CockpitQueueDto.from(saved)
  }

  @Transactional
  fun updateQueueStatus(
    id: UUID,
    hospitalId: UUID,
    req: CockpitStatusRequest,
  ): CockpitQueueDto {
    val status = normalizeStatus(req.status, "ROLECOCKPIT_QUEUE_STATUS_INVALID")!!
    val queue =
      queueRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ROLECOCKPIT_QUEUE_NOT_FOUND")
    queue.status = status
    return CockpitQueueDto.from(queueRepository.save(queue))
  }

  // --- Metrics -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun metrics(
    hospitalId: UUID,
    cockpitId: UUID?,
    status: String?,
  ): List<CockpitMetricDto> {
    val st = normalizeStatus(status, "ROLECOCKPIT_METRIC_STATUS_INVALID")
    return metricRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { cockpitId == null || it.cockpitId == cockpitId }
      .filter { st == null || it.status == st }
      .map { CockpitMetricDto.from(it) }
  }

  @Transactional
  fun createMetric(
    hospitalId: UUID,
    req: CockpitMetricRequest,
  ): CockpitMetricDto {
    val saved =
      metricRepository.save(
        RoleCockpitMetric(
          hospitalId = hospitalId,
          cockpitId = req.cockpitId,
          metricCode = required(req.metricCode, 80, "ROLECOCKPIT_METRIC_CODE_INVALID").uppercase(),
          label = required(req.label, 160, "ROLECOCKPIT_METRIC_LABEL_INVALID"),
          sourceUrl = required(req.sourceUrl, 240, "ROLECOCKPIT_METRIC_SOURCE_INVALID"),
          status = "ACTIVE",
        ),
      )
    return CockpitMetricDto.from(saved)
  }

  @Transactional
  fun updateMetricStatus(
    id: UUID,
    hospitalId: UUID,
    req: CockpitStatusRequest,
  ): CockpitMetricDto {
    val status = normalizeStatus(req.status, "ROLECOCKPIT_METRIC_STATUS_INVALID")!!
    val metric =
      metricRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ROLECOCKPIT_METRIC_NOT_FOUND")
    metric.status = status
    return CockpitMetricDto.from(metricRepository.save(metric))
  }

  // --- Preferences ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun preferences(
    hospitalId: UUID,
    userId: UUID?,
    cockpitId: UUID?,
    status: String?,
  ): List<CockpitPreferenceDto> {
    val st = normalizeStatus(status, "ROLECOCKPIT_PREFERENCE_STATUS_INVALID")
    return preferenceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { userId == null || it.userId == userId }
      .filter { cockpitId == null || it.cockpitId == cockpitId }
      .filter { st == null || it.status == st }
      .map { CockpitPreferenceDto.from(it) }
  }

  @Transactional
  fun createPreference(
    hospitalId: UUID,
    req: CockpitPreferenceRequest,
  ): CockpitPreferenceDto {
    val saved =
      preferenceRepository.save(
        RoleCockpitPreference(
          hospitalId = hospitalId,
          userId = req.userId,
          cockpitId = req.cockpitId,
          status = "ACTIVE",
        ),
      )
    return CockpitPreferenceDto.from(saved)
  }

  @Transactional
  fun updatePreferenceStatus(
    id: UUID,
    hospitalId: UUID,
    req: CockpitStatusRequest,
  ): CockpitPreferenceDto {
    val status = normalizeStatus(req.status, "ROLECOCKPIT_PREFERENCE_STATUS_INVALID")!!
    val preference =
      preferenceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ROLECOCKPIT_PREFERENCE_NOT_FOUND")
    preference.status = status
    return CockpitPreferenceDto.from(preferenceRepository.save(preference))
  }

  // --- Shortcuts -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun shortcuts(
    hospitalId: UUID,
    roleCode: String?,
    status: String?,
  ): List<RoleShortcutDto> {
    val st = normalizeStatus(status, "ROLECOCKPIT_SHORTCUT_STATUS_INVALID")
    val rc = roleCode?.trim()?.uppercase()?.ifEmpty { null }
    return shortcutRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { rc == null || it.roleCode == rc }
      .filter { st == null || it.status == st }
      .map { RoleShortcutDto.from(it) }
  }

  @Transactional
  fun createShortcut(
    hospitalId: UUID,
    req: RoleShortcutRequest,
  ): RoleShortcutDto {
    val saved =
      shortcutRepository.save(
        RoleCockpitShortcut(
          hospitalId = hospitalId,
          roleCode = required(req.roleCode, 60, "ROLECOCKPIT_ROLE_CODE_INVALID").uppercase(),
          shortcutCode = required(req.shortcutCode, 80, "ROLECOCKPIT_SHORTCUT_CODE_INVALID").uppercase(),
          label = required(req.label, 160, "ROLECOCKPIT_SHORTCUT_LABEL_INVALID"),
          routePath = required(req.routePath, 240, "ROLECOCKPIT_SHORTCUT_ROUTE_INVALID"),
          status = "ACTIVE",
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "rolecockpit.shortcut_created",
        occurredAt = Instant.now(),
        source = "rolecockpit",
        entityType = "role_shortcut",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "shortcutId" to saved.id,
            "roleCode" to saved.roleCode,
            "shortcutCode" to saved.shortcutCode,
            "label" to saved.label,
            "routePath" to saved.routePath,
          ),
      ),
    )
    return RoleShortcutDto.from(saved)
  }

  @Transactional
  fun updateShortcutStatus(
    id: UUID,
    hospitalId: UUID,
    req: CockpitStatusRequest,
  ): RoleShortcutDto {
    val status = normalizeStatus(req.status, "ROLECOCKPIT_SHORTCUT_STATUS_INVALID")!!
    val shortcut =
      shortcutRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ROLECOCKPIT_SHORTCUT_NOT_FOUND")
    shortcut.status = status
    return RoleShortcutDto.from(shortcutRepository.save(shortcut))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val definitions = definitionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val tasks = taskRepository.findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId)
    val queues = queueRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val metrics = metricRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val preferences = preferenceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val shortcuts = shortcutRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeDefinitions" to definitions.count { it.status == "ACTIVE" },
      "activeTasks" to tasks.count { it.status == "ACTIVE" },
      "activeQueues" to queues.count { it.status == "ACTIVE" },
      "activeMetrics" to metrics.count { it.status == "ACTIVE" },
      "activePreferences" to preferences.count { it.status == "ACTIVE" },
      "activeShortcuts" to shortcuts.count { it.status == "ACTIVE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalizeStatus(
    raw: String?,
    code: String,
  ): String? {
    val status = raw?.trim()?.uppercase()?.ifEmpty { null } ?: return null
    require(status in STATUSES) { code }
    return status
  }

  private fun required(
    raw: String?,
    maxLength: Int,
    code: String,
  ): String {
    val value = raw?.trim().orEmpty()
    require(value.isNotEmpty() && value.length <= maxLength) { code }
    return value
  }

  private fun optional(
    raw: String?,
    maxLength: Int,
  ): String? = raw?.trim()?.take(maxLength)?.ifEmpty { null }
}
