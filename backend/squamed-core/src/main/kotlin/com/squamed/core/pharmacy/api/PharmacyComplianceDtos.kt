package com.squamed.core.pharmacy.api

import com.squamed.core.masterdata.domain.Drug
import com.squamed.core.pharmacy.domain.DistributorCreditTerm
import com.squamed.core.pharmacy.domain.DrugLicence
import com.squamed.core.pharmacy.domain.DrugRecall
import com.squamed.core.pharmacy.domain.PharmacyStock
import com.squamed.core.pharmacy.domain.SubstitutionApproval
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

data class DrugLicenceDto(
  val licenceType: String? = null,
  val licenceNumber: String,
  val issuedBy: String? = null,
  val premisesAddress: String? = null,
  val premisesType: String? = null,
  val pharmacistName: String? = null,
  val pharmacistRegNo: String? = null,
  val validFrom: LocalDate,
  val validTo: LocalDate,
  val status: String? = null,
  val notes: String? = null,
)

data class DrugLicenceView(
  val id: UUID?,
  val hospitalId: UUID,
  val licenceType: String,
  val licenceNumber: String,
  val issuedBy: String,
  val premisesAddress: String?,
  val premisesType: String,
  val pharmacistName: String?,
  val pharmacistRegNo: String?,
  val validFrom: LocalDate,
  val validTo: LocalDate,
  val status: String,
  val notes: String?,
  val validNow: Boolean,
  val daysToExpiry: Long?,
) {
  companion object {
    fun from(e: DrugLicence): DrugLicenceView {
      val today = LocalDate.now()
      return DrugLicenceView(
        id = e.id,
        hospitalId = e.hospitalId,
        licenceType = e.licenceType,
        licenceNumber = e.licenceNumber,
        issuedBy = e.issuedBy,
        premisesAddress = e.premisesAddress,
        premisesType = e.premisesType,
        pharmacistName = e.pharmacistName,
        pharmacistRegNo = e.pharmacistRegNo,
        validFrom = e.validFrom,
        validTo = e.validTo,
        status = e.status,
        notes = e.notes,
        validNow = e.status == "ACTIVE" && !today.isBefore(e.validFrom) && !today.isAfter(e.validTo),
        daysToExpiry = ChronoUnit.DAYS.between(today, e.validTo),
      )
    }
  }
}

data class LicenceComplianceView(
  val hospitalId: UUID,
  val compliant: Boolean,
  val status: String,
  val activeLicences: Int,
  val expiringWithin30Days: Int,
  val licences: List<DrugLicenceView>,
)

data class DrugRecallCreateDto(
  val stockId: UUID? = null,
  val drugId: UUID? = null,
  val drugName: String? = null,
  val batchNumber: String? = null,
  val recallType: String? = null,
  val quantity: Int? = null,
  val unitPrice: BigDecimal? = null,
  val vendorId: UUID? = null,
  val reason: String? = null,
  val notes: String? = null,
)

data class DrugRecallCompleteDto(
  val creditNoteRef: String? = null,
  val notes: String? = null,
)

data class DrugRecallView(
  val id: UUID?,
  val hospitalId: UUID,
  val stockId: UUID?,
  val drugId: UUID?,
  val drugName: String,
  val batchNumber: String?,
  val recallNumber: String,
  val recallType: String,
  val quantity: Int,
  val unitPrice: BigDecimal,
  val creditNoteValue: BigDecimal,
  val vendorId: UUID?,
  val creditNoteRef: String?,
  val status: String,
  val reason: String?,
  val initiatedAt: Instant?,
  val dispatchedAt: Instant?,
  val completedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: DrugRecall) =
      DrugRecallView(
        e.id,
        e.hospitalId,
        e.stockId,
        e.drugId,
        e.drugName,
        e.batchNumber,
        e.recallNumber,
        e.recallType,
        e.quantity,
        e.unitPrice,
        e.creditNoteValue,
        e.vendorId,
        e.creditNoteRef,
        e.status,
        e.reason,
        e.initiatedAt,
        e.dispatchedAt,
        e.completedAt,
        e.notes,
      )
  }
}

data class DistributorCreditTermDto(
  val vendorId: UUID,
  val creditDays: Int = 30,
  val creditLimit: BigDecimal = BigDecimal.ZERO,
  val consignment: Boolean = false,
  val settlementTerms: String? = null,
  val active: Boolean? = null,
  val notes: String? = null,
)

