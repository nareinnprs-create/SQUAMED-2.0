package com.squamed.core.printengine.repository

import com.squamed.core.printengine.domain.PrintEngineJob
import com.squamed.core.printengine.domain.PrintEngineMisExport
import com.squamed.core.printengine.domain.PrintEngineReportRun
import com.squamed.core.printengine.domain.PrintEngineScheduledReport
import com.squamed.core.printengine.domain.PrintEngineStatutoryItem
import com.squamed.core.printengine.domain.PrintEngineTemplate
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PrintEngineTemplateRepository : JpaRepository<PrintEngineTemplate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PrintEngineTemplate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PrintEngineTemplate?
}

interface PrintEngineJobRepository : JpaRepository<PrintEngineJob, UUID> {
  fun findByHospitalIdOrderByRequestedAtDesc(hospitalId: UUID): List<PrintEngineJob>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PrintEngineJob?
}

interface PrintEngineStatutoryRepository : JpaRepository<PrintEngineStatutoryItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PrintEngineStatutoryItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PrintEngineStatutoryItem?
}

interface PrintEngineScheduledReportRepository : JpaRepository<PrintEngineScheduledReport, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PrintEngineScheduledReport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PrintEngineScheduledReport?
}

interface PrintEngineReportRunRepository : JpaRepository<PrintEngineReportRun, UUID> {
  fun findByHospitalIdOrderByRanAtDesc(hospitalId: UUID): List<PrintEngineReportRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PrintEngineReportRun?
}

interface PrintEngineMisExportRepository : JpaRepository<PrintEngineMisExport, UUID> {
  fun findByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): List<PrintEngineMisExport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PrintEngineMisExport?
}
