package com.squamed.core.erpadapter.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.erpadapter.api.ErpConnectionDto
import com.squamed.core.erpadapter.api.ErpConnectionRequest
import com.squamed.core.erpadapter.api.ErpConnectionStatusRequest
import com.squamed.core.erpadapter.api.ExportBatchDto
import com.squamed.core.erpadapter.api.ExportBatchRequest
import com.squamed.core.erpadapter.api.ExportBatchStatusRequest
import com.squamed.core.erpadapter.api.FilingAttemptDto
import com.squamed.core.erpadapter.api.FilingAttemptRequest
import com.squamed.core.erpadapter.api.FilingAttemptStatusRequest
import com.squamed.core.erpadapter.api.GstSubmissionDto
import com.squamed.core.erpadapter.api.GstSubmissionRequest
import com.squamed.core.erpadapter.api.GstSubmissionStatusRequest
import com.squamed.core.erpadapter.api.IrpAttemptDto
import com.squamed.core.erpadapter.api.IrpAttemptRequest
import com.squamed.core.erpadapter.api.IrpAttemptStatusRequest
import com.squamed.core.erpadapter.api.ReconciliationDto
import com.squamed.core.erpadapter.api.ReconciliationRequest
import com.squamed.core.erpadapter.api.ReconciliationStatusRequest
import com.squamed.core.erpadapter.api.TdsSubmissionDto
import com.squamed.core.erpadapter.api.TdsSubmissionRequest
import com.squamed.core.erpadapter.api.TdsSubmissionStatusRequest
import com.squamed.core.erpadapter.domain.ErpAdapterConnection
import com.squamed.core.erpadapter.domain.ErpAdapterExportBatch
import com.squamed.core.erpadapter.domain.ErpAdapterFilingAttempt
import com.squamed.core.erpadapter.domain.ErpAdapterGstSubmission
import com.squamed.core.erpadapter.domain.ErpAdapterIrpAttempt
import com.squamed.core.erpadapter.domain.ErpAdapterReconciliation
import com.squamed.core.erpadapter.domain.ErpAdapterTdsSubmission
import com.squamed.core.erpadapter.repository.ErpAdapterConnectionRepository
import com.squamed.core.erpadapter.repository.ErpAdapterExportBatchRepository
import com.squamed.core.erpadapter.repository.ErpAdapterFilingAttemptRepository
import com.squamed.core.erpadapter.repository.ErpAdapterGstSubmissionRepository
import com.squamed.core.erpadapter.repository.ErpAdapterIrpAttemptRepository
import com.squamed.core.erpadapter.repository.ErpAdapterReconciliationRepository
import com.squamed.core.erpadapter.repository.ErpAdapterTdsSubmissionRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Service
class ErpAdapterService(
  private val connectionRepository: ErpAdapterConnectionRepository,
  private val exportBatchRepository: ErpAdapterExportBatchRepository,
  private val gstSubmissionRepository: ErpAdapterGstSubmissionRepository,
  private val irpAttemptRepository: ErpAdapterIrpAttemptRepository,
  private val tdsSubmissionRepository: ErpAdapterTdsSubmissionRepository,
  private val filingAttemptRepository: ErpAdapterFilingAttemptRepository,
  private val reconciliationRepository: ErpAdapterReconciliationRepository,
  private val domainEventPublisher: DomainEventPublisher,
  private val objectMapper: ObjectMapper,
) {
  companion object {
    val ERP_NAMES = setOf("TALLY", "ZOHO", "SAP", "ORACLE", "CUSTOM")
    val CONNECTION_STATUSES = setOf("ACTIVE", "INACTIVE")
    val EXPORT_TYPES = setOf("GL", "AP", "AR", "INVENTORY")
    val BATCH_STATUSES = setOf("QUEUED", "EXPORTED", "FAILED")
    val GST_STATUSES = setOf("PENDING", "SUBMITTED", "ACCEPTED", "FAILED")
    val IRP_STATUSES = setOf("PENDING", "SUCCESS", "FAILED")
    val TDS_STATUSES = setOf("PENDING", "FILED", "REVISED")
    val FILING_STATUSES = setOf("PENDING", "SUCCESS", "FAILED")
    val RECONCILIATION_STATUSES = setOf("PENDING", "MATCHED", "MISMATCH", "RECONCILED")
    private const val HTTP_RESPONSE_LIMIT = 4000
  }

  private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()

  // --- Connections ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun connections(
    hospitalId: UUID,
    status: String?,
    erpName: String?,
  ): List<ErpConnectionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CONNECTION_STATUSES) { "ERPADAPTER_CONNECTION_STATUS_INVALID" }
    val name = erpName?.trim()?.uppercase()?.ifEmpty { null }
    if (name != null) require(name in ERP_NAMES) { "ERPADAPTER_ERP_NAME_INVALID" }
    return connectionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { name == null || it.erpName == name }
      .map { ErpConnectionDto.from(it) }
  }

  @Transactional
  fun createConnection(
    hospitalId: UUID,
    req: ErpConnectionRequest,
  ): ErpConnectionDto {
    val erpName =
      req.erpName
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(erpName in ERP_NAMES) { "ERPADAPTER_ERP_NAME_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in CONNECTION_STATUSES) { "ERPADAPTER_CONNECTION_STATUS_INVALID" }
    val endpointUrl =
      req.endpointUrl
        ?.trim()
        ?.take(400)
        ?.ifEmpty { null }
    if (endpointUrl != null) require(endpointUrl.startsWith("http://") || endpointUrl.startsWith("https://")) { "ERPADAPTER_ENDPOINT_INVALID" }
    val saved =
      connectionRepository.save(
        ErpAdapterConnection(
          hospitalId = hospitalId,
          erpName = erpName,
          endpointUrl = endpointUrl,
          credentialRef =
            req.credentialRef
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return ErpConnectionDto.from(saved)
  }

  @Transactional
  fun updateConnectionStatus(
    id: UUID,
    hospitalId: UUID,
    req: ErpConnectionStatusRequest,
  ): ErpConnectionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CONNECTION_STATUSES) { "ERPADAPTER_CONNECTION_STATUS_INVALID" }
    val connection =
      connectionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ERPADAPTER_CONNECTION_NOT_FOUND")
    connection.status = status
    return ErpConnectionDto.from(connectionRepository.save(connection))
  }

  // --- Export batches ------------------------------------------------------
  @Transactional(readOnly = true)
  fun exportBatches(
    hospitalId: UUID,
    status: String?,
    exportType: String?,
    connectionId: UUID?,
  ): List<ExportBatchDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BATCH_STATUSES) { "ERPADAPTER_BATCH_STATUS_INVALID" }
    val type = exportType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in EXPORT_TYPES) { "ERPADAPTER_EXPORT_TYPE_INVALID" }
    return exportBatchRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.exportType == type }
      .filter { connectionId == null || it.connectionId == connectionId }
      .map { ExportBatchDto.from(it) }
  }

  @Transactional
  fun createExportBatch(
    hospitalId: UUID,
    req: ExportBatchRequest,
  ): ExportBatchDto {
    val batchCode = req.batchCode?.trim().orEmpty()
    require(batchCode.isNotEmpty() && batchCode.length <= 80) { "ERPADAPTER_BATCH_CODE_INVALID" }
    val exportType =
      req.exportType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(exportType in EXPORT_TYPES) { "ERPADAPTER_EXPORT_TYPE_INVALID" }
    req.connectionId?.let { findConnection(hospitalId, it) }
    val saved =
      exportBatchRepository.save(
        ErpAdapterExportBatch(
          hospitalId = hospitalId,
          connectionId = req.connectionId,
          batchCode = batchCode,
          exportType = exportType,
          payloadJson = req.payloadJson?.trim()?.ifEmpty { null },
          status = "QUEUED",
        ),
      )
    return ExportBatchDto.from(saved)
  }

  @Transactional
  fun updateExportBatchStatus(
    id: UUID,
    hospitalId: UUID,
    req: ExportBatchStatusRequest,
  ): ExportBatchDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BATCH_STATUSES) { "ERPADAPTER_BATCH_STATUS_INVALID" }
    val batch =
      exportBatchRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ERPADAPTER_BATCH_NOT_FOUND")
    req.payloadJson
      ?.trim()
      ?.ifEmpty { null }
      ?.let { batch.payloadJson = it }
    val now = Instant.now()
    batch.status = status
    when (status) {
      "EXPORTED" -> {
        batch.exportedAt = now
        val connection = batch.connectionId?.let { connectionRepository.findByIdAndHospitalId(it, hospitalId) }
        val endpoint = connection?.takeIf { it.status == "ACTIVE" }?.endpointUrl
        val response =
          postIfEnabled(
            endpoint,
            mapOf(
              "type" to "EXPORT_BATCH",
              "batchCode" to batch.batchCode,
              "exportType" to batch.exportType,
              "payloadJson" to batch.payloadJson,
            ),
          )
        response?.let { batch.payloadJson = it.body }
        publish(
          "erpadapter.batch_exported",
          "export_batch",
          batch.id!!,
          hospitalId,
          mapOf(
            "batchId" to batch.id,
            "connectionId" to batch.connectionId,
            "batchCode" to batch.batchCode,
            "exportType" to batch.exportType,
            "status" to batch.status,
            "location" to "ERP_ADAPTER",
          ),
        )
      }

      "FAILED" -> {
        batch.exportedAt = null
      }
    }
    return ExportBatchDto.from(exportBatchRepository.save(batch))
  }

  // --- GST submissions -----------------------------------------------------
  @Transactional(readOnly = true)
  fun gstSubmissions(
    hospitalId: UUID,
    status: String?,
    invoiceRef: String?,
  ): List<GstSubmissionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in GST_STATUSES) { "ERPADAPTER_GST_STATUS_INVALID" }
    val ref = invoiceRef?.trim()?.ifEmpty { null }
    return gstSubmissionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { ref == null || it.invoiceRef.contains(ref, ignoreCase = true) }
      .map { GstSubmissionDto.from(it) }
  }

  @Transactional
  fun createGstSubmission(
    hospitalId: UUID,
    req: GstSubmissionRequest,
  ): GstSubmissionDto {
    val invoiceRef = req.invoiceRef?.trim().orEmpty()
    require(invoiceRef.isNotEmpty() && invoiceRef.length <= 120) { "ERPADAPTER_INVOICE_REF_INVALID" }
    val taxable = req.taxableInr ?: BigDecimal.ZERO
    require(taxable >= BigDecimal.ZERO) { "ERPADAPTER_TAXABLE_INVALID" }
    val gst = req.gstInr ?: BigDecimal.ZERO
    require(gst >= BigDecimal.ZERO) { "ERPADAPTER_GST_AMOUNT_INVALID" }
    val saved =
      gstSubmissionRepository.save(
        ErpAdapterGstSubmission(
          hospitalId = hospitalId,
          invoiceRef = invoiceRef,
          hsnSac =
            req.hsnSac
              ?.trim()
              ?.take(20)
              ?.ifEmpty { null },
          taxableInr = taxable,
          gstInr = gst,
          irn =
            req.irn
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = "PENDING",
        ),
      )
    return GstSubmissionDto.from(saved)
  }

  @Transactional
  fun updateGstSubmissionStatus(
    id: UUID,
    hospitalId: UUID,
    req: GstSubmissionStatusRequest,
  ): GstSubmissionDto {
    val requested =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(requested in GST_STATUSES) { "ERPADAPTER_GST_STATUS_INVALID" }
    val submission =
      gstSubmissionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ERPADAPTER_GST_NOT_FOUND")
    req.irn
      ?.trim()
      ?.take(120)
      ?.ifEmpty { null }
      ?.let { submission.irn = it }
    if (requested == "SUBMITTED") {
      if (submission.irn.isNullOrBlank()) {
        submission.irn = deterministicIrn(hospitalId, submission)
      }
      val now = Instant.now()
      if (submission.submittedAt == null) submission.submittedAt = now
      val endpoint = activeEndpoint(hospitalId)
      val response =
        postIfEnabled(
          endpoint,
          mapOf(
            "type" to "GST_SUBMISSION",
            "invoiceRef" to submission.invoiceRef,
            "hsnSac" to submission.hsnSac,
            "taxableInr" to submission.taxableInr,
            "gstInr" to submission.gstInr,
            "irn" to submission.irn,
          ),
        )
      if (endpoint != null && httpEnabled()) {
        val attemptNo =
          irpAttemptRepository.countByHospitalIdAndGstSubmissionId(hospitalId, submission.id!!).toInt() + 1
        val ok = response?.ok == true
        irpAttemptRepository.save(
          ErpAdapterIrpAttempt(
            hospitalId = hospitalId,
            gstSubmissionId = submission.id!!,
            attemptNo = attemptNo,
            responseJson = response?.body ?: "{\"error\":\"HTTP_CALL_FAILED\"}",
            status = if (ok) "SUCCESS" else "FAILED",
            attemptedAt = now,
          ),
        )
        submission.status = if (ok) "ACCEPTED" else "FAILED"
      } else {
        submission.status = if (!submission.irn.isNullOrBlank()) "ACCEPTED" else "SUBMITTED"
      }
      publish(
        "erpadapter.gst_submitted",
        "gst_submission",
        submission.id!!,
        hospitalId,
        mapOf(
          "gstSubmissionId" to submission.id,
          "invoiceRef" to submission.invoiceRef,
          "irn" to submission.irn,
          "status" to submission.status,
          "location" to "ERP_ADAPTER",
        ),
      )
    } else {
      submission.status = requested
      if (requested == "ACCEPTED" && submission.submittedAt == null) submission.submittedAt = Instant.now()
    }
    return GstSubmissionDto.from(gstSubmissionRepository.save(submission))
  }

  // --- IRP attempts --------------------------------------------------------
  @Transactional(readOnly = true)
  fun irpAttempts(
    hospitalId: UUID,
    status: String?,
    gstSubmissionId: UUID?,
  ): List<IrpAttemptDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in IRP_STATUSES) { "ERPADAPTER_IRP_STATUS_INVALID" }
    return irpAttemptRepository
      .findByHospitalIdOrderByAttemptedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { gstSubmissionId == null || it.gstSubmissionId == gstSubmissionId }
      .map { IrpAttemptDto.from(it) }
  }

  @Transactional
  fun createIrpAttempt(
    hospitalId: UUID,
    req: IrpAttemptRequest,
  ): IrpAttemptDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in IRP_STATUSES) { "ERPADAPTER_IRP_STATUS_INVALID" }
    req.gstSubmissionId?.let {
      gstSubmissionRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("ERPADAPTER_GST_NOT_FOUND")
    }
    val attemptNo = req.attemptNo ?: 1
    require(attemptNo >= 1) { "ERPADAPTER_ATTEMPT_NO_INVALID" }
    val saved =
      irpAttemptRepository.save(
        ErpAdapterIrpAttempt(
          hospitalId = hospitalId,
          gstSubmissionId = req.gstSubmissionId,
          attemptNo = attemptNo,
          responseJson = req.responseJson?.trim()?.ifEmpty { null },
          status = status,
          attemptedAt = Instant.now(),
        ),
      )
    return IrpAttemptDto.from(saved)
  }

  @Transactional
  fun updateIrpAttemptStatus(
    id: UUID,
    hospitalId: UUID,
    req: IrpAttemptStatusRequest,
  ): IrpAttemptDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in IRP_STATUSES) { "ERPADAPTER_IRP_STATUS_INVALID" }
    val attempt =
      irpAttemptRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ERPADAPTER_IRP_NOT_FOUND")
    attempt.status = status
    req.responseJson
      ?.trim()
      ?.ifEmpty { null }
      ?.let { attempt.responseJson = it }
    attempt.attemptedAt = Instant.now()
    return IrpAttemptDto.from(irpAttemptRepository.save(attempt))
  }

  // --- TDS submissions -----------------------------------------------------
  @Transactional(readOnly = true)
  fun tdsSubmissions(
    hospitalId: UUID,
    status: String?,
    quarter: String?,
  ): List<TdsSubmissionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TDS_STATUSES) { "ERPADAPTER_TDS_STATUS_INVALID" }
    val q = quarter?.trim()?.ifEmpty { null }
    return tdsSubmissionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { q == null || it.quarter.equals(q, ignoreCase = true) }
      .map { TdsSubmissionDto.from(it) }
  }

  @Transactional
  fun createTdsSubmission(
    hospitalId: UUID,
    req: TdsSubmissionRequest,
  ): TdsSubmissionDto {
    val quarter = req.quarter?.trim().orEmpty()
    require(quarter.isNotEmpty() && quarter.length <= 12) { "ERPADAPTER_QUARTER_INVALID" }
    val deducteeCount = req.deducteeCount ?: 0
    require(deducteeCount >= 0) { "ERPADAPTER_DEDUCTEE_COUNT_INVALID" }
    val tds = req.tdsInr ?: BigDecimal.ZERO
    require(tds >= BigDecimal.ZERO) { "ERPADAPTER_TDS_AMOUNT_INVALID" }
    val saved =
      tdsSubmissionRepository.save(
        ErpAdapterTdsSubmission(
          hospitalId = hospitalId,
          quarter = quarter,
          deducteeCount = deducteeCount,
          tdsInr = tds,
          challanRef =
            req.challanRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = "PENDING",
        ),
      )
    return TdsSubmissionDto.from(saved)
  }

  @Transactional
  fun updateTdsSubmissionStatus(
    id: UUID,
    hospitalId: UUID,
    req: TdsSubmissionStatusRequest,
  ): TdsSubmissionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TDS_STATUSES) { "ERPADAPTER_TDS_STATUS_INVALID" }
    val submission =
      tdsSubmissionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ERPADAPTER_TDS_NOT_FOUND")
    req.challanRef
      ?.trim()
      ?.take(120)
      ?.ifEmpty { null }
      ?.let { submission.challanRef = it }
    submission.status = status
    if (status == "FILED") {
      val now = Instant.now()
      if (submission.filedAt == null) submission.filedAt = now
      val endpoint = activeEndpoint(hospitalId)
      val response =
        postIfEnabled(
          endpoint,
          mapOf(
            "type" to "TDS_SUBMISSION",
            "quarter" to submission.quarter,
            "deducteeCount" to submission.deducteeCount,
            "tdsInr" to submission.tdsInr,
            "challanRef" to submission.challanRef,
          ),
        )
      if (endpoint != null && httpEnabled()) {
        filingAttemptRepository.save(
          ErpAdapterFilingAttempt(
            hospitalId = hospitalId,
            filingType = "TDS",
            referenceRef = submission.challanRef ?: submission.quarter,
            responseJson = response?.body ?: "{\"error\":\"HTTP_CALL_FAILED\"}",
            status = if (response?.ok == true) "SUCCESS" else "FAILED",
            attemptedAt = now,
          ),
        )
      }
      publish(
        "erpadapter.tds_filed",
        "tds_submission",
        submission.id!!,
        hospitalId,
        mapOf(
          "tdsSubmissionId" to submission.id,
          "quarter" to submission.quarter,
          "tdsInr" to submission.tdsInr,
          "challanRef" to submission.challanRef,
          "status" to submission.status,
          "location" to "ERP_ADAPTER",
        ),
      )
    }
    return TdsSubmissionDto.from(tdsSubmissionRepository.save(submission))
  }

  // --- Filing attempts -----------------------------------------------------
  @Transactional(readOnly = true)
  fun filingAttempts(
    hospitalId: UUID,
    status: String?,
    filingType: String?,
  ): List<FilingAttemptDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in FILING_STATUSES) { "ERPADAPTER_FILING_STATUS_INVALID" }
    val type = filingType?.trim()?.uppercase()?.ifEmpty { null }
    return filingAttemptRepository
      .findByHospitalIdOrderByAttemptedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.filingType == type }
      .map { FilingAttemptDto.from(it) }
  }

  @Transactional
  fun createFilingAttempt(
    hospitalId: UUID,
    req: FilingAttemptRequest,
  ): FilingAttemptDto {
    val filingType =
      req.filingType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(filingType.isNotEmpty() && filingType.length <= 20) { "ERPADAPTER_FILING_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in FILING_STATUSES) { "ERPADAPTER_FILING_STATUS_INVALID" }
    val saved =
      filingAttemptRepository.save(
        ErpAdapterFilingAttempt(
          hospitalId = hospitalId,
          filingType = filingType,
          referenceRef =
            req.referenceRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          responseJson = req.responseJson?.trim()?.ifEmpty { null },
          status = status,
          attemptedAt = Instant.now(),
        ),
      )
    return FilingAttemptDto.from(saved)
  }

  @Transactional
  fun updateFilingAttemptStatus(
    id: UUID,
    hospitalId: UUID,
    req: FilingAttemptStatusRequest,
  ): FilingAttemptDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in FILING_STATUSES) { "ERPADAPTER_FILING_STATUS_INVALID" }
    val attempt =
      filingAttemptRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ERPADAPTER_FILING_NOT_FOUND")
    attempt.status = status
    req.responseJson
      ?.trim()
      ?.ifEmpty { null }
      ?.let { attempt.responseJson = it }
    attempt.attemptedAt = Instant.now()
    return FilingAttemptDto.from(filingAttemptRepository.save(attempt))
  }

  // --- Reconciliations -----------------------------------------------------
  @Transactional(readOnly = true)
  fun reconciliations(
    hospitalId: UUID,
    status: String?,
    period: String?,
  ): List<ReconciliationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RECONCILIATION_STATUSES) { "ERPADAPTER_RECONCILIATION_STATUS_INVALID" }
    val p = period?.trim()?.ifEmpty { null }
    return reconciliationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { p == null || it.period.equals(p, ignoreCase = true) }
      .map { ReconciliationDto.from(it) }
  }

  @Transactional
  fun createReconciliation(
    hospitalId: UUID,
    req: ReconciliationRequest,
  ): ReconciliationDto {
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 20) { "ERPADAPTER_PERIOD_INVALID" }
    val sent = req.sentCount ?: 0
    val received = req.receivedCount ?: 0
    val mismatch = req.mismatchCount ?: 0
    require(sent >= 0 && received >= 0 && mismatch >= 0) { "ERPADAPTER_COUNTS_INVALID" }
    req.connectionId?.let { findConnection(hospitalId, it) }
    val saved =
      reconciliationRepository.save(
        ErpAdapterReconciliation(
          hospitalId = hospitalId,
          connectionId = req.connectionId,
          period = period,
          sentCount = sent,
          receivedCount = received,
          mismatchCount = mismatch,
          status = "PENDING",
        ),
      )
    return ReconciliationDto.from(saved)
  }

  @Transactional
  fun updateReconciliationStatus(
    id: UUID,
    hospitalId: UUID,
    req: ReconciliationStatusRequest,
  ): ReconciliationDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RECONCILIATION_STATUSES) { "ERPADAPTER_RECONCILIATION_STATUS_INVALID" }
    val reconciliation =
      reconciliationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ERPADAPTER_RECONCILIATION_NOT_FOUND")
    req.mismatchCount?.let {
      require(it >= 0) { "ERPADAPTER_COUNTS_INVALID" }
      reconciliation.mismatchCount = it
    }
    reconciliation.status = status
    reconciliation.reconciledAt =
      if (status == "RECONCILED" || status == "MATCHED" || status == "MISMATCH") {
        reconciliation.reconciledAt ?: Instant.now()
      } else {
        null
      }
    return ReconciliationDto.from(reconciliationRepository.save(reconciliation))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val connections = connectionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val batches = exportBatchRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val gst = gstSubmissionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val irp = irpAttemptRepository.findByHospitalIdOrderByAttemptedAtDesc(hospitalId)
    val tds = tdsSubmissionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val filings = filingAttemptRepository.findByHospitalIdOrderByAttemptedAtDesc(hospitalId)
    val reconciliations = reconciliationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "connections" to connections.size,
      "activeConnections" to connections.count { it.status == "ACTIVE" },
      "exportBatches" to batches.size,
      "queuedBatches" to batches.count { it.status == "QUEUED" },
      "gstSubmissions" to gst.size,
      "acceptedGst" to gst.count { it.status == "ACCEPTED" },
      "irpAttempts" to irp.size,
      "tdsSubmissions" to tds.size,
      "filedTds" to tds.count { it.status == "FILED" || it.status == "REVISED" },
      "filingAttempts" to filings.size,
      "reconciliations" to reconciliations.size,
      "mismatches" to reconciliations.count { it.status == "MISMATCH" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findConnection(
    hospitalId: UUID,
    id: UUID,
  ): ErpAdapterConnection =
    connectionRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("ERPADAPTER_CONNECTION_NOT_FOUND")

  private fun activeEndpoint(hospitalId: UUID): String? =
    connectionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .firstOrNull { it.status == "ACTIVE" && !it.endpointUrl.isNullOrBlank() }
      ?.endpointUrl

  private fun httpEnabled(): Boolean = System.getenv("SQUAMED_ERP_HTTP_ENABLED")?.trim()?.lowercase() == "true"

  private data class ErpHttpResult(
    val ok: Boolean,
    val body: String,
  )

  private fun postIfEnabled(
    endpointUrl: String?,
    payload: Map<String, Any?>,
  ): ErpHttpResult? {
    if (!httpEnabled() || endpointUrl.isNullOrBlank()) return null
    return try {
      val body = objectMapper.writeValueAsString(payload)
      val request =
        HttpRequest
          .newBuilder(URI.create(endpointUrl))
          .timeout(Duration.ofSeconds(10))
          .header("Content-Type", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
          .build()
      val response = http.send(request, HttpResponse.BodyHandlers.ofString())
      val text = response.body().orEmpty()
      if (response.statusCode() in 200..299) {
        ErpHttpResult(true, text.ifBlank { "{\"httpStatus\":${response.statusCode()}}" }.take(HTTP_RESPONSE_LIMIT))
      } else {
        ErpHttpResult(
          false,
          "{\"httpStatus\":${response.statusCode()},\"body\":${objectMapper.writeValueAsString(text.take(HTTP_RESPONSE_LIMIT))}}",
        )
      }
    } catch (ex: Exception) {
      null
    }
  }

  private fun deterministicIrn(
    hospitalId: UUID,
    submission: ErpAdapterGstSubmission,
  ): String {
    val seed = "$hospitalId|${submission.invoiceRef}|${submission.taxableInr.toPlainString()}|${submission.gstInr.toPlainString()}"
    val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(StandardCharsets.UTF_8))
    return digest.joinToString("") { "%02X".format(it) }.take(64)
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "erpadapter",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
