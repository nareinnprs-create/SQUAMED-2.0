package com.squamed.core.qms.repository

import com.squamed.core.qms.domain.AuditTemplate
import com.squamed.core.qms.domain.AuditTemplateItem
import com.squamed.core.qms.domain.CapaAction
import com.squamed.core.qms.domain.ClinicalAudit
import com.squamed.core.qms.domain.MockAudit
import com.squamed.core.qms.domain.MockAuditItem
import com.squamed.core.qms.domain.NabhIndicator
import com.squamed.core.qms.domain.RegulatoryPack
import com.squamed.core.qms.domain.SopDocument
import com.squamed.core.qms.domain.TrainingRecord
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface CapaActionRepository : JpaRepository<CapaAction, UUID> {
  fun findByCapaIdOrderByCreatedAtAsc(capaId: UUID): List<CapaAction>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CapaAction?
}

interface NabhIndicatorRepository : JpaRepository<NabhIndicator, UUID> {
  fun findByActiveTrueOrderByCodeAsc(): List<NabhIndicator>
}

interface AuditTemplateRepository : JpaRepository<AuditTemplate, UUID> {
  fun findByHospitalIdIsNullOrHospitalIdOrderByCodeAsc(hospitalId: UUID): List<AuditTemplate>

  @org.springframework.data.jpa.repository.Query(
    "select t from AuditTemplate t where t.id = :id and (t.hospitalId is null or t.hospitalId = :hospitalId)",
  )
  fun findByIdAndHospitalIdIsNullOrHospitalId(
    @org.springframework.data.repository.query.Param("id") id: UUID,
    @org.springframework.data.repository.query.Param("hospitalId") hospitalId: UUID,
  ): AuditTemplate?

  fun findByHospitalIdAndCode(
    hospitalId: UUID,
    code: String,
  ): List<AuditTemplate>
}

interface AuditTemplateItemRepository : JpaRepository<AuditTemplateItem, UUID> {
  fun findByTemplateIdOrderByCreatedAtAsc(templateId: UUID): List<AuditTemplateItem>
}

interface MockAuditRepository : JpaRepository<MockAudit, UUID> {
  fun findByHospitalIdOrderByScheduledOnDesc(hospitalId: UUID): List<MockAudit>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MockAudit?
}

interface MockAuditItemRepository : JpaRepository<MockAuditItem, UUID> {
  fun findByMockAuditIdOrderByCreatedAtAsc(mockAuditId: UUID): List<MockAuditItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MockAuditItem?
}

interface SopDocumentRepository : JpaRepository<SopDocument, UUID> {
  fun findByHospitalIdOrderByCodeAscDocVersionDesc(hospitalId: UUID): List<SopDocument>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SopDocument?

  fun findByHospitalIdAndCodeOrderByDocVersionDesc(
    hospitalId: UUID,
    code: String,
  ): List<SopDocument>
}

interface TrainingRecordRepository : JpaRepository<TrainingRecord, UUID> {
  fun findByHospitalIdOrderByCompletedOnDesc(hospitalId: UUID): List<TrainingRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TrainingRecord?
}

interface ClinicalAuditRepository : JpaRepository<ClinicalAudit, UUID> {
  fun findByHospitalIdOrderByReviewedOnDesc(hospitalId: UUID): List<ClinicalAudit>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinicalAudit?
}

interface RegulatoryPackRepository : JpaRepository<RegulatoryPack, UUID> {
  fun findByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): List<RegulatoryPack>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RegulatoryPack?
}

interface NabhIndicatorValueRepository : JpaRepository<com.squamed.core.qms.domain.NabhIndicatorValue, UUID> {
  fun findByHospitalIdOrderByComputedAtDesc(hospitalId: UUID): List<com.squamed.core.qms.domain.NabhIndicatorValue>

  fun findByHospitalIdAndIndicatorCodeOrderByComputedAtDesc(
    hospitalId: UUID,
    indicatorCode: String,
  ): List<com.squamed.core.qms.domain.NabhIndicatorValue>
}

interface NabhEvidenceRepository : JpaRepository<com.squamed.core.qms.domain.NabhEvidence, UUID> {
  fun findByHospitalIdOrderByCapturedAtDesc(hospitalId: UUID): List<com.squamed.core.qms.domain.NabhEvidence>

  fun findByHospitalIdAndIndicatorCodeOrderByCapturedAtDesc(
    hospitalId: UUID,
    indicatorCode: String,
  ): List<com.squamed.core.qms.domain.NabhEvidence>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): com.squamed.core.qms.domain.NabhEvidence?
}
