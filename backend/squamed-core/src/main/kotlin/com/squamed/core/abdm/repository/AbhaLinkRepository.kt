package com.squamed.core.abdm.repository

import com.squamed.core.abdm.domain.AbhaLink
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface AbhaLinkRepository : JpaRepository<AbhaLink, UUID> {
  fun findByHospitalIdAndPatientId(
    hospitalId: UUID,
    patientId: UUID,
  ): AbhaLink?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AbhaLink?

  @Query(
    """
    select l from AbhaLink l
    where (:hid is null or l.hospitalId = :hid)
      and (:patientId is null or l.patientId = :patientId)
    order by l.createdAt desc
    """,
  )
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<AbhaLink>
}
