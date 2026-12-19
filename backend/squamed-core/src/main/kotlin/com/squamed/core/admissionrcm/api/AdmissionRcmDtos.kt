package com.squamed.core.admissionrcm.api

import com.squamed.core.admissionrcm.domain.AdmissionBillingLink
import com.squamed.core.admissionrcm.domain.AdmissionConsent
import com.squamed.core.admissionrcm.domain.AdmissionDepositLink
import com.squamed.core.admissionrcm.domain.AdmissionEstimate
import com.squamed.core.admissionrcm.domain.AdmissionPackageLink
import com.squamed.core.admissionrcm.domain.AttendantPass
import com.squamed.core.admissionrcm.domain.ClaimDeduction
import com.squamed.core.admissionrcm.domain.CreditLedgerEntry
import com.squamed.core.admissionrcm.domain.CreditPatient
import com.squamed.core.admissionrcm.domain.DischargeClaimPacket
import com.squamed.core.admissionrcm.domain.DischargeException
import com.squamed.core.admissionrcm.domain.DoctorVisitCharge
import com.squamed.core.admissionrcm.domain.FinalBillReconciliation
import com.squamed.core.admissionrcm.domain.TreatingTeamMember
import com.squamed.core.admissionrcm.domain.WardStockIssue
import com.squamed.core.admissionrcm.domain.WardStockItem
import com.squamed.core.billing.api.RateCardDto
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class AdmissionPayerUpdateDto(
  val payerType: String? = null,
  val payerName: String? = null,
  val policyId: UUID? = null,
  val policyNumber: String? = null,
  val memberId: String? = null,
  val preauthId: UUID? = null,
  val preauthNumber: String? = null,
  val estimatedCost: BigDecimal? = null,
  val creditLimit: BigDecimal? = null,
)

data class AdmissionPackageSelectDto(
  val packageId: UUID? = null,
  val packageVersionId: UUID? = null,
  val packageCode: String? = null,
  val packageDays: Int? = null,
  val roomCategory: String? = null,
  val allowedRoomCategories: String? = null,
  val notes: String? = null,
)

data class PackageDeviationDto(
  val description: String,
  val category: String? = null,
  val amountInr: BigDecimal,
  val quantity: Int? = null,
  val reason: String,
)

data class AdmissionDepositCreateDto(
  val amountInr: BigDecimal,
  val method: String = "cash",
  val reference: String? = null,
  val notes: String? = null,
)

data class AdmissionDepositApplyDto(
  val invoiceId: UUID,
)

