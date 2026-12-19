package com.squamed.core.pharmacy.api

import com.squamed.core.masterdata.domain.Drug
import com.squamed.core.pharmacy.domain.ControlledRegisterEntry
import com.squamed.core.pharmacy.domain.Dispensation
import com.squamed.core.pharmacy.domain.FormularyEntry
import com.squamed.core.pharmacy.domain.Indent
import com.squamed.core.pharmacy.domain.PharmacyStock
import com.squamed.core.pharmacy.domain.StockLedger
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

data class StockRequestDto(
  val hospitalId: UUID? = null,
  val drugId: UUID? = null,
  val drugCode: String? = null,
  val drugName: String,
  val batchNumber: String? = null,
  val expiryDate: LocalDate? = null,
  val quantityOnHand: Int? = null,
  val reorderLevel: Int? = null,
  val unitPrice: BigDecimal? = null,
  val location: String? = null,
  // H2.5: OTC | H | H1 | X - the statutory register keys off this.
  val schedule: String? = null,
  val isActive: Boolean? = null,
  val ward: String? = null,
  val binCode: String? = null,
  val barcode: String? = null,
  val vendorId: UUID? = null,
  val consignment: Boolean? = null,
  val gstRate: BigDecimal? = null,
  val hsnCode: String? = null,
)

data class StockUpdateDto(
  val drugId: UUID? = null,
  val drugCode: String? = null,
  val drugName: String? = null,
  val batchNumber: String? = null,
  val expiryDate: LocalDate? = null,
  val quantityOnHand: Int? = null,
  val reorderLevel: Int? = null,
  val unitPrice: BigDecimal? = null,
  val location: String? = null,
  // H2.5: OTC | H | H1 | X - the statutory register keys off this.
  val schedule: String? = null,
  val isActive: Boolean? = null,
  val ward: String? = null,
  val binCode: String? = null,
  val barcode: String? = null,
  val vendorId: UUID? = null,
  val consignment: Boolean? = null,
  val gstRate: BigDecimal? = null,
  val hsnCode: String? = null,
)

data class DispenseRequestDto(
  val prescriptionId: UUID? = null,
  val patientId: UUID,
  val encounterId: UUID? = null,
  val drugId: UUID? = null,
  val stockId: UUID? = null,
  val drugName: String,
  val quantity: Int,
  val unitPrice: BigDecimal? = null,
  val notes: String? = null,
  // 02.06: audited substitution — reason required whenever a substitution is recorded.
  val substitutedDrugId: UUID? = null,
  val substitutedDrugName: String? = null,
  val substitutionReason: String? = null,
  // 02.06 / CS-04 pharmacist leg: required for controlled drugs.
  val secondAuthorizerId: UUID? = null,
  // 02.07 safety gate: mandatory when dispensing past a BLOCK finding; audited override.
  val safetyOverrideReason: String? = null,
  // Indian drug regulatory workflow: Schedule H/H1/X prescription fields, barcode + FEFO enforcement.
  val prescriptionNumber: String? = null,
  val prescriberName: String? = null,
  val prescriberRegNo: String? = null,
  val patientName: String? = null,
  val patientAddress: String? = null,
  val barcode: String? = null,
  val fefoOverrideReason: String? = null,
  val doctorApprovalId: UUID? = null,
)

data class FormularyRequestDto(
  val drugId: UUID,
  val notes: String? = null,
  val isGenericSubstituteAllowed: Boolean? = null,
  val janAushadhiAvailable: Boolean? = null,
  val substitutionRequiresDoctorApproval: Boolean? = null,
  val brandPreferred: String? = null,
)

data class IndentRequestDto(
  val drugId: UUID? = null,
  val drugName: String? = null,
  val quantityRequested: Int,
  val note: String? = null,
  val ward: String? = null,
  val binCode: String? = null,
  val stockId: UUID? = null,
)

data class IndentReceiveRequestDto(
  val quantityReceived: Int,
)

