package com.squamed.core.clinicalpath.repository

import com.squamed.core.clinicalpath.domain.ClinPathCdsOverrideLog
import com.squamed.core.clinicalpath.domain.ClinPathCdsRule
import com.squamed.core.clinicalpath.domain.ClinPathClinicalPathway
import com.squamed.core.clinicalpath.domain.ClinPathHazardLog
import com.squamed.core.clinicalpath.domain.ClinPathNoteTemplate
import com.squamed.core.clinicalpath.domain.ClinPathOrderSetLine
import com.squamed.core.clinicalpath.domain.ClinPathOrderSetTemplate
import com.squamed.core.clinicalpath.domain.ClinPathPathwayStep
import com.squamed.core.clinicalpath.domain.ClinPathPostMarketSurveillance
import com.squamed.core.clinicalpath.domain.ClinPathSafetyCase
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ClinPathClinicalPathwayRepository : JpaRepository<ClinPathClinicalPathway, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinPathClinicalPathway>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinPathClinicalPathway?
}

interface ClinPathPathwayStepRepository : JpaRepository<ClinPathPathwayStep, UUID> {
  fun findByHospitalIdOrderByStepOrderAsc(hospitalId: UUID): List<ClinPathPathwayStep>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinPathPathwayStep?
}

interface ClinPathOrderSetTemplateRepository : JpaRepository<ClinPathOrderSetTemplate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinPathOrderSetTemplate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinPathOrderSetTemplate?
}

interface ClinPathOrderSetLineRepository : JpaRepository<ClinPathOrderSetLine, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinPathOrderSetLine>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinPathOrderSetLine?
}

interface ClinPathCdsRuleRepository : JpaRepository<ClinPathCdsRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinPathCdsRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinPathCdsRule?
}

interface ClinPathCdsOverrideLogRepository : JpaRepository<ClinPathCdsOverrideLog, UUID> {
  fun findByHospitalIdOrderByOverriddenAtDesc(hospitalId: UUID): List<ClinPathCdsOverrideLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinPathCdsOverrideLog?
}

interface ClinPathSafetyCaseRepository : JpaRepository<ClinPathSafetyCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinPathSafetyCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinPathSafetyCase?
}

interface ClinPathHazardLogRepository : JpaRepository<ClinPathHazardLog, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinPathHazardLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinPathHazardLog?
}

interface ClinPathPostMarketSurveillanceRepository : JpaRepository<ClinPathPostMarketSurveillance, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinPathPostMarketSurveillance>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinPathPostMarketSurveillance?
}

interface ClinPathNoteTemplateRepository : JpaRepository<ClinPathNoteTemplate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinPathNoteTemplate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinPathNoteTemplate?
}
