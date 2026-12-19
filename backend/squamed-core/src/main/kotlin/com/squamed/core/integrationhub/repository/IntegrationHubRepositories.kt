package com.squamed.core.integrationhub.repository

import com.squamed.core.integrationhub.domain.IhDataRoute
import com.squamed.core.integrationhub.domain.IhIntegration
import com.squamed.core.integrationhub.domain.IhProbeLog
import com.squamed.core.integrationhub.domain.IhResidencyPolicy
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface IhIntegrationRepository : JpaRepository<IhIntegration, UUID> {
  fun findAllByOrderByCreatedAtAsc(): List<IhIntegration>
}

interface IhProbeLogRepository : JpaRepository<IhProbeLog, UUID> {
  fun findAllByOrderByProbedAtDesc(): List<IhProbeLog>
}

interface IhResidencyPolicyRepository : JpaRepository<IhResidencyPolicy, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<IhResidencyPolicy>
}

interface IhDataRouteRepository : JpaRepository<IhDataRoute, UUID> {
  fun findAllByOrderByDataClassAsc(): List<IhDataRoute>
}
