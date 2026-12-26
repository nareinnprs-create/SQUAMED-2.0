package com.squamed.core.aiprod.repository

import com.squamed.core.aiprod.domain.AiProdAgentSandboxRun
import com.squamed.core.aiprod.domain.AiProdAiFeedback
import com.squamed.core.aiprod.domain.AiProdAsrSession
import com.squamed.core.aiprod.domain.AiProdDeploymentTarget
import com.squamed.core.aiprod.domain.AiProdDriftMetric
import com.squamed.core.aiprod.domain.AiProdEvalCase
import com.squamed.core.aiprod.domain.AiProdEvalDataset
import com.squamed.core.aiprod.domain.AiProdEvalResult
import com.squamed.core.aiprod.domain.AiProdPromptTemplate
import com.squamed.core.aiprod.domain.AiProdRagCitation
import com.squamed.core.aiprod.domain.AiProdRagQuery
import com.squamed.core.aiprod.domain.AiProdRollbackEvent
import com.squamed.core.aiprod.domain.AiProdShadowRun
import com.squamed.core.aiprod.domain.AiProdTranscriptSegment
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AiProdAsrSessionRepository : JpaRepository<AiProdAsrSession, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiProdAsrSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiProdAsrSession?
}

interface AiProdTranscriptSegmentRepository : JpaRepository<AiProdTranscriptSegment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiProdTranscriptSegment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiProdTranscriptSegment?
}

interface AiProdRagQueryRepository : JpaRepository<AiProdRagQuery, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiProdRagQuery>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiProdRagQuery?
}

interface AiProdRagCitationRepository : JpaRepository<AiProdRagCitation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiProdRagCitation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiProdRagCitation?
}

interface AiProdEvalDatasetRepository : JpaRepository<AiProdEvalDataset, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiProdEvalDataset>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiProdEvalDataset?
}

interface AiProdEvalCaseRepository : JpaRepository<AiProdEvalCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiProdEvalCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiProdEvalCase?
}

interface AiProdEvalResultRepository : JpaRepository<AiProdEvalResult, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiProdEvalResult>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiProdEvalResult?
}

interface AiProdDriftMetricRepository : JpaRepository<AiProdDriftMetric, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiProdDriftMetric>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiProdDriftMetric?
}

interface AiProdShadowRunRepository : JpaRepository<AiProdShadowRun, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiProdShadowRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiProdShadowRun?
}

interface AiProdAiFeedbackRepository : JpaRepository<AiProdAiFeedback, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiProdAiFeedback>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiProdAiFeedback?
}

interface AiProdPromptTemplateRepository : JpaRepository<AiProdPromptTemplate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiProdPromptTemplate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiProdPromptTemplate?
}

interface AiProdDeploymentTargetRepository : JpaRepository<AiProdDeploymentTarget, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiProdDeploymentTarget>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiProdDeploymentTarget?
}

interface AiProdAgentSandboxRunRepository : JpaRepository<AiProdAgentSandboxRun, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiProdAgentSandboxRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiProdAgentSandboxRun?
}

interface AiProdRollbackEventRepository : JpaRepository<AiProdRollbackEvent, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiProdRollbackEvent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiProdRollbackEvent?
}
