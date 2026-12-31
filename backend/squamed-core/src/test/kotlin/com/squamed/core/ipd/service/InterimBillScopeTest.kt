package com.squamed.core.ipd.service

import com.squamed.core.admissionrcm.domain.AdmissionBillingLink
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

class InterimBillScopeTest {
  @Test
  fun `interim bill selects only this admission's un-invoiced charges`() {
    val hospitalId = UUID.randomUUID()
    val admissionId = UUID.randomUUID()
    val patientId = UUID.randomUUID()
    val chargeA = UUID.randomUUID()
    val chargeB = UUID.randomUUID()
    val otherCharge = UUID.randomUUID()
    val links =
      listOf(
        AdmissionBillingLink(hospitalId = hospitalId, admissionId = admissionId, patientId = patientId, chargeId = chargeA),
        AdmissionBillingLink(hospitalId = hospitalId, admissionId = admissionId, patientId = patientId, chargeId = chargeB, invoiceId = UUID.randomUUID()),
        AdmissionBillingLink(hospitalId = hospitalId, admissionId = admissionId, patientId = patientId, chargeId = null),
        AdmissionBillingLink(hospitalId = hospitalId, admissionId = UUID.randomUUID(), patientId = patientId, chargeId = otherCharge),
      )
    assertEquals(listOf(chargeA), InterimBillScope.chargeIds(admissionId, links))
  }
}
