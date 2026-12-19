package com.squamed.core.supplychain.repository

import com.squamed.core.supplychain.domain.ConsumableStock
import com.squamed.core.supplychain.domain.ImplantTrace
import com.squamed.core.supplychain.domain.OtIssue
import com.squamed.core.supplychain.domain.OtIssueLine
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ConsumableStockRepository : JpaRepository<ConsumableStock, UUID> {
  fun findByHospitalIdOrderByItemNameAsc(hospitalId: UUID): List<ConsumableStock>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsumableStock?
}

interface OtIssueRepository : JpaRepository<OtIssue, UUID> {
  fun findByHospitalIdOrderByIssuedAtDesc(hospitalId: UUID): List<OtIssue>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtIssue?
}

interface OtIssueLineRepository : JpaRepository<OtIssueLine, UUID> {
  fun findByIssueId(issueId: UUID): List<OtIssueLine>
}

interface ImplantTraceRepository : JpaRepository<ImplantTrace, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ImplantTrace>

  fun findByIssueLineId(issueLineId: UUID): ImplantTrace?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ImplantTrace?
}
