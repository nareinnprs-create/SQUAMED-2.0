package com.squamed.core.emergency.api

import com.squamed.core.emergency.domain.Ambulance
import com.squamed.core.emergency.domain.AmbulanceDispatch
import com.squamed.core.emergency.domain.BroughtDeadRecord
import com.squamed.core.emergency.domain.EmergencyActivationWorklist
import com.squamed.core.emergency.domain.EmergencyCashlessAuthorization
import com.squamed.core.emergency.domain.EmergencyDepositWaiver
import com.squamed.core.emergency.domain.EmergencyEquipmentCheck
import com.squamed.core.emergency.domain.EmergencyProtocol
import com.squamed.core.emergency.domain.Emt
import com.squamed.core.emergency.domain.ProtocolApplication
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class MlcFirCopyDto(
  val fileName: String? = null,
  val contentType: String? = null,
  val contentBase64: String? = null,
  val notes: String? = null,
)

data class MlcAgeEstimationDto(
  val ageYears: Int? = null,
  val basis: String? = null,
  val notes: String? = null,
)

data class MlcInjuryReportDto(
  val injuryReport: String? = null,
  val injuryDescription: String? = null,
  val notes: String? = null,
)

data class BroughtDeadCreateDto(
  val hospitalId: UUID? = null,
  val registrationId: UUID? = null,
  val patientId: UUID? = null,
  val recordType: String? = null,
  val broughtByName: String? = null,
  val broughtFrom: String? = null,
  val broughtByPhone: String? = null,
  val declaredAt: Instant? = null,
  val policeCase: Boolean? = null,
  val mlcRecordId: UUID? = null,
  val policeStation: String? = null,
  val policeStationAddress: String? = null,
  val policeOfficerName: String? = null,
  val policeOfficerPhone: String? = null,
  val firNumber: String? = null,
  val causeOfDeath: String? = null,
  val immediateCause: String? = null,
  val antecedentCause: String? = null,
  val manner: String? = null,
  val informant: String? = null,
  val notes: String? = null,
  val notifyMrd: Boolean? = null,
  val fileDeathCertificate: Boolean? = null,
  val arrivalMode: String? = null,
)

data class BroughtDeadMrdUpdateDto(
  val mrdReference: String? = null,
  val mrdStatus: String? = null,
  val notes: String? = null,
)

data class BroughtDeadView(
  val id: UUID?,
  val hospitalId: UUID?,
  val registrationId: UUID?,
  val patientId: UUID?,
  val recordType: String,
  val broughtByName: String?,
  val broughtFrom: String?,
  val broughtByPhone: String?,
  val declaredAt: Instant?,
  val declaredBy: UUID?,
  val policeCase: Boolean,
  val mlcRecordId: UUID?,
  val deathRegisterId: UUID?,
  val deathCertificateNumber: String?,
  val deathCertificateIssuedAt: Instant?,
  val deathCertificateIssuedBy: UUID?,
  val mrdReference: String?,
  val mrdStatus: String,
  val mrdNotifiedAt: Instant?,
  val mrdNotifiedBy: UUID?,
  val causeOfDeath: String?,
  val antecedentCause: String?,
  val manner: String?,
  val informant: String?,
  val notes: String?,
  val status: String,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: BroughtDeadRecord) =
      BroughtDeadView(
        e.id,
        e.hospitalId,
        e.registrationId,
        e.patientId,
        e.recordType,
        e.broughtByName,
        e.broughtFrom,
        e.broughtByPhone,
        e.declaredAt,
        e.declaredBy,
        e.policeCase,
        e.mlcRecordId,
        e.deathRegisterId,
        e.deathCertificateNumber,
        e.deathCertificateIssuedAt,
        e.deathCertificateIssuedBy,
        e.mrdReference,
        e.mrdStatus,
        e.mrdNotifiedAt,
        e.mrdNotifiedBy,
        e.causeOfDeath,
        e.antecedentCause,
        e.manner,
        e.informant,
        e.notes,
        e.status,
        e.createdAt,
      )
  }
}

data class ProtocolView(
  val id: UUID?,
  val hospitalId: UUID?,
  val code: String,
  val name: String,
  val category: String?,
  val summary: String?,
  val steps: String?,
  val linkedOrderSetCode: String?,
  val linkedOrderSetId: UUID?,
  val stockKeywords: String?,
  val isActive: Boolean,
) {
  companion object {
    fun from(
      e: EmergencyProtocol,
      linkedOrderSetId: UUID?,
    ) = ProtocolView(
      e.id,
      e.hospitalId,
      e.code,
      e.name,
      e.category,
      e.summary,
      e.steps,
      e.linkedOrderSetCode,
      linkedOrderSetId,
      e.stockKeywords,
      e.isActive,
    )
  }
}

