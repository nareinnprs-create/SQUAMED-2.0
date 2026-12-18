package com.squamed.core.abdm.api

import com.squamed.core.abdm.domain.ConsentArtefact
import java.time.Instant
import java.util.UUID

data class ConsentRequestDto(
  val patientId: UUID? = null,
  val requestId: String? = null,
  val requester: String? = null,
  /** ABDM purpose code, e.g. CAREMGT, BREAKGLASS. */
  val purpose: String? = null,
  /** Comma-separated FHIR resource types the requester wants. */
  val hiTypes: String? = null,
  val dateFrom: Instant? = null,
  val dateTo: Instant? = null,
  // H3.3: where the bundle goes when granted (the HIU endpoint in a real consent request).
  val requesterUrl: String? = null,
)

data class ConsentDecisionDto(
  val note: String? = null,
  val expiresAt: Instant? = null,
)

data class ConsentArtefactView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val requestId: String,
  val requester: String,
  val purpose: String,
  val hiTypes: List<String>,
  val dateFrom: Instant,
  val dateTo: Instant,
  val status: String,
  val decidedAt: Instant?,
  val expiresAt: Instant?,
  val decisionNote: String?,
  val createdAt: Instant?,
  val requesterUrl: String? = null,
  val consentArtefactId: String? = null,
) {
  companion object {
    fun from(e: ConsentArtefact) =
      ConsentArtefactView(
        id = e.id,
        hospitalId = e.hospitalId,
        patientId = e.patientId,
        requestId = e.requestId,
        requester = e.requester,
        purpose = e.purpose,
        hiTypes =
          e.hiTypes
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() },
        dateFrom = e.dateFrom,
        dateTo = e.dateTo,
        status = e.status,
        decidedAt = e.decidedAt,
        expiresAt = e.expiresAt,
        decisionNote = e.decisionNote,
        createdAt = e.createdAt,
        requesterUrl = e.requesterUrl,
        consentArtefactId = e.consentArtefactId,
      )
  }
}

data class AbhaVerifyDto(
  val abhaNumber: String? = null,
  val abhaAddress: String? = null,
  val patientId: UUID? = null,
)

data class AbhaVerifyView(
  val verified: Boolean,
  val mode: String,
  val abhaNumber: String?,
  val abhaAddress: String?,
  val displayName: String?,
  val message: String,
)

data class AbhaLinkDto(
  val patientId: UUID? = null,
  val abhaNumber: String? = null,
  val abhaAddress: String? = null,
  /** Sandbox accepts any 6-digit OTP (or none); live forwards to the gateway. */
  val otp: String? = null,
)

data class AbhaLinkView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val abhaNumber: String?,
  val abhaAddress: String?,
  val displayName: String?,
  val status: String,
  val mode: String,
  val verifiedAt: Instant?,
  val createdAt: Instant?,
)
