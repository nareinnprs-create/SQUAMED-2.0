package com.squamed.core.printengine.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.printengine.api.PrintEngineJobDto
import com.squamed.core.printengine.api.PrintEngineJobRequest
import com.squamed.core.printengine.api.PrintEngineJobStatusRequest
import com.squamed.core.printengine.api.PrintEngineMisExportDto
import com.squamed.core.printengine.api.PrintEngineMisExportRequest
import com.squamed.core.printengine.api.PrintEngineReportRunDto
import com.squamed.core.printengine.api.PrintEngineReportRunRequest
import com.squamed.core.printengine.api.PrintEngineScheduledReportDto
import com.squamed.core.printengine.api.PrintEngineScheduledReportRequest
import com.squamed.core.printengine.api.PrintEngineStatusRequest
import com.squamed.core.printengine.api.PrintEngineStatutoryDto
import com.squamed.core.printengine.api.PrintEngineStatutoryRequest
import com.squamed.core.printengine.api.PrintEngineTemplateDto
import com.squamed.core.printengine.api.PrintEngineTemplateRequest
import com.squamed.core.printengine.domain.PrintEngineJob
import com.squamed.core.printengine.domain.PrintEngineMisExport
import com.squamed.core.printengine.domain.PrintEngineReportRun
import com.squamed.core.printengine.domain.PrintEngineScheduledReport
import com.squamed.core.printengine.domain.PrintEngineStatutoryItem
import com.squamed.core.printengine.domain.PrintEngineTemplate
import com.squamed.core.printengine.repository.PrintEngineJobRepository
import com.squamed.core.printengine.repository.PrintEngineMisExportRepository
import com.squamed.core.printengine.repository.PrintEngineReportRunRepository
import com.squamed.core.printengine.repository.PrintEngineScheduledReportRepository
import com.squamed.core.printengine.repository.PrintEngineStatutoryRepository
import com.squamed.core.printengine.repository.PrintEngineTemplateRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class PrintEngineService(
  private val templateRepository: PrintEngineTemplateRepository,
  private val jobRepository: PrintEngineJobRepository,
  private val statutoryRepository: PrintEngineStatutoryRepository,
  private val scheduledReportRepository: PrintEngineScheduledReportRepository,
  private val reportRunRepository: PrintEngineReportRunRepository,
  private val misExportRepository: PrintEngineMisExportRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val TEMPLATE_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val PRINT_TYPES = setOf("INVOICE", "RECEIPT", "DISCHARGE", "CONSENT", "STATUTORY", "LABEL", "REPORT")
    val JOB_STATUSES = setOf("QUEUED", "PRINTED", "FAILED")
    val STATUTORY_CODES = setOf("MLC", "PCPNDT_FORM_F", "PCPNDT_FORM_III", "BMW", "NDPS", "AERB", "BIRTH_DEATH", "IDSP", "NABH")
    val STATUTORY_STATUSES = setOf("ACTIVE", "INACTIVE")
    val SCHEDULED_STATUSES = setOf("ACTIVE", "INACTIVE")
    val REPORT_RUN_STATUSES = setOf("QUEUED", "COMPLETED", "FAILED")
    val MIS_STATUSES = setOf("GENERATED", "PUBLISHED")
  }

  // --- Templates -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun templates(
    hospitalId: UUID,
    status: String?,
    printType: String?,
  ): List<PrintEngineTemplateDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TEMPLATE_STATUSES) { "PRINTENGINE_TEMPLATE_STATUS_INVALID" }
    val type = printType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in PRINT_TYPES) { "PRINTENGINE_TEMPLATE_TYPE_INVALID" }
    return templateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.printType == type }
      .map { PrintEngineTemplateDto.from(it) }
  }

  @Transactional
  fun createTemplate(
    hospitalId: UUID,
    req: PrintEngineTemplateRequest,
  ): PrintEngineTemplateDto {
    val code = req.templateCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "PRINTENGINE_TEMPLATE_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "PRINTENGINE_TEMPLATE_NAME_INVALID" }
    val type =
      req.printType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in PRINT_TYPES) { "PRINTENGINE_TEMPLATE_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DRAFT"
    require(status in TEMPLATE_STATUSES) { "PRINTENGINE_TEMPLATE_STATUS_INVALID" }
    val paper =
      req.paperSize
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "A4"
    require(paper.length <= 20) { "PRINTENGINE_TEMPLATE_PAPER_INVALID" }
    val saved =
      templateRepository.save(
        PrintEngineTemplate(
          hospitalId = hospitalId,
          templateCode = code,
          name = name,
          printType = type,
          paperSize = paper,
          bodyHtml = req.bodyHtml?.takeIf { it.isNotBlank() },
          status = status,
        ).also { it.version = 1 },
      )
    return PrintEngineTemplateDto.from(saved)
  }

  @Transactional
  fun updateTemplateStatus(
    id: UUID,
    hospitalId: UUID,
    req: PrintEngineStatusRequest,
  ): PrintEngineTemplateDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TEMPLATE_STATUSES) { "PRINTENGINE_TEMPLATE_STATUS_INVALID" }
    val template =
      templateRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PRINTENGINE_TEMPLATE_NOT_FOUND")
    template.status = status
    return PrintEngineTemplateDto.from(templateRepository.save(template))
  }

  // --- Jobs ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun jobs(
    hospitalId: UUID,
    status: String?,
    templateCode: String?,
  ): List<PrintEngineJobDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in JOB_STATUSES) { "PRINTENGINE_JOB_STATUS_INVALID" }
    val code = templateCode?.trim()?.ifEmpty { null }
    return jobRepository
      .findByHospitalIdOrderByRequestedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { code == null || it.templateCode == code }
      .map { PrintEngineJobDto.from(it) }
  }

  @Transactional
  fun createJob(
    hospitalId: UUID,
    req: PrintEngineJobRequest,
  ): PrintEngineJobDto {
    val code = req.templateCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "PRINTENGINE_JOB_TEMPLATE_REQUIRED" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "QUEUED"
    require(status in JOB_STATUSES) { "PRINTENGINE_JOB_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      jobRepository.save(
        PrintEngineJob(
          hospitalId = hospitalId,
          templateCode = code,
          referenceRef =
            req.referenceRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          payloadJson = req.payloadJson?.takeIf { it.isNotBlank() },
          status = status,
          requestedBy = req.requestedBy,
          requestedAt = now,
          completedAt = if (status == "PRINTED" || status == "FAILED") now else null,
          fileRef =
            req.fileRef
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
        ),
      )
    if (status == "PRINTED") publishPrinted(saved)
    return PrintEngineJobDto.from(saved)
  }

  @Transactional
  fun updateJobStatus(
    id: UUID,
    hospitalId: UUID,
    req: PrintEngineJobStatusRequest,
  ): PrintEngineJobDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in JOB_STATUSES) { "PRINTENGINE_JOB_STATUS_INVALID" }
    val job =
      jobRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PRINTENGINE_JOB_NOT_FOUND")
    val wasPrinted = job.status == "PRINTED"
    job.status = status
    req.fileRef?.let { job.fileRef = it.trim().take(200).ifEmpty { null } }
    job.completedAt =
      when (status) {
        "PRINTED", "FAILED" -> job.completedAt ?: Instant.now()
        else -> null
      }
    val saved = jobRepository.save(job)
    if (status == "PRINTED" && !wasPrinted) publishPrinted(saved)
    return PrintEngineJobDto.from(saved)
  }

  private fun publishPrinted(job: PrintEngineJob) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "printengine.printed",
        occurredAt = Instant.now(),
        source = "printengine",
        entityType = "print_job",
        entityId = job.id,
        hospitalId = job.hospitalId,
        payload =
          mapOf(
            "printJobId" to job.id,
            "templateCode" to job.templateCode,
            "referenceRef" to job.referenceRef,
            "fileRef" to job.fileRef,
            "status" to job.status,
          ),
      ),
    )
  }

  // --- Statutory library ---------------------------------------------------
  @Transactional(readOnly = true)
  fun statutoryLibrary(
    hospitalId: UUID,
    status: String?,
    printCode: String?,
  ): List<PrintEngineStatutoryDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in STATUTORY_STATUSES) { "PRINTENGINE_STATUTORY_STATUS_INVALID" }
    val code = printCode?.trim()?.uppercase()?.ifEmpty { null }
    if (code != null) require(code in STATUTORY_CODES) { "PRINTENGINE_STATUTORY_CODE_INVALID" }
    return statutoryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { code == null || it.printCode == code }
      .map { PrintEngineStatutoryDto.from(it) }
  }

  @Transactional
  fun createStatutoryItem(
    hospitalId: UUID,
    req: PrintEngineStatutoryRequest,
  ): PrintEngineStatutoryDto {
    val code =
      req.printCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code in STATUTORY_CODES) { "PRINTENGINE_STATUTORY_CODE_INVALID" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "PRINTENGINE_STATUTORY_TITLE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in STATUTORY_STATUSES) { "PRINTENGINE_STATUTORY_STATUS_INVALID" }
    val saved =
      statutoryRepository.save(
        PrintEngineStatutoryItem(
          hospitalId = hospitalId,
          printCode = code,
          title = title,
          status = status,
        ),
      )
    return PrintEngineStatutoryDto.from(saved)
  }

  @Transactional
  fun updateStatutoryStatus(
    id: UUID,
    hospitalId: UUID,
    req: PrintEngineStatusRequest,
  ): PrintEngineStatutoryDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in STATUTORY_STATUSES) { "PRINTENGINE_STATUTORY_STATUS_INVALID" }
    val item =
      statutoryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PRINTENGINE_STATUTORY_NOT_FOUND")
    item.status = status
    return PrintEngineStatutoryDto.from(statutoryRepository.save(item))
  }

  // --- Scheduled reports ---------------------------------------------------
  @Transactional(readOnly = true)
  fun scheduledReports(
    hospitalId: UUID,
    status: String?,
  ): List<PrintEngineScheduledReportDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SCHEDULED_STATUSES) { "PRINTENGINE_SCHEDULED_STATUS_INVALID" }
    return scheduledReportRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { PrintEngineScheduledReportDto.from(it) }
  }

  @Transactional
  fun createScheduledReport(
    hospitalId: UUID,
    req: PrintEngineScheduledReportRequest,
  ): PrintEngineScheduledReportDto {
    val code = req.reportCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "PRINTENGINE_SCHEDULED_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "PRINTENGINE_SCHEDULED_NAME_INVALID" }
    val format =
      req.format
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PDF"
    require(format.length <= 20) { "PRINTENGINE_SCHEDULED_FORMAT_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in SCHEDULED_STATUSES) { "PRINTENGINE_SCHEDULED_STATUS_INVALID" }
    val saved =
      scheduledReportRepository.save(
        PrintEngineScheduledReport(
          hospitalId = hospitalId,
          reportCode = code,
          name = name,
          cronExpr =
            req.cronExpr
              ?.trim()
              ?.take(100)
              ?.ifEmpty { null },
          format = format,
          status = status,
        ),
      )
    return PrintEngineScheduledReportDto.from(saved)
  }

  @Transactional
  fun updateScheduledReportStatus(
    id: UUID,
    hospitalId: UUID,
    req: PrintEngineStatusRequest,
  ): PrintEngineScheduledReportDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in SCHEDULED_STATUSES) { "PRINTENGINE_SCHEDULED_STATUS_INVALID" }
    val report =
      scheduledReportRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PRINTENGINE_SCHEDULED_NOT_FOUND")
    report.status = status
    return PrintEngineScheduledReportDto.from(scheduledReportRepository.save(report))
  }

  // --- Report runs ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun reportRuns(
    hospitalId: UUID,
    status: String?,
    period: String?,
  ): List<PrintEngineReportRunDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in REPORT_RUN_STATUSES) { "PRINTENGINE_RUN_STATUS_INVALID" }
    val per = period?.trim()?.ifEmpty { null }
    return reportRunRepository
      .findByHospitalIdOrderByRanAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { per == null || it.period == per }
      .map { PrintEngineReportRunDto.from(it) }
  }

  @Transactional
  fun createReportRun(
    hospitalId: UUID,
    req: PrintEngineReportRunRequest,
  ): PrintEngineReportRunDto {
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 40) { "PRINTENGINE_RUN_PERIOD_INVALID" }
    req.scheduledReportId?.let { scheduledId ->
      scheduledReportRepository.findByIdAndHospitalId(scheduledId, hospitalId)
        ?: throw IllegalArgumentException("PRINTENGINE_SCHEDULED_NOT_FOUND")
    }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "QUEUED"
    require(status in REPORT_RUN_STATUSES) { "PRINTENGINE_RUN_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      reportRunRepository.save(
        PrintEngineReportRun(
          hospitalId = hospitalId,
          scheduledReportId = req.scheduledReportId,
          period = period,
          status = status,
          outputRef =
            req.outputRef
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          ranAt = now,
        ),
      )
    if (status == "COMPLETED") {
      req.scheduledReportId?.let { scheduledId ->
        scheduledReportRepository.findByIdAndHospitalId(scheduledId, hospitalId)?.let {
          it.lastRunAt = now
          scheduledReportRepository.save(it)
        }
      }
      publishReportCompleted(saved)
    }
    return PrintEngineReportRunDto.from(saved)
  }

  private fun publishReportCompleted(run: PrintEngineReportRun) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "printengine.report_completed",
        occurredAt = Instant.now(),
        source = "printengine",
        entityType = "report_run",
        entityId = run.id,
        hospitalId = run.hospitalId,
        payload =
          mapOf(
            "reportRunId" to run.id,
            "scheduledReportId" to run.scheduledReportId,
            "period" to run.period,
            "outputRef" to run.outputRef,
            "status" to run.status,
          ),
      ),
    )
  }

  // --- MIS exports ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun misExports(
    hospitalId: UUID,
    status: String?,
    period: String?,
  ): List<PrintEngineMisExportDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MIS_STATUSES) { "PRINTENGINE_MIS_STATUS_INVALID" }
    val per = period?.trim()?.ifEmpty { null }
    return misExportRepository
      .findByHospitalIdOrderByGeneratedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { per == null || it.period == per }
      .map { PrintEngineMisExportDto.from(it) }
  }

  @Transactional
  fun createMisExport(
    hospitalId: UUID,
    req: PrintEngineMisExportRequest,
  ): PrintEngineMisExportDto {
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 40) { "PRINTENGINE_MIS_PERIOD_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "GENERATED"
    require(status in MIS_STATUSES) { "PRINTENGINE_MIS_STATUS_INVALID" }
    val saved =
      misExportRepository.save(
        PrintEngineMisExport(
          hospitalId = hospitalId,
          period = period,
          payloadJson = req.payloadJson?.takeIf { it.isNotBlank() },
          status = status,
          generatedAt = Instant.now(),
        ),
      )
    if (status == "PUBLISHED") publishMisPublished(saved)
    return PrintEngineMisExportDto.from(saved)
  }

  private fun publishMisPublished(export: PrintEngineMisExport) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "printengine.mis_published",
        occurredAt = Instant.now(),
        source = "printengine",
        entityType = "mis_export",
        entityId = export.id,
        hospitalId = export.hospitalId,
        payload =
          mapOf(
            "misExportId" to export.id,
            "period" to export.period,
            "status" to export.status,
          ),
      ),
    )
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val templates = templateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val jobs = jobRepository.findByHospitalIdOrderByRequestedAtDesc(hospitalId)
    val statutory = statutoryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val scheduled = scheduledReportRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val runs = reportRunRepository.findByHospitalIdOrderByRanAtDesc(hospitalId)
    val exports = misExportRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId)
    return mapOf(
      "templates" to templates.size,
      "activeTemplates" to templates.count { it.status == "ACTIVE" },
      "queuedJobs" to jobs.count { it.status == "QUEUED" },
      "printedJobs" to jobs.count { it.status == "PRINTED" },
      "failedJobs" to jobs.count { it.status == "FAILED" },
      "activeStatutory" to statutory.count { it.status == "ACTIVE" },
      "activeScheduledReports" to scheduled.count { it.status == "ACTIVE" },
      "completedReportRuns" to runs.count { it.status == "COMPLETED" },
      "publishedMisExports" to exports.count { it.status == "PUBLISHED" },
    )
  }
}
