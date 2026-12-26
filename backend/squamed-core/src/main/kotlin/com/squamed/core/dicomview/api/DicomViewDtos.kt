package com.squamed.core.dicomview.api

import com.squamed.core.dicomview.domain.DicomViewAnnotation
import com.squamed.core.dicomview.domain.DicomViewInstance
import com.squamed.core.dicomview.domain.DicomViewLayout
import com.squamed.core.dicomview.domain.DicomViewSeries
import com.squamed.core.dicomview.domain.DicomViewSessionEvent
import com.squamed.core.dicomview.domain.DicomViewWindowPreset
import java.time.Instant
import java.util.UUID

data class DicomViewSeriesDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val studyUid: String,
  val seriesUid: String,
  val modality: String?,
  val bodyPart: String?,
  val imageCount: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DicomViewSeries) =
      DicomViewSeriesDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        studyUid = entity.studyUid,
        seriesUid = entity.seriesUid,
        modality = entity.modality,
        bodyPart = entity.bodyPart,
        imageCount = entity.imageCount,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DicomViewSeriesRequest(
  val patientId: UUID? = null,
  val studyUid: String? = null,
  val seriesUid: String? = null,
  val modality: String? = null,
  val bodyPart: String? = null,
  val imageCount: Int? = null,
  val status: String? = null,
)

data class DicomViewInstanceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val seriesId: UUID?,
  val sopInstanceUid: String,
  val instanceNumber: Int,
  val imageUrl: String?,
  val thumbnailUrl: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DicomViewInstance) =
      DicomViewInstanceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        seriesId = entity.seriesId,
        sopInstanceUid = entity.sopInstanceUid,
        instanceNumber = entity.instanceNumber,
        imageUrl = entity.imageUrl,
        thumbnailUrl = entity.thumbnailUrl,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DicomViewInstanceRequest(
  val seriesId: UUID? = null,
  val sopInstanceUid: String? = null,
  val instanceNumber: Int? = null,
  val imageUrl: String? = null,
  val thumbnailUrl: String? = null,
  val status: String? = null,
)

data class DicomViewPresetDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val presetCode: String,
  val name: String,
  val windowWidth: Int,
  val windowLevel: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DicomViewWindowPreset) =
      DicomViewPresetDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        presetCode = entity.presetCode,
        name = entity.name,
        windowWidth = entity.windowWidth,
        windowLevel = entity.windowLevel,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DicomViewPresetRequest(
  val presetCode: String? = null,
  val name: String? = null,
  val windowWidth: Int? = null,
  val windowLevel: Int? = null,
  val status: String? = null,
)

data class DicomViewAnnotationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val seriesId: UUID?,
  val patientId: UUID?,
  val annotationType: String,
  val coordinates: String?,
  val note: String?,
  val status: String,
  val createdBy: UUID?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DicomViewAnnotation) =
      DicomViewAnnotationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        seriesId = entity.seriesId,
        patientId = entity.patientId,
        annotationType = entity.annotationType,
        coordinates = entity.coordinates,
        note = entity.note,
        status = entity.status,
        createdBy = entity.createdBy,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DicomViewAnnotationRequest(
  val seriesId: UUID? = null,
  val patientId: UUID? = null,
  val annotationType: String? = null,
  val coordinates: String? = null,
  val note: String? = null,
  val status: String? = null,
)

data class DicomViewLayoutDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val layoutCode: String,
  val name: String,
  val rows: Int,
  val cols: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DicomViewLayout) =
      DicomViewLayoutDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        layoutCode = entity.layoutCode,
        name = entity.name,
        rows = entity.rows,
        cols = entity.cols,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DicomViewLayoutRequest(
  val layoutCode: String? = null,
  val name: String? = null,
  val rows: Int? = null,
  val cols: Int? = null,
  val status: String? = null,
)

data class DicomViewSessionEventDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val sessionId: UUID?,
  val eventType: String,
  val detail: String?,
  val occurredAt: Instant,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: DicomViewSessionEvent) =
      DicomViewSessionEventDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        sessionId = entity.sessionId,
        eventType = entity.eventType,
        detail = entity.detail,
        occurredAt = entity.occurredAt,
        createdAt = entity.createdAt,
      )
  }
}

data class DicomViewSessionEventRequest(
  val sessionId: UUID? = null,
  val eventType: String? = null,
  val detail: String? = null,
  val occurredAt: Instant? = null,
)

data class DicomViewStatusRequest(
  val status: String? = null,
)
