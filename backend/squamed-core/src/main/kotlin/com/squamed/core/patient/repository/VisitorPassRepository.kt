package com.squamed.core.patient.repository

import com.squamed.core.patient.domain.VisitorPass
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface VisitorPassRepository : JpaRepository<VisitorPass, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<VisitorPass>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VisitorPass?

  fun findTopByHospitalIdOrderByPassNumberDesc(hospitalId: UUID): VisitorPass?
}
