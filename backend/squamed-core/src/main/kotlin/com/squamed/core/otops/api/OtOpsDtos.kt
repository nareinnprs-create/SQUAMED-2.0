package com.squamed.core.otops.api

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.otops.domain.OrImplantUse
import com.squamed.core.otops.domain.OtAnesthesiaRecord
import com.squamed.core.otops.domain.OtCssdCycle
import com.squamed.core.otops.domain.OtPreopChecklist
import com.squamed.core.otops.domain.OtRecoveryRecord
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class PreopChecklistCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val surgeryId: UUID? = null,
  val checklistItems: JsonNode? = null,
  val notes: String? = null,
)

data class PreopChecklistCompleteDto(
  val notes: String? = null,
)

data class PreopChecklistView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val surgeryId: UUID?,
  val checklistItems: JsonNode,
  val status: String,
  val completedBy: UUID?,
  val completedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: OtPreopChecklist) =
      PreopChecklistView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.surgeryId,
        e.checklistItems,
        e.status,
        e.completedBy,
        e.completedAt,
        e.notes,
      )
  }
}

data class AnesthesiaCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val surgeryId: UUID? = null,
  val anesthesiaType: String? = null,
  val asaGrade: String? = null,
  val preopHr: Int? = null,
  val preopBpSys: Int? = null,
  val preopBpDia: Int? = null,
  val inductionAgents: JsonNode? = null,
  val airway: String? = null,
  val intraopEvents: JsonNode? = null,
  val estimatedBloodLossMl: Int? = null,
  val fluidsMl: Int? = null,
  val urineOutputMl: Int? = null,
  val startedAt: Instant? = null,
  val notes: String? = null,
)

data class AnesthesiaStatusDto(
  val status: String? = null,
  val completedAt: Instant? = null,
  val notes: String? = null,
)

data class AnesthesiaView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val surgeryId: UUID?,
  val anesthesiaType: String,
  val asaGrade: String?,
  val preopHr: Int?,
  val preopBpSys: Int?,
  val preopBpDia: Int?,
  val inductionAgents: JsonNode,
  val airway: String?,
  val intraopEvents: JsonNode,
  val estimatedBloodLossMl: Int?,
  val fluidsMl: Int?,
  val urineOutputMl: Int?,
  val status: String,
  val startedAt: Instant,
  val completedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: OtAnesthesiaRecord) =
      AnesthesiaView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.surgeryId,
        e.anesthesiaType,
        e.asaGrade,
        e.preopHr,
        e.preopBpSys,
        e.preopBpDia,
        e.inductionAgents,
        e.airway,
        e.intraopEvents,
        e.estimatedBloodLossMl,
        e.fluidsMl,
        e.urineOutputMl,
        e.status,
        e.startedAt,
        e.completedAt,
        e.notes,
      )
  }
}

data class ImplantCreateDto(
  val hospitalId: UUID? = null,
  val surgeryId: UUID? = null,
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val itemCode: String? = null,
  val itemName: String? = null,
  val batchNumber: String? = null,
  val serialNumber: String? = null,
  val quantity: Int? = null,
  val unitPriceInr: BigDecimal? = null,
  val gstRate: BigDecimal? = null,
  val usedAt: Instant? = null,
  val notes: String? = null,
)

data class ImplantView(
  val id: UUID?,
  val hospitalId: UUID,
  val surgeryId: UUID?,
  val patientId: UUID,
  val encounterId: UUID?,
  val itemCode: String?,
  val itemName: String,
  val batchNumber: String?,
  val serialNumber: String?,
  val quantity: Int,
  val unitPriceInr: BigDecimal,
  val gstRate: BigDecimal,
  val billed: Boolean,
  val chargeId: UUID?,
  val usedAt: Instant,
  val notes: String?,
) {
  companion object {
    fun from(e: OrImplantUse) =
      ImplantView(
        e.id,
        e.hospitalId,
        e.surgeryId,
        e.patientId,
        e.encounterId,
        e.itemCode,
        e.itemName,
        e.batchNumber,
        e.serialNumber,
        e.quantity,
        e.unitPriceInr,
        e.gstRate,
        e.billed,
        e.chargeId,
        e.usedAt,
        e.notes,
      )
  }
}

data class RecoveryCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val surgeryId: UUID? = null,
  val aldreteScore: Int? = null,
  val bpSystolic: Int? = null,
  val bpDiastolic: Int? = null,
  val heartRate: Int? = null,
  val spo2: Int? = null,
  val painScore: Int? = null,
  val admittedAt: Instant? = null,
  val notes: String? = null,
)

data class RecoveryStatusDto(
  val status: String? = null,
  val dischargedAt: Instant? = null,
  val notes: String? = null,
)

data class RecoveryView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val surgeryId: UUID?,
  val aldreteScore: Int?,
  val bpSystolic: Int?,
  val bpDiastolic: Int?,
  val heartRate: Int?,
  val spo2: Int?,
  val painScore: Int?,
  val status: String,
  val admittedAt: Instant,
  val dischargedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: OtRecoveryRecord) =
      RecoveryView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.surgeryId,
        e.aldreteScore,
        e.bpSystolic,
        e.bpDiastolic,
        e.heartRate,
        e.spo2,
        e.painScore,
        e.status,
        e.admittedAt,
        e.dischargedAt,
        e.notes,
      )
  }
}

data class CssdCreateDto(
  val hospitalId: UUID? = null,
  val cycleNumber: String? = null,
  val loadType: String? = null,
  val items: JsonNode? = null,
  val sterilizer: String? = null,
  val cycleStartedAt: Instant? = null,
  val biologicalIndicator: String? = null,
  val notes: String? = null,
)

data class CssdStatusDto(
  val status: String? = null,
  val biologicalIndicator: String? = null,
  val releasedBy: UUID? = null,
  val notes: String? = null,
)

data class CssdView(
  val id: UUID?,
  val hospitalId: UUID,
  val cycleNumber: String,
  val loadType: String,
  val items: JsonNode,
  val sterilizer: String?,
  val cycleStartedAt: Instant,
  val cycleCompletedAt: Instant?,
  val biologicalIndicator: String,
  val status: String,
  val releasedBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: OtCssdCycle) =
      CssdView(
        e.id,
        e.hospitalId,
        e.cycleNumber,
        e.loadType,
        e.items,
        e.sterilizer,
        e.cycleStartedAt,
        e.cycleCompletedAt,
        e.biologicalIndicator,
        e.status,
        e.releasedBy,
        e.notes,
      )
  }
}

data class OtOpsSummaryView(
  val pendingPreopChecklists: Long,
  val anesthesiaInProgress: Long,
  val unbilledImplants: Long,
  val inRecovery: Long,
  val cssdInProgress: Long,
  val cssdQuarantined: Long,
)
