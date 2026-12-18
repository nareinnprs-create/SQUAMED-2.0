package com.squamed.core.maternity.api

import com.squamed.core.maternity.domain.AncRegistration
import com.squamed.core.maternity.domain.AncVisit
import com.squamed.core.maternity.domain.DeliveryRecord
import com.squamed.core.maternity.domain.LabourAdmission
import com.squamed.core.maternity.domain.MaternityDischarge
import com.squamed.core.maternity.domain.NewbornRecord
import com.squamed.core.maternity.domain.NicuAdmission
import com.squamed.core.maternity.domain.NicuFeed
import com.squamed.core.maternity.domain.NicuVentilation
import com.squamed.core.maternity.domain.NicuVitals
import com.squamed.core.maternity.domain.PartogramEntry
import com.squamed.core.maternity.domain.PostnatalCare
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class AncRegistrationCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val gravida: Int? = null,
  val para: Int? = null,
  val abortions: Int? = null,
  val livingChildren: Int? = null,
  val lmpDate: LocalDate? = null,
  val eddDate: LocalDate? = null,
  val heightCm: Double? = null,
  val bookingWeightKg: Double? = null,
  val bloodGroup: String? = null,
  val riskFactors: String? = null,
  val highRisk: Boolean? = null,
  val notes: String? = null,
)

data class AncVisitCreateDto(
  val visitDate: LocalDate? = null,
  val gestationalAgeWeeks: Int? = null,
  val weightKg: Double? = null,
  val bpSystolic: Int? = null,
  val bpDiastolic: Int? = null,
  val urineAlbumin: String? = null,
  val urineSugar: String? = null,
  val hemoglobin: Double? = null,
  val fundalHeightCm: Double? = null,
  val fetalHeartRate: Int? = null,
  val riskFactors: String? = null,
  val notes: String? = null,
)

data class LabourAdmissionCreateDto(
  val hospitalId: UUID? = null,
  val registrationId: UUID? = null,
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val admittedAt: Instant? = null,
  val gestationWeeks: Int? = null,
  val cervicalDilationCm: Double? = null,
  val effacementPercent: Int? = null,
  val station: String? = null,
  val membraneStatus: String? = null,
  val contractionsPer10Min: Int? = null,
  val fetalHeartRate: Int? = null,
  val bpSystolic: Int? = null,
  val bpDiastolic: Int? = null,
  val riskFactors: String? = null,
  val notes: String? = null,
)

data class LabourStatusDto(
  val status: String? = null,
)

data class PartogramCreateDto(
  val recordedAt: Instant? = null,
  val cervicalDilationCm: Double? = null,
  val descentStation: String? = null,
  val effacementPercent: Int? = null,
  val contractionsPer10Min: Int? = null,
  val contractionDurationSec: Int? = null,
  val fetalHeartRate: Int? = null,
  val bpSystolic: Int? = null,
  val bpDiastolic: Int? = null,
  val pulse: Int? = null,
  val temperature: Double? = null,
  val urineOutputMl: Int? = null,
  val amnioticFluid: String? = null,
  val oxytocinUnits: Double? = null,
)

data class DeliveryCreateDto(
  val deliveredAt: Instant? = null,
  val deliveryMode: String? = null,
  val presentation: String? = null,
  val outcome: String? = null,
  val bloodLossMl: Int? = null,
  val episiotomy: Boolean? = null,
  val perinealTear: String? = null,
  val complications: String? = null,
  val apgar1: Int? = null,
  val apgar5: Int? = null,
  val conductedBy: UUID? = null,
  val notes: String? = null,
)

data class NewbornCreateDto(
  val sex: String? = null,
  val babyPatientId: UUID? = null,
  val weightKg: Double? = null,
  val lengthCm: Double? = null,
  val headCircumferenceCm: Double? = null,
  val apgar1: Int? = null,
  val apgar5: Int? = null,
  val apgar10: Int? = null,
  val resuscitation: String? = null,
  val feedingType: String? = null,
  val status: String? = null,
  val nicuAdmitted: Boolean? = null,
  val notes: String? = null,
)

