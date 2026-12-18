package com.squamed.core.dialysis.api

import com.squamed.core.dialysis.domain.DialysisComplication
import com.squamed.core.dialysis.domain.DialysisConsumable
import com.squamed.core.dialysis.domain.DialysisPatientProfile
import com.squamed.core.dialysis.domain.DialysisPrescription
import com.squamed.core.dialysis.domain.DialysisSession
import com.squamed.core.dialysis.domain.DialysisSessionMedication
import com.squamed.core.dialysis.domain.DialysisSessionVitals
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class DialysisPatientCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val accessType: String? = null,
  val dryWeightKg: Double? = null,
  val hepatitisStatus: String? = null,
  val bloodGroup: String? = null,
  val dialysisStartDate: LocalDate? = null,
  val frequency: String? = null,
  val targetDurationMin: Int? = null,
  val nephrologistName: String? = null,
  val notes: String? = null,
)

data class DialysisPatientUpdateDto(
  val accessType: String? = null,
  val dryWeightKg: Double? = null,
  val hepatitisStatus: String? = null,
  val bloodGroup: String? = null,
  val dialysisStartDate: LocalDate? = null,
  val frequency: String? = null,
  val targetDurationMin: Int? = null,
  val nephrologistName: String? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class DialysisSessionCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val profileId: UUID? = null,
  val scheduledStartAt: Instant? = null,
  val shift: String? = null,
  val machineNo: String? = null,
  val dialyzerName: String? = null,
  val ufGoalMl: Int? = null,
  val notes: String? = null,
)

data class DialysisSessionAssignDto(
  val shift: String? = null,
  val machineNo: String? = null,
  val dialyzerName: String? = null,
  val ufGoalMl: Int? = null,
)

data class DialysisSessionStatusDto(
  val status: String? = null,
)

data class DialysisVitalsCreateDto(
  val phase: String? = null,
  val systolic: Int? = null,
  val diastolic: Int? = null,
  val pulse: Int? = null,
  val temperatureC: Double? = null,
  val spo2: Int? = null,
  val weightKg: Double? = null,
  val notes: String? = null,
)

data class DialysisPrescriptionDto(
  val bloodFlowMlMin: Int? = null,
  val dialysateFlowMlMin: Int? = null,
  val dialysateTempC: Double? = null,
  val dialysateConcentration: String? = null,
  val durationMin: Int? = null,
  val ufGoalMl: Int? = null,
  val ufRateMlHr: Double? = null,
  val anticoagulation: String? = null,
  val heparinDoseUnits: Int? = null,
  val dialyzerName: String? = null,
  val notes: String? = null,
)

data class DialysisMedicationCreateDto(
  val drugName: String? = null,
  val dose: String? = null,
  val route: String? = null,
  val givenAt: Instant? = null,
  val notes: String? = null,
)

data class DialysisComplicationCreateDto(
  val complicationType: String? = null,
  val severity: String? = null,
  val description: String? = null,
  val actionTaken: String? = null,
  val occurredAt: Instant? = null,
)

data class DialysisConsumableCreateDto(
  val name: String? = null,
  val quantity: Int? = null,
  val unitPriceInr: BigDecimal? = null,
)

data class DialysisPatientView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val accessType: String,
  val dryWeightKg: Double?,
  val hepatitisStatus: String,
  val bloodGroup: String?,
  val dialysisStartDate: LocalDate?,
  val frequency: String?,
  val targetDurationMin: Int?,
  val nephrologistName: String?,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DialysisPatientProfile) =
      DialysisPatientView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        accessType = entity.accessType,
        dryWeightKg = entity.dryWeightKg,
        hepatitisStatus = entity.hepatitisStatus,
        bloodGroup = entity.bloodGroup,
        dialysisStartDate = entity.dialysisStartDate,
        frequency = entity.frequency,
        targetDurationMin = entity.targetDurationMin,
        nephrologistName = entity.nephrologistName,
        status = entity.status,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DialysisSessionView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val profileId: UUID?,
  val scheduledStartAt: Instant,
  val shift: String?,
  val machineNo: String?,
  val dialyzerName: String?,
  val ufGoalMl: Int?,
  val status: String,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val preWeightKg: Double?,
  val postWeightKg: Double?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DialysisSession) =
      DialysisSessionView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        profileId = entity.profileId,
        scheduledStartAt = entity.scheduledStartAt,
        shift = entity.shift,
        machineNo = entity.machineNo,
        dialyzerName = entity.dialyzerName,
        ufGoalMl = entity.ufGoalMl,
        status = entity.status,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        preWeightKg = entity.preWeightKg,
        postWeightKg = entity.postWeightKg,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DialysisVitalsView(
  val id: UUID?,
  val hospitalId: UUID?,
  val sessionId: UUID,
  val patientId: UUID,
  val phase: String,
  val systolic: Int?,
  val diastolic: Int?,
  val pulse: Int?,
  val temperatureC: Double?,
  val spo2: Int?,
  val weightKg: Double?,
  val notes: String?,
  val recordedBy: UUID?,
  val recordedAt: Instant,
) {
  companion object {
    fun from(entity: DialysisSessionVitals) =
      DialysisVitalsView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        sessionId = entity.sessionId,
        patientId = entity.patientId,
        phase = entity.phase,
        systolic = entity.systolic,
        diastolic = entity.diastolic,
        pulse = entity.pulse,
        temperatureC = entity.temperatureC,
        spo2 = entity.spo2,
        weightKg = entity.weightKg,
        notes = entity.notes,
        recordedBy = entity.recordedBy,
        recordedAt = entity.recordedAt,
      )
  }
}

