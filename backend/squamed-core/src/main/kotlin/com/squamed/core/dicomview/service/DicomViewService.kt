package com.squamed.core.dicomview.service

import com.squamed.core.dicomview.api.DicomViewAnnotationDto
import com.squamed.core.dicomview.api.DicomViewAnnotationRequest
import com.squamed.core.dicomview.api.DicomViewInstanceDto
import com.squamed.core.dicomview.api.DicomViewInstanceRequest
import com.squamed.core.dicomview.api.DicomViewLayoutDto
import com.squamed.core.dicomview.api.DicomViewLayoutRequest
import com.squamed.core.dicomview.api.DicomViewPresetDto
import com.squamed.core.dicomview.api.DicomViewPresetRequest
import com.squamed.core.dicomview.api.DicomViewSeriesDto
import com.squamed.core.dicomview.api.DicomViewSeriesRequest
import com.squamed.core.dicomview.api.DicomViewSessionEventDto
import com.squamed.core.dicomview.api.DicomViewSessionEventRequest
import com.squamed.core.dicomview.api.DicomViewStatusRequest
import com.squamed.core.dicomview.domain.DicomViewAnnotation
import com.squamed.core.dicomview.domain.DicomViewInstance
import com.squamed.core.dicomview.domain.DicomViewLayout
import com.squamed.core.dicomview.domain.DicomViewSeries
import com.squamed.core.dicomview.domain.DicomViewSessionEvent
import com.squamed.core.dicomview.domain.DicomViewWindowPreset
import com.squamed.core.dicomview.repository.DicomViewAnnotationRepository
import com.squamed.core.dicomview.repository.DicomViewInstanceRepository
import com.squamed.core.dicomview.repository.DicomViewLayoutRepository
import com.squamed.core.dicomview.repository.DicomViewSeriesRepository
import com.squamed.core.dicomview.repository.DicomViewSessionEventRepository
import com.squamed.core.dicomview.repository.DicomViewWindowPresetRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class DicomViewService(
  private val seriesRepository: DicomViewSeriesRepository,
  private val instanceRepository: DicomViewInstanceRepository,
  private val presetRepository: DicomViewWindowPresetRepository,
  private val annotationRepository: DicomViewAnnotationRepository,
  private val layoutRepository: DicomViewLayoutRepository,
  private val sessionEventRepository: DicomViewSessionEventRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val SERIES_STATUSES = setOf("LOADED", "FAILED")
    val INSTANCE_STATUSES = setOf("AVAILABLE", "MISSING")
    val PRESET_STATUSES = setOf("ACTIVE", "INACTIVE")
    val ANNOTATION_TYPES = setOf("ARROW", "CIRCLE", "TEXT", "MEASUREMENT")
    val ANNOTATION_STATUSES = setOf("ACTIVE", "ARCHIVED")
    val LAYOUT_STATUSES = setOf("ACTIVE", "INACTIVE")
  }

  // --- Series --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun series(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    modality: String?,
  ): List<DicomViewSeriesDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SERIES_STATUSES) { "DICOMVIEW_SERIES_STATUS_INVALID" }
    val mod = modality?.trim()?.uppercase()?.ifEmpty { null }
    return seriesRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { mod == null || it.modality == mod }
      .map { DicomViewSeriesDto.from(it) }
  }

  @Transactional
  fun createSeries(
    hospitalId: UUID,
    req: DicomViewSeriesRequest,
  ): DicomViewSeriesDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val studyUid = req.studyUid?.trim().orEmpty()
    require(studyUid.isNotEmpty() && studyUid.length <= 200) { "DICOMVIEW_SERIES_STUDY_UID_INVALID" }
    val seriesUid = req.seriesUid?.trim().orEmpty()
    require(seriesUid.isNotEmpty() && seriesUid.length <= 200) { "DICOMVIEW_SERIES_UID_INVALID" }
    val imageCount = req.imageCount ?: 0
    require(imageCount >= 0) { "DICOMVIEW_SERIES_IMAGE_COUNT_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "LOADED"
    require(status in SERIES_STATUSES) { "DICOMVIEW_SERIES_STATUS_INVALID" }
    val saved =
      seriesRepository.save(
        DicomViewSeries(
          hospitalId = hospitalId,
          patientId = req.patientId,
          studyUid = studyUid,
          seriesUid = seriesUid,
          modality =
            req.modality
              ?.trim()
              ?.uppercase()
              ?.take(20)
              ?.ifEmpty { null },
          bodyPart =
            req.bodyPart
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          imageCount = imageCount,
          status = status,
        ),
      )
    return DicomViewSeriesDto.from(saved)
  }

  @Transactional
  fun updateSeriesStatus(
    id: UUID,
    hospitalId: UUID,
    req: DicomViewStatusRequest,
  ): DicomViewSeriesDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in SERIES_STATUSES) { "DICOMVIEW_SERIES_STATUS_INVALID" }
    val series =
      seriesRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DICOMVIEW_SERIES_NOT_FOUND")
    series.status = status
    return DicomViewSeriesDto.from(seriesRepository.save(series))
  }

  // --- Instances -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun instances(
    hospitalId: UUID,
    seriesId: UUID?,
    status: String?,
  ): List<DicomViewInstanceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in INSTANCE_STATUSES) { "DICOMVIEW_INSTANCE_STATUS_INVALID" }
    return instanceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { seriesId == null || it.seriesId == seriesId }
      .filter { st == null || it.status == st }
      .map { DicomViewInstanceDto.from(it) }
  }

  @Transactional
  fun createInstance(
    hospitalId: UUID,
    req: DicomViewInstanceRequest,
  ): DicomViewInstanceDto {
    req.seriesId?.let { findSeries(hospitalId, it) }
    val sopUid = req.sopInstanceUid?.trim().orEmpty()
    require(sopUid.isNotEmpty() && sopUid.length <= 200) { "DICOMVIEW_INSTANCE_SOP_UID_INVALID" }
    val instanceNumber = req.instanceNumber ?: 1
    require(instanceNumber >= 1) { "DICOMVIEW_INSTANCE_NUMBER_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "AVAILABLE"
    require(status in INSTANCE_STATUSES) { "DICOMVIEW_INSTANCE_STATUS_INVALID" }
    val saved =
      instanceRepository.save(
        DicomViewInstance(
          hospitalId = hospitalId,
          seriesId = req.seriesId,
          sopInstanceUid = sopUid,
          instanceNumber = instanceNumber,
          imageUrl =
            req.imageUrl
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
          thumbnailUrl =
            req.thumbnailUrl
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return DicomViewInstanceDto.from(saved)
  }

  @Transactional
  fun updateInstanceStatus(
    id: UUID,
    hospitalId: UUID,
    req: DicomViewStatusRequest,
  ): DicomViewInstanceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in INSTANCE_STATUSES) { "DICOMVIEW_INSTANCE_STATUS_INVALID" }
    val instance =
      instanceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DICOMVIEW_INSTANCE_NOT_FOUND")
    instance.status = status
    return DicomViewInstanceDto.from(instanceRepository.save(instance))
  }

  // --- Window presets ------------------------------------------------------
  @Transactional(readOnly = true)
  fun presets(
    hospitalId: UUID,
    status: String?,
  ): List<DicomViewPresetDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PRESET_STATUSES) { "DICOMVIEW_PRESET_STATUS_INVALID" }
    return presetRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { DicomViewPresetDto.from(it) }
  }

  @Transactional
  fun createPreset(
    hospitalId: UUID,
    req: DicomViewPresetRequest,
  ): DicomViewPresetDto {
    val code =
      req.presetCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "DICOMVIEW_PRESET_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 120) { "DICOMVIEW_PRESET_NAME_INVALID" }
    val width = req.windowWidth ?: throw IllegalArgumentException("DICOMVIEW_PRESET_WINDOW_REQUIRED")
    val level = req.windowLevel ?: throw IllegalArgumentException("DICOMVIEW_PRESET_WINDOW_REQUIRED")
    require(width > 0) { "DICOMVIEW_PRESET_WINDOW_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in PRESET_STATUSES) { "DICOMVIEW_PRESET_STATUS_INVALID" }
    val saved =
      presetRepository.save(
        DicomViewWindowPreset(
          hospitalId = hospitalId,
          presetCode = code,
          name = name,
          windowWidth = width,
          windowLevel = level,
          status = status,
        ),
      )
    if (status == "ACTIVE") publishPresetActivated(saved)
    return DicomViewPresetDto.from(saved)
  }

  @Transactional
  fun updatePresetStatus(
    id: UUID,
    hospitalId: UUID,
    req: DicomViewStatusRequest,
  ): DicomViewPresetDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PRESET_STATUSES) { "DICOMVIEW_PRESET_STATUS_INVALID" }
    val preset =
      presetRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DICOMVIEW_PRESET_NOT_FOUND")
    val wasActive = preset.status == "ACTIVE"
    preset.status = status
    val saved = presetRepository.save(preset)
    if (status == "ACTIVE" && !wasActive) publishPresetActivated(saved)
    return DicomViewPresetDto.from(saved)
  }

  private fun publishPresetActivated(preset: DicomViewWindowPreset) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "dicomview.preset_activated",
        occurredAt = Instant.now(),
        source = "dicomview",
        entityType = "window_preset",
        entityId = preset.id,
        hospitalId = preset.hospitalId,
        payload =
          mapOf(
            "presetId" to preset.id,
            "presetCode" to preset.presetCode,
            "windowWidth" to preset.windowWidth,
            "windowLevel" to preset.windowLevel,
            "status" to preset.status,
          ),
      ),
    )
  }

  // --- Annotations ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun annotations(
    hospitalId: UUID,
    seriesId: UUID?,
    patientId: UUID?,
    status: String?,
    annotationType: String?,
  ): List<DicomViewAnnotationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ANNOTATION_STATUSES) { "DICOMVIEW_ANNOTATION_STATUS_INVALID" }
    val type = annotationType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in ANNOTATION_TYPES) { "DICOMVIEW_ANNOTATION_TYPE_INVALID" }
    return annotationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { seriesId == null || it.seriesId == seriesId }
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { type == null || it.annotationType == type }
      .map { DicomViewAnnotationDto.from(it) }
  }

  @Transactional
  fun createAnnotation(
    hospitalId: UUID,
    req: DicomViewAnnotationRequest,
  ): DicomViewAnnotationDto {
    req.seriesId?.let { findSeries(hospitalId, it) }
    req.patientId?.let { findPatient(hospitalId, it) }
    val type =
      req.annotationType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in ANNOTATION_TYPES) { "DICOMVIEW_ANNOTATION_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in ANNOTATION_STATUSES) { "DICOMVIEW_ANNOTATION_STATUS_INVALID" }
    val saved =
      annotationRepository.save(
        DicomViewAnnotation(
          hospitalId = hospitalId,
          seriesId = req.seriesId,
          patientId = req.patientId,
          annotationType = type,
          coordinates =
            req.coordinates
              ?.trim()
              ?.ifEmpty { null },
          note =
            req.note
              ?.trim()
              ?.ifEmpty { null },
          status = status,
        ),
      )
    publishAnnotationCreated(saved)
    return DicomViewAnnotationDto.from(saved)
  }

  @Transactional
  fun updateAnnotationStatus(
    id: UUID,
    hospitalId: UUID,
    req: DicomViewStatusRequest,
  ): DicomViewAnnotationDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ANNOTATION_STATUSES) { "DICOMVIEW_ANNOTATION_STATUS_INVALID" }
    val annotation =
      annotationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DICOMVIEW_ANNOTATION_NOT_FOUND")
    annotation.status = status
    return DicomViewAnnotationDto.from(annotationRepository.save(annotation))
  }

  private fun publishAnnotationCreated(annotation: DicomViewAnnotation) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "dicomview.annotation_created",
        occurredAt = Instant.now(),
        source = "dicomview",
        entityType = "viewer_annotation",
        entityId = annotation.id,
        hospitalId = annotation.hospitalId,
        payload =
          mapOf(
            "annotationId" to annotation.id,
            "seriesId" to annotation.seriesId,
            "patientId" to annotation.patientId,
            "annotationType" to annotation.annotationType,
            "status" to annotation.status,
          ),
      ),
    )
  }

  // --- Layouts -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun layouts(
    hospitalId: UUID,
    status: String?,
  ): List<DicomViewLayoutDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in LAYOUT_STATUSES) { "DICOMVIEW_LAYOUT_STATUS_INVALID" }
    return layoutRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { DicomViewLayoutDto.from(it) }
  }

  @Transactional
  fun createLayout(
    hospitalId: UUID,
    req: DicomViewLayoutRequest,
  ): DicomViewLayoutDto {
    val code =
      req.layoutCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "DICOMVIEW_LAYOUT_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 120) { "DICOMVIEW_LAYOUT_NAME_INVALID" }
    val rows = req.rows ?: throw IllegalArgumentException("DICOMVIEW_LAYOUT_GRID_REQUIRED")
    val cols = req.cols ?: throw IllegalArgumentException("DICOMVIEW_LAYOUT_GRID_REQUIRED")
    require(rows in 1..16 && cols in 1..16) { "DICOMVIEW_LAYOUT_GRID_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in LAYOUT_STATUSES) { "DICOMVIEW_LAYOUT_STATUS_INVALID" }
    val saved =
      layoutRepository.save(
        DicomViewLayout(
          hospitalId = hospitalId,
          layoutCode = code,
          name = name,
          rows = rows,
          cols = cols,
          status = status,
        ),
      )
    return DicomViewLayoutDto.from(saved)
  }

  @Transactional
  fun updateLayoutStatus(
    id: UUID,
    hospitalId: UUID,
    req: DicomViewStatusRequest,
  ): DicomViewLayoutDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in LAYOUT_STATUSES) { "DICOMVIEW_LAYOUT_STATUS_INVALID" }
    val layout =
      layoutRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DICOMVIEW_LAYOUT_NOT_FOUND")
    layout.status = status
    return DicomViewLayoutDto.from(layoutRepository.save(layout))
  }

  // --- Session events ------------------------------------------------------
  @Transactional(readOnly = true)
  fun sessionEvents(
    hospitalId: UUID,
    sessionId: UUID?,
    eventType: String?,
  ): List<DicomViewSessionEventDto> {
    val type = eventType?.trim()?.uppercase()?.ifEmpty { null }
    return sessionEventRepository
      .findByHospitalIdOrderByOccurredAtDesc(hospitalId)
      .filter { sessionId == null || it.sessionId == sessionId }
      .filter { type == null || it.eventType == type }
      .map { DicomViewSessionEventDto.from(it) }
  }

  @Transactional
  fun createSessionEvent(
    hospitalId: UUID,
    req: DicomViewSessionEventRequest,
  ): DicomViewSessionEventDto {
    val eventType =
      req.eventType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(eventType.isNotEmpty() && eventType.length <= 60) { "DICOMVIEW_SESSION_EVENT_TYPE_INVALID" }
    val saved =
      sessionEventRepository.save(
        DicomViewSessionEvent(
          hospitalId = hospitalId,
          sessionId = req.sessionId,
          eventType = eventType,
          detail =
            req.detail
              ?.trim()
              ?.ifEmpty { null },
          occurredAt = req.occurredAt ?: Instant.now(),
        ),
      )
    return DicomViewSessionEventDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val series = seriesRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val instances = instanceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val presets = presetRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val annotations = annotationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val layouts = layoutRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val events = sessionEventRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    return mapOf(
      "loadedSeries" to series.count { it.status == "LOADED" },
      "failedSeries" to series.count { it.status == "FAILED" },
      "availableInstances" to instances.count { it.status == "AVAILABLE" },
      "missingInstances" to instances.count { it.status == "MISSING" },
      "activePresets" to presets.count { it.status == "ACTIVE" },
      "activeAnnotations" to annotations.count { it.status == "ACTIVE" },
      "activeLayouts" to layouts.count { it.status == "ACTIVE" },
      "sessionEvents" to events.size,
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("DICOMVIEW_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "DICOMVIEW_PATIENT_NOT_FOUND" }
    return patient
  }

  private fun findSeries(
    hospitalId: UUID,
    seriesId: UUID,
  ): DicomViewSeries =
    seriesRepository.findByIdAndHospitalId(seriesId, hospitalId)
      ?: throw IllegalArgumentException("DICOMVIEW_SERIES_NOT_FOUND")
}
