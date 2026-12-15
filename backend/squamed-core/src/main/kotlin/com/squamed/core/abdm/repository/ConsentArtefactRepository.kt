package com.squamed.core.abdm.repository

import com.squamed.core.abdm.domain.ConsentArtefact
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface ConsentArtefactRepository : JpaRepository<ConsentArtefact, UUID> {
  fun findByRequestId(requestId: String): ConsentArtefact?

  @Query("select c from ConsentArtefact c where (:hid is null or c.hospitalId = :hid) order by c.createdAt desc")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<ConsentArtefact>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsentArtefact?
}
