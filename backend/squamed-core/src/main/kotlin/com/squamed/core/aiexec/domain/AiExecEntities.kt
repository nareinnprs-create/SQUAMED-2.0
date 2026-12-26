package com.squamed.core.aiexec.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "ai_provider", schema = "aiexec")
class AiExecProvider(
  hospitalId: UUID,
  @Column(name = "provider_code", nullable = false, length = 80)
  var providerCode: String,
  @Column(name = "provider_type", nullable = false, length = 20)
  var providerType: String,
  @Column(name = "endpoint_url", length = 400)
  var endpointUrl: String? = null,
  @Column(name = "model_name", length = 160)
  var modelName: String? = null,
  @Column(name = "credential_ref", length = 200)
  var credentialRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ai_execution_run", schema = "aiexec")
class AiExecRun(
  hospitalId: UUID,
  @Column(name = "provider_id")
  var providerId: UUID? = null,
  @Column(name = "run_type", nullable = false, length = 20)
  var runType: String,
  @Column(name = "input_ref", length = 240)
  var inputRef: String? = null,
  @Column(name = "input_text", columnDefinition = "text")
  var inputText: String? = null,
  @Column(name = "output_text", columnDefinition = "text")
  var outputText: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "latency_ms")
  var latencyMs: Int? = null,
  @Column(name = "tokens")
  var tokens: Int? = null,
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rag_document", schema = "aiexec")
class AiExecRagDocument(
  hospitalId: UUID,
  @Column(name = "doc_code", nullable = false, length = 80)
  var docCode: String,
  @Column(name = "title", nullable = false, length = 240)
  var title: String,
  @Column(name = "source_ref", length = 240)
  var sourceRef: String? = null,
  @Column(name = "content", columnDefinition = "text")
  var content: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "INDEXED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rag_chunk", schema = "aiexec")
class AiExecRagChunk(
  hospitalId: UUID,
  @Column(name = "document_id")
  var documentId: UUID? = null,
  @Column(name = "chunk_no", nullable = false)
  var chunkNo: Int,
  @Column(name = "chunk_text", columnDefinition = "text")
  var chunkText: String? = null,
  @Column(name = "token_count")
  var tokenCount: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "INDEXED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rag_retrieval", schema = "aiexec")
class AiExecRetrieval(
  hospitalId: UUID,
  @Column(name = "run_id")
  var runId: UUID? = null,
  @Column(name = "chunk_id")
  var chunkId: UUID? = null,
  @Column(name = "score", nullable = false, precision = 8, scale = 4)
  var score: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RETRIEVED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "asr_job", schema = "aiexec")
class AiExecAsrJob(
  hospitalId: UUID,
  @Column(name = "run_id")
  var runId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "audio_ref", length = 240)
  var audioRef: String? = null,
  @Column(name = "transcript", columnDefinition = "text")
  var transcript: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "execution_audit", schema = "aiexec")
class AiExecAudit(
  hospitalId: UUID,
  @Column(name = "run_id")
  var runId: UUID? = null,
  @Column(name = "action", nullable = false, length = 80)
  var action: String,
  @Column(name = "actor_id")
  var actorId: UUID? = null,
  @Column(name = "detail", columnDefinition = "text")
  var detail: String? = null,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
