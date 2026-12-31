package com.squamed.core.billing.api

import com.squamed.core.billing.domain.Charge
import com.squamed.core.billing.domain.Invoice
import com.squamed.core.billing.domain.InvoiceLine
import com.squamed.core.billing.domain.Payment
import com.squamed.core.billing.domain.TariffItem
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class TariffDto(
  val id: UUID? = null,
  val hospitalId: UUID? = null,
  val code: String? = null,
  val name: String? = null,
  val category: String? = null,
  val priceInr: BigDecimal? = null,
  val insuranceApplicable: Boolean? = null,
  val isActive: Boolean? = null,
  val hsnCode: String? = null,
) {
  companion object {
    fun from(entity: TariffItem) =
      TariffDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        code = entity.code,
        name = entity.name,
        category = entity.category,
        priceInr = entity.priceInr,
        insuranceApplicable = entity.insuranceApplicable,
        isActive = entity.isActive,
        hsnCode = entity.hsnCode,
      )
  }
}

data class PostChargeDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val visitId: UUID? = null,
  val encounterId: UUID? = null,
  val admissionId: UUID? = null,
  val chargeCode: String? = null,
  val chargeName: String? = null,
  val category: String? = null,
  val quantity: Int? = null,
  val unitPriceInr: BigDecimal? = null,
  val insuranceClaimable: Boolean? = null,
  // 03.01: manual ledger entries are audited with a mandatory reason.
  val reason: String? = null,
  // 03.02: package code pins the active package version at capture time.
  val packageCode: String? = null,
  // 03.03: explicit tax classification + HSN/SAC (defaults by category when omitted).
  val taxCategory: String? = null,
  val hsnCode: String? = null,
  // Idempotency for system-posted charges (room rent): one charge per source.
  val sourceEventId: UUID? = null,
)

data class ChargeView(
  val id: UUID?,
  val hospitalId: UUID?,
  val visitId: UUID?,
  val encounterId: UUID?,
  val patientId: UUID,
  val chargeCode: String?,
  val admissionId: UUID? = null,
  val chargeName: String,
  val category: String?,
  val quantity: Int,
  val unitPriceInr: BigDecimal,
  val totalInr: BigDecimal,
  val status: String,
  val insuranceClaimable: Boolean,
  val postedBy: UUID?,
  val postedAt: Instant,
  val referenceType: String?,
  val referenceId: UUID?,
  // 03.01 ledger provenance.
  val sourceEventId: UUID?,
  val entryMode: String,
  val entryReason: String?,
  val packageVersionId: UUID?,
  val taxCategory: String,
  val hsnCode: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: Charge) =
      ChargeView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        visitId = entity.visitId,
        encounterId = entity.encounterId,
        patientId = entity.patientId,
        chargeCode = entity.chargeCode,
        admissionId = entity.admissionId,
        chargeName = entity.chargeName,
        category = entity.category,
        quantity = entity.quantity,
        unitPriceInr = entity.unitPriceInr,
        totalInr = entity.totalInr,
        status = entity.status,
        insuranceClaimable = entity.insuranceClaimable,
        postedBy = entity.postedBy,
        postedAt = entity.postedAt,
        referenceType = entity.referenceType,
        referenceId = entity.referenceId,
        sourceEventId = entity.sourceEventId,
        entryMode = entity.entryMode,
        entryReason = entity.entryReason,
        packageVersionId = entity.packageVersionId,
        taxCategory = entity.taxCategory,
        hsnCode = entity.hsnCode,
        createdAt = entity.createdAt,
      )
  }
}

data class IssueInvoiceDto(
  val patientId: UUID? = null,
  val visitId: UUID? = null,
  val encounterId: UUID? = null,
  // Explicit charge selection; when visitId is null only charges with no visit/encounter are swept.
  val chargeIds: List<UUID>? = null,
  val discountInr: BigDecimal? = null,
  // OP or IP: the same patient can hold both, and the desk must not mix them.
  val invoiceType: String? = null,
  // 03.02: payer class drives rate-card repricing; discounts need a reason and >10% needs approval.
  val payerClass: String? = null,
  val discountReason: String? = null,
)

