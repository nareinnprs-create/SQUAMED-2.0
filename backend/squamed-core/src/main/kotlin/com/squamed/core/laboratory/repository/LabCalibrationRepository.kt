package com.squamed.core.laboratory.repository

import com.squamed.core.laboratory.domain.LabCalibrationRecord
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface LabCalibrationRepository : JpaRepository<LabCalibrationRecord, UUID> {
  fun findByHospitalIdOrderByPerformedAtDesc(hospitalId: UUID): List<LabCalibrationRecord>

  fun findAllByOrderByPerformedAtDesc(): List<LabCalibrationRecord>
}
