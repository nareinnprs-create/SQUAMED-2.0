package com.squamed.core.surgery.service

import com.squamed.core.encounter.domain.Encounter
import com.squamed.core.ipd.domain.Admission
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.UUID

class SurgeryChargeContextResolverTest {
  @Test
  fun `resolves encounter visit and admission context from admission`() {
    val patientId = UUID.randomUUID()
    val admissionId = UUID.randomUUID()
    val encounterId = UUID.randomUUID()
    val visitId = UUID.randomUUID()
    val admission =
      Admission(
        hospitalId = UUID.randomUUID(),
        patientId = patientId,
        encounterId = encounterId,
        visitId = visitId,
      ).also { it.id = admissionId }
    val context =
      SurgeryChargeContextResolver.resolve(
        schedulePatientId = patientId,
        scheduleAdmissionId = admissionId,
        admission = admission,
        encounter = null,
      )
    assertEquals(patientId, context.patientId)
    assertEquals(admissionId, context.admissionId)
    assertEquals(encounterId, context.encounterId)
    assertEquals(visitId, context.visitId)
  }

  @Test
  fun `falls back to encounter when admission has no context`() {
    val patientId = UUID.randomUUID()
    val encounterId = UUID.randomUUID()
    val visitId = UUID.randomUUID()
    val encounter =
      Encounter(
        patientId = patientId,
        visitId = visitId,
      ).also { it.id = encounterId }
    val context =
      SurgeryChargeContextResolver.resolve(
        schedulePatientId = patientId,
        scheduleAdmissionId = null,
        admission = null,
        encounter = encounter,
      )
    assertNull(context.admissionId)
    assertEquals(encounterId, context.encounterId)
    assertEquals(visitId, context.visitId)
  }
}
