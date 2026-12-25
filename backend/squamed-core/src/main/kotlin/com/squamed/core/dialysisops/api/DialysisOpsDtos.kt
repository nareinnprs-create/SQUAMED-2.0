package com.squamed.core.dialysisops.api

import com.squamed.core.dialysisops.domain.DialysisAccess
import com.squamed.core.dialysisops.domain.DialysisLab
import com.squamed.core.dialysisops.domain.DialysisOpsPrescription
import com.squamed.core.dialysisops.domain.DialysisOpsSession
import com.squamed.core.dialysisops.domain.DialysisWaterQuality
import java.time.LocalDate
import java.util.UUID

data class DialysisSessionCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val sessionDate: LocalDate? = null,
  val shift: String? = null,
  val preWeightKg: Double? = null,
  val postWeightKg: Double? = null,
  val preBpSys: Int? = null,
  val preBpDia: Int? = null,
  val postBpSys: Int? = null,
  val postBpDia: Int? = null,
  val ufGoalMl: Int? = null,
  val ufAchievedMl: Int? = null,
  val bloodFlowMlMin: Int? = null,
  val dialysateFlowMlMin: Int? = null,
  val durationMin: Int? = null,
  val accessType: String? = null,
  val dialyzerReuseCount: Int? = null,
  val notes: String? = null,
)

data class DialysisSessionStatusDto(
  val status: String? = null,
)

data class DialysisSessionView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val admissionId: UUID?,
  val sessionDate: LocalDate,
  val shift: String,
  val preWeightKg: Double?,
  val postWeightKg: Double?,
  val preBpSys: Int?,
  val preBpDia: Int?,
  val postBpSys: Int?,
  val postBpDia: Int?,
  val ufGoalMl: Int?,
  val ufAchievedMl: Int?,
  val bloodFlowMlMin: Int?,
  val dialysateFlowMlMin: Int?,
  val durationMin: Int?,
  val accessType: String,
  val dialyzerReuseCount: Int?,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: DialysisOpsSession) =
      DialysisSessionView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.admissionId,
        e.sessionDate,
        e.shift,
        e.preWeightKg,
        e.postWeightKg,
        e.preBpSys,
        e.preBpDia,
        e.postBpSys,
        e.postBpDia,
        e.ufGoalMl,
        e.ufAchievedMl,
        e.bloodFlowMlMin,
        e.dialysateFlowMlMin,
        e.durationMin,
        e.accessType,
        e.dialyzerReuseCount,
        e.status,
        e.notes,
      )
  }
}

data class DialysisPrescriptionCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val dryWeightKg: Double? = null,
  val dialysatePotassium: Double? = null,
  val dialysateCalcium: Double? = null,
  val dialysateBicarbonate: Double? = null,
  val bloodFlowMlMin: Int? = null,
  val durationMin: Int? = null,
  val dialyzerType: String? = null,
  val targetUfMl: Int? = null,
  val active: Boolean? = null,
  val notes: String? = null,
)

data class DialysisPrescriptionStatusDto(
  val active: Boolean? = null,
  val status: String? = null,
)

data class DialysisPrescriptionView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val dryWeightKg: Double?,
  val dialysatePotassium: Double?,
  val dialysateCalcium: Double?,
  val dialysateBicarbonate: Double?,
  val bloodFlowMlMin: Int?,
  val durationMin: Int?,
  val dialyzerType: String?,
  val targetUfMl: Int?,
  val active: Boolean,
  val notes: String?,
) {
  companion object {
    fun from(e: DialysisOpsPrescription) =
      DialysisPrescriptionView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.dryWeightKg,
        e.dialysatePotassium,
        e.dialysateCalcium,
        e.dialysateBicarbonate,
        e.bloodFlowMlMin,
        e.durationMin,
        e.dialyzerType,
        e.targetUfMl,
        e.active,
        e.notes,
      )
  }
}

data class DialysisWaterQualityCreateDto(
  val hospitalId: UUID? = null,
  val testDate: LocalDate? = null,
  val samplePoint: String? = null,
  val totalChlorineMgL: Double? = null,
  val hardnessMgL: Double? = null,
  val bacterialCfuMl: Double? = null,
  val endotoxinEuMl: Double? = null,
  val status: String? = null,
  val actionTaken: String? = null,
  val notes: String? = null,
)

data class DialysisWaterQualityStatusDto(
  val status: String? = null,
)

data class DialysisWaterQualityView(
  val id: UUID?,
  val hospitalId: UUID,
  val testDate: LocalDate,
  val samplePoint: String,
  val totalChlorineMgL: Double?,
  val hardnessMgL: Double?,
  val bacterialCfuMl: Double?,
  val endotoxinEuMl: Double?,
  val status: String,
  val actionTaken: String?,
  val notes: String?,
) {
  companion object {
    fun from(e: DialysisWaterQuality) =
      DialysisWaterQualityView(
        e.id,
        e.hospitalId,
        e.testDate,
        e.samplePoint,
        e.totalChlorineMgL,
        e.hardnessMgL,
        e.bacterialCfuMl,
        e.endotoxinEuMl,
        e.status,
        e.actionTaken,
        e.notes,
      )
  }
}

data class DialysisAccessCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val accessType: String? = null,
  val site: String? = null,
  val createdDate: LocalDate? = null,
  val status: String? = null,
  val lastCannulationDate: LocalDate? = null,
  val notes: String? = null,
)

data class DialysisAccessStatusDto(
  val status: String? = null,
)

data class DialysisAccessView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val accessType: String,
  val site: String?,
  val createdDate: LocalDate,
  val status: String,
  val lastCannulationDate: LocalDate?,
  val notes: String?,
) {
  companion object {
    fun from(e: DialysisAccess) =
      DialysisAccessView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.accessType,
        e.site,
        e.createdDate,
        e.status,
        e.lastCannulationDate,
        e.notes,
      )
  }
}

data class DialysisLabCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val sessionId: UUID? = null,
  val testDate: LocalDate? = null,
  val hemoglobinGDl: Double? = null,
  val potassiumMeqL: Double? = null,
  val creatinineMgDl: Double? = null,
  val ureaMgDl: Double? = null,
  val albuminGDl: Double? = null,
  val calciumMgDl: Double? = null,
  val phosphorusMgDl: Double? = null,
  val pthPgMl: Double? = null,
  val epoDose: String? = null,
  val ironDose: String? = null,
  val notes: String? = null,
)

data class DialysisLabView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val sessionId: UUID?,
  val testDate: LocalDate,
  val hemoglobinGDl: Double?,
  val potassiumMeqL: Double?,
  val creatinineMgDl: Double?,
  val ureaMgDl: Double?,
  val albuminGDl: Double?,
  val calciumMgDl: Double?,
  val phosphorusMgDl: Double?,
  val pthPgMl: Double?,
  val epoDose: String?,
  val ironDose: String?,
  val notes: String?,
) {
  companion object {
    fun from(e: DialysisLab) =
      DialysisLabView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.sessionId,
        e.testDate,
        e.hemoglobinGDl,
        e.potassiumMeqL,
        e.creatinineMgDl,
        e.ureaMgDl,
        e.albuminGDl,
        e.calciumMgDl,
        e.phosphorusMgDl,
        e.pthPgMl,
        e.epoDose,
        e.ironDose,
        e.notes,
      )
  }
}

data class DialysisOpsSummaryView(
  val sessionsToday: Long,
  val completedToday: Long,
  val activePrescriptions: Long,
  val waterQualityFails: Long,
  val activeAccesses: Long,
)
