package com.squamed.core.chargeengine.api

import com.squamed.core.chargeengine.domain.ChargeEngineBillableEventType
import com.squamed.core.chargeengine.domain.ChargeEngineChargeEvent
import com.squamed.core.chargeengine.domain.ChargeEngineChargePosting
import com.squamed.core.chargeengine.domain.ChargeEngineChargeReconciliation
import com.squamed.core.chargeengine.domain.ChargeEngineChargeReversal
import com.squamed.core.chargeengine.domain.ChargeEngineChargeRule
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class ChargeEngineEventTypeDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val eventCode: String,
  val name: String,
  val defaultPriceInr: BigDecimal?,
  val taxPct: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ChargeEngineBillableEventType) =
      ChargeEngineEventTypeDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        eventCode = entity.eventCode,
        name = entity.name,
        defaultPriceInr = entity.defaultPriceInr,
        taxPct = entity.taxPct,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ChargeEngineEventTypeRequest(
  val eventCode: String? = null,
  val name: String? = null,
  val defaultPriceInr: BigDecimal? = null,
  val taxPct: BigDecimal? = null,
)

data class ChargeEngineStatusRequest(
  val status: String? = null,
)

data class ChargeEngineEventDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val encounterId: UUID?,
  val eventCode: String,
  val sourceRef: String?,
  val quantity: BigDecimal,
  val unitPriceInr: BigDecimal,
  val totalInr: BigDecimal,
  val status: String,
  val capturedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ChargeEngineChargeEvent) =
      ChargeEngineEventDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        encounterId = entity.encounterId,
        eventCode = entity.eventCode,
        sourceRef = entity.sourceRef,
        quantity = entity.quantity,
        unitPriceInr = entity.unitPriceInr,
        totalInr = entity.totalInr,
        status = entity.status,
        capturedAt = entity.capturedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ChargeEngineEventRequest(
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val eventCode: String? = null,
  val sourceRef: String? = null,
  val quantity: BigDecimal? = null,
  val unitPriceInr: BigDecimal? = null,
)

data class ChargeEnginePostingDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val chargeEventId: UUID?,
  val invoiceRef: String?,
  val status: String,
  val postedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ChargeEngineChargePosting) =
      ChargeEnginePostingDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        chargeEventId = entity.chargeEventId,
        invoiceRef = entity.invoiceRef,
        status = entity.status,
        postedAt = entity.postedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ChargeEnginePostingRequest(
  val chargeEventId: UUID? = null,
  val invoiceRef: String? = null,
  val status: String? = null,
)

data class ChargeEngineReversalDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val chargeEventId: UUID?,
  val reason: String?,
  val status: String,
  val reversedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ChargeEngineChargeReversal) =
      ChargeEngineReversalDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        chargeEventId = entity.chargeEventId,
        reason = entity.reason,
        status = entity.status,
        reversedAt = entity.reversedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ChargeEngineReversalRequest(
  val chargeEventId: UUID? = null,
  val reason: String? = null,
  val status: String? = null,
)

data class ChargeEngineRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val eventCode: String,
  val payerCode: String?,
  val priceInr: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ChargeEngineChargeRule) =
      ChargeEngineRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        eventCode = entity.eventCode,
        payerCode = entity.payerCode,
        priceInr = entity.priceInr,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ChargeEngineRuleRequest(
  val eventCode: String? = null,
  val payerCode: String? = null,
  val priceInr: BigDecimal? = null,
)

data class ChargeEngineReconciliationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val businessDate: LocalDate,
  val totalChargesInr: BigDecimal,
  val totalBilledInr: BigDecimal,
  val varianceInr: BigDecimal,
  val status: String,
  val reconciledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ChargeEngineChargeReconciliation) =
      ChargeEngineReconciliationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        businessDate = entity.businessDate,
        totalChargesInr = entity.totalChargesInr,
        totalBilledInr = entity.totalBilledInr,
        varianceInr = entity.varianceInr,
        status = entity.status,
        reconciledAt = entity.reconciledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ChargeEngineReconciliationRequest(
  val businessDate: LocalDate? = null,
  val totalChargesInr: BigDecimal? = null,
  val totalBilledInr: BigDecimal? = null,
  val status: String? = null,
)
