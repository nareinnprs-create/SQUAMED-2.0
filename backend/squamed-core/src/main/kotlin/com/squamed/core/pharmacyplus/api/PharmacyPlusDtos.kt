package com.squamed.core.pharmacyplus.api

import com.squamed.core.pharmacyplus.domain.PharmacyPlusClinicalMedRec
import com.squamed.core.pharmacyplus.domain.PharmacyPlusCompoundingOrder
import com.squamed.core.pharmacyplus.domain.PharmacyPlusDrugInteractionCheck
import com.squamed.core.pharmacyplus.domain.PharmacyPlusNdpsRegister
import com.squamed.core.pharmacyplus.domain.PharmacyPlusReturn
import com.squamed.core.pharmacyplus.domain.PharmacyPlusScheduleHRegister
import com.squamed.core.pharmacyplus.domain.PharmacyPlusUnitDoseCart
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class PharmacyPlusCompoundingOrderDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val orderType: String,
  val formula: String,
  val dose: String?,
  val preparedBy: UUID?,
  val checkedBy: UUID?,
  val status: String,
  val preparedAt: Instant?,
  val expiryAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyPlusCompoundingOrder) =
      PharmacyPlusCompoundingOrderDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        orderType = entity.orderType,
        formula = entity.formula,
        dose = entity.dose,
        preparedBy = entity.preparedBy,
        checkedBy = entity.checkedBy,
        status = entity.status,
        preparedAt = entity.preparedAt,
        expiryAt = entity.expiryAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyPlusCompoundingOrderRequest(
  val patientId: UUID? = null,
  val orderType: String? = null,
  val formula: String? = null,
  val dose: String? = null,
  val expiryAt: Instant? = null,
)

data class PharmacyPlusCompoundingStatusRequest(
  val status: String? = null,
  val preparedBy: UUID? = null,
  val checkedBy: UUID? = null,
  val expiryAt: Instant? = null,
)

data class PharmacyPlusUnitDoseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ward: String,
  val patientId: UUID,
  val drugName: String,
  val dose: String,
  val frequency: String?,
  val status: String,
  val filledBy: UUID?,
  val verifiedBy: UUID?,
  val filledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyPlusUnitDoseCart) =
      PharmacyPlusUnitDoseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ward = entity.ward,
        patientId = entity.patientId,
        drugName = entity.drugName,
        dose = entity.dose,
        frequency = entity.frequency,
        status = entity.status,
        filledBy = entity.filledBy,
        verifiedBy = entity.verifiedBy,
        filledAt = entity.filledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyPlusUnitDoseRequest(
  val ward: String? = null,
  val patientId: UUID? = null,
  val drugName: String? = null,
  val dose: String? = null,
  val frequency: String? = null,
)

data class PharmacyPlusUnitDoseStatusRequest(
  val status: String? = null,
  val filledBy: UUID? = null,
  val verifiedBy: UUID? = null,
)

data class PharmacyPlusNdpsDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val drugName: String,
  val batchNo: String?,
  val quantity: BigDecimal,
  val transactionType: String,
  val patientId: UUID?,
  val witnessId: UUID?,
  val recordedBy: UUID?,
  val recordedAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyPlusNdpsRegister) =
      PharmacyPlusNdpsDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        drugName = entity.drugName,
        batchNo = entity.batchNo,
        quantity = entity.quantity,
        transactionType = entity.transactionType,
        patientId = entity.patientId,
        witnessId = entity.witnessId,
        recordedBy = entity.recordedBy,
        recordedAt = entity.recordedAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyPlusNdpsRequest(
  val drugName: String? = null,
  val batchNo: String? = null,
  val quantity: BigDecimal? = null,
  val transactionType: String? = null,
  val patientId: UUID? = null,
  val witnessId: UUID? = null,
  val recordedBy: UUID? = null,
)

data class PharmacyPlusNdpsStatusRequest(
  val status: String? = null,
  val witnessId: UUID? = null,
)

data class PharmacyPlusScheduleHDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val drugName: String,
  val scheduleClass: String,
  val patientId: UUID?,
  val prescriberName: String?,
  val quantity: BigDecimal,
  val dispensedBy: UUID?,
  val dispensedAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyPlusScheduleHRegister) =
      PharmacyPlusScheduleHDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        drugName = entity.drugName,
        scheduleClass = entity.scheduleClass,
        patientId = entity.patientId,
        prescriberName = entity.prescriberName,
        quantity = entity.quantity,
        dispensedBy = entity.dispensedBy,
        dispensedAt = entity.dispensedAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyPlusScheduleHRequest(
  val drugName: String? = null,
  val scheduleClass: String? = null,
  val patientId: UUID? = null,
  val prescriberName: String? = null,
  val quantity: BigDecimal? = null,
  val dispensedBy: UUID? = null,
)

data class PharmacyPlusScheduleHStatusRequest(
  val status: String? = null,
)

data class PharmacyPlusMedRecDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val encounterId: UUID?,
  val medicationList: String?,
  val discrepancies: String?,
  val recommendations: String?,
  val status: String,
  val reviewedBy: UUID?,
  val reviewedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyPlusClinicalMedRec) =
      PharmacyPlusMedRecDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        encounterId = entity.encounterId,
        medicationList = entity.medicationList,
        discrepancies = entity.discrepancies,
        recommendations = entity.recommendations,
        status = entity.status,
        reviewedBy = entity.reviewedBy,
        reviewedAt = entity.reviewedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyPlusMedRecRequest(
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val medicationList: String? = null,
  val discrepancies: String? = null,
  val recommendations: String? = null,
)

data class PharmacyPlusMedRecStatusRequest(
  val status: String? = null,
  val reviewedBy: UUID? = null,
  val recommendations: String? = null,
)

data class PharmacyPlusInteractionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val drugA: String,
  val drugB: String,
  val severity: String,
  val recommendation: String?,
  val overrideReason: String?,
  val status: String,
  val checkedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyPlusDrugInteractionCheck) =
      PharmacyPlusInteractionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        drugA = entity.drugA,
        drugB = entity.drugB,
        severity = entity.severity,
        recommendation = entity.recommendation,
        overrideReason = entity.overrideReason,
        status = entity.status,
        checkedAt = entity.checkedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyPlusInteractionRequest(
  val patientId: UUID? = null,
  val drugA: String? = null,
  val drugB: String? = null,
  val severity: String? = null,
  val recommendation: String? = null,
)

data class PharmacyPlusInteractionStatusRequest(
  val status: String? = null,
  val overrideReason: String? = null,
  val recommendation: String? = null,
)

data class PharmacyPlusReturnDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val drugName: String,
  val quantity: BigDecimal,
  val reason: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PharmacyPlusReturn) =
      PharmacyPlusReturnDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        drugName = entity.drugName,
        quantity = entity.quantity,
        reason = entity.reason,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PharmacyPlusReturnRequest(
  val patientId: UUID? = null,
  val drugName: String? = null,
  val quantity: BigDecimal? = null,
  val reason: String? = null,
)

data class PharmacyPlusReturnStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
)
