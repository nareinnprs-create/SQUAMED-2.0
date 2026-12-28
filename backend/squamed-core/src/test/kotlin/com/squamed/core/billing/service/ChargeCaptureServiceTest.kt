package com.squamed.core.billing.service

import com.squamed.core.billing.domain.Charge
import com.squamed.core.billing.domain.TariffItem
import com.squamed.core.billing.repository.ChargeRepository
import com.squamed.core.billing.repository.TariffItemRepository
import com.squamed.core.encounter.domain.Encounter
import com.squamed.core.encounter.repository.EncounterRepository
import com.squamed.core.events.DomainEvent
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.util.Optional
import java.util.UUID

class ChargeCaptureServiceTest {
  private val hospitalId = UUID.randomUUID()
  private val patientId = UUID.randomUUID()
  private val orderId = UUID.randomUUID()
  private val chargeRepository = mockk<ChargeRepository>()
  private val tariffItemRepository = mockk<TariffItemRepository>()
  private val encounterRepository = mockk<EncounterRepository>()
  private val service = ChargeCaptureService(chargeRepository, tariffItemRepository, encounterRepository)
  private var stored: Charge? = null

  private fun stubRepositories(tariffs: List<TariffItem>) {
    every { tariffItemRepository.findByIsActiveTrue(hospitalId) } returns tariffs
    every { chargeRepository.findBySourceEventId(any()) } answers {
      if (stored?.sourceEventId == firstArg<UUID>()) stored else null
    }
    every { chargeRepository.findFirstByReferenceTypeAndReferenceIdOrderByPostedAtAsc(any(), any()) } answers {
      val type = firstArg<String>()
      val id = secondArg<UUID>()
      if (stored?.referenceType == type && stored?.referenceId == id) stored else null
    }
    every { chargeRepository.save(any()) } answers {
      firstArg<Charge>().also {
        if (it.id == null) it.id = UUID.randomUUID()
        stored = it
      }
    }
  }

  @Test
  fun `lab event with demo test code resolves seeded tariff and carries encounter visit`() {
    val encounterId = UUID.randomUUID()
    val visitId = UUID.randomUUID()
    stubRepositories(listOf(TariffItem(code = "CHG-LAB-CBC", name = "Complete Blood Count", priceInr = BigDecimal("300.00"), hsnCode = "9993")))
    every { encounterRepository.findById(encounterId) } returns
      Optional.of(
        Encounter(
          hospitalId = hospitalId,
          visitId = visitId,
          patientId = patientId,
        ).also { it.id = encounterId },
      )
    val event =
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "billing.chargeable_performed",
        occurredAt = Instant.now(),
        source = "lab-service",
        entityType = "lab-order",
        entityId = orderId,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "patientId" to patientId.toString(),
            "encounterId" to encounterId.toString(),
            "chargeCategory" to "LAB",
            "tests" to listOf(mapOf("testCode" to "DEMO-CBC", "testName" to "Complete Blood Count (CBC)", "quantity" to 1)),
          ),
      )
    val charge = service.capture(event)
    assertNotNull(charge)
    assertEquals("CHG-LAB-CBC", charge!!.chargeCode)
    assertEquals(0, charge.unitPriceInr.compareTo(BigDecimal("300.00")))
    assertEquals(encounterId, charge.encounterId)
    assertEquals(visitId, charge.visitId)
    assertEquals("EXEMPT_SERVICE", charge.taxCategory)
    assertEquals("9993", charge.hsnCode)
  }

  @Test
  fun `kafka replay and synchronous capture converge on one charge`() {
    stubRepositories(listOf(TariffItem(code = "CHG-RAD-XR-CHEST", name = "X-ray Chest PA", priceInr = BigDecimal("500.00"), hsnCode = "9993")))
    val first =
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "billing.chargeable_performed",
        occurredAt = Instant.now(),
        source = "radiology-service",
        entityType = "radiology-study",
        entityId = orderId,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "patientId" to patientId.toString(),
            "chargeCategory" to "IMAGING",
            "tests" to listOf(mapOf("testCode" to "DX", "testName" to "CHEST", "quantity" to 1)),
          ),
      )
    val captured = service.capture(first)
    assertNotNull(captured)
    assertEquals("CHG-RAD-XR-CHEST", captured!!.chargeCode)
    assertEquals(0, captured.unitPriceInr.compareTo(BigDecimal("500.00")))

    // Sync path uses the same entity reference as the event.
    val sync =
      service.captureForEntity(
        hospitalId = hospitalId,
        patientId = patientId,
        category = "IMAGING",
        code = "DX",
        name = "CHEST",
        referenceType = "radiology-study",
        referenceId = orderId,
      )
    assertSame(captured, sync)

    // Kafka replay with a different random eventId still dedupes on reference.
    val replay = first.copy(eventId = UUID.randomUUID())
    assertSame(captured, service.capture(replay))
    verify(exactly = 1) { chargeRepository.save(any()) }
  }

  @Test
  fun `dedupe source id is deterministic per entity reference`() {
    val first = ChargeCaptureService.dedupeSourceId("lab-order", orderId, UUID.randomUUID())
    val second = ChargeCaptureService.dedupeSourceId("lab-order", orderId, UUID.randomUUID())
    assertEquals(first, second)
    val other = ChargeCaptureService.dedupeSourceId("lab-order", UUID.randomUUID(), UUID.randomUUID())
    assertEquals(false, first == other)
    val fallbackId = UUID.randomUUID()
    assertEquals(fallbackId, ChargeCaptureService.dedupeSourceId("x", null, fallbackId))
  }
}
