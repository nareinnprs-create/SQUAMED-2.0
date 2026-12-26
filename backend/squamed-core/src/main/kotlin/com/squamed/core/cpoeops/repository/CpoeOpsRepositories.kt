package com.squamed.core.cpoeops.repository

import com.squamed.core.cpoeops.domain.CpoeBcmaScan
import com.squamed.core.cpoeops.domain.CpoeCriticalResultAck
import com.squamed.core.cpoeops.domain.CpoeEmarAdministration
import com.squamed.core.cpoeops.domain.CpoeOrder
import com.squamed.core.cpoeops.domain.CpoeOrderSet
import com.squamed.core.cpoeops.domain.CpoeOrderSetItem
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface CpoeOrderSetRepository : JpaRepository<CpoeOrderSet, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CpoeOrderSet>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CpoeOrderSet?

  fun existsByHospitalIdAndCode(
    hospitalId: UUID,
    code: String,
  ): Boolean
}

interface CpoeOrderSetItemRepository : JpaRepository<CpoeOrderSetItem, UUID> {
  fun findByHospitalIdAndOrderSetIdOrderByCreatedAtAsc(
    hospitalId: UUID,
    orderSetId: UUID,
  ): List<CpoeOrderSetItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CpoeOrderSetItem?
}

interface CpoeOrderRepository : JpaRepository<CpoeOrder, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CpoeOrder>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CpoeOrder?
}

interface CpoeEmarAdministrationRepository : JpaRepository<CpoeEmarAdministration, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CpoeEmarAdministration>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CpoeEmarAdministration?
}

interface CpoeBcmaScanRepository : JpaRepository<CpoeBcmaScan, UUID> {
  fun findByHospitalIdOrderByScannedAtDesc(hospitalId: UUID): List<CpoeBcmaScan>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CpoeBcmaScan?
}

interface CpoeCriticalResultAckRepository : JpaRepository<CpoeCriticalResultAck, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CpoeCriticalResultAck>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CpoeCriticalResultAck?
}
