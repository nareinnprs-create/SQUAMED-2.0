package com.squamed.core.emergencyops.api

import com.squamed.core.emergencyops.domain.EmergencyOpsCrashCartCheck
import com.squamed.core.emergencyops.domain.EmergencyOpsEdDisposition
import com.squamed.core.emergencyops.domain.EmergencyOpsEdObservation
import com.squamed.core.emergencyops.domain.EmergencyOpsEdTriageRecord
import com.squamed.core.emergencyops.domain.EmergencyOpsEmsDispatch
import com.squamed.core.emergencyops.domain.EmergencyOpsMassCasualtyActivation
import java.time.Instant
import java.util.UUID

data class EmergencyOpsEmsDispatchDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientName: String?,
  val patientId: UUID?,
  val callerPhone: String?,
  val location: String?,
  val complaint: String?,
  val priority: String,
  val ambulanceCode: String?,
  val status: String,
  val dispatchedAt: Instant?,
  val prearrivalAt: Instant?,
  val handoverAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EmergencyOpsEmsDispatch) =
      EmergencyOpsEmsDispatchDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientName = entity.patientName,
        patientId = entity.patientId,
        callerPhone = entity.callerPhone,
        location = entity.location,
        complaint = entity.complaint,
        priority = entity.priority,
        ambulanceCode = entity.ambulanceCode,
        status = entity.status,
        dispatchedAt = entity.dispatchedAt,
        prearrivalAt = entity.prearrivalAt,
        handoverAt = entity.handoverAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EmergencyOpsEmsDispatchRequest(
  val patientName: String? = null,
  val patientId: UUID? = null,
  val callerPhone: String? = null,
  val location: String? = null,
  val complaint: String? = null,
  val priority: String? = null,
  val ambulanceCode: String? = null,
  val status: String? = null,
  val dispatchedAt: Instant? = null,
  val prearrivalAt: Instant? = null,
  val handoverAt: Instant? = null,
)

data class EmergencyOpsEmsDispatchStatusRequest(
  val status: String? = null,
  val prearrivalAt: Instant? = null,
  val handoverAt: Instant? = null,
)

data class EmergencyOpsMassCasualtyDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val activationCode: String,
  val incidentType: String,
  val location: String?,
  val declaredBy: UUID?,
  val declaredAt: Instant?,
  val totalCasualties: Int,
  val redCount: Int,
  val yellowCount: Int,
  val greenCount: Int,
  val blackCount: Int,
  val status: String,
  val deactivatedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EmergencyOpsMassCasualtyActivation) =
      EmergencyOpsMassCasualtyDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        activationCode = entity.activationCode,
        incidentType = entity.incidentType,
        location = entity.location,
        declaredBy = entity.declaredBy,
        declaredAt = entity.declaredAt,
        totalCasualties = entity.totalCasualties,
        redCount = entity.redCount,
        yellowCount = entity.yellowCount,
        greenCount = entity.greenCount,
        blackCount = entity.blackCount,
        status = entity.status,
        deactivatedAt = entity.deactivatedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EmergencyOpsMassCasualtyRequest(
  val activationCode: String? = null,
  val incidentType: String? = null,
  val location: String? = null,
  val declaredBy: UUID? = null,
  val declaredAt: Instant? = null,
  val totalCasualties: Int? = null,
  val redCount: Int? = null,
  val yellowCount: Int? = null,
  val greenCount: Int? = null,
  val blackCount: Int? = null,
  val status: String? = null,
)

data class EmergencyOpsMassCasualtyStatusRequest(
  val status: String? = null,
)

