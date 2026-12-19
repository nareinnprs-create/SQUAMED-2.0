package com.squamed.core.consent.api

import com.squamed.core.consent.domain.Consent
import com.squamed.core.consent.domain.ConsentChannelOptIn
import java.time.Instant
import java.util.UUID

data class ConsentCaptureDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val purpose: String? = null,
  val consentType: String? = null,
  val templateId: UUID? = null,
  val language: String? = null,
  val scope: String? = null,
  val signatureData: String? = null,
  val signedByName: String? = null,
  val signatureMethod: String? = null,
  val witnessName: String? = null,
  val witnessRelation: String? = null,
  val witnessIdType: String? = null,
  val witnessIdNumber: String? = null,
  val witnessPhotoData: String? = null,
  val procedureCode: String? = null,
  val procedureName: String? = null,
  val statutoryFormCode: String? = null,
  val expiresAt: Instant? = null,
  val channelOptIns: List<ChannelOptInDto>? = null,
)

data class ChannelOptInDto(
  val channel: String? = null,
  val optedIn: Boolean? = null,
)

data class ConsentWithdrawDto(
  val reason: String? = null,
)

data class ConsentView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val purpose: String,
  val status: String,
  val scope: String?,
  val signaturePresent: Boolean,
  val signedByName: String?,
  val signedAt: Instant?,
  val expiresAt: Instant?,
  val withdrawnAt: Instant?,
  val channelOptIns: List<ChannelOptInDto>,
  val encounterId: UUID? = null,
  val consentType: String? = null,
  val templateId: UUID? = null,
  val templateVersion: Int? = null,
  val language: String = "en",
  val witnessName: String? = null,
  val witnessRelation: String? = null,
  val witnessSignedAt: Instant? = null,
  val revokedAt: Instant? = null,
  val revocationReason: String? = null,
  val signatureMethod: String? = null,
  val witnessIdType: String? = null,
  val witnessIdNumber: String? = null,
  val witnessPhotoPresent: Boolean = false,
  val witnessPhotoHash: String? = null,
  val statutoryFormCode: String? = null,
  val procedureCode: String? = null,
  val procedureName: String? = null,
  val printCount: Int = 0,
  val lastPrintedAt: Instant? = null,
) {
  companion object {
    fun from(
      consent: Consent,
      optIns: List<ConsentChannelOptIn>,
      now: Instant,
    ): ConsentView =
      ConsentView(
        id = consent.id,
        hospitalId = consent.hospitalId,
        patientId = consent.patientId,
        purpose = consent.purpose,
        status =
          Consent.effectiveStatus(
            consent.status,
            consent.expiresAt,
            consent.withdrawnAt,
            now,
            consent.revokedAt,
          ),
        scope = consent.scope,
        signaturePresent = !consent.signatureData.isNullOrBlank(),
        signedByName = consent.signedByName,
        signedAt = consent.signedAt,
        expiresAt = consent.expiresAt,
        withdrawnAt = consent.withdrawnAt,
        channelOptIns = optIns.map { ChannelOptInDto(channel = it.channel, optedIn = it.optedIn) },
        encounterId = consent.encounterId,
        consentType = consent.consentType,
        templateId = consent.templateId,
        templateVersion = consent.templateVersion,
        language = consent.language,
        witnessName = consent.witnessName,
        witnessRelation = consent.witnessRelation,
        witnessSignedAt = consent.witnessSignedAt,
        revokedAt = consent.revokedAt,
        revocationReason = consent.revocationReason,
        signatureMethod = consent.signatureMethod,
        witnessIdType = consent.witnessIdType,
        witnessIdNumber = consent.witnessIdNumber,
        witnessPhotoPresent = !consent.witnessPhotoData.isNullOrBlank(),
        witnessPhotoHash = consent.witnessPhotoHash,
        statutoryFormCode = consent.statutoryFormCode,
        procedureCode = consent.procedureCode,
        procedureName = consent.procedureName,
        printCount = consent.printCount,
        lastPrintedAt = consent.lastPrintedAt,
      )
  }
}