data class CreditPatientUpdateDto(
  val creditLimit: BigDecimal? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class CreditLedgerEntryDto(
  val entryType: String,
  val amountInr: BigDecimal,
  val reference: String? = null,
  val note: String? = null,
)

data class TreatingTeamCreateDto(
  val doctorId: UUID,
  val doctorName: String? = null,
  val role: String,
  val department: String? = null,
  val referralFrom: String? = null,
  val referralReason: String? = null,
)

data class DoctorVisitCreateDto(
  val doctorId: UUID? = null,
  val doctorName: String? = null,
  val visitDate: LocalDate? = null,
  val visitType: String? = null,
  val visitChargeInr: BigDecimal? = null,
  val notes: String? = null,
  val postCharge: Boolean? = null,
)

data class AttendantPassCreateDto(
  val attendantName: String,
  val relationship: String? = null,
  val phone: String? = null,
  val idProofType: String? = null,
  val idProofNumber: String? = null,
  val validUntil: Instant? = null,
  val notes: String? = null,
)

data class WardStockItemDto(
  val wardId: UUID? = null,
  val itemCode: String,
  val itemName: String,
  val category: String? = null,
  val unit: String? = null,
  val quantityOnHand: Int? = null,
  val reorderLevel: Int? = null,
  val isActive: Boolean? = null,
  val notes: String? = null,
)

data class WardStockIssueDto(
  val itemId: UUID,
  val quantity: Int = 1,
  val notes: String? = null,
)

data class EstimateGenerateDto(
  val packageAmount: BigDecimal? = null,
  val roomAmount: BigDecimal? = null,
  val doctorAmount: BigDecimal? = null,
  val otherAmount: BigDecimal? = null,
  val notes: String? = null,
  val expiresInDays: Int? = null,
)

data class PreauthClosureDto(
  val preauthId: UUID? = null,
  val preauthNumber: String? = null,
  val closureRef: String? = null,
  val status: String? = null,
  val approvedAmount: BigDecimal? = null,
  val closedAt: Instant? = null,
  val notes: String? = null,
)

data class DischargeSummarySubmitDto(
  val summaryText: String? = null,
  val followUpPlan: String? = null,
  val medicationsAtDischarge: String? = null,
  val instructions: String? = null,
  val icdCodes: List<String> = emptyList(),
)

data class ClaimPacketAssembleDto(
  val policyId: UUID? = null,
  val invoiceId: UUID? = null,
  val assembleClaim: Boolean? = null,
  val notes: String? = null,
)

data class ClaimDeductionDto(
  val entryType: String? = null,
  val code: String? = null,
  val reason: String,
  val amountInr: BigDecimal,
)

data class ClaimDeductionResolveDto(
  val status: String = "ACCEPTED",
  val resolutionNote: String? = null,
)

data class ClaimShareSplitDto(
  val insurerShare: BigDecimal,
  val patientShare: BigDecimal,
  val notes: String? = null,
)

data class FinalBillReconcileDto(
  val invoiceId: UUID? = null,
  val applyDeposits: Boolean? = null,
  val notes: String? = null,
)

data class DischargeExceptionDto(
  val dischargeType: String? = null,
  val riskConsentSigned: Boolean? = null,
  val riskConsentBy: String? = null,
  val riskConsentRelationship: String? = null,
  val riskConsentWitness: String? = null,
  val riskConsentNotes: String? = null,
  val deathSummary: String? = null,
  val causeOfDeath: String? = null,
  val deathDatetime: Instant? = null,
  val broughtDead: Boolean? = null,
  val broughtDeadAt: Instant? = null,
  val mlcNumber: String? = null,
  val manner: String? = null,
  val bodyHandoverTo: String? = null,
  val bodyHandoverRelationship: String? = null,
  val bodyHandoverIdProof: String? = null,
  val bodyHandoverAt: Instant? = null,
  val statutoryDeathRecordId: UUID? = null,
  val notes: String? = null,
)

data class AdmissionPayerView(
  val admissionId: UUID,
  val payerType: String,
  val payerName: String?,
  val policyId: UUID?,
  val policyNumber: String?,
  val memberId: String?,
  val preauthId: UUID?,
  val preauthNumber: String?,
  val estimatedCost: BigDecimal,
  val advanceDeposit: BigDecimal,
  val creditLimit: BigDecimal,
  val rateCardClass: String,
  val creditOutstanding: BigDecimal,
  val creditAvailable: BigDecimal,
)

data class AdmissionPackageView(
  val id: UUID?,
  val admissionId: UUID,
  val packageId: UUID?,
  val packageVersionId: UUID?,
  val packageCode: String,
  val packageName: String,
  val packageType: String?,
  val scheme: String?,
  val packagePrice: BigDecimal,
  val packageDays: Int,
  val inclusions: String?,
  val exclusions: String?,
  val roomCategory: String?,
  val allowedRoomCategories: String?,
  val status: String,
  val deviationAllowed: Boolean,
  val deviationAmount: BigDecimal,
  val deviationReason: String?,
  val selectedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: AdmissionPackageLink) =
      AdmissionPackageView(
        e.id,
        e.admissionId,
        e.packageId,
        e.packageVersionId,
        e.packageCode,
        e.packageName,
        e.packageType,
        e.scheme,
        e.packagePrice,
        e.packageDays,
        e.inclusions,
        e.exclusions,
        e.roomCategory,
        e.allowedRoomCategories,
        e.status,
        e.deviationAllowed,
        e.deviationAmount,
        e.deviationReason,
        e.selectedAt,
        e.notes,
      )
  }
}

data class AdmissionDepositView(
  val id: UUID?,
  val admissionId: UUID,
  val depositId: UUID?,
  val receiptNumber: String,
  val amount: BigDecimal,
  val method: String,
  val reference: String?,
  val status: String,
  val receivedAt: Instant?,
  val appliedInvoiceId: UUID?,
  val appliedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: AdmissionDepositLink) =
      AdmissionDepositView(
        e.id,
        e.admissionId,
        e.depositId,
        e.receiptNumber,
        e.amount,
        e.method,
        e.reference,
        e.status,
        e.receivedAt,
        e.appliedInvoiceId,
        e.appliedAt,
        e.notes,
      )
  }
}

data class CreditLedgerEntryView(
  val id: UUID?,
  val entryType: String,
  val amount: BigDecimal,
  val balanceAfter: BigDecimal,
  val reference: String?,
  val note: String?,
  val admissionId: UUID?,
  val recordedAt: Instant?,
) {
  companion object {
    fun from(e: CreditLedgerEntry) =
      CreditLedgerEntryView(
        e.id,
        e.entryType,
        e.amount,
        e.balanceAfter,
        e.reference,
        e.note,
        e.admissionId,
        e.recordedAt,
      )
  }
}

