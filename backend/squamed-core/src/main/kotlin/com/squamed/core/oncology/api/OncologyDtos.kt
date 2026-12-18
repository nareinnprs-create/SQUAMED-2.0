package com.squamed.core.oncology.api

import com.squamed.core.oncology.domain.ChemoOrder
import com.squamed.core.oncology.domain.ChemoOrderDrug
import com.squamed.core.oncology.domain.DaycareAdmission
import com.squamed.core.oncology.domain.InfusionRecord
import com.squamed.core.oncology.domain.OncologyDiagnosis
import com.squamed.core.oncology.domain.OncologyFollowUp
import com.squamed.core.oncology.domain.PreChemoChecklist
import com.squamed.core.oncology.domain.SupportiveMedication
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// -- diagnosis / staging --

data class DiagnosisCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val cancerType: String? = null,
  val primarySite: String? = null,
  val histology: String? = null,
  val icdCode: String? = null,
  val stagingSystem: String? = null,
  val tnmT: String? = null,
  val tnmN: String? = null,
  val tnmM: String? = null,
  val overallStage: String? = null,
  val grade: String? = null,
  val diagnosisDate: LocalDate? = null,
  val oncologistName: String? = null,
  val notes: String? = null,
)

data class DiagnosisUpdateDto(
  val status: String? = null,
  val overallStage: String? = null,
  val tnmT: String? = null,
  val tnmN: String? = null,
  val tnmM: String? = null,
  val grade: String? = null,
  val oncologistName: String? = null,
  val notes: String? = null,
)

data class DiagnosisView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val cancerType: String,
  val primarySite: String?,
  val histology: String?,
  val icdCode: String?,
  val stagingSystem: String?,
  val tnmT: String?,
  val tnmN: String?,
  val tnmM: String?,
  val overallStage: String?,
  val grade: String?,
  val diagnosisDate: LocalDate?,
  val oncologistName: String?,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OncologyDiagnosis) =
      DiagnosisView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        cancerType = entity.cancerType,
        primarySite = entity.primarySite,
        histology = entity.histology,
        icdCode = entity.icdCode,
        stagingSystem = entity.stagingSystem,
        tnmT = entity.tnmT,
        tnmN = entity.tnmN,
        tnmM = entity.tnmM,
        overallStage = entity.overallStage,
        grade = entity.grade,
        diagnosisDate = entity.diagnosisDate,
        oncologistName = entity.oncologistName,
        status = entity.status,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

// -- chemotherapy regimen / cycle orders --

data class ChemoOrderDrugDto(
  val drugName: String? = null,
  val dosePerM2: BigDecimal? = null,
  val doseMg: BigDecimal? = null,
  val doseUnit: String? = null,
  val route: String? = null,
  val infusionDurationMin: Int? = null,
  val dayNumber: Int? = null,
  val notes: String? = null,
)

data class ChemoOrderCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val diagnosisId: UUID? = null,
  val regimenName: String? = null,
  val regimenCode: String? = null,
  val cycleNumber: Int? = null,
  val totalCycles: Int? = null,
  val heightCm: Double? = null,
  val weightKg: Double? = null,
  val plannedDate: LocalDate? = null,
  val orderedByName: String? = null,
  val notes: String? = null,
  val drugs: List<ChemoOrderDrugDto> = emptyList(),
)

data class NextCycleDto(
  val plannedDate: LocalDate? = null,
  val heightCm: Double? = null,
  val weightKg: Double? = null,
  val orderedByName: String? = null,
)

data class ChemoOrderStatusDto(
  val status: String? = null,
)

