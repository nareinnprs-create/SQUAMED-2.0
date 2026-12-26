package com.squamed.core.dicomview.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "dicom_series", schema = "dicomview")
class DicomViewSeries(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "study_uid", nullable = false, length = 200)
  var studyUid: String,
  @Column(name = "series_uid", nullable = false, length = 200)
  var seriesUid: String,
  @Column(name = "modality", length = 20)
  var modality: String? = null,
  @Column(name = "body_part", length = 80)
  var bodyPart: String? = null,
  @Column(name = "image_count", nullable = false)
  var imageCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "LOADED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "dicom_instance", schema = "dicomview")
class DicomViewInstance(
  hospitalId: UUID,
  @Column(name = "series_id")
  var seriesId: UUID? = null,
  @Column(name = "sop_instance_uid", nullable = false, length = 200)
  var sopInstanceUid: String,
  @Column(name = "instance_number", nullable = false)
  var instanceNumber: Int = 1,
  @Column(name = "image_url", length = 600)
  var imageUrl: String? = null,
  @Column(name = "thumbnail_url", length = 600)
  var thumbnailUrl: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "AVAILABLE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "window_preset", schema = "dicomview")
class DicomViewWindowPreset(
  hospitalId: UUID,
  @Column(name = "preset_code", nullable = false, length = 60)
  var presetCode: String,
  @Column(name = "name", nullable = false, length = 120)
  var name: String,
  @Column(name = "window_width", nullable = false)
  var windowWidth: Int,
  @Column(name = "window_level", nullable = false)
  var windowLevel: Int,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "viewer_annotation", schema = "dicomview")
class DicomViewAnnotation(
  hospitalId: UUID,
  @Column(name = "series_id")
  var seriesId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "annotation_type", nullable = false, length = 20)
  var annotationType: String,
  @Column(name = "coordinates", columnDefinition = "text")
  var coordinates: String? = null,
  @Column(name = "note", columnDefinition = "text")
  var note: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "viewer_layout", schema = "dicomview")
class DicomViewLayout(
  hospitalId: UUID,
  @Column(name = "layout_code", nullable = false, length = 60)
  var layoutCode: String,
  @Column(name = "name", nullable = false, length = 120)
  var name: String,
  @Column(name = "rows", nullable = false)
  var rows: Int,
  @Column(name = "cols", nullable = false)
  var cols: Int,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "viewer_session_event", schema = "dicomview")
class DicomViewSessionEvent(
  hospitalId: UUID,
  @Column(name = "session_id")
  var sessionId: UUID? = null,
  @Column(name = "event_type", nullable = false, length = 60)
  var eventType: String,
  @Column(name = "detail", columnDefinition = "text")
  var detail: String? = null,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
