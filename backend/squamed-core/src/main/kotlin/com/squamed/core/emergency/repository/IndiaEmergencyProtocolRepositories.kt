package com.squamed.core.emergency.repository

import com.squamed.core.emergency.domain.IndiaProtocolApplication
import com.squamed.core.emergency.domain.IndiaProtocolTemplate
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface IndiaProtocolTemplateRepository : JpaRepository<IndiaProtocolTemplate, String> {
  @Query(
    "select t from IndiaProtocolTemplate t where t.isActive = true and (:category is null or lower(t.category) = :category) order by t.sortOrder asc, t.name asc",
  )
  fun findActive(
    @Param("category") category: String?,
  ): List<IndiaProtocolTemplate>
}

interface IndiaProtocolApplicationRepository : JpaRepository<IndiaProtocolApplication, UUID> {
  fun findByHospitalIdOrderByAppliedAtDesc(hospitalId: UUID): List<IndiaProtocolApplication>
}
