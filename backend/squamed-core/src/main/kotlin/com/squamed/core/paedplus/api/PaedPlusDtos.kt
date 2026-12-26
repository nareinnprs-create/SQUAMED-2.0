package com.squamed.core.paedplus.api

import com.squamed.core.paedplus.domain.PaedPlusAefiReport
import com.squamed.core.paedplus.domain.PaedPlusGrowthMeasurement
import com.squamed.core.paedplus.domain.PaedPlusImnciCase
import com.squamed.core.paedplus.domain.PaedPlusOrsZincRecord
import com.squamed.core.paedplus.domain.PaedPlusPaediatricDoseOrder
import com.squamed.core.paedplus.domain.PaedPlusPicuAdmission
import com.squamed.core.paedplus.domain.PaedPlusSamMamCase
import com.squamed.core.paedplus.domain.PaedPlusSchoolHealthScreening
import com.squamed.core.paedplus.domain.PaedPlusUipSchedule
import com.squamed.core.paedplus.domain.PaedPlusVitaminADeworming
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class PaedPlusPicuAdmissionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val weightKg: BigDecimal?,
  val picuLevel: String,
  val status: String,
  val admittedAt: Instant?,
  val dischargedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PaedPlusPicuAdmission) =
      PaedPlusPicuAdmissionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        weightKg = entity.weightKg,
        picuLevel = entity.picuLevel,
        status = entity.status,
        admittedAt = entity.admittedAt,
        dischargedAt = entity.dischargedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PaedPlusPicuAdmissionRequest(
  val patientId: UUID? = null,
  val weightKg: BigDecimal? = null,
  val picuLevel: String? = null,
  val admittedAt: Instant? = null,
)

data class PaedPlusImnciCaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val ageMonths: Int,
  val dangerSigns: String?,
  val classification: String?,
  val treatment: String?,
  val status: String,
  val assessedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PaedPlusImnciCase) =
      PaedPlusImnciCaseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        ageMonths = entity.ageMonths,
        dangerSigns = entity.dangerSigns,
        classification = entity.classification,
        treatment = entity.treatment,
        status = entity.status,
        assessedAt = entity.assessedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PaedPlusImnciCaseRequest(
  val patientId: UUID? = null,
  val ageMonths: Int? = null,
  val dangerSigns: String? = null,
  val classification: String? = null,
  val treatment: String? = null,
  val assessedAt: Instant? = null,
)

data class PaedPlusSamMamCaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val weightForHeight: String?,
  val grade: String,
  val appetiteTest: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PaedPlusSamMamCase) =
      PaedPlusSamMamCaseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        weightForHeight = entity.weightForHeight,
        grade = entity.grade,
        appetiteTest = entity.appetiteTest,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PaedPlusSamMamCaseRequest(
  val patientId: UUID? = null,
  val weightForHeight: String? = null,
  val grade: String? = null,
  val appetiteTest: String? = null,
)

data class PaedPlusOrsZincRecordDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val dehydration: String?,
  val orsGiven: Boolean,
  val zincGiven: Boolean,
  val status: String,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PaedPlusOrsZincRecord) =
      PaedPlusOrsZincRecordDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        dehydration = entity.dehydration,
        orsGiven = entity.orsGiven,
        zincGiven = entity.zincGiven,
        status = entity.status,
        recordedAt = entity.recordedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PaedPlusOrsZincRecordRequest(
  val patientId: UUID? = null,
  val dehydration: String? = null,
  val orsGiven: Boolean? = null,
  val zincGiven: Boolean? = null,
  val recordedAt: Instant? = null,
)

data class PaedPlusVitaminADewormingDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val doseType: String,
  val dose: String?,
  val status: String,
  val administeredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PaedPlusVitaminADeworming) =
      PaedPlusVitaminADewormingDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        doseType = entity.doseType,
        dose = entity.dose,
        status = entity.status,
        administeredAt = entity.administeredAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PaedPlusVitaminADewormingRequest(
  val patientId: UUID? = null,
  val doseType: String? = null,
  val dose: String? = null,
)

