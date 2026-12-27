package com.squamed.core.journeyops.repository

import com.squamed.core.journeyops.domain.JourneyOpsBottleneck
import com.squamed.core.journeyops.domain.JourneyOpsDefinition
import com.squamed.core.journeyops.domain.JourneyOpsEvent
import com.squamed.core.journeyops.domain.JourneyOpsRun
import com.squamed.core.journeyops.domain.JourneyOpsRunStep
import com.squamed.core.journeyops.domain.JourneyOpsStep
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface JourneyOpsDefinitionRepository : JpaRepository<JourneyOpsDefinition, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<JourneyOpsDefinition>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): JourneyOpsDefinition?
}

interface JourneyOpsStepRepository : JpaRepository<JourneyOpsStep, UUID> {
  fun findByHospitalIdOrderByStepOrderAsc(hospitalId: UUID): List<JourneyOpsStep>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): JourneyOpsStep?
}

interface JourneyOpsRunRepository : JpaRepository<JourneyOpsRun, UUID> {
  fun findByHospitalIdOrderByStartedAtDesc(hospitalId: UUID): List<JourneyOpsRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): JourneyOpsRun?
}

interface JourneyOpsRunStepRepository : JpaRepository<JourneyOpsRunStep, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<JourneyOpsRunStep>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): JourneyOpsRunStep?
}

interface JourneyOpsEventRepository : JpaRepository<JourneyOpsEvent, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<JourneyOpsEvent>
}

interface JourneyOpsBottleneckRepository : JpaRepository<JourneyOpsBottleneck, UUID> {
  fun findByHospitalIdOrderByMeasuredAtDesc(hospitalId: UUID): List<JourneyOpsBottleneck>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): JourneyOpsBottleneck?
}
