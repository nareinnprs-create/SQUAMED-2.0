package com.squamed.core.ipd.service

import com.squamed.core.admissionrcm.domain.AdmissionBillingLink
import java.util.UUID

/** Selects only the admission-linked, not-yet-invoiced charges for an interim bill. */
object InterimBillScope {
  fun chargeIds(
    admissionId: UUID,
    links: List<AdmissionBillingLink>,
  ): List<UUID> =
    links
      .filter { it.admissionId == admissionId && it.invoiceId == null && it.chargeId != null }
      .mapNotNull { it.chargeId }
      .distinct()
}
