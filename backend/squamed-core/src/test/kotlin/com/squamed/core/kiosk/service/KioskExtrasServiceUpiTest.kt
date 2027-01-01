package com.squamed.core.kiosk.service

import com.squamed.core.billing.api.PaymentCreateDto
import com.squamed.core.billing.api.PaymentView
import com.squamed.core.billing.domain.Invoice
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.service.BillingService
import com.squamed.core.common.numbering.DocumentNumbering
import com.squamed.core.kiosk.domain.KioskPaymentReceipt
import com.squamed.core.kiosk.repository.KioskCampusRepository
import com.squamed.core.kiosk.repository.KioskMapEdgeRepository
import com.squamed.core.kiosk.repository.KioskMapNodeRepository
import com.squamed.core.kiosk.repository.KioskPaymentReceiptRepository
import com.squamed.core.kiosk.repository.KioskReportCollectionRepository
import com.squamed.core.laboratory.repository.LabReportRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.radiology.repository.RadiologyReportRepository
import com.squamed.core.receptionqueue.service.KioskService
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class KioskExtrasServiceUpiTest {
  private val kioskService = mockk<KioskService>()
  private val invoiceRepository = mockk<InvoiceRepository>()
  private val billingService = mockk<BillingService>()
  private val labReportRepository = mockk<LabReportRepository>(relaxed = true)
  private val radiologyReportRepository = mockk<RadiologyReportRepository>(relaxed = true)
  private val receiptRepository = mockk<KioskPaymentReceiptRepository>()
  private val collectionRepository = mockk<KioskReportCollectionRepository>(relaxed = true)
  private val campusRepository = mockk<KioskCampusRepository>(relaxed = true)
  private val nodeRepository = mockk<KioskMapNodeRepository>(relaxed = true)
  private val edgeRepository = mockk<KioskMapEdgeRepository>(relaxed = true)
  private val numbering = mockk<DocumentNumbering>()

  private val hospitalId = UUID.randomUUID()
  private val patientId = UUID.randomUUID()
  private val invoiceId = UUID.randomUUID()
  private val paymentId = UUID.randomUUID()
  private val actorId = UUID.randomUUID()
  private val phone = "9999999999"
  private val patient =
    PatientRecord(
      hospitalId = hospitalId,
      mrn = "MRN-1",
      firstName = "Asha",
      lastName = "Rao",
      dateOfBirth = LocalDate.of(1990, 1, 1),
      gender = "female",
      phone = phone,
    ).also { it.id = patientId }
  private val invoice =
    Invoice(
      hospitalId = hospitalId,
      patientId = patientId,
      invoiceNumber = "INV-1",
      totalInr = BigDecimal("200.00"),
      amountDueInr = BigDecimal("200.00"),
    ).also { it.id = invoiceId }
  private val receiptSlot = slot<KioskPaymentReceipt>()
  private val paymentDtoSlot = slot<PaymentCreateDto>()

  private lateinit var service: KioskExtrasService

  @BeforeEach
  fun setUp() {
    every { kioskService.lookupPatient("mobile", phone, hospitalId, null) } returns patient
    every { invoiceRepository.findByIdAndHospitalId(invoiceId, hospitalId) } returns invoice
    every { numbering.next(hospitalId, "KIOSK_PAYMENT") } returns 1L
    every { receiptRepository.save(capture(receiptSlot)) } answers { receiptSlot.captured }
    every { billingService.recordPayment(invoiceId, capture(paymentDtoSlot), actorId, hospitalId) } answers {
      val dto = paymentDtoSlot.captured
      PaymentView(
        id = paymentId,
        invoiceId = invoiceId,
        patientId = patientId,
        amountInr = dto.amountInr ?: BigDecimal.ZERO,
        method = dto.method?.lowercase() ?: "cash",
        reference = dto.reference,
        status = "completed",
        receivedBy = actorId,
        receivedAt = Instant.now(),
        createdAt = Instant.now(),
      )
    }
    service =
      KioskExtrasService(
        kioskService = kioskService,
        invoiceRepository = invoiceRepository,
        billingService = billingService,
        labReportRepository = labReportRepository,
        radiologyReportRepository = radiologyReportRepository,
        receiptRepository = receiptRepository,
        collectionRepository = collectionRepository,
        campusRepository = campusRepository,
        nodeRepository = nodeRepository,
        edgeRepository = edgeRepository,
        numbering = numbering,
      )
  }

  @Test
  fun `upi payment is accepted with reference status and sandbox intent`() {
    val result =
      service.pay(
        hospitalId,
        "mobile",
        phone,
        invoiceId,
        BigDecimal("50.00"),
        "upi",
        "en",
        actorId,
        reference = "UTR123456",
      )
    assertEquals("KP-000001", result["receiptNumber"])
    assertEquals("UPI", result["method"])
    assertEquals("UTR123456", result["paymentReference"])
    assertEquals("completed", result["paymentStatus"])
    assertEquals("upi", paymentDtoSlot.captured.method?.lowercase())
    assertEquals("UTR123456", paymentDtoSlot.captured.reference)
    val intent = result["upiIntent"] as String
    assertTrue(intent.startsWith("upi://pay?"))
    assertTrue(intent.contains("am=50.00"))
    assertEquals("UPI", receiptSlot.captured.method)
    assertEquals("UTR123456", receiptSlot.captured.paymentReference)
    assertEquals("completed", receiptSlot.captured.paymentStatus)
  }

  @Test
  fun `upi payment without client reference gets generated reference`() {
    val result =
      service.pay(
        hospitalId,
        "mobile",
        phone,
        invoiceId,
        BigDecimal("25.00"),
        "UPI",
        "en",
        actorId,
      )
    val reference = result["paymentReference"] as String
    assertTrue(reference.startsWith("UPI-"))
    assertNotNull(result["upiIntent"])
  }

  @Test
  fun `cash payment has no upi intent and unknown method is rejected`() {
    val cash =
      service.pay(
        hospitalId,
        "mobile",
        phone,
        invoiceId,
        BigDecimal("10.00"),
        "cash",
        "en",
        actorId,
      )
    assertNull(cash["upiIntent"])
    assertNull(cash["paymentReference"])

    val invalidMethod =
      assertThrows<IllegalArgumentException> {
        service.pay(hospitalId, "mobile", phone, invoiceId, BigDecimal("10.00"), "crypto", "en", actorId)
      }
    assertEquals("KIOSK_PAYMENT_METHOD_INVALID", invalidMethod.message)
  }

  @Test
  fun `non positive amount is rejected before payment`() {
    val error =
      assertThrows<IllegalArgumentException> {
        service.pay(hospitalId, "mobile", phone, invoiceId, BigDecimal.ZERO, "upi", "en", actorId)
      }
    assertEquals("KIOSK_AMOUNT_INVALID", error.message)
  }
}