data class PostnatalCreateDto(
  val hospitalId: UUID? = null,
  val registrationId: UUID? = null,
  val deliveryRecordId: UUID? = null,
  val patientId: UUID? = null,
  val careDate: LocalDate? = null,
  val bpSystolic: Int? = null,
  val bpDiastolic: Int? = null,
  val pulse: Int? = null,
  val temperature: Double? = null,
  val uterusInvolution: String? = null,
  val lochia: String? = null,
  val perineum: String? = null,
  val breastfeeding: String? = null,
  val painScore: Int? = null,
  val complications: String? = null,
  val notes: String? = null,
)

data class DischargeCreateDto(
  val hospitalId: UUID? = null,
  val registrationId: UUID? = null,
  val deliveryRecordId: UUID? = null,
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val dischargedAt: Instant? = null,
  val dischargeType: String? = null,
  val motherCondition: String? = null,
  val babyCondition: String? = null,
  val followUpDate: LocalDate? = null,
  val followUpPlan: String? = null,
  val medications: String? = null,
  val notes: String? = null,
)

data class NicuAdmissionCreateDto(
  val hospitalId: UUID? = null,
  val newbornRecordId: UUID? = null,
  val patientId: UUID? = null,
  val motherPatientId: UUID? = null,
  val babyName: String? = null,
  val admittedAt: Instant? = null,
  val indication: String? = null,
  val birthWeightKg: Double? = null,
  val currentWeightKg: Double? = null,
  val bedLabel: String? = null,
  val notes: String? = null,
)

data class NicuStatusDto(
  val status: String? = null,
)

data class NicuVitalsCreateDto(
  val recordedAt: Instant? = null,
  val temperature: Double? = null,
  val heartRate: Int? = null,
  val respiratoryRate: Int? = null,
  val spo2: Int? = null,
  val bpSystolic: Int? = null,
  val bpDiastolic: Int? = null,
  val weightKg: Double? = null,
)

data class NicuFeedCreateDto(
  val fedAt: Instant? = null,
  val feedType: String? = null,
  val route: String? = null,
  val volumeMl: Double? = null,
  val tolerance: String? = null,
)

data class NicuVentilationCreateDto(
  val recordedAt: Instant? = null,
  val mode: String? = null,
  val fio2Percent: Int? = null,
  val peep: Double? = null,
  val rate: Int? = null,
  val status: String? = null,
)

data class AncRegistrationView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val gravida: Int,
  val para: Int,
  val abortions: Int,
  val livingChildren: Int,
  val lmpDate: LocalDate?,
  val eddDate: LocalDate?,
  val heightCm: Double?,
  val bookingWeightKg: Double?,
  val bloodGroup: String?,
  val riskFactors: String?,
  val highRisk: Boolean,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AncRegistration) =
      AncRegistrationView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.gravida,
        e.para,
        e.abortions,
        e.livingChildren,
        e.lmpDate,
        e.eddDate,
        e.heightCm,
        e.bookingWeightKg,
        e.bloodGroup,
        e.riskFactors,
        e.highRisk,
        e.status,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class AncVisitView(
  val id: UUID?,
  val hospitalId: UUID?,
  val registrationId: UUID?,
  val patientId: UUID?,
  val visitDate: LocalDate?,
  val gestationalAgeWeeks: Int?,
  val weightKg: Double?,
  val bpSystolic: Int?,
  val bpDiastolic: Int?,
  val urineAlbumin: String?,
  val urineSugar: String?,
  val hemoglobin: Double?,
  val fundalHeightCm: Double?,
  val fetalHeartRate: Int?,
  val riskFactors: String?,
  val notes: String?,
  val recordedBy: UUID?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: AncVisit) =
      AncVisitView(
        e.id,
        e.hospitalId,
        e.registrationId,
        e.patientId,
        e.visitDate,
        e.gestationalAgeWeeks,
        e.weightKg,
        e.bpSystolic,
        e.bpDiastolic,
        e.urineAlbumin,
        e.urineSugar,
        e.hemoglobin,
        e.fundalHeightCm,
        e.fetalHeartRate,
        e.riskFactors,
        e.notes,
        e.recordedBy,
        e.createdAt,
      )
  }
}

