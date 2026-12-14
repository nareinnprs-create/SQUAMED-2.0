package com.squamed.core.dpdp.repository

import com.squamed.core.dpdp.service.CareTransition
import com.squamed.core.dpdp.service.DpdpRequest
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface DpdpRequestRepository : JpaRepository<DpdpRequest, UUID> {
  @Query("select r from DpdpRequest r where (:hid is null or r.hospitalId = :hid) order by r.createdAt desc")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<DpdpRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DpdpRequest?
}

interface CareTransitionRepository : JpaRepository<CareTransition, UUID> {
  @Query("select t from CareTransition t where (:hid is null or t.hospitalId = :hid) order by t.createdAt desc")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<CareTransition>
}
