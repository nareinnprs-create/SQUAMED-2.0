package com.squamed.core.terminology.repository

import com.squamed.core.terminology.domain.TermCodeSystem
import com.squamed.core.terminology.domain.TermConceptMap
import com.squamed.core.terminology.domain.TermDicomStudy
import com.squamed.core.terminology.domain.TermFhirResourceRecord
import com.squamed.core.terminology.domain.TermHl7MessageLog
import com.squamed.core.terminology.domain.TermIheDocument
import com.squamed.core.terminology.domain.TermNamasteMapping
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface TermCodeSystemRepository : JpaRepository<TermCodeSystem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<TermCodeSystem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TermCodeSystem?

  fun existsByHospitalIdAndCode(
    hospitalId: UUID,
    code: String,
  ): Boolean
}

interface TermConceptMapRepository : JpaRepository<TermConceptMap, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<TermConceptMap>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TermConceptMap?
}

interface TermFhirResourceRecordRepository : JpaRepository<TermFhirResourceRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<TermFhirResourceRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TermFhirResourceRecord?
}

interface TermHl7MessageLogRepository : JpaRepository<TermHl7MessageLog, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<TermHl7MessageLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TermHl7MessageLog?
}

interface TermDicomStudyRepository : JpaRepository<TermDicomStudy, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<TermDicomStudy>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TermDicomStudy?
}

interface TermIheDocumentRepository : JpaRepository<TermIheDocument, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<TermIheDocument>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TermIheDocument?
}

interface TermNamasteMappingRepository : JpaRepository<TermNamasteMapping, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<TermNamasteMapping>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TermNamasteMapping?
}
