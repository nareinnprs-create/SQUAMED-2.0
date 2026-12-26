package com.squamed.core.imagingops.repository

import com.squamed.core.imagingops.domain.ImagingOpsAiRoute
import com.squamed.core.imagingops.domain.ImagingOpsContrastConsent
import com.squamed.core.imagingops.domain.ImagingOpsDicomViewerSession
import com.squamed.core.imagingops.domain.ImagingOpsDoseRecord
import com.squamed.core.imagingops.domain.ImagingOpsPacsConnection
import com.squamed.core.imagingops.domain.ImagingOpsRadiologyReport
import com.squamed.core.imagingops.domain.ImagingOpsRisWorklistItem
import com.squamed.core.imagingops.domain.ImagingOpsTeleradiologyConsult
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ImagingOpsPacsConnectionRepository : JpaRepository<ImagingOpsPacsConnection, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ImagingOpsPacsConnection>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ImagingOpsPacsConnection?
}

interface ImagingOpsRisWorklistItemRepository : JpaRepository<ImagingOpsRisWorklistItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ImagingOpsRisWorklistItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ImagingOpsRisWorklistItem?
}

interface ImagingOpsDicomViewerSessionRepository : JpaRepository<ImagingOpsDicomViewerSession, UUID> {
  fun findByHospitalIdOrderByOpenedAtDesc(hospitalId: UUID): List<ImagingOpsDicomViewerSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ImagingOpsDicomViewerSession?
}

interface ImagingOpsRadiologyReportRepository : JpaRepository<ImagingOpsRadiologyReport, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ImagingOpsRadiologyReport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ImagingOpsRadiologyReport?
}

interface ImagingOpsTeleradiologyConsultRepository : JpaRepository<ImagingOpsTeleradiologyConsult, UUID> {
  fun findByHospitalIdOrderBySentAtDesc(hospitalId: UUID): List<ImagingOpsTeleradiologyConsult>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ImagingOpsTeleradiologyConsult?
}

interface ImagingOpsDoseRecordRepository : JpaRepository<ImagingOpsDoseRecord, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<ImagingOpsDoseRecord>
}

interface ImagingOpsContrastConsentRepository : JpaRepository<ImagingOpsContrastConsent, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ImagingOpsContrastConsent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ImagingOpsContrastConsent?
}

interface ImagingOpsAiRouteRepository : JpaRepository<ImagingOpsAiRoute, UUID> {
  fun findByHospitalIdOrderByRoutedAtDesc(hospitalId: UUID): List<ImagingOpsAiRoute>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ImagingOpsAiRoute?
}
