package com.squamed.core.edflow.api

import com.squamed.core.edflow.domain.EdFlowAssessment
import com.squamed.core.edflow.domain.EdFlowBoardEntry
import com.squamed.core.edflow.domain.EdFlowCrashCartItem
import com.squamed.core.edflow.domain.EdFlowDispositionAction
import com.squamed.core.edflow.domain.EdFlowEmsHandover
import com.squamed.core.edflow.domain.EdFlowMlcDetail
import com.squamed.core.edflow.domain.EdFlowOrder
import java.time.Instant
import java.util.UUID

data class EdFlowBoardEntryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val patientName: String?,
  val triageColor: String,
  val cubicleOrBed: String?,
  val doctorId: UUID?,
  val nurseId: UUID?,
  val status: String,
  val arrivedAt: Instant,
  val dispositionAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EdFlowBoardEntry) =
      EdFlowBoardEntryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        patientName = entity.patientName,
        triageColor = entity.triageColor,
        cubicleOrBed = entity.cubicleOrBed,
        doctorId = entity.doctorId,
        nurseId = entity.nurseId,
        status = entity.status,
        arrivedAt = entity.arrivedAt,
        dispositionAt = entity.dispositionAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EdFlowBoardRequest(
  val patientId: UUID? = null,
  val patientName: String? = null,
  val triageColor: String? = null,
  val cubicleOrBed: String? = null,
  val doctorId: UUID? = null,
  val nurseId: UUID? = null,
  val status: String? = null,
)

data class EdFlowBoardStatusRequest(
  val status: String? = null,
  val triageColor: String? = null,
  val cubicleOrBed: String? = null,
  val doctorId: UUID? = null,
  val nurseId: UUID? = null,
)

data class EdFlowAssessmentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val entryId: UUID?,
  val patientId: UUID?,
  val chiefComplaint: String?,
  val vitalsJson: String?,
  val esiLevel: Int?,
  val status: String,
  val assessedBy: UUID?,
  val assessedAt: Instant,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EdFlowAssessment) =
      EdFlowAssessmentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        entryId = entity.entryId,
        patientId = entity.patientId,
        chiefComplaint = entity.chiefComplaint,
        vitalsJson = entity.vitalsJson,
        esiLevel = entity.esiLevel,
        status = entity.status,
        assessedBy = entity.assessedBy,
        assessedAt = entity.assessedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EdFlowAssessmentRequest(
  val entryId: UUID? = null,
  val patientId: UUID? = null,
  val chiefComplaint: String? = null,
  val vitalsJson: String? = null,
  val esiLevel: Int? = null,
  val assessedBy: UUID? = null,
  val status: String? = null,
)

data class EdFlowAssessmentStatusRequest(
  val status: String? = null,
)

data class EdFlowOrderDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val entryId: UUID?,
  val orderType: String,
  val itemName: String,
  val status: String,
  val orderedAt: Instant,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EdFlowOrder) =
      EdFlowOrderDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        entryId = entity.entryId,
        orderType = entity.orderType,
        itemName = entity.itemName,
        status = entity.status,
        orderedAt = entity.orderedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EdFlowOrderRequest(
  val entryId: UUID? = null,
  val orderType: String? = null,
  val itemName: String? = null,
  val status: String? = null,
)

data class EdFlowOrderStatusRequest(
  val status: String? = null,
)

data class EdFlowDispositionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val entryId: UUID?,
  val patientId: UUID?,
  val disposition: String,
  val destination: String?,
  val status: String,
  val decidedBy: UUID?,
  val decidedAt: Instant,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EdFlowDispositionAction) =
      EdFlowDispositionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        entryId = entity.entryId,
        patientId = entity.patientId,
        disposition = entity.disposition,
        destination = entity.destination,
        status = entity.status,
        decidedBy = entity.decidedBy,
        decidedAt = entity.decidedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EdFlowDispositionRequest(
  val entryId: UUID? = null,
  val patientId: UUID? = null,
  val disposition: String? = null,
  val destination: String? = null,
  val decidedBy: UUID? = null,
  val status: String? = null,
)

data class EdFlowDispositionStatusRequest(
  val status: String? = null,
)

data class EdFlowCrashCartItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val cartCode: String,
  val itemName: String,
  val quantity: Int,
  val status: String,
  val checkedAt: Instant,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EdFlowCrashCartItem) =
      EdFlowCrashCartItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        cartCode = entity.cartCode,
        itemName = entity.itemName,
        quantity = entity.quantity,
        status = entity.status,
        checkedAt = entity.checkedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EdFlowCrashCartRequest(
  val cartCode: String? = null,
  val itemName: String? = null,
  val quantity: Int? = null,
  val status: String? = null,
)

data class EdFlowCrashCartStatusRequest(
  val status: String? = null,
  val quantity: Int? = null,
)

data class EdFlowMlcDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val entryId: UUID?,
  val mlcNo: String,
  val policeStation: String?,
  val firNo: String?,
  val status: String,
  val reportedAt: Instant,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EdFlowMlcDetail) =
      EdFlowMlcDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        entryId = entity.entryId,
        mlcNo = entity.mlcNo,
        policeStation = entity.policeStation,
        firNo = entity.firNo,
        status = entity.status,
        reportedAt = entity.reportedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EdFlowMlcRequest(
  val entryId: UUID? = null,
  val mlcNo: String? = null,
  val policeStation: String? = null,
  val firNo: String? = null,
  val status: String? = null,
)

data class EdFlowMlcStatusRequest(
  val status: String? = null,
)

data class EdFlowEmsHandoverDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val entryId: UUID?,
  val ambulanceCode: String?,
  val prearrivalNotes: String?,
  val status: String,
  val handoverAt: Instant,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EdFlowEmsHandover) =
      EdFlowEmsHandoverDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        entryId = entity.entryId,
        ambulanceCode = entity.ambulanceCode,
        prearrivalNotes = entity.prearrivalNotes,
        status = entity.status,
        handoverAt = entity.handoverAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EdFlowEmsHandoverRequest(
  val entryId: UUID? = null,
  val ambulanceCode: String? = null,
  val prearrivalNotes: String? = null,
  val status: String? = null,
)

data class EdFlowEmsHandoverStatusRequest(
  val status: String? = null,
)
