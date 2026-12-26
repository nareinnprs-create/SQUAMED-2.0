package com.squamed.core.patient360plus.api

import com.squamed.core.patient360plus.domain.Patient360PlusCareGap
import com.squamed.core.patient360plus.domain.Patient360PlusSectionView
import com.squamed.core.patient360plus.domain.Patient360PlusSummaryCache
import com.squamed.core.patient360plus.domain.Patient360PlusTimelineEvent
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class Patient360PlusSectionViewDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val sectionCode: String,
  val lastViewedAt: Instant?,
  val viewedBy: UUID?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: Patient360PlusSectionView) =
      Patient360PlusSectionViewDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        sectionCode = entity.sectionCode,
        lastViewedAt = entity.lastViewedAt,
        viewedBy = entity.viewedBy,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class Patient360PlusSectionViewRequest(
  val patientId: UUID? = null,
  val sectionCode: String? = null,
  val viewedBy: UUID? = null,
)

data class Patient360PlusCareGapDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val gapType: String,
  val description: String?,
  val dueDate: LocalDate?,
  val status: String,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: Patient360PlusCareGap) =
      Patient360PlusCareGapDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        gapType = entity.gapType,
        description = entity.description,
        dueDate = entity.dueDate,
        status = entity.status,
        resolvedAt = entity.resolvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class Patient360PlusCareGapRequest(
  val patientId: UUID? = null,
  val gapType: String? = null,
  val description: String? = null,
  val dueDate: LocalDate? = null,
)

data class Patient360PlusCareGapStatusRequest(
  val status: String? = null,
)

data class Patient360PlusSummaryCacheDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val summaryJson: String?,
  val generatedAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: Patient360PlusSummaryCache) =
      Patient360PlusSummaryCacheDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        summaryJson = entity.summaryJson,
        generatedAt = entity.generatedAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class Patient360PlusSummaryRequest(
  val patientId: UUID? = null,
  val summaryJson: String? = null,
  val status: String? = null,
)

data class Patient360PlusSummaryStatusRequest(
  val status: String? = null,
)

data class Patient360PlusTimelineEventDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val eventType: String,
  val title: String,
  val detail: String?,
  val occurredAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: Patient360PlusTimelineEvent) =
      Patient360PlusTimelineEventDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        eventType = entity.eventType,
        title = entity.title,
        detail = entity.detail,
        occurredAt = entity.occurredAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class Patient360PlusTimelineEventRequest(
  val patientId: UUID? = null,
  val eventType: String? = null,
  val title: String? = null,
  val detail: String? = null,
  val occurredAt: Instant? = null,
)

data class Patient360PlusOverviewDto(
  val patientId: UUID,
  val summary: Patient360PlusSummaryCacheDto?,
  val careGaps: List<Patient360PlusCareGapDto>,
  val timelineEvents: List<Patient360PlusTimelineEventDto>,
)
