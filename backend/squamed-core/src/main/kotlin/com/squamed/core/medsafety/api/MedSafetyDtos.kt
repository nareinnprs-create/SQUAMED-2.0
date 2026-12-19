package com.squamed.core.medsafety.api

import com.squamed.core.medsafety.domain.SafetyOverride
import java.time.Instant
import java.util.UUID

data class MedSafetyCheckDto(
  val patientId: UUID,
  val drugIds: List<UUID> = emptyList(),
  // Single daily dose in mg applied against each batch drug's dose rule (null skips dose legs).
  val doseMgPerDay: Double? = null,
  // Active prescription to leave out of duplicate/interaction context (dispense self-fire guard).
  val excludePrescriptionId: UUID? = null,
  // India stewardship/double-check context (optional; supplied by prescribing and dispensing hooks).
  val indication: String? = null,
  val durationDays: Int? = null,
  val secondCheckerId: UUID? = null,
  val prescriberId: UUID? = null,
)

data class MedSafetyFindingView(
  val type: String,
  val severity: String,
  val drugA: String? = null,
  val drugB: String? = null,
  val message: String,
  // Provenance: distinct rule sources joined ("DATASET+RULE"); null for non-interaction findings.
  val source: String? = null,
  val confidence: Double? = null,
  val ruleId: UUID? = null,
)

data class ResolvedDrugView(
  val id: UUID?,
  val code: String,
  val name: String,
  val genericName: String?,
  val brandName: String?,
  val strength: String?,
  val form: String?,
  val route: String?,
  val scheduleClass: String,
  val aliases: List<String> = emptyList(),
  val isAntibiotic: Boolean = false,
  val restrictedAntibiotic: Boolean = false,
  val isHighAlert: Boolean = false,
  val isChemo: Boolean = false,
)

data class MedSafetyResultView(
  val patientId: UUID,
  val findings: List<MedSafetyFindingView>,
  val highestSeverity: String,
  val resolvedDrugs: List<ResolvedDrugView> = emptyList(),
)

data class MedSafetyOverrideDto(
  val patientId: UUID,
  val drugCode: String? = null,
  val findingType: String,
  val severity: String,
  val reason: String,
)

data class MedSafetyOverrideView(
  val id: UUID,
  val patientId: UUID,
  val drugCode: String?,
  val findingType: String,
  val severity: String,
  val reason: String,
  val occurredAt: Instant,
) {
  companion object {
    fun from(row: SafetyOverride) =
      MedSafetyOverrideView(
        row.id!!,
        row.patientId,
        row.drugCode,
        row.findingType,
        row.severity,
        row.reason,
        row.occurredAt,
      )
  }
}

data class OverrideKpiRowView(
  val findingType: String,
  val reason: String,
  val count: Long,
)

// G5 CPOE clinical decision support: combined safety findings + renal/paediatric dose guidance.
data class CpoeCheckDto(
  val patientId: UUID,
  val drugIds: List<UUID> = emptyList(),
  val drugNames: List<String> = emptyList(),
  val doseMgPerDay: Double? = null,
  val excludePrescriptionId: UUID? = null,
  val indication: String? = null,
  val durationDays: Int? = null,
  val secondCheckerId: UUID? = null,
  val prescriberId: UUID? = null,
)

data class RenalDoseAdjustmentView(
  val drugCode: String,
  val egfr: Double?,
  val threshold: Double?,
  val adjustmentRequired: Boolean,
  val message: String,
  val note: String? = null,
)

data class PaediatricDoseView(
  val drugCode: String,
  val ageYears: Int?,
  val weightKg: Double?,
  val maxDailyMgPerKg: Double,
  val recommendedMaxDailyMg: Double?,
  val adultMaxDailyMg: Double?,
  val message: String,
)

data class CpoeCheckResultView(
  val patientId: UUID,
  val findings: List<MedSafetyFindingView>,
  val highestSeverity: String,
  val renalAdjustments: List<RenalDoseAdjustmentView>,
  val paediatricDoses: List<PaediatricDoseView>,
  val ageYears: Int? = null,
  val weightKg: Double? = null,
  val checkedAt: Instant,
  val resolvedDrugs: List<ResolvedDrugView> = emptyList(),
)

data class DrugSearchView(
  val id: UUID?,
  val code: String,
  val name: String,
  val genericName: String?,
  val brandName: String?,
  val strength: String?,
  val form: String?,
  val route: String?,
  val scheduleClass: String,
  val aliases: List<String> = emptyList(),
  val isAntibiotic: Boolean = false,
  val restrictedAntibiotic: Boolean = false,
  val isHighAlert: Boolean = false,
  val isChemo: Boolean = false,
  val matchReason: String? = null,
)
