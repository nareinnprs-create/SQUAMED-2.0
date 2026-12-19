package com.squamed.core.consent.api

import com.squamed.core.consent.domain.ConsentHistory
import com.squamed.core.consent.domain.ConsentTemplate
import java.time.Instant
import java.util.UUID

data class ConsentTemplateCreateDto(
  val hospitalId: UUID? = null,
  val code: String? = null,
  val name: String? = null,
  val consentType: String? = null,
  val templateVersion: Int? = null,
  val language: String? = null,
  val title: String? = null,
  val body: String? = null,
  val requiresWitness: Boolean? = null,
  val requiresSignature: Boolean? = null,
  val statutoryFormCode: String? = null,
)

data class ConsentTemplateView(
  val id: UUID?,
  val hospitalId: UUID?,
  val code: String,
  val name: String,
  val consentType: String,
  val templateVersion: Int,
  val language: String,
  val title: String,
  val body: String,
  val requiresWitness: Boolean,
  val requiresSignature: Boolean,
  val active: Boolean,
  val statutoryFormCode: String? = null,
) {
  companion object {
    fun from(e: ConsentTemplate) =
      ConsentTemplateView(
        id = e.id,
        hospitalId = e.hospitalId,
        code = e.code,
        name = e.name,
        consentType = e.consentType,
        templateVersion = e.templateVersion,
        language = e.language,
        title = e.title,
        body = e.body,
        requiresWitness = e.requiresWitness,
        requiresSignature = e.requiresSignature,
        active = e.active,
        statutoryFormCode = e.statutoryFormCode,
      )
  }
}

data class ConsentSignDto(
  val signatureData: String? = null,
  val signedByName: String? = null,
  val signatureMethod: String? = null,
)

data class ConsentWitnessDto(
  val witnessName: String? = null,
  val witnessRelation: String? = null,
  val witnessIdType: String? = null,
  val witnessIdNumber: String? = null,
  val witnessPhotoData: String? = null,
)

data class ConsentRevokeDto(
  val reason: String? = null,
)

data class ConsentHistoryView(
  val id: UUID?,
  val consentId: UUID,
  val versionNo: Int,
  val eventType: String,
  val status: String?,
  val language: String?,
  val scope: String?,
  val signatureHash: String?,
  val witnessName: String?,
  val note: String?,
  val actorId: UUID?,
  val occurredAt: Instant?,
) {
  companion object {
    fun from(e: ConsentHistory) =
      ConsentHistoryView(
        id = e.id,
        consentId = e.consentId,
        versionNo = e.versionNo,
        eventType = e.eventType,
        status = e.status,
        language = e.language,
        scope = e.scope,
        signatureHash = e.signatureHash,
        witnessName = e.witnessName,
        note = e.note,
        actorId = e.actorId,
        occurredAt = e.occurredAt,
      )
  }
}
