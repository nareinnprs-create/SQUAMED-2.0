package com.squamed.core.icuops.api

import com.squamed.core.icuops.domain.IcuOpsCodeBlueEvent
import com.squamed.core.icuops.domain.IcuOpsDeviceTelemetry
import com.squamed.core.icuops.domain.IcuOpsHduFlowSheet
import com.squamed.core.icuops.domain.IcuOpsInfusionPump
import com.squamed.core.icuops.domain.IcuOpsNewsMewsScore
import com.squamed.core.icuops.domain.IcuOpsTeleIcuConsult
import com.squamed.core.icuops.domain.IcuOpsVentWeaning
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class FlowSheetDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val admissionId: UUID?,
  val shift: String?,
  val gcs: Int?,
  val mapMmhg: Int?,
  val urineMl: Int?,
  val fluidBalanceMl: Int?,
  val notes: String?,
  val status: String,
  val recordedBy: UUID?,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: IcuOpsHduFlowSheet) =
      FlowSheetDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        admissionId = entity.admissionId,
        shift = entity.shift,
        gcs = entity.gcs,
        mapMmhg = entity.mapMmhg,
        urineMl = entity.urineMl,
        fluidBalanceMl = entity.fluidBalanceMl,
        notes = entity.notes,
        status = entity.status,
        recordedBy = entity.recordedBy,
        recordedAt = entity.recordedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FlowSheetRequest(
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val shift: String? = null,
  val gcs: Int? = null,
  val mapMmhg: Int? = null,
  val urineMl: Int? = null,
  val fluidBalanceMl: Int? = null,
  val notes: String? = null,
  val recordedBy: UUID? = null,
)

data class FlowSheetStatusRequest(
  val status: String? = null,
  val notes: String? = null,
)

data class VentWeaningDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val mode: String,
  val fio2Pct: Int?,
  val peepCmh2o: Int?,
  val tidalVolumeMl: Int?,
  val rsbi: BigDecimal?,
  val weaningReadiness: String,
  val status: String,
  val assessedBy: UUID?,
  val assessedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: IcuOpsVentWeaning) =
      VentWeaningDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        mode = entity.mode,
        fio2Pct = entity.fio2Pct,
        peepCmh2o = entity.peepCmh2o,
        tidalVolumeMl = entity.tidalVolumeMl,
        rsbi = entity.rsbi,
        weaningReadiness = entity.weaningReadiness,
        status = entity.status,
        assessedBy = entity.assessedBy,
        assessedAt = entity.assessedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class VentWeaningRequest(
  val patientId: UUID? = null,
  val mode: String? = null,
  val fio2Pct: Int? = null,
  val peepCmh2o: Int? = null,
  val tidalVolumeMl: Int? = null,
  val rsbi: BigDecimal? = null,
  val weaningReadiness: String? = null,
  val assessedBy: UUID? = null,
)

data class VentWeaningStatusRequest(
  val status: String? = null,
)

data class InfusionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val drugName: String,
  val rateMlHr: BigDecimal,
  val dose: String?,
  val pumpCode: String?,
  val status: String,
  val startedAt: Instant?,
  val stoppedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: IcuOpsInfusionPump) =
      InfusionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        drugName = entity.drugName,
        rateMlHr = entity.rateMlHr,
        dose = entity.dose,
        pumpCode = entity.pumpCode,
        status = entity.status,
        startedAt = entity.startedAt,
        stoppedAt = entity.stoppedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InfusionRequest(
  val patientId: UUID? = null,
  val drugName: String? = null,
  val rateMlHr: BigDecimal? = null,
  val dose: String? = null,
  val pumpCode: String? = null,
)

data class InfusionStatusRequest(
  val status: String? = null,
  val stoppedAt: Instant? = null,
)

data class NewsScoreDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val score: Int,
  val riskLevel: String,
  val respiration: Int?,
  val spo2: Int?,
  val bpSys: Int?,
  val pulse: Int?,
  val temperature: BigDecimal?,
  val consciousness: String?,
  val escalated: Boolean,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: IcuOpsNewsMewsScore) =
      NewsScoreDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        score = entity.score,
        riskLevel = entity.riskLevel,
        respiration = entity.respiration,
        spo2 = entity.spo2,
        bpSys = entity.bpSys,
        pulse = entity.pulse,
        temperature = entity.temperature,
        consciousness = entity.consciousness,
        escalated = entity.escalated,
        recordedAt = entity.recordedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class NewsScoreRequest(
  val patientId: UUID? = null,
  val score: Int? = null,
  val riskLevel: String? = null,
  val respiration: Int? = null,
  val spo2: Int? = null,
  val bpSys: Int? = null,
  val pulse: Int? = null,
  val temperature: BigDecimal? = null,
  val consciousness: String? = null,
  val recordedAt: Instant? = null,
)

data class NewsEscalateRequest(
  val escalated: Boolean? = null,
  val riskLevel: String? = null,
)

data class CodeBlueDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val location: String,
  val calledAt: Instant?,
  val teamLead: UUID?,
  val outcome: String?,
  val status: String,
  val endedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: IcuOpsCodeBlueEvent) =
      CodeBlueDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        location = entity.location,
        calledAt = entity.calledAt,
        teamLead = entity.teamLead,
        outcome = entity.outcome,
        status = entity.status,
        endedAt = entity.endedAt,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CodeBlueRequest(
  val patientId: UUID? = null,
  val location: String? = null,
  val calledAt: Instant? = null,
  val teamLead: UUID? = null,
  val notes: String? = null,
)

data class CodeBlueStatusRequest(
  val status: String? = null,
  val outcome: String? = null,
  val endedAt: Instant? = null,
  val notes: String? = null,
)

data class TeleIcuDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val requestingHospital: String?,
  val specialistName: String?,
  val reason: String?,
  val status: String,
  val requestedAt: Instant?,
  val respondedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: IcuOpsTeleIcuConsult) =
      TeleIcuDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        requestingHospital = entity.requestingHospital,
        specialistName = entity.specialistName,
        reason = entity.reason,
        status = entity.status,
        requestedAt = entity.requestedAt,
        respondedAt = entity.respondedAt,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TeleIcuRequest(
  val patientId: UUID? = null,
  val requestingHospital: String? = null,
  val specialistName: String? = null,
  val reason: String? = null,
  val notes: String? = null,
)

data class TeleIcuStatusRequest(
  val status: String? = null,
  val specialistName: String? = null,
  val notes: String? = null,
)

data class DeviceTelemetryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val deviceCode: String,
  val deviceType: String,
  val metricName: String,
  val metricValue: BigDecimal,
  val unit: String?,
  val status: String,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: IcuOpsDeviceTelemetry) =
      DeviceTelemetryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        deviceCode = entity.deviceCode,
        deviceType = entity.deviceType,
        metricName = entity.metricName,
        metricValue = entity.metricValue,
        unit = entity.unit,
        status = entity.status,
        recordedAt = entity.recordedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DeviceTelemetryRequest(
  val patientId: UUID? = null,
  val deviceCode: String? = null,
  val deviceType: String? = null,
  val metricName: String? = null,
  val metricValue: BigDecimal? = null,
  val unit: String? = null,
  val recordedAt: Instant? = null,
)

data class DeviceStatusRequest(
  val status: String? = null,
)