data class LabourAdmissionView(
  val id: UUID?,
  val hospitalId: UUID?,
  val registrationId: UUID?,
  val patientId: UUID?,
  val admissionId: UUID?,
  val admittedAt: Instant?,
  val gestationWeeks: Int?,
  val cervicalDilationCm: Double?,
  val effacementPercent: Int?,
  val station: String?,
  val membraneStatus: String?,
  val contractionsPer10Min: Int?,
  val fetalHeartRate: Int?,
  val bpSystolic: Int?,
  val bpDiastolic: Int?,
  val riskFactors: String?,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: LabourAdmission) =
      LabourAdmissionView(
        e.id,
        e.hospitalId,
        e.registrationId,
        e.patientId,
        e.admissionId,
        e.admittedAt,
        e.gestationWeeks,
        e.cervicalDilationCm,
        e.effacementPercent,
        e.station,
        e.membraneStatus,
        e.contractionsPer10Min,
        e.fetalHeartRate,
        e.bpSystolic,
        e.bpDiastolic,
        e.riskFactors,
        e.status,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class PartogramView(
  val id: UUID?,
  val hospitalId: UUID?,
  val labourAdmissionId: UUID?,
  val patientId: UUID?,
  val recordedAt: Instant?,
  val cervicalDilationCm: Double?,
  val descentStation: String?,
  val effacementPercent: Int?,
  val contractionsPer10Min: Int?,
  val contractionDurationSec: Int?,
  val fetalHeartRate: Int?,
  val bpSystolic: Int?,
  val bpDiastolic: Int?,
  val pulse: Int?,
  val temperature: Double?,
  val urineOutputMl: Int?,
  val amnioticFluid: String?,
  val oxytocinUnits: Double?,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: PartogramEntry) =
      PartogramView(
        e.id,
        e.hospitalId,
        e.labourAdmissionId,
        e.patientId,
        e.recordedAt,
        e.cervicalDilationCm,
        e.descentStation,
        e.effacementPercent,
        e.contractionsPer10Min,
        e.contractionDurationSec,
        e.fetalHeartRate,
        e.bpSystolic,
        e.bpDiastolic,
        e.pulse,
        e.temperature,
        e.urineOutputMl,
        e.amnioticFluid,
        e.oxytocinUnits,
        e.recordedBy,
      )
  }
}

data class DeliveryView(
  val id: UUID?,
  val hospitalId: UUID?,
  val labourAdmissionId: UUID?,
  val registrationId: UUID?,
  val patientId: UUID?,
  val deliveredAt: Instant?,
  val deliveryMode: String,
  val presentation: String?,
  val outcome: String,
  val bloodLossMl: Int?,
  val episiotomy: Boolean,
  val perinealTear: String?,
  val complications: String?,
  val apgar1: Int?,
  val apgar5: Int?,
  val conductedBy: UUID?,
  val notes: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: DeliveryRecord) =
      DeliveryView(
        e.id,
        e.hospitalId,
        e.labourAdmissionId,
        e.registrationId,
        e.patientId,
        e.deliveredAt,
        e.deliveryMode,
        e.presentation,
        e.outcome,
        e.bloodLossMl,
        e.episiotomy,
        e.perinealTear,
        e.complications,
        e.apgar1,
        e.apgar5,
        e.conductedBy,
        e.notes,
        e.createdAt,
      )
  }
}

data class NewbornView(
  val id: UUID?,
  val hospitalId: UUID?,
  val deliveryRecordId: UUID?,
  val motherPatientId: UUID?,
  val babyPatientId: UUID?,
  val sex: String?,
  val weightKg: Double?,
  val lengthCm: Double?,
  val headCircumferenceCm: Double?,
  val apgar1: Int?,
  val apgar5: Int?,
  val apgar10: Int?,
  val resuscitation: String?,
  val feedingType: String?,
  val status: String,
  val nicuAdmitted: Boolean,
  val notes: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: NewbornRecord) =
      NewbornView(
        e.id,
        e.hospitalId,
        e.deliveryRecordId,
        e.motherPatientId,
        e.babyPatientId,
        e.sex,
        e.weightKg,
        e.lengthCm,
        e.headCircumferenceCm,
        e.apgar1,
        e.apgar5,
        e.apgar10,
        e.resuscitation,
        e.feedingType,
        e.status,
        e.nicuAdmitted,
        e.notes,
        e.createdAt,
      )
  }
}

