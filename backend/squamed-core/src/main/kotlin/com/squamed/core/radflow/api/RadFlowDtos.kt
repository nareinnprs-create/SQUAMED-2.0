package com.squamed.core.radflow.api

import com.squamed.core.radflow.domain.RadFlowAcquisition
import com.squamed.core.radflow.domain.RadFlowDicomLink
import com.squamed.core.radflow.domain.RadFlowReadingSession
import com.squamed.core.radflow.domain.RadFlowReportDraft
import com.squamed.core.radflow.domain.RadFlowTeleradHandoff
import com.squamed.core.radflow.domain.RadFlowWorklistEntry
import java.time.Instant
import java.util.UUID

data class RadFlowWorklistDto(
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
    fun from(entity: RadFlowWorklistEntry) =
      RadFlowWorklistDto(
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

data class RadFlowWorklistRequest(
  val patientId: UUID? = null,
  val modality: String? = null,
  val studyType: String? = null,
  val priority: String? = null,
  val accessionNo: String? = null,
  val scheduledAt: Instant? = null,
)

data class RadFlowWorklistStatusRequest(
  val status: String? = null,
)

data class RadFlowAcquisitionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val worklistId: UUID?,
  val patientId: UUID?,
  val studyUid: String?,
  val imageCount: Int,
  val status: String,
  val acquiredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RadFlowAcquisition) =
      RadFlowAcquisitionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        worklistId = entity.worklistId,
        patientId = entity.patientId,
        studyUid = entity.studyUid,
        imageCount = entity.imageCount,
        status = entity.status,
        acquiredAt = entity.acquiredAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RadFlowAcquisitionRequest(
  val worklistId: UUID? = null,
  val patientId: UUID? = null,
  val studyUid: String? = null,
  val imageCount: Int? = null,
)

data class RadFlowAcquisitionStatusRequest(
  val status: String? = null,
  val studyUid: String? = null,
  val imageCount: Int? = null,
  val acquiredAt: Instant? = null,
)

data class RadFlowReadingSessionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val worklistId: UUID?,
  val radiologistId: UUID?,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RadFlowReadingSession) =
      RadFlowReadingSessionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        worklistId = entity.worklistId,
        radiologistId = entity.radiologistId,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RadFlowReadingSessionRequest(
  val worklistId: UUID? = null,
  val radiologistId: UUID? = null,
  val startedAt: Instant? = null,
)

data class RadFlowReadingSessionStatusRequest(
  val status: String? = null,
)

data class RadFlowReportDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val worklistId: UUID?,
  val patientId: UUID?,
  val findings: String?,
  val impression: String?,
  val status: String,
  val signedBy: UUID?,
  val signedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RadFlowReportDraft) =
      RadFlowReportDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        worklistId = entity.worklistId,
        patientId = entity.patientId,
        findings = entity.findings,
        impression = entity.impression,
        status = entity.status,
        signedBy = entity.signedBy,
        signedAt = entity.signedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RadFlowReportRequest(
  val worklistId: UUID? = null,
  val patientId: UUID? = null,
  val findings: String? = null,
  val impression: String? = null,
  val status: String? = null,
  val signedBy: UUID? = null,
)

data class RadFlowReportStatusRequest(
  val status: String? = null,
  val findings: String? = null,
  val impression: String? = null,
  val signedBy: UUID? = null,
)

data class RadFlowDicomLinkDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val worklistId: UUID?,
  val studyUid: String,
  val viewerUrl: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RadFlowDicomLink) =
      RadFlowDicomLinkDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        worklistId = entity.worklistId,
        studyUid = entity.studyUid,
        viewerUrl = entity.viewerUrl,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RadFlowDicomLinkRequest(
  val worklistId: UUID? = null,
  val studyUid: String? = null,
  val viewerUrl: String? = null,
  val status: String? = null,
)

data class RadFlowDicomLinkStatusRequest(
  val status: String? = null,
  val viewerUrl: String? = null,
)

data class RadFlowTeleradDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val worklistId: UUID?,
  val remoteRadiologist: String?,
  val status: String,
  val sentAt: Instant?,
  val reportedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RadFlowTeleradHandoff) =
      RadFlowTeleradDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        worklistId = entity.worklistId,
        remoteRadiologist = entity.remoteRadiologist,
        status = entity.status,
        sentAt = entity.sentAt,
        reportedAt = entity.reportedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RadFlowTeleradRequest(
  val worklistId: UUID? = null,
  val remoteRadiologist: String? = null,
  val sentAt: Instant? = null,
)

data class RadFlowTeleradStatusRequest(
  val status: String? = null,
  val remoteRadiologist: String? = null,
  val reportedAt: Instant? = null,
)