data class InvoiceView(
  val id: UUID?,
  val hospitalId: UUID?,
  val visitId: UUID?,
  val invoiceType: String = "OP",
  val patientId: UUID,
  val invoiceNumber: String,
  val subtotalInr: BigDecimal,
  val discountInr: BigDecimal,
  val taxInr: BigDecimal,
  val totalInr: BigDecimal,
  val amountPaidInr: BigDecimal,
  val amountDueInr: BigDecimal,
  val status: String,
  val currency: String,
  val insuranceClaimStatus: String?,
  val payerClass: String,
  val discountReason: String?,
  // 03.03: invoice crossed the hospital e-invoicing threshold.
  @get:com.fasterxml.jackson.annotation.JsonProperty("eInvoiceRequired")
  val eInvoiceRequired: Boolean,
  val issuedAt: Instant,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: Invoice) =
      InvoiceView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        visitId = entity.visitId,
        invoiceType = entity.invoiceType,
        patientId = entity.patientId,
        invoiceNumber = entity.invoiceNumber,
        subtotalInr = entity.subtotalInr,
        discountInr = entity.discountInr,
        taxInr = entity.taxInr,
        totalInr = entity.totalInr,
        amountPaidInr = entity.amountPaidInr,
        amountDueInr = entity.amountDueInr,
        status = entity.status,
        currency = entity.currency,
        insuranceClaimStatus = entity.insuranceClaimStatus,
        payerClass = entity.payerClass,
        discountReason = entity.discountReason,
        eInvoiceRequired = entity.eInvoiceRequired,
        issuedAt = entity.issuedAt,
        createdAt = entity.createdAt,
      )
  }
}

data class InvoiceLineView(
  val description: String,
  val quantity: Int,
  val unitPriceInr: BigDecimal,
  val totalInr: BigDecimal,
  val discountInr: BigDecimal = BigDecimal.ZERO,
  val basePriceInr: BigDecimal?,
  val rateCardId: UUID?,
  val hsnCode: String? = null,
) {
  companion object {
    fun from(entity: InvoiceLine) =
      InvoiceLineView(
        description = entity.description,
        quantity = entity.quantity,
        unitPriceInr = entity.unitPriceInr,
        totalInr = entity.totalInr,
        discountInr = entity.discountInr,
        basePriceInr = entity.basePriceInr,
        rateCardId = entity.rateCardId,
        hsnCode = entity.hsnCode,
      )
  }
}

data class PaymentCreateDto(
  val method: String? = null,
  val amountInr: BigDecimal? = null,
  val reference: String? = null,
  val counterCode: String? = null,
  val counterName: String? = null,
)

data class PaymentView(
  val id: UUID?,
  val invoiceId: UUID,
  val patientId: UUID,
  val amountInr: BigDecimal,
  val method: String,
  val reference: String?,
  val status: String,
  val receivedBy: UUID?,
  val receivedAt: Instant,
  val createdAt: Instant?,
  val counterCode: String? = null,
  val counterName: String? = null,
) {
  companion object {
    fun from(entity: Payment) =
      PaymentView(
        id = entity.id,
        invoiceId = entity.invoiceId,
        patientId = entity.patientId,
        amountInr = entity.amountInr,
        method = entity.method,
        reference = entity.reference,
        status = entity.status,
        receivedBy = entity.receivedBy,
        receivedAt = entity.receivedAt,
        createdAt = entity.createdAt,
        counterCode = entity.counterCode,
        counterName = entity.counterName,
      )
  }
}

