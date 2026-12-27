package com.squamed.core.rolecockpit.repository

import com.squamed.core.rolecockpit.domain.RoleCockpitDefinition
import com.squamed.core.rolecockpit.domain.RoleCockpitMetric
import com.squamed.core.rolecockpit.domain.RoleCockpitPreference
import com.squamed.core.rolecockpit.domain.RoleCockpitQueue
import com.squamed.core.rolecockpit.domain.RoleCockpitShortcut
import com.squamed.core.rolecockpit.domain.RoleCockpitTask
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface RoleCockpitDefinitionRepository : JpaRepository<RoleCockpitDefinition, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RoleCockpitDefinition>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RoleCockpitDefinition?
}

interface RoleCockpitTaskRepository : JpaRepository<RoleCockpitTask, UUID> {
  fun findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId: UUID): List<RoleCockpitTask>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RoleCockpitTask?
}

interface RoleCockpitQueueRepository : JpaRepository<RoleCockpitQueue, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RoleCockpitQueue>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RoleCockpitQueue?
}

interface RoleCockpitMetricRepository : JpaRepository<RoleCockpitMetric, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RoleCockpitMetric>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RoleCockpitMetric?
}

interface RoleCockpitPreferenceRepository : JpaRepository<RoleCockpitPreference, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RoleCockpitPreference>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RoleCockpitPreference?
}

interface RoleCockpitShortcutRepository : JpaRepository<RoleCockpitShortcut, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RoleCockpitShortcut>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RoleCockpitShortcut?
}
