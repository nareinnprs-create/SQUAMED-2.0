package com.squamed.core.handoff.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.handoff.api.HandoffCreateDto
import com.squamed.core.handoff.api.HandoffRejectDto
import com.squamed.core.handoff.api.HandoffSummaryView
import com.squamed.core.handoff.api.HandoffView
import com.squamed.core.handoff.domain.HandoffTask
import com.squamed.core.handoff.repository.HandoffTaskRepository
import com.squamed.core.identity.service.DepartmentScopeService
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class HandoffService(
  private val repository: HandoffTaskRepository,
  private val eventPublisher: DomainEventPublisher,
  private val departmentScopeService: DepartmentScopeService,
) {
  private val priorities = setOf("ROUTINE", "URGENT", "STAT")

  @Transactional(readOnly = true)
  fun list(
    hospitalId: UUID,
    status: String?,
    targetDepartment: String?,
    sourceDepartment: String?,
    patientId: UUID?,
    encounterId: UUID?,
  ): List<HandoffView> =
    repository
      .search(
        hospitalId = hospitalId,
        status = status?.trim()?.uppercase()?.ifEmpty { null },
        targetDepartment = targetDepartment?.trim()?.uppercase()?.ifEmpty { null },
        sourceDepartment = sourceDepartment?.trim()?.uppercase()?.ifEmpty { null },
        patientId = patientId,
        encounterId = encounterId,
      ).map { HandoffView.from(it) }

  @Transactional(readOnly = true)
  fun get(
    id: UUID,
    hospitalId: UUID,
  ): HandoffView = HandoffView.from(requireTask(id, hospitalId))

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): List<HandoffSummaryView> =
    repository.countsByTargetDepartment(hospitalId).map { row ->
      HandoffSummaryView(
        targetDepartment = row[0] as String,
        status = row[1] as String,
        count = (row[2] as Number).toLong(),
      )
    }

  @Transactional
  fun create(
    dto: HandoffCreateDto,
    hospitalId: UUID,
    actorId: UUID,
  ): HandoffView {
    val source = dto.sourceDepartment.trim().uppercase()
    val target = dto.targetDepartment.trim().uppercase()
    require(source.isNotEmpty()) { "SOURCE_DEPARTMENT_REQUIRED" }
    require(target.isNotEmpty()) { "TARGET_DEPARTMENT_REQUIRED" }
    require(source != target) { "SOURCE_AND_TARGET_DEPARTMENT_MUST_DIFFER" }
    require(dto.title.isNotBlank()) { "TITLE_REQUIRED" }
    val priority =
      dto.priority
        .trim()
        .uppercase()
        .ifEmpty { "ROUTINE" }
    require(priority in priorities) { "INVALID_PRIORITY" }
    // Automatic triggers pass a dedupeKey so a retried request returns the open task instead of duplicating it.
    val dedupeKey = dto.payload["dedupeKey"] as? String
    if (!dedupeKey.isNullOrBlank()) {
      repository
        .search(hospitalId, null, target, source, dto.patientId, null)
        .firstOrNull { it.title == dto.title.trim() && it.status != "CANCELLED" && it.payload["dedupeKey"] == dedupeKey }
        ?.let { return HandoffView.from(it) }
    }
    val entity =
      HandoffTask(
        hospitalId = hospitalId,
        patientId = dto.patientId,
        encounterId = dto.encounterId,
        sourceDepartment = source,
        targetDepartment = target,
        sourceType =
          dto.sourceType
            .trim()
            .uppercase()
            .ifEmpty { "OP" },
        targetType =
          dto.targetType
            .trim()
            .uppercase()
            .ifEmpty { "IPD" },
        title = dto.title.trim(),
        summary = dto.summary?.trim()?.ifEmpty { null },
        priority = priority,
        status = "PENDING",
        payload = dto.payload,
        requestedBy = actorId,
        requestedAt = Instant.now(),
        slaDueAt = dto.slaDueAt,
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    val saved = repository.saveAndFlush(entity)
    publish(saved, "handoff.created", actorId)
    return HandoffView.from(saved)
  }

  @Transactional
  fun accept(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID,
  ): HandoffView {
    val task = requireTask(id, hospitalId)
    ensureDepartmentAccess(task, actorId)
    require(task.status == "PENDING") { "HANDOFF_NOT_PENDING" }
    task.status = "ACCEPTED"
    task.acceptedBy = actorId
    task.acceptedAt = Instant.now()
    task.updatedBy = actorId
    val saved = repository.saveAndFlush(task)
    publish(saved, "handoff.accepted", actorId)
    return HandoffView.from(saved)
  }

  @Transactional
  fun reject(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID,
    dto: HandoffRejectDto,
  ): HandoffView {
    val task = requireTask(id, hospitalId)
    ensureDepartmentAccess(task, actorId)
    require(task.status == "PENDING") { "HANDOFF_NOT_PENDING" }
    require(dto.reason.isNotBlank()) { "REJECTION_REASON_REQUIRED" }
    task.status = "REJECTED"
    task.rejectedBy = actorId
    task.rejectedAt = Instant.now()
    task.rejectionReason = dto.reason.trim()
    task.updatedBy = actorId
    val saved = repository.saveAndFlush(task)
    publish(saved, "handoff.rejected", actorId)
    return HandoffView.from(saved)
  }

  @Transactional
  fun complete(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID,
  ): HandoffView {
    val task = requireTask(id, hospitalId)
    ensureDepartmentAccess(task, actorId)
    require(task.status == "ACCEPTED") { "HANDOFF_NOT_ACCEPTED" }
    task.status = "COMPLETED"
    task.completedBy = actorId
    task.completedAt = Instant.now()
    task.updatedBy = actorId
    val saved = repository.saveAndFlush(task)
    publish(saved, "handoff.completed", actorId)
    return HandoffView.from(saved)
  }

  @Transactional
  fun cancel(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID,
  ): HandoffView {
    val task = requireTask(id, hospitalId)
    require(task.status in setOf("PENDING", "ACCEPTED")) { "HANDOFF_NOT_CANCELLABLE" }
    task.status = "CANCELLED"
    task.cancelledBy = actorId
    task.cancelledAt = Instant.now()
    task.updatedBy = actorId
    val saved = repository.saveAndFlush(task)
    publish(saved, "handoff.cancelled", actorId)
    return HandoffView.from(saved)
  }

  private fun requireTask(
    id: UUID,
    hospitalId: UUID,
  ): HandoffTask = repository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("HANDOFF_NOT_FOUND")

  private fun ensureDepartmentAccess(
    task: HandoffTask,
    actorId: UUID,
  ) {
    if (!departmentScopeService.canAccessDepartment(actorId, task.targetDepartment, task.hospitalId)) {
      throw AccessDeniedException("HANDOFF_TARGET_DEPARTMENT_FORBIDDEN")
    }
  }

  private fun publish(
    task: HandoffTask,
    eventType: String,
    actorId: UUID,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "handoff",
        entityType = "handoff_task",
        entityId = task.id,
        hospitalId = task.hospitalId,
        payload =
          mapOf(
            "handoffId" to task.id,
            "patientId" to task.patientId,
            "encounterId" to task.encounterId,
            "sourceDepartment" to task.sourceDepartment,
            "targetDepartment" to task.targetDepartment,
            "location" to task.targetDepartment,
            "status" to task.status,
            "priority" to task.priority,
          ),
        actorType = "user",
        actorId = actorId,
      ),
    )
  }
}