data class InvoiceDetailView(
  val invoice: InvoiceView,
  val lines: List<InvoiceLineView>,
  val payments: List<PaymentView>,
  val taxLines: List<TaxLineView> = emptyList(),
  val creditNotes: List<CreditNoteView> = emptyList(),
) {
  companion object {
    fun from(
      invoice: Invoice,
      lines: List<InvoiceLine>,
      payments: List<Payment>,
      taxLines: List<com.squamed.core.billing.domain.TaxLine> = emptyList(),
      creditNotes: List<com.squamed.core.billing.domain.CreditNote> = emptyList(),
    ) = InvoiceDetailView(
      invoice = InvoiceView.from(invoice),
      lines = lines.map { InvoiceLineView.from(it) },
      payments = payments.map { PaymentView.from(it) },
      taxLines = taxLines.map { TaxLineView.from(it) },
      creditNotes = creditNotes.map { CreditNoteView.from(it) },
    )
  }
}

data class CancelInvoiceDto(
  val reason: String? = null,
)

// 03.02 billing engine surfaces.
data class RateCardDto(
  val id: UUID? = null,
  val hospitalId: UUID? = null,
  val payerClass: String,
  val code: String,
  val priceInr: java.math.BigDecimal,
  val isActive: Boolean = true,
) {
  companion object {
    fun from(entity: com.squamed.core.billing.domain.RateCard) =
      RateCardDto(entity.id, entity.hospitalId, entity.payerClass, entity.code, entity.priceInr, entity.isActive)
  }
}

data class PackageDto(
  val id: UUID? = null,
  val hospitalId: UUID? = null,
  val code: String,
  val name: String,
  // H3.4: PMJAY | CGHS | STATE_SCHEME | null.
  val scheme: String? = null,
  val isActive: Boolean = true,
  val versions: List<PackageVersionDto> = emptyList(),
  // M16: package builder content.
  val description: String? = null,
  val inclusions: String? = null,
  val exclusions: String? = null,
  val packageType: String? = "GENERAL",
) {
  companion object {
    fun from(
      entity: com.squamed.core.billing.domain.BillingPackage,
      versions: List<com.squamed.core.billing.domain.PackageVersion>,
    ) = PackageDto(
      entity.id,
      entity.hospitalId,
      entity.code,
      entity.name,
      entity.scheme,
      entity.isActive,
      versions.map { PackageVersionDto.from(it) },
      entity.description,
      entity.inclusions,
      entity.exclusions,
      entity.packageType,
    )
  }
}

data class PackageVersionDto(
  val id: UUID? = null,
  val packageId: UUID,
  val packageVersion: Int,
  val priceInr: java.math.BigDecimal,
  val effectiveFrom: java.time.LocalDate? = null,
  val isActive: Boolean = true,
) {
  companion object {
    fun from(entity: com.squamed.core.billing.domain.PackageVersion) =
      PackageVersionDto(entity.id, entity.packageId, entity.packageVersion, entity.priceInr, entity.effectiveFrom, entity.isActive)
  }
}

data class PackageVersionRequestDto(
  val packageVersion: Int? = null,
  val priceInr: java.math.BigDecimal? = null,
  val effectiveFrom: java.time.LocalDate? = null,
)

data class EstimateItemDto(
  val code: String,
  val name: String,
  val quantity: Int = 1,
  val unitPriceInr: java.math.BigDecimal,
)

data class EstimateRequestDto(
  val patientId: UUID,
  val encounterId: UUID? = null,
  val hospitalId: UUID? = null,
  val items: List<EstimateItemDto> = emptyList(),
  val expiresInDays: Int? = null,
)

data class EstimateView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val encounterId: UUID?,
  val estimateNumber: String,
  val totalInr: java.math.BigDecimal,
  val status: String,
  val expiresAt: Instant?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: com.squamed.core.billing.domain.Estimate) =
      EstimateView(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.encounterId,
        entity.estimateNumber,
        entity.totalInr,
        entity.status,
        entity.expiresAt,
        entity.createdAt,
      )
  }
}

data class DepositRequestDto(
  val patientId: UUID,
  val hospitalId: UUID? = null,
  val amountInr: java.math.BigDecimal,
  val method: String,
  val reference: String? = null,
)

data class DepositApplyDto(
  val invoiceId: UUID,
)