data class ChemoOrderDrugView(
  val id: UUID?,
  val orderId: UUID,
  val drugName: String,
  val dosePerM2: BigDecimal?,
  val doseMg: BigDecimal?,
  val doseUnit: String,
  val route: String,
  val infusionDurationMin: Int?,
  val dayNumber: Int,
  val notes: String?,
) {
  companion object {
    fun from(entity: ChemoOrderDrug) =
      ChemoOrderDrugView(
        id = entity.id,
        orderId = entity.orderId,
        drugName = entity.drugName,
        dosePerM2 = entity.dosePerM2,
        doseMg = entity.doseMg,
        doseUnit = entity.doseUnit,
        route = entity.route,
        infusionDurationMin = entity.infusionDurationMin,
        dayNumber = entity.dayNumber,
        notes = entity.notes,
      )
  }
}

data class ChemoOrderView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val diagnosisId: UUID?,
  val regimenName: String,
  val regimenCode: String?,
  val cycleNumber: Int,
  val totalCycles: Int?,
  val heightCm: Double,
  val weightKg: Double,
  val bsaM2: BigDecimal,
  val plannedDate: LocalDate?,
  val status: String,
  val orderedByName: String?,
  val notes: String?,
  val drugs: List<ChemoOrderDrugView>,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(
      entity: ChemoOrder,
      drugs: List<ChemoOrderDrug>,
    ) = ChemoOrderView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      patientId = entity.patientId,
      diagnosisId = entity.diagnosisId,
      regimenName = entity.regimenName,
      regimenCode = entity.regimenCode,
      cycleNumber = entity.cycleNumber,
      totalCycles = entity.totalCycles,
      heightCm = entity.heightCm,
      weightKg = entity.weightKg,
      bsaM2 = entity.bsaM2,
      plannedDate = entity.plannedDate,
      status = entity.status,
      orderedByName = entity.orderedByName,
      notes = entity.notes,
      drugs = drugs.map { ChemoOrderDrugView.from(it) },
      createdAt = entity.createdAt,
      updatedAt = entity.updatedAt,
    )
  }
}

// -- pre-chemo checklist --

data class ChecklistCheckDto(
  val resultValue: String? = null,
  val notes: String? = null,
)

data class ChecklistItemView(
  val id: UUID?,
  val hospitalId: UUID?,
  val orderId: UUID,
  val itemCode: String,
  val itemName: String,
  val category: String,
  val required: Boolean,
  val checked: Boolean,
  val resultValue: String?,
  val notes: String?,
  val checkedBy: UUID?,
  val checkedAt: Instant?,
) {
  companion object {
    fun from(entity: PreChemoChecklist) =
      ChecklistItemView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        orderId = entity.orderId,
        itemCode = entity.itemCode,
        itemName = entity.itemName,
        category = entity.category,
        required = entity.required,
        checked = entity.checked,
        resultValue = entity.resultValue,
        notes = entity.notes,
        checkedBy = entity.checkedBy,
        checkedAt = entity.checkedAt,
      )
  }
}

// -- day-care admission / chair-bed assignment --

data class DaycareAdmissionCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val chemoOrderId: UUID? = null,
  val admissionNumber: String? = null,
  val unitName: String? = null,
  val resourceType: String? = null,
  val resourceLabel: String? = null,
  val attendingDoctor: String? = null,
  val admittedAt: Instant? = null,
  val notes: String? = null,
)

data class DaycareAssignDto(
  val resourceType: String? = null,
  val resourceLabel: String? = null,
)

data class DaycareStatusDto(
  val status: String? = null,
)

data class DaycareAdmissionView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val chemoOrderId: UUID?,
  val admissionNumber: String?,
  val unitName: String,
  val resourceType: String?,
  val resourceLabel: String?,
  val attendingDoctor: String?,
  val status: String,
  val admittedAt: Instant,
  val dischargedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DaycareAdmission) =
      DaycareAdmissionView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        chemoOrderId = entity.chemoOrderId,
        admissionNumber = entity.admissionNumber,
        unitName = entity.unitName,
        resourceType = entity.resourceType,
        resourceLabel = entity.resourceLabel,
        attendingDoctor = entity.attendingDoctor,
        status = entity.status,
        admittedAt = entity.admittedAt,
        dischargedAt = entity.dischargedAt,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

