package com.squamed.core.patient360plus.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.patient360plus.api.Patient360PlusCareGapDto
import com.squamed.core.patient360plus.api.Patient360PlusCareGapRequest
import com.squamed.core.patient360plus.api.Patient360PlusCareGapStatusRequest
import com.squamed.core.patient360plus.api.Patient360PlusOverviewDto
import com.squamed.core.patient360plus.api.Patient360PlusSectionViewDto
import com.squamed.core.patient360plus.api.Patient360PlusSectionViewRequest
import com.squamed.core.patient360plus.api.Patient360PlusSummaryCacheDto
import com.squamed.core.patient360plus.api.Patient360PlusSummaryRequest
import com.squamed.core.patient360plus.api.Patient360PlusSummaryStatusRequest
import com.squamed.core.patient360plus.api.Patient360PlusTimelineEventDto
import com.squamed.core.patient360plus.api.Patient360PlusTimelineEventRequest
import com.squamed.core.patient360plus.domain.Patient360PlusCareGap
import com.squamed.core.patient360plus.domain.Patient360PlusSectionView
import com.squamed.core.patient360plus.domain.Patient360PlusSummaryCache
import com.squamed.core.patient360plus.domain.Patient360PlusTimelineEvent
import com.squamed.core.patient360plus.repository.Patient360PlusCareGapRepository
import com.squamed.core.patient360plus.repository.Patient360PlusSectionViewRepository
import com.squamed.core.patient360plus.repository.Patient360PlusSummaryCacheRepository
import com.squamed.core.patient360plus.repository.Patient360PlusTimelineEventRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class Patient360PlusService(
  private val sectionViewRepository: Patient360PlusSectionViewRepository,
  private val careGapRepository: Patient360PlusCareGapRepository,
  private val summaryCacheRepository: Patient360PlusSummaryCacheRepository,
  private val timelineEventRepository: Patient360PlusTimelineEventRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val SECTION_CODES =
      setOf(
        "encounters",
        "notes",
        "orders",
        "medications",
        "labs",
        "radiology",
        "procedures",
        "documents",
        "consents",
        "billing",
        "insurance",
        "discharge",
        "appointments",
        "communication",
        "audit",
        "care-gaps",
        "summary",
      )
    val VIEW_STATUSES = setOf("VIEWED")
    val GAP_TYPES = setOf("SCREENING", "FOLLOW_UP", "MEDICATION", "VACCINATION", "BILLING")
    val GAP_STATUSES = setOf("OPEN", "RESOLVED", "WAIVED")
    val SUMMARY_STATUSES = setOf("FRESH", "STALE")
    val TIMELINE_STATUSES = setOf("ACTIVE", "ARCHIVED")
  }

  // --- Section views -------------------------------------------------------
  @Transactional(readOnly = true)
  fun sectionViews(
    hospitalId: UUID,
    patientId: UUID?,
    sectionCode: String?,
  ): List<Patient360PlusSectionViewDto> {
    val code = sectionCode?.trim()?.lowercase()?.ifEmpty { null }
    if (code != null) require(code in SECTION_CODES) { "PATIENT360PLUS_SECTION_CODE_INVALID" }
    return sectionViewRepository
      .findByHospitalIdOrderByLastViewedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { code == null || it.sectionCode == code }
      .map { Patient360PlusSectionViewDto.from(it) }
  }

  @Transactional
  fun recordSectionView(
    hospitalId: UUID,
    req: Patient360PlusSectionViewRequest,
  ): Patient360PlusSectionViewDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val code =
      req.sectionCode
        ?.trim()
        ?.lowercase()
        .orEmpty()
    require(code in SECTION_CODES) { "PATIENT360PLUS_SECTION_CODE_INVALID" }
    val saved =
      sectionViewRepository.save(
        Patient360PlusSectionView(
          hospitalId = hospitalId,
          patientId = req.patientId,
          sectionCode = code,
          lastViewedAt = Instant.now(),
          viewedBy = req.viewedBy,
          status = "VIEWED",
        ),
      )
    return Patient360PlusSectionViewDto.from(saved)
  }

  // --- Care gaps -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun careGaps(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<Patient360PlusCareGapDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in GAP_STATUSES) { "PATIENT360PLUS_CARE_GAP_STATUS_INVALID" }
    return careGapRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { Patient360PlusCareGapDto.from(it) }
  }

  @Transactional
  fun createCareGap(
    hospitalId: UUID,
    req: Patient360PlusCareGapRequest,
  ): Patient360PlusCareGapDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PATIENT360PLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val gapType =
      req.gapType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(gapType in GAP_TYPES) { "PATIENT360PLUS_CARE_GAP_TYPE_INVALID" }
    val saved =
      careGapRepository.save(
        Patient360PlusCareGap(
          hospitalId = hospitalId,
          patientId = patientId,
          gapType = gapType,
          description = req.description?.trim()?.ifEmpty { null },
          dueDate = req.dueDate,
          status = "OPEN",
        ),
      )
    return Patient360PlusCareGapDto.from(saved)
  }

  @Transactional
  fun updateCareGapStatus(
    id: UUID,
    hospitalId: UUID,
    req: Patient360PlusCareGapStatusRequest,
  ): Patient360PlusCareGapDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in GAP_STATUSES) { "PATIENT360PLUS_CARE_GAP_STATUS_INVALID" }
    val gap =
      careGapRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENT360PLUS_CARE_GAP_NOT_FOUND")
    val wasResolved = gap.status == "RESOLVED"
    gap.status = status
    gap.resolvedAt = if (status == "RESOLVED") (gap.resolvedAt ?: Instant.now()) else null
    val saved = careGapRepository.save(gap)
    if (status == "RESOLVED" && !wasResolved) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "patient360plus.gap_resolved",
          occurredAt = Instant.now(),
          source = "patient360plus",
          entityType = "patient_care_gap",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "gapId" to saved.id,
              "patientId" to saved.patientId,
              "gapType" to saved.gapType,
              "status" to saved.status,
              "location" to "PATIENT_360",
            ),
        ),
      )
    }
    return Patient360PlusCareGapDto.from(saved)
  }

  // --- Summary cache -------------------------------------------------------
  @Transactional(readOnly = true)
  fun summaries(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<Patient360PlusSummaryCacheDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SUMMARY_STATUSES) { "PATIENT360PLUS_SUMMARY_STATUS_INVALID" }
    return summaryCacheRepository
      .findByHospitalIdOrderByGeneratedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { Patient360PlusSummaryCacheDto.from(it) }
  }

  @Transactional
  fun generateSummary(
    hospitalId: UUID,
    req: Patient360PlusSummaryRequest,
  ): Patient360PlusSummaryCacheDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PATIENT360PLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "FRESH"
    require(status in SUMMARY_STATUSES) { "PATIENT360PLUS_SUMMARY_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      summaryCacheRepository.save(
        Patient360PlusSummaryCache(
          hospitalId = hospitalId,
          patientId = patientId,
          summaryJson = req.summaryJson?.trim()?.ifEmpty { null },
          generatedAt = now,
          status = status,
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "patient360plus.summary_generated",
        occurredAt = now,
        source = "patient360plus",
        entityType = "patient_summary_cache",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "summaryId" to saved.id,
            "patientId" to saved.patientId,
            "status" to saved.status,
            "location" to "PATIENT_360",
          ),
      ),
    )
    return Patient360PlusSummaryCacheDto.from(saved)
  }

  @Transactional
  fun updateSummaryStatus(
    id: UUID,
    hospitalId: UUID,
    req: Patient360PlusSummaryStatusRequest,
  ): Patient360PlusSummaryCacheDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in SUMMARY_STATUSES) { "PATIENT360PLUS_SUMMARY_STATUS_INVALID" }
    val summary =
      summaryCacheRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENT360PLUS_SUMMARY_NOT_FOUND")
    summary.status = status
    return Patient360PlusSummaryCacheDto.from(summaryCacheRepository.save(summary))
  }

  // --- Timeline events -----------------------------------------------------
  @Transactional(readOnly = true)
  fun timelineEvents(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<Patient360PlusTimelineEventDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TIMELINE_STATUSES) { "PATIENT360PLUS_TIMELINE_STATUS_INVALID" }
    return timelineEventRepository
      .findByHospitalIdOrderByOccurredAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { Patient360PlusTimelineEventDto.from(it) }
  }

  @Transactional
  fun createTimelineEvent(
    hospitalId: UUID,
    req: Patient360PlusTimelineEventRequest,
  ): Patient360PlusTimelineEventDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PATIENT360PLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val eventType =
      req.eventType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(eventType.isNotEmpty() && eventType.length <= 60) { "PATIENT360PLUS_TIMELINE_EVENT_TYPE_REQUIRED" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "PATIENT360PLUS_TIMELINE_TITLE_REQUIRED" }
    val saved =
      timelineEventRepository.save(
        Patient360PlusTimelineEvent(
          hospitalId = hospitalId,
          patientId = patientId,
          eventType = eventType,
          title = title,
          detail = req.detail?.trim()?.ifEmpty { null },
          occurredAt = req.occurredAt ?: Instant.now(),
          status = "ACTIVE",
        ),
      )
    return Patient360PlusTimelineEventDto.from(saved)
  }

  // --- Overview & summary --------------------------------------------------
  @Transactional(readOnly = true)
  fun patientOverview(
    hospitalId: UUID,
    patientId: UUID,
  ): Patient360PlusOverviewDto {
    val summary =
      summaryCacheRepository
        .findByHospitalIdOrderByGeneratedAtDesc(hospitalId)
        .firstOrNull { it.patientId == patientId }
        ?.let { Patient360PlusSummaryCacheDto.from(it) }
    val careGaps =
      careGapRepository
        .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
        .filter { it.patientId == patientId }
        .map { Patient360PlusCareGapDto.from(it) }
    val timelineEvents =
      timelineEventRepository
        .findByHospitalIdOrderByOccurredAtDesc(hospitalId)
        .filter { it.patientId == patientId }
        .map { Patient360PlusTimelineEventDto.from(it) }
    return Patient360PlusOverviewDto(
      patientId = patientId,
      summary = summary,
      careGaps = careGaps,
      timelineEvents = timelineEvents,
    )
  }

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val sectionViews = sectionViewRepository.findByHospitalIdOrderByLastViewedAtDesc(hospitalId)
    val careGaps = careGapRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val summaries = summaryCacheRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId)
    val timeline = timelineEventRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    return mapOf(
      "sectionViews" to sectionViews.size,
      "openCareGaps" to careGaps.count { it.status == "OPEN" },
      "resolvedCareGaps" to careGaps.count { it.status == "RESOLVED" },
      "freshSummaries" to summaries.count { it.status == "FRESH" },
      "activeTimelineEvents" to timeline.count { it.status == "ACTIVE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("PATIENT360PLUS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "PATIENT360PLUS_PATIENT_NOT_FOUND" }
    return patient
  }
}