data class DepositRefundDto(
  val amountInr: java.math.BigDecimal,
  val reason: String,
)

data class DepositView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val amountInr: java.math.BigDecimal,
  val method: String,
  val reference: String?,
  val status: String,
  val receivedBy: UUID?,
  val receivedAt: Instant,
  val appliedInvoiceId: UUID?,
  val appliedAt: Instant?,
  val appliedAmountInr: java.math.BigDecimal = java.math.BigDecimal.ZERO,
  val refundedAmountInr: java.math.BigDecimal = java.math.BigDecimal.ZERO,
  val remainingAmountInr: java.math.BigDecimal = java.math.BigDecimal.ZERO,
) {
  companion object {
    fun from(entity: com.squamed.core.billing.domain.Deposit) =
      DepositView(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.amountInr,
        entity.method,
        entity.reference,
        entity.status,
        entity.receivedBy,
        entity.receivedAt,
        entity.appliedInvoiceId,
        entity.appliedAt,
        entity.appliedAmountInr,
        entity.refundedAmountInr,
        entity.amountInr
          .subtract(entity.appliedAmountInr)
          .subtract(entity.refundedAmountInr)
          .coerceAtLeast(java.math.BigDecimal.ZERO),
      )
  }
}

// 03.03 tax engine surfaces.
data class TaxProfileDto(
  val id: UUID? = null,
  val hospitalId: UUID,
  val gstin: String? = null,
  val stateCode: String? = null,
  val isGstRegistered: Boolean = true,
  val eInvoiceThresholdInr: java.math.BigDecimal? = null,
) {
  companion object {
    fun from(entity: com.squamed.core.billing.domain.HospitalTaxProfile) =
      TaxProfileDto(entity.id, entity.hospitalId, entity.gstin, entity.stateCode, entity.isGstRegistered, entity.eInvoiceThresholdInr)
  }
}

data class TaxLineView(
  val hsnCode: String?,
  val taxCategory: String,
  val taxableInr: java.math.BigDecimal,
  val ratePct: java.math.BigDecimal,
  val taxInr: java.math.BigDecimal,
  val isExempt: Boolean,
) {
  companion object {
    fun from(entity: com.squamed.core.billing.domain.TaxLine) =
      TaxLineView(entity.hsnCode, entity.taxCategory, entity.taxableInr, entity.ratePct, entity.taxInr, entity.isExempt)
  }
}

data class CreditNoteRequestDto(
  val amountInr: java.math.BigDecimal,
  val reason: String,
)

data class CreditNoteView(
  val id: UUID?,
  val invoiceId: UUID,
  val noteNumber: String,
  val amountInr: java.math.BigDecimal,
  val reason: String,
  val status: String,
  val issuedBy: UUID?,
  val issuedAt: Instant,
) {
  companion object {
    fun from(entity: com.squamed.core.billing.domain.CreditNote) =
      CreditNoteView(entity.id, entity.invoiceId, entity.noteNumber, entity.amountInr, entity.reason, entity.status, entity.issuedBy, entity.issuedAt)
  }
}

// 03.06 collections + GL export surfaces.
data class CashupOpenDto(
  val hospitalId: UUID? = null,
  val openingFloatInr: java.math.BigDecimal = java.math.BigDecimal.ZERO,
  val counterCode: String? = null,
  val counterName: String? = null,
)

data class CashupCloseDto(
  val countedCashInr: java.math.BigDecimal,
  val note: String? = null,
)

