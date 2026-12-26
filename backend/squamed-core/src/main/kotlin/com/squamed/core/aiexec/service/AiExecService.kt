package com.squamed.core.aiexec.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.aiexec.api.AiExecAsrJobDto
import com.squamed.core.aiexec.api.AiExecAsrJobRequest
import com.squamed.core.aiexec.api.AiExecAsrJobStatusRequest
import com.squamed.core.aiexec.api.AiExecAuditDto
import com.squamed.core.aiexec.api.AiExecProviderDto
import com.squamed.core.aiexec.api.AiExecProviderRequest
import com.squamed.core.aiexec.api.AiExecProviderStatusRequest
import com.squamed.core.aiexec.api.AiExecRagChunkDto
import com.squamed.core.aiexec.api.AiExecRagChunkRequest
import com.squamed.core.aiexec.api.AiExecRagDocumentDto
import com.squamed.core.aiexec.api.AiExecRagDocumentRequest
import com.squamed.core.aiexec.api.AiExecRagDocumentStatusRequest
import com.squamed.core.aiexec.api.AiExecRetrievalDto
import com.squamed.core.aiexec.api.AiExecRetrievalRequest
import com.squamed.core.aiexec.api.AiExecRunDto
import com.squamed.core.aiexec.api.AiExecRunRequest
import com.squamed.core.aiexec.api.AiExecRunStatusRequest
import com.squamed.core.aiexec.domain.AiExecAsrJob
import com.squamed.core.aiexec.domain.AiExecAudit
import com.squamed.core.aiexec.domain.AiExecProvider
import com.squamed.core.aiexec.domain.AiExecRagChunk
import com.squamed.core.aiexec.domain.AiExecRagDocument
import com.squamed.core.aiexec.domain.AiExecRetrieval
import com.squamed.core.aiexec.domain.AiExecRun
import com.squamed.core.aiexec.repository.AiExecAsrJobRepository
import com.squamed.core.aiexec.repository.AiExecAuditRepository
import com.squamed.core.aiexec.repository.AiExecProviderRepository
import com.squamed.core.aiexec.repository.AiExecRagChunkRepository
import com.squamed.core.aiexec.repository.AiExecRagDocumentRepository
import com.squamed.core.aiexec.repository.AiExecRetrievalRepository
import com.squamed.core.aiexec.repository.AiExecRunRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Service
class AiExecService(
  private val providerRepository: AiExecProviderRepository,
  private val runRepository: AiExecRunRepository,
  private val ragDocumentRepository: AiExecRagDocumentRepository,
  private val ragChunkRepository: AiExecRagChunkRepository,
  private val retrievalRepository: AiExecRetrievalRepository,
  private val asrJobRepository: AiExecAsrJobRepository,
  private val auditRepository: AiExecAuditRepository,
  private val domainEventPublisher: DomainEventPublisher,
  private val objectMapper: ObjectMapper,
) {
  companion object {
    val PROVIDER_TYPES = setOf("LOCAL", "OPENAI", "ON_PREM", "EDGE")
    val PROVIDER_STATUSES = setOf("ACTIVE", "INACTIVE")
    val RUN_TYPES = setOf("PROMPT", "RAG", "ASR", "EMBEDDING")
    val RUN_STATUSES = setOf("QUEUED", "RUNNING", "COMPLETED", "FAILED")
    val DOCUMENT_STATUSES = setOf("DRAFT", "INDEXED", "ARCHIVED")
    val CHUNK_STATUSES = setOf("INDEXED", "ARCHIVED")
    val RETRIEVAL_STATUSES = setOf("RETRIEVED", "REJECTED")
    val ASR_STATUSES = setOf("QUEUED", "TRANSCRIBED", "FAILED")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
    private val WORD_PATTERN = Regex("[a-z0-9]+")
    private val HTTP_TIMEOUT = Duration.ofSeconds(5)
  }

  // --- Providers -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun providers(
    hospitalId: UUID,
    status: String?,
  ): List<AiExecProviderDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PROVIDER_STATUSES) { "AIEXEC_PROVIDER_STATUS_INVALID" }
    return providerRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { AiExecProviderDto.from(it) }
  }

  @Transactional
  fun createProvider(
    hospitalId: UUID,
    req: AiExecProviderRequest,
  ): AiExecProviderDto {
    val code = req.providerCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "AIEXEC_PROVIDER_CODE_INVALID" }
    require(providerRepository.findByHospitalIdAndProviderCode(hospitalId, code) == null) { "AIEXEC_PROVIDER_CODE_DUPLICATE" }
    val type =
      req.providerType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in PROVIDER_TYPES) { "AIEXEC_PROVIDER_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in PROVIDER_STATUSES) { "AIEXEC_PROVIDER_STATUS_INVALID" }
    val endpoint =
      req.endpointUrl
        ?.trim()
        ?.take(400)
        ?.ifEmpty { null }
    if (endpoint != null) {
      require(endpoint.startsWith("http://") || endpoint.startsWith("https://")) { "AIEXEC_PROVIDER_ENDPOINT_INVALID" }
    }
    val saved =
      providerRepository.save(
        AiExecProvider(
          hospitalId = hospitalId,
          providerCode = code,
          providerType = type,
          endpointUrl = endpoint,
          modelName =
            req.modelName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          credentialRef =
            req.credentialRef
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return AiExecProviderDto.from(saved)
  }

  @Transactional
  fun updateProviderStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiExecProviderStatusRequest,
  ): AiExecProviderDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PROVIDER_STATUSES) { "AIEXEC_PROVIDER_STATUS_INVALID" }
    val provider =
      providerRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIEXEC_PROVIDER_NOT_FOUND")
    provider.status = status
    return AiExecProviderDto.from(providerRepository.save(provider))
  }

  // --- Runs ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun runs(
    hospitalId: UUID,
    runType: String?,
    status: String?,
    providerId: UUID?,
  ): List<AiExecRunDto> {
    val rt = runType?.trim()?.uppercase()?.ifEmpty { null }
    if (rt != null) require(rt in RUN_TYPES) { "AIEXEC_RUN_TYPE_INVALID" }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RUN_STATUSES) { "AIEXEC_RUN_STATUS_INVALID" }
    return runRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { rt == null || it.runType == rt }
      .filter { st == null || it.status == st }
      .filter { providerId == null || it.providerId == providerId }
      .map { AiExecRunDto.from(it) }
  }

  @Transactional
  fun createRun(
    hospitalId: UUID,
    req: AiExecRunRequest,
  ): AiExecRunDto {
    val runType =
      req.runType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(runType in RUN_TYPES) { "AIEXEC_RUN_TYPE_INVALID" }
    req.providerId?.let {
      require(providerRepository.findByIdAndHospitalId(it, hospitalId) != null) { "AIEXEC_PROVIDER_NOT_FOUND" }
    }
    val now = Instant.now()
    val run =
      runRepository.save(
        AiExecRun(
          hospitalId = hospitalId,
          providerId = req.providerId,
          runType = runType,
          inputRef =
            req.inputRef
              ?.trim()
              ?.take(240)
              ?.ifEmpty { null },
          inputText = req.inputText?.trim()?.ifEmpty { null },
          status = "RUNNING",
          startedAt = now,
        ),
      )
    val provider = resolveProvider(hospitalId, req.providerId)
    val inputText = run.inputText.orEmpty()
    val httpResult =
      invokeHttpIfEnabled(
        provider,
        mapOf(
          "runType" to runType,
          "inputRef" to run.inputRef,
          "inputText" to inputText,
          "model" to provider?.modelName,
        ),
        "output",
      )
    val completedAt = Instant.now()
    val latency =
      Duration
        .between(now, completedAt)
        .toMillis()
        .toInt()
        .coerceAtLeast(0)
    if (httpResult.failed) {
      run.status = "FAILED"
      run.outputText = "AIEXEC_PROVIDER_HTTP_FAILED"
      run.latencyMs = latency
      run.completedAt = completedAt
      val saved = runRepository.save(run)
      audit(hospitalId, saved.id, "RUN_FAILED", "Provider HTTP execution failed")
      publish(saved, "aiexec.run_failed")
      return AiExecRunDto.from(saved)
    }
    val output = httpResult.output ?: localRunOutput(runType, inputText, run.inputRef)
    run.outputText = output
    run.tokens = tokenize(output).size
    run.latencyMs = latency
    run.status = "COMPLETED"
    run.completedAt = completedAt
    val saved = runRepository.save(run)
    if (runType == "RAG" || runType == "PROMPT") scoreChunks(hospitalId, saved.id!!, inputText.ifEmpty { run.inputRef.orEmpty() })
    audit(hospitalId, saved.id, "RUN_COMPLETED", "runType=$runType tokens=${saved.tokens}")
    publish(saved, "aiexec.run_completed")
    return AiExecRunDto.from(saved)
  }

  @Transactional
  fun updateRunStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiExecRunStatusRequest,
  ): AiExecRunDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RUN_STATUSES) { "AIEXEC_RUN_STATUS_INVALID" }
    val run =
      runRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIEXEC_RUN_NOT_FOUND")
    val now = Instant.now()
    run.status = status
    req.outputText?.let { run.outputText = it.trim().ifEmpty { null } }
    when (status) {
      "RUNNING" -> {
        if (run.startedAt == null) run.startedAt = now
        run.completedAt = null
      }

      "COMPLETED", "FAILED" -> {
        val started = run.startedAt ?: now
        run.startedAt = started
        run.completedAt = now
        run.latencyMs =
          Duration
            .between(started, now)
            .toMillis()
            .toInt()
            .coerceAtLeast(0)
      }

      "QUEUED" -> {
        run.startedAt = null
        run.completedAt = null
      }
    }
    val saved = runRepository.save(run)
    when (status) {
      "COMPLETED" -> {
        audit(hospitalId, saved.id, "RUN_COMPLETED", "Manual status update")
        publish(saved, "aiexec.run_completed")
      }

      "FAILED" -> {
        audit(hospitalId, saved.id, "RUN_FAILED", "Manual status update")
        publish(saved, "aiexec.run_failed")
      }
    }
    return AiExecRunDto.from(saved)
  }

  // --- RAG documents -------------------------------------------------------
  @Transactional(readOnly = true)
  fun ragDocuments(
    hospitalId: UUID,
    status: String?,
  ): List<AiExecRagDocumentDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DOCUMENT_STATUSES) { "AIEXEC_DOCUMENT_STATUS_INVALID" }
    return ragDocumentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { AiExecRagDocumentDto.from(it) }
  }

  @Transactional
  fun createRagDocument(
    hospitalId: UUID,
    req: AiExecRagDocumentRequest,
  ): AiExecRagDocumentDto {
    val code = req.docCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "AIEXEC_DOCUMENT_CODE_INVALID" }
    require(ragDocumentRepository.findByHospitalIdAndDocCode(hospitalId, code) == null) { "AIEXEC_DOCUMENT_CODE_DUPLICATE" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 240) { "AIEXEC_DOCUMENT_TITLE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "INDEXED"
    require(status in DOCUMENT_STATUSES) { "AIEXEC_DOCUMENT_STATUS_INVALID" }
    val saved =
      ragDocumentRepository.save(
        AiExecRagDocument(
          hospitalId = hospitalId,
          docCode = code,
          title = title,
          sourceRef =
            req.sourceRef
              ?.trim()
              ?.take(240)
              ?.ifEmpty { null },
          content = req.content?.trim()?.ifEmpty { null },
          status = status,
        ),
      )
    return AiExecRagDocumentDto.from(saved)
  }

  @Transactional
  fun updateRagDocumentStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiExecRagDocumentStatusRequest,
  ): AiExecRagDocumentDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DOCUMENT_STATUSES) { "AIEXEC_DOCUMENT_STATUS_INVALID" }
    val document =
      ragDocumentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIEXEC_DOCUMENT_NOT_FOUND")
    document.status = status
    return AiExecRagDocumentDto.from(ragDocumentRepository.save(document))
  }

  // --- RAG chunks ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun ragChunks(
    hospitalId: UUID,
    documentId: UUID?,
    status: String?,
  ): List<AiExecRagChunkDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CHUNK_STATUSES) { "AIEXEC_CHUNK_STATUS_INVALID" }
    return ragChunkRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { documentId == null || it.documentId == documentId }
      .filter { st == null || it.status == st }
      .map { AiExecRagChunkDto.from(it) }
  }

  @Transactional
  fun createRagChunk(
    hospitalId: UUID,
    req: AiExecRagChunkRequest,
  ): AiExecRagChunkDto {
    req.documentId?.let {
      require(ragDocumentRepository.findByIdAndHospitalId(it, hospitalId) != null) { "AIEXEC_DOCUMENT_NOT_FOUND" }
    }
    val chunkNo = req.chunkNo ?: throw IllegalArgumentException("AIEXEC_CHUNK_NO_REQUIRED")
    require(chunkNo >= 0) { "AIEXEC_CHUNK_NO_INVALID" }
    val text = req.chunkText?.trim()?.ifEmpty { null }
    val tokens = req.tokenCount ?: text?.let { tokenize(it).size }
    tokens?.let { require(it >= 0) { "AIEXEC_CHUNK_TOKEN_COUNT_INVALID" } }
    val saved =
      ragChunkRepository.save(
        AiExecRagChunk(
          hospitalId = hospitalId,
          documentId = req.documentId,
          chunkNo = chunkNo,
          chunkText = text,
          tokenCount = tokens,
          status = "INDEXED",
        ),
      )
    return AiExecRagChunkDto.from(saved)
  }

  // --- Retrievals ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun retrievals(
    hospitalId: UUID,
    runId: UUID?,
    status: String?,
  ): List<AiExecRetrievalDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RETRIEVAL_STATUSES) { "AIEXEC_RETRIEVAL_STATUS_INVALID" }
    return retrievalRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { runId == null || it.runId == runId }
      .filter { st == null || it.status == st }
      .map { AiExecRetrievalDto.from(it) }
  }

  @Transactional
  fun createRetrieval(
    hospitalId: UUID,
    req: AiExecRetrievalRequest,
  ): AiExecRetrievalDto {
    req.runId?.let {
      require(runRepository.findByIdAndHospitalId(it, hospitalId) != null) { "AIEXEC_RUN_NOT_FOUND" }
    }
    val chunk =
      req.chunkId?.let {
        ragChunkRepository.findByIdAndHospitalId(it, hospitalId)
          ?: throw IllegalArgumentException("AIEXEC_CHUNK_NOT_FOUND")
      }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "RETRIEVED"
    require(status in RETRIEVAL_STATUSES) { "AIEXEC_RETRIEVAL_STATUS_INVALID" }
    val score =
      when {
        req.queryText != null && chunk != null -> overlapScore(req.queryText, chunk.chunkText.orEmpty())
        req.score != null -> req.score
        else -> BigDecimal.ZERO
      }
    require(score >= BigDecimal.ZERO) { "AIEXEC_RETRIEVAL_SCORE_INVALID" }
    val saved =
      retrievalRepository.save(
        AiExecRetrieval(
          hospitalId = hospitalId,
          runId = req.runId,
          chunkId = req.chunkId,
          score = score.setScale(4, RoundingMode.HALF_UP),
          status = status,
        ),
      )
    return AiExecRetrievalDto.from(saved)
  }

  // --- ASR jobs ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun asrJobs(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<AiExecAsrJobDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ASR_STATUSES) { "AIEXEC_ASR_STATUS_INVALID" }
    return asrJobRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { patientId == null || it.patientId == patientId }
      .map { AiExecAsrJobDto.from(it) }
  }

  @Transactional
  fun createAsrJob(
    hospitalId: UUID,
    req: AiExecAsrJobRequest,
  ): AiExecAsrJobDto {
    val run =
      req.runId?.let {
        runRepository.findByIdAndHospitalId(it, hospitalId)
          ?: throw IllegalArgumentException("AIEXEC_RUN_NOT_FOUND")
      }
    val language =
      req.languageCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "AIEXEC_LANGUAGE_INVALID" }
    val audioRef =
      req.audioRef
        ?.trim()
        ?.take(240)
        ?.ifEmpty { null }
    require(audioRef != null || req.inputText?.isNotBlank() == true || run?.inputText?.isNotBlank() == true) { "AIEXEC_ASR_INPUT_REQUIRED" }
    val now = Instant.now()
    val job =
      asrJobRepository.save(
        AiExecAsrJob(
          hospitalId = hospitalId,
          runId = run?.id,
          patientId = req.patientId,
          languageCode = language,
          audioRef = audioRef,
          status = "QUEUED",
          startedAt = now,
        ),
      )
    val provider = resolveProvider(hospitalId, run?.providerId)
    val echoText = req.inputText?.trim()?.ifEmpty { null } ?: run?.inputText
    val httpResult =
      invokeHttpIfEnabled(
        provider,
        mapOf("jobType" to "ASR", "audioRef" to audioRef, "languageCode" to language, "patientId" to req.patientId?.toString(), "inputText" to echoText),
        "transcript",
      )
    val completedAt = Instant.now()
    if (httpResult.failed) {
      job.status = "FAILED"
      job.completedAt = completedAt
      val saved = asrJobRepository.save(job)
      run?.let {
        it.status = "FAILED"
        it.outputText = "AIEXEC_PROVIDER_HTTP_FAILED"
        it.completedAt = completedAt
        runRepository.save(it)
        publish(it, "aiexec.run_failed")
      }
      audit(hospitalId, job.runId, "ASR_FAILED", "Provider HTTP ASR failed")
      return AiExecAsrJobDto.from(saved)
    }
    val transcript =
      httpResult.output ?: echoText ?: "Deterministic transcript placeholder for ${audioRef ?: "asr-${job.id}"} (language=$language)"
    job.transcript = transcript
    job.status = "TRANSCRIBED"
    job.completedAt = completedAt
    val saved = asrJobRepository.save(job)
    run?.let {
      it.status = "COMPLETED"
      it.outputText = transcript
      it.tokens = tokenize(transcript).size
      it.completedAt = completedAt
      it.latencyMs =
        Duration
          .between(it.startedAt ?: now, completedAt)
          .toMillis()
          .toInt()
          .coerceAtLeast(0)
      runRepository.save(it)
      publish(it, "aiexec.run_completed")
    }
    audit(hospitalId, saved.runId, "ASR_TRANSCRIBED", "jobId=${saved.id} language=$language")
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "aiexec.asr_transcribed",
        occurredAt = Instant.now(),
        source = "aiexec",
        entityType = "asr_job",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "asrJobId" to saved.id,
            "runId" to saved.runId,
            "patientId" to saved.patientId,
            "languageCode" to saved.languageCode,
            "status" to saved.status,
          ),
      ),
    )
    return AiExecAsrJobDto.from(saved)
  }

  @Transactional
  fun updateAsrJobStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiExecAsrJobStatusRequest,
  ): AiExecAsrJobDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ASR_STATUSES) { "AIEXEC_ASR_STATUS_INVALID" }
    val job =
      asrJobRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIEXEC_ASR_NOT_FOUND")
    val now = Instant.now()
    job.status = status
    req.transcript?.let { job.transcript = it.trim().ifEmpty { null } }
    when (status) {
      "TRANSCRIBED" -> {
        if (job.startedAt == null) job.startedAt = now
        job.completedAt = now
      }

      "FAILED" -> {
        if (job.startedAt == null) job.startedAt = now
        job.completedAt = now
      }

      "QUEUED" -> {
        job.startedAt = null
        job.completedAt = null
      }
    }
    val saved = asrJobRepository.save(job)
    if (status == "TRANSCRIBED") {
      audit(hospitalId, saved.runId, "ASR_TRANSCRIBED", "Manual status update jobId=${saved.id}")
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "aiexec.asr_transcribed",
          occurredAt = Instant.now(),
          source = "aiexec",
          entityType = "asr_job",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "asrJobId" to saved.id,
              "runId" to saved.runId,
              "patientId" to saved.patientId,
              "languageCode" to saved.languageCode,
              "status" to saved.status,
            ),
        ),
      )
    }
    return AiExecAsrJobDto.from(saved)
  }

  // --- Audit & summary -----------------------------------------------------
  @Transactional(readOnly = true)
  fun audit(
    hospitalId: UUID,
    runId: UUID?,
    action: String?,
  ): List<AiExecAuditDto> {
    val act = action?.trim()?.uppercase()?.ifEmpty { null }
    return auditRepository
      .findByHospitalIdOrderByOccurredAtDesc(hospitalId)
      .filter { runId == null || it.runId == runId }
      .filter { act == null || it.action == act }
      .map { AiExecAuditDto.from(it) }
  }

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val providers = providerRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val runs = runRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val documents = ragDocumentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val chunks = ragChunkRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val retrievals = retrievalRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val asrJobs = asrJobRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "providers" to providers.size,
      "activeProviders" to providers.count { it.status == "ACTIVE" },
      "runs" to runs.size,
      "completedRuns" to runs.count { it.status == "COMPLETED" },
      "failedRuns" to runs.count { it.status == "FAILED" },
      "indexedDocuments" to documents.count { it.status == "INDEXED" },
      "indexedChunks" to chunks.count { it.status == "INDEXED" },
      "retrievals" to retrievals.count { it.status == "RETRIEVED" },
      "asrJobs" to asrJobs.size,
      "transcribedAsr" to asrJobs.count { it.status == "TRANSCRIBED" },
      "auditEvents" to auditRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId).size,
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun resolveProvider(
    hospitalId: UUID,
    providerId: UUID?,
  ): AiExecProvider? =
    if (providerId != null) {
      providerRepository.findByIdAndHospitalId(providerId, hospitalId)?.takeIf { it.status == "ACTIVE" }
    } else {
      providerRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).firstOrNull { it.status == "ACTIVE" }
    }

  private data class HttpOutcome(
    val output: String? = null,
    val failed: Boolean = false,
  )

  private fun invokeHttpIfEnabled(
    provider: AiExecProvider?,
    payload: Map<String, Any?>,
    outputField: String,
  ): HttpOutcome {
    val endpoint = provider?.endpointUrl?.trim().orEmpty()
    val enabled = System.getenv("SQUAMED_AI_HTTP_ENABLED").equals("true", ignoreCase = true)
    if (endpoint.isEmpty() || !enabled) return HttpOutcome()
    return try {
      val builder =
        HttpRequest
          .newBuilder()
          .uri(URI.create(endpoint))
          .timeout(HTTP_TIMEOUT)
          .header("Content-Type", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
      provider?.credentialRef?.trim()?.takeIf { it.isNotEmpty() }?.let {
        builder.header("X-Squamed-Credential-Ref", it)
      }
      val response = HttpClient.newHttpClient().send(builder.build(), HttpResponse.BodyHandlers.ofString())
      if (response.statusCode() !in 200..299) return HttpOutcome(failed = true)
      val body = response.body().orEmpty()
      val parsed: JsonNode? = runCatching { objectMapper.readTree(body) }.getOrNull()
      val output =
        parsed
          ?.get(outputField)
          ?.takeIf { !it.isNull }
          ?.asText()
          ?.takeIf { it.isNotBlank() }
          ?: body.takeIf { it.isNotBlank() }
          ?: ""
      HttpOutcome(output = output)
    } catch (_: Exception) {
      HttpOutcome(failed = true)
    }
  }

  private fun localRunOutput(
    runType: String,
    inputText: String,
    inputRef: String?,
  ): String {
    val source = inputText.ifBlank { inputRef.orEmpty() }.trim()
    return when (runType) {
      "ASR" -> "ASR transcript placeholder: ${source.ifEmpty { "no input" }}"
      "EMBEDDING" -> "EMBEDDING:${tokenize(source).take(16).joinToString(",")}"
      else -> "Deterministic summary: ${source.take(400).ifEmpty { "no input provided" }}"
    }
  }

  private fun tokenize(text: String): List<String> = WORD_PATTERN.findAll(text.lowercase()).map { it.value }.toList()

  private fun overlapScore(
    query: String,
    text: String,
  ): BigDecimal {
    val queryTokens = tokenize(query).toSet()
    if (queryTokens.isEmpty()) return BigDecimal.ZERO
    val textTokens = tokenize(text).toSet()
    val overlap = queryTokens.count { it in textTokens }
    return BigDecimal(overlap).divide(BigDecimal(queryTokens.size), 4, RoundingMode.HALF_UP)
  }

  private fun scoreChunks(
    hospitalId: UUID,
    runId: UUID,
    query: String,
  ) {
    val queryTokens = tokenize(query).toSet()
    if (queryTokens.isEmpty()) return
    ragChunkRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { it.status == "INDEXED" && !it.chunkText.isNullOrBlank() }
      .map { chunk -> chunk to overlapScore(query, chunk.chunkText.orEmpty()) }
      .filter { (_, score) -> score > BigDecimal.ZERO }
      .sortedByDescending { it.second }
      .take(10)
      .forEach { (chunk, score) ->
        retrievalRepository.save(
          AiExecRetrieval(
            hospitalId = hospitalId,
            runId = runId,
            chunkId = chunk.id,
            score = score,
            status = "RETRIEVED",
          ),
        )
      }
  }

  private fun audit(
    hospitalId: UUID,
    runId: UUID?,
    action: String,
    detail: String?,
  ) {
    auditRepository.save(
      AiExecAudit(
        hospitalId = hospitalId,
        runId = runId,
        action = action,
        actorId = null,
        detail = detail?.take(1000),
        occurredAt = Instant.now(),
      ),
    )
  }

  private fun publish(
    run: AiExecRun,
    eventType: String,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "aiexec",
        entityType = "ai_execution_run",
        entityId = run.id,
        hospitalId = run.hospitalId,
        payload =
          mapOf(
            "runId" to run.id,
            "providerId" to run.providerId,
            "runType" to run.runType,
            "status" to run.status,
            "tokens" to run.tokens,
            "latencyMs" to run.latencyMs,
          ),
      ),
    )
  }
}
