package com.squamed.core.pharmacy.service

import com.squamed.core.billing.domain.Charge
import com.squamed.core.billing.repository.ChargeRepository
import com.squamed.core.billing.repository.CreditNoteRepository
import com.squamed.core.billing.repository.InvoiceLineRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.TaxLineRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.util.Optional
import java.util.UUID

class OpdSaleComplianceRulesTest {
  @Test
  fun `schedule registers and second authorizer rules cover H H1 X and NDPS`() {
    assertTrue(OpdSaleComplianceRules.requiresRegister("H"))
    assertTrue(OpdSaleComplianceRules.requiresRegister("H1"))
    assertTrue(OpdSaleComplianceRules.requiresRegister("X"))
    assertTrue(OpdSaleComplianceRules.requiresRegister("NDPS"))
    assertFalse(OpdSaleComplianceRules.requiresRegister("OTC"))
    assertTrue(OpdSaleComplianceRules.requiresSecondAuthorizer(listOf("H", "X")))
    assertTrue(OpdSaleComplianceRules.requiresSecondAuthorizer(listOf("NDPS")))
    assertFalse(OpdSaleComplianceRules.requiresSecondAuthorizer(listOf("H", "H1")))
  }

  @Test
  fun `reverse charge cancels un-invoiced linked charge`() {
    val chargeRepository = mockk<ChargeRepository>()
    val invoiceRepository = mockk<InvoiceRepository>()
    val invoiceLineRepository = mockk<InvoiceLineRepository>()
    val taxLineRepository = mockk<TaxLineRepository>()
    val creditNoteRepository = mockk<CreditNoteRepository>()
    val service = BillingLinkService(chargeRepository, invoiceRepository, invoiceLineRepository, taxLineRepository, creditNoteRepository)
    val charge =
      Charge(
        hospitalId = UUID.randomUUID(),
        patientId = UUID.randomUUID(),
        chargeName = "Pharmacy sale",
        quantity = 2,
        unitPriceInr = BigDecimal("100.00"),
        totalInr = BigDecimal("200.00"),
      ).also { it.id = UUID.randomUUID() }
    every { chargeRepository.findById(charge.id!!) } returns Optional.of(charge)
    val saved = slot<Charge>()
    every { chargeRepository.save(capture(saved)) } answers { saved.captured }

    val reversed = service.reverseCharge(charge.id, BigDecimal("50.00"), "partial return", null, charge.hospitalId)
    assertEquals(BigDecimal("50.00"), reversed)
    assertEquals(BigDecimal("150.00"), saved.captured.totalInr)
    assertEquals("posted", saved.captured.status)

    val full = service.reverseCharge(charge.id, BigDecimal("150.00"), "full return", null, charge.hospitalId)
    assertEquals(BigDecimal("150.00"), full)
    assertEquals("cancelled", saved.captured.status)
    verify(exactly = 2) { chargeRepository.save(any()) }
  }
}