data class CashupView(
  val id: UUID?,
  val hospitalId: UUID,
  val cashierId: UUID,
  val openedAt: Instant,
  val closedAt: Instant?,
  val openingFloatInr: java.math.BigDecimal,
  val cashCollectedInr: java.math.BigDecimal,
  val countedCashInr: java.math.BigDecimal?,
  val varianceInr: java.math.BigDecimal?,
  val status: String,
  val note: String?,
  val counterCode: String? = null,
  val counterName: String? = null,
  val totalCollectedInr: java.math.BigDecimal = java.math.BigDecimal.ZERO,
  val methodBreakdown: com.fasterxml.jackson.databind.JsonNode? = null,
) {
  companion object {
    fun from(entity: com.squamed.core.billing.domain.ShiftCashup) =
      CashupView(
        entity.id,
        entity.hospitalId,
        entity.cashierId,
        entity.openedAt,
        entity.closedAt,
        entity.openingFloatInr,
        entity.cashCollectedInr,
        entity.countedCashInr,
        entity.varianceInr,
        entity.status,
        entity.note,
        entity.counterCode,
        entity.counterName,
        entity.totalCollectedInr,
        entity.methodBreakdown,
      )
  }
}

data class ReconRequestDto(
  val hospitalId: UUID? = null,
  val method: String,
  val periodStart: Instant,
  val periodEnd: Instant,
  val statementTotalInr: java.math.BigDecimal,
)

data class ReconView(
  val id: UUID?,
  val hospitalId: UUID,
  val method: String,
  val periodStart: Instant,
  val periodEnd: Instant,
  val statementTotalInr: java.math.BigDecimal,
  val recordedTotalInr: java.math.BigDecimal,
  val varianceInr: java.math.BigDecimal,
  val status: String,
  val resolutionNote: String? = null,
  val resolvedAt: Instant? = null,
  val resolvedBy: UUID? = null,
) {
  companion object {
    fun from(entity: com.squamed.core.billing.domain.ReconStatement) =
      ReconView(
        entity.id,
        entity.hospitalId,
        entity.method,
        entity.periodStart,
        entity.periodEnd,
        entity.statementTotalInr,
        entity.recordedTotalInr,
        entity.varianceInr,
        entity.status,
        entity.resolutionNote,
        entity.resolvedAt,
        entity.resolvedBy,
      )
  }
}

data class RefundRequestDto(
  val amountInr: java.math.BigDecimal,
  val reason: String,
)

data class RefundView(
  val id: UUID?,
  val hospitalId: UUID,
  val paymentId: UUID,
  val invoiceId: UUID,
  val amountInr: java.math.BigDecimal,
  val reason: String,
  val status: String,
  val issuedBy: UUID?,
  val issuedAt: Instant,
) {
  companion object {
    fun from(entity: com.squamed.core.billing.domain.Refund) =
      RefundView(
        entity.id,
        entity.hospitalId,
        entity.paymentId,
        entity.invoiceId,
        entity.amountInr,
        entity.reason,
        entity.status,
        entity.issuedBy,
        entity.issuedAt,
      )
  }
}

data class JournalLineView(
  val date: String,
  val account: String,
  val debitInr: java.math.BigDecimal,
  val creditInr: java.math.BigDecimal,
)

data class JournalExportView(
  val from: Instant,
  val to: Instant,
  val lines: List<JournalLineView>,
  val totalDebitInr: java.math.BigDecimal,
  val totalCreditInr: java.math.BigDecimal,
)

// India e-invoicing: generated payload and the sandbox IRP submission log.
data class EInvoiceSendRequest(
  val mode: String? = "sandbox",
)

data class EInvoiceSubmissionView(
  val id: UUID?,
  val invoiceId: UUID,
  val mode: String,
  val status: String,
  val irn: String?,
  val ackNo: String?,
  val requestPayload: com.fasterxml.jackson.databind.JsonNode,
  val responsePayload: com.fasterxml.jackson.databind.JsonNode?,
  val errorMessage: String?,
  val submittedAt: Instant,
) {
  companion object {
    fun from(entity: com.squamed.core.billing.domain.EInvoiceSubmission) =
      EInvoiceSubmissionView(
        id = entity.id,
        invoiceId = entity.invoiceId,
        mode = entity.mode,
        status = entity.status,
        irn = entity.irn,
        ackNo = entity.ackNo,
        requestPayload = entity.requestPayload,
        responsePayload = entity.responsePayload,
        errorMessage = entity.errorMessage,
        submittedAt = entity.submittedAt,
      )
  }
}
