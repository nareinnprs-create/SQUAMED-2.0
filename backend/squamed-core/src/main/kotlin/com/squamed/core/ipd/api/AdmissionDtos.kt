package com.squamed.core.ipd.api

import com.squamed.core.ipd.domain.Admission
import com.squamed.core.ipd.domain.AdmissionTransfer
import com.squamed.core.ipd.domain.Attendant
import com.squamed.core.ipd.domain.DischargeSummary
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class AdmissionCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val visitId: UUID? = null,
  val admissionType: String? = null,
  val bedId: UUID? = null,
  val wardId: UUID? = null,
  val roomId: UUID? = null,
  val attendingDoctorId: UUID? = null,
  val admissionDiagnosis: String? = null,
  val source: String? = null,
  // 04.01 IPC isolation requirement for allocation.
  val isolationType: String? = null,
  // Indian admission RCM: payer/scheme, policy/preauth, package, deposit/credit, consultants, consent.
  val payerType: String? = null,
  val payerName: String? = null,
  val policyId: UUID? = null,
  val policyNumber: String? = null,
  val memberId: String? = null,
  val preauthId: UUID? = null,
  val preauthNumber: String? = null,
  val packageId: UUID? = null,
  val packageVersionId: UUID? = null,
  val packageCode: String? = null,
  val packageDays: Int? = null,
  val roomCategory: String? = null,
  val allowedRoomCategories: String? = null,
  val estimatedCost: BigDecimal? = null,
  val advanceDeposit: BigDecimal? = null,
  val advanceDepositMethod: String? = null,
  val advanceDepositReference: String? = null,
  val creditLimit: BigDecimal? = null,
  val admittingConsultantId: UUID? = null,
  val treatingConsultantId: UUID? = null,
  val admissionConsentSigned: Boolean? = null,
  val admissionConsentByName: String? = null,
  val admissionConsentRelationship: String? = null,
  val admissionConsentWitness: String? = null,
  val admissionConsentLanguage: String? = null,
)

data class AdmissionTransferDto(
  val toBedId: UUID? = null,
  val reason: String? = null,
)

data class AdmissionDischargeDto(
  val dischargeType: String? = null,
  val dischargeNotes: String? = null,
  val summaryText: String? = null,
  val followUpPlan: String? = null,
  val medicationsAtDischarge: String? = null,
  val instructions: String? = null,
)

data class DischargeSummaryUpsertDto(
  val summaryText: String? = null,
  val followUpPlan: String? = null,
  val medicationsAtDischarge: String? = null,
  val instructions: String? = null,
)

data class AttendantCreateDto(
  val name: String? = null,
  val relationship: String? = null,
  val phone: String? = null,
  val notes: String? = null,
)

data class AdmissionView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val admissionType: String,
  val status: String,
  val bedId: UUID?,
  val wardId: UUID?,
  val roomId: UUID?,
  val attendingDoctorId: UUID?,
  val admissionDiagnosis: String?,
  val source: String,
  val admittedAt: Instant?,
  val admittedBy: UUID?,
  val dischargedAt: Instant?,
  val dischargeType: String?,
  val dischargeNotes: String?,
  val expectedDischargeAt: Instant?,
  val isolationType: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val patientName: String? = null,
  val payerType: String = "cash",
  val payerName: String? = null,
  val policyId: UUID? = null,
  val policyNumber: String? = null,
  val memberId: String? = null,
  val preauthId: UUID? = null,
  val preauthNumber: String? = null,
  val packageId: UUID? = null,
  val packageVersionId: UUID? = null,
  val packageCode: String? = null,
  val estimatedCost: BigDecimal = BigDecimal.ZERO,
  val advanceDeposit: BigDecimal = BigDecimal.ZERO,
  val creditLimit: BigDecimal = BigDecimal.ZERO,
  val admittingConsultantId: UUID? = null,
  val treatingConsultantId: UUID? = null,
  val roomCategory: String? = null,
  val admissionConsentSigned: Boolean = false,
  val admissionConsentAt: Instant? = null,
  val admissionConsentByName: String? = null,
) {
  companion object {
    fun from(
      entity: Admission,
      patientName: String? = null,
    ) = AdmissionView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      patientId = entity.patientId,
      admissionType = entity.admissionType,
      status = entity.status,
      bedId = entity.bedId,
      wardId = entity.wardId,
      roomId = entity.roomId,
      attendingDoctorId = entity.attendingDoctorId,
      admissionDiagnosis = entity.admissionDiagnosis,
      source = entity.source,
      admittedAt = entity.admittedAt,
      admittedBy = entity.admittedBy,
      dischargedAt = entity.dischargedAt,
      dischargeType = entity.dischargeType,
      dischargeNotes = entity.dischargeNotes,
      expectedDischargeAt = entity.expectedDischargeAt,
      isolationType = entity.isolationType,
      createdAt = entity.createdAt,
      updatedAt = entity.updatedAt,
      patientName = patientName,
      payerType = entity.payerType,
      payerName = entity.payerName,
      policyId = entity.policyId,
      policyNumber = entity.policyNumber,
      memberId = entity.memberId,
      preauthId = entity.preauthId,
      preauthNumber = entity.preauthNumber,
      packageId = entity.packageId,
      packageVersionId = entity.packageVersionId,
      packageCode = entity.packageCode,
      estimatedCost = entity.estimatedCost,
      advanceDeposit = entity.advanceDeposit,
      creditLimit = entity.creditLimit,
      admittingConsultantId = entity.admittingConsultantId,
      treatingConsultantId = entity.treatingConsultantId,
      roomCategory = entity.roomCategory,
      admissionConsentSigned = entity.admissionConsentSigned,
      admissionConsentAt = entity.admissionConsentAt,
      admissionConsentByName = entity.admissionConsentByName,
    )
  }
}

