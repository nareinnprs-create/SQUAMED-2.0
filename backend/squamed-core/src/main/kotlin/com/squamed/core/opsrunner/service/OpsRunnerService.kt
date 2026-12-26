package com.squamed.core.opsrunner.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.opsrunner.api.OpsRunnerCallbackDto
import com.squamed.core.opsrunner.api.OpsRunnerCallbackRequest
import com.squamed.core.opsrunner.api.OpsRunnerEvidenceDto
import com.squamed.core.opsrunner.api.OpsRunnerEvidenceRequest
import com.squamed.core.opsrunner.api.OpsRunnerJobDto
import com.squamed.core.opsrunner.api.OpsRunnerJobRequest
import com.squamed.core.opsrunner.api.OpsRunnerScheduleDto
import com.squamed.core.opsrunner.api.OpsRunnerScheduleRequest
import com.squamed.core.opsrunner.api.OpsRunnerStatusRequest
import com.squamed.core.opsrunner.api.OpsRunnerStepDto
import com.squamed.core.opsrunner.api.OpsRunnerStepRequest
import com.squamed.core.opsrunner.api.OpsRunnerTargetDto
import com.squamed.core.opsrunner.api.OpsRunnerTargetRequest
import com.squamed.core.opsrunner.domain.OpsRunnerCallback
import com.squamed.core.opsrunner.domain.OpsRunnerEvidence
import com.squamed.core.opsrunner.domain.OpsRunnerJob
import com.squamed.core.opsrunner.domain.OpsRunnerSchedule
import com.squamed.core.opsrunner.domain.OpsRunnerStep
import com.squamed.core.opsrunner.domain.OpsRunnerTarget
import com.squamed.core.opsrunner.repository.OpsRunnerCallbackRepository
import com.squamed.core.opsrunner.repository.OpsRunnerEvidenceRepository
import com.squamed.core.opsrunner.repository.OpsRunnerJobRepository
import com.squamed.core.opsrunner.repository.OpsRunnerScheduleRepository
import com.squamed.core.opsrunner.repository.OpsRunnerStepRepository
import com.squamed.core.opsrunner.repository.OpsRunnerTargetRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Service
class OpsRunnerService(
  private val targetRepository: OpsRunnerTargetRepository,
  private val jobRepository: OpsRunnerJobRepository,
  private val stepRepository: OpsRunnerStepRepository,
  private val callbackRepository: OpsRunnerCallbackRepository,
  private val scheduleRepository: OpsRunnerScheduleRepository,
  private val evidenceRepository: OpsRunnerEvidenceRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val TARGET_TYPES = setOf("BACKUP", "DR", "CHAOS", "SIEM", "SOC", "WAF", "PAM", "VAPT")
    val TARGET_STATUSES = setOf("ACTIVE", "INACTIVE")
    val JOB_STATUSES = setOf("QUEUED", "RUNNING", "COMPLETED", "FAILED", "CANCELLED")
    val STEP_STATUSES = setOf("PENDING", "RUNNING", "COMPLETED", "FAILED", "SKIPPED")
    val CALLBACK_STATUSES = setOf("RECEIVED", "PROCESSED", "FAILED")
    val SCHEDULE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val EVIDENCE_STATUSES = setOf("ATTACHED", "VERIFIED")
    private val DEFAULT_STEP_NAMES = listOf("PRECHECK", "EXECUTE", "VERIFY")
    private val HTTP_TIMEOUT = Duration.ofSeconds(5)
    private val httpClient: HttpClient = HttpClient.newBuilder().connectTimeout(HTTP_TIMEOUT).build()
  }

  // --- Targets -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun targets(
    hospitalId: UUID,
    status: String?,
    targetType: String?,
  ): List<OpsRunnerTargetDto> {
    val st = normalize(status)
    if (st != null) require(st in TARGET_STATUSES) { "OPSRUNNER_TARGET_STATUS_INVALID" }
    val type = normalize(targetType)
    if (type != null) require(type in TARGET_TYPES) { "OPSRUNNER_TARGET_TYPE_INVALID" }
    return targetRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.targetType == type }
      .map { OpsRunnerTargetDto.from(it) }
  }

  @Transactional
  fun createTarget(
    hospitalId: UUID,
    req: OpsRunnerTargetRequest,
  ): OpsRunnerTargetDto {
    val code = req.targetCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "OPSRUNNER_TARGET_CODE_INVALID" }
    require(!targetRepository.existsByHospitalIdAndTargetCode(hospitalId, code)) { "OPSRUNNER_TARGET_CODE_DUPLICATE" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "OPSRUNNER_TARGET_NAME_INVALID" }
    val type = normalize(req.targetType).orEmpty()
    require(type in TARGET_TYPES) { "OPSRUNNER_TARGET_TYPE_INVALID" }
    val endpoint =
      req.endpointUrl
        ?.trim()
        ?.take(400)
        ?.ifEmpty { null }
    if (endpoint != null) {
      val uri = runCatching { URI(endpoint) }.getOrNull()
      require(uri != null && (uri.scheme == "http" || uri.scheme == "https") && !uri.host.isNullOrBlank()) {
        "OPSRUNNER_TARGET_ENDPOINT_INVALID"
      }
    }
    val saved =
      targetRepository.save(
        OpsRunnerTarget(
          hospitalId = hospitalId,
          targetCode = code,
          name = name,
          targetType = type,
          endpointUrl = endpoint,
          authRef =
            req.authRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = "ACTIVE",
        ),
      )
    return OpsRunnerTargetDto.from(saved)
  }

  @Transactional
  fun updateTargetStatus(
    id: UUID,
    hospitalId: UUID,
    req: OpsRunnerStatusRequest,
  ): OpsRunnerTargetDto {
    val status = normalize(req.status).orEmpty()
    require(status in TARGET_STATUSES) { "OPSRUNNER_TARGET_STATUS_INVALID" }
    val target =
      targetRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OPSRUNNER_TARGET_NOT_FOUND")
    target.status = status
    return OpsRunnerTargetDto.from(targetRepository.save(target))
  }

  // --- Jobs ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun jobs(
    hospitalId: UUID,
    status: String?,
    jobType: String?,
  ): List<OpsRunnerJobDto> {
    val st = normalize(status)
    if (st != null) require(st in JOB_STATUSES) { "OPSRUNNER_JOB_STATUS_INVALID" }
    val type = normalize(jobType)
    return jobRepository
      .findByHospitalIdOrderByRequestedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.jobType == type }
      .map { OpsRunnerJobDto.from(it) }
  }

  @Transactional
  fun createJob(
    hospitalId: UUID,
    req: OpsRunnerJobRequest,
  ): OpsRunnerJobDto {
    val code = req.jobCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "OPSRUNNER_JOB_CODE_INVALID" }
    val name = req.jobName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "OPSRUNNER_JOB_NAME_INVALID" }
    val type = normalize(req.jobType).orEmpty()
    require(type.isNotEmpty() && type.length <= 40) { "OPSRUNNER_JOB_TYPE_INVALID" }
    req.targetId?.let {
      targetRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("OPSRUNNER_TARGET_NOT_FOUND")
    }
    val saved =
      jobRepository.save(
        OpsRunnerJob(
          hospitalId = hospitalId,
          jobCode = code,
          jobName = name,
          targetId = req.targetId,
          jobType = type,
          payloadJson =
            req.payloadJson
              ?.trim()
              ?.take(8000)
              ?.ifEmpty { null },
          status = "QUEUED",
          requestedBy = req.requestedBy,
          requestedAt = Instant.now(),
        ),
      )
    return OpsRunnerJobDto.from(saved)
  }

  @Transactional
  fun updateJobStatus(
    id: UUID,
    hospitalId: UUID,
    req: OpsRunnerStatusRequest,
  ): OpsRunnerJobDto {
    val status = normalize(req.status).orEmpty()
    require(status in JOB_STATUSES) { "OPSRUNNER_JOB_STATUS_INVALID" }
    val job =
      jobRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OPSRUNNER_JOB_NOT_FOUND")
    val now = Instant.now()
    val target = job.targetId?.let { targetRepository.findByIdAndHospitalId(it, hospitalId) }
    var failedByHttp: String? = null

    when (status) {
      "RUNNING" -> {
        if (job.startedAt == null) job.startedAt = now
        job.completedAt = null
        val steps = ensureSteps(job, hospitalId)
        steps.forEachIndexed { index, step ->
          when {
            index == 0 -> {
              completeStep(step, "dry-run precheck ok for ${job.jobType}", now)
            }

            index == 1 -> {
              step.status = "RUNNING"
              step.startedAt = step.startedAt ?: now
              step.completedAt = null
            }

            else -> {
              step.status = "PENDING"
            }
          }
        }
        failedByHttp = executeHttpIfEnabled(job, target, steps.getOrNull(1), now)
        if (failedByHttp != null) {
          job.status = "FAILED"
          job.completedAt = now
          markFailedSteps(steps, failedByHttp, now)
          emitJobEvent("opsrunner.job_failed", job, failedByHttp)
          return OpsRunnerJobDto.from(jobRepository.save(job))
        }
        job.status = "RUNNING"
      }

      "COMPLETED" -> {
        if (job.startedAt == null) job.startedAt = now
        job.completedAt = now
        val steps = ensureSteps(job, hospitalId)
        steps.forEachIndexed { index, step ->
          if (index == 1) {
            step.status = "RUNNING"
            step.startedAt = step.startedAt ?: now
            step.completedAt = null
          } else {
            completeStep(step, "dry-run step ${step.stepName.lowercase()} ok for ${job.jobType}", now)
          }
        }
        failedByHttp = executeHttpIfEnabled(job, target, steps.getOrNull(1), now)
        if (failedByHttp != null) {
          job.status = "FAILED"
          markFailedSteps(steps, failedByHttp, now)
          emitJobEvent("opsrunner.job_failed", job, failedByHttp)
          return OpsRunnerJobDto.from(jobRepository.save(job))
        }
        steps.forEachIndexed { index, step ->
          completeStep(
            step,
            if (index ==
              1
            ) {
              step.output ?: "dry-run execute ok for ${job.jobType}"
            } else {
              step.output ?: "dry-run ${step.stepName.lowercase()} ok for ${job.jobType}"
            },
            now,
          )
        }
        job.status = "COMPLETED"
        emitJobEvent("opsrunner.job_completed", job, null)
      }

      "FAILED" -> {
        if (job.startedAt == null) job.startedAt = now
        job.completedAt = now
        val steps = ensureSteps(job, hospitalId)
        markFailedSteps(steps, "job marked failed", now)
        job.status = "FAILED"
        emitJobEvent("opsrunner.job_failed", job, "job marked failed")
      }

      "CANCELLED" -> {
        job.completedAt = now
        val steps = ensureSteps(job, hospitalId)
        steps.forEach {
          if (it.status == "PENDING" || it.status == "RUNNING") {
            it.status = "SKIPPED"
            it.completedAt = now
            if (it.output == null) it.output = "job cancelled"
          }
        }
        job.status = "CANCELLED"
      }

      else -> {
        job.status = "QUEUED"
        job.startedAt = null
        job.completedAt = null
      }
    }
    return OpsRunnerJobDto.from(jobRepository.save(job))
  }

  private fun ensureSteps(
    job: OpsRunnerJob,
    hospitalId: UUID,
  ): List<OpsRunnerStep> {
    val jobId = job.id ?: throw IllegalStateException("OPSRUNNER_JOB_ID_MISSING")
    val existing = stepRepository.findByHospitalIdAndJobIdOrderByStepOrderAsc(hospitalId, jobId)
    if (existing.isNotEmpty()) return existing
    return DEFAULT_STEP_NAMES.mapIndexed { index, name ->
      stepRepository.save(
        OpsRunnerStep(
          hospitalId = hospitalId,
          jobId = jobId,
          stepOrder = index + 1,
          stepName = name,
          status = "PENDING",
        ),
      )
    }
  }

  private fun completeStep(
    step: OpsRunnerStep,
    output: String,
    now: Instant,
  ) {
    step.status = "COMPLETED"
    step.startedAt = step.startedAt ?: now
    step.completedAt = now
    step.output = output
    stepRepository.save(step)
  }

  private fun markFailedSteps(
    steps: List<OpsRunnerStep>,
    reason: String,
    now: Instant,
  ) {
    steps.forEach {
      if (it.status == "RUNNING" || it.status == "PENDING") {
        it.status = "FAILED"
        it.startedAt = it.startedAt ?: now
        it.completedAt = now
        it.output = reason.take(2000)
        stepRepository.save(it)
      }
    }
  }

  private fun executeHttpIfEnabled(
    job: OpsRunnerJob,
    target: OpsRunnerTarget?,
    executeStep: OpsRunnerStep?,
    now: Instant,
  ): String? {
    val endpoint = target?.endpointUrl?.takeIf { it.isNotBlank() } ?: return null
    if (!System.getenv("SQUAMED_OPS_HTTP_ENABLED").equals("true", ignoreCase = true)) return null
    val body = job.payloadJson?.takeIf { it.isNotBlank() } ?: """{"jobCode":"${job.jobCode}","jobType":"${job.jobType}"}"""
    return try {
      val request =
        HttpRequest
          .newBuilder()
          .uri(URI(endpoint))
          .timeout(HTTP_TIMEOUT)
          .header("Content-Type", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(body))
          .build()
      val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
      val summary = "http ${response.statusCode()} ${response.body().take(1000)}"
      executeStep?.let {
        it.status = "COMPLETED"
        it.startedAt = it.startedAt ?: now
        it.completedAt = now
        it.output = summary
        stepRepository.save(it)
      }
      if (response.statusCode() >= 400) "opsrunner http error: $summary" else null
    } catch (e: Exception) {
      "opsrunner http call failed: ${e.message ?: e.javaClass.simpleName}"
    }
  }

  private fun emitJobEvent(
    eventType: String,
    job: OpsRunnerJob,
    error: String?,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "opsrunner",
        entityType = "runner_job",
        entityId = job.id,
        hospitalId = job.hospitalId,
        payload =
          mapOf(
            "jobId" to job.id,
            "jobCode" to job.jobCode,
            "jobType" to job.jobType,
            "targetId" to job.targetId,
            "status" to job.status,
            "error" to error,
            "location" to "OPERATIONS_RUNNER",
          ),
      ),
    )
  }

  // --- Steps ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun steps(
    hospitalId: UUID,
    jobId: UUID?,
    status: String?,
  ): List<OpsRunnerStepDto> {
    val st = normalize(status)
    if (st != null) require(st in STEP_STATUSES) { "OPSRUNNER_STEP_STATUS_INVALID" }
    return stepRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { jobId == null || it.jobId == jobId }
      .filter { st == null || it.status == st }
      .map { OpsRunnerStepDto.from(it) }
  }

  @Transactional
  fun createStep(
    hospitalId: UUID,
    req: OpsRunnerStepRequest,
  ): OpsRunnerStepDto {
    val order = req.stepOrder ?: throw IllegalArgumentException("OPSRUNNER_STEP_ORDER_REQUIRED")
    require(order > 0) { "OPSRUNNER_STEP_ORDER_INVALID" }
    val name = req.stepName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "OPSRUNNER_STEP_NAME_INVALID" }
    req.jobId?.let {
      jobRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("OPSRUNNER_JOB_NOT_FOUND")
    }
    val saved =
      stepRepository.save(
        OpsRunnerStep(
          hospitalId = hospitalId,
          jobId = req.jobId,
          stepOrder = order,
          stepName = name,
          status = "PENDING",
          output =
            req.output
              ?.trim()
              ?.take(2000)
              ?.ifEmpty { null },
        ),
      )
    return OpsRunnerStepDto.from(saved)
  }

  @Transactional
  fun updateStepStatus(
    id: UUID,
    hospitalId: UUID,
    req: OpsRunnerStatusRequest,
  ): OpsRunnerStepDto {
    val status = normalize(req.status).orEmpty()
    require(status in STEP_STATUSES) { "OPSRUNNER_STEP_STATUS_INVALID" }
    val step =
      stepRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OPSRUNNER_STEP_NOT_FOUND")
    val now = Instant.now()
    step.status = status
    if (status == "RUNNING" || status == "COMPLETED" || status == "FAILED") step.startedAt = step.startedAt ?: now
    if (status == "COMPLETED" || status == "FAILED" || status == "SKIPPED") {
      step.completedAt = now
      if (step.output == null) step.output = "step marked ${status.lowercase()}"
    } else {
      step.completedAt = null
    }
    return OpsRunnerStepDto.from(stepRepository.save(step))
  }

  // --- Callbacks -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun callbacks(
    hospitalId: UUID,
    jobId: UUID?,
    status: String?,
  ): List<OpsRunnerCallbackDto> {
    val st = normalize(status)
    if (st != null) require(st in CALLBACK_STATUSES) { "OPSRUNNER_CALLBACK_STATUS_INVALID" }
    return callbackRepository
      .findByHospitalIdOrderByReceivedAtDesc(hospitalId)
      .filter { jobId == null || it.jobId == jobId }
      .filter { st == null || it.status == st }
      .map { OpsRunnerCallbackDto.from(it) }
  }

  @Transactional
  fun createCallback(
    hospitalId: UUID,
    req: OpsRunnerCallbackRequest,
  ): OpsRunnerCallbackDto {
    req.jobId?.let {
      jobRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("OPSRUNNER_JOB_NOT_FOUND")
    }
    val saved =
      callbackRepository.save(
        OpsRunnerCallback(
          hospitalId = hospitalId,
          jobId = req.jobId,
          callbackRef =
            req.callbackRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          payload =
            req.payload
              ?.trim()
              ?.take(8000)
              ?.ifEmpty { null },
          status = "RECEIVED",
          receivedAt = Instant.now(),
        ),
      )
    return OpsRunnerCallbackDto.from(saved)
  }

  // --- Schedules -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun schedules(
    hospitalId: UUID,
    status: String?,
  ): List<OpsRunnerScheduleDto> {
    val st = normalize(status)
    if (st != null) require(st in SCHEDULE_STATUSES) { "OPSRUNNER_SCHEDULE_STATUS_INVALID" }
    return scheduleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { OpsRunnerScheduleDto.from(it) }
  }

  @Transactional
  fun createSchedule(
    hospitalId: UUID,
    req: OpsRunnerScheduleRequest,
  ): OpsRunnerScheduleDto {
    val jobCode = req.jobCode?.trim().orEmpty()
    require(jobCode.isNotEmpty() && jobCode.length <= 60) { "OPSRUNNER_SCHEDULE_JOB_CODE_INVALID" }
    val saved =
      scheduleRepository.save(
        OpsRunnerSchedule(
          hospitalId = hospitalId,
          jobCode = jobCode,
          cronExpr =
            req.cronExpr
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = "ACTIVE",
        ),
      )
    return OpsRunnerScheduleDto.from(saved)
  }

  @Transactional
  fun updateScheduleStatus(
    id: UUID,
    hospitalId: UUID,
    req: OpsRunnerStatusRequest,
  ): OpsRunnerScheduleDto {
    val status = normalize(req.status).orEmpty()
    require(status in SCHEDULE_STATUSES) { "OPSRUNNER_SCHEDULE_STATUS_INVALID" }
    val schedule =
      scheduleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OPSRUNNER_SCHEDULE_NOT_FOUND")
    schedule.status = status
    return OpsRunnerScheduleDto.from(scheduleRepository.save(schedule))
  }

  // --- Evidence ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun evidence(
    hospitalId: UUID,
    jobId: UUID?,
    status: String?,
  ): List<OpsRunnerEvidenceDto> {
    val st = normalize(status)
    if (st != null) require(st in EVIDENCE_STATUSES) { "OPSRUNNER_EVIDENCE_STATUS_INVALID" }
    return evidenceRepository
      .findByHospitalIdOrderByAttachedAtDesc(hospitalId)
      .filter { jobId == null || it.jobId == jobId }
      .filter { st == null || it.status == st }
      .map { OpsRunnerEvidenceDto.from(it) }
  }

  @Transactional
  fun createEvidence(
    hospitalId: UUID,
    req: OpsRunnerEvidenceRequest,
  ): OpsRunnerEvidenceDto {
    val type = normalize(req.evidenceType).orEmpty()
    require(type.isNotEmpty() && type.length <= 60) { "OPSRUNNER_EVIDENCE_TYPE_INVALID" }
    req.jobId?.let {
      jobRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("OPSRUNNER_JOB_NOT_FOUND")
    }
    val saved =
      evidenceRepository.save(
        OpsRunnerEvidence(
          hospitalId = hospitalId,
          jobId = req.jobId,
          evidenceType = type,
          evidenceRef =
            req.evidenceRef
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = "ATTACHED",
          attachedAt = Instant.now(),
        ),
      )
    return OpsRunnerEvidenceDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val targets = targetRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val jobs = jobRepository.findByHospitalIdOrderByRequestedAtDesc(hospitalId)
    val steps = stepRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val schedules = scheduleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val evidence = evidenceRepository.findByHospitalIdOrderByAttachedAtDesc(hospitalId)
    return mapOf(
      "activeTargets" to targets.count { it.status == "ACTIVE" },
      "queuedJobs" to jobs.count { it.status == "QUEUED" },
      "runningJobs" to jobs.count { it.status == "RUNNING" },
      "completedJobs" to jobs.count { it.status == "COMPLETED" },
      "failedJobs" to jobs.count { it.status == "FAILED" },
      "pendingSteps" to steps.count { it.status == "PENDING" || it.status == "RUNNING" },
      "activeSchedules" to schedules.count { it.status == "ACTIVE" },
      "attachedEvidence" to evidence.count { it.status == "ATTACHED" || it.status == "VERIFIED" },
    )
  }

  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }
}
