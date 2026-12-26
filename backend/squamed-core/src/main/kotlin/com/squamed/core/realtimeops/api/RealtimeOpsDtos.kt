package com.squamed.core.realtimeops.api

import com.squamed.core.realtimeops.domain.RealtimeOpsAlert
import com.squamed.core.realtimeops.domain.RealtimeOpsAlertEscalation
import com.squamed.core.realtimeops.domain.RealtimeOpsBoardColumn
import com.squamed.core.realtimeops.domain.RealtimeOpsBoardItem
import com.squamed.core.realtimeops.domain.RealtimeOpsEventLog
import com.squamed.core.realtimeops.domain.RealtimeOpsLiveBoard
import com.squamed.core.realtimeops.domain.RealtimeOpsPresenceSession
import com.squamed.core.realtimeops.domain.RealtimeOpsSubscription
import java.time.Instant
import java.util.UUID

data class RealtimeOpsBoardDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val boardCode: String,
  val boardName: String,
  val boardType: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeOpsLiveBoard) =
      RealtimeOpsBoardDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        boardCode = entity.boardCode,
        boardName = entity.boardName,
        boardType = entity.boardType,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RealtimeOpsBoardRequest(
  val boardCode: String? = null,
  val boardName: String? = null,
  val boardType: String? = null,
  val status: String? = null,
)

data class RealtimeOpsBoardStatusRequest(
  val status: String? = null,
)

data class RealtimeOpsColumnDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val boardId: UUID?,
  val columnKey: String,
  val title: String,
  val position: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeOpsBoardColumn) =
      RealtimeOpsColumnDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        boardId = entity.boardId,
        columnKey = entity.columnKey,
        title = entity.title,
        position = entity.position,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RealtimeOpsColumnRequest(
  val boardId: UUID? = null,
  val columnKey: String? = null,
  val title: String? = null,
  val position: Int? = null,
  val status: String? = null,
)

data class RealtimeOpsColumnStatusRequest(
  val status: String? = null,
)

data class RealtimeOpsItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val boardId: UUID?,
  val columnKey: String,
  val patientId: UUID?,
  val referenceRef: String?,
  val title: String,
  val subtitle: String?,
  val priority: String,
  val status: String,
  val updatedAt: Instant?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeOpsBoardItem) =
      RealtimeOpsItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        boardId = entity.boardId,
        columnKey = entity.columnKey,
        patientId = entity.patientId,
        referenceRef = entity.referenceRef,
        title = entity.title,
        subtitle = entity.subtitle,
        priority = entity.priority,
        status = entity.status,
        updatedAt = entity.updatedAt,
        createdAt = entity.createdAt,
      )
  }
}

data class RealtimeOpsItemRequest(
  val boardId: UUID? = null,
  val columnKey: String? = null,
  val patientId: UUID? = null,
  val referenceRef: String? = null,
  val title: String? = null,
  val subtitle: String? = null,
  val priority: String? = null,
  val status: String? = null,
)

data class RealtimeOpsItemStatusRequest(
  val status: String? = null,
)

data class RealtimeOpsAlertDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val boardCode: String?,
  val alertType: String,
  val severity: String,
  val message: String?,
  val status: String,
  val acknowledgedBy: UUID?,
  val acknowledgedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeOpsAlert) =
      RealtimeOpsAlertDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        boardCode = entity.boardCode,
        alertType = entity.alertType,
        severity = entity.severity,
        message = entity.message,
        status = entity.status,
        acknowledgedBy = entity.acknowledgedBy,
        acknowledgedAt = entity.acknowledgedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RealtimeOpsAlertRequest(
  val boardCode: String? = null,
  val alertType: String? = null,
  val severity: String? = null,
  val message: String? = null,
)

data class RealtimeOpsAlertStatusRequest(
  val status: String? = null,
  val acknowledgedBy: UUID? = null,
)

data class RealtimeOpsEscalationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val alertId: UUID?,
  val escalateToRole: String?,
  val escalateToUser: UUID?,
  val level: Int,
  val status: String,
  val escalatedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeOpsAlertEscalation) =
      RealtimeOpsEscalationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        alertId = entity.alertId,
        escalateToRole = entity.escalateToRole,
        escalateToUser = entity.escalateToUser,
        level = entity.level,
        status = entity.status,
        escalatedAt = entity.escalatedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RealtimeOpsEscalationRequest(
  val alertId: UUID? = null,
  val escalateToRole: String? = null,
  val escalateToUser: UUID? = null,
  val level: Int? = null,
  val status: String? = null,
)

data class RealtimeOpsEscalationStatusRequest(
  val status: String? = null,
)

data class RealtimeOpsPresenceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val moduleCode: String?,
  val status: String,
  val lastSeenAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeOpsPresenceSession) =
      RealtimeOpsPresenceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        moduleCode = entity.moduleCode,
        status = entity.status,
        lastSeenAt = entity.lastSeenAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RealtimeOpsPresenceRequest(
  val userId: UUID? = null,
  val moduleCode: String? = null,
  val status: String? = null,
)

data class RealtimeOpsPresenceStatusRequest(
  val status: String? = null,
)

data class RealtimeOpsSubscriptionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val topic: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeOpsSubscription) =
      RealtimeOpsSubscriptionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        topic = entity.topic,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RealtimeOpsSubscriptionRequest(
  val userId: UUID? = null,
  val topic: String? = null,
  val status: String? = null,
)

data class RealtimeOpsSubscriptionStatusRequest(
  val status: String? = null,
)

data class RealtimeOpsEventDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val topic: String,
  val payload: String?,
  val status: String,
  val publishedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeOpsEventLog) =
      RealtimeOpsEventDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        topic = entity.topic,
        payload = entity.payload,
        status = entity.status,
        publishedAt = entity.publishedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RealtimeOpsEventRequest(
  val topic: String? = null,
  val payload: String? = null,
  val status: String? = null,
)
