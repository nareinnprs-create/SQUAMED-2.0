package com.squamed.core.consentcenter.api

import com.squamed.core.consentcenter.domain.ConsentCenterAuditLog
import com.squamed.core.consentcenter.domain.ConsentCenterEvidence
import com.squamed.core.consentcenter.domain.ConsentCenterRecord
import com.squamed.core.consentcenter.domain.ConsentCenterRequirement
import com.squamed.core.consentcenter.domain.ConsentCenterTemplate
import com.squamed.core.consentcenter.domain.ConsentCenterWithdrawal
import java.time.Instant
import java.util.UUID

data class ConsentCenterTemplateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val templateCode: String,
  val title: String,
  val procedureOrPurpose: String?,
  val languageCode: String,
  val body: String?,
  val version: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConsentCenterTemplate) =
      ConsentCenterTemplateDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        templateCode = entity.templateCode,
        title = entity.title,
        procedureOrPurpose = entity.procedureOrPurpose,
        languageCode = entity.languageCode,
        body = entity.body,
        version = entity.templateVersion,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConsentCenterTemplateRequest(
  val templateCode: String? = null,
  val title: String? = null,
  val procedureOrPurpose: String? = null,
  val languageCode: String? = null,
  val body: String? = null,
  val version: String? = null,
  val status: String? = null,
)

data class ConsentCenterTemplateStatusRequest(
  val status: String? = null,
)

data class ConsentCenterConsentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val templateId: UUID?,
  val consentType: String,
  val languageCode: String,
  val status: String,
  val signedBy: String?,
  val relationship: String,
  val witnessName: String?,
  val interpreterName: String?,
  val signedAt: Instant?,
  val expiresAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConsentCenterRecord) =
      ConsentCenterConsentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        templateId = entity.templateId,
        consentType = entity.consentType,
        languageCode = entity.languageCode,
        status = entity.status,
        signedBy = entity.signedBy,
        relationship = entity.relationship,
        witnessName = entity.witnessName,
        interpreterName = entity.interpreterName,
        signedAt = entity.signedAt,
        expiresAt = entity.expiresAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConsentCenterConsentRequest(
  val patientId: UUID? = null,
  val templateId: UUID? = null,
  val consentType: String? = null,
  val languageCode: String? = null,
  val signedBy: String? = null,
  val relationship: String? = null,
  val witnessName: String? = null,
  val interpreterName: String? = null,
  val expiresAt: Instant? = null,
)

data class ConsentCenterConsentStatusRequest(
  val status: String? = null,
  val signedBy: String? = null,
  val relationship: String? = null,
  val witnessName: String? = null,
  val interpreterName: String? = null,
  val signedAt: Instant? = null,
  val expiresAt: Instant? = null,
)

data class ConsentCenterEvidenceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val consentId: UUID?,
  val evidenceType: String,
  val evidenceRef: String?,
  val otpCode: String?,
  val status: String,
  val capturedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConsentCenterEvidence) =
      ConsentCenterEvidenceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        consentId = entity.consentId,
        evidenceType = entity.evidenceType,
        evidenceRef = entity.evidenceRef,
        otpCode = entity.otpCode,
        status = entity.status,
        capturedAt = entity.capturedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConsentCenterEvidenceRequest(
  val consentId: UUID? = null,
  val evidenceType: String? = null,
  val evidenceRef: String? = null,
  val otpCode: String? = null,
  val capturedAt: Instant? = null,
)

data class ConsentCenterEvidenceStatusRequest(
  val status: String? = null,
)

data class ConsentCenterWithdrawalDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val consentId: UUID?,
  val patientId: UUID?,
  val reason: String?,
  val status: String,
  val processedBy: UUID?,
  val processedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConsentCenterWithdrawal) =
      ConsentCenterWithdrawalDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        consentId = entity.consentId,
        patientId = entity.patientId,
        reason = entity.reason,
        status = entity.status,
        processedBy = entity.processedBy,
        processedAt = entity.processedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConsentCenterWithdrawalRequest(
  val consentId: UUID? = null,
  val patientId: UUID? = null,
  val reason: String? = null,
)

data class ConsentCenterWithdrawalStatusRequest(
  val status: String? = null,
  val processedBy: UUID? = null,
  val processedAt: Instant? = null,
)

data class ConsentCenterRequirementDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val procedureOrPurpose: String,
  val consentType: String,
  val templateCode: String?,
  val mandatory: Boolean,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConsentCenterRequirement) =
      ConsentCenterRequirementDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        procedureOrPurpose = entity.procedureOrPurpose,
        consentType = entity.consentType,
        templateCode = entity.templateCode,
        mandatory = entity.mandatory,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConsentCenterRequirementRequest(
  val procedureOrPurpose: String? = null,
  val consentType: String? = null,
  val templateCode: String? = null,
  val mandatory: Boolean? = null,
)

data class ConsentCenterRequirementStatusRequest(
  val status: String? = null,
)

data class ConsentCenterAuditLogDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val consentId: UUID?,
  val action: String,
  val actorId: UUID?,
  val notes: String?,
  val occurredAt: Instant?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: ConsentCenterAuditLog) =
      ConsentCenterAuditLogDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        consentId = entity.consentId,
        action = entity.action,
        actorId = entity.actorId,
        notes = entity.notes,
        occurredAt = entity.occurredAt,
        createdAt = entity.createdAt,
      )
  }
}
