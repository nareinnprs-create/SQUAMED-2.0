package com.squamed.core.handoff.repository

import com.squamed.core.handoff.domain.HandoffTask
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface HandoffTaskRepository : JpaRepository<HandoffTask, UUID> {
  @Query(
    """
    select h from HandoffTask h
    where h.hospitalId = :hospitalId
      and (:status is null or h.status = :status)
      and (:targetDepartment is null or h.targetDepartment = :targetDepartment)
      and (:sourceDepartment is null or h.sourceDepartment = :sourceDepartment)
      and (:patientId is null or h.patientId = :patientId)
      and (:encounterId is null or h.encounterId = :encounterId)
    order by h.requestedAt desc
    """,
  )
  fun search(
    @Param("hospitalId") hospitalId: UUID,
    @Param("status") status: String?,
    @Param("targetDepartment") targetDepartment: String?,
    @Param("sourceDepartment") sourceDepartment: String?,
    @Param("patientId") patientId: UUID?,
    @Param("encounterId") encounterId: UUID?,
  ): List<HandoffTask>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HandoffTask?

  @Query(
    """
    select h.targetDepartment, h.status, count(h)
    from HandoffTask h
    where h.hospitalId = :hospitalId
    group by h.targetDepartment, h.status
    """,
  )
  fun countsByTargetDepartment(
    @Param("hospitalId") hospitalId: UUID,
  ): List<Array<Any>>
}