data class DistributorCreditTermView(
  val id: UUID?,
  val hospitalId: UUID,
  val vendorId: UUID,
  val creditDays: Int,
  val creditLimit: BigDecimal,
  val consignment: Boolean,
  val settlementTerms: String?,
  val active: Boolean,
  val notes: String?,
) {
  companion object {
    fun from(e: DistributorCreditTerm) =
      DistributorCreditTermView(
        e.id,
        e.hospitalId,
        e.vendorId,
        e.creditDays,
        e.creditLimit,
        e.consignment,
        e.settlementTerms,
        e.active,
        e.notes,
      )
  }
}

data class SubstitutionApprovalRequestDto(
  val prescriptionId: UUID? = null,
  val patientId: UUID,
  val fromDrugId: UUID? = null,
  val fromDrugName: String? = null,
  val toDrugId: UUID? = null,
  val toDrugName: String? = null,
  val reason: String? = null,
  val notes: String? = null,
)

data class SubstitutionDecisionDto(
  val decision: String,
  val notes: String? = null,
)

data class SubstitutionApprovalView(
  val id: UUID?,
  val hospitalId: UUID,
  val prescriptionId: UUID?,
  val dispensationId: UUID?,
  val patientId: UUID,
  val fromDrugId: UUID?,
  val fromDrugName: String,
  val toDrugId: UUID?,
  val toDrugName: String,
  val isJanAushadhi: Boolean,
  val reason: String?,
  val doctorId: UUID?,
  val status: String,
  val decidedBy: UUID?,
  val decidedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: SubstitutionApproval) =
      SubstitutionApprovalView(
        e.id,
        e.hospitalId,
        e.prescriptionId,
        e.dispensationId,
        e.patientId,
        e.fromDrugId,
        e.fromDrugName,
        e.toDrugId,
        e.toDrugName,
        e.isJanAushadhi,
        e.reason,
        e.doctorId,
        e.status,
        e.decidedBy,
        e.decidedAt,
        e.notes,
      )
  }
}

data class GenericAlternativeView(
  val id: UUID?,
  val code: String,
  val name: String,
  val genericName: String?,
  val brandName: String?,
  val saltComposition: String?,
  val manufacturer: String?,
  val marketer: String?,
  val isJanAushadhi: Boolean,
  val janAushadhiCode: String?,
  val schedule: String?,
  val form: String?,
  val strength: String?,
  val gstRate: BigDecimal,
  val requiresPrescription: Boolean,
) {
  companion object {
    fun from(d: Drug) =
      GenericAlternativeView(
        d.id,
        d.code,
        d.name,
        d.genericName,
        d.brandName,
        d.saltComposition,
        d.manufacturer,
        d.marketer,
        d.isJanAushadhi,
        d.janAushadhiCode,
        d.schedule,
        d.form,
        d.strength,
        d.gstRate,
        d.requiresPrescription,
      )
  }
}

data class BinTransferRequestDto(
  val stockId: UUID,
  val toWard: String? = null,
  val toBinCode: String? = null,
  val quantity: Int,
  val reason: String? = null,
)

data class BinTransferResultView(
  val source: PharmacyStockView,
  val destination: PharmacyStockView,
)

data class StockStatementRowView(
  val stockId: UUID?,
  val drugName: String,
  val drugCode: String?,
  val batchNumber: String?,
  val expiryDate: LocalDate?,
  val schedule: String,
  val ward: String?,
  val binCode: String?,
  val location: String?,
  val quantityOnHand: Int,
  val reorderLevel: Int,
  val unitPrice: BigDecimal,
  val stockValue: BigDecimal,
  val expiryStatus: String?,
)

data class StockStatementView(
  val hospitalId: UUID,
  val generatedAt: Instant,
  val ward: String?,
  val totalItems: Int,
  val totalQuantity: Int,
  val totalValue: BigDecimal,
  val rows: List<StockStatementRowView>,
)

fun stockToStatementRow(s: PharmacyStock): StockStatementRowView {
  val days = s.expiryDate?.let { ChronoUnit.DAYS.between(LocalDate.now(), it) }
  val expiryStatus =
    when {
      days == null -> null
      days < 0 -> "EXPIRED"
      days <= 30 -> "NEAR_EXPIRY"
      else -> "OK"
    }
  return StockStatementRowView(
    stockId = s.id,
    drugName = s.drugName,
    drugCode = s.drugCode,
    batchNumber = s.batchNumber,
    expiryDate = s.expiryDate,
    schedule = s.schedule,
    ward = s.ward,
    binCode = s.binCode,
    location = s.location,
    quantityOnHand = s.quantityOnHand,
    reorderLevel = s.reorderLevel,
    unitPrice = s.unitPrice,
    stockValue = s.unitPrice.multiply(BigDecimal.valueOf(s.quantityOnHand.toLong())).setScale(2, java.math.RoundingMode.HALF_UP),
    expiryStatus = expiryStatus,
  )
}