// -- infusion administration record --

data class InfusionCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val chemoOrderId: UUID? = null,
  val daycareAdmissionId: UUID? = null,
  val drugName: String? = null,
  val dose: String? = null,
  val doseMg: BigDecimal? = null,
  val rateMlPerHr: Double? = null,
  val route: String? = null,
  val startTime: Instant? = null,
  val notes: String? = null,
)

data class InfusionUpdateDto(
  val rateMlPerHr: Double? = null,
  val endTime: Instant? = null,
  val status: String? = null,
  val adverseReaction: String? = null,
  val reactionSeverity: String? = null,
  val reactionAction: String? = null,
  val notes: String? = null,
)

data class InfusionView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val chemoOrderId: UUID?,
  val daycareAdmissionId: UUID?,
  val drugName: String,
  val dose: String?,
  val doseMg: BigDecimal?,
  val rateMlPerHr: Double?,
  val route: String,
  val startTime: Instant,
  val endTime: Instant?,
  val status: String,
  val adverseReaction: String?,
  val reactionSeverity: String?,
  val reactionAction: String?,
  val administeredBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(entity: InfusionRecord) =
      InfusionView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        chemoOrderId = entity.chemoOrderId,
        daycareAdmissionId = entity.daycareAdmissionId,
        drugName = entity.drugName,
        dose = entity.dose,
        doseMg = entity.doseMg,
        rateMlPerHr = entity.rateMlPerHr,
        route = entity.route,
        startTime = entity.startTime,
        endTime = entity.endTime,
        status = entity.status,
        adverseReaction = entity.adverseReaction,
        reactionSeverity = entity.reactionSeverity,
        reactionAction = entity.reactionAction,
        administeredBy = entity.administeredBy,
        notes = entity.notes,
      )
  }
}

// -- supportive medications --

data class SupportiveMedCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val chemoOrderId: UUID? = null,
  val drugName: String? = null,
  val dose: String? = null,
  val route: String? = null,
  val frequency: String? = null,
  val status: String? = null,
  val givenAt: Instant? = null,
  val notes: String? = null,
)

data class SupportiveMedView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val chemoOrderId: UUID?,
  val drugName: String,
  val dose: String?,
  val route: String?,
  val frequency: String?,
  val status: String,
  val givenAt: Instant?,
  val givenBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(entity: SupportiveMedication) =
      SupportiveMedView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        chemoOrderId = entity.chemoOrderId,
        drugName = entity.drugName,
        dose = entity.dose,
        route = entity.route,
        frequency = entity.frequency,
        status = entity.status,
        givenAt = entity.givenAt,
        givenBy = entity.givenBy,
        notes = entity.notes,
      )
  }
}

// -- follow-up --

data class FollowUpCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val diagnosisId: UUID? = null,
  val chemoOrderId: UUID? = null,
  val followUpDate: LocalDate? = null,
  val purpose: String? = null,
  val clinicianName: String? = null,
  val notes: String? = null,
)

data class FollowUpStatusDto(
  val status: String? = null,
  val outcome: String? = null,
  val notes: String? = null,
)

data class FollowUpView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val diagnosisId: UUID?,
  val chemoOrderId: UUID?,
  val followUpDate: LocalDate,
  val purpose: String?,
  val clinicianName: String?,
  val status: String,
  val outcome: String?,
  val notes: String?,
) {
  companion object {
    fun from(entity: OncologyFollowUp) =
      FollowUpView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        diagnosisId = entity.diagnosisId,
        chemoOrderId = entity.chemoOrderId,
        followUpDate = entity.followUpDate,
        purpose = entity.purpose,
        clinicianName = entity.clinicianName,
        status = entity.status,
        outcome = entity.outcome,
        notes = entity.notes,
      )
  }
}
