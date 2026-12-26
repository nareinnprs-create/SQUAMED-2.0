package com.squamed.core.aiexec.repository

import com.squamed.core.aiexec.domain.AiExecAsrJob
import com.squamed.core.aiexec.domain.AiExecAudit
import com.squamed.core.aiexec.domain.AiExecProvider
import com.squamed.core.aiexec.domain.AiExecRagChunk
import com.squamed.core.aiexec.domain.AiExecRagDocument
import com.squamed.core.aiexec.domain.AiExecRetrieval
import com.squamed.core.aiexec.domain.AiExecRun
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AiExecProviderRepository : JpaRepository<AiExecProvider, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiExecProvider>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiExecProvider?

  fun findByHospitalIdAndProviderCode(
    hospitalId: UUID,
    providerCode: String,
  ): AiExecProvider?
}

interface AiExecRunRepository : JpaRepository<AiExecRun, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiExecRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiExecRun?

  fun countByHospitalIdAndStatus(
    hospitalId: UUID,
    status: String,
  ): Long
}

interface AiExecRagDocumentRepository : JpaRepository<AiExecRagDocument, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiExecRagDocument>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiExecRagDocument?

  fun findByHospitalIdAndDocCode(
    hospitalId: UUID,
    docCode: String,
  ): AiExecRagDocument?
}

interface AiExecRagChunkRepository : JpaRepository<AiExecRagChunk, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiExecRagChunk>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiExecRagChunk?

  fun countByHospitalIdAndStatus(
    hospitalId: UUID,
    status: String,
  ): Long
}

interface AiExecRetrievalRepository : JpaRepository<AiExecRetrieval, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiExecRetrieval>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiExecRetrieval?
}

interface AiExecAsrJobRepository : JpaRepository<AiExecAsrJob, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiExecAsrJob>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiExecAsrJob?

  fun countByHospitalIdAndStatus(
    hospitalId: UUID,
    status: String,
  ): Long
}

interface AiExecAuditRepository : JpaRepository<AiExecAudit, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<AiExecAudit>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiExecAudit?
}