data class CreditPatientView(
  val patientId: UUID,
  val patientName: String?,
  val creditLimit: BigDecimal,
  val outstanding: BigDecimal,
  val available: BigDecimal,
  val status: String,
  val notes: String?,
  val entries: List<CreditLedgerEntryView> = emptyList(),
) {
  companion object {
    fun from(
      e: CreditPatient,
      patientName: String? = null,
      entries: List<CreditLedgerEntryView> = emptyList(),
    ) = CreditPatientView(
      e.patientId,
      patientName,
      e.creditLimit,
      e.outstanding,
      (e.creditLimit - e.outstanding).coerceAtLeast(BigDecimal.ZERO),
      e.status,
      e.notes,
      entries,
    )
  }
}

data class ConsultantOptionView(
  val id: UUID,
  val displayName: String,
  val email: String,
  val roles: List<String>,
)

data class TreatingTeamMemberView(
  val id: UUID?,
  val admissionId: UUID,
  val doctorId: UUID,
  val doctorName: String?,
  val role: String,
  val department: String?,
  val referralFrom: String?,
  val referralReason: String?,
  val active: Boolean,
  val addedAt: Instant?,
) {
  companion object {
    fun from(e: TreatingTeamMember) =
      TreatingTeamMemberView(
        e.id,
        e.admissionId,
        e.doctorId,
        e.doctorName,
        e.role,
        e.department,
        e.referralFrom,
        e.referralReason,
        e.active,
        e.addedAt,
      )
  }
}

data class DoctorVisitChargeView(
  val id: UUID?,
  val admissionId: UUID,
  val doctorId: UUID?,
  val doctorName: String?,
  val visitDate: LocalDate,
  val visitType: String,
  val visitCharge: BigDecimal,
  val chargeId: UUID?,
  val invoiceId: UUID?,
  val notes: String?,
  val billedAt: Instant?,
) {
  companion object {
    fun from(e: DoctorVisitCharge) =
      DoctorVisitChargeView(
        e.id,
        e.admissionId,
        e.doctorId,
        e.doctorName,
        e.visitDate,
        e.visitType,
        e.visitCharge,
        e.chargeId,
        e.invoiceId,
        e.notes,
        e.billedAt,
      )
  }
}

data class AttendantPassView(
  val id: UUID?,
  val admissionId: UUID,
  val passNumber: String,
  val attendantName: String,
  val relationship: String?,
  val phone: String?,
  val idProofType: String?,
  val idProofNumber: String?,
  val validFrom: Instant?,
  val validUntil: Instant?,
  val status: String,
  val issuedAt: Instant?,
  val returnedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: AttendantPass) =
      AttendantPassView(
        e.id,
        e.admissionId,
        e.passNumber,
        e.attendantName,
        e.relationship,
        e.phone,
        e.idProofType,
        e.idProofNumber,
        e.validFrom,
        e.validUntil,
        e.status,
        e.issuedAt,
        e.returnedAt,
        e.notes,
      )
  }
}

data class WardStockItemView(
  val id: UUID?,
  val hospitalId: UUID,
  val wardId: UUID?,
  val itemCode: String,
  val itemName: String,
  val category: String?,
  val unit: String,
  val quantityOnHand: Int,
  val reorderLevel: Int,
  val isActive: Boolean,
  val notes: String?,
) {
  companion object {
    fun from(e: WardStockItem) =
      WardStockItemView(
        e.id,
        e.hospitalId,
        e.wardId,
        e.itemCode,
        e.itemName,
        e.category,
        e.unit,
        e.quantityOnHand,
        e.reorderLevel,
        e.isActive,
        e.notes,
      )
  }
}

data class WardStockIssueView(
  val id: UUID?,
  val admissionId: UUID,
  val wardId: UUID?,
  val itemId: UUID,
  val itemName: String,
  val quantity: Int,
  val issuedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: WardStockIssue) =
      WardStockIssueView(
        e.id,
        e.admissionId,
        e.wardId,
        e.itemId,
        e.itemName,
        e.quantity,
        e.issuedAt,
        e.notes,
      )
  }
}

data class AdmissionBillingLinkView(
  val id: UUID?,
  val admissionId: UUID,
  val chargeId: UUID?,
  val invoiceId: UUID?,
  val packageVersionId: UUID?,
  val category: String?,
  val description: String?,
  val amount: BigDecimal,
  val includedInPackage: Boolean,
  val deviation: Boolean,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: AdmissionBillingLink) =
      AdmissionBillingLinkView(
        e.id,
        e.admissionId,
        e.chargeId,
        e.invoiceId,
        e.packageVersionId,
        e.category,
        e.description,
        e.amount,
        e.includedInPackage,
        e.deviation,
        e.createdAt,
      )
  }
}

