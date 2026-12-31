package com.squamed.core.billing.service

import com.squamed.core.billing.domain.Charge
import com.squamed.core.billing.repository.ChargeRepository
import com.squamed.core.billing.repository.TariffItemRepository
import com.squamed.core.encounter.repository.EncounterRepository
import com.squamed.core.events.DomainEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

private val logger = KotlinLogging.logger {}

data class ChargeTestLine(
  val code: String?,
  val name: String?,
  val quantity: Int = 1,
)

// 03.01 charge capture: a performed billable event becomes one ledger row, priced from the
// active tariff row matching the performed code (rate cards arrive with 03.02).
@Service
class ChargeCaptureService(
  private val chargeRepository: ChargeRepository,
  private val tariffItemRepository: TariffItemRepository,
  private val encounterRepository: EncounterRepository,
) {
  @Transactional
  fun capture(event: DomainEvent): Charge? {
    if (event.eventType != "billing.chargeable_performed") return null
    val patientId =
      event.payload["patientId"]?.toString()?.let { runCatching { UUID.fromString(it) }.getOrNull() }
        ?: return null.also { logger.warn { "chargeable event ${event.eventId} has no patientId" } }
    val category = event.payload["chargeCategory"]?.toString() ?: "SERVICE"
    val tests = (event.payload["tests"] as? List<*>).orEmpty().filterIsInstance<Map<*, *>>()
    val testLines =
      tests.map {
        ChargeTestLine(
          code = it["testCode"]?.toString(),
          name = it["testName"]?.toString(),
          quantity = (it["quantity"] as? Number)?.toInt() ?: 1,
        )
      }
    val rawCode = testLines.firstOrNull()?.code ?: category
    val name =
      testLines
        .mapNotNull { it.name }
        .joinToString(", ")
        .ifBlank { rawCode }
    val quantity = testLines.sumOf { it.quantity }.coerceAtLeast(1)
    return captureInternal(
      hospitalId = event.hospitalId,
      patientId = patientId,
      visitId = uuidOrNull(event.payload["visitId"]),
      encounterId = uuidOrNull(event.payload["encounterId"]),
      admissionId = uuidOrNull(event.payload["admissionId"]),
      category = category,
      rawCode = rawCode,
      name = name,
      quantity = quantity,
      tests = testLines,
      referenceType = event.entityType,
      referenceId = event.entityId,
      fallbackEventId = event.eventId,
      unitPriceOverride = decimalOrNull(event.payload["unitPriceInr"]),
      taxCategory = event.payload["taxCategory"]?.toString(),
      postedBy = uuidOrNull(event.payload["postedBy"]),
    )
  }

  /**
   * Synchronous capture for service completion paths (lab release, radiology completion, OT
   * consumable/procedure). Dedupes on the same referenceType/referenceId as the Kafka event so
   * whichever path runs second is a no-op.
   */
  @Transactional
  fun captureForEntity(
    hospitalId: UUID?,
    patientId: UUID,
    visitId: UUID? = null,
    encounterId: UUID? = null,
    admissionId: UUID? = null,
    category: String,
    code: String?,
    name: String,
    quantity: Int = 1,
    tests: List<ChargeTestLine> = emptyList(),
    referenceType: String,
    referenceId: UUID,
    unitPriceOverride: BigDecimal? = null,
    taxCategory: String? = null,
    postedBy: UUID? = null,
  ): Charge? {
    val effectiveTests = tests.ifEmpty { listOf(ChargeTestLine(code, name, quantity.coerceAtLeast(1))) }
    return captureInternal(
      hospitalId = hospitalId,
      patientId = patientId,
      visitId = visitId,
      encounterId = encounterId,
      admissionId = admissionId,
      category = category,
      rawCode = code ?: category,
      name = name,
      quantity = quantity.coerceAtLeast(1),
      tests = effectiveTests,
      referenceType = referenceType,
      referenceId = referenceId,
      fallbackEventId = null,
      unitPriceOverride = unitPriceOverride,
      taxCategory = taxCategory,
      postedBy = postedBy,
    )
  }

  private fun captureInternal(
    hospitalId: UUID?,
    patientId: UUID,
    visitId: UUID?,
    encounterId: UUID?,
    admissionId: UUID?,
    category: String,
    rawCode: String,
    name: String,
    quantity: Int,
    tests: List<ChargeTestLine>,
    referenceType: String?,
    referenceId: UUID?,
    fallbackEventId: UUID?,
    unitPriceOverride: BigDecimal?,
    taxCategory: String?,
    postedBy: UUID?,
  ): Charge? {
    val dedupeType = referenceType?.takeIf { it in REFERENCE_DEDUPE_TYPES }
    val rawSourceId =
      if (dedupeType != null) {
        dedupeSourceId(dedupeType, referenceId, fallbackEventId)
      } else {
        fallbackEventId ?: dedupeSourceId(referenceType, referenceId, null)
      }
    val sourceId = rawSourceId ?: return null
    // Idempotency: same reference/entity or deterministic source id -> one ledger row.
    chargeRepository.findBySourceEventId(sourceId)?.let { return it }
    if (dedupeType != null && referenceId != null) {
      chargeRepository.findFirstByReferenceTypeAndReferenceIdOrderByPostedAtAsc(dedupeType, referenceId)?.let { return it }
    }
    val effectiveTests = tests.filter { it.quantity > 0 }.ifEmpty { listOf(ChargeTestLine(rawCode, name, quantity.coerceAtLeast(1))) }
    val resolvedEncounterId = encounterId
    val resolvedVisitId =
      visitId
        ?: encounterId?.let { eid -> encounterRepository.findById(eid).orElse(null)?.visitId }
    val tariffs = tariffItemRepository.findByIsActiveTrue(hospitalId)
    val first = effectiveTests.first()
    val firstTariff = TariffCodeResolver.resolve(first.code ?: rawCode, category, first.name ?: name, tariffs)
    val chargeCode: String
    val unitPrice: BigDecimal
    val totalQuantity: Int
    if (unitPriceOverride != null) {
      chargeCode = firstTariff?.code ?: first.code ?: rawCode
      unitPrice = unitPriceOverride.setScale(2, RoundingMode.HALF_UP)
      totalQuantity = first.quantity.coerceAtLeast(1)
    } else if (effectiveTests.size == 1) {
      chargeCode = firstTariff?.code ?: first.code ?: rawCode
      unitPrice = (firstTariff?.priceInr ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
      totalQuantity = first.quantity.coerceAtLeast(1)
    } else {
      // Multiple tests on one order: sum each resolved tariff x quantity into one ledger line.
      val total =
        effectiveTests
          .fold(BigDecimal.ZERO) { acc, line ->
            val tariff = TariffCodeResolver.resolve(line.code, category, line.name, tariffs)
            acc.add((tariff?.priceInr ?: BigDecimal.ZERO).multiply(BigDecimal.valueOf(line.quantity.coerceAtLeast(1).toLong())))
          }.setScale(2, RoundingMode.HALF_UP)
      chargeCode = firstTariff?.code ?: first.code ?: rawCode
      unitPrice = total
      totalQuantity = 1
    }
    val resolvedTaxCategory =
      if (taxCategory != null) {
        GstRules.normalizeTaxCategory(taxCategory, category, unitPrice)
      } else {
        GstRules.defaultTaxCategory(category, unitPrice)
      }
    val hsnCode = firstTariff?.hsnCode?.takeIf { it.isNotBlank() } ?: GstRules.hsnFor(resolvedTaxCategory, category, null)
    val charge =
      chargeRepository.save(
        Charge(
          hospitalId = hospitalId,
          patientId = patientId,
          visitId = resolvedVisitId,
          encounterId = resolvedEncounterId,
          admissionId = admissionId,
          chargeCode = chargeCode,
          chargeName = name.take(255),
          category = category,
          quantity = totalQuantity,
          unitPriceInr = unitPrice,
          totalInr = unitPrice.multiply(BigDecimal.valueOf(totalQuantity.toLong())).setScale(2, RoundingMode.HALF_UP),
          status = "posted",
          insuranceClaimable = true,
          postedBy = postedBy,
          postedAt = Instant.now(),
          referenceType = referenceType,
          referenceId = referenceId,
          sourceEventId = sourceId,
          entryMode = "EVENT",
          taxCategory = resolvedTaxCategory,
          hsnCode = hsnCode,
        ),
      )
    return charge
  }

  private fun uuidOrNull(value: Any?): UUID? = value?.toString()?.let { runCatching { UUID.fromString(it) }.getOrNull() }

  private fun decimalOrNull(value: Any?): BigDecimal? =
    when (value) {
      null -> null
      is BigDecimal -> value
      is Number -> BigDecimal(value.toString())
      else -> value.toString().toBigDecimalOrNull()
    }

  companion object {
    // Entity types with exactly one charge per entity; other producers (e.g. multiple consumables
    // per dialysis session) keep their eventId idempotency.
    private val REFERENCE_DEDUPE_TYPES =
      setOf("lab-order", "radiology-study", "surgical-consumable", "surgery-schedule", "dispensation")

    /** Deterministic source event id from the business entity so sync and Kafka capture collide. */
    fun dedupeSourceId(
      referenceType: String?,
      referenceId: UUID?,
      fallbackEventId: UUID?,
    ): UUID? =
      if (referenceId != null) {
        UUID.nameUUIDFromBytes("${referenceType ?: "event"}:$referenceId".toByteArray())
      } else {
        fallbackEventId
      }
  }
}
