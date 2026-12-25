package com.squamed.core.maternityops.api

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.maternityops.domain.HighRiskPregnancy
import com.squamed.core.maternityops.domain.MaternityDeliveryRecord
import com.squamed.core.maternityops.domain.MaternityNicuAdmission
import com.squamed.core.maternityops.domain.MtpRecord
import com.squamed.core.maternityops.domain.PartogramRecord
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class HighRiskPregnancyCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val gravida: Int? = null,
  val para: Int? = null,
  val lmp: LocalDate? = null,
  val edd: LocalDate? = null,
  val riskFactors: JsonNode? = null,
  val riskLevel: String? = null,
  val notes: String? = null,
)

data class HighRiskPregnancyStatusDto(
  val status: String? = null,
)

data class HighRiskPregnancyView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val gravida: Int?,
  val para: Int?,
  val lmp: LocalDate?,
  val edd: LocalDate?,
  val riskFactors: JsonNode?,
  val riskLevel: String,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: HighRiskPregnancy) =
      HighRiskPregnancyView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.gravida,
        e.para,
        e.lmp,
        e.edd,
        e.riskFactors,
        e.riskLevel,
        e.status,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class PartogramRecordCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val recordedAt: Instant? = null,
  val cervicalDilationCm: Double? = null,
  val fetalHeartRate: Int? = null,
  val contractionsPer10Min: Int? = null,
  val membraneStatus: String? = null,
  val bpSystolic: Int? = null,
  val bpDiastolic: Int? = null,
  val temperature: Double? = null,
  val urineOutput: Double? = null,
  val notes: String? = null,
)

data class PartogramRecordView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val admissionId: UUID?,
  val recordedAt: Instant?,
  val cervicalDilationCm: Double?,
  val fetalHeartRate: Int?,
  val contractionsPer10Min: Int?,
  val membraneStatus: String?,
  val bpSystolic: Int?,
  val bpDiastolic: Int?,
  val temperature: Double?,
  val urineOutput: Double?,
  val notes: String?,
) {
  companion object {
    fun from(e: PartogramRecord) =
      PartogramRecordView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.admissionId,
        e.recordedAt,
        e.cervicalDilationCm,
        e.fetalHeartRate,
        e.contractionsPer10Min,
        e.membraneStatus,
        e.bpSystolic,
        e.bpDiastolic,
        e.temperature,
        e.urineOutput,
        e.notes,
      )
  }
}

data class DeliveryRecordCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val deliveryType: String? = null,
  val outcome: String? = null,
  val babySex: String? = null,
  val birthWeightKg: Double? = null,
  val apgar1: Int? = null,
  val apgar5: Int? = null,
  val deliveredAt: Instant? = null,
  val bloodLossMl: Int? = null,
  val placentaComplete: Boolean? = null,
  val notes: String? = null,
)

data class DeliveryRecordView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val admissionId: UUID?,
  val deliveryType: String,
  val outcome: String,
  val babySex: String?,
  val birthWeightKg: Double?,
  val apgar1: Int?,
  val apgar5: Int?,
  val deliveredAt: Instant?,
  val bloodLossMl: Int?,
  val placentaComplete: Boolean,
  val notes: String?,
) {
  companion object {
    fun from(e: MaternityDeliveryRecord) =
      DeliveryRecordView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.admissionId,
        e.deliveryType,
        e.outcome,
        e.babySex,
        e.birthWeightKg,
        e.apgar1,
        e.apgar5,
        e.deliveredAt,
        e.bloodLossMl,
        e.placentaComplete,
        e.notes,
      )
  }
}

data class MtpRecordCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val mtpNumber: String? = null,
  val gestationWeeks: Double? = null,
  val indication: String? = null,
  val method: String? = null,
  val consentRecorded: Boolean? = null,
  val pcPndtCompliant: Boolean? = null,
  val performedAt: Instant? = null,
  val performedBy: String? = null,
  val notes: String? = null,
)

data class MtpRecordView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val mtpNumber: String,
  val gestationWeeks: Double?,
  val indication: String?,
  val method: String?,
  val consentRecorded: Boolean,
  val pcPndtCompliant: Boolean,
  val performedAt: Instant?,
  val performedBy: String?,
  val notes: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: MtpRecord) =
      MtpRecordView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.mtpNumber,
        e.gestationWeeks,
        e.indication,
        e.method,
        e.consentRecorded,
        e.pcPndtCompliant,
        e.performedAt,
        e.performedBy,
        e.notes,
        e.createdAt,
      )
  }
}

data class NicuAdmissionCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val birthWeightKg: Double? = null,
  val gestationalAgeWeeks: Double? = null,
  val nicuLevel: String? = null,
  val admittedAt: Instant? = null,
  val kmcStarted: Boolean? = null,
  val immunizationDueDate: LocalDate? = null,
  val notes: String? = null,
)

data class NicuStatusDto(
  val status: String? = null,
  val kmcStarted: Boolean? = null,
  val dischargedAt: Instant? = null,
)

data class NicuAdmissionView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val admissionId: UUID?,
  val birthWeightKg: Double?,
  val gestationalAgeWeeks: Double?,
  val nicuLevel: String,
  val status: String,
  val admittedAt: Instant?,
  val dischargedAt: Instant?,
  val kmcStarted: Boolean,
  val immunizationDueDate: LocalDate?,
  val notes: String?,
) {
  companion object {
    fun from(e: MaternityNicuAdmission) =
      NicuAdmissionView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.admissionId,
        e.birthWeightKg,
        e.gestationalAgeWeeks,
        e.nicuLevel,
        e.status,
        e.admittedAt,
        e.dischargedAt,
        e.kmcStarted,
        e.immunizationDueDate,
        e.notes,
      )
  }
}

data class MaternityOpsSummaryView(
  val activeHighRisk: Long,
  val deliveriesToday: Long,
  val mtpCount: Long,
  val nicuAdmitted: Long,
)
