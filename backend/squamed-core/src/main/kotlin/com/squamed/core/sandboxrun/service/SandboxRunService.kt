package com.squamed.core.sandboxrun.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.sandboxrun.api.SandboxRunCaseDto
import com.squamed.core.sandboxrun.api.SandboxRunCaseRequest
import com.squamed.core.sandboxrun.api.SandboxRunCertificateDto
import com.squamed.core.sandboxrun.api.SandboxRunCertificateRequest
import com.squamed.core.sandboxrun.api.SandboxRunEndpointDto
import com.squamed.core.sandboxrun.api.SandboxRunEndpointRequest
import com.squamed.core.sandboxrun.api.SandboxRunEvidenceDto
import com.squamed.core.sandboxrun.api.SandboxRunEvidenceRequest
import com.squamed.core.sandboxrun.api.SandboxRunScheduleDto
import com.squamed.core.sandboxrun.api.SandboxRunScheduleRequest
import com.squamed.core.sandboxrun.api.SandboxRunStatusRequest
import com.squamed.core.sandboxrun.api.SandboxRunTestRunDto
import com.squamed.core.sandboxrun.api.SandboxRunTestRunRequest
import com.squamed.core.sandboxrun.domain.SandboxRunCertificate
import com.squamed.core.sandboxrun.domain.SandboxRunEndpoint
import com.squamed.core.sandboxrun.domain.SandboxRunEvidence
import com.squamed.core.sandboxrun.domain.SandboxRunSchedule
import com.squamed.core.sandboxrun.domain.SandboxRunTestCase
import com.squamed.core.sandboxrun.domain.SandboxRunTestRun
import com.squamed.core.sandboxrun.repository.SandboxRunCertificateRepository
import com.squamed.core.sandboxrun.repository.SandboxRunEndpointRepository
import com.squamed.core.sandboxrun.repository.SandboxRunEvidenceRepository
import com.squamed.core.sandboxrun.repository.SandboxRunScheduleRepository
import com.squamed.core.sandboxrun.repository.SandboxRunTestCaseRepository
import com.squamed.core.sandboxrun.repository.SandboxRunTestRunRepository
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
class SandboxRunService(
  private val endpointRepository: SandboxRunEndpointRepository,
  private val caseRepository: SandboxRunTestCaseRepository,
  private val runRepository: SandboxRunTestRunRepository,
  private val evidenceRepository: SandboxRunEvidenceRepository,
  private val scheduleRepository: SandboxRunScheduleRepository,
  private val certificateRepository: SandboxRunCertificateRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ACTIVE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val RUN_STATUSES = setOf("QUEUED", "RUNNING", "PASSED", "FAILED")
    val EVIDENCE_STATUSES = setOf("ATTACHED", "VERIFIED")
    val CERTIFICATE_STATUSES = setOf("PENDING", "CERTIFIED", "EXPIRED")
    val HTTP_METHODS = setOf("GET", "POST", "PUT", "PATCH", "DELETE")
    const val DRY_RUN_BODY = "{\"dryRun\":true}"
    private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
  }

  // --- Endpoints -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun endpoints(
    hospitalId: UUID,
    status: String?,
  ): List<SandboxRunEndpointDto> {
    val st = normalize(status)
    if (st != null) require(st in ACTIVE_STATUSES) { "SANDBOXRUN_ENDPOINT_STATUS_INVALID" }
    return endpointRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SandboxRunEndpointDto.from(it) }
  }

  @Transactional
  fun createEndpoint(
    hospitalId: UUID,
    req: SandboxRunEndpointRequest,
  ): SandboxRunEndpointDto {
    val code = req.endpointCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "SANDBOXRUN_ENDPOINT_CODE_INVALID" }
    require(!endpointRepository.existsByHospitalIdAndEndpointCode(hospitalId, code)) { "SANDBOXRUN_ENDPOINT_CODE_DUPLICATE" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "SANDBOXRUN_ENDPOINT_NAME_INVALID" }
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in ACTIVE_STATUSES) { "SANDBOXRUN_ENDPOINT_STATUS_INVALID" }
    val saved =
      endpointRepository.save(
        SandboxRunEndpoint(
          hospitalId = hospitalId,
          endpointCode = code,
          name = name,
          baseUrl =
            req.baseUrl
              ?.trim()
              ?.take(400)
              ?.ifEmpty { null },
          authRef =
            req.authRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return SandboxRunEndpointDto.from(saved)
  }

  @Transactional
  fun updateEndpointStatus(
    id: UUID,
    hospitalId: UUID,
    req: SandboxRunStatusRequest,
  ): SandboxRunEndpointDto {
    val status = normalize(req.status).orEmpty()
    require(status in ACTIVE_STATUSES) { "SANDBOXRUN_ENDPOINT_STATUS_INVALID" }
    val endpoint =
      endpointRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SANDBOXRUN_ENDPOINT_NOT_FOUND")
    endpoint.status = status
    return SandboxRunEndpointDto.from(endpointRepository.save(endpoint))
  }

  // --- Cases ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun cases(
    hospitalId: UUID,
    status: String?,
    endpointId: UUID?,
  ): List<SandboxRunCaseDto> {
    val st = normalize(status)
    if (st != null) require(st in ACTIVE_STATUSES) { "SANDBOXRUN_CASE_STATUS_INVALID" }
    return caseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { endpointId == null || it.endpointId == endpointId }
      .map { SandboxRunCaseDto.from(it) }
  }

  @Transactional
  fun createCase(
    hospitalId: UUID,
    req: SandboxRunCaseRequest,
  ): SandboxRunCaseDto {
    val code = req.caseCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "SANDBOXRUN_CASE_CODE_INVALID" }
    require(!caseRepository.existsByHospitalIdAndCaseCode(hospitalId, code)) { "SANDBOXRUN_CASE_CODE_DUPLICATE" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "SANDBOXRUN_CASE_NAME_INVALID" }
    req.endpointId?.let {
      requireNotNull(endpointRepository.findByIdAndHospitalId(it, hospitalId)) { "SANDBOXRUN_ENDPOINT_NOT_FOUND" }
    }
    val method = normalize(req.method) ?: "GET"
    require(method in HTTP_METHODS) { "SANDBOXRUN_CASE_METHOD_INVALID" }
    req.expectedStatus?.let { require(it in 100..599) { "SANDBOXRUN_CASE_EXPECTED_STATUS_INVALID" } }
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in ACTIVE_STATUSES) { "SANDBOXRUN_CASE_STATUS_INVALID" }
    val saved =
      caseRepository.save(
        SandboxRunTestCase(
          hospitalId = hospitalId,
          caseCode = code,
          name = name,
          endpointId = req.endpointId,
          method = method,
          path =
            req.path
              ?.trim()
              ?.take(400)
              ?.ifEmpty { null },
          requestBody = req.requestBody?.takeIf { it.isNotBlank() },
          expectedStatus = req.expectedStatus,
          assertionsJson = req.assertionsJson?.takeIf { it.isNotBlank() },
          status = status,
        ),
      )
    return SandboxRunCaseDto.from(saved)
  }

  @Transactional
  fun updateCaseStatus(
    id: UUID,
    hospitalId: UUID,
    req: SandboxRunStatusRequest,
  ): SandboxRunCaseDto {
    val status = normalize(req.status).orEmpty()
    require(status in ACTIVE_STATUSES) { "SANDBOXRUN_CASE_STATUS_INVALID" }
    val testCase =
      caseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SANDBOXRUN_CASE_NOT_FOUND")
    testCase.status = status
    return SandboxRunCaseDto.from(caseRepository.save(testCase))
  }

  // --- Runs ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun runs(
    hospitalId: UUID,
    status: String?,
    caseId: UUID?,
  ): List<SandboxRunTestRunDto> {
    val st = normalize(status)
    if (st != null) require(st in RUN_STATUSES) { "SANDBOXRUN_RUN_STATUS_INVALID" }
    return runRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { caseId == null || it.caseId == caseId }
      .map { SandboxRunTestRunDto.from(it) }
  }

  @Transactional
  fun createRun(
    hospitalId: UUID,
    req: SandboxRunTestRunRequest,
  ): SandboxRunTestRunDto {
    req.caseId?.let {
      requireNotNull(caseRepository.findByIdAndHospitalId(it, hospitalId)) { "SANDBOXRUN_CASE_NOT_FOUND" }
    }
    val saved =
      runRepository.save(
        SandboxRunTestRun(
          hospitalId = hospitalId,
          caseId = req.caseId,
          status = "QUEUED",
          startedAt = Instant.now(),
        ),
      )
    return SandboxRunTestRunDto.from(saved)
  }

  @Transactional
  fun updateRunStatus(
    id: UUID,
    hospitalId: UUID,
    req: SandboxRunStatusRequest,
  ): SandboxRunTestRunDto {
    val status = normalize(req.status).orEmpty()
    require(status in RUN_STATUSES) { "SANDBOXRUN_RUN_STATUS_INVALID" }
    val run =
      runRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SANDBOXRUN_RUN_NOT_FOUND")
    val testCase = run.caseId?.let { caseRepository.findByIdAndHospitalId(it, hospitalId) }
    val expectedStatus = testCase?.expectedStatus ?: 200
    when (status) {
      "QUEUED" -> {
        run.status = "QUEUED"
        run.completedAt = null
      }

      "RUNNING", "PASSED" -> {
        executeRun(run, testCase, expectedStatus)
      }

      "FAILED" -> {
        run.status = "FAILED"
        run.completedAt = Instant.now()
        publishRunEvent("sandboxrun.run_failed", run, expectedStatus)
      }
    }
    val saved = runRepository.save(run)
    return SandboxRunTestRunDto.from(saved)
  }

  private fun executeRun(
    run: SandboxRunTestRun,
    testCase: SandboxRunTestCase?,
    expectedStatus: Int,
  ) {
    val endpoint = testCase?.endpointId?.let { endpointRepository.findByIdAndHospitalId(it, run.hospitalId) }
    val baseUrl = endpoint?.baseUrl?.trim()?.ifEmpty { null }
    val httpEnabled = System.getenv("SQUAMED_SANDBOX_HTTP_ENABLED")?.equals("true", ignoreCase = true) == true
    if (baseUrl != null && httpEnabled) {
      val started = System.nanoTime()
      try {
        val path = testCase?.path?.trim().orEmpty()
        val suffix =
          when {
            path.isEmpty() -> ""
            path.startsWith("/") -> path
            else -> "/$path"
          }
        val method = normalize(testCase?.method) ?: "GET"
        val requestBody = testCase?.requestBody
        val builder =
          HttpRequest
            .newBuilder(URI.create(baseUrl.trimEnd('/') + suffix))
            .timeout(Duration.ofSeconds(15))
        if (!requestBody.isNullOrBlank() && method in setOf("POST", "PUT", "PATCH")) {
          builder.header("Content-Type", "application/json")
          builder.method(method, HttpRequest.BodyPublishers.ofString(requestBody))
        } else {
          builder.method(method, HttpRequest.BodyPublishers.noBody())
        }
        val response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString())
        val actual = response.statusCode()
        run.actualStatus = actual
        run.responseBody = response.body()?.take(4000)
        run.durationMs = ((System.nanoTime() - started) / 1_000_000).toInt()
        val passed = actual == expectedStatus
        run.status = if (passed) "PASSED" else "FAILED"
        run.completedAt = Instant.now()
        publishRunEvent(if (passed) "sandboxrun.run_passed" else "sandboxrun.run_failed", run, expectedStatus)
      } catch (e: Exception) {
        run.status = "FAILED"
        run.actualStatus = null
        run.responseBody = e.message?.take(1000) ?: "SANDBOXRUN_HTTP_ERROR"
        run.durationMs = ((System.nanoTime() - started) / 1_000_000).toInt()
        run.completedAt = Instant.now()
        publishRunEvent("sandboxrun.run_failed", run, expectedStatus)
      }
      return
    }
    val actual = run.actualStatus ?: expectedStatus
    run.actualStatus = actual
    run.responseBody = DRY_RUN_BODY
    run.durationMs = 0
    val passed = actual == expectedStatus
    run.status = if (passed) "PASSED" else "FAILED"
    run.completedAt = Instant.now()
    publishRunEvent(if (passed) "sandboxrun.run_passed" else "sandboxrun.run_failed", run, expectedStatus)
  }

  private fun publishRunEvent(
    eventType: String,
    run: SandboxRunTestRun,
    expectedStatus: Int,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "sandboxrun",
        entityType = "sandbox_test_run",
        entityId = run.id,
        hospitalId = run.hospitalId,
        payload =
          mapOf(
            "runId" to run.id,
            "caseId" to run.caseId,
            "status" to run.status,
            "actualStatus" to run.actualStatus,
            "expectedStatus" to expectedStatus,
            "durationMs" to run.durationMs,
            "location" to "INTEGRATION_SANDBOX",
          ),
      ),
    )
  }

  // --- Evidence ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun evidence(
    hospitalId: UUID,
    status: String?,
    runId: UUID?,
  ): List<SandboxRunEvidenceDto> {
    val st = normalize(status)
    if (st != null) require(st in EVIDENCE_STATUSES) { "SANDBOXRUN_EVIDENCE_STATUS_INVALID" }
    return evidenceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { runId == null || it.runId == runId }
      .map { SandboxRunEvidenceDto.from(it) }
  }

  @Transactional
  fun createEvidence(
    hospitalId: UUID,
    req: SandboxRunEvidenceRequest,
  ): SandboxRunEvidenceDto {
    req.runId?.let {
      requireNotNull(runRepository.findByIdAndHospitalId(it, hospitalId)) { "SANDBOXRUN_RUN_NOT_FOUND" }
    }
    val status = normalize(req.status) ?: "ATTACHED"
    require(status in EVIDENCE_STATUSES) { "SANDBOXRUN_EVIDENCE_STATUS_INVALID" }
    val saved =
      evidenceRepository.save(
        SandboxRunEvidence(
          hospitalId = hospitalId,
          runId = req.runId,
          evidenceRef =
            req.evidenceRef
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = status,
          attachedAt = Instant.now(),
        ),
      )
    return SandboxRunEvidenceDto.from(saved)
  }

  // --- Schedules -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun schedules(
    hospitalId: UUID,
    status: String?,
  ): List<SandboxRunScheduleDto> {
    val st = normalize(status)
    if (st != null) require(st in ACTIVE_STATUSES) { "SANDBOXRUN_SCHEDULE_STATUS_INVALID" }
    return scheduleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SandboxRunScheduleDto.from(it) }
  }

  @Transactional
  fun createSchedule(
    hospitalId: UUID,
    req: SandboxRunScheduleRequest,
  ): SandboxRunScheduleDto {
    val suiteCode = req.suiteCode?.trim().orEmpty()
    require(suiteCode.isNotEmpty() && suiteCode.length <= 60) { "SANDBOXRUN_SCHEDULE_SUITE_CODE_INVALID" }
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in ACTIVE_STATUSES) { "SANDBOXRUN_SCHEDULE_STATUS_INVALID" }
    val saved =
      scheduleRepository.save(
        SandboxRunSchedule(
          hospitalId = hospitalId,
          suiteCode = suiteCode,
          cronExpr =
            req.cronExpr
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return SandboxRunScheduleDto.from(saved)
  }

  @Transactional
  fun updateScheduleStatus(
    id: UUID,
    hospitalId: UUID,
    req: SandboxRunStatusRequest,
  ): SandboxRunScheduleDto {
    val status = normalize(req.status).orEmpty()
    require(status in ACTIVE_STATUSES) { "SANDBOXRUN_SCHEDULE_STATUS_INVALID" }
    val schedule =
      scheduleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SANDBOXRUN_SCHEDULE_NOT_FOUND")
    schedule.status = status
    return SandboxRunScheduleDto.from(scheduleRepository.save(schedule))
  }

  // --- Certificates --------------------------------------------------------
  @Transactional(readOnly = true)
  fun certificates(
    hospitalId: UUID,
    status: String?,
    suiteCode: String?,
  ): List<SandboxRunCertificateDto> {
    val st = normalize(status)
    if (st != null) require(st in CERTIFICATE_STATUSES) { "SANDBOXRUN_CERTIFICATE_STATUS_INVALID" }
    val suite = normalize(suiteCode)
    return certificateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { suite == null || it.suiteCode == suite }
      .map { SandboxRunCertificateDto.from(it) }
  }

  @Transactional
  fun createCertificate(
    hospitalId: UUID,
    req: SandboxRunCertificateRequest,
  ): SandboxRunCertificateDto {
    val suiteCode = req.suiteCode?.trim().orEmpty()
    require(suiteCode.isNotEmpty() && suiteCode.length <= 60) { "SANDBOXRUN_CERTIFICATE_SUITE_CODE_INVALID" }
    val status = normalize(req.status) ?: "PENDING"
    require(status in CERTIFICATE_STATUSES) { "SANDBOXRUN_CERTIFICATE_STATUS_INVALID" }
    val saved =
      certificateRepository.save(
        SandboxRunCertificate(
          hospitalId = hospitalId,
          suiteCode = suiteCode,
          certificateRef =
            req.certificateRef
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          validUntil = req.validUntil,
          status = status,
          issuedBy = req.issuedBy,
          issuedAt = if (status == "CERTIFIED") Instant.now() else null,
        ),
      )
    if (status == "CERTIFIED") publishCertified(saved)
    return SandboxRunCertificateDto.from(saved)
  }

  @Transactional
  fun updateCertificateStatus(
    id: UUID,
    hospitalId: UUID,
    req: SandboxRunStatusRequest,
  ): SandboxRunCertificateDto {
    val status = normalize(req.status).orEmpty()
    require(status in CERTIFICATE_STATUSES) { "SANDBOXRUN_CERTIFICATE_STATUS_INVALID" }
    val certificate =
      certificateRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SANDBOXRUN_CERTIFICATE_NOT_FOUND")
    val wasCertified = certificate.status == "CERTIFIED"
    certificate.status = status
    if (status == "CERTIFIED" && certificate.issuedAt == null) certificate.issuedAt = Instant.now()
    val saved = certificateRepository.save(certificate)
    if (status == "CERTIFIED" && !wasCertified) publishCertified(saved)
    return SandboxRunCertificateDto.from(saved)
  }

  private fun publishCertified(certificate: SandboxRunCertificate) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "sandboxrun.certified",
        occurredAt = Instant.now(),
        source = "sandboxrun",
        entityType = "sandbox_certificate",
        entityId = certificate.id,
        hospitalId = certificate.hospitalId,
        payload =
          mapOf(
            "certificateId" to certificate.id,
            "suiteCode" to certificate.suiteCode,
            "certificateRef" to certificate.certificateRef,
            "validUntil" to certificate.validUntil,
            "status" to certificate.status,
            "location" to "INTEGRATION_SANDBOX",
          ),
      ),
    )
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val endpoints = endpointRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val cases = caseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val runs = runRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val evidence = evidenceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val schedules = scheduleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val certificates = certificateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "endpoints" to endpoints.size,
      "activeEndpoints" to endpoints.count { it.status == "ACTIVE" },
      "cases" to cases.size,
      "runs" to runs.size,
      "runsPassed" to runs.count { it.status == "PASSED" },
      "runsFailed" to runs.count { it.status == "FAILED" },
      "evidenceAttached" to evidence.count { it.status == "ATTACHED" },
      "activeSchedules" to schedules.count { it.status == "ACTIVE" },
      "certifiedCertificates" to certificates.count { it.status == "CERTIFIED" },
    )
  }

  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }
}
