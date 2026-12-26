package com.squamed.core.adtops.api

import com.squamed.core.adtops.domain.AdtAdmission
import com.squamed.core.adtops.domain.AdtBedReservation
import com.squamed.core.adtops.domain.AdtBirthDeathRecord
import com.squamed.core.adtops.domain.AdtDischargePlan
import com.squamed.core.adtops.domain.AdtDischargeSummary
import com.squamed.core.adtops.domain.AdtTransferRequest
import com.squamed.core.adtops.domain.AdtTtoItem
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class AdtAdmissionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val encounterId: UUID?,
  val admissionType: String,
  val ward: String?,
  val bedCode: String?,
  val admittingDoctor: String?,
  val reason: String?,
  val status: String,
  val admittedAt: Instant?,
  val expectedDischargeAt: Instant?,
  val dischargedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdtAdmission) =
      AdtAdmissionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        encounterId = entity.encounterId,
        admissionType = entity.admissionType,
        ward = entity.ward,
        bedCode = entity.bedCode,
        admittingDoctor = entity.admittingDoctor,
        reason = entity.reason,
        status = entity.status,
        admittedAt = entity.admittedAt,
        expectedDischargeAt = entity.expectedDischargeAt,
        dischargedAt = entity.dischargedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AdtAdmissionRequest(
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val admissionType: String? = null,
  val ward: String? = null,
  val bedCode: String? = null,
  val admittingDoctor: String? = null,
  val reason: String? = null,
  val expectedDischargeAt: Instant? = null,
)

data class AdtAdmissionStatusRequest(
  val status: String? = null,
)

data class AdtBedReservationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val bedCode: String,
  val ward: String,
  val patientId: UUID?,
  val reservedFor: String?,
  val status: String,
  val startsAt: Instant?,
  val endsAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdtBedReservation) =
      AdtBedReservationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        bedCode = entity.bedCode,
        ward = entity.ward,
        patientId = entity.patientId,
        reservedFor = entity.reservedFor,
        status = entity.status,
        startsAt = entity.startsAt,
        endsAt = entity.endsAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AdtBedReservationRequest(
  val bedCode: String? = null,
  val ward: String? = null,
  val patientId: UUID? = null,
  val reservedFor: String? = null,
  val startsAt: Instant? = null,
  val endsAt: Instant? = null,
)

data class AdtBedReservationStatusRequest(
  val status: String? = null,
)

data class AdtBedBoardRow(
  val ward: String?,
  val bedCode: String?,
  val status: String,
  val patientId: UUID?,
  val admissionId: UUID?,
  val reservationId: UUID?,
  val reservedFor: String?,
  val startsAt: Instant?,
  val endsAt: Instant?,
)

data class AdtTransferDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val fromWard: String,
  val fromBed: String,
  val toWard: String,
  val toBed: String,
  val reason: String?,
  val status: String,
  val requestedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdtTransferRequest) =
      AdtTransferDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        fromWard = entity.fromWard,
        fromBed = entity.fromBed,
        toWard = entity.toWard,
        toBed = entity.toBed,
        reason = entity.reason,
        status = entity.status,
        requestedAt = entity.requestedAt,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AdtTransferRequestDto(
  val patientId: UUID? = null,
  val fromWard: String? = null,
  val fromBed: String? = null,
  val toWard: String? = null,
  val toBed: String? = null,
  val reason: String? = null,
)

data class AdtTransferStatusRequest(
  val status: String? = null,
)

data class AdtDischargePlanDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val admissionId: UUID?,
  val plannedDate: LocalDate,
  val dischargeType: String,
  val summary: String?,
  val medications: String?,
  val followUpDate: LocalDate?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdtDischargePlan) =
      AdtDischargePlanDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        admissionId = entity.admissionId,
        plannedDate = entity.plannedDate,
        dischargeType = entity.dischargeType,
        summary = entity.summary,
        medications = entity.medications,
        followUpDate = entity.followUpDate,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AdtDischargePlanRequest(
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val plannedDate: LocalDate? = null,
  val dischargeType: String? = null,
  val summary: String? = null,
  val medications: String? = null,
  val followUpDate: LocalDate? = null,
)

data class AdtDischargePlanStatusRequest(
  val status: String? = null,
)

data class AdtDischargeSummaryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val admissionId: UUID?,
  val diagnosis: String?,
  val course: String?,
  val dischargeCondition: String?,
  val languageCode: String,
  val status: String,
  val finalizedBy: UUID?,
  val finalizedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdtDischargeSummary) =
      AdtDischargeSummaryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        admissionId = entity.admissionId,
        diagnosis = entity.diagnosis,
        course = entity.course,
        dischargeCondition = entity.dischargeCondition,
        languageCode = entity.languageCode,
        status = entity.status,
        finalizedBy = entity.finalizedBy,
        finalizedAt = entity.finalizedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AdtDischargeSummaryRequest(
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val diagnosis: String? = null,
  val course: String? = null,
  val dischargeCondition: String? = null,
  val languageCode: String? = null,
)

data class AdtTtoItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val dischargePlanId: UUID,
  val drugName: String,
  val dose: String,
  val frequency: String,
  val durationDays: Int,
  val instructions: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdtTtoItem) =
      AdtTtoItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        dischargePlanId = entity.dischargePlanId,
        drugName = entity.drugName,
        dose = entity.dose,
        frequency = entity.frequency,
        durationDays = entity.durationDays,
        instructions = entity.instructions,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AdtTtoItemRequest(
  val dischargePlanId: UUID? = null,
  val drugName: String? = null,
  val dose: String? = null,
  val frequency: String? = null,
  val durationDays: Int? = null,
  val instructions: String? = null,
)

data class AdtBirthDeathDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val recordType: String,
  val eventAt: Instant,
  val certificateNo: String?,
  val informant: String?,
  val municipalReported: Boolean,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AdtBirthDeathRecord) =
      AdtBirthDeathDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        recordType = entity.recordType,
        eventAt = entity.eventAt,
        certificateNo = entity.certificateNo,
        informant = entity.informant,
        municipalReported = entity.municipalReported,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AdtBirthDeathRequest(
  val patientId: UUID? = null,
  val recordType: String? = null,
  val eventAt: Instant? = null,
  val certificateNo: String? = null,
  val informant: String? = null,
  val municipalReported: Boolean? = null,
)

data class AdtBirthDeathStatusRequest(
  val status: String? = null,
  val certificateNo: String? = null,
  val municipalReported: Boolean? = null,
)