data class ProtocolApplyDto(
  val registrationId: UUID? = null,
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val applyOrderSet: Boolean? = null,
  val notes: String? = null,
)

data class ProtocolApplicationView(
  val id: UUID?,
  val hospitalId: UUID?,
  val protocolId: UUID?,
  val registrationId: UUID?,
  val patientId: UUID?,
  val encounterId: UUID?,
  val linkedOrderSetId: UUID?,
  val linkedOrderSetCode: String?,
  val ordersPlaced: Int,
  val appliedBy: UUID?,
  val appliedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: ProtocolApplication) =
      ProtocolApplicationView(
        e.id,
        e.hospitalId,
        e.protocolId,
        e.registrationId,
        e.patientId,
        e.encounterId,
        e.linkedOrderSetId,
        e.linkedOrderSetCode,
        e.ordersPlaced,
        e.appliedBy,
        e.appliedAt,
        e.notes,
      )
  }
}

data class StockAlertView(
  val alertKey: String,
  val alertType: String,
  val itemKeyword: String?,
  val stockId: UUID?,
  val drugName: String?,
  val quantityOnHand: Int,
  val reorderLevel: Int,
  val status: String,
  val acknowledgedBy: UUID? = null,
  val acknowledgedAt: Instant? = null,
  val notes: String? = null,
)

data class StockAlertAckDto(
  val alertKey: String? = null,
  val alertType: String? = null,
  val itemKeyword: String? = null,
  val stockId: UUID? = null,
  val drugName: String? = null,
  val quantityOnHand: Int? = null,
  val reorderLevel: Int? = null,
  val notes: String? = null,
)

data class EquipmentCheckCreateDto(
  val hospitalId: UUID? = null,
  val equipmentType: String? = null,
  val equipmentName: String? = null,
  val location: String? = null,
  val status: String? = null,
  val checklistItems: String? = null,
  val findings: String? = null,
  val correctiveAction: String? = null,
  val checkedAt: Instant? = null,
  val nextDueAt: Instant? = null,
)

data class EquipmentCheckView(
  val id: UUID?,
  val hospitalId: UUID?,
  val equipmentType: String,
  val equipmentName: String,
  val location: String?,
  val status: String,
  val checklistItems: String?,
  val findings: String?,
  val correctiveAction: String?,
  val checkedBy: UUID?,
  val checkedAt: Instant?,
  val nextDueAt: Instant?,
  val overdue: Boolean,
) {
  companion object {
    fun from(e: EmergencyEquipmentCheck) =
      EquipmentCheckView(
        e.id,
        e.hospitalId,
        e.equipmentType,
        e.equipmentName,
        e.location,
        e.status,
        e.checklistItems,
        e.findings,
        e.correctiveAction,
        e.checkedBy,
        e.checkedAt,
        e.nextDueAt,
        e.nextDueAt != null && e.nextDueAt!!.isBefore(Instant.now()),
      )
  }
}

data class AmbulanceCreateDto(
  val hospitalId: UUID? = null,
  val vehicleNumber: String? = null,
  val callSign: String? = null,
  val type: String? = null,
  val makeModel: String? = null,
  val capacity: Int? = null,
  val status: String? = null,
  val driverName: String? = null,
  val driverPhone: String? = null,
  val lastLat: Double? = null,
  val lastLng: Double? = null,
  val lastLocationLabel: String? = null,
  val notes: String? = null,
)

data class AmbulanceView(
  val id: UUID?,
  val hospitalId: UUID?,
  val vehicleNumber: String,
  val callSign: String?,
  val type: String,
  val makeModel: String?,
  val capacity: Int?,
  val status: String,
  val driverName: String?,
  val driverPhone: String?,
  val lastLat: Double?,
  val lastLng: Double?,
  val lastLocationLabel: String?,
  val lastLocationAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: Ambulance) =
      AmbulanceView(
        e.id,
        e.hospitalId,
        e.vehicleNumber,
        e.callSign,
        e.type,
        e.makeModel,
        e.capacity,
        e.status,
        e.driverName,
        e.driverPhone,
        e.lastLat,
        e.lastLng,
        e.lastLocationLabel,
        e.lastLocationAt,
        e.notes,
      )
  }
}

data class EmtCreateDto(
  val hospitalId: UUID? = null,
  val fullName: String? = null,
  val role: String? = null,
  val certificationNo: String? = null,
  val certificationExpiry: LocalDate? = null,
  val phone: String? = null,
  val status: String? = null,
  val ambulanceId: UUID? = null,
  val notes: String? = null,
)

