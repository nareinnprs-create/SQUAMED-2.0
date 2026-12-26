package com.squamed.core.resilops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.resilops.api.ResilOpsBackupDto
import com.squamed.core.resilops.api.ResilOpsBackupRequest
import com.squamed.core.resilops.api.ResilOpsBackupStatusRequest
import com.squamed.core.resilops.api.ResilOpsBreachDrillDto
import com.squamed.core.resilops.api.ResilOpsBreachDrillRequest
import com.squamed.core.resilops.api.ResilOpsBreachDrillStatusRequest
import com.squamed.core.resilops.api.ResilOpsChaosDto
import com.squamed.core.resilops.api.ResilOpsChaosRequest
import com.squamed.core.resilops.api.ResilOpsChaosStatusRequest
import com.squamed.core.resilops.api.ResilOpsDrDrillDto
import com.squamed.core.resilops.api.ResilOpsDrDrillRequest
import com.squamed.core.resilops.api.ResilOpsDrPlanDto
import com.squamed.core.resilops.api.ResilOpsDrPlanRequest
import com.squamed.core.resilops.api.ResilOpsDrPlanStatusRequest
import com.squamed.core.resilops.api.ResilOpsDrillStatusRequest
import com.squamed.core.resilops.api.ResilOpsLoadTestDto
import com.squamed.core.resilops.api.ResilOpsLoadTestRequest
import com.squamed.core.resilops.api.ResilOpsLoadTestStatusRequest
import com.squamed.core.resilops.api.ResilOpsRestoreStatusRequest
import com.squamed.core.resilops.api.ResilOpsRestoreTestDto
import com.squamed.core.resilops.api.ResilOpsRestoreTestRequest
import com.squamed.core.resilops.api.ResilOpsRunbookDto
import com.squamed.core.resilops.api.ResilOpsRunbookRequest
import com.squamed.core.resilops.api.ResilOpsRunbookStatusRequest
import com.squamed.core.resilops.api.ResilOpsSloDto
import com.squamed.core.resilops.api.ResilOpsSloMeasurementDto
import com.squamed.core.resilops.api.ResilOpsSloMeasurementRequest
import com.squamed.core.resilops.api.ResilOpsSloRequest
import com.squamed.core.resilops.api.ResilOpsSloStatusRequest
import com.squamed.core.resilops.api.ResilOpsStatusComponentDto
import com.squamed.core.resilops.api.ResilOpsStatusComponentRequest
import com.squamed.core.resilops.api.ResilOpsStatusComponentStatusRequest
import com.squamed.core.resilops.api.ResilOpsTenantTestDto
import com.squamed.core.resilops.api.ResilOpsTenantTestRequest
import com.squamed.core.resilops.domain.ResilOpsBackupRun
import com.squamed.core.resilops.domain.ResilOpsBreachDrill
import com.squamed.core.resilops.domain.ResilOpsChaosExperiment
import com.squamed.core.resilops.domain.ResilOpsDrDrill
import com.squamed.core.resilops.domain.ResilOpsDrPlan
import com.squamed.core.resilops.domain.ResilOpsIncidentRunbook
import com.squamed.core.resilops.domain.ResilOpsLoadTestRun
import com.squamed.core.resilops.domain.ResilOpsRestoreTest
import com.squamed.core.resilops.domain.ResilOpsSloDefinition
import com.squamed.core.resilops.domain.ResilOpsSloMeasurement
import com.squamed.core.resilops.domain.ResilOpsStatusPageComponent
import com.squamed.core.resilops.domain.ResilOpsTenantIsolationTest
import com.squamed.core.resilops.repository.ResilOpsBackupRunRepository
import com.squamed.core.resilops.repository.ResilOpsBreachDrillRepository
import com.squamed.core.resilops.repository.ResilOpsChaosExperimentRepository
import com.squamed.core.resilops.repository.ResilOpsDrDrillRepository
import com.squamed.core.resilops.repository.ResilOpsDrPlanRepository
import com.squamed.core.resilops.repository.ResilOpsIncidentRunbookRepository
import com.squamed.core.resilops.repository.ResilOpsLoadTestRunRepository
import com.squamed.core.resilops.repository.ResilOpsRestoreTestRepository
import com.squamed.core.resilops.repository.ResilOpsSloDefinitionRepository
import com.squamed.core.resilops.repository.ResilOpsSloMeasurementRepository
import com.squamed.core.resilops.repository.ResilOpsStatusPageComponentRepository
import com.squamed.core.resilops.repository.ResilOpsTenantIsolationTestRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class ResilOpsService(
  private val backupRepository: ResilOpsBackupRunRepository,
  private val restoreTestRepository: ResilOpsRestoreTestRepository,
  private val drPlanRepository: ResilOpsDrPlanRepository,
  private val drDrillRepository: ResilOpsDrDrillRepository,
  private val chaosRepository: ResilOpsChaosExperimentRepository,
  private val loadTestRepository: ResilOpsLoadTestRunRepository,
  private val tenantTestRepository: ResilOpsTenantIsolationTestRepository,
  private val sloRepository: ResilOpsSloDefinitionRepository,
  private val sloMeasurementRepository: ResilOpsSloMeasurementRepository,
  private val runbookRepository: ResilOpsIncidentRunbookRepository,
  private val statusComponentRepository: ResilOpsStatusPageComponentRepository,
  private val breachDrillRepository: ResilOpsBreachDrillRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val BACKUP_TYPES = setOf("FULL", "INCREMENTAL")
    val BACKUP_STATUSES = setOf("COMPLETED", "FAILED")
    val RESTORE_STATUSES = setOf("PLANNED", "COMPLETED", "FAILED")
    val DR_PLAN_STATUSES = setOf("DRAFT", "APPROVED", "RETIRED")
    val DRILL_STATUSES = setOf("PLANNED", "COMPLETED", "FAILED")
    val CHAOS_STATUSES = setOf("PLANNED", "COMPLETED", "FAILED")
    val LOAD_STATUSES = setOf("PLANNED", "RUNNING", "PASSED", "FAILED")
    val TENANT_RESULTS = setOf("PASS", "FAIL")
    val SLO_STATUSES = setOf("ACTIVE", "INACTIVE")
    val MEASUREMENT_STATUSES = setOf("MEASURED", "BREACHED")
    val RUNBOOK_STATUSES = setOf("DRAFT", "APPROVED")
    val COMPONENT_STATUSES = setOf("OPERATIONAL", "DEGRADED", "OUTAGE")
    val BREACH_DRILL_STATUSES = setOf("PLANNED", "COMPLETED")
  }

  private fun norm(value: String?): String = value?.trim()?.uppercase().orEmpty()

  private fun clean(
    value: String?,
    max: Int,
  ): String? = value?.trim()?.take(max)?.ifEmpty { null }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "resilops",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  // --- Backups -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun backups(
    hospitalId: UUID,
    status: String? = null,
    backupType: String? = null,
  ): List<ResilOpsBackupDto> {
    val st = norm(status).ifEmpty { null }
    if (st != null) require(st in BACKUP_STATUSES) { "RESILOPS_BACKUP_STATUS_INVALID" }
    val type = norm(backupType).ifEmpty { null }
    if (type != null) require(type in BACKUP_TYPES) { "RESILOPS_BACKUP_TYPE_INVALID" }
    return backupRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.backupType == type }
      .map { ResilOpsBackupDto.from(it) }
  }

  @Transactional
  fun createBackup(
    hospitalId: UUID,
    req: ResilOpsBackupRequest,
  ): ResilOpsBackupDto {
    val ref = clean(req.backupRef, 160) ?: throw IllegalArgumentException("RESILOPS_BACKUP_REF_REQUIRED")
    val type = norm(req.backupType).ifEmpty { "FULL" }
    require(type in BACKUP_TYPES) { "RESILOPS_BACKUP_TYPE_INVALID" }
    val status = norm(req.status).ifEmpty { "COMPLETED" }
    require(status in BACKUP_STATUSES) { "RESILOPS_BACKUP_STATUS_INVALID" }
    require(req.sizeMb == null || req.sizeMb >= BigDecimal.ZERO) { "RESILOPS_BACKUP_SIZE_INVALID" }
    val saved =
      backupRepository.save(
        ResilOpsBackupRun(
          hospitalId = hospitalId,
          backupRef = ref,
          backupType = type,
          sizeMb = req.sizeMb,
          immutabilityUntil = req.immutabilityUntil,
          status = status,
          completedAt = req.completedAt ?: if (status == "COMPLETED") Instant.now() else null,
        ),
      )
    return ResilOpsBackupDto.from(saved)
  }

  @Transactional
  fun updateBackupStatus(
    id: UUID,
    hospitalId: UUID,
    req: ResilOpsBackupStatusRequest,
  ): ResilOpsBackupDto {
    val status = norm(req.status)
    require(status in BACKUP_STATUSES) { "RESILOPS_BACKUP_STATUS_INVALID" }
    val backup = backupRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RESILOPS_BACKUP_NOT_FOUND")
    backup.status = status
    if (req.completedAt != null) backup.completedAt = req.completedAt
    if (status == "COMPLETED" && backup.completedAt == null) backup.completedAt = Instant.now()
    return ResilOpsBackupDto.from(backupRepository.save(backup))
  }

  // --- Restore tests -------------------------------------------------------
  @Transactional(readOnly = true)
  fun restoreTests(
    hospitalId: UUID,
    status: String? = null,
  ): List<ResilOpsRestoreTestDto> {
    val st = norm(status).ifEmpty { null }
    if (st != null) require(st in RESTORE_STATUSES) { "RESILOPS_RESTORE_STATUS_INVALID" }
    return restoreTestRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ResilOpsRestoreTestDto.from(it) }
  }

  @Transactional
  fun createRestoreTest(
    hospitalId: UUID,
    req: ResilOpsRestoreTestRequest,
  ): ResilOpsRestoreTestDto {
    val status = norm(req.status).ifEmpty { "PLANNED" }
    require(status in RESTORE_STATUSES) { "RESILOPS_RESTORE_STATUS_INVALID" }
    val backupId = req.backupId
    if (backupId != null) {
      backupRepository.findByIdAndHospitalId(backupId, hospitalId) ?: throw IllegalArgumentException("RESILOPS_BACKUP_NOT_FOUND")
    }
    val saved =
      restoreTestRepository.save(
        ResilOpsRestoreTest(
          hospitalId = hospitalId,
          backupId = backupId,
          rpoMinutes = req.rpoMinutes,
          rtoMinutes = req.rtoMinutes,
          status = status,
          executedAt = req.executedAt ?: if (status != "PLANNED") Instant.now() else null,
          evidenceRef = clean(req.evidenceRef, 200),
        ),
      )
    if (status == "FAILED") publishRestoreFailed(saved)
    return ResilOpsRestoreTestDto.from(saved)
  }

  @Transactional
  fun updateRestoreStatus(
    id: UUID,
    hospitalId: UUID,
    req: ResilOpsRestoreStatusRequest,
  ): ResilOpsRestoreTestDto {
    val status = norm(req.status)
    require(status in RESTORE_STATUSES) { "RESILOPS_RESTORE_STATUS_INVALID" }
    val test = restoreTestRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RESILOPS_RESTORE_NOT_FOUND")
    test.status = status
    if (req.executedAt != null) test.executedAt = req.executedAt
    if (status != "PLANNED" && test.executedAt == null) test.executedAt = Instant.now()
    req.evidenceRef?.let { test.evidenceRef = clean(it, 200) }
    req.rpoMinutes?.let { test.rpoMinutes = it }
    req.rtoMinutes?.let { test.rtoMinutes = it }
    val saved = restoreTestRepository.save(test)
    if (status == "FAILED") publishRestoreFailed(saved)
    return ResilOpsRestoreTestDto.from(saved)
  }

  private fun publishRestoreFailed(test: ResilOpsRestoreTest) {
    publish(
      "resilops.restore_failed",
      "restore_test",
      test.id,
      test.hospitalId,
      mapOf("restoreTestId" to test.id, "backupId" to test.backupId, "evidenceRef" to test.evidenceRef),
    )
  }

  // --- DR plans ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun drPlans(
    hospitalId: UUID,
    status: String? = null,
  ): List<ResilOpsDrPlanDto> {
    val st = norm(status).ifEmpty { null }
    if (st != null) require(st in DR_PLAN_STATUSES) { "RESILOPS_DR_PLAN_STATUS_INVALID" }
    return drPlanRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ResilOpsDrPlanDto.from(it) }
  }

  @Transactional
  fun createDrPlan(
    hospitalId: UUID,
    req: ResilOpsDrPlanRequest,
  ): ResilOpsDrPlanDto {
    val name = clean(req.planName, 200) ?: throw IllegalArgumentException("RESILOPS_DR_PLAN_NAME_REQUIRED")
    val rpo = req.rpoMinutes ?: throw IllegalArgumentException("RESILOPS_RPO_REQUIRED")
    val rto = req.rtoMinutes ?: throw IllegalArgumentException("RESILOPS_RTO_REQUIRED")
    require(rpo >= 0 && rto >= 0) { "RESILOPS_DR_PLAN_TIMES_INVALID" }
    val status = norm(req.status).ifEmpty { "DRAFT" }
    require(status in DR_PLAN_STATUSES) { "RESILOPS_DR_PLAN_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      drPlanRepository.save(
        ResilOpsDrPlan(
          hospitalId = hospitalId,
          planName = name,
          region = clean(req.region, 80),
          rpoMinutes = rpo,
          rtoMinutes = rto,
          status = status,
          approvedBy = if (status == "APPROVED") req.approvedBy else null,
          approvedAt = if (status == "APPROVED") now else null,
        ),
      )
    return ResilOpsDrPlanDto.from(saved)
  }

  @Transactional
  fun updateDrPlanStatus(
    id: UUID,
    hospitalId: UUID,
    req: ResilOpsDrPlanStatusRequest,
  ): ResilOpsDrPlanDto {
    val status = norm(req.status)
    require(status in DR_PLAN_STATUSES) { "RESILOPS_DR_PLAN_STATUS_INVALID" }
    val plan = drPlanRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RESILOPS_DR_PLAN_NOT_FOUND")
    plan.status = status
    if (status == "APPROVED") {
      plan.approvedBy = req.approvedBy ?: plan.approvedBy
      plan.approvedAt = plan.approvedAt ?: Instant.now()
    } else {
      plan.approvedBy = null
      plan.approvedAt = null
    }
    return ResilOpsDrPlanDto.from(drPlanRepository.save(plan))
  }

  // --- DR drills -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun drDrills(
    hospitalId: UUID,
    status: String? = null,
  ): List<ResilOpsDrDrillDto> {
    val st = norm(status).ifEmpty { null }
    if (st != null) require(st in DRILL_STATUSES) { "RESILOPS_DRILL_STATUS_INVALID" }
    return drDrillRepository
      .findByHospitalIdOrderByDrillDateDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ResilOpsDrDrillDto.from(it) }
  }

  @Transactional
  fun createDrDrill(
    hospitalId: UUID,
    req: ResilOpsDrDrillRequest,
  ): ResilOpsDrDrillDto {
    val date = req.drillDate ?: throw IllegalArgumentException("RESILOPS_DRILL_DATE_REQUIRED")
    val status = norm(req.status).ifEmpty { "PLANNED" }
    require(status in DRILL_STATUSES) { "RESILOPS_DRILL_STATUS_INVALID" }
    val planId = req.drPlanId
    if (planId != null) {
      drPlanRepository.findByIdAndHospitalId(planId, hospitalId) ?: throw IllegalArgumentException("RESILOPS_DR_PLAN_NOT_FOUND")
    }
    val saved =
      drDrillRepository.save(
        ResilOpsDrDrill(
          hospitalId = hospitalId,
          drPlanId = planId,
          drillDate = date,
          status = status,
          result = clean(req.result, 200),
          evidenceRef = clean(req.evidenceRef, 200),
        ),
      )
    return ResilOpsDrDrillDto.from(saved)
  }

  @Transactional
  fun updateDrDrillStatus(
    id: UUID,
    hospitalId: UUID,
    req: ResilOpsDrillStatusRequest,
  ): ResilOpsDrDrillDto {
    val status = norm(req.status)
    require(status in DRILL_STATUSES) { "RESILOPS_DRILL_STATUS_INVALID" }
    val drill = drDrillRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RESILOPS_DRILL_NOT_FOUND")
    drill.status = status
    req.result?.let { drill.result = clean(it, 200) }
    req.evidenceRef?.let { drill.evidenceRef = clean(it, 200) }
    return ResilOpsDrDrillDto.from(drDrillRepository.save(drill))
  }

  // --- Chaos ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun chaosExperiments(
    hospitalId: UUID,
    status: String? = null,
  ): List<ResilOpsChaosDto> {
    val st = norm(status).ifEmpty { null }
    if (st != null) require(st in CHAOS_STATUSES) { "RESILOPS_CHAOS_STATUS_INVALID" }
    return chaosRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ResilOpsChaosDto.from(it) }
  }

  @Transactional
  fun createChaos(
    hospitalId: UUID,
    req: ResilOpsChaosRequest,
  ): ResilOpsChaosDto {
    val name = clean(req.experimentName, 200) ?: throw IllegalArgumentException("RESILOPS_CHAOS_NAME_REQUIRED")
    val target = clean(req.targetComponent, 160) ?: throw IllegalArgumentException("RESILOPS_CHAOS_TARGET_REQUIRED")
    val status = norm(req.status).ifEmpty { "PLANNED" }
    require(status in CHAOS_STATUSES) { "RESILOPS_CHAOS_STATUS_INVALID" }
    val saved =
      chaosRepository.save(
        ResilOpsChaosExperiment(
          hospitalId = hospitalId,
          experimentName = name,
          targetComponent = target,
          status = status,
          result = clean(req.result, 200),
          executedAt = req.executedAt ?: if (status != "PLANNED") Instant.now() else null,
        ),
      )
    return ResilOpsChaosDto.from(saved)
  }

  @Transactional
  fun updateChaosStatus(
    id: UUID,
    hospitalId: UUID,
    req: ResilOpsChaosStatusRequest,
  ): ResilOpsChaosDto {
    val status = norm(req.status)
    require(status in CHAOS_STATUSES) { "RESILOPS_CHAOS_STATUS_INVALID" }
    val exp = chaosRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RESILOPS_CHAOS_NOT_FOUND")
    exp.status = status
    req.result?.let { exp.result = clean(it, 200) }
    if (req.executedAt != null) exp.executedAt = req.executedAt
    if (status != "PLANNED" && exp.executedAt == null) exp.executedAt = Instant.now()
    return ResilOpsChaosDto.from(chaosRepository.save(exp))
  }

  // --- Load tests ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun loadTests(
    hospitalId: UUID,
    status: String? = null,
  ): List<ResilOpsLoadTestDto> {
    val st = norm(status).ifEmpty { null }
    if (st != null) require(st in LOAD_STATUSES) { "RESILOPS_LOAD_STATUS_INVALID" }
    return loadTestRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ResilOpsLoadTestDto.from(it) }
  }

  @Transactional
  fun createLoadTest(
    hospitalId: UUID,
    req: ResilOpsLoadTestRequest,
  ): ResilOpsLoadTestDto {
    val scenario = clean(req.scenario, 200) ?: throw IllegalArgumentException("RESILOPS_LOAD_SCENARIO_REQUIRED")
    val users = req.virtualUsers ?: throw IllegalArgumentException("RESILOPS_LOAD_USERS_REQUIRED")
    require(users > 0) { "RESILOPS_LOAD_USERS_INVALID" }
    require(req.p95Ms == null || req.p95Ms >= 0) { "RESILOPS_LOAD_P95_INVALID" }
    val status = norm(req.status).ifEmpty { "PLANNED" }
    require(status in LOAD_STATUSES) { "RESILOPS_LOAD_STATUS_INVALID" }
    val saved =
      loadTestRepository.save(
        ResilOpsLoadTestRun(
          hospitalId = hospitalId,
          scenario = scenario,
          virtualUsers = users,
          p95Ms = req.p95Ms,
          errorPct = req.errorPct,
          status = status,
          executedAt = req.executedAt ?: if (status != "PLANNED") Instant.now() else null,
        ),
      )
    return ResilOpsLoadTestDto.from(saved)
  }

  @Transactional
  fun updateLoadTestStatus(
    id: UUID,
    hospitalId: UUID,
    req: ResilOpsLoadTestStatusRequest,
  ): ResilOpsLoadTestDto {
    val status = norm(req.status)
    require(status in LOAD_STATUSES) { "RESILOPS_LOAD_STATUS_INVALID" }
    require(req.p95Ms == null || req.p95Ms >= 0) { "RESILOPS_LOAD_P95_INVALID" }
    val run = loadTestRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RESILOPS_LOAD_NOT_FOUND")
    run.status = status
    req.p95Ms?.let { run.p95Ms = it }
    req.errorPct?.let { run.errorPct = it }
    if (req.executedAt != null) run.executedAt = req.executedAt
    if (status != "PLANNED" && run.executedAt == null) run.executedAt = Instant.now()
    return ResilOpsLoadTestDto.from(loadTestRepository.save(run))
  }

  // --- Tenant isolation tests ----------------------------------------------
  @Transactional(readOnly = true)
  fun tenantTests(
    hospitalId: UUID,
    result: String? = null,
  ): List<ResilOpsTenantTestDto> {
    val res = norm(result).ifEmpty { null }
    if (res != null) require(res in TENANT_RESULTS) { "RESILOPS_TENANT_RESULT_INVALID" }
    return tenantTestRepository
      .findByHospitalIdOrderByExecutedAtDesc(hospitalId)
      .filter { res == null || it.result == res }
      .map { ResilOpsTenantTestDto.from(it) }
  }

  @Transactional
  fun createTenantTest(
    hospitalId: UUID,
    req: ResilOpsTenantTestRequest,
  ): ResilOpsTenantTestDto {
    val name = clean(req.testName, 200) ?: throw IllegalArgumentException("RESILOPS_TENANT_TEST_NAME_REQUIRED")
    val result = norm(req.result).ifEmpty { "PASS" }
    require(result in TENANT_RESULTS) { "RESILOPS_TENANT_RESULT_INVALID" }
    val saved =
      tenantTestRepository.save(
        ResilOpsTenantIsolationTest(
          hospitalId = hospitalId,
          testName = name,
          result = result,
          details = clean(req.details, 4000),
          executedAt = req.executedAt ?: Instant.now(),
        ),
      )
    return ResilOpsTenantTestDto.from(saved)
  }

  // --- SLOs ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun slos(
    hospitalId: UUID,
    status: String? = null,
  ): List<ResilOpsSloDto> {
    val st = norm(status).ifEmpty { null }
    if (st != null) require(st in SLO_STATUSES) { "RESILOPS_SLO_STATUS_INVALID" }
    return sloRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ResilOpsSloDto.from(it) }
  }

  @Transactional
  fun createSlo(
    hospitalId: UUID,
    req: ResilOpsSloRequest,
  ): ResilOpsSloDto {
    val code = clean(req.sloCode, 80) ?: throw IllegalArgumentException("RESILOPS_SLO_CODE_REQUIRED")
    val name = clean(req.name, 200) ?: throw IllegalArgumentException("RESILOPS_SLO_NAME_REQUIRED")
    val target = req.targetPct ?: throw IllegalArgumentException("RESILOPS_SLO_TARGET_REQUIRED")
    require(target > BigDecimal.ZERO && target <= BigDecimal("100")) { "RESILOPS_SLO_TARGET_INVALID" }
    val window = req.windowDays ?: throw IllegalArgumentException("RESILOPS_SLO_WINDOW_REQUIRED")
    require(window > 0) { "RESILOPS_SLO_WINDOW_INVALID" }
    val status = norm(req.status).ifEmpty { "ACTIVE" }
    require(status in SLO_STATUSES) { "RESILOPS_SLO_STATUS_INVALID" }
    val saved =
      sloRepository.save(
        ResilOpsSloDefinition(
          hospitalId = hospitalId,
          sloCode = code,
          name = name,
          targetPct = target,
          windowDays = window,
          status = status,
        ),
      )
    return ResilOpsSloDto.from(saved)
  }

  @Transactional
  fun updateSloStatus(
    id: UUID,
    hospitalId: UUID,
    req: ResilOpsSloStatusRequest,
  ): ResilOpsSloDto {
    val status = norm(req.status)
    require(status in SLO_STATUSES) { "RESILOPS_SLO_STATUS_INVALID" }
    val slo = sloRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RESILOPS_SLO_NOT_FOUND")
    slo.status = status
    return ResilOpsSloDto.from(sloRepository.save(slo))
  }

  @Transactional(readOnly = true)
  fun sloMeasurements(
    hospitalId: UUID,
    status: String? = null,
    sloId: UUID? = null,
  ): List<ResilOpsSloMeasurementDto> {
    val st = norm(status).ifEmpty { null }
    if (st != null) require(st in MEASUREMENT_STATUSES) { "RESILOPS_MEASUREMENT_STATUS_INVALID" }
    return sloMeasurementRepository
      .findByHospitalIdOrderByMeasuredAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { sloId == null || it.sloId == sloId }
      .map { ResilOpsSloMeasurementDto.from(it) }
  }

  @Transactional
  fun createSloMeasurement(
    hospitalId: UUID,
    req: ResilOpsSloMeasurementRequest,
  ): ResilOpsSloMeasurementDto {
    val period = clean(req.period, 40) ?: throw IllegalArgumentException("RESILOPS_MEASUREMENT_PERIOD_REQUIRED")
    val actual = req.actualPct ?: throw IllegalArgumentException("RESILOPS_MEASUREMENT_ACTUAL_REQUIRED")
    require(actual >= BigDecimal.ZERO && actual <= BigDecimal("100")) { "RESILOPS_MEASUREMENT_ACTUAL_INVALID" }
    val sloId = req.sloId
    val slo =
      if (sloId != null) {
        sloRepository.findByIdAndHospitalId(sloId, hospitalId) ?: throw IllegalArgumentException("RESILOPS_SLO_NOT_FOUND")
      } else {
        null
      }
    val explicit = norm(req.status).ifEmpty { null }
    if (explicit != null) require(explicit in MEASUREMENT_STATUSES) { "RESILOPS_MEASUREMENT_STATUS_INVALID" }
    val derived = if (slo != null && actual < slo.targetPct) "BREACHED" else "MEASURED"
    val status = explicit ?: derived
    val saved =
      sloMeasurementRepository.save(
        ResilOpsSloMeasurement(
          hospitalId = hospitalId,
          sloId = sloId,
          period = period,
          actualPct = actual,
          errorBudgetRemainingPct = req.errorBudgetRemainingPct,
          status = status,
          measuredAt = req.measuredAt ?: Instant.now(),
        ),
      )
    if (status == "BREACHED") publishSloBreached(saved, slo)
    return ResilOpsSloMeasurementDto.from(saved)
  }

  private fun publishSloBreached(
    measurement: ResilOpsSloMeasurement,
    slo: ResilOpsSloDefinition?,
  ) {
    publish(
      "resilops.slo_breached",
      "slo_measurement",
      measurement.id,
      measurement.hospitalId,
      mapOf(
        "measurementId" to measurement.id,
        "sloId" to measurement.sloId,
        "sloCode" to slo?.sloCode,
        "period" to measurement.period,
        "actualPct" to measurement.actualPct,
        "targetPct" to slo?.targetPct,
      ),
    )
  }

  // --- Runbooks ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun runbooks(
    hospitalId: UUID,
    status: String? = null,
  ): List<ResilOpsRunbookDto> {
    val st = norm(status).ifEmpty { null }
    if (st != null) require(st in RUNBOOK_STATUSES) { "RESILOPS_RUNBOOK_STATUS_INVALID" }
    return runbookRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ResilOpsRunbookDto.from(it) }
  }

  @Transactional
  fun createRunbook(
    hospitalId: UUID,
    req: ResilOpsRunbookRequest,
  ): ResilOpsRunbookDto {
    val code = clean(req.runbookCode, 80) ?: throw IllegalArgumentException("RESILOPS_RUNBOOK_CODE_REQUIRED")
    val title = clean(req.title, 200) ?: throw IllegalArgumentException("RESILOPS_RUNBOOK_TITLE_REQUIRED")
    val status = norm(req.status).ifEmpty { "DRAFT" }
    require(status in RUNBOOK_STATUSES) { "RESILOPS_RUNBOOK_STATUS_INVALID" }
    val saved =
      runbookRepository.save(
        ResilOpsIncidentRunbook(
          hospitalId = hospitalId,
          runbookCode = code,
          title = title,
          steps = clean(req.steps, 8000),
          status = status,
          approvedBy = if (status == "APPROVED") req.approvedBy else null,
          approvedAt = if (status == "APPROVED") Instant.now() else null,
        ),
      )
    return ResilOpsRunbookDto.from(saved)
  }

  @Transactional
  fun updateRunbookStatus(
    id: UUID,
    hospitalId: UUID,
    req: ResilOpsRunbookStatusRequest,
  ): ResilOpsRunbookDto {
    val status = norm(req.status)
    require(status in RUNBOOK_STATUSES) { "RESILOPS_RUNBOOK_STATUS_INVALID" }
    val runbook = runbookRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RESILOPS_RUNBOOK_NOT_FOUND")
    runbook.status = status
    if (status == "APPROVED") {
      runbook.approvedBy = req.approvedBy ?: runbook.approvedBy
      runbook.approvedAt = runbook.approvedAt ?: Instant.now()
    } else {
      runbook.approvedBy = null
      runbook.approvedAt = null
    }
    return ResilOpsRunbookDto.from(runbookRepository.save(runbook))
  }

  // --- Status page components ---------------------------------------------
  @Transactional(readOnly = true)
  fun statusComponents(
    hospitalId: UUID,
    status: String? = null,
  ): List<ResilOpsStatusComponentDto> {
    val st = norm(status).ifEmpty { null }
    if (st != null) require(st in COMPONENT_STATUSES) { "RESILOPS_COMPONENT_STATUS_INVALID" }
    return statusComponentRepository
      .findByHospitalIdOrderByComponentNameAsc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ResilOpsStatusComponentDto.from(it) }
  }

  @Transactional
  fun createStatusComponent(
    hospitalId: UUID,
    req: ResilOpsStatusComponentRequest,
  ): ResilOpsStatusComponentDto {
    val name = clean(req.componentName, 160) ?: throw IllegalArgumentException("RESILOPS_COMPONENT_NAME_REQUIRED")
    val status = norm(req.status).ifEmpty { "OPERATIONAL" }
    require(status in COMPONENT_STATUSES) { "RESILOPS_COMPONENT_STATUS_INVALID" }
    val saved =
      statusComponentRepository.save(
        ResilOpsStatusPageComponent(
          hospitalId = hospitalId,
          componentName = name,
          status = status,
        ),
      )
    if (status == "OUTAGE") publishStatusOutage(saved)
    return ResilOpsStatusComponentDto.from(saved)
  }

  @Transactional
  fun updateStatusComponentStatus(
    id: UUID,
    hospitalId: UUID,
    req: ResilOpsStatusComponentStatusRequest,
  ): ResilOpsStatusComponentDto {
    val status = norm(req.status)
    require(status in COMPONENT_STATUSES) { "RESILOPS_COMPONENT_STATUS_INVALID" }
    val component = statusComponentRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RESILOPS_COMPONENT_NOT_FOUND")
    val wasOutage = component.status == "OUTAGE"
    component.status = status
    val saved = statusComponentRepository.save(component)
    if (status == "OUTAGE" && !wasOutage) publishStatusOutage(saved)
    return ResilOpsStatusComponentDto.from(saved)
  }

  private fun publishStatusOutage(component: ResilOpsStatusPageComponent) {
    publish(
      "resilops.status_outage",
      "status_page_component",
      component.id,
      component.hospitalId,
      mapOf("componentId" to component.id, "componentName" to component.componentName, "status" to component.status),
    )
  }

  // --- Breach drills -------------------------------------------------------
  @Transactional(readOnly = true)
  fun breachDrills(
    hospitalId: UUID,
    status: String? = null,
  ): List<ResilOpsBreachDrillDto> {
    val st = norm(status).ifEmpty { null }
    if (st != null) require(st in BREACH_DRILL_STATUSES) { "RESILOPS_BREACH_DRILL_STATUS_INVALID" }
    return breachDrillRepository
      .findByHospitalIdOrderByDrillDateDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ResilOpsBreachDrillDto.from(it) }
  }

  @Transactional
  fun createBreachDrill(
    hospitalId: UUID,
    req: ResilOpsBreachDrillRequest,
  ): ResilOpsBreachDrillDto {
    val date = req.drillDate ?: throw IllegalArgumentException("RESILOPS_BREACH_DRILL_DATE_REQUIRED")
    val status = norm(req.status).ifEmpty { "PLANNED" }
    require(status in BREACH_DRILL_STATUSES) { "RESILOPS_BREACH_DRILL_STATUS_INVALID" }
    val saved =
      breachDrillRepository.save(
        ResilOpsBreachDrill(
          hospitalId = hospitalId,
          drillDate = date,
          authority = clean(req.authority, 120),
          status = status,
          evidenceRef = clean(req.evidenceRef, 200),
          executedAt = req.executedAt ?: if (status == "COMPLETED") Instant.now() else null,
        ),
      )
    return ResilOpsBreachDrillDto.from(saved)
  }

  @Transactional
  fun updateBreachDrillStatus(
    id: UUID,
    hospitalId: UUID,
    req: ResilOpsBreachDrillStatusRequest,
  ): ResilOpsBreachDrillDto {
    val status = norm(req.status)
    require(status in BREACH_DRILL_STATUSES) { "RESILOPS_BREACH_DRILL_STATUS_INVALID" }
    val drill = breachDrillRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RESILOPS_BREACH_DRILL_NOT_FOUND")
    drill.status = status
    req.evidenceRef?.let { drill.evidenceRef = clean(it, 200) }
    if (req.executedAt != null) drill.executedAt = req.executedAt
    if (status == "COMPLETED" && drill.executedAt == null) drill.executedAt = Instant.now()
    return ResilOpsBreachDrillDto.from(breachDrillRepository.save(drill))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val backups = backupRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val restores = restoreTestRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val drPlans = drPlanRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val drills = drDrillRepository.findByHospitalIdOrderByDrillDateDesc(hospitalId)
    val chaos = chaosRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val loadTests = loadTestRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val tenantTests = tenantTestRepository.findByHospitalIdOrderByExecutedAtDesc(hospitalId)
    val slos = sloRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val measurements = sloMeasurementRepository.findByHospitalIdOrderByMeasuredAtDesc(hospitalId)
    val runbooks = runbookRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val components = statusComponentRepository.findByHospitalIdOrderByComponentNameAsc(hospitalId)
    val breachDrills = breachDrillRepository.findByHospitalIdOrderByDrillDateDesc(hospitalId)
    return mapOf(
      "completedBackups" to backups.count { it.status == "COMPLETED" },
      "failedBackups" to backups.count { it.status == "FAILED" },
      "failedRestores" to restores.count { it.status == "FAILED" },
      "approvedDrPlans" to drPlans.count { it.status == "APPROVED" },
      "completedDrDrills" to drills.count { it.status == "COMPLETED" },
      "chaosFailures" to chaos.count { it.status == "FAILED" },
      "passedLoadTests" to loadTests.count { it.status == "PASSED" },
      "tenantTestFailures" to tenantTests.count { it.result == "FAIL" },
      "activeSlos" to slos.count { it.status == "ACTIVE" },
      "sloBreaches" to measurements.count { it.status == "BREACHED" },
      "approvedRunbooks" to runbooks.count { it.status == "APPROVED" },
      "componentOutages" to components.count { it.status == "OUTAGE" },
      "completedBreachDrills" to breachDrills.count { it.status == "COMPLETED" },
    )
  }
}
