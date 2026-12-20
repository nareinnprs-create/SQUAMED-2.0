package com.squamed.core.handoff.api

import com.squamed.core.handoff.domain.HandoffTask
import java.time.Instant
import java.util.UUID

data class HandoffCreateDto(
  val patientId: UUID,
  val encounterId: UUID? = null,
  val sourceDepartment: String,
  val targetDepartment: String,
  val sourceType: String = "OP",
  val targetType: String = "IPD",
  val title: String,
  val summary: String? = null,
  val priority: String = "ROUTINE",
  val slaDueAt: Instant? = null,
  val payload: Map<String, Any?> = emptyMap(),
)

data class HandoffRejectDto(
  val reason: String,
)

data class HandoffView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val encounterId: UUID?,
  val sourceDepartment: String,
  val targetDepartment: String,
  val sourceType: String,
  val targetType: String,
  val title: String,
  val summary: String?,
  val priority: String,
  val status: String,
  val payload: Map<String, Any?>,
  val requestedBy: UUID?,
  val requestedAt: Instant,
  val acceptedBy: UUID?,
  val acceptedAt: Instant?,
  val rejectedBy: UUID?,
  val rejectedAt: Instant?,
  val rejectionReason: String?,
  val completedBy: UUID?,
  val completedAt: Instant?,
  val cancelledBy: UUID?,
  val cancelledAt: Instant?,
  val slaDueAt: Instant?,
  val overdue: Boolean,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HandoffTask): HandoffView =
      HandoffView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        encounterId = entity.encounterId,
        sourceDepartment = entity.sourceDepartment,
        targetDepartment = entity.targetDepartment,
        sourceType = entity.sourceType,
        targetType = entity.targetType,
        title = entity.title,
        summary = entity.summary,
        priority = entity.priority,
        status = entity.status,
        payload = entity.payload,
        requestedBy = entity.requestedBy,
        requestedAt = entity.requestedAt,
        acceptedBy = entity.acceptedBy,
        acceptedAt = entity.acceptedAt,
        rejectedBy = entity.rejectedBy,
        rejectedAt = entity.rejectedAt,
        rejectionReason = entity.rejectionReason,
        completedBy = entity.completedBy,
        completedAt = entity.completedAt,
        cancelledBy = entity.cancelledBy,
        cancelledAt = entity.cancelledAt,
        slaDueAt = entity.slaDueAt,
        overdue =
          entity.status in setOf("PENDING", "ACCEPTED") &&
            entity.slaDueAt != null &&
            entity.slaDueAt!!.isBefore(Instant.now()),
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HandoffSummaryView(
  val targetDepartment: String,
  val status: String,
  val count: Long,
)
