package com.squamed.core.surgery.service

import com.squamed.core.encounter.domain.Encounter
import com.squamed.core.ipd.domain.Admission
import java.util.UUID

data class SurgeryChargeContext(
  val patientId: UUID,
  val admissionId: UUID? = null,
  val encounterId: UUID? = null,
  val visitId: UUID? = null,
)

/** Resolves billing context for surgery procedure/consumable charges from the linked admission/encounter. */
object SurgeryChargeContextResolver {
  fun resolve(
    schedulePatientId: UUID,
    scheduleAdmissionId: UUID?,
    admission: Admission?,
    encounter: Encounter?,
  ): SurgeryChargeContext {
    val patientId = admission?.patientId ?: schedulePatientId
    val admissionId = scheduleAdmissionId ?: admission?.id
    val encounterId = admission?.encounterId ?: encounter?.id
    val visitId = admission?.visitId ?: encounter?.visitId
    return SurgeryChargeContext(
      patientId = patientId,
      admissionId = admissionId,
      encounterId = encounterId,
      visitId = visitId,
    )
  }
}