data class IndentIssueRequestDto(
  val quantity: Int? = null,
  val stockId: UUID? = null,
  val note: String? = null,
  val binCode: String? = null,
)

data class IndentReturnRequestDto(
  val quantity: Int,
  val stockId: UUID? = null,
  val reason: String? = null,
)

data class StockAdjustRequestDto(
  val quantityDelta: Int,
  val reason: String,
)

data class WastageRequestDto(
  val quantity: Int,
  val reason: String? = null,
)

data class ReturnDispensationRequest(
  val reason: String? = null,
  val quantity: Int? = null,
)

data class ExpiryAlertsView(
  val windowDays: Long,
  val expired: List<PharmacyStockView>,
  val nearExpiry: List<PharmacyStockView>,
)

data class AuthorizerView(
  val id: UUID,
  val displayName: String,
  val email: String,
)

data class DispensingRegisterRow(
  val dispensationId: UUID?,
  val prescriptionId: UUID?,
  val patientId: UUID,
  val drugId: UUID?,
  val drugName: String,
  val schedule: String,
  val batchNumber: String?,
  val quantity: Int,
  val returnedQuantity: Int,
  val status: String,
  val dispensedAt: Instant?,
  val dispensedBy: UUID?,
  val verifiedAt: Instant?,
  val notes: String?,
)

data class PharmacyStockView(
  val id: UUID?,
  val hospitalId: UUID,
  val drugId: UUID?,
  val drugCode: String?,
  val drugName: String,
  val batchNumber: String?,
  val expiryDate: LocalDate?,
  val quantityOnHand: Int,
  val reorderLevel: Int,
  val unitPrice: BigDecimal,
  val location: String?,
  val schedule: String,
  val isActive: Boolean,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val daysToExpiry: Long? = null,
  val expiryStatus: String? = null,
  val ward: String? = null,
  val binCode: String? = null,
  val barcode: String? = null,
  val vendorId: UUID? = null,
  val consignment: Boolean = false,
  val gstRate: BigDecimal = BigDecimal("5.00"),
  val hsnCode: String? = null,
) {
  companion object {
    fun from(entity: PharmacyStock): PharmacyStockView {
      val days = entity.expiryDate?.let { ChronoUnit.DAYS.between(LocalDate.now(), it) }
      val expiryStatus =
        when {
          days == null -> null
          days < 0 -> "EXPIRED"
          days <= 30 -> "NEAR_EXPIRY"
          else -> "OK"
        }
      return PharmacyStockView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        drugId = entity.drugId,
        drugCode = entity.drugCode,
        drugName = entity.drugName,
        batchNumber = entity.batchNumber,
        expiryDate = entity.expiryDate,
        quantityOnHand = entity.quantityOnHand,
        reorderLevel = entity.reorderLevel,
        unitPrice = entity.unitPrice,
        location = entity.location,
        schedule = entity.schedule,
        isActive = entity.isActive,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
        daysToExpiry = days,
        expiryStatus = expiryStatus,
        ward = entity.ward,
        binCode = entity.binCode,
        barcode = entity.barcode,
        vendorId = entity.vendorId,
        consignment = entity.consignment,
        gstRate = entity.gstRate,
        hsnCode = entity.hsnCode,
      )
    }
  }
}