data class DialysisPrescriptionView(
  val id: UUID?,
  val hospitalId: UUID?,
  val sessionId: UUID,
  val patientId: UUID,
  val bloodFlowMlMin: Int?,
  val dialysateFlowMlMin: Int?,
  val dialysateTempC: Double?,
  val dialysateConcentration: String?,
  val durationMin: Int?,
  val ufGoalMl: Int?,
  val ufRateMlHr: Double?,
  val anticoagulation: String?,
  val heparinDoseUnits: Int?,
  val dialyzerName: String?,
  val notes: String?,
  val prescribedBy: UUID?,
  val prescribedAt: Instant,
) {
  companion object {
    fun from(entity: DialysisPrescription) =
      DialysisPrescriptionView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        sessionId = entity.sessionId,
        patientId = entity.patientId,
        bloodFlowMlMin = entity.bloodFlowMlMin,
        dialysateFlowMlMin = entity.dialysateFlowMlMin,
        dialysateTempC = entity.dialysateTempC,
        dialysateConcentration = entity.dialysateConcentration,
        durationMin = entity.durationMin,
        ufGoalMl = entity.ufGoalMl,
        ufRateMlHr = entity.ufRateMlHr,
        anticoagulation = entity.anticoagulation,
        heparinDoseUnits = entity.heparinDoseUnits,
        dialyzerName = entity.dialyzerName,
        notes = entity.notes,
        prescribedBy = entity.prescribedBy,
        prescribedAt = entity.prescribedAt,
      )
  }
}

data class DialysisMedicationView(
  val id: UUID?,
  val hospitalId: UUID?,
  val sessionId: UUID,
  val patientId: UUID,
  val drugName: String,
  val dose: String?,
  val route: String?,
  val givenAt: Instant,
  val administeredBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(entity: DialysisSessionMedication) =
      DialysisMedicationView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        sessionId = entity.sessionId,
        patientId = entity.patientId,
        drugName = entity.drugName,
        dose = entity.dose,
        route = entity.route,
        givenAt = entity.givenAt,
        administeredBy = entity.administeredBy,
        notes = entity.notes,
      )
  }
}

data class DialysisComplicationView(
  val id: UUID?,
  val hospitalId: UUID?,
  val sessionId: UUID,
  val patientId: UUID,
  val complicationType: String,
  val severity: String,
  val description: String?,
  val actionTaken: String?,
  val occurredAt: Instant,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(entity: DialysisComplication) =
      DialysisComplicationView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        sessionId = entity.sessionId,
        patientId = entity.patientId,
        complicationType = entity.complicationType,
        severity = entity.severity,
        description = entity.description,
        actionTaken = entity.actionTaken,
        occurredAt = entity.occurredAt,
        recordedBy = entity.recordedBy,
      )
  }
}

data class DialysisConsumableView(
  val id: UUID?,
  val hospitalId: UUID?,
  val sessionId: UUID,
  val patientId: UUID,
  val name: String,
  val quantity: Int,
  val unitPriceInr: BigDecimal?,
  val chargeEventId: UUID?,
  val recordedBy: UUID?,
  val recordedAt: Instant,
) {
  companion object {
    fun from(entity: DialysisConsumable) =
      DialysisConsumableView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        sessionId = entity.sessionId,
        patientId = entity.patientId,
        name = entity.name,
        quantity = entity.quantity,
        unitPriceInr = entity.unitPriceInr,
        chargeEventId = entity.chargeEventId,
        recordedBy = entity.recordedBy,
        recordedAt = entity.recordedAt,
      )
  }
}
