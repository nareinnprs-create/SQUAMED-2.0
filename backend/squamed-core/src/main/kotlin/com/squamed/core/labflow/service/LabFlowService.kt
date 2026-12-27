package com.squamed.core.labflow.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.labflow.api.LabFlowAccessionDto
import com.squamed.core.labflow.api.LabFlowAccessionRequest
import com.squamed.core.labflow.api.LabFlowCallbackDto
import com.squamed.core.labflow.api.LabFlowCallbackRequest
import com.squamed.core.labflow.api.LabFlowReportDto
import com.squamed.core.labflow.api.LabFlowReportRequest
import com.squamed.core.labflow.api.LabFlowResultDto
import com.squamed.core.labflow.api.LabFlowResultRequest
import com.squamed.core.labflow.api.LabFlowRoundDto
import com.squamed.core.labflow.api.LabFlowRoundRequest
import com.squamed.core.labflow.api.LabFlowStatusRequest
import com.squamed.core.labflow.api.LabFlowTaskDto
import com.squamed.core.labflow.api.LabFlowTaskRequest
import com.squamed.core.labflow.domain.LabFlowAccessionRecord
import com.squamed.core.labflow.domain.LabFlowCollectionRound
import com.squamed.core.labflow.domain.LabFlowCollectionTask
import com.squamed.core.labflow.domain.LabFlowCriticalCallback
import com.squamed.core.labflow.domain.LabFlowReportRelease
import com.squamed.core.labflow.domain.LabFlowResultEntry
import com.squamed.core.labflow.repository.LabFlowAccessionRecordRepository
import com.squamed.core.labflow.repository.LabFlowCollectionRoundRepository
import com.squamed.core.labflow.repository.LabFlowCollectionTaskRepository
import com.squamed.core.labflow.repository.LabFlowCriticalCallbackRepository
import com.squamed.core.labflow.repository.LabFlowReportReleaseRepository
import com.squamed.core.labflow.repository.LabFlowResultEntryRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class LabFlowService(
  private val roundRepository: LabFlowCollectionRoundRepository,
  private val taskRepository: LabFlowCollectionTaskRepository,
  private val accessionRepository: LabFlowAccessionRecordRepository,
  private val resultRepository: LabFlowResultEntryRepository,
  private val callbackRepository: LabFlowCriticalCallbackRepository,
  private val reportRepository: LabFlowReportReleaseRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ROUND_STATUSES = setOf("PLANNED", "IN_PROGRESS", "COMPLETED")
    val TASK_STATUSES = setOf("PENDING", "COLLECTED", "MISSED")
    val ACCESSION_STATUSES = setOf("ACCESSIONED", "RECEIVED", "REJECTED")
    val RESULT_STATUSES = setOf("DRAFT", "VERIFIED", "AMENDED")
    val RESULT_FLAGS = setOf("NORMAL", "HIGH", "LOW", "CRITICAL")
    val CALLBACK_STATUSES = setOf("PENDING", "CALLED", "CLOSED")
    val REPORT_STATUSES = setOf("PENDING", "RELEASED", "AMENDED")
  }

  // --- Collection rounds ---------------------------------------------------
  @Transactional(readOnly = true)
  fun rounds(
    hospitalId: UUID,
    status: String?,
    roundDate: LocalDate?,
  ): List<LabFlowRoundDto> {
    val st = normalize(status)
    if (st != null) require(st in ROUND_STATUSES) { "LABFLOW_ROUND_STATUS_INVALID" }
    return roundRepository
      .findByHospitalIdOrderByRoundDateDescCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { roundDate == null || it.roundDate == roundDate }
      .map { LabFlowRoundDto.from(it) }
  }

  @Transactional
  fun createRound(
    hospitalId: UUID,
    req: LabFlowRoundRequest,
  ): LabFlowRoundDto {
    val roundDate = req.roundDate ?: throw IllegalArgumentException("LABFLOW_ROUND_DATE_REQUIRED")
    val saved =
      roundRepository.save(
        LabFlowCollectionRound(
          hospitalId = hospitalId,
          ward =
            req.ward
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          collectorId = req.collectorId,
          roundDate = roundDate,
          status = "PLANNED",
        ),
      )
    return LabFlowRoundDto.from(saved)
  }

  @Transactional
  fun updateRoundStatus(
    id: UUID,
    hospitalId: UUID,
    req: LabFlowStatusRequest,
  ): LabFlowRoundDto {
    val status = requireStatus(req.status, ROUND_STATUSES, "LABFLOW_ROUND_STATUS_INVALID")
    val round = roundRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("LABFLOW_ROUND_NOT_FOUND")
    val now = Instant.now()
    round.status = status
    req.collectorId?.let { round.collectorId = it }
    when (status) {
      "IN_PROGRESS" -> {
        if (round.startedAt == null) round.startedAt = now
        round.completedAt = null
      }

      "COMPLETED" -> {
        if (round.startedAt == null) round.startedAt = now
        if (round.completedAt == null) round.completedAt = now
      }

      "PLANNED" -> {
        round.startedAt = null
        round.completedAt = null
      }
    }
    return LabFlowRoundDto.from(roundRepository.save(round))
  }

  // --- Collection tasks ----------------------------------------------------
  @Transactional(readOnly = true)
  fun tasks(
    hospitalId: UUID,
    status: String?,
    roundId: UUID?,
  ): List<LabFlowTaskDto> {
    val st = normalize(status)
    if (st != null) require(st in TASK_STATUSES) { "LABFLOW_TASK_STATUS_INVALID" }
    return taskRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { roundId == null || it.roundId == roundId }
      .map { LabFlowTaskDto.from(it) }
  }

  @Transactional
  fun createTask(
    hospitalId: UUID,
    req: LabFlowTaskRequest,
  ): LabFlowTaskDto {
    req.roundId?.let { roundId ->
      roundRepository.findByIdAndHospitalId(roundId, hospitalId) ?: throw IllegalArgumentException("LABFLOW_ROUND_NOT_FOUND")
    }
    req.patientId?.let { findPatient(hospitalId, it) }
    val saved =
      taskRepository.save(
        LabFlowCollectionTask(
          hospitalId = hospitalId,
          roundId = req.roundId,
          patientId = req.patientId,
          orderRef =
            req.orderRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          sampleType =
            req.sampleType
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          barcode =
            req.barcode
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = "PENDING",
        ),
      )
    return LabFlowTaskDto.from(saved)
  }

  @Transactional
  fun updateTaskStatus(
    id: UUID,
    hospitalId: UUID,
    req: LabFlowStatusRequest,
  ): LabFlowTaskDto {
    val status = requireStatus(req.status, TASK_STATUSES, "LABFLOW_TASK_STATUS_INVALID")
    val task = taskRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("LABFLOW_TASK_NOT_FOUND")
    task.status = status
    if (status == "COLLECTED" && task.collectedAt == null) task.collectedAt = Instant.now()
    if (status == "PENDING") task.collectedAt = null
    return LabFlowTaskDto.from(taskRepository.save(task))
  }

  // --- Accessions ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun accessions(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<LabFlowAccessionDto> {
    val st = normalize(status)
    if (st != null) require(st in ACCESSION_STATUSES) { "LABFLOW_ACCESSION_STATUS_INVALID" }
    return accessionRepository
      .findByHospitalIdOrderByAccessionedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { patientId == null || it.patientId == patientId }
      .map { LabFlowAccessionDto.from(it) }
  }

  @Transactional
  fun createAccession(
    hospitalId: UUID,
    req: LabFlowAccessionRequest,
  ): LabFlowAccessionDto {
    val barcode = req.barcode?.trim().orEmpty()
    require(barcode.isNotEmpty() && barcode.length <= 120) { "LABFLOW_ACCESSION_BARCODE_REQUIRED" }
    req.patientId?.let { findPatient(hospitalId, it) }
    val saved =
      accessionRepository.save(
        LabFlowAccessionRecord(
          hospitalId = hospitalId,
          patientId = req.patientId,
          barcode = barcode,
          sampleType =
            req.sampleType
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          status = "ACCESSIONED",
          accessionedAt = Instant.now(),
        ),
      )
    return LabFlowAccessionDto.from(saved)
  }

  @Transactional
  fun updateAccessionStatus(
    id: UUID,
    hospitalId: UUID,
    req: LabFlowStatusRequest,
  ): LabFlowAccessionDto {
    val status = requireStatus(req.status, ACCESSION_STATUSES, "LABFLOW_ACCESSION_STATUS_INVALID")
    val accession = accessionRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("LABFLOW_ACCESSION_NOT_FOUND")
    accession.status = status
    return LabFlowAccessionDto.from(accessionRepository.save(accession))
  }

  // --- Results -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun results(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
    flag: String?,
  ): List<LabFlowResultDto> {
    val st = normalize(status)
    if (st != null) require(st in RESULT_STATUSES) { "LABFLOW_RESULT_STATUS_INVALID" }
    val fl = normalize(flag)
    if (fl != null) require(fl in RESULT_FLAGS) { "LABFLOW_RESULT_FLAG_INVALID" }
    return resultRepository
      .findByHospitalIdOrderByEnteredAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { fl == null || it.flag == fl }
      .filter { patientId == null || it.patientId == patientId }
      .map { LabFlowResultDto.from(it) }
  }

  @Transactional
  fun createResult(
    hospitalId: UUID,
    req: LabFlowResultRequest,
  ): LabFlowResultDto {
    val testName = req.testName?.trim().orEmpty()
    require(testName.isNotEmpty() && testName.length <= 160) { "LABFLOW_RESULT_TEST_NAME_REQUIRED" }
    req.accessionId?.let { accessionId ->
      accessionRepository.findByIdAndHospitalId(accessionId, hospitalId) ?: throw IllegalArgumentException("LABFLOW_ACCESSION_NOT_FOUND")
    }
    req.patientId?.let { findPatient(hospitalId, it) }
    val flag = normalize(req.flag) ?: "NORMAL"
    require(flag in RESULT_FLAGS) { "LABFLOW_RESULT_FLAG_INVALID" }
    val saved =
      resultRepository.save(
        LabFlowResultEntry(
          hospitalId = hospitalId,
          accessionId = req.accessionId,
          patientId = req.patientId,
          testName = testName,
          resultValue =
            req.resultValue
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          unit =
            req.unit
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          flag = flag,
          status = "DRAFT",
          enteredBy = req.enteredBy,
          enteredAt = Instant.now(),
        ),
      )
    if (flag == "CRITICAL") publishCriticalResult(saved)
    return LabFlowResultDto.from(saved)
  }

  @Transactional
  fun updateResultStatus(
    id: UUID,
    hospitalId: UUID,
    req: LabFlowStatusRequest,
  ): LabFlowResultDto {
    val status = requireStatus(req.status, RESULT_STATUSES, "LABFLOW_RESULT_STATUS_INVALID")
    val result = resultRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("LABFLOW_RESULT_NOT_FOUND")
    val previousFlag = result.flag
    req.flag?.let {
      val flag = normalize(it) ?: throw IllegalArgumentException("LABFLOW_RESULT_FLAG_INVALID")
      require(flag in RESULT_FLAGS) { "LABFLOW_RESULT_FLAG_INVALID" }
      result.flag = flag
    }
    result.status = status
    val saved = resultRepository.save(result)
    if (saved.flag == "CRITICAL" && previousFlag != "CRITICAL") publishCriticalResult(saved)
    return LabFlowResultDto.from(saved)
  }

  private fun publishCriticalResult(result: LabFlowResultEntry) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "labflow.critical_result",
        occurredAt = Instant.now(),
        source = "labflow",
        entityType = "lab_result_entry",
        entityId = result.id,
        hospitalId = result.hospitalId,
        payload =
          mapOf(
            "resultId" to result.id,
            "accessionId" to result.accessionId,
            "patientId" to result.patientId,
            "testName" to result.testName,
            "resultValue" to result.resultValue,
            "flag" to result.flag,
            "status" to result.status,
            "location" to "LAB_WORKLIST",
          ),
      ),
    )
  }

  // --- Critical callbacks --------------------------------------------------
  @Transactional(readOnly = true)
  fun callbacks(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<LabFlowCallbackDto> {
    val st = normalize(status)
    if (st != null) require(st in CALLBACK_STATUSES) { "LABFLOW_CALLBACK_STATUS_INVALID" }
    return callbackRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { patientId == null || it.patientId == patientId }
      .map { LabFlowCallbackDto.from(it) }
  }

  @Transactional
  fun createCallback(
    hospitalId: UUID,
    req: LabFlowCallbackRequest,
  ): LabFlowCallbackDto {
    req.resultId?.let { resultId ->
      resultRepository.findByIdAndHospitalId(resultId, hospitalId) ?: throw IllegalArgumentException("LABFLOW_RESULT_NOT_FOUND")
    }
    req.patientId?.let { findPatient(hospitalId, it) }
    val saved =
      callbackRepository.save(
        LabFlowCriticalCallback(
          hospitalId = hospitalId,
          resultId = req.resultId,
          patientId = req.patientId,
          calledTo =
            req.calledTo
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          readBackBy = req.readBackBy,
          status = "PENDING",
        ),
      )
    return LabFlowCallbackDto.from(saved)
  }

  @Transactional
  fun updateCallbackStatus(
    id: UUID,
    hospitalId: UUID,
    req: LabFlowStatusRequest,
  ): LabFlowCallbackDto {
    val status = requireStatus(req.status, CALLBACK_STATUSES, "LABFLOW_CALLBACK_STATUS_INVALID")
    val callback = callbackRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("LABFLOW_CALLBACK_NOT_FOUND")
    val wasCalled = callback.status == "CALLED"
    req.calledTo?.let { callback.calledTo = it.trim().take(160).ifEmpty { null } }
    req.readBackBy?.let { callback.readBackBy = it }
    callback.status = status
    if (status == "CALLED" && callback.calledAt == null) callback.calledAt = Instant.now()
    val saved = callbackRepository.save(callback)
    if (status == "CALLED" && !wasCalled) publishCallbackDone(saved)
    return LabFlowCallbackDto.from(saved)
  }

  private fun publishCallbackDone(callback: LabFlowCriticalCallback) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "labflow.critical_callback_done",
        occurredAt = Instant.now(),
        source = "labflow",
        entityType = "critical_callback",
        entityId = callback.id,
        hospitalId = callback.hospitalId,
        payload =
          mapOf(
            "callbackId" to callback.id,
            "resultId" to callback.resultId,
            "patientId" to callback.patientId,
            "calledTo" to callback.calledTo,
            "readBackBy" to callback.readBackBy,
            "status" to callback.status,
            "location" to "LAB_WORKLIST",
          ),
      ),
    )
  }

  // --- Report releases -----------------------------------------------------
  @Transactional(readOnly = true)
  fun reports(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<LabFlowReportDto> {
    val st = normalize(status)
    if (st != null) require(st in REPORT_STATUSES) { "LABFLOW_REPORT_STATUS_INVALID" }
    return reportRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { patientId == null || it.patientId == patientId }
      .map { LabFlowReportDto.from(it) }
  }

  @Transactional
  fun createReport(
    hospitalId: UUID,
    req: LabFlowReportRequest,
  ): LabFlowReportDto {
    req.accessionId?.let { accessionId ->
      accessionRepository.findByIdAndHospitalId(accessionId, hospitalId) ?: throw IllegalArgumentException("LABFLOW_ACCESSION_NOT_FOUND")
    }
    req.patientId?.let { findPatient(hospitalId, it) }
    val saved =
      reportRepository.save(
        LabFlowReportRelease(
          hospitalId = hospitalId,
          accessionId = req.accessionId,
          patientId = req.patientId,
          reportRef =
            req.reportRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = "PENDING",
        ),
      )
    return LabFlowReportDto.from(saved)
  }

  @Transactional
  fun updateReportStatus(
    id: UUID,
    hospitalId: UUID,
    req: LabFlowStatusRequest,
  ): LabFlowReportDto {
    val status = requireStatus(req.status, REPORT_STATUSES, "LABFLOW_REPORT_STATUS_INVALID")
    val report = reportRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("LABFLOW_REPORT_NOT_FOUND")
    val wasReleased = report.status == "RELEASED"
    report.status = status
    req.releasedBy?.let { report.releasedBy = it }
    if (status == "RELEASED") {
      if (report.releasedAt == null) report.releasedAt = Instant.now()
    }
    val saved = reportRepository.save(report)
    if (status == "RELEASED" && !wasReleased) publishReportReleased(saved)
    return LabFlowReportDto.from(saved)
  }

  private fun publishReportReleased(report: LabFlowReportRelease) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "labflow.report_released",
        occurredAt = Instant.now(),
        source = "labflow",
        entityType = "lab_report_release",
        entityId = report.id,
        hospitalId = report.hospitalId,
        payload =
          mapOf(
            "reportId" to report.id,
            "accessionId" to report.accessionId,
            "patientId" to report.patientId,
            "reportRef" to report.reportRef,
            "releasedBy" to report.releasedBy,
            "status" to report.status,
            "location" to "LAB_WORKLIST",
          ),
      ),
    )
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val rounds = roundRepository.findByHospitalIdOrderByRoundDateDescCreatedAtDesc(hospitalId)
    val tasks = taskRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val accessions = accessionRepository.findByHospitalIdOrderByAccessionedAtDesc(hospitalId)
    val results = resultRepository.findByHospitalIdOrderByEnteredAtDesc(hospitalId)
    val callbacks = callbackRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val reports = reportRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "plannedRounds" to rounds.count { it.status == "PLANNED" },
      "activeRounds" to rounds.count { it.status == "IN_PROGRESS" },
      "pendingTasks" to tasks.count { it.status == "PENDING" },
      "collectedTasks" to tasks.count { it.status == "COLLECTED" },
      "accessionedSamples" to accessions.count { it.status == "ACCESSIONED" || it.status == "RECEIVED" },
      "criticalResults" to results.count { it.flag == "CRITICAL" },
      "pendingCallbacks" to callbacks.count { it.status == "PENDING" },
      "releasedReports" to reports.count { it.status == "RELEASED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun requireStatus(
    raw: String?,
    allowed: Set<String>,
    code: String,
  ): String {
    val status = normalize(raw)
    require(status != null && status in allowed) { code }
    return status
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("LABFLOW_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "LABFLOW_PATIENT_NOT_FOUND" }
  }
}