data class DispensationView(
  val id: UUID?,
  val hospitalId: UUID?,
  val prescriptionId: UUID?,
  val patientId: UUID,
  val encounterId: UUID?,
  val drugId: UUID?,
  val drugName: String,
  val quantity: Int,
  val status: String,
  val dispensedBy: UUID?,
  val dispensedAt: Instant?,
  val verifiedBy: UUID?,
  val verifiedAt: Instant?,
  val unitPrice: BigDecimal,
  val totalPrice: BigDecimal,
  val notes: String?,
  val stockId: UUID?,
  val batchNumber: String?,
  // 02.08 eMAR groundwork: batch expiry snapshot at dispense time.
  val expiryDate: java.time.LocalDate?,
  val substitutedDrugId: UUID?,
  val substitutedDrugName: String?,
  val substitutionReason: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val returnedQuantity: Int = 0,
  val schedule: String? = null,
  val prescriptionNumber: String? = null,
  val prescriberName: String? = null,
  val prescriberRegNo: String? = null,
  val patientName: String? = null,
  val patientAddress: String? = null,
  val barcode: String? = null,
  val fefoOverrideReason: String? = null,
  val doctorApprovalId: UUID? = null,
  val isJanAushadhi: Boolean = false,
  val chargeId: UUID? = null,
  val invoiceId: UUID? = null,
  val billed: Boolean = false,
  val billedAt: Instant? = null,
) {
  companion object {
    fun from(entity: Dispensation) =
      DispensationView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        prescriptionId = entity.prescriptionId,
        patientId = entity.patientId,
        encounterId = entity.encounterId,
        drugId = entity.drugId,
        drugName = entity.drugName,
        quantity = entity.quantity,
        status = entity.status,
        dispensedBy = entity.dispensedBy,
        dispensedAt = entity.dispensedAt,
        verifiedBy = entity.verifiedBy,
        verifiedAt = entity.verifiedAt,
        unitPrice = entity.unitPrice,
        totalPrice = entity.totalPrice,
        notes = entity.notes,
        stockId = entity.stockId,
        batchNumber = entity.batchNumber,
        expiryDate = entity.expiryDate,
        substitutedDrugId = entity.substitutedDrugId,
        substitutedDrugName = entity.substitutedDrugName,
        substitutionReason = entity.substitutionReason,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
        returnedQuantity = entity.returnedQuantity,
        schedule = entity.schedule,
        prescriptionNumber = entity.prescriptionNumber,
        prescriberName = entity.prescriberName,
        prescriberRegNo = entity.prescriberRegNo,
        patientName = entity.patientName,
        patientAddress = entity.patientAddress,
        barcode = entity.barcode,
        fefoOverrideReason = entity.fefoOverrideReason,
        doctorApprovalId = entity.doctorApprovalId,
        isJanAushadhi = entity.isJanAushadhi,
        chargeId = entity.chargeId,
        invoiceId = entity.invoiceId,
        billed = entity.billed,
        billedAt = entity.billedAt,
      )
  }
}

data class FormularyEntryView(
  val id: UUID?,
  val hospitalId: UUID,
  val drugId: UUID,
  val drugName: String?,
  val drugCode: String?,
  val isActive: Boolean,
  val notes: String?,
  val createdAt: Instant?,
  val isGenericSubstituteAllowed: Boolean = true,
  val janAushadhiAvailable: Boolean = false,
  val substitutionRequiresDoctorApproval: Boolean = true,
  val brandPreferred: String? = null,
  val saltComposition: String? = null,
  val manufacturer: String? = null,
  val isJanAushadhi: Boolean = false,
) {
  companion object {
    fun from(
      entity: FormularyEntry,
      drug: Drug?,
    ) = FormularyEntryView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      drugId = entity.drugId,
      drugName = drug?.name,
      drugCode = drug?.code,
      isActive = entity.isActive,
      notes = entity.notes,
      createdAt = entity.createdAt,
      isGenericSubstituteAllowed = entity.isGenericSubstituteAllowed,
      janAushadhiAvailable = entity.janAushadhiAvailable,
      substitutionRequiresDoctorApproval = entity.substitutionRequiresDoctorApproval,
      brandPreferred = entity.brandPreferred,
      saltComposition = drug?.saltComposition,
      manufacturer = drug?.manufacturer,
      isJanAushadhi = drug?.isJanAushadhi ?: false,
    )
  }
}