data class AdmissionEstimateView(
  val id: UUID?,
  val admissionId: UUID,
  val estimateNumber: String,
  val packageAmount: BigDecimal,
  val roomAmount: BigDecimal,
  val doctorAmount: BigDecimal,
  val otherAmount: BigDecimal,
  val total: BigDecimal,
  val notes: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: AdmissionEstimate) =
      AdmissionEstimateView(
        e.id,
        e.admissionId,
        e.estimateNumber,
        e.packageAmount,
        e.roomAmount,
        e.doctorAmount,
        e.otherAmount,
        e.total,
        e.notes,
        e.createdAt,
      )
  }
}

data class AdmissionConsentView(
  val id: UUID?,
  val admissionId: UUID,
  val consentType: String,
  val language: String,
  val signedByName: String?,
  val relationship: String?,
  val witnessName: String?,
  val signedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: AdmissionConsent) =
      AdmissionConsentView(
        e.id,
        e.admissionId,
        e.consentType,
        e.language,
        e.signedByName,
        e.relationship,
        e.witnessName,
        e.signedAt,
        e.notes,
      )
  }
}

data class PackageVersionOptionView(
  val id: UUID?,
  val packageVersion: Int,
  val priceInr: BigDecimal,
  val effectiveFrom: LocalDate?,
  val isActive: Boolean,
)

data class PackageOptionView(
  val id: UUID?,
  val code: String,
  val name: String,
  val scheme: String?,
  val description: String?,
  val inclusions: String?,
  val exclusions: String?,
  val packageType: String?,
  val versions: List<PackageVersionOptionView> = emptyList(),
)

data class PayerOptionView(
  val id: UUID?,
  val code: String,
  val name: String,
  val payerType: String,
  val schemeCode: String?,
  val empanelmentId: String?,
)

data class PolicyOptionView(
  val id: UUID?,
  val patientId: UUID,
  val payerId: UUID,
  val payerName: String?,
  val policyNumber: String,
  val validFrom: LocalDate,
  val validTo: LocalDate?,
  val coverageLimit: BigDecimal,
  val status: String,
)

data class PreauthOptionView(
  val id: UUID?,
  val policyId: UUID,
  val patientId: UUID,
  val status: String,
  val requestedAmount: BigDecimal,
  val approvedAmount: BigDecimal?,
  val reason: String?,
  val requestedAt: Instant?,
)

data class AdmissionRcmOptionsView(
  val payerTypes: List<String>,
  val roomCategories: List<String>,
  val packages: List<PackageOptionView>,
  val rateCards: List<RateCardDto>,
  val consultants: List<ConsultantOptionView>,
  val payers: List<PayerOptionView>,
  val policies: List<PolicyOptionView>,
  val preauths: List<PreauthOptionView>,
)

data class DischargeClaimPacketView(
  val id: UUID?,
  val admissionId: UUID,
  val packetNumber: String,
  val policyId: UUID?,
  val preauthId: UUID?,
  val preauthClosureStatus: String,
  val preauthClosureRef: String?,
  val preauthClosureAmount: BigDecimal?,
  val preauthClosureAt: Instant?,
  val claimId: UUID?,
  val invoiceId: UUID?,
  val grossAmount: BigDecimal,
  val packageAmount: BigDecimal,
  val deductionAmount: BigDecimal,
  val shortPaymentAmount: BigDecimal,
  val insurerShare: BigDecimal,
  val patientShare: BigDecimal,
  val netPayable: BigDecimal,
  val status: String,
  val notes: String?,
  val assembledAt: Instant?,
  val submittedAt: Instant?,
  val deductions: List<ClaimDeductionView> = emptyList(),
) {
  companion object {
    fun from(
      e: DischargeClaimPacket,
      deductions: List<ClaimDeduction> = emptyList(),
    ) = DischargeClaimPacketView(
      e.id,
      e.admissionId,
      e.packetNumber,
      e.policyId,
      e.preauthId,
      e.preauthClosureStatus,
      e.preauthClosureRef,
      e.preauthClosureAmount,
      e.preauthClosureAt,
      e.claimId,
      e.invoiceId,
      e.grossAmount,
      e.packageAmount,
      e.deductionAmount,
      e.shortPaymentAmount,
      e.insurerShare,
      e.patientShare,
      e.netPayable,
      e.status,
      e.notes,
      e.assembledAt,
      e.submittedAt,
      deductions.map(ClaimDeductionView::from),
    )
  }
}

