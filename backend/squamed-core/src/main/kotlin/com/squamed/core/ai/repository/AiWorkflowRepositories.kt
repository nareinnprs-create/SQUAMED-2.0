package com.squamed.core.ai.repository

import com.squamed.core.ai.domain.AiForecastInsight
import com.squamed.core.ai.domain.AiModelEvaluation
import com.squamed.core.ai.domain.AiOutputRecord
import com.squamed.core.ai.domain.AiValidationRun
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AiOutputRecordRepository : JpaRepository<AiOutputRecord, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiOutputRecord?

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiOutputRecord>

  fun findByHospitalIdAndOutputTypeOrderByCreatedAtDesc(
    hospitalId: UUID,
    outputType: String,
  ): List<AiOutputRecord>

  fun findByHospitalIdAndHumanReviewStatusOrderByCreatedAtDesc(
    hospitalId: UUID,
    humanReviewStatus: String,
  ): List<AiOutputRecord>

  fun findByHospitalIdAndWorklistOrderByCreatedAtDesc(
    hospitalId: UUID,
    worklist: String,
  ): List<AiOutputRecord>
}

interface AiModelEvaluationRepository : JpaRepository<AiModelEvaluation, UUID> {
  fun findByHospitalIdOrderByEvaluatedAtDesc(hospitalId: UUID): List<AiModelEvaluation>

  fun findByHospitalIdAndModelKeyOrderByEvaluatedAtDesc(
    hospitalId: UUID,
    modelKey: String,
  ): List<AiModelEvaluation>
}

interface AiValidationRunRepository : JpaRepository<AiValidationRun, UUID> {
  fun findByHospitalIdOrderByRunAtDesc(hospitalId: UUID): List<AiValidationRun>

  fun findByHospitalIdAndModelKeyOrderByRunAtDesc(
    hospitalId: UUID,
    modelKey: String,
  ): List<AiValidationRun>
}

interface AiForecastInsightRepository : JpaRepository<AiForecastInsight, UUID> {
  fun findTopByHospitalIdAndForecastTypeOrderByGeneratedAtDesc(
    hospitalId: UUID,
    forecastType: String,
  ): AiForecastInsight?

  fun findByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): List<AiForecastInsight>

  fun findByHospitalIdAndForecastTypeOrderByGeneratedAtDesc(
    hospitalId: UUID,
    forecastType: String,
  ): List<AiForecastInsight>
}