data class EmtView(
  val id: UUID?,
  val hospitalId: UUID?,
  val fullName: String,
  val role: String,
  val certificationNo: String?,
  val certificationExpiry: LocalDate?,
  val phone: String?,
  val status: String,
  val ambulanceId: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: Emt) =
      EmtView(
        e.id,
        e.hospitalId,
        e.fullName,
        e.role,
        e.certificationNo,
        e.certificationExpiry,
        e.phone,
        e.status,
        e.ambulanceId,
        e.notes,
      )
  }
}

data class DispatchCreateDto(
  val hospitalId: UUID? = null,
  val dispatchNumber: String? = null,
  val ambulanceId: UUID? = null,
  val emtLeadId: UUID? = null,
  val callType: String? = null,
  val priority: String? = null,
  val patientId: UUID? = null,
  val registrationId: UUID? = null,
  val pickupLocation: String? = null,
  val pickupLat: Double? = null,
  val pickupLng: Double? = null,
  val dropLocation: String? = null,
  val destinationHospital: String? = null,
  val requestSource: String? = null,
  val requesterName: String? = null,
  val requesterPhone: String? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class DispatchStatusDto(
  val status: String? = null,
  val lat: Double? = null,
  val lng: Double? = null,
  val trackingLabel: String? = null,
  val notes: String? = null,
)

data class DispatchLocationDto(
  val lat: Double? = null,
  val lng: Double? = null,
  val trackingLabel: String? = null,
)

data class DispatchHandoverDto(
  val agency: String? = null,
  val ambulanceUnit: String? = null,
  val crewLead: String? = null,
  val eta: Instant? = null,
  val handoverAt: Instant? = null,
  val prehospitalVitals: String? = null,
  val interventions: String? = null,
  val gcs: Int? = null,
  val mechanism: String? = null,
  val notes: String? = null,
)

data class DispatchView(
  val id: UUID?,
  val hospitalId: UUID?,
  val dispatchNumber: String,
  val ambulanceId: UUID?,
  val emtLeadId: UUID?,
  val callType: String,
  val priority: String,
  val patientId: UUID?,
  val registrationId: UUID?,
  val pickupLocation: String?,
  val pickupLat: Double?,
  val pickupLng: Double?,
  val dropLocation: String?,
  val destinationHospital: String?,
  val requestSource: String?,
  val requesterName: String?,
  val requesterPhone: String?,
  val status: String,
  val dispatchedAt: Instant?,
  val enRouteAt: Instant?,
  val onSceneAt: Instant?,
  val patientPickedAt: Instant?,
  val arrivedAt: Instant?,
  val handoverAt: Instant?,
  val cancelledAt: Instant?,
  val currentLat: Double?,
  val currentLng: Double?,
  val lastPingAt: Instant?,
  val trackingLabel: String?,
  val handoverId: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: AmbulanceDispatch) =
      DispatchView(
        e.id,
        e.hospitalId,
        e.dispatchNumber,
        e.ambulanceId,
        e.emtLeadId,
        e.callType,
        e.priority,
        e.patientId,
        e.registrationId,
        e.pickupLocation,
        e.pickupLat,
        e.pickupLng,
        e.dropLocation,
        e.destinationHospital,
        e.requestSource,
        e.requesterName,
        e.requesterPhone,
        e.status,
        e.dispatchedAt,
        e.enRouteAt,
        e.onSceneAt,
        e.patientPickedAt,
        e.arrivedAt,
        e.handoverAt,
        e.cancelledAt,
        e.currentLat,
        e.currentLng,
        e.lastPingAt,
        e.trackingLabel,
        e.handoverId,
        e.notes,
      )
  }
}

data class CashlessCreateDto(
  val hospitalId: UUID? = null,
  val registrationId: UUID? = null,
  val patientId: UUID? = null,
  val schemeType: String? = null,
  val schemeName: String? = null,
  val schemeCode: String? = null,
  val beneficiaryId: String? = null,
  val packageCode: String? = null,
  val packageName: String? = null,
  val preauthReference: String? = null,
  val requestedAmountInr: BigDecimal? = null,
  val validUntil: Instant? = null,
  val documentsNotes: String? = null,
  val notes: String? = null,
)

data class CashlessDecisionDto(
  val status: String? = null,
  val approvedAmountInr: BigDecimal? = null,
  val decisionNotes: String? = null,
  val preauthReference: String? = null,
  val validUntil: Instant? = null,
)

