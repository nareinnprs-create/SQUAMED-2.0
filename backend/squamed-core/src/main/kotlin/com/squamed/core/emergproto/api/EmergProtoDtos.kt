package com.squamed.core.emergproto.api

import com.squamed.core.emergproto.domain.EmergProtoAntivenomRecord
import com.squamed.core.emergproto.domain.EmergProtoCase
import com.squamed.core.emergproto.domain.EmergProtoDisasterActivation
import com.squamed.core.emergproto.domain.EmergProtoMlcRecord
import com.squamed.core.emergproto.domain.EmergProtoObservationChart
import com.squamed.core.emergproto.domain.EmergProtoStepLog
import com.squamed.core.emergproto.domain.EmergProtoTriageRecord
import java.time.Instant
import java.util.UUID

data class EmergProtoCaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val protocolCode: String,
  val severity: String?,
  val status: String,
  val startedAt: Instant?,
  val closedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EmergProtoCase) =
      EmergProtoCaseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        protocolCode = entity.protocolCode,
        severity = entity.severity,
        status = entity.status,
        startedAt = entity.startedAt,
        closedAt = entity.closedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EmergProtoCaseRequest(
  val patientId: UUID? = null,
  val protocolCode: String? = null,
  val severity: String? = null,
  val startedAt: Instant? = null,
)

data class EmergProtoCaseStatusRequest(
  val status: String? = null,
  val severity: String? = null,
)

data class EmergProtoStepDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val protocolCaseId: UUID?,
  val stepCode: String,
  val stepName: String,
  val status: String,
  val performedBy: UUID?,
  val performedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EmergProtoStepLog) =
      EmergProtoStepDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        protocolCaseId = entity.protocolCaseId,
        stepCode = entity.stepCode,
        stepName = entity.stepName,
        status = entity.status,
        performedBy = entity.performedBy,
        performedAt = entity.performedAt,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EmergProtoStepRequest(
  val protocolCaseId: UUID? = null,
  val stepCode: String? = null,
  val stepName: String? = null,
  val performedBy: UUID? = null,
  val notes: String? = null,
)

data class EmergProtoStepStatusRequest(
  val status: String? = null,
  val performedBy: UUID? = null,
  val notes: String? = null,
)

data class EmergProtoAntivenomDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val protocolCaseId: UUID?,
  val patientId: UUID?,
  val productType: String,
  val dose: String?,
  val batchNo: String?,
  val administeredBy: UUID?,
  val administeredAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EmergProtoAntivenomRecord) =
      EmergProtoAntivenomDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        protocolCaseId = entity.protocolCaseId,
        patientId = entity.patientId,
        productType = entity.productType,
        dose = entity.dose,
        batchNo = entity.batchNo,
        administeredBy = entity.administeredBy,
        administeredAt = entity.administeredAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EmergProtoAntivenomRequest(
  val protocolCaseId: UUID? = null,
  val patientId: UUID? = null,
  val productType: String? = null,
  val dose: String? = null,
  val batchNo: String? = null,
  val administeredBy: UUID? = null,
  val administeredAt: Instant? = null,
)

data class EmergProtoAntivenomStatusRequest(
  val status: String? = null,
)

data class EmergProtoTriageDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val esiLevel: Int,
  val chiefComplaint: String?,
  val status: String,
  val triagedBy: UUID?,
  val triagedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EmergProtoTriageRecord) =
      EmergProtoTriageDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        esiLevel = entity.esiLevel,
        chiefComplaint = entity.chiefComplaint,
        status = entity.status,
        triagedBy = entity.triagedBy,
        triagedAt = entity.triagedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EmergProtoTriageRequest(
  val patientId: UUID? = null,
  val esiLevel: Int? = null,
  val chiefComplaint: String? = null,
  val triagedBy: UUID? = null,
  val triagedAt: Instant? = null,
)

data class EmergProtoTriageStatusRequest(
  val status: String? = null,
)

data class EmergProtoObservationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val protocolCaseId: UUID?,
  val vitalsSummary: String?,
  val gcs: Int?,
  val status: String,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EmergProtoObservationChart) =
      EmergProtoObservationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        protocolCaseId = entity.protocolCaseId,
        vitalsSummary = entity.vitalsSummary,
        gcs = entity.gcs,
        status = entity.status,
        recordedAt = entity.recordedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EmergProtoObservationRequest(
  val patientId: UUID? = null,
  val protocolCaseId: UUID? = null,
  val vitalsSummary: String? = null,
  val gcs: Int? = null,
  val recordedAt: Instant? = null,
)

data class EmergProtoObservationStatusRequest(
  val status: String? = null,
  val gcs: Int? = null,
  val vitalsSummary: String? = null,
)

data class EmergProtoDisasterDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val activationCode: String,
  val incidentType: String,
  val declaredBy: UUID?,
  val declaredAt: Instant?,
  val status: String,
  val deactivatedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EmergProtoDisasterActivation) =
      EmergProtoDisasterDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        activationCode = entity.activationCode,
        incidentType = entity.incidentType,
        declaredBy = entity.declaredBy,
        declaredAt = entity.declaredAt,
        status = entity.status,
        deactivatedAt = entity.deactivatedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EmergProtoDisasterRequest(
  val activationCode: String? = null,
  val incidentType: String? = null,
  val declaredBy: UUID? = null,
  val declaredAt: Instant? = null,
)

data class EmergProtoDisasterStatusRequest(
  val status: String? = null,
)

data class EmergProtoMlcDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val mlcNo: String,
  val policeStation: String?,
  val firNo: String?,
  val injuryType: String?,
  val status: String,
  val reportedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EmergProtoMlcRecord) =
      EmergProtoMlcDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        mlcNo = entity.mlcNo,
        policeStation = entity.policeStation,
        firNo = entity.firNo,
        injuryType = entity.injuryType,
        status = entity.status,
        reportedAt = entity.reportedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EmergProtoMlcRequest(
  val patientId: UUID? = null,
  val mlcNo: String? = null,
  val policeStation: String? = null,
  val firNo: String? = null,
  val injuryType: String? = null,
  val reportedAt: Instant? = null,
)

data class EmergProtoMlcStatusRequest(
  val status: String? = null,
  val policeStation: String? = null,
  val firNo: String? = null,
  val reportedAt: Instant? = null,
)