data class AdmissionTransferView(
  val id: UUID?,
  val admissionId: UUID?,
  val fromBedId: UUID?,
  val toBedId: UUID?,
  val reason: String?,
  val transferredAt: Instant?,
  val transferredBy: UUID?,
) {
  companion object {
    fun from(entity: AdmissionTransfer) =
      AdmissionTransferView(
        id = entity.id,
        admissionId = entity.admissionId,
        fromBedId = entity.fromBedId,
        toBedId = entity.toBedId,
        reason = entity.reason,
        transferredAt = entity.transferredAt,
        transferredBy = entity.transferredBy,
      )
  }
}

data class DischargeSummaryView(
  val id: UUID?,
  val admissionId: UUID?,
  val summaryText: String?,
  val followUpPlan: String?,
  val medicationsAtDischarge: String?,
  val instructions: String?,
  val preparedBy: UUID?,
  val preparedAt: Instant?,
  val status: String,
  val icdCodes: List<String>,
  val signedBy: UUID?,
  val signedAt: Instant?,
  val submittedBy: UUID? = null,
  val submittedAt: Instant? = null,
) {
  companion object {
    fun from(entity: DischargeSummary) =
      DischargeSummaryView(
        id = entity.id,
        admissionId = entity.admissionId,
        summaryText = entity.summaryText,
        followUpPlan = entity.followUpPlan,
        medicationsAtDischarge = entity.medicationsAtDischarge,
        instructions = entity.instructions,
        preparedBy = entity.preparedBy,
        preparedAt = entity.preparedAt,
        status = entity.status,
        icdCodes =
          entity.icdCodes
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() } ?: emptyList(),
        signedBy = entity.signedBy,
        signedAt = entity.signedAt,
        submittedBy = entity.submittedBy,
        submittedAt = entity.submittedAt,
      )
  }
}

data class AttendantView(
  val id: UUID?,
  val admissionId: UUID?,
  val name: String,
  val relationship: String?,
  val phone: String?,
  val notes: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: Attendant) =
      AttendantView(
        id = entity.id,
        admissionId = entity.admissionId,
        name = entity.name,
        relationship = entity.relationship,
        phone = entity.phone,
        notes = entity.notes,
        createdAt = entity.createdAt,
      )
  }
}

// 04.01 admission + bed management surfaces.
data class PlanDischargeDto(
  val expectedDischargeAt: Instant,
)

data class SummarySignDto(
  val icdCodes: List<String> = emptyList(),
)

data class DischargeChecklistView(
  val admissionId: UUID,
  val pharmacyReturnDone: Boolean,
  val pharmacyReturnAt: Instant?,
  val finalBillVerified: Boolean,
  val completedBy: UUID?,
  val completedAt: Instant?,
  val preauthClosureDone: Boolean = false,
  val preauthClosureAt: Instant? = null,
  val summarySubmitted: Boolean = false,
  val summarySubmittedAt: Instant? = null,
  val claimPacketAssembled: Boolean = false,
  val claimPacketAt: Instant? = null,
  val shareSplitDone: Boolean = false,
  val shareSplitAt: Instant? = null,
  val finalBillReconciled: Boolean = false,
  val finalBillReconciledAt: Instant? = null,
  val riskConsentDone: Boolean = false,
  val riskConsentAt: Instant? = null,
  val deathSummaryDone: Boolean = false,
  val deathSummaryAt: Instant? = null,
  val bodyHandoverDone: Boolean = false,
  val bodyHandoverAt: Instant? = null,
  val attendantPassReturned: Boolean = false,
  val attendantPassReturnedAt: Instant? = null,
) {
  companion object {
    fun from(entity: com.squamed.core.ipd.domain.DischargeChecklist) =
      DischargeChecklistView(
        entity.admissionId,
        entity.pharmacyReturnDone,
        entity.pharmacyReturnAt,
        entity.finalBillVerified,
        entity.completedBy,
        entity.completedAt,
        entity.preauthClosureDone,
        entity.preauthClosureAt,
        entity.summarySubmitted,
        entity.summarySubmittedAt,
        entity.claimPacketAssembled,
        entity.claimPacketAt,
        entity.shareSplitDone,
        entity.shareSplitAt,
        entity.finalBillReconciled,
        entity.finalBillReconciledAt,
        entity.riskConsentDone,
        entity.riskConsentAt,
        entity.deathSummaryDone,
        entity.deathSummaryAt,
        entity.bodyHandoverDone,
        entity.bodyHandoverAt,
        entity.attendantPassReturned,
        entity.attendantPassReturnedAt,
      )
  }
}