data class EmergencyOpsObservationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val registrationId: UUID?,
  val triageLevel: String?,
  val bedCode: String?,
  val observations: String?,
  val status: String,
  val startedAt: Instant?,
  val disposition: String?,
  val disposedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EmergencyOpsEdObservation) =
      EmergencyOpsObservationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        registrationId = entity.registrationId,
        triageLevel = entity.triageLevel,
        bedCode = entity.bedCode,
        observations = entity.observations,
        status = entity.status,
        startedAt = entity.startedAt,
        disposition = entity.disposition,
        disposedAt = entity.disposedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EmergencyOpsObservationRequest(
  val patientId: UUID? = null,
  val registrationId: UUID? = null,
  val triageLevel: String? = null,
  val bedCode: String? = null,
  val observations: String? = null,
  val startedAt: Instant? = null,
)

data class EmergencyOpsObservationStatusRequest(
  val status: String? = null,
  val disposition: String? = null,
)

data class EmergencyOpsCrashCartCheckDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val cartCode: String,
  val location: String,
  val checkedBy: UUID?,
  val checkedAt: Instant?,
  val sealIntact: Boolean,
  val defibrillatorOk: Boolean,
  val airwayOk: Boolean,
  val drugsOk: Boolean,
  val findings: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EmergencyOpsCrashCartCheck) =
      EmergencyOpsCrashCartCheckDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        cartCode = entity.cartCode,
        location = entity.location,
        checkedBy = entity.checkedBy,
        checkedAt = entity.checkedAt,
        sealIntact = entity.sealIntact,
        defibrillatorOk = entity.defibrillatorOk,
        airwayOk = entity.airwayOk,
        drugsOk = entity.drugsOk,
        findings = entity.findings,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EmergencyOpsCrashCartCheckRequest(
  val cartCode: String? = null,
  val location: String? = null,
  val checkedBy: UUID? = null,
  val checkedAt: Instant? = null,
  val sealIntact: Boolean? = null,
  val defibrillatorOk: Boolean? = null,
  val airwayOk: Boolean? = null,
  val drugsOk: Boolean? = null,
  val findings: String? = null,
  val status: String? = null,
)

data class EmergencyOpsTriageDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val registrationId: UUID?,
  val chiefComplaint: String?,
  val triageLevel: String,
  val vitalsSummary: String?,
  val unknownPatient: Boolean,
  val status: String,
  val triagedBy: UUID?,
  val triagedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EmergencyOpsEdTriageRecord) =
      EmergencyOpsTriageDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        registrationId = entity.registrationId,
        chiefComplaint = entity.chiefComplaint,
        triageLevel = entity.triageLevel,
        vitalsSummary = entity.vitalsSummary,
        unknownPatient = entity.unknownPatient,
        status = entity.status,
        triagedBy = entity.triagedBy,
        triagedAt = entity.triagedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EmergencyOpsTriageRequest(
  val patientId: UUID? = null,
  val registrationId: UUID? = null,
  val chiefComplaint: String? = null,
  val triageLevel: String? = null,
  val vitalsSummary: String? = null,
  val unknownPatient: Boolean? = null,
  val triagedBy: UUID? = null,
  val triagedAt: Instant? = null,
)

data class EmergencyOpsTriageStatusRequest(
  val status: String? = null,
)

data class EmergencyOpsDispositionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val registrationId: UUID?,
  val dispositionType: String,
  val destination: String?,
  val notes: String?,
  val status: String,
  val decidedBy: UUID?,
  val decidedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: EmergencyOpsEdDisposition) =
      EmergencyOpsDispositionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        registrationId = entity.registrationId,
        dispositionType = entity.dispositionType,
        destination = entity.destination,
        notes = entity.notes,
        status = entity.status,
        decidedBy = entity.decidedBy,
        decidedAt = entity.decidedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EmergencyOpsDispositionRequest(
  val patientId: UUID? = null,
  val registrationId: UUID? = null,
  val dispositionType: String? = null,
  val destination: String? = null,
  val notes: String? = null,
  val status: String? = null,
  val decidedBy: UUID? = null,
  val decidedAt: Instant? = null,
)

data class EmergencyOpsDispositionStatusRequest(
  val status: String? = null,
  val destination: String? = null,
  val notes: String? = null,
  val decidedBy: UUID? = null,
  val decidedAt: Instant? = null,
)