data class PaedPlusUipScheduleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val vaccineCode: String,
  val dueDate: LocalDate,
  val status: String,
  val administeredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PaedPlusUipSchedule) =
      PaedPlusUipScheduleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        vaccineCode = entity.vaccineCode,
        dueDate = entity.dueDate,
        status = entity.status,
        administeredAt = entity.administeredAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PaedPlusUipScheduleRequest(
  val patientId: UUID? = null,
  val vaccineCode: String? = null,
  val dueDate: LocalDate? = null,
)

data class PaedPlusAefiReportDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val vaccineCode: String,
  val reaction: String?,
  val severity: String,
  val status: String,
  val reviewedBy: UUID?,
  val reviewedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PaedPlusAefiReport) =
      PaedPlusAefiReportDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        vaccineCode = entity.vaccineCode,
        reaction = entity.reaction,
        severity = entity.severity,
        status = entity.status,
        reviewedBy = entity.reviewedBy,
        reviewedAt = entity.reviewedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PaedPlusAefiReportRequest(
  val patientId: UUID? = null,
  val vaccineCode: String? = null,
  val reaction: String? = null,
  val severity: String? = null,
)

data class PaedPlusGrowthMeasurementDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val ageMonths: Int,
  val weightKg: BigDecimal,
  val heightCm: BigDecimal?,
  val muacCm: BigDecimal?,
  val status: String,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PaedPlusGrowthMeasurement) =
      PaedPlusGrowthMeasurementDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        ageMonths = entity.ageMonths,
        weightKg = entity.weightKg,
        heightCm = entity.heightCm,
        muacCm = entity.muacCm,
        status = entity.status,
        recordedAt = entity.recordedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PaedPlusGrowthMeasurementRequest(
  val patientId: UUID? = null,
  val ageMonths: Int? = null,
  val weightKg: BigDecimal? = null,
  val heightCm: BigDecimal? = null,
  val muacCm: BigDecimal? = null,
  val recordedAt: Instant? = null,
)

data class PaedPlusPaediatricDoseOrderDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val drugName: String,
  val weightKg: BigDecimal,
  val calculatedDose: String?,
  val maxDose: String?,
  val status: String,
  val checkedBy: UUID?,
  val checkedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PaedPlusPaediatricDoseOrder) =
      PaedPlusPaediatricDoseOrderDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        drugName = entity.drugName,
        weightKg = entity.weightKg,
        calculatedDose = entity.calculatedDose,
        maxDose = entity.maxDose,
        status = entity.status,
        checkedBy = entity.checkedBy,
        checkedAt = entity.checkedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PaedPlusPaediatricDoseOrderRequest(
  val patientId: UUID? = null,
  val drugName: String? = null,
  val weightKg: BigDecimal? = null,
  val calculatedDose: String? = null,
  val maxDose: String? = null,
  val checkedBy: UUID? = null,
)

data class PaedPlusSchoolHealthScreeningDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val schoolName: String?,
  val screeningType: String,
  val result: String?,
  val status: String,
  val screenedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PaedPlusSchoolHealthScreening) =
      PaedPlusSchoolHealthScreeningDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        schoolName = entity.schoolName,
        screeningType = entity.screeningType,
        result = entity.result,
        status = entity.status,
        screenedAt = entity.screenedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PaedPlusSchoolHealthScreeningRequest(
  val patientId: UUID? = null,
  val schoolName: String? = null,
  val screeningType: String? = null,
  val result: String? = null,
  val screenedAt: Instant? = null,
)

data class PaedPlusStatusRequest(
  val status: String? = null,
  val dischargedAt: Instant? = null,
  val administeredAt: Instant? = null,
  val reviewedBy: UUID? = null,
  val checkedBy: UUID? = null,
)