data class ClaimDeductionView(
  val id: UUID?,
  val entryType: String,
  val code: String?,
  val reason: String,
  val amount: BigDecimal,
  val status: String,
  val recordedAt: Instant?,
  val resolvedAt: Instant?,
  val resolutionNote: String?,
) {
  companion object {
    fun from(e: ClaimDeduction) =
      ClaimDeductionView(
        e.id,
        e.entryType,
        e.code,
        e.reason,
        e.amount,
        e.status,
        e.recordedAt,
        e.resolvedAt,
        e.resolutionNote,
      )
  }
}

data class FinalBillReconciliationView(
  val id: UUID?,
  val admissionId: UUID,
  val invoiceId: UUID?,
  val packetId: UUID?,
  val grossAmount: BigDecimal,
  val packageAmount: BigDecimal,
  val deviationAmount: BigDecimal,
  val deductionAmount: BigDecimal,
  val shortPaymentAmount: BigDecimal,
  val insurerShare: BigDecimal,
  val patientShare: BigDecimal,
  val depositHeld: BigDecimal,
  val depositApplied: BigDecimal,
  val amountPaid: BigDecimal,
  val balanceDue: BigDecimal,
  val status: String,
  val notes: String?,
  val reconciledAt: Instant?,
) {
  companion object {
    fun from(e: FinalBillReconciliation) =
      FinalBillReconciliationView(
        e.id,
        e.admissionId,
        e.invoiceId,
        e.packetId,
        e.grossAmount,
        e.packageAmount,
        e.deviationAmount,
        e.deductionAmount,
        e.shortPaymentAmount,
        e.insurerShare,
        e.patientShare,
        e.depositHeld,
        e.depositApplied,
        e.amountPaid,
        e.balanceDue,
        e.status,
        e.notes,
        e.reconciledAt,
      )
  }
}

data class DischargeExceptionView(
  val id: UUID?,
  val admissionId: UUID,
  val dischargeType: String,
  val riskConsentSigned: Boolean,
  val riskConsentBy: String?,
  val riskConsentRelationship: String?,
  val riskConsentWitness: String?,
  val riskConsentAt: Instant?,
  val riskConsentNotes: String?,
  val deathSummary: String?,
  val causeOfDeath: String?,
  val deathDatetime: Instant?,
  val broughtDead: Boolean,
  val broughtDeadAt: Instant?,
  val mlcNumber: String?,
  val bodyHandoverTo: String?,
  val bodyHandoverRelationship: String?,
  val bodyHandoverIdProof: String?,
  val bodyHandoverAt: Instant?,
  val statutoryDeathRecordId: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: DischargeException) =
      DischargeExceptionView(
        e.id,
        e.admissionId,
        e.dischargeType,
        e.riskConsentSigned,
        e.riskConsentBy,
        e.riskConsentRelationship,
        e.riskConsentWitness,
        e.riskConsentAt,
        e.riskConsentNotes,
        e.deathSummary,
        e.causeOfDeath,
        e.deathDatetime,
        e.broughtDead,
        e.broughtDeadAt,
        e.mlcNumber,
        e.bodyHandoverTo,
        e.bodyHandoverRelationship,
        e.bodyHandoverIdProof,
        e.bodyHandoverAt,
        e.statutoryDeathRecordId,
        e.notes,
      )
  }
}

data class AdmissionRcmSummaryView(
  val admissionId: UUID,
  val hospitalId: UUID,
  val patientId: UUID,
  val status: String,
  val payer: AdmissionPayerView,
  val packageLink: AdmissionPackageView?,
  val consent: AdmissionConsentView?,
  val deposits: List<AdmissionDepositView>,
  val credit: CreditPatientView?,
  val team: List<TreatingTeamMemberView>,
  val doctorVisits: List<DoctorVisitChargeView>,
  val attendantPasses: List<AttendantPassView>,
  val exception: DischargeExceptionView?,
  val claimPacket: DischargeClaimPacketView?,
  val reconciliation: FinalBillReconciliationView?,
  val estimate: AdmissionEstimateView?,
  val billingLinks: List<AdmissionBillingLinkView>,
  val wardStockIssues: List<WardStockIssueView>,
  val housekeepingStatus: String?,
)

data class PrintLineView(
  val label: String,
  val value: String,
)

data class PrintSectionView(
  val heading: String,
  val lines: List<PrintLineView>,
)

data class PrintDocumentView(
  val documentType: String,
  val title: String,
  val hospitalName: String?,
  val patientName: String?,
  val mrn: String?,
  val admissionId: UUID,
  val generatedAt: Instant,
  val sections: List<PrintSectionView>,
)
