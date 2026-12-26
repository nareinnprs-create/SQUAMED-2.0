package com.squamed.core.clinicalchart.repository

import com.squamed.core.clinicalchart.domain.ClinChartAlert
import com.squamed.core.clinicalchart.domain.ClinChartCareTeamMember
import com.squamed.core.clinicalchart.domain.ClinChartDischargeChecklist
import com.squamed.core.clinicalchart.domain.ClinChartDocument
import com.squamed.core.clinicalchart.domain.ClinChartNote
import com.squamed.core.clinicalchart.domain.ClinChartOrder
import com.squamed.core.clinicalchart.domain.ClinChartReferralLetter
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ClinChartNoteRepository : JpaRepository<ClinChartNote, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinChartNote>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinChartNote?
}

interface ClinChartOrderRepository : JpaRepository<ClinChartOrder, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinChartOrder>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinChartOrder?
}

interface ClinChartAlertRepository : JpaRepository<ClinChartAlert, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinChartAlert>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinChartAlert?
}

interface ClinChartCareTeamMemberRepository : JpaRepository<ClinChartCareTeamMember, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinChartCareTeamMember>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinChartCareTeamMember?
}

interface ClinChartDocumentRepository : JpaRepository<ClinChartDocument, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinChartDocument>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinChartDocument?
}

interface ClinChartDischargeChecklistRepository : JpaRepository<ClinChartDischargeChecklist, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinChartDischargeChecklist>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinChartDischargeChecklist?
}

interface ClinChartReferralLetterRepository : JpaRepository<ClinChartReferralLetter, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinChartReferralLetter>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinChartReferralLetter?
}
