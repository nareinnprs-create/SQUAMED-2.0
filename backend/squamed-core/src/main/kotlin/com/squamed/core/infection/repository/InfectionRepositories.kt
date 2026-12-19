package com.squamed.core.infection.repository

import com.squamed.core.infection.domain.AntibioticStewardship
import com.squamed.core.infection.domain.HaiSurveillance
import com.squamed.core.infection.domain.IsolationManagement
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface HaiSurveillanceRepository : JpaRepository<HaiSurveillance, UUID> {
  @Query(
    "select h from HaiSurveillance h where (:hid is null or h.hospitalId = :hid) and (:status is null or h.status = :status) order by h.identifiedOn desc, h.createdAt desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
  ): List<HaiSurveillance>
}

interface IsolationManagementRepository : JpaRepository<IsolationManagement, UUID> {
  @Query(
    "select i from IsolationManagement i where (:hid is null or i.hospitalId = :hid) and (:status is null or i.status = :status) order by i.startDate desc, i.createdAt desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
  ): List<IsolationManagement>
}

interface AntibioticStewardshipRepository : JpaRepository<AntibioticStewardship, UUID> {
  @Query(
    "select a from AntibioticStewardship a where (:hid is null or a.hospitalId = :hid) and (:status is null or a.status = :status) order by a.startDate desc, a.createdAt desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
  ): List<AntibioticStewardship>
}
