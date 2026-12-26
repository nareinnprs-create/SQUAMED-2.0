package com.squamed.core.clincontent.repository

import com.squamed.core.clincontent.domain.ClinContentApproval
import com.squamed.core.clincontent.domain.ClinContentDischargeTemplate
import com.squamed.core.clincontent.domain.ClinContentGuideline
import com.squamed.core.clincontent.domain.ClinContentNoteTemplate
import com.squamed.core.clincontent.domain.ClinContentOrderPack
import com.squamed.core.clincontent.domain.ClinContentOrderPackItem
import com.squamed.core.clincontent.domain.ClinContentPatientEducationAsset
import com.squamed.core.clincontent.domain.ClinContentTranslation
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ClinContentGuidelineRepository : JpaRepository<ClinContentGuideline, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinContentGuideline>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinContentGuideline?
}

interface ClinContentOrderPackRepository : JpaRepository<ClinContentOrderPack, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinContentOrderPack>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinContentOrderPack?
}

interface ClinContentOrderPackItemRepository : JpaRepository<ClinContentOrderPackItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinContentOrderPackItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinContentOrderPackItem?
}

interface ClinContentNoteTemplateRepository : JpaRepository<ClinContentNoteTemplate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinContentNoteTemplate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinContentNoteTemplate?
}

interface ClinContentDischargeTemplateRepository : JpaRepository<ClinContentDischargeTemplate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinContentDischargeTemplate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinContentDischargeTemplate?
}

interface ClinContentPatientEducationAssetRepository : JpaRepository<ClinContentPatientEducationAsset, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinContentPatientEducationAsset>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinContentPatientEducationAsset?
}

interface ClinContentTranslationRepository : JpaRepository<ClinContentTranslation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinContentTranslation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinContentTranslation?
}

interface ClinContentApprovalRepository : JpaRepository<ClinContentApproval, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinContentApproval>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinContentApproval?
}
