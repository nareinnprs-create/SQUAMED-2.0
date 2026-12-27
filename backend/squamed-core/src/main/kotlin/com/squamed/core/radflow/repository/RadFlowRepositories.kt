package com.squamed.core.radflow.repository

import com.squamed.core.radflow.domain.RadFlowAcquisition
import com.squamed.core.radflow.domain.RadFlowDicomLink
import com.squamed.core.radflow.domain.RadFlowReadingSession
import com.squamed.core.radflow.domain.RadFlowReportDraft
import com.squamed.core.radflow.domain.RadFlowTeleradHandoff
import com.squamed.core.radflow.domain.RadFlowWorklistEntry
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface RadFlowWorklistRepository : JpaRepository<RadFlowWorklistEntry, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RadFlowWorklistEntry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RadFlowWorklistEntry?
}

interface RadFlowAcquisitionRepository : JpaRepository<RadFlowAcquisition, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RadFlowAcquisition>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RadFlowAcquisition?
}

interface RadFlowReadingSessionRepository : JpaRepository<RadFlowReadingSession, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RadFlowReadingSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RadFlowReadingSession?
}

interface RadFlowReportDraftRepository : JpaRepository<RadFlowReportDraft, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RadFlowReportDraft>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RadFlowReportDraft?
}

interface RadFlowDicomLinkRepository : JpaRepository<RadFlowDicomLink, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RadFlowDicomLink>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RadFlowDicomLink?
}

interface RadFlowTeleradHandoffRepository : JpaRepository<RadFlowTeleradHandoff, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RadFlowTeleradHandoff>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RadFlowTeleradHandoff?
}
