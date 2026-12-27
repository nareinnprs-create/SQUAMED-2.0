package com.squamed.core.chargeengine.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "billable_event_type", schema = "chargeengine")
class ChargeEngineBillableEventType(
  hospitalId: UUID,
  @Column(name = "event_code", nullable = false, length = 60)
  var eventCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "default_price_inr", precision = 14, scale = 2)
  var defaultPriceInr: BigDecimal? = null,
  @Column(name = "tax_pct", nullable = false, precision = 5, scale = 2)
  var taxPct: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "charge_event", schema = "chargeengine")
class ChargeEngineChargeEvent(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "event_code", nullable = false, length = 60)
  var eventCode: String,
  @Column(name = "source_ref", length = 160)
  var sourceRef: String? = null,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal = BigDecimal.ONE,
  @Column(name = "unit_price_inr", nullable = false, precision = 14, scale = 2)
  var unitPriceInr: BigDecimal,
  @Column(name = "total_inr", nullable = false, precision = 14, scale = 2)
  var totalInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CAPTURED",
  @Column(name = "captured_at", nullable = false)
  var capturedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "charge_posting", schema = "chargeengine")
class ChargeEngineChargePosting(
  hospitalId: UUID,
  @Column(name = "charge_event_id")
  var chargeEventId: UUID? = null,
  @Column(name = "invoice_ref", length = 160)
  var invoiceRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "POSTED",
  @Column(name = "posted_at")
  var postedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "charge_reversal", schema = "chargeengine")
class ChargeEngineChargeReversal(
  hospitalId: UUID,
  @Column(name = "charge_event_id")
  var chargeEventId: UUID? = null,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "POSTED",
  @Column(name = "reversed_at")
  var reversedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "charge_rule", schema = "chargeengine")
class ChargeEngineChargeRule(
  hospitalId: UUID,
  @Column(name = "event_code", nullable = false, length = 60)
  var eventCode: String,
  @Column(name = "payer_code", length = 60)
  var payerCode: String? = null,
  @Column(name = "price_inr", nullable = false, precision = 14, scale = 2)
  var priceInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "charge_reconciliation", schema = "chargeengine")
class ChargeEngineChargeReconciliation(
  hospitalId: UUID,
  @Column(name = "business_date", nullable = false)
  var businessDate: LocalDate,
  @Column(name = "total_charges_inr", nullable = false, precision = 14, scale = 2)
  var totalChargesInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_billed_inr", nullable = false, precision = 14, scale = 2)
  var totalBilledInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "variance_inr", nullable = false, precision = 14, scale = 2)
  var varianceInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "reconciled_at")
  var reconciledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
