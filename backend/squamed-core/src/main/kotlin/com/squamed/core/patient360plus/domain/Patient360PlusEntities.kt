package com.squamed.core.patient360plus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "patient_section_view", schema = "patient360plus")
class Patient360PlusSectionView(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "section_code", nullable = false, length = 60)
  var sectionCode: String,
  @Column(name = "last_viewed_at", nullable = false)
  var lastViewedAt: Instant = Instant.now(),
  @Column(name = "viewed_by")
  var viewedBy: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "VIEWED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_care_gap", schema = "patient360plus")
class Patient360PlusCareGap(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "gap_type", nullable = false, length = 20)
  var gapType: String,
  @Column(name = "description", columnDefinition = "text")
  var description: String? = null,
  @Column(name = "due_date")
  var dueDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_summary_cache", schema = "patient360plus")
class Patient360PlusSummaryCache(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "summary_json", columnDefinition = "text")
  var summaryJson: String? = null,
  @Column(name = "generated_at", nullable = false)
  var generatedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "FRESH",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_timeline_event", schema = "patient360plus")
class Patient360PlusTimelineEvent(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "event_type", nullable = false, length = 60)
  var eventType: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "detail", columnDefinition = "text")
  var detail: String? = null,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
