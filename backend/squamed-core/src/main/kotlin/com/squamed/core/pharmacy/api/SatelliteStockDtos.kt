package com.squamed.core.pharmacy.api

import com.squamed.core.pharmacy.domain.PharmacyStock
import com.squamed.core.pharmacy.domain.StockLocation
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

data class StockLocationView(
  val code: String,
  val name: String,
  val department: String?,
  val parentCode: String?,
  val isActive: Boolean,
) {
  companion object {
    fun from(entity: StockLocation) =
      StockLocationView(
        code = entity.code,
        name = entity.name,
        department = entity.department,
        parentCode = entity.parentCode,
        isActive = entity.isActive,
      )
  }
}

data class SatelliteStockView(
  val id: UUID?,
  val drugId: UUID?,
  val drugCode: String?,
  val drugName: String,
  val batchNumber: String?,
  val expiryDate: LocalDate?,
  val quantityOnHand: Int,
  val unitPrice: BigDecimal,
  val location: String?,
  val ward: String?,
  val binCode: String?,
  val schedule: String,
  val gstRate: BigDecimal,
) {
  companion object {
    fun from(entity: PharmacyStock) =
      SatelliteStockView(
        id = entity.id,
        drugId = entity.drugId,
        drugCode = entity.drugCode,
        drugName = entity.drugName,
        batchNumber = entity.batchNumber,
        expiryDate = entity.expiryDate,
        quantityOnHand = entity.quantityOnHand,
        unitPrice = entity.unitPrice,
        location = entity.location,
        ward = entity.ward,
        binCode = entity.binCode,
        schedule = entity.schedule,
        gstRate = entity.gstRate,
      )
  }
}

data class SatelliteTransferRequestDto(
  val fromLocation: String? = null,
  val toLocation: String? = null,
  val drugId: UUID? = null,
  val drugName: String? = null,
  val quantity: Int = 0,
  val note: String? = null,
)

data class SatelliteTransferResult(
  val fromStockId: UUID,
  val toStockId: UUID,
  val drugName: String,
  val quantity: Int,
  val fromBalance: Int,
  val toBalance: Int,
  val fromLocation: String,
  val toLocation: String,
)

data class SatelliteDispenseRequestDto(
  val patientId: UUID? = null,
  val location: String? = null,
  val encounterId: UUID? = null,
  val drugId: UUID? = null,
  val drugName: String? = null,
  val quantity: Int = 0,
  val unitPrice: BigDecimal? = null,
  val notes: String? = null,
  val prescriptionId: UUID? = null,
  val prescriptionNumber: String? = null,
  val prescriberName: String? = null,
  val prescriberRegNo: String? = null,
  val patientName: String? = null,
  val patientAddress: String? = null,
)

data class SatelliteDispenseResult(
  val dispensationId: UUID,
  val drugName: String,
  val quantity: Int,
  val unitPrice: BigDecimal,
  val totalPrice: BigDecimal,
  val batchNumber: String?,
  val expiryDate: LocalDate?,
  val location: String,
  val chargeId: UUID?,
  val invoiceId: UUID?,
  val billed: Boolean,
)

data class SatelliteReturnRequest(
  val quantity: Int? = null,
  val reason: String? = null,
)

data class SatelliteReturnResult(
  val dispensationId: UUID,
  val returnedQuantity: Int,
  val stockBalance: Int,
  val creditNoteId: UUID?,
)
