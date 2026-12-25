package com.squamed.core.criticalcare.api

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.criticalcare.domain.CodeBlueEvent
import com.squamed.core.criticalcare.domain.CriticalInfusionRecord
import com.squamed.core.criticalcare.domain.IcuFlowSheet
import com.squamed.core.criticalcare.domain.NewsScore
import com.squamed.core.criticalcare.domain.VentilatorRecord
import java.time.Instant
import java.util.UUID

data class FlowSheetCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val shift: String? = null,
  val recordedAt: Instant? = null,
  val gcs: Int? = null,
  val mapMmhg: Int? = null,
  val heartRate: Int? = null,
  val spo2: Int? = null,
  val respiratoryRate: Int? = null,
  val temperatureC: Double? = null,
  val urineOutputMl: Double? = null,
  val fluidBalanceMl: Double? = null,
  val notes: String? = null,
)

data class FlowSheetView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val admissionId: UUID?,
  val shift: String,
  val recordedAt: Instant,
  val gcs: Int?,
  val mapMmhg: Int?,
  val heartRate: Int?,
  val spo2: Int?,
  val respiratoryRate: Int?,
  val temperatureC: Double?,
  val urineOutputMl: Double?,
  val fluidBalanceMl: Double?,
  val notes: String?,
) {
  companion object {
    fun from(e: IcuFlowSheet) =
      FlowSheetView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.admissionId,
        e.shift,
        e.recordedAt,
        e.gcs,
        e.mapMmhg,
        e.heartRate,
        e.spo2,
        e.respiratoryRate,
        e.temperatureC,
        e.urineOutputMl,
        e.fluidBalanceMl,
        e.notes,
      )
  }
}

data class VentilatorCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val mode: String? = null,
  val fio2Pct: Double? = null,
  val peepCmh2o: Double? = null,
  val tidalVolumeMl: Int? = null,
  val respiratoryRate: Int? = null,
  val plateauPressure: Double? = null,
  val spo2: Int? = null,
  val recordedAt: Instant? = null,
  val notes: String? = null,
)

data class VentilatorView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val admissionId: UUID?,
  val mode: String,
  val fio2Pct: Double?,
  val peepCmh2o: Double?,
  val tidalVolumeMl: Int?,
  val respiratoryRate: Int?,
  val plateauPressure: Double?,
  val spo2: Int?,
  val recordedAt: Instant,
  val notes: String?,
) {
  companion object {
    fun from(e: VentilatorRecord) =
      VentilatorView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.admissionId,
        e.mode,
        e.fio2Pct,
        e.peepCmh2o,
        e.tidalVolumeMl,
        e.respiratoryRate,
        e.plateauPressure,
        e.spo2,
        e.recordedAt,
        e.notes,
      )
  }
}

data class InfusionCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val drugName: String? = null,
  val dose: String? = null,
  val unit: String? = null,
  val rateMlHr: Double? = null,
  val startTime: Instant? = null,
  val notes: String? = null,
)

data class InfusionStatusDto(
  val status: String? = null,
  val endTime: Instant? = null,
)

data class InfusionView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val drugName: String,
  val dose: String?,
  val unit: String?,
  val rateMlHr: Double?,
  val startTime: Instant,
  val endTime: Instant?,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: CriticalInfusionRecord) =
      InfusionView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.drugName,
        e.dose,
        e.unit,
        e.rateMlHr,
        e.startTime,
        e.endTime,
        e.status,
        e.notes,
      )
  }
}

data class NewsCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val score: Int? = null,
  val riskLevel: String? = null,
  val triggers: JsonNode? = null,
  val recordedAt: Instant? = null,
  val notes: String? = null,
)

data class NewsView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val admissionId: UUID?,
  val score: Int,
  val riskLevel: String,
  val triggers: JsonNode,
  val recordedAt: Instant,
  val acknowledged: Boolean,
  val acknowledgedBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: NewsScore) =
      NewsView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.admissionId,
        e.score,
        e.riskLevel,
        e.triggers,
        e.recordedAt,
        e.acknowledged,
        e.acknowledgedBy,
        e.notes,
      )
  }
}

data class CodeBlueCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val location: String? = null,
  val calledAt: Instant? = null,
  val arrivedAt: Instant? = null,
  val teamLead: String? = null,
  val notes: String? = null,
)

data class CodeBlueUpdateDto(
  val outcome: String? = null,
  val arrivedAt: Instant? = null,
  val roscAt: Instant? = null,
  val notes: String? = null,
)

data class CodeBlueView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID?,
  val location: String,
  val calledAt: Instant,
  val arrivedAt: Instant?,
  val roscAt: Instant?,
  val outcome: String,
  val teamLead: String?,
  val notes: String?,
) {
  companion object {
    fun from(e: CodeBlueEvent) =
      CodeBlueView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.location,
        e.calledAt,
        e.arrivedAt,
        e.roscAt,
        e.outcome,
        e.teamLead,
        e.notes,
      )
  }
}

data class CriticalCareSummaryView(
  val flowsheetsToday: Long,
  val highNewsOpen: Long,
  val runningInfusions: Long,
  val codeBlueEventsToday: Long,
  val ventilatorRecordsToday: Long,
)
