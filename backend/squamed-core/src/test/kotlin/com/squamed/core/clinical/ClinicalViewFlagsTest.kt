package com.squamed.core.clinical

import com.squamed.core.laboratory.api.LabTestRequestView
import com.squamed.core.laboratory.domain.LabTestRequest
import com.squamed.core.pharmacy.api.PharmacyStockView
import com.squamed.core.pharmacy.domain.PharmacyStock
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class ClinicalViewFlagsTest {
  @Test
  fun pharmacyStockViewClassifiesExpiryWindows() {
    val hospitalId = UUID.randomUUID()
    val expired = PharmacyStock(hospitalId = hospitalId, drugName = "A", expiryDate = LocalDate.now().minusDays(1))
    val near = PharmacyStock(hospitalId = hospitalId, drugName = "B", expiryDate = LocalDate.now().plusDays(10))
    val ok = PharmacyStock(hospitalId = hospitalId, drugName = "C", expiryDate = LocalDate.now().plusDays(60))
    assertEquals("EXPIRED", PharmacyStockView.from(expired).expiryStatus)
    assertEquals("NEAR_EXPIRY", PharmacyStockView.from(near).expiryStatus)
    assertEquals("OK", PharmacyStockView.from(ok).expiryStatus)
  }

  @Test
  fun labTestRequestViewDerivesAbnormalFlagFromRange() {
    val orderId = UUID.randomUUID()

    fun view(
      value: String,
      range: String,
    ) = LabTestRequestView.from(
      LabTestRequest(
        labOrderId = orderId,
        testCode = "K",
        testName = "Potassium",
        resultValue = value,
        referenceRange = range,
        isAbnormal = true,
      ),
    )
    assertEquals("H", view("6.0", "3.5-5.1").abnormalFlag)
    assertEquals("L", view("2.0", "3.5-5.1").abnormalFlag)
    assertEquals("N", view("4.0", "3.5-5.1").abnormalFlag)
  }
}
