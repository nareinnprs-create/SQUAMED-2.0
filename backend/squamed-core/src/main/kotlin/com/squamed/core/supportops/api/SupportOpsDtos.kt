package com.squamed.core.supportops.api

import com.squamed.core.supportops.domain.BiomedicalAsset
import com.squamed.core.supportops.domain.BiomedicalWorkOrder
import com.squamed.core.supportops.domain.HousekeepingTask
import com.squamed.core.supportops.domain.KitchenDietOrder
import com.squamed.core.supportops.domain.MortuaryRecord
import com.squamed.core.supportops.domain.TransportRequest
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// ---- biomedical assets ----
data class BiomedicalAssetCreateDto(
  val hospitalId: UUID? = null,
  val assetCode: String? = null,
  val name: String? = null,
  val category: String? = null,
  val manufacturer: String? = null,
  val model: String? = null,
  val serialNumber: String? = null,
  val location: String? = null,
  val status: String? = null,
  val lastPmDate: LocalDate? = null,
  val nextPmDate: LocalDate? = null,
  val amcEnd: LocalDate? = null,
  val notes: String? = null,
)

data class BiomedicalAssetStatusDto(
  val status: String? = null,
  val nextPmDate: LocalDate? = null,
  val notes: String? = null,
)

data class BiomedicalAssetView(
  val id: UUID?,
  val hospitalId: UUID,
  val assetCode: String,
  val name: String,
  val category: String,
  val manufacturer: String?,
  val model: String?,
  val serialNumber: String?,
  val location: String?,
  val status: String,
  val lastPmDate: LocalDate?,
  val nextPmDate: LocalDate?,
  val amcEnd: LocalDate?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: BiomedicalAsset) =
      BiomedicalAssetView(
        e.id,
        e.hospitalId,
        e.assetCode,
        e.name,
        e.category,
        e.manufacturer,
        e.model,
        e.serialNumber,
        e.location,
        e.status,
        e.lastPmDate,
        e.nextPmDate,
        e.amcEnd,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

// ---- work orders ----
data class BiomedicalWorkOrderCreateDto(
  val hospitalId: UUID? = null,
  val assetId: UUID? = null,
  val assetName: String? = null,
  val issueType: String? = null,
  val priority: String? = null,
  val assignedTo: UUID? = null,
  val reportedBy: UUID? = null,
  val notes: String? = null,
)

data class BiomedicalWorkOrderStatusDto(
  val status: String? = null,
  val assignedTo: UUID? = null,
  val resolvedAt: Instant? = null,
  val downtimeMinutes: Int? = null,
  val resolutionNotes: String? = null,
)

data class BiomedicalWorkOrderView(
  val id: UUID?,
  val hospitalId: UUID,
  val assetId: UUID?,
  val assetName: String,
  val issueType: String,
  val priority: String,
  val status: String,
  val reportedBy: UUID?,
  val assignedTo: UUID?,
  val reportedAt: Instant?,
  val resolvedAt: Instant?,
  val downtimeMinutes: Int?,
  val resolutionNotes: String?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: BiomedicalWorkOrder) =
      BiomedicalWorkOrderView(
        e.id,
        e.hospitalId,
        e.assetId,
        e.assetName,
        e.issueType,
        e.priority,
        e.status,
        e.reportedBy,
        e.assignedTo,
        e.reportedAt,
        e.resolvedAt,
        e.downtimeMinutes,
        e.resolutionNotes,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

// ---- housekeeping ----
data class HousekeepingTaskCreateDto(
  val hospitalId: UUID? = null,
  val area: String? = null,
  val taskType: String? = null,
  val priority: String? = null,
  val assignedTo: UUID? = null,
  val scheduledAt: Instant? = null,
  val notes: String? = null,
)

data class HousekeepingTaskStatusDto(
  val status: String? = null,
  val assignedTo: UUID? = null,
  val completedAt: Instant? = null,
)

data class HousekeepingTaskView(
  val id: UUID?,
  val hospitalId: UUID,
  val area: String,
  val taskType: String,
  val priority: String,
  val status: String,
  val assignedTo: UUID?,
  val scheduledAt: Instant?,
  val completedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: HousekeepingTask) =
      HousekeepingTaskView(
        e.id,
        e.hospitalId,
        e.area,
        e.taskType,
        e.priority,
        e.status,
        e.assignedTo,
        e.scheduledAt,
        e.completedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

// ---- transport ----
data class TransportRequestCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val requestType: String? = null,
  val fromLocation: String? = null,
  val toLocation: String? = null,
  val priority: String? = null,
  val notes: String? = null,
)

data class TransportRequestStatusDto(
  val status: String? = null,
  val assignedTo: UUID? = null,
  val completedAt: Instant? = null,
)

data class TransportRequestView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID?,
  val requestType: String,
  val fromLocation: String,
  val toLocation: String,
  val priority: String,
  val status: String,
  val requestedAt: Instant?,
  val completedAt: Instant?,
  val assignedTo: UUID?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: TransportRequest) =
      TransportRequestView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.requestType,
        e.fromLocation,
        e.toLocation,
        e.priority,
        e.status,
        e.requestedAt,
        e.completedAt,
        e.assignedTo,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

// ---- mortuary ----
data class MortuaryRecordCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val bodyTag: String? = null,
  val receivedAt: Instant? = null,
  val causeOfDeath: String? = null,
  val policeCase: Boolean? = null,
  val mlcNumber: String? = null,
  val notes: String? = null,
)

data class MortuaryRecordStatusDto(
  val status: String? = null,
  val releasedAt: Instant? = null,
  val notes: String? = null,
)

data class MortuaryRecordView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID?,
  val bodyTag: String,
  val receivedAt: Instant?,
  val releasedAt: Instant?,
  val causeOfDeath: String?,
  val policeCase: Boolean,
  val mlcNumber: String?,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MortuaryRecord) =
      MortuaryRecordView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.bodyTag,
        e.receivedAt,
        e.releasedAt,
        e.causeOfDeath,
        e.policeCase,
        e.mlcNumber,
        e.status,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

// ---- kitchen diet orders ----
data class KitchenDietOrderCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val dietType: String? = null,
  val allergies: String? = null,
  val notes: String? = null,
)

data class KitchenDietOrderStatusDto(
  val status: String? = null,
  val deliveredAt: Instant? = null,
)

data class KitchenDietOrderView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val dietType: String,
  val allergies: String?,
  val status: String,
  val orderedAt: Instant?,
  val deliveredAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: KitchenDietOrder) =
      KitchenDietOrderView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.dietType,
        e.allergies,
        e.status,
        e.orderedAt,
        e.deliveredAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class SupportOpsSummaryView(
  val assetsDown: Long,
  val calibrationDue: Long,
  val openWorkOrders: Long,
  val housekeepingOpen: Long,
  val transportPending: Long,
  val mortuaryBodiesIn: Long,
  val dietOrdersPending: Long,
)
