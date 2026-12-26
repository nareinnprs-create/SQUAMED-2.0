package com.squamed.core.ai2027.repository

import com.squamed.core.ai2027.domain.Ai2027AmbientSession
import com.squamed.core.ai2027.domain.Ai2027ClinicalLetterDraft
import com.squamed.core.ai2027.domain.Ai2027CopilotQuery
import com.squamed.core.ai2027.domain.Ai2027HandoverSummary
import com.squamed.core.ai2027.domain.Ai2027ImagingAiRoute
import com.squamed.core.ai2027.domain.Ai2027PatientEngagementRun
import com.squamed.core.ai2027.domain.Ai2027SepsisScore
import com.squamed.core.ai2027.domain.Ai2027TriagePrediction
import com.squamed.core.ai2027.domain.Ai2027TrialMatch
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface Ai2027AmbientSessionRepository : JpaRepository<Ai2027AmbientSession, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Ai2027AmbientSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Ai2027AmbientSession?
}

interface Ai2027CopilotQueryRepository : JpaRepository<Ai2027CopilotQuery, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Ai2027CopilotQuery>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Ai2027CopilotQuery?
}

interface Ai2027HandoverSummaryRepository : JpaRepository<Ai2027HandoverSummary, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Ai2027HandoverSummary>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Ai2027HandoverSummary?
}

interface Ai2027TriagePredictionRepository : JpaRepository<Ai2027TriagePrediction, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Ai2027TriagePrediction>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Ai2027TriagePrediction?
}

interface Ai2027SepsisScoreRepository : JpaRepository<Ai2027SepsisScore, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Ai2027SepsisScore>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Ai2027SepsisScore?
}

interface Ai2027ClinicalLetterDraftRepository : JpaRepository<Ai2027ClinicalLetterDraft, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Ai2027ClinicalLetterDraft>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Ai2027ClinicalLetterDraft?
}

interface Ai2027PatientEngagementRunRepository : JpaRepository<Ai2027PatientEngagementRun, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Ai2027PatientEngagementRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Ai2027PatientEngagementRun?
}

interface Ai2027TrialMatchRepository : JpaRepository<Ai2027TrialMatch, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Ai2027TrialMatch>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Ai2027TrialMatch?
}

interface Ai2027ImagingAiRouteRepository : JpaRepository<Ai2027ImagingAiRoute, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Ai2027ImagingAiRoute>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Ai2027ImagingAiRoute?
}
