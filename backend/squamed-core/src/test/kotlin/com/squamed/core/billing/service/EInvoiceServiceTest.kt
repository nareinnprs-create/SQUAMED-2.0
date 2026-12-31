package com.squamed.core.billing.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.billing.domain.EInvoiceSubmission
import com.squamed.core.billing.domain.HospitalTaxProfile
import com.squamed.core.billing.domain.Invoice
import com.squamed.core.billing.domain.InvoiceLine
import com.squamed.core.billing.domain.TaxLine
import com.squamed.core.billing.repository.EInvoiceSubmissionRepository
import com.squamed.core.billing.repository.HospitalTaxProfileRepository
import com.squamed.core.billing.repository.InvoiceLineRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.TaxLineRepository
import com.squamed.core.hospitalconfig.domain.Hospital
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal
import java.time.Instant
import java.util.Optional
import java.util.UUID

class EInvoiceServiceTest {
  private val hospitalId = UUID.randomUUID()
  private val invoiceId = UUID.randomUUID()
  private val invoiceRepository = mockk<InvoiceRepository>()
  private val invoiceLineRepository = mockk<InvoiceLineRepository>()
  private val taxLineRepository = mockk<TaxLineRepository>()
  private val taxProfileRepository = mockk<HospitalTaxProfileRepository>()
  private val hospitalRepository = mockk<HospitalRepository>()
  private val patientRepository = mockk<PatientRecordRepository>()
  private val submissionRepository = mockk<EInvoiceSubmissionRepository>()
  private val service =
    EInvoiceService(
      invoiceRepository,
      invoiceLineRepository,
      taxLineRepository,
      taxProfileRepository,
      hospitalRepository,
      patientRepository,
      submissionRepository,
      ObjectMapper(),
    )

  private fun invoice(): Invoice =
    Invoice(
      hospitalId = hospitalId,
      patientId = UUID.randomUUID(),
      invoiceNumber = "INV-2026-0001",
      subtotalInr = BigDecimal("1000.00"),
      discountInr = BigDecimal.ZERO,
      taxInr = BigDecimal("50.00"),
      totalInr = BigDecimal("1050.00"),
      amountDueInr = BigDecimal("1050.00"),
      issuedAt = Instant.parse("2026-12-19T10:00:00Z"),
    ).also { it.id = invoiceId }

  @Test
  fun generatesGstPayloadAndLogsSandboxSubmission() {
    every { invoiceRepository.findById(invoiceId) } returns Optional.of(invoice())
    every { taxProfileRepository.findByHospitalId(hospitalId) } returns
      HospitalTaxProfile(hospitalId = hospitalId, gstin = "27AABCS1429B1Z1", stateCode = "27")
    every { hospitalRepository.findById(hospitalId) } returns
      Optional.of(Hospital(name = "Demo Hospital", code = "DEMO", country = "India", city = "Pune"))
    every { patientRepository.findById(any()) } returns Optional.empty()
    every { invoiceLineRepository.findByInvoiceId(invoiceId) } returns
      listOf(
        InvoiceLine(
          invoiceId = invoiceId,
          description = "Pharmacy item",
          quantity = 1,
          unitPriceInr = BigDecimal("1000.00"),
          totalInr = BigDecimal("1000.00"),
          hsnCode = "3004",
        ),
      )
    every { taxLineRepository.findByInvoiceId(invoiceId) } returns
      listOf(
        TaxLine(
          invoiceId = invoiceId,
          hsnCode = "3004",
          taxCategory = "GOODS_GST_5",
          taxableInr = BigDecimal("1000.00"),
          ratePct = BigDecimal("5"),
          taxInr = BigDecimal("50.00"),
        ),
      )
    every { submissionRepository.save(any()) } answers { firstArg<EInvoiceSubmission>() }

    val payload = service.generate(hospitalId, invoiceId)
    assertEquals("1.1", payload["Version"])
    assertNotNull(payload["TranDtls"])
    assertNotNull(payload["DocDtls"])
    @Suppress("UNCHECKED_CAST")
    val seller = payload["SellerDtls"] as Map<String, Any?>
    assertEquals("27AABCS1429B1Z1", seller["Gstin"])
    assertNotNull(seller["LglNm"])
    assertNotNull(seller["Stcd"])
    @Suppress("UNCHECKED_CAST")
    val buyer = payload["BuyerDtls"] as Map<String, Any?>
    assertEquals("27", buyer["Pos"])
    @Suppress("UNCHECKED_CAST")
    val items = payload["ItemList"] as List<Map<String, Any?>>
    assertEquals("3004", items.first()["HsnCd"])
    assertEquals("NOS", items.first()["Unit"])
    assertEquals(BigDecimal("1000.00"), items.first()["AssAmt"])
    assertNotNull(items.first()["CgstAmt"])
    assertNotNull(items.first()["SgstAmt"])
    @Suppress("UNCHECKED_CAST")
    val totals = payload["ValDtls"] as Map<String, Any?>
    assertEquals(BigDecimal("1050.00"), totals["TotInvVal"])
    assertNotNull(totals["AssVal"])
    assertTrue(service.signPayload(payload)["Signature"].toString().startsWith("SANDBOX-UNSIGNED-"))

    val submission = service.send(hospitalId, invoiceId, "sandbox", null)
    assertEquals("SANDBOX_ACKNOWLEDGED", submission.status)
    assertEquals("sandbox", submission.mode)
    assertNotNull(submission.irn)
    assertTrue(submission.irn!!.isNotBlank())
    assertNotNull(submission.ackNo)
  }

  @Test
  fun rejectsUnsupportedMode() {
    assertThrows<IllegalArgumentException> {
      service.send(hospitalId, invoiceId, "live", null)
    }
  }
}
