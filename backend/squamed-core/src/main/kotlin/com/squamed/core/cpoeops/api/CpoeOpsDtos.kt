package com.squamed.core.cpoeops.api

import com.squamed.core.cpoeops.domain.CpoeBcmaScan
import com.squamed.core.cpoeops.domain.CpoeCriticalResultAck
import com.squamed.core.cpoeops.domain.CpoeEmarAdministration
import com.squamed.core.cpoeops.domain.CpoeOrder
import com.squamed.core.cpoeops.domain.CpoeOrderSet
import com.squamed.core.cpoeops.domain.CpoeOrderSetItem
import java.time.Instant
import java.util.UUID

data class CpoeOrderSetDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val code: String,
  val name: String,
  val specialty: String?,
  val description: String?,
  val active: Boolean,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: CpoeOrderSet) =
      CpoeOrderSetDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        code = entity.code,
        name = entity.name,
        specialty = entity.specialty,
        description = entity.description,
        active = entity.active,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CpoeOrderSetRequest(
  val code: String? = null,
  val name: String? = null,
  val specialty: String? = null,
  val description: String? = null,
  val active: Boolean? = null,
)

data class CpoeOrderSetItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val orderSetId: UUID,
  val orderType: String,
  val itemName: String,
  val dose: String?,
  val route: String?,
  val frequency: String?,
  val durationDays: Int?,
  val instructions: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: CpoeOrderSetItem) =
      CpoeOrderSetItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        orderSetId = entity.orderSetId,
        orderType = entity.orderType,
        itemName = entity.itemName,
        dose = entity.dose,
        route = entity.route,
        frequency = entity.frequency,
        durationDays = entity.durationDays,
        instructions = entity.instructions,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CpoeOrderSetItemRequest(
  val orderType: String? = null,
  val itemName: String? = null,
  val dose: String? = null,
  val route: String? = null,
  val frequency: String? = null,
  val durationDays: Int? = null,
  val instructions: String? = null,
)

data class CpoeOrderDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val encounterId: UUID?,
  val orderSetId: UUID?,
  val orderType: String,
  val itemName: String,
  val dose: String?,
  val route: String?,
  val frequency: String?,
  val priority: String,
  val status: String,
  val allergyChecked: Boolean,
  val renalChecked: Boolean,
  val paediatricChecked: Boolean,
  val overrideReason: String?,
  val orderedBy: UUID?,
  val orderedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: CpoeOrder) =
      CpoeOrderDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        encounterId = entity.encounterId,
        orderSetId = entity.orderSetId,
        orderType = entity.orderType,
        itemName = entity.itemName,
        dose = entity.dose,
        route = entity.route,
        frequency = entity.frequency,
        priority = entity.priority,
        status = entity.status,
        allergyChecked = entity.allergyChecked,
        renalChecked = entity.renalChecked,
        paediatricChecked = entity.paediatricChecked,
        overrideReason = entity.overrideReason,
        orderedBy = entity.orderedBy,
        orderedAt = entity.orderedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CpoeOrderRequest(
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val orderSetId: UUID? = null,
  val orderType: String? = null,
  val itemName: String? = null,
  val dose: String? = null,
  val route: String? = null,
  val frequency: String? = null,
  val priority: String? = null,
  val allergyChecked: Boolean? = null,
  val renalChecked: Boolean? = null,
  val paediatricChecked: Boolean? = null,
  val overrideReason: String? = null,
  val orderedBy: UUID? = null,
)

data class CpoeOrderStatusRequest(
  val status: String? = null,
)

data class CpoeEmarDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val cpoeOrderId: UUID,
  val patientId: UUID,
  val administeredBy: UUID?,
  val administeredAt: Instant?,
  val dose: String?,
  val route: String?,
  val status: String,
  val barcodeVerified: Boolean,
  val witnessId: UUID?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: CpoeEmarAdministration) =
      CpoeEmarDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        cpoeOrderId = entity.cpoeOrderId,
        patientId = entity.patientId,
        administeredBy = entity.administeredBy,
        administeredAt = entity.administeredAt,
        dose = entity.dose,
        route = entity.route,
        status = entity.status,
        barcodeVerified = entity.barcodeVerified,
        witnessId = entity.witnessId,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CpoeEmarRequest(
  val cpoeOrderId: UUID? = null,
  val patientId: UUID? = null,
  val administeredBy: UUID? = null,
  val administeredAt: Instant? = null,
  val dose: String? = null,
  val route: String? = null,
  val witnessId: UUID? = null,
  val notes: String? = null,
)

data class CpoeEmarStatusRequest(
  val status: String? = null,
  val administeredBy: UUID? = null,
  val administeredAt: Instant? = null,
  val witnessId: UUID? = null,
  val notes: String? = null,
)

data class CpoeBcmaScanRequest(
  val patientId: UUID? = null,
  val emarAdministrationId: UUID? = null,
  val wristbandCode: String? = null,
  val drugBarcode: String? = null,
  val scannedBy: UUID? = null,
)

data class CpoeBcmaScanDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val emarAdministrationId: UUID?,
  val wristbandCode: String,
  val drugBarcode: String,
  val result: String,
  val scannedBy: UUID?,
  val scannedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: CpoeBcmaScan) =
      CpoeBcmaScanDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        emarAdministrationId = entity.emarAdministrationId,
        wristbandCode = entity.wristbandCode,
        drugBarcode = entity.drugBarcode,
        result = entity.result,
        scannedBy = entity.scannedBy,
        scannedAt = entity.scannedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CpoeCriticalResultDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val orderType: String,
  val resultSummary: String,
  val criticalValue: String?,
  val status: String,
  val acknowledgedBy: UUID?,
  val acknowledgedAt: Instant?,
  val readBackBy: UUID?,
  val escalatedTo: UUID?,
  val escalatedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: CpoeCriticalResultAck) =
      CpoeCriticalResultDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        orderType = entity.orderType,
        resultSummary = entity.resultSummary,
        criticalValue = entity.criticalValue,
        status = entity.status,
        acknowledgedBy = entity.acknowledgedBy,
        acknowledgedAt = entity.acknowledgedAt,
        readBackBy = entity.readBackBy,
        escalatedTo = entity.escalatedTo,
        escalatedAt = entity.escalatedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CpoeCriticalResultRequest(
  val patientId: UUID? = null,
  val orderType: String? = null,
  val resultSummary: String? = null,
  val criticalValue: String? = null,
)

data class CpoeCriticalAckRequest(
  val acknowledgedBy: UUID? = null,
  val readBackBy: UUID? = null,
)

data class CpoeCriticalEscalateRequest(
  val escalatedTo: UUID? = null,
)
