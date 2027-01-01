package com.squamed.core.billing.service

import com.squamed.core.billing.domain.HospitalTaxProfile
import com.squamed.core.billing.domain.Invoice
import com.squamed.core.billing.domain.Payment
import com.squamed.core.billing.repository.CreditNoteRepository
import com.squamed.core.billing.repository.HospitalTaxProfileRepository
import com.squamed.core.billing.repository.InvoiceLineRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.PaymentRepository
import com.squamed.core.billing.repository.TaxLineRepository
import com.squamed.core.contenti18n.service.ContentI18nService
import com.squamed.core.hospitalconfig.domain.Hospital
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.Optional
import java.util.UUID

class PrintServiceLocaleTest {
  private val hospitalId = UUID.randomUUID()
  private val invoiceId = UUID.randomUUID()
  private val paymentId = UUID.randomUUID()
  private val patientId = UUID.randomUUID()
  private val paymentRepository = mockk<PaymentRepository>()
  private val invoiceRepository = mockk<InvoiceRepository>()
  private val hospitalRepository = mockk<HospitalRepository>()
  private val taxProfileRepository = mockk<HospitalTaxProfileRepository>()
  private val patientRepository = mockk<PatientRecordRepository>()
  private val contentI18nService = mockk<ContentI18nService>()
  private val service =
    PrintService(
      invoiceRepository,
      mockk<InvoiceLineRepository>(relaxed = true),
      paymentRepository,
      mockk<TaxLineRepository>(relaxed = true),
      mockk<CreditNoteRepository>(relaxed = true),
      taxProfileRepository,
      hospitalRepository,
      patientRepository,
      mockk<CreditService>(relaxed = true),
      contentI18nService,
    )

  private val translations =
    mapOf(
      "print.receipt.title" to "भुगतान रसीद",
      "print.invoice.patient" to "मरीज़",
      "print.invoice.balance_due" to "बकाया राशि",
    )

  private fun stubReceipt() {
    val payment =
      Payment(
        invoiceId = invoiceId,
        patientId = patientId,
        amountInr = BigDecimal("500.00"),
        method = "cash",
        reference = "RCPT-1",
        receivedAt = Instant.parse("2026-12-19T10:00:00Z"),
        counterName = "Counter 1",
      ).also { it.id = paymentId }
    val invoice =
      Invoice(
        hospitalId = hospitalId,
        patientId = patientId,
        invoiceNumber = "INV-2026-0001",
        totalInr = BigDecimal("1000.00"),
        amountPaidInr = BigDecimal("500.00"),
        amountDueInr = BigDecimal("500.00"),
        issuedAt = Instant.parse("2026-12-19T09:00:00Z"),
      ).also { it.id = invoiceId }
    val patient =
      PatientRecord(
        hospitalId = hospitalId,
        mrn = "MRN-1",
        firstName = "Asha",
        lastName = "Rao",
        dateOfBirth = LocalDate.of(1990, 1, 1),
        gender = "F",
      )
    every { paymentRepository.findById(paymentId) } returns Optional.of(payment)
    every { invoiceRepository.findById(invoiceId) } returns Optional.of(invoice)
    every { hospitalRepository.findById(hospitalId) } returns
      Optional.of(Hospital(name = "Demo Hospital", code = "DEMO", country = "India"))
    every { taxProfileRepository.findByHospitalId(hospitalId) } returns HospitalTaxProfile(hospitalId = hospitalId)
    every { patientRepository.findById(patientId) } returns Optional.of(patient)
    every { contentI18nService.translate(hospitalId, any(), any(), any()) } answers {
      val locale = secondArg<String>()
      val key = thirdArg<String>()
      val source = invocation.args[3] as String
      if (locale == "hi") translations[key] ?: source else source
    }
  }

  @Test
  fun `payment receipt renders translated labels when locale is passed`() {
    stubReceipt()
    val result = service.paymentReceipt(hospitalId, paymentId, "a4", "hi")
    val html = result["html"].toString()
    val thermal = result["thermalText"].toString()

    assertTrue(html.contains("भुगतान रसीद"))
    assertTrue(html.contains("मरीज़"))
    assertTrue(html.contains("बकाया राशि"))
    assertTrue(html.contains("<html lang=\"hi\">"))
    assertTrue(thermal.contains("भुगतान रसीद"))
    assertFalse(html.contains("Payment Receipt"))
  }

  @Test
  fun `payment receipt keeps English fallback by default`() {
    stubReceipt()
    val result = service.paymentReceipt(hospitalId, paymentId, "a4")
    val html = result["html"].toString()

    assertTrue(html.contains("Payment Receipt"))
    assertTrue(html.contains("Balance due"))
    assertTrue(html.contains("<html lang=\"en\">"))
  }
}
