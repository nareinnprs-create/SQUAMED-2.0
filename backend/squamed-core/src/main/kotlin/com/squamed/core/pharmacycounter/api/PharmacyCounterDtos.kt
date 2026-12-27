package com.squamed.core.pharmacycounter.api

import com.squamed.core.pharmacycounter.domain.PharmacyCounterBillLink
import com.squamed.core.pharmacycounter.domain.PharmacyCounterDispenseItem
import com.squamed.core.pharmacycounter.domain.PharmacyCounterFefoAllocation
import com.squamed.core.pharmacycounter.domain.PharmacyCounterLabelPrintJob
import com.squamed.core.pharmacycounter.domain.PharmacyCounterNdpsLog
import com.squamed.core.pharmacycounter.domain.PharmacyCounterQueueItem
import com.squamed.core.pharmacycounter.domain.PharmacyCounterSubstitutionPrompt
import com.squamed.core.pharmacycounter.domain.PharmacyCounterWardIndent
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class PharmacyCounterQueueDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val prescriptionRef: String?,
  val priority: String,
  val status: String,
  val queuedAt: Instant?,
  val calledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyCounterQueueItem) =
      PharmacyCounterQueueDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        prescriptionRef = entity.prescriptionRef,
        priority = entity.priority,
        status = entity.status,
        queuedAt = entity.queuedAt,
        calledAt = entity.calledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyCounterQueueRequest(
  val patientId: UUID? = null,
  val prescriptionRef: String? = null,
  val priority: String? = null,
)

data class PharmacyCounterItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val queueId: UUID?,
  val patientId: UUID?,
  val drugName: String,
  val dose: String?,
  val quantity: BigDecimal,
  val batchNo: String?,
  val expiryDate: LocalDate?,
  val barcode: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyCounterDispenseItem) =
      PharmacyCounterItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        queueId = entity.queueId,
        patientId = entity.patientId,
        drugName = entity.drugName,
        dose = entity.dose,
        quantity = entity.quantity,
        batchNo = entity.batchNo,
        expiryDate = entity.expiryDate,
        barcode = entity.barcode,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyCounterItemRequest(
  val queueId: UUID? = null,
  val patientId: UUID? = null,
  val drugName: String? = null,
  val dose: String? = null,
  val quantity: BigDecimal? = null,
  val batchNo: String? = null,
  val expiryDate: LocalDate? = null,
  val barcode: String? = null,
)

data class PharmacyCounterFefoDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val dispenseItemId: UUID?,
  val batchNo: String,
  val expiryDate: LocalDate,
  val quantity: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyCounterFefoAllocation) =
      PharmacyCounterFefoDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        dispenseItemId = entity.dispenseItemId,
        batchNo = entity.batchNo,
        expiryDate = entity.expiryDate,
        quantity = entity.quantity,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyCounterFefoRequest(
  val dispenseItemId: UUID? = null,
  val batchNo: String? = null,
  val expiryDate: LocalDate? = null,
  val quantity: BigDecimal? = null,
)

data class PharmacyCounterSubstitutionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val dispenseItemId: UUID?,
  val originalDrug: String,
  val genericDrug: String,
  val status: String,
  val acceptedBy: UUID?,
  val acceptedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyCounterSubstitutionPrompt) =
      PharmacyCounterSubstitutionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        dispenseItemId = entity.dispenseItemId,
        originalDrug = entity.originalDrug,
        genericDrug = entity.genericDrug,
        status = entity.status,
        acceptedBy = entity.acceptedBy,
        acceptedAt = entity.acceptedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyCounterSubstitutionRequest(
  val dispenseItemId: UUID? = null,
  val originalDrug: String? = null,
  val genericDrug: String? = null,
)

data class PharmacyCounterLabelDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val queueId: UUID?,
  val patientId: UUID?,
  val labelText: String?,
  val status: String,
  val printedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyCounterLabelPrintJob) =
      PharmacyCounterLabelDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        queueId = entity.queueId,
        patientId = entity.patientId,
        labelText = entity.labelText,
        status = entity.status,
        printedAt = entity.printedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyCounterLabelRequest(
  val queueId: UUID? = null,
  val patientId: UUID? = null,
  val labelText: String? = null,
)

data class PharmacyCounterBillDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val queueId: UUID?,
  val patientId: UUID?,
  val amountInr: BigDecimal,
  val invoiceRef: String?,
  val status: String,
  val billedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyCounterBillLink) =
      PharmacyCounterBillDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        queueId = entity.queueId,
        patientId = entity.patientId,
        amountInr = entity.amountInr,
        invoiceRef = entity.invoiceRef,
        status = entity.status,
        billedAt = entity.billedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyCounterBillRequest(
  val queueId: UUID? = null,
  val patientId: UUID? = null,
  val amountInr: BigDecimal? = null,
  val invoiceRef: String? = null,
)

data class PharmacyCounterWardIndentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ward: String,
  val itemName: String,
  val quantity: BigDecimal,
  val status: String,
  val fulfilledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyCounterWardIndent) =
      PharmacyCounterWardIndentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ward = entity.ward,
        itemName = entity.itemName,
        quantity = entity.quantity,
        status = entity.status,
        fulfilledAt = entity.fulfilledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyCounterWardIndentRequest(
  val ward: String? = null,
  val itemName: String? = null,
  val quantity: BigDecimal? = null,
)

data class PharmacyCounterNdpsDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val drugName: String,
  val quantity: BigDecimal,
  val witnessName: String?,
  val status: String,
  val dispensedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyCounterNdpsLog) =
      PharmacyCounterNdpsDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        drugName = entity.drugName,
        quantity = entity.quantity,
        witnessName = entity.witnessName,
        status = entity.status,
        dispensedAt = entity.dispensedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyCounterNdpsRequest(
  val patientId: UUID? = null,
  val drugName: String? = null,
  val quantity: BigDecimal? = null,
  val witnessName: String? = null,
  val dispensedAt: Instant? = null,
)

data class PharmacyCounterStatusRequest(
  val status: String? = null,
  val invoiceRef: String? = null,
  val witnessName: String? = null,
  val acceptedBy: UUID? = null,
  val acceptedAt: Instant? = null,
  val printedAt: Instant? = null,
  val billedAt: Instant? = null,
  val fulfilledAt: Instant? = null,
  val dispensedAt: Instant? = null,
)
