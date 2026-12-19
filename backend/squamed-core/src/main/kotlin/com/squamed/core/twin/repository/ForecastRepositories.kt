package com.squamed.core.twin.repository

import com.squamed.core.twin.domain.ForecastRun
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ForecastRunRepository : JpaRepository<ForecastRun, UUID> {
  fun findTopByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): ForecastRun?

  fun findByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): List<ForecastRun>
}
