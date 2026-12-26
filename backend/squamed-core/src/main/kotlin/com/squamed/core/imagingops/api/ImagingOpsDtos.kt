package com.squamed.core.imagingops.api

import com.squamed.core.imagingops.domain.ImagingOpsAiRoute
import com.squamed.core.imagingops.domain.ImagingOpsContrastConsent
import com.squamed.core.imagingops.domain.ImagingOpsDicomViewerSession
import com.squamed.core.imagingops.domain.ImagingOpsDoseRecord
import com.squamed.core.imagingops.domain.ImagingOpsPacsConnection
import com.squamed.core.imagingops.domain.ImagingOpsRadiologyReport
import com.squamed.core.imagingops.domain.ImagingOpsRisWorklistItem
import com.squamed.core.imagingops.domain.ImagingOpsTeleradiologyConsult
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class ImagingOpsPacsConnectionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val pacsName: String,
  val aeTitle: String?,
  val host: String?,
  val port: Int?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ImagingOpsPacsConnection) =
      ImagingOpsPacsConnectionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        pacsName = entity.pacsName,
        aeTitle = entity.aeTitle,
        host = entity.host,
        port = entity.port,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ImagingOpsPacsConnectionRequest(
  val pacsName: String? = null,
  val aeTitle: String? = null,
  val host: String? = null,
  val port: Int? = null,
  val status: String? = null,
)

data class ImagingOpsStatusRequest(
  val status: String? = null,
)

data class ImagingOpsRisWorklistItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val modality: String,
  val studyType: String,
  val priority: String,
  val accessionNo: String,
  val status: String,
  val scheduledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ImagingOpsRisWorklistItem) =
      ImagingOpsRisWorklistItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        modality = entity.modality,
        studyType = entity.studyType,
        priority = entity.priority,
        accessionNo = entity.accessionNo,
        status = entity.status,
        scheduledAt = entity.scheduledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ImagingOpsRisWorklistItemRequest(
  val patientId: UUID? = null,
  val modality: String? = null,
  val studyType: String? = null,
  val priority: String? = null,
  val accessionNo: String? = null,
  val scheduledAt: Instant? = null,
)

data class ImagingOpsDicomViewerSessionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val studyUid: String,
  val viewerUrl: String?,
  val layout: String?,
  val status: String,
  val openedBy: UUID?,
  val openedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ImagingOpsDicomViewerSession) =
      ImagingOpsDicomViewerSessionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        studyUid = entity.studyUid,
        viewerUrl = entity.viewerUrl,
        layout = entity.layout,
        status = entity.status,
        openedBy = entity.openedBy,
        openedAt = entity.openedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ImagingOpsDicomViewerSessionRequest(
  val patientId: UUID? = null,
  val studyUid: String? = null,
  val viewerUrl: String? = null,
  val layout: String? = null,
  val openedBy: UUID? = null,
)

data class ImagingOpsRadiologyReportDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val studyUid: String?,
  val accessionNo: String?,
  val findings: String?,
  val impression: String?,
  val radiologistName: String?,
  val status: String,
  val signedBy: UUID?,
  val signedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ImagingOpsRadiologyReport) =
      ImagingOpsRadiologyReportDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        studyUid = entity.studyUid,
        accessionNo = entity.accessionNo,
        findings = entity.findings,
        impression = entity.impression,
        radiologistName = entity.radiologistName,
        status = entity.status,
        signedBy = entity.signedBy,
        signedAt = entity.signedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ImagingOpsRadiologyReportRequest(
  val patientId: UUID? = null,
  val studyUid: String? = null,
  val accessionNo: String? = null,
  val findings: String? = null,
  val impression: String? = null,
  val radiologistName: String? = null,
  val status: String? = null,
)

data class ImagingOpsRadiologyReportStatusRequest(
  val status: String? = null,
  val signedBy: UUID? = null,
)

data class ImagingOpsTeleradiologyConsultDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val studyUid: String,
  val remoteRadiologist: String?,
  val priority: String,
  val status: String,
  val sentAt: Instant?,
  val reportedAt: Instant?,
  val reportSummary: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ImagingOpsTeleradiologyConsult) =
      ImagingOpsTeleradiologyConsultDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        studyUid = entity.studyUid,
        remoteRadiologist = entity.remoteRadiologist,
        priority = entity.priority,
        status = entity.status,
        sentAt = entity.sentAt,
        reportedAt = entity.reportedAt,
        reportSummary = entity.reportSummary,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ImagingOpsTeleradiologyConsultRequest(
  val patientId: UUID? = null,
  val studyUid: String? = null,
  val remoteRadiologist: String? = null,
  val priority: String? = null,
  val reportSummary: String? = null,
)

data class ImagingOpsTeleradiologyStatusRequest(
  val status: String? = null,
  val reportSummary: String? = null,
)

data class ImagingOpsDoseRecordDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val modality: String,
  val studyType: String,
  val doseMsv: BigDecimal,
  val aerbReference: String?,
  val status: String,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ImagingOpsDoseRecord) =
      ImagingOpsDoseRecordDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        modality = entity.modality,
        studyType = entity.studyType,
        doseMsv = entity.doseMsv,
        aerbReference = entity.aerbReference,
        status = entity.status,
        recordedAt = entity.recordedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ImagingOpsDoseRecordRequest(
  val patientId: UUID? = null,
  val modality: String? = null,
  val studyType: String? = null,
  val doseMsv: BigDecimal? = null,
  val aerbReference: String? = null,
)

data class ImagingOpsContrastConsentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val studyType: String,
  val contrastAgent: String?,
  val egfr: BigDecimal?,
  val allergyScreened: Boolean,
  val status: String,
  val consentedBy: UUID?,
  val consentedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ImagingOpsContrastConsent) =
      ImagingOpsContrastConsentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        studyType = entity.studyType,
        contrastAgent = entity.contrastAgent,
        egfr = entity.egfr,
        allergyScreened = entity.allergyScreened,
        status = entity.status,
        consentedBy = entity.consentedBy,
        consentedAt = entity.consentedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ImagingOpsContrastConsentRequest(
  val patientId: UUID? = null,
  val studyType: String? = null,
  val contrastAgent: String? = null,
  val egfr: BigDecimal? = null,
  val allergyScreened: Boolean? = null,
  val consentedBy: UUID? = null,
)

data class ImagingOpsContrastConsentStatusRequest(
  val status: String? = null,
  val consentedBy: UUID? = null,
  val allergyScreened: Boolean? = null,
)

data class ImagingOpsAiRouteDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val studyUid: String?,
  val modelCode: String?,
  val priority: String,
  val status: String,
  val routedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ImagingOpsAiRoute) =
      ImagingOpsAiRouteDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        studyUid = entity.studyUid,
        modelCode = entity.modelCode,
        priority = entity.priority,
        status = entity.status,
        routedAt = entity.routedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ImagingOpsAiRouteRequest(
  val patientId: UUID? = null,
  val studyUid: String? = null,
  val modelCode: String? = null,
  val priority: String? = null,
)
