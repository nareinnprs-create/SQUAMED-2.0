package com.squamed.core.printengine.api

import com.squamed.core.printengine.domain.PrintEngineJob
import com.squamed.core.printengine.domain.PrintEngineMisExport
import com.squamed.core.printengine.domain.PrintEngineReportRun
import com.squamed.core.printengine.domain.PrintEngineScheduledReport
import com.squamed.core.printengine.domain.PrintEngineStatutoryItem
import com.squamed.core.printengine.domain.PrintEngineTemplate
import java.time.Instant
import java.util.UUID

data class PrintEngineTemplateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val templateCode: String,
  val name: String,
  val printType: String,
  val paperSize: String,
  val bodyHtml: String?,
  val version: Long,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PrintEngineTemplate) =
      PrintEngineTemplateDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        templateCode = entity.templateCode,
        name = entity.name,
        printType = entity.printType,
        paperSize = entity.paperSize,
        bodyHtml = entity.bodyHtml,
        version = entity.version,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PrintEngineTemplateRequest(
  val templateCode: String? = null,
  val name: String? = null,
  val printType: String? = null,
  val paperSize: String? = null,
  val bodyHtml: String? = null,
  val status: String? = null,
)

data class PrintEngineStatusRequest(
  val status: String? = null,
)

data class PrintEngineJobDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val templateCode: String,
  val referenceRef: String?,
  val payloadJson: String?,
  val status: String,
  val requestedBy: UUID?,
  val requestedAt: Instant?,
  val completedAt: Instant?,
  val fileRef: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PrintEngineJob) =
      PrintEngineJobDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        templateCode = entity.templateCode,
        referenceRef = entity.referenceRef,
        payloadJson = entity.payloadJson,
        status = entity.status,
        requestedBy = entity.requestedBy,
        requestedAt = entity.requestedAt,
        completedAt = entity.completedAt,
        fileRef = entity.fileRef,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PrintEngineJobRequest(
  val templateCode: String? = null,
  val referenceRef: String? = null,
  val payloadJson: String? = null,
  val status: String? = null,
  val requestedBy: UUID? = null,
  val fileRef: String? = null,
)

data class PrintEngineJobStatusRequest(
  val status: String? = null,
  val fileRef: String? = null,
)

data class PrintEngineStatutoryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val printCode: String,
  val title: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PrintEngineStatutoryItem) =
      PrintEngineStatutoryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        printCode = entity.printCode,
        title = entity.title,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PrintEngineStatutoryRequest(
  val printCode: String? = null,
  val title: String? = null,
  val status: String? = null,
)

data class PrintEngineScheduledReportDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val reportCode: String,
  val name: String,
  val cronExpr: String?,
  val format: String,
  val status: String,
  val lastRunAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PrintEngineScheduledReport) =
      PrintEngineScheduledReportDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        reportCode = entity.reportCode,
        name = entity.name,
        cronExpr = entity.cronExpr,
        format = entity.format,
        status = entity.status,
        lastRunAt = entity.lastRunAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PrintEngineScheduledReportRequest(
  val reportCode: String? = null,
  val name: String? = null,
  val cronExpr: String? = null,
  val format: String? = null,
  val status: String? = null,
)

data class PrintEngineReportRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val scheduledReportId: UUID?,
  val period: String,
  val status: String,
  val outputRef: String?,
  val ranAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PrintEngineReportRun) =
      PrintEngineReportRunDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        scheduledReportId = entity.scheduledReportId,
        period = entity.period,
        status = entity.status,
        outputRef = entity.outputRef,
        ranAt = entity.ranAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PrintEngineReportRunRequest(
  val scheduledReportId: UUID? = null,
  val period: String? = null,
  val status: String? = null,
  val outputRef: String? = null,
)

data class PrintEngineMisExportDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val period: String,
  val payloadJson: String?,
  val status: String,
  val generatedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PrintEngineMisExport) =
      PrintEngineMisExportDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        period = entity.period,
        payloadJson = entity.payloadJson,
        status = entity.status,
        generatedAt = entity.generatedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PrintEngineMisExportRequest(
  val period: String? = null,
  val payloadJson: String? = null,
  val status: String? = null,
)
