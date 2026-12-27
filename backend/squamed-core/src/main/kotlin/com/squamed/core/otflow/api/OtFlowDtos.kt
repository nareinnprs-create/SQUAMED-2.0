package com.squamed.core.otflow.api

import com.squamed.core.otflow.domain.OtFlowImplantBilling
import com.squamed.core.otflow.domain.OtFlowPacQueueItem
import com.squamed.core.otflow.domain.OtFlowRecoveryBedLog
import com.squamed.core.otflow.domain.OtFlowTheatreBoardCase
import com.squamed.core.otflow.domain.OtFlowTheatreUtilization
import com.squamed.core.otflow.domain.OtFlowWhoSignoff
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class OtFlowBoardCaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val theatre: String,
  val procedureName: String,
  val surgeonName: String?,
  val anaesthetistName: String?,
  val scheduledStart: Instant,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OtFlowTheatreBoardCase) =
      OtFlowBoardCaseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        theatre = entity.theatre,
        procedureName = entity.procedureName,
        surgeonName = entity.surgeonName,
        anaesthetistName = entity.anaesthetistName,
        scheduledStart = entity.scheduledStart,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OtFlowBoardCaseRequest(
  val patientId: UUID? = null,
  val theatre: String? = null,
  val procedureName: String? = null,
  val surgeonName: String? = null,
  val anaesthetistName: String? = null,
  val scheduledStart: Instant? = null,
)

data class OtFlowBoardStatusRequest(
  val status: String? = null,
)

data class OtFlowPacItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val patientId: UUID?,
  val asaGrade: String?,
  val status: String,
  val assessedBy: UUID?,
  val assessedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OtFlowPacQueueItem) =
      OtFlowPacItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseId = entity.caseId,
        patientId = entity.patientId,
        asaGrade = entity.asaGrade,
        status = entity.status,
        assessedBy = entity.assessedBy,
        assessedAt = entity.assessedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OtFlowPacRequest(
  val caseId: UUID? = null,
  val patientId: UUID? = null,
  val asaGrade: String? = null,
)

data class OtFlowPacStatusRequest(
  val status: String? = null,
  val asaGrade: String? = null,
  val assessedBy: UUID? = null,
)

data class OtFlowWhoSignoffDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val signIn: Boolean,
  val timeOut: Boolean,
  val signOut: Boolean,
  val status: String,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OtFlowWhoSignoff) =
      OtFlowWhoSignoffDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseId = entity.caseId,
        signIn = entity.signIn,
        timeOut = entity.timeOut,
        signOut = entity.signOut,
        status = entity.status,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OtFlowWhoRequest(
  val caseId: UUID? = null,
  val signIn: Boolean? = null,
  val timeOut: Boolean? = null,
  val signOut: Boolean? = null,
)

data class OtFlowWhoStatusRequest(
  val status: String? = null,
  val signIn: Boolean? = null,
  val timeOut: Boolean? = null,
  val signOut: Boolean? = null,
)

data class OtFlowRecoveryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val patientId: UUID?,
  val aldreteScore: Int?,
  val status: String,
  val admittedAt: Instant,
  val dischargedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OtFlowRecoveryBedLog) =
      OtFlowRecoveryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseId = entity.caseId,
        patientId = entity.patientId,
        aldreteScore = entity.aldreteScore,
        status = entity.status,
        admittedAt = entity.admittedAt,
        dischargedAt = entity.dischargedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OtFlowRecoveryRequest(
  val caseId: UUID? = null,
  val patientId: UUID? = null,
  val aldreteScore: Int? = null,
  val admittedAt: Instant? = null,
)

data class OtFlowRecoveryStatusRequest(
  val status: String? = null,
  val aldreteScore: Int? = null,
  val dischargedAt: Instant? = null,
)

data class OtFlowImplantDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val patientId: UUID?,
  val implantCode: String,
  val serialNo: String?,
  val amountInr: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OtFlowImplantBilling) =
      OtFlowImplantDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseId = entity.caseId,
        patientId = entity.patientId,
        implantCode = entity.implantCode,
        serialNo = entity.serialNo,
        amountInr = entity.amountInr,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OtFlowImplantRequest(
  val caseId: UUID? = null,
  val patientId: UUID? = null,
  val implantCode: String? = null,
  val serialNo: String? = null,
  val amountInr: BigDecimal? = null,
)

data class OtFlowImplantStatusRequest(
  val status: String? = null,
)

data class OtFlowUtilizationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val theatre: String,
  val period: String,
  val utilizationPct: BigDecimal,
  val status: String,
  val measuredAt: Instant,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OtFlowTheatreUtilization) =
      OtFlowUtilizationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        theatre = entity.theatre,
        period = entity.period,
        utilizationPct = entity.utilizationPct,
        status = entity.status,
        measuredAt = entity.measuredAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OtFlowUtilizationRequest(
  val theatre: String? = null,
  val period: String? = null,
  val utilizationPct: BigDecimal? = null,
  val measuredAt: Instant? = null,
)
