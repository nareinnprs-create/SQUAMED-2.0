package com.squamed.core.reliabilityops.repository

import com.squamed.core.reliabilityops.domain.ReliabilityOpsBackupDrAutomation
import com.squamed.core.reliabilityops.domain.ReliabilityOpsCircuitBreaker
import com.squamed.core.reliabilityops.domain.ReliabilityOpsLoadChaosScript
import com.squamed.core.reliabilityops.domain.ReliabilityOpsOncallContact
import com.squamed.core.reliabilityops.domain.ReliabilityOpsSloAlertEvent
import com.squamed.core.reliabilityops.domain.ReliabilityOpsSloAlertRule
import com.squamed.core.reliabilityops.domain.ReliabilityOpsSloDashboard
import com.squamed.core.reliabilityops.domain.ReliabilityOpsWorkerMonitor
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ReliabilityOpsSloDashboardRepository : JpaRepository<ReliabilityOpsSloDashboard, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ReliabilityOpsSloDashboard>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ReliabilityOpsSloDashboard?
}

interface ReliabilityOpsSloAlertRuleRepository : JpaRepository<ReliabilityOpsSloAlertRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ReliabilityOpsSloAlertRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ReliabilityOpsSloAlertRule?
}

interface ReliabilityOpsSloAlertEventRepository : JpaRepository<ReliabilityOpsSloAlertEvent, UUID> {
  fun findByHospitalIdOrderByTriggeredAtDesc(hospitalId: UUID): List<ReliabilityOpsSloAlertEvent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ReliabilityOpsSloAlertEvent?
}

interface ReliabilityOpsWorkerMonitorRepository : JpaRepository<ReliabilityOpsWorkerMonitor, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ReliabilityOpsWorkerMonitor>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ReliabilityOpsWorkerMonitor?
}

interface ReliabilityOpsCircuitBreakerRepository : JpaRepository<ReliabilityOpsCircuitBreaker, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ReliabilityOpsCircuitBreaker>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ReliabilityOpsCircuitBreaker?
}

interface ReliabilityOpsBackupDrAutomationRepository : JpaRepository<ReliabilityOpsBackupDrAutomation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ReliabilityOpsBackupDrAutomation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ReliabilityOpsBackupDrAutomation?
}

interface ReliabilityOpsLoadChaosScriptRepository : JpaRepository<ReliabilityOpsLoadChaosScript, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ReliabilityOpsLoadChaosScript>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ReliabilityOpsLoadChaosScript?
}

interface ReliabilityOpsOncallContactRepository : JpaRepository<ReliabilityOpsOncallContact, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ReliabilityOpsOncallContact>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ReliabilityOpsOncallContact?
}
