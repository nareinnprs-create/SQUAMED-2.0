package com.squamed.core.aiclinical.repository

import com.squamed.core.aiclinical.domain.AiAuditEvent
import com.squamed.core.aiclinical.domain.AiEvaluation
import com.squamed.core.aiclinical.domain.ClinicalAiDraft
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface ClinicalAiDraftRepository : JpaRepository<ClinicalAiDraft, UUID> {
  @Query(
    """
    select d from ClinicalAiDraft d
    where (:hid is null or d.hospitalId = :hid)
      and (:draftType is null or d.draftType = :draftType)
      and (:status is null or d.status = :status)
      and (:patientId is null or d.patientId = :patientId)
    order by d.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("draftType") draftType: String?,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
  ): List<ClinicalAiDraft>
}

interface AiEvaluationRepository : JpaRepository<AiEvaluation, UUID> {
  @Query(
    """
    select e from AiEvaluation e
    where (:hid is null or e.hospitalId = :hid)
    order by e.evaluatedAt desc, e.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
  ): List<AiEvaluation>
}

interface AiAuditEventRepository : JpaRepository<AiAuditEvent, UUID> {
  @Query(
    """
    select a from AiAuditEvent a
    where (:hid is null or a.hospitalId = :hid)
      and (:draftId is null or a.draftId = :draftId)
      and (:eventType is null or a.eventType = :eventType)
    order by a.occurredAt desc, a.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("draftId") draftId: UUID?,
    @Param("eventType") eventType: String?,
  ): List<AiAuditEvent>
}
