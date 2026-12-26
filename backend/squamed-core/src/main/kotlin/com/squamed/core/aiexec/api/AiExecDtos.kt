package com.squamed.core.aiexec.api

import com.squamed.core.aiexec.domain.AiExecAsrJob
import com.squamed.core.aiexec.domain.AiExecAudit
import com.squamed.core.aiexec.domain.AiExecProvider
import com.squamed.core.aiexec.domain.AiExecRagChunk
import com.squamed.core.aiexec.domain.AiExecRagDocument
import com.squamed.core.aiexec.domain.AiExecRetrieval
import com.squamed.core.aiexec.domain.AiExecRun
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class AiExecProviderDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val providerCode: String,
  val providerType: String,
  val endpointUrl: String?,
  val modelName: String?,
  val credentialRef: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiExecProvider) =
      AiExecProviderDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        providerCode = entity.providerCode,
        providerType = entity.providerType,
        endpointUrl = entity.endpointUrl,
        modelName = entity.modelName,
        credentialRef = entity.credentialRef,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiExecProviderRequest(
  val providerCode: String? = null,
  val providerType: String? = null,
  val endpointUrl: String? = null,
  val modelName: String? = null,
  val credentialRef: String? = null,
  val status: String? = null,
)

data class AiExecProviderStatusRequest(
  val status: String? = null,
)

data class AiExecRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val providerId: UUID?,
  val runType: String,
  val inputRef: String?,
  val inputText: String?,
  val outputText: String?,
  val status: String,
  val latencyMs: Int?,
  val tokens: Int?,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiExecRun) =
      AiExecRunDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        providerId = entity.providerId,
        runType = entity.runType,
        inputRef = entity.inputRef,
        inputText = entity.inputText,
        outputText = entity.outputText,
        status = entity.status,
        latencyMs = entity.latencyMs,
        tokens = entity.tokens,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiExecRunRequest(
  val providerId: UUID? = null,
  val runType: String? = null,
  val inputRef: String? = null,
  val inputText: String? = null,
)

data class AiExecRunStatusRequest(
  val status: String? = null,
  val outputText: String? = null,
)

data class AiExecRagDocumentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val docCode: String,
  val title: String,
  val sourceRef: String?,
  val content: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiExecRagDocument) =
      AiExecRagDocumentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        docCode = entity.docCode,
        title = entity.title,
        sourceRef = entity.sourceRef,
        content = entity.content,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiExecRagDocumentRequest(
  val docCode: String? = null,
  val title: String? = null,
  val sourceRef: String? = null,
  val content: String? = null,
  val status: String? = null,
)

data class AiExecRagDocumentStatusRequest(
  val status: String? = null,
)

data class AiExecRagChunkDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val documentId: UUID?,
  val chunkNo: Int,
  val chunkText: String?,
  val tokenCount: Int?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiExecRagChunk) =
      AiExecRagChunkDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        documentId = entity.documentId,
        chunkNo = entity.chunkNo,
        chunkText = entity.chunkText,
        tokenCount = entity.tokenCount,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiExecRagChunkRequest(
  val documentId: UUID? = null,
  val chunkNo: Int? = null,
  val chunkText: String? = null,
  val tokenCount: Int? = null,
)

data class AiExecRetrievalDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val runId: UUID?,
  val chunkId: UUID?,
  val score: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiExecRetrieval) =
      AiExecRetrievalDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        runId = entity.runId,
        chunkId = entity.chunkId,
        score = entity.score,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiExecRetrievalRequest(
  val runId: UUID? = null,
  val chunkId: UUID? = null,
  val queryText: String? = null,
  val score: BigDecimal? = null,
  val status: String? = null,
)

data class AiExecAsrJobDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val runId: UUID?,
  val patientId: UUID?,
  val languageCode: String,
  val audioRef: String?,
  val transcript: String?,
  val status: String,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiExecAsrJob) =
      AiExecAsrJobDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        runId = entity.runId,
        patientId = entity.patientId,
        languageCode = entity.languageCode,
        audioRef = entity.audioRef,
        transcript = entity.transcript,
        status = entity.status,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiExecAsrJobRequest(
  val runId: UUID? = null,
  val patientId: UUID? = null,
  val languageCode: String? = null,
  val audioRef: String? = null,
  val inputText: String? = null,
)

data class AiExecAsrJobStatusRequest(
  val status: String? = null,
  val transcript: String? = null,
)

data class AiExecAuditDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val runId: UUID?,
  val action: String,
  val actorId: UUID?,
  val detail: String?,
  val occurredAt: Instant?,
) {
  companion object {
    fun from(entity: AiExecAudit) =
      AiExecAuditDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        runId = entity.runId,
        action = entity.action,
        actorId = entity.actorId,
        detail = entity.detail,
        occurredAt = entity.occurredAt,
      )
  }
}
