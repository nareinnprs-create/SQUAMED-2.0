package com.squamed.core.clincontent.api

import com.squamed.core.clincontent.domain.ClinContentApproval
import com.squamed.core.clincontent.domain.ClinContentDischargeTemplate
import com.squamed.core.clincontent.domain.ClinContentGuideline
import com.squamed.core.clincontent.domain.ClinContentNoteTemplate
import com.squamed.core.clincontent.domain.ClinContentOrderPack
import com.squamed.core.clincontent.domain.ClinContentOrderPackItem
import com.squamed.core.clincontent.domain.ClinContentPatientEducationAsset
import com.squamed.core.clincontent.domain.ClinContentTranslation
import java.time.Instant
import java.util.UUID

data class ClinContentGuidelineDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val guidelineCode: String,
  val title: String,
  val sourceAuthority: String?,
  val specialty: String?,
  val languageCode: String,
  val summary: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ClinContentGuideline) =
      ClinContentGuidelineDto(
        id = e.id,
        hospitalId = e.hospitalId,
        guidelineCode = e.guidelineCode,
        title = e.title,
        sourceAuthority = e.sourceAuthority,
        specialty = e.specialty,
        languageCode = e.languageCode,
        summary = e.summary,
        status = e.status,
        approvedBy = e.approvedBy,
        approvedAt = e.approvedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class ClinContentGuidelineRequest(
  val guidelineCode: String? = null,
  val title: String? = null,
  val sourceAuthority: String? = null,
  val specialty: String? = null,
  val languageCode: String? = null,
  val summary: String? = null,
)

data class ClinContentOrderPackDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val packCode: String,
  val name: String,
  val specialty: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ClinContentOrderPack) =
      ClinContentOrderPackDto(
        id = e.id,
        hospitalId = e.hospitalId,
        packCode = e.packCode,
        name = e.name,
        specialty = e.specialty,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class ClinContentOrderPackRequest(
  val packCode: String? = null,
  val name: String? = null,
  val specialty: String? = null,
)

data class ClinContentOrderPackItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val packId: UUID?,
  val orderType: String,
  val itemName: String,
  val dose: String?,
  val route: String?,
  val frequency: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ClinContentOrderPackItem) =
      ClinContentOrderPackItemDto(
        id = e.id,
        hospitalId = e.hospitalId,
        packId = e.packId,
        orderType = e.orderType,
        itemName = e.itemName,
        dose = e.dose,
        route = e.route,
        frequency = e.frequency,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class ClinContentOrderPackItemRequest(
  val packId: UUID? = null,
  val orderType: String? = null,
  val itemName: String? = null,
  val dose: String? = null,
  val route: String? = null,
  val frequency: String? = null,
)

data class ClinContentNoteTemplateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val templateCode: String,
  val name: String,
  val specialty: String?,
  val languageCode: String,
  val body: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ClinContentNoteTemplate) =
      ClinContentNoteTemplateDto(
        id = e.id,
        hospitalId = e.hospitalId,
        templateCode = e.templateCode,
        name = e.name,
        specialty = e.specialty,
        languageCode = e.languageCode,
        body = e.body,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class ClinContentNoteTemplateRequest(
  val templateCode: String? = null,
  val name: String? = null,
  val specialty: String? = null,
  val languageCode: String? = null,
  val body: String? = null,
)

data class ClinContentDischargeTemplateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val templateCode: String,
  val title: String,
  val languageCode: String,
  val body: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ClinContentDischargeTemplate) =
      ClinContentDischargeTemplateDto(
        id = e.id,
        hospitalId = e.hospitalId,
        templateCode = e.templateCode,
        title = e.title,
        languageCode = e.languageCode,
        body = e.body,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class ClinContentDischargeTemplateRequest(
  val templateCode: String? = null,
  val title: String? = null,
  val languageCode: String? = null,
  val body: String? = null,
)

data class ClinContentEducationAssetDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val assetCode: String,
  val title: String,
  val languageCode: String,
  val content: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ClinContentPatientEducationAsset) =
      ClinContentEducationAssetDto(
        id = e.id,
        hospitalId = e.hospitalId,
        assetCode = e.assetCode,
        title = e.title,
        languageCode = e.languageCode,
        content = e.content,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class ClinContentEducationAssetRequest(
  val assetCode: String? = null,
  val title: String? = null,
  val languageCode: String? = null,
  val content: String? = null,
)

data class ClinContentTranslationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val contentType: String,
  val contentCode: String,
  val localeCode: String,
  val translatedText: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ClinContentTranslation) =
      ClinContentTranslationDto(
        id = e.id,
        hospitalId = e.hospitalId,
        contentType = e.contentType,
        contentCode = e.contentCode,
        localeCode = e.localeCode,
        translatedText = e.translatedText,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class ClinContentTranslationRequest(
  val contentType: String? = null,
  val contentCode: String? = null,
  val localeCode: String? = null,
  val translatedText: String? = null,
)

data class ClinContentApprovalDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val contentType: String,
  val contentCode: String,
  val version: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ClinContentApproval) =
      ClinContentApprovalDto(
        id = e.id,
        hospitalId = e.hospitalId,
        contentType = e.contentType,
        contentCode = e.contentCode,
        version = e.contentVersion,
        status = e.status,
        approvedBy = e.approvedBy,
        approvedAt = e.approvedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class ClinContentApprovalRequest(
  val contentType: String? = null,
  val contentCode: String? = null,
  val version: String? = null,
)

data class ClinContentStatusRequest(
  val status: String? = null,
)
