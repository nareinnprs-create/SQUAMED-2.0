package com.squamed.core.qualityops.repository

import com.squamed.core.qualityops.domain.IndicatorValue
import com.squamed.core.qualityops.domain.MockSurvey
import com.squamed.core.qualityops.domain.PatientSafetyEvent
import com.squamed.core.qualityops.domain.QualityCapaAction
import com.squamed.core.qualityops.domain.QualityClinicalAudit
import com.squamed.core.qualityops.domain.QualityIndicator
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface QualityIndicatorRepository : JpaRepository<QualityIndicator, UUID> {
  @Query(
    """
    select i from QualityIndicator i
    where (:hid is null or i.hospitalId = :hid)
      and (:category is null or i.category = :category)
      and (:active is null or i.isActive = :active)
    order by i.category asc, i.indicatorCode asc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("category") category: String?,
    @Param("active") active: Boolean?,
  ): List<QualityIndicator>

  @Query(
    "select count(i) from QualityIndicator i where (:hid is null or i.hospitalId = :hid) and i.isActive = true",
  )
  fun countActive(
    @Param("hid") hid: UUID?,
  ): Long
}

interface IndicatorValueRepository : JpaRepository<IndicatorValue, UUID> {
  @Query(
    """
    select v from IndicatorValue v
    where (:hid is null or v.hospitalId = :hid)
      and (:indicatorId is null or v.indicatorId = :indicatorId)
      and (:period is null or v.period = :period)
      and (:status is null or v.status = :status)
    order by v.period desc, v.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("indicatorId") indicatorId: UUID?,
    @Param("period") period: String?,
    @Param("status") status: String?,
  ): List<IndicatorValue>

  @Query(
    "select count(v) from IndicatorValue v where (:hid is null or v.hospitalId = :hid) and v.status = 'OFF_TARGET'",
  )
  fun countOffTarget(
    @Param("hid") hid: UUID?,
  ): Long
}

interface QualityClinicalAuditRepository : JpaRepository<QualityClinicalAudit, UUID> {
  @Query(
    """
    select a from QualityClinicalAudit a
    where (:hid is null or a.hospitalId = :hid)
      and (:auditType is null or a.auditType = :auditType)
      and (:status is null or a.status = :status)
      and (:department is null or a.department = :department)
    order by a.auditDate desc, a.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("auditType") auditType: String?,
    @Param("status") status: String?,
    @Param("department") department: String?,
  ): List<QualityClinicalAudit>
}

interface QualityCapaActionRepository : JpaRepository<QualityCapaAction, UUID> {
  @Query(
    """
    select c from QualityCapaAction c
    where (:hid is null or c.hospitalId = :hid)
      and (:status is null or c.status = :status)
      and (:sourceType is null or c.sourceType = :sourceType)
      and (:owner is null or c.owner = :owner)
    order by c.dueDate asc nulls last, c.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("sourceType") sourceType: String?,
    @Param("owner") owner: String?,
  ): List<QualityCapaAction>

  @Query(
    "select count(c) from QualityCapaAction c where (:hid is null or c.hospitalId = :hid) and c.status in ('OPEN', 'IN_PROGRESS')",
  )
  fun countOpen(
    @Param("hid") hid: UUID?,
  ): Long
}

interface MockSurveyRepository : JpaRepository<MockSurvey, UUID> {
  @Query(
    """
    select s from MockSurvey s
    where (:hid is null or s.hospitalId = :hid)
      and (:standard is null or s.standard = :standard)
      and (:status is null or s.status = :status)
    order by s.surveyDate desc, s.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("standard") standard: String?,
    @Param("status") status: String?,
  ): List<MockSurvey>

  @Query(
    "select count(s) from MockSurvey s where (:hid is null or s.hospitalId = :hid) and s.status = 'FOLLOW_UP'",
  )
  fun countFollowUp(
    @Param("hid") hid: UUID?,
  ): Long
}

interface PatientSafetyEventRepository : JpaRepository<PatientSafetyEvent, UUID> {
  @Query(
    """
    select e from PatientSafetyEvent e
    where (:hid is null or e.hospitalId = :hid)
      and (:eventType is null or e.eventType = :eventType)
      and (:severity is null or e.severity = :severity)
      and (:status is null or e.status = :status)
    order by e.reportedAt desc, e.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("eventType") eventType: String?,
    @Param("severity") severity: String?,
    @Param("status") status: String?,
  ): List<PatientSafetyEvent>

  @Query(
    "select count(e) from PatientSafetyEvent e where (:hid is null or e.hospitalId = :hid) and e.status <> 'CLOSED'",
  )
  fun countOpen(
    @Param("hid") hid: UUID?,
  ): Long

  @Query(
    "select count(e) from PatientSafetyEvent e where (:hid is null or e.hospitalId = :hid) and e.severity = 'SENTINEL'",
  )
  fun countSentinel(
    @Param("hid") hid: UUID?,
  ): Long
}