data class CashlessView(
  val id: UUID?,
  val hospitalId: UUID?,
  val registrationId: UUID?,
  val patientId: UUID?,
  val schemeType: String,
  val schemeName: String?,
  val schemeCode: String?,
  val beneficiaryId: String?,
  val packageCode: String?,
  val packageName: String?,
  val preauthReference: String?,
  val requestedAmountInr: BigDecimal,
  val approvedAmountInr: BigDecimal?,
  val status: String,
  val requestedBy: UUID?,
  val requestedAt: Instant?,
  val decidedBy: UUID?,
  val decidedAt: Instant?,
  val decisionNotes: String?,
  val validUntil: Instant?,
  val documentsNotes: String?,
  val notes: String?,
) {
  companion object {
    fun from(e: EmergencyCashlessAuthorization) =
      CashlessView(
        e.id,
        e.hospitalId,
        e.registrationId,
        e.patientId,
        e.schemeType,
        e.schemeName,
        e.schemeCode,
        e.beneficiaryId,
        e.packageCode,
        e.packageName,
        e.preauthReference,
        e.requestedAmountInr,
        e.approvedAmountInr,
        e.status,
        e.requestedBy,
        e.requestedAt,
        e.decidedBy,
        e.decidedAt,
        e.decisionNotes,
        e.validUntil,
        e.documentsNotes,
        e.notes,
      )
  }
}

data class WaiverCreateDto(
  val hospitalId: UUID? = null,
  val registrationId: UUID? = null,
  val patientId: UUID? = null,
  val amountInr: BigDecimal? = null,
  val waiverType: String? = null,
  val reason: String? = null,
  val linkedCashlessId: UUID? = null,
  val notes: String? = null,
)

data class WaiverDecisionDto(
  val status: String? = null,
  val notes: String? = null,
)

data class WaiverView(
  val id: UUID?,
  val hospitalId: UUID?,
  val registrationId: UUID?,
  val patientId: UUID?,
  val amountInr: BigDecimal,
  val waiverType: String,
  val reason: String?,
  val status: String,
  val requestedBy: UUID?,
  val requestedAt: Instant?,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val linkedCashlessId: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: EmergencyDepositWaiver) =
      WaiverView(
        e.id,
        e.hospitalId,
        e.registrationId,
        e.patientId,
        e.amountInr,
        e.waiverType,
        e.reason,
        e.status,
        e.requestedBy,
        e.requestedAt,
        e.approvedBy,
        e.approvedAt,
        e.linkedCashlessId,
        e.notes,
      )
  }
}

data class TraumaActivateDto(
  val action: String? = null,
  val bedId: UUID? = null,
  val otRoomId: UUID? = null,
  val procedureName: String? = null,
  val bloodUnitId: UUID? = null,
  val bloodGroup: String? = null,
  val bloodUnitsRequired: Int? = null,
  val amountInr: BigDecimal? = null,
  val notes: String? = null,
)

data class ActivationWorklistView(
  val id: UUID?,
  val hospitalId: UUID?,
  val incidentId: UUID?,
  val traumaId: UUID?,
  val registrationId: UUID?,
  val patientId: UUID?,
  val actionType: String,
  val status: String,
  val referenceId: UUID?,
  val notes: String?,
  val errorMessage: String?,
  val triggeredBy: UUID?,
  val triggeredAt: Instant?,
  val completedAt: Instant?,
) {
  companion object {
    fun from(e: EmergencyActivationWorklist) =
      ActivationWorklistView(
        e.id,
        e.hospitalId,
        e.incidentId,
        e.traumaId,
        e.registrationId,
        e.patientId,
        e.actionType,
        e.status,
        e.referenceId,
        e.notes,
        e.errorMessage,
        e.triggeredBy,
        e.triggeredAt,
        e.completedAt,
      )
  }
}

data class BedOption(
  val id: UUID,
  val label: String,
  val wardId: UUID?,
  val type: String,
  val status: String,
)

data class OtRoomOption(
  val id: UUID,
  val name: String,
  val code: String,
  val status: String,
)

data class BloodUnitOption(
  val id: UUID,
  val unitNumber: String,
  val bloodGroup: String,
  val component: String,
  val expiryDate: LocalDate?,
  val status: String,
)

data class OrderSetOption(
  val id: UUID,
  val code: String,
  val name: String,
  val category: String?,
)

data class EmergencyLookupsView(
  val beds: List<BedOption>,
  val otRooms: List<OtRoomOption>,
  val bloodUnits: List<BloodUnitOption>,
  val orderSets: List<OrderSetOption>,
)
