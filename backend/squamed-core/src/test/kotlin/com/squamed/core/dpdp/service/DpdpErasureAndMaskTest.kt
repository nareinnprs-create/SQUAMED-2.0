package com.squamed.core.dpdp.service

import com.squamed.core.patient.domain.PatientRecord
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class DpdpErasureAndMaskTest {
  @Test
  fun `erasure clears identifiers contacts and alternate phone`() {
    val patient =
      PatientRecord(
        hospitalId = UUID.randomUUID(),
        mrn = "MRN-1",
        firstName = "Asha",
        lastName = "Rao",
        dateOfBirth = LocalDate.of(1990, 1, 1),
        gender = "female",
        phone = "9999999999",
        alternatePhone = "8888888888",
        email = "asha@example.com",
        addressLine1 = "1 Main St",
        emergencyContactName = "Ravi",
        emergencyContactPhone = "7777777777",
        emergencyContactRelation = "spouse",
      )
    val fields = DpdpErasure.applyTo(patient)
    assertEquals("ERASED", patient.firstName)
    assertEquals("MRN-1", patient.lastName)
    assertNull(patient.phone)
    assertNull(patient.alternatePhone)
    assertNull(patient.emergencyContactPhone)
    assertEquals("ERASED", patient.recordsStatus)
    assertTrue("identifiers" in fields)
    assertTrue("abhaLinks" in fields)
  }

  @Test
  fun `aadhaar masked to last four while other identifiers stay intact`() {
    assertEquals("XXXX-XXXX-1234", AadhaarMask.mask("AADHAAR", "1234 5678 1234"))
    assertEquals("XXXX-XXXX-1234", AadhaarMask.mask("AADHAAR", "1234"))
    assertEquals("ABHA-1234", AadhaarMask.mask("ABHA", "ABHA-1234"))
    assertNull(AadhaarMask.mask("AADHAAR", null))
  }
}