data class PostnatalView(
  val id: UUID?,
  val hospitalId: UUID?,
  val registrationId: UUID?,
  val deliveryRecordId: UUID?,
  val patientId: UUID?,
  val careDate: LocalDate?,
  val bpSystolic: Int?,
  val bpDiastolic: Int?,
  val pulse: Int?,
  val temperature: Double?,
  val uterusInvolution: String?,
  val lochia: String?,
  val perineum: String?,
  val breastfeeding: String?,
  val painScore: Int?,
  val complications: String?,
  val notes: String?,
  val recordedBy: UUID?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: PostnatalCare) =
      PostnatalView(
        e.id,
        e.hospitalId,
        e.registrationId,
        e.deliveryRecordId,
        e.patientId,
        e.careDate,
        e.bpSystolic,
        e.bpDiastolic,
        e.pulse,
        e.temperature,
        e.uterusInvolution,
        e.lochia,
        e.perineum,
        e.breastfeeding,
        e.painScore,
        e.complications,
        e.notes,
        e.recordedBy,
        e.createdAt,
      )
  }
}

data class DischargeView(
  val id: UUID?,
  val hospitalId: UUID?,
  val registrationId: UUID?,
  val deliveryRecordId: UUID?,
  val patientId: UUID?,
  val admissionId: UUID?,
  val dischargedAt: Instant?,
  val dischargeType: String,
  val motherCondition: String?,
  val babyCondition: String?,
  val followUpDate: LocalDate?,
  val followUpPlan: String?,
  val medications: String?,
  val notes: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: MaternityDischarge) =
      DischargeView(
        e.id,
        e.hospitalId,
        e.registrationId,
        e.deliveryRecordId,
        e.patientId,
        e.admissionId,
        e.dischargedAt,
        e.dischargeType,
        e.motherCondition,
        e.babyCondition,
        e.followUpDate,
        e.followUpPlan,
        e.medications,
        e.notes,
        e.createdAt,
      )
  }
}

data class NicuAdmissionView(
  val id: UUID?,
  val hospitalId: UUID?,
  val newbornRecordId: UUID?,
  val patientId: UUID?,
  val motherPatientId: UUID?,
  val babyName: String?,
  val admittedAt: Instant?,
  val indication: String?,
  val birthWeightKg: Double?,
  val currentWeightKg: Double?,
  val status: String,
  val bedLabel: String?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: NicuAdmission) =
      NicuAdmissionView(
        e.id,
        e.hospitalId,
        e.newbornRecordId,
        e.patientId,
        e.motherPatientId,
        e.babyName,
        e.admittedAt,
        e.indication,
        e.birthWeightKg,
        e.currentWeightKg,
        e.status,
        e.bedLabel,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class NicuVitalsView(
  val id: UUID?,
  val hospitalId: UUID?,
  val nicuAdmissionId: UUID?,
  val recordedAt: Instant?,
  val temperature: Double?,
  val heartRate: Int?,
  val respiratoryRate: Int?,
  val spo2: Int?,
  val bpSystolic: Int?,
  val bpDiastolic: Int?,
  val weightKg: Double?,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: NicuVitals) =
      NicuVitalsView(
        e.id,
        e.hospitalId,
        e.nicuAdmissionId,
        e.recordedAt,
        e.temperature,
        e.heartRate,
        e.respiratoryRate,
        e.spo2,
        e.bpSystolic,
        e.bpDiastolic,
        e.weightKg,
        e.recordedBy,
      )
  }
}

data class NicuFeedView(
  val id: UUID?,
  val hospitalId: UUID?,
  val nicuAdmissionId: UUID?,
  val fedAt: Instant?,
  val feedType: String?,
  val route: String?,
  val volumeMl: Double?,
  val tolerance: String?,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: NicuFeed) = NicuFeedView(e.id, e.hospitalId, e.nicuAdmissionId, e.fedAt, e.feedType, e.route, e.volumeMl, e.tolerance, e.recordedBy)
  }
}

data class NicuVentilationView(
  val id: UUID?,
  val hospitalId: UUID?,
  val nicuAdmissionId: UUID?,
  val recordedAt: Instant?,
  val mode: String,
  val fio2Percent: Int?,
  val peep: Double?,
  val rate: Int?,
  val status: String,
  val recordedBy: UUID?,
) {
  companion object {
    fun from(e: NicuVentilation) =
      NicuVentilationView(e.id, e.hospitalId, e.nicuAdmissionId, e.recordedAt, e.mode, e.fio2Percent, e.peep, e.rate, e.status, e.recordedBy)
  }
}