data class WardOptionView(
  val id: UUID,
  val name: String,
  val code: String? = null,
)

data class BedBoardRowView(
  val bedId: UUID?,
  val label: String,
  val wardId: UUID?,
  val roomId: UUID?,
  val status: String,
  val isolationType: String,
  val genderPolicy: String,
  val admissionId: UUID?,
  val patientId: UUID?,
  val admittedAt: Instant?,
  val patientName: String? = null,
  val roomCategory: String? = null,
  val bedType: String? = null,
)

// 04.08 IPD billing + dietary.
data class RoomChargeRequestDto(
  val hours: Int? = null,
  val unitPriceInr: java.math.BigDecimal? = null,
)

data class DietOrderRequestDto(
  val dietType: String,
  val restrictions: String? = null,
  val notes: String? = null,
)

data class DietOrderView(
  val id: UUID?,
  val hospitalId: UUID,
  val admissionId: UUID,
  val patientId: UUID,
  val dietType: String,
  val restrictions: String?,
  val notes: String?,
  val isActive: Boolean,
  val orderedAt: Instant?,
) {
  companion object {
    fun from(entity: com.squamed.core.ipd.domain.DietOrder) =
      DietOrderView(
        entity.id,
        entity.hospitalId,
        entity.admissionId,
        entity.patientId,
        entity.dietType,
        entity.restrictions,
        entity.notes,
        entity.isActive,
        entity.orderedAt,
      )
  }
}

data class DietManifestRowView(
  val admissionId: UUID,
  val patientId: UUID,
  val patientName: String,
  val dietType: String,
  val restrictions: String?,
  val notes: String?,
  val dietOrderId: UUID? = null,
)

data class AdmissionRequestCreateDto(
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val reason: String? = null,
  val priority: String? = null,
)

data class AdmissionRequestCompleteDto(
  val bedId: UUID? = null,
  val wardId: UUID? = null,
  val roomId: UUID? = null,
  val admissionType: String? = null,
  val attendingDoctorId: UUID? = null,
  val admissionDiagnosis: String? = null,
  val isolationType: String? = null,
  val note: String? = null,
  val payerType: String? = null,
  val payerName: String? = null,
  val policyId: UUID? = null,
  val policyNumber: String? = null,
  val memberId: String? = null,
  val preauthId: UUID? = null,
  val preauthNumber: String? = null,
  val packageId: UUID? = null,
  val packageVersionId: UUID? = null,
  val packageCode: String? = null,
  val packageDays: Int? = null,
  val roomCategory: String? = null,
  val allowedRoomCategories: String? = null,
  val estimatedCost: BigDecimal? = null,
  val advanceDeposit: BigDecimal? = null,
  val advanceDepositMethod: String? = null,
  val advanceDepositReference: String? = null,
  val creditLimit: BigDecimal? = null,
  val admittingConsultantId: UUID? = null,
  val treatingConsultantId: UUID? = null,
  val admissionConsentSigned: Boolean? = null,
  val admissionConsentByName: String? = null,
  val admissionConsentRelationship: String? = null,
  val admissionConsentWitness: String? = null,
  val admissionConsentLanguage: String? = null,
)

data class AdmissionRequestView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val encounterId: UUID?,
  val reason: String?,
  val priority: String,
  val status: String,
  val requestedBy: UUID,
  val decidedBy: UUID?,
  val decidedAt: Instant?,
  val admissionId: UUID?,
  val note: String?,
  val createdAt: Instant?,
  val patientName: String? = null,
) {
  companion object {
    fun from(
      r: com.squamed.core.ipd.domain.AdmissionRequest,
      patientName: String? = null,
    ) = AdmissionRequestView(
      id = r.id,
      hospitalId = r.hospitalId,
      patientId = r.patientId,
      encounterId = r.encounterId,
      reason = r.reason,
      priority = r.priority,
      status = r.status,
      requestedBy = r.requestedBy,
      decidedBy = r.decidedBy,
      decidedAt = r.decidedAt,
      admissionId = r.admissionId,
      note = r.note,
      createdAt = r.createdAt,
      patientName = patientName,
    )
  }
}

data class AdmissionRequestCancelDto(
  val note: String? = null,
)
