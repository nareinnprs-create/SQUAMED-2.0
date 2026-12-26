package com.squamed.core.facilitiesops.api

import com.squamed.core.facilitiesops.domain.FacilitiesCallCentreLog
import com.squamed.core.facilitiesops.domain.FacilitiesEngineeringWorkOrder
import com.squamed.core.facilitiesops.domain.FacilitiesFireSafetyDrill
import com.squamed.core.facilitiesops.domain.FacilitiesGatePass
import com.squamed.core.facilitiesops.domain.FacilitiesHelpdeskTicket
import com.squamed.core.facilitiesops.domain.FacilitiesLaundryBatch
import com.squamed.core.facilitiesops.domain.FacilitiesMedicalGasCheck
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class LaundryBatchDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val batchNo: String,
  val linenType: String,
  val soiledCount: Int,
  val cleanCount: Int,
  val status: String,
  val receivedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FacilitiesLaundryBatch) =
      LaundryBatchDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        batchNo = entity.batchNo,
        linenType = entity.linenType,
        soiledCount = entity.soiledCount,
        cleanCount = entity.cleanCount,
        status = entity.status,
        receivedAt = entity.receivedAt,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LaundryBatchRequest(
  val batchNo: String? = null,
  val linenType: String? = null,
  val soiledCount: Int? = null,
  val cleanCount: Int? = null,
  val status: String? = null,
  val receivedAt: Instant? = null,
)

data class LaundryStatusRequest(
  val status: String? = null,
  val cleanCount: Int? = null,
  val completedAt: Instant? = null,
)

data class EngineeringWorkOrderDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val assetOrArea: String,
  val category: String,
  val issue: String,
  val priority: String,
  val status: String,
  val assignedTo: UUID?,
  val resolvedAt: Instant?,
  val downtimeMinutes: Int?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FacilitiesEngineeringWorkOrder) =
      EngineeringWorkOrderDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        assetOrArea = entity.assetOrArea,
        category = entity.category,
        issue = entity.issue,
        priority = entity.priority,
        status = entity.status,
        assignedTo = entity.assignedTo,
        resolvedAt = entity.resolvedAt,
        downtimeMinutes = entity.downtimeMinutes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EngineeringWorkOrderRequest(
  val assetOrArea: String? = null,
  val category: String? = null,
  val issue: String? = null,
  val priority: String? = null,
  val assignedTo: UUID? = null,
  val downtimeMinutes: Int? = null,
)

data class EngineeringStatusRequest(
  val status: String? = null,
  val assignedTo: UUID? = null,
  val resolvedAt: Instant? = null,
  val downtimeMinutes: Int? = null,
)

data class MedicalGasCheckDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val location: String,
  val gasType: String,
  val pressureBar: BigDecimal,
  val checkedBy: UUID?,
  val checkedAt: Instant?,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FacilitiesMedicalGasCheck) =
      MedicalGasCheckDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        location = entity.location,
        gasType = entity.gasType,
        pressureBar = entity.pressureBar,
        checkedBy = entity.checkedBy,
        checkedAt = entity.checkedAt,
        status = entity.status,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MedicalGasCheckRequest(
  val location: String? = null,
  val gasType: String? = null,
  val pressureBar: BigDecimal? = null,
  val checkedBy: UUID? = null,
  val checkedAt: Instant? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class MedicalGasStatusRequest(
  val status: String? = null,
  val pressureBar: BigDecimal? = null,
  val notes: String? = null,
)

data class FireSafetyDrillDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val drillDate: LocalDate,
  val conductedBy: String?,
  val evacuationTimeSec: Int?,
  val participants: Int?,
  val status: String,
  val findings: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FacilitiesFireSafetyDrill) =
      FireSafetyDrillDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        drillDate = entity.drillDate,
        conductedBy = entity.conductedBy,
        evacuationTimeSec = entity.evacuationTimeSec,
        participants = entity.participants,
        status = entity.status,
        findings = entity.findings,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FireSafetyDrillRequest(
  val drillDate: LocalDate? = null,
  val conductedBy: String? = null,
  val evacuationTimeSec: Int? = null,
  val participants: Int? = null,
  val status: String? = null,
  val findings: String? = null,
)

data class FireDrillStatusRequest(
  val status: String? = null,
  val findings: String? = null,
)

data class GatePassDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val passType: String,
  val passNo: String,
  val personName: String,
  val purpose: String?,
  val validFrom: Instant?,
  val validUntil: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FacilitiesGatePass) =
      GatePassDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        passType = entity.passType,
        passNo = entity.passNo,
        personName = entity.personName,
        purpose = entity.purpose,
        validFrom = entity.validFrom,
        validUntil = entity.validUntil,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class GatePassRequest(
  val passType: String? = null,
  val passNo: String? = null,
  val personName: String? = null,
  val purpose: String? = null,
  val validFrom: Instant? = null,
  val validUntil: Instant? = null,
  val status: String? = null,
)

data class GatePassStatusRequest(
  val status: String? = null,
  val validUntil: Instant? = null,
)

data class HelpdeskTicketDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val category: String,
  val title: String,
  val description: String?,
  val priority: String,
  val status: String,
  val raisedBy: UUID?,
  val assignedTo: UUID?,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FacilitiesHelpdeskTicket) =
      HelpdeskTicketDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        category = entity.category,
        title = entity.title,
        description = entity.description,
        priority = entity.priority,
        status = entity.status,
        raisedBy = entity.raisedBy,
        assignedTo = entity.assignedTo,
        resolvedAt = entity.resolvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HelpdeskTicketRequest(
  val category: String? = null,
  val title: String? = null,
  val description: String? = null,
  val priority: String? = null,
  val raisedBy: UUID? = null,
)

data class HelpdeskStatusRequest(
  val status: String? = null,
  val assignedTo: UUID? = null,
  val resolvedAt: Instant? = null,
)

data class CallCentreLogDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val callerPhone: String?,
  val callerName: String?,
  val callType: String,
  val languageCode: String,
  val status: String,
  val agentId: UUID?,
  val loggedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FacilitiesCallCentreLog) =
      CallCentreLogDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        callerPhone = entity.callerPhone,
        callerName = entity.callerName,
        callType = entity.callType,
        languageCode = entity.languageCode,
        status = entity.status,
        agentId = entity.agentId,
        loggedAt = entity.loggedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CallCentreLogRequest(
  val callerPhone: String? = null,
  val callerName: String? = null,
  val callType: String? = null,
  val languageCode: String? = null,
  val agentId: UUID? = null,
  val loggedAt: Instant? = null,
)

data class CallCentreStatusRequest(
  val status: String? = null,
  val agentId: UUID? = null,
)