data class IndentView(
  val id: UUID?,
  val hospitalId: UUID,
  val drugId: UUID?,
  val drugName: String,
  val quantityRequested: Int,
  val quantityReceived: Int,
  val status: String,
  val note: String?,
  val requestedBy: UUID?,
  val receivedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val ward: String? = null,
  val quantityIssued: Int = 0,
  val quantityReturned: Int = 0,
  val issuedBy: UUID? = null,
  val issuedAt: Instant? = null,
  val returnedAt: Instant? = null,
  val binCode: String? = null,
  val stockId: UUID? = null,
) {
  companion object {
    fun from(entity: Indent) =
      IndentView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        drugId = entity.drugId,
        drugName = entity.drugName,
        quantityRequested = entity.quantityRequested,
        quantityReceived = entity.quantityReceived,
        status = entity.status,
        note = entity.note,
        requestedBy = entity.requestedBy,
        receivedAt = entity.receivedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
        ward = entity.ward,
        quantityIssued = entity.quantityIssued,
        quantityReturned = entity.quantityReturned,
        issuedBy = entity.issuedBy,
        issuedAt = entity.issuedAt,
        returnedAt = entity.returnedAt,
        binCode = entity.binCode,
        stockId = entity.stockId,
      )
  }
}

data class StockLedgerView(
  val id: UUID?,
  val hospitalId: UUID,
  val stockId: UUID,
  val movement: String,
  val quantityDelta: Int,
  val balanceAfter: Int,
  val referenceType: String?,
  val referenceId: UUID?,
  val actorId: UUID?,
  val note: String?,
  val occurredAt: Instant?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: StockLedger) =
      StockLedgerView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        stockId = entity.stockId,
        movement = entity.movement,
        quantityDelta = entity.quantityDelta,
        balanceAfter = entity.balanceAfter,
        referenceType = entity.referenceType,
        referenceId = entity.referenceId,
        actorId = entity.actorId,
        note = entity.note,
        occurredAt = entity.occurredAt,
        createdAt = entity.createdAt,
      )
  }
}

data class ControlledRegisterView(
  val id: UUID?,
  val hospitalId: UUID,
  val dispensationId: UUID?,
  val drugId: UUID?,
  val drugName: String,
  val batchNumber: String?,
  val quantity: Int,
  val dispensedBy: UUID?,
  val secondAuthorizerId: UUID,
  val occurredAt: Instant?,
  val createdAt: Instant?,
  val schedule: String? = null,
  val patientId: UUID? = null,
) {
  companion object {
    fun from(entity: ControlledRegisterEntry) =
      ControlledRegisterView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        dispensationId = entity.dispensationId,
        drugId = entity.drugId,
        drugName = entity.drugName,
        batchNumber = entity.batchNumber,
        quantity = entity.quantity,
        dispensedBy = entity.dispensedBy,
        secondAuthorizerId = entity.secondAuthorizerId,
        occurredAt = entity.occurredAt,
        createdAt = entity.createdAt,
        schedule = entity.schedule,
        patientId = entity.patientId,
      )
  }
}

// 02.08 reorder proposals: human-approved PO drafts generated from min-level stock alerts.
data class ReorderProposalView(
  val id: UUID?,
  val hospitalId: UUID,
  val drugId: UUID?,
  val drugName: String,
  val stockId: UUID?,
  val requestedQuantity: Int,
  val status: String,
  val note: String?,
  val proposedBy: UUID?,
  val decidedBy: UUID?,
  val decidedAt: Instant?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: com.squamed.core.pharmacy.domain.ReorderProposal) =
      ReorderProposalView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        drugId = entity.drugId,
        drugName = entity.drugName,
        stockId = entity.stockId,
        requestedQuantity = entity.requestedQuantity,
        status = entity.status,
        note = entity.note,
        proposedBy = entity.proposedBy,
        decidedBy = entity.decidedBy,
        decidedAt = entity.decidedAt,
        createdAt = entity.createdAt,
      )
  }
}

data class ReorderApproveDto(
  val quantity: Int? = null,
  val note: String? = null,
)

data class ReorderRejectDto(
  val note: String,
)
