package com.squamed.core.aigovernance.repository

import com.squamed.core.aigovernance.domain.GovBiasCheck
import com.squamed.core.aigovernance.domain.GovConsentPolicy
import com.squamed.core.aigovernance.domain.GovCostCap
import com.squamed.core.aigovernance.domain.GovIncident
import com.squamed.core.aigovernance.domain.GovKillSwitch
import com.squamed.core.aigovernance.domain.GovModel
import com.squamed.core.aigovernance.domain.GovModelEval
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface GovModelRepository : JpaRepository<GovModel, UUID> {
  @Query(
    """
    select m from GovModel m
    where (:hid is null or m.hospitalId = :hid)
      and (:status is null or m.status = :status)
      and (:modelType is null or m.modelType = :modelType)
    order by m.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("modelType") modelType: String?,
  ): List<GovModel>
}

interface GovModelEvalRepository : JpaRepository<GovModelEval, UUID> {
  @Query(
    """
    select e from GovModelEval e
    where (:hid is null or e.hospitalId = :hid)
      and (:modelId is null or e.modelId = :modelId)
      and (:status is null or e.status = :status)
    order by e.evaluatedAt desc, e.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("modelId") modelId: UUID?,
    @Param("status") status: String?,
  ): List<GovModelEval>
}

interface GovBiasCheckRepository : JpaRepository<GovBiasCheck, UUID> {
  @Query(
    """
    select b from GovBiasCheck b
    where (:hid is null or b.hospitalId = :hid)
      and (:modelId is null or b.modelId = :modelId)
      and (:status is null or b.status = :status)
    order by b.checkedAt desc, b.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("modelId") modelId: UUID?,
    @Param("status") status: String?,
  ): List<GovBiasCheck>
}

interface GovIncidentRepository : JpaRepository<GovIncident, UUID> {
  @Query(
    """
    select i from GovIncident i
    where (:hid is null or i.hospitalId = :hid)
      and (:status is null or i.status = :status)
      and (:severity is null or i.severity = :severity)
      and (:modelId is null or i.modelId = :modelId)
    order by i.reportedAt desc, i.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("severity") severity: String?,
    @Param("modelId") modelId: UUID?,
  ): List<GovIncident>
}

interface GovConsentPolicyRepository : JpaRepository<GovConsentPolicy, UUID> {
  @Query(
    """
    select p from GovConsentPolicy p
    where (:hid is null or p.hospitalId = :hid)
      and (:status is null or p.status = :status)
    order by p.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
  ): List<GovConsentPolicy>
}

interface GovKillSwitchRepository : JpaRepository<GovKillSwitch, UUID> {
  @Query(
    """
    select k from GovKillSwitch k
    where (:hid is null or k.hospitalId = :hid)
      and (:active is null or k.active = :active)
      and (:scope is null or k.scope = :scope)
    order by k.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("active") active: Boolean?,
    @Param("scope") scope: String?,
  ): List<GovKillSwitch>
}

interface GovCostCapRepository : JpaRepository<GovCostCap, UUID> {
  @Query(
    """
    select c from GovCostCap c
    where (:hid is null or c.hospitalId = :hid)
      and (:periodMonth is null or c.periodMonth = :periodMonth)
      and (:status is null or c.status = :status)
    order by c.periodMonth desc, c.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("periodMonth") periodMonth: String?,
    @Param("status") status: String?,
  ): List<GovCostCap>

  fun findByHospitalIdAndPeriodMonth(
    hospitalId: UUID,
    periodMonth: String,
  ): GovCostCap?
}
