package com.squamed.core.canvasdesign.service

import com.squamed.core.canvasdesign.api.CanvasDesignEdgeDto
import com.squamed.core.canvasdesign.api.CanvasDesignEdgeRequest
import com.squamed.core.canvasdesign.api.CanvasDesignEdgeStatusRequest
import com.squamed.core.canvasdesign.api.CanvasDesignNodeDto
import com.squamed.core.canvasdesign.api.CanvasDesignNodeRequest
import com.squamed.core.canvasdesign.api.CanvasDesignNodeStatusRequest
import com.squamed.core.canvasdesign.api.CanvasDesignProjectDto
import com.squamed.core.canvasdesign.api.CanvasDesignProjectRequest
import com.squamed.core.canvasdesign.api.CanvasDesignProjectStatusRequest
import com.squamed.core.canvasdesign.api.CanvasDesignPublishDto
import com.squamed.core.canvasdesign.api.CanvasDesignPublishRequest
import com.squamed.core.canvasdesign.api.CanvasDesignSnapshotDto
import com.squamed.core.canvasdesign.api.CanvasDesignSnapshotRequest
import com.squamed.core.canvasdesign.api.CanvasDesignValidationDto
import com.squamed.core.canvasdesign.api.CanvasDesignValidationRequest
import com.squamed.core.canvasdesign.domain.CanvasDesignEdge
import com.squamed.core.canvasdesign.domain.CanvasDesignNode
import com.squamed.core.canvasdesign.domain.CanvasDesignProject
import com.squamed.core.canvasdesign.domain.CanvasDesignPublish
import com.squamed.core.canvasdesign.domain.CanvasDesignSnapshot
import com.squamed.core.canvasdesign.domain.CanvasDesignValidation
import com.squamed.core.canvasdesign.repository.CanvasDesignEdgeRepository
import com.squamed.core.canvasdesign.repository.CanvasDesignNodeRepository
import com.squamed.core.canvasdesign.repository.CanvasDesignProjectRepository
import com.squamed.core.canvasdesign.repository.CanvasDesignPublishRepository
import com.squamed.core.canvasdesign.repository.CanvasDesignSnapshotRepository
import com.squamed.core.canvasdesign.repository.CanvasDesignValidationRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class CanvasDesignService(
  private val projectRepository: CanvasDesignProjectRepository,
  private val nodeRepository: CanvasDesignNodeRepository,
  private val edgeRepository: CanvasDesignEdgeRepository,
  private val validationRepository: CanvasDesignValidationRepository,
  private val snapshotRepository: CanvasDesignSnapshotRepository,
  private val publishRepository: CanvasDesignPublishRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val PROJECT_STATUSES = setOf("DRAFT", "ACTIVE", "PUBLISHED", "RETIRED")
    val ARTIFACT_TYPES = setOf("FORM", "RULE", "PRINT", "WORKFLOW")
    val NODE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val NODE_TYPES = setOf("QUESTION", "SECTION", "RULE", "PRINT_BLOCK", "APPROVAL", "STEP")
    val EDGE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val VALIDATION_RESULTS = setOf("PASS", "FAIL")
    val SNAPSHOT_STATUSES = setOf("CREATED", "RESTORED")
    val PUBLISH_STATUSES = setOf("PUBLISHED", "ROLLED_BACK")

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

  private fun requireProject(
    hospitalId: UUID,
    projectId: UUID?,
  ) {
    if (projectId == null) return
    projectRepository.findByIdAndHospitalId(projectId, hospitalId)
      ?: throw IllegalArgumentException("CANVASDESIGN_PROJECT_NOT_FOUND")
  }

  private fun publishEvent(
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
        source = "canvasdesign",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  // --- Projects ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun projects(
    hospitalId: UUID,
    status: String?,
    artifactType: String?,
  ): List<CanvasDesignProjectDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in PROJECT_STATUSES) { "CANVASDESIGN_PROJECT_STATUS_INVALID" }
    val type = artifactType.trimOrNull()?.uppercase()
    if (type != null) require(type in ARTIFACT_TYPES) { "CANVASDESIGN_ARTIFACT_TYPE_INVALID" }
    return projectRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.artifactType == type }
      .map { CanvasDesignProjectDto.from(it) }
  }

  @Transactional
  fun createProject(
    hospitalId: UUID,
    req: CanvasDesignProjectRequest,
  ): CanvasDesignProjectDto {
    val code = required(req.projectCode, "CANVASDESIGN_PROJECT_CODE_INVALID", 80)
    val name = required(req.name, "CANVASDESIGN_PROJECT_NAME_INVALID", 200)
    val type = req.artifactType.normalized()
    require(type in ARTIFACT_TYPES) { "CANVASDESIGN_ARTIFACT_TYPE_INVALID" }
    val status = req.status.trimOrNull()?.uppercase() ?: "DRAFT"
    require(status in PROJECT_STATUSES) { "CANVASDESIGN_PROJECT_STATUS_INVALID" }
    val saved =
      projectRepository.save(
        CanvasDesignProject(
          hospitalId = hospitalId,
          projectCode = code,
          name = name,
          artifactType = type,
          status = status,
        ),
      )
    return CanvasDesignProjectDto.from(saved)
  }

  @Transactional
  fun updateProjectStatus(
    id: UUID,
    hospitalId: UUID,
    req: CanvasDesignProjectStatusRequest,
  ): CanvasDesignProjectDto {
    val status = req.status.normalized()
    require(status in PROJECT_STATUSES) { "CANVASDESIGN_PROJECT_STATUS_INVALID" }
    val project =
      projectRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CANVASDESIGN_PROJECT_NOT_FOUND")
    project.status = status
    return CanvasDesignProjectDto.from(projectRepository.save(project))
  }

  // --- Nodes ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun nodes(
    hospitalId: UUID,
    projectId: UUID?,
    status: String?,
    nodeType: String?,
  ): List<CanvasDesignNodeDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in NODE_STATUSES) { "CANVASDESIGN_NODE_STATUS_INVALID" }
    val type = nodeType.trimOrNull()?.uppercase()
    if (type != null) require(type in NODE_TYPES) { "CANVASDESIGN_NODE_TYPE_INVALID" }
    return nodeRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { projectId == null || it.projectId == projectId }
      .filter { st == null || it.status == st }
      .filter { type == null || it.nodeType == type }
      .map { CanvasDesignNodeDto.from(it) }
  }

  @Transactional
  fun createNode(
    hospitalId: UUID,
    req: CanvasDesignNodeRequest,
  ): CanvasDesignNodeDto {
    requireProject(hospitalId, req.projectId)
    val key = required(req.nodeKey, "CANVASDESIGN_NODE_KEY_INVALID", 80)
    val type = req.nodeType.normalized()
    require(type in NODE_TYPES) { "CANVASDESIGN_NODE_TYPE_INVALID" }
    val label = required(req.label, "CANVASDESIGN_NODE_LABEL_INVALID", 200)
    val status = req.status.trimOrNull()?.uppercase() ?: "ACTIVE"
    require(status in NODE_STATUSES) { "CANVASDESIGN_NODE_STATUS_INVALID" }
    val saved =
      nodeRepository.save(
        CanvasDesignNode(
          hospitalId = hospitalId,
          projectId = req.projectId,
          nodeKey = key,
          nodeType = type,
          label = label,
          configJson = optional(req.configJson, "CANVASDESIGN_NODE_CONFIG_INVALID", 20000),
          x = req.x ?: 0,
          y = req.y ?: 0,
          status = status,
        ),
      )
    return CanvasDesignNodeDto.from(saved)
  }

  @Transactional
  fun updateNodeStatus(
    id: UUID,
    hospitalId: UUID,
    req: CanvasDesignNodeStatusRequest,
  ): CanvasDesignNodeDto {
    val status = req.status.normalized()
    require(status in NODE_STATUSES) { "CANVASDESIGN_NODE_STATUS_INVALID" }
    val node =
      nodeRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CANVASDESIGN_NODE_NOT_FOUND")
    node.status = status
    return CanvasDesignNodeDto.from(nodeRepository.save(node))
  }

  // --- Edges ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun edges(
    hospitalId: UUID,
    projectId: UUID?,
    status: String?,
  ): List<CanvasDesignEdgeDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in EDGE_STATUSES) { "CANVASDESIGN_EDGE_STATUS_INVALID" }
    return edgeRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { projectId == null || it.projectId == projectId }
      .filter { st == null || it.status == st }
      .map { CanvasDesignEdgeDto.from(it) }
  }

  @Transactional
  fun createEdge(
    hospitalId: UUID,
    req: CanvasDesignEdgeRequest,
  ): CanvasDesignEdgeDto {
    requireProject(hospitalId, req.projectId)
    val sourceKey = required(req.sourceKey, "CANVASDESIGN_EDGE_SOURCE_INVALID", 80)
    val targetKey = required(req.targetKey, "CANVASDESIGN_EDGE_TARGET_INVALID", 80)
    val status = req.status.trimOrNull()?.uppercase() ?: "ACTIVE"
    require(status in EDGE_STATUSES) { "CANVASDESIGN_EDGE_STATUS_INVALID" }
    val saved =
      edgeRepository.save(
        CanvasDesignEdge(
          hospitalId = hospitalId,
          projectId = req.projectId,
          sourceKey = sourceKey,
          targetKey = targetKey,
          conditionJson = optional(req.conditionJson, "CANVASDESIGN_EDGE_CONDITION_INVALID", 10000),
          status = status,
        ),
      )
    return CanvasDesignEdgeDto.from(saved)
  }

  @Transactional
  fun updateEdgeStatus(
    id: UUID,
    hospitalId: UUID,
    req: CanvasDesignEdgeStatusRequest,
  ): CanvasDesignEdgeDto {
    val status = req.status.normalized()
    require(status in EDGE_STATUSES) { "CANVASDESIGN_EDGE_STATUS_INVALID" }
    val edge =
      edgeRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CANVASDESIGN_EDGE_NOT_FOUND")
    edge.status = status
    return CanvasDesignEdgeDto.from(edgeRepository.save(edge))
  }

  // --- Validations ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun validations(
    hospitalId: UUID,
    projectId: UUID?,
    result: String?,
    status: String?,
  ): List<CanvasDesignValidationDto> {
    val res = result.trimOrNull()?.uppercase()
    if (res != null) require(res in VALIDATION_RESULTS) { "CANVASDESIGN_VALIDATION_RESULT_INVALID" }
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in setOf("COMPLETED", "FAILED")) { "CANVASDESIGN_VALIDATION_STATUS_INVALID" }
    return validationRepository
      .findByHospitalIdOrderByRanAtDesc(hospitalId)
      .filter { projectId == null || it.projectId == projectId }
      .filter { res == null || it.result == res }
      .filter { st == null || it.status == st }
      .map { CanvasDesignValidationDto.from(it) }
  }

  @Transactional
  fun createValidation(
    hospitalId: UUID,
    req: CanvasDesignValidationRequest,
  ): CanvasDesignValidationDto {
    requireProject(hospitalId, req.projectId)
    val result = req.result.trimOrNull()?.uppercase() ?: "PASS"
    require(result in VALIDATION_RESULTS) { "CANVASDESIGN_VALIDATION_RESULT_INVALID" }
    val status = if (result == "FAIL") "FAILED" else "COMPLETED"
    val saved =
      validationRepository.save(
        CanvasDesignValidation(
          hospitalId = hospitalId,
          projectId = req.projectId,
          result = result,
          errorsJson = optional(req.errorsJson, "CANVASDESIGN_VALIDATION_ERRORS_INVALID", 20000),
          status = status,
          ranAt = Instant.now(),
        ),
      )
    if (result == "FAIL") {
      publishEvent(
        eventType = "canvasdesign.validation_failed",
        entityType = "canvas_validation",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "validationId" to saved.id,
            "projectId" to saved.projectId,
            "result" to saved.result,
            "status" to saved.status,
            "errorsJson" to saved.errorsJson,
            "location" to "CANVAS_DESIGN",
          ),
      )
    }
    return CanvasDesignValidationDto.from(saved)
  }

  // --- Snapshots -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun snapshots(
    hospitalId: UUID,
    projectId: UUID?,
    status: String?,
  ): List<CanvasDesignSnapshotDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in SNAPSHOT_STATUSES) { "CANVASDESIGN_SNAPSHOT_STATUS_INVALID" }
    return snapshotRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { projectId == null || it.projectId == projectId }
      .filter { st == null || it.status == st }
      .map { CanvasDesignSnapshotDto.from(it) }
  }

  @Transactional
  fun createSnapshot(
    hospitalId: UUID,
    req: CanvasDesignSnapshotRequest,
    actorId: UUID?,
  ): CanvasDesignSnapshotDto {
    requireProject(hospitalId, req.projectId)
    val version = req.version ?: 1
    require(version >= 1) { "CANVASDESIGN_SNAPSHOT_VERSION_INVALID" }
    val status = req.status.trimOrNull()?.uppercase() ?: "CREATED"
    require(status in SNAPSHOT_STATUSES) { "CANVASDESIGN_SNAPSHOT_STATUS_INVALID" }
    val entity =
      CanvasDesignSnapshot(
        hospitalId = hospitalId,
        projectId = req.projectId,
        snapshotJson = optional(req.snapshotJson, "CANVASDESIGN_SNAPSHOT_JSON_INVALID", 200000),
        status = status,
        version = version,
      )
    entity.createdBy = actorId
    val saved = snapshotRepository.save(entity)
    return CanvasDesignSnapshotDto.from(saved)
  }

  // --- Publishes -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun publishes(
    hospitalId: UUID,
    projectId: UUID?,
    status: String?,
  ): List<CanvasDesignPublishDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in PUBLISH_STATUSES) { "CANVASDESIGN_PUBLISH_STATUS_INVALID" }
    return publishRepository
      .findByHospitalIdOrderByPublishedAtDesc(hospitalId)
      .filter { projectId == null || it.projectId == projectId }
      .filter { st == null || it.status == st }
      .map { CanvasDesignPublishDto.from(it) }
  }

  @Transactional
  fun createPublish(
    hospitalId: UUID,
    req: CanvasDesignPublishRequest,
    actorId: UUID?,
  ): CanvasDesignPublishDto {
    requireProject(hospitalId, req.projectId)
    val version = req.version ?: throw IllegalArgumentException("CANVASDESIGN_PUBLISH_VERSION_INVALID")
    require(version >= 1) { "CANVASDESIGN_PUBLISH_VERSION_INVALID" }
    val status = req.status.trimOrNull()?.uppercase() ?: "PUBLISHED"
    require(status in PUBLISH_STATUSES) { "CANVASDESIGN_PUBLISH_STATUS_INVALID" }
    val publishedBy = req.publishedBy ?: actorId
    val publishedAt = req.publishedAt ?: Instant.now()
    val saved =
      publishRepository.save(
        CanvasDesignPublish(
          hospitalId = hospitalId,
          projectId = req.projectId,
          status = status,
          publishedBy = publishedBy,
          publishedAt = publishedAt,
          version = version,
        ),
      )
    if (status == "PUBLISHED") {
      publishEvent(
        eventType = "canvasdesign.project_published",
        entityType = "canvas_publish",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "publishId" to saved.id,
            "projectId" to saved.projectId,
            "version" to saved.version,
            "status" to saved.status,
            "publishedBy" to saved.publishedBy,
            "publishedAt" to saved.publishedAt,
            "location" to "CANVAS_DESIGN",
          ),
      )
    }
    return CanvasDesignPublishDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val projects = projectRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val nodes = nodeRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val edges = edgeRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val validations = validationRepository.findByHospitalIdOrderByRanAtDesc(hospitalId)
    val snapshots = snapshotRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val publishes = publishRepository.findByHospitalIdOrderByPublishedAtDesc(hospitalId)
    return mapOf(
      "projects" to projects.size,
      "activeProjects" to projects.count { it.status == "ACTIVE" },
      "publishedProjects" to projects.count { it.status == "PUBLISHED" },
      "nodes" to nodes.size,
      "activeNodes" to nodes.count { it.status == "ACTIVE" },
      "edges" to edges.size,
      "activeEdges" to edges.count { it.status == "ACTIVE" },
      "validations" to validations.size,
      "failedValidations" to validations.count { it.result == "FAIL" },
      "snapshots" to snapshots.size,
      "publishes" to publishes.size,
      "publishedReleases" to publishes.count { it.status == "PUBLISHED" },
    )
  }
}
