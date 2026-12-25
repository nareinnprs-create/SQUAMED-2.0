package com.squamed.core.aiops.repository

import com.squamed.core.aiops.domain.OpsAgentAudit
import com.squamed.core.aiops.domain.OpsAgentRun
import com.squamed.core.aiops.domain.OpsInsight
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface OpsInsightRepository : JpaRepository<OpsInsight, UUID> {
  @Query(
    """
    select i from OpsInsight i
    where (:hid is null or i.hospitalId = :hid)
      and (:insightType is null or i.insightType = :insightType)
      and (:status is null or i.status = :status)
      and (:entityType is null or i.entityType = :entityType)
    order by i.generatedAt desc, i.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("insightType") insightType: String?,
    @Param("status") status: String?,
    @Param("entityType") entityType: String?,
  ): List<OpsInsight>
}

interface OpsAgentRunRepository : JpaRepository<OpsAgentRun, UUID> {
  @Query(
    """
    select r from OpsAgentRun r
    where (:hid is null or r.hospitalId = :hid)
      and (:agentCode is null or r.agentCode = :agentCode)
      and (:status is null or r.status = :status)
    order by r.startedAt desc, r.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("agentCode") agentCode: String?,
    @Param("status") status: String?,
  ): List<OpsAgentRun>
}

interface OpsAgentAuditRepository : JpaRepository<OpsAgentAudit, UUID> {
  @Query(
    """
    select a from OpsAgentAudit a
    where (:hid is null or a.hospitalId = :hid)
      and (:insightId is null or a.insightId = :insightId)
      and (:runId is null or a.runId = :runId)
    order by a.occurredAt desc, a.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("insightId") insightId: UUID?,
    @Param("runId") runId: UUID?,
  ): List<OpsAgentAudit>
}
