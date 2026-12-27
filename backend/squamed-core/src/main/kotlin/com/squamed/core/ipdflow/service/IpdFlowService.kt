package com.squamed.core.ipdflow.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.ipdflow.api.IpdFlowCaseDto
import com.squamed.core.ipdflow.api.IpdFlowCaseRequest
import com.squamed.core.ipdflow.api.IpdFlowCaseStatusRequest
import com.squamed.core.ipdflow.api.IpdFlowDischargeDto
import com.squamed.core.ipdflow.api.IpdFlowDischargeRequest
import com.squamed.core.ipdflow.api.IpdFlowDischargeStatusRequest
import com.squamed.core.ipdflow.api.IpdFlowEmarDoseDto
import com.squamed.core.ipdflow.api.IpdFlowEmarDoseRequest
import com.squamed.core.ipdflow.api.IpdFlowEmarStatusRequest
import com.squamed.core.ipdflow.api.IpdFlowNursingTaskDto
import com.squamed.core.ipdflow.api.IpdFlowNursingTaskRequest
import com.squamed.core.ipdflow.api.IpdFlowNursingTaskStatusRequest
import com.squamed.core.ipdflow.api.IpdFlowRoundNoteDto
import com.squamed.core.ipdflow.api.IpdFlowRoundNoteRequest
import com.squamed.core.ipdflow.api.IpdFlowTransferDto
import com.squamed.core.ipdflow.api.IpdFlowTransferRequest
import com.squamed.core.ipdflow.api.IpdFlowTransferStatusRequest
import com.squamed.core.ipdflow.domain.IpdFlowAdmissionCase
import com.squamed.core.ipdflow.domain.IpdFlowBedTransferEvent
import com.squamed.core.ipdflow.domain.IpdFlowDischargeWorkflow
import com.squamed.core.ipdflow.domain.IpdFlowEmarDose
import com.squamed.core.ipdflow.domain.IpdFlowNursingTaskItem
import com.squamed.core.ipdflow.domain.IpdFlowWardRoundNote
import com.squamed.core.ipdflow.repository.IpdFlowAdmissionCaseRepository
import com.squamed.core.ipdflow.repository.IpdFlowBedTransferEventRepository
import com.squamed.core.ipdflow.repository.IpdFlowDischargeWorkflowRepository
import com.squamed.core.ipdflow.repository.IpdFlowEmarDoseRepository
import com.squamed.core.ipdflow.repository.IpdFlowNursingTaskItemRepository
import com.squamed.core.ipdflow.repository.IpdFlowWardRoundNoteRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class IpdFlowService(
  private val caseRepository: IpdFlowAdmissionCaseRepository,
  private val nursingTaskRepository: IpdFlowNursingTaskItemRepository,
  private val emarRepository: IpdFlowEmarDoseRepository,
  private val dischargeRepository: IpdFlowDischargeWorkflowRepository,
  private val transferRepository: IpdFlowBedTransferEventRepository,
  private val roundNoteRepository: IpdFlowWardRoundNoteRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val CASE_STATUSES = setOf("ADMITTED", "TRANSFERRED", "DISCHARGE_PENDING", "DISCHARGED")
    val TASK_STATUSES = setOf("OPEN", "IN_PROGRESS", "DONE")
    val EMAR_STATUSES = setOf("DUE", "ADMINISTERED", "REFUSED")
    val DISCHARGE_STATUSES = setOf("PENDING", "CHECKLIST_DONE", "APPROVED", "COMPLETED")
    val TRANSFER_STATUSES = setOf("REQUESTED", "COMPLETED", "CANCELLED")
  }

  // --- Admission cases ------------------------------------------------------
  @Transactional(readOnly = true)
  fun cases(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<IpdFlowCaseDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CASE_STATUSES) { "IPDFLOW_CASE_STATUS_INVALID" }
    return caseRepository
      .findByHospitalIdOrderByAdmittedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { IpdFlowCaseDto.from(it) }
  }

  @Transactional
  fun createCase(
    hospitalId: UUID,
    req: IpdFlowCaseRequest,
  ): IpdFlowCaseDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("IPDFLOW_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val saved =
      caseRepository.save(
        IpdFlowAdmissionCase(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = req.admissionId,
          ward =
            req.ward
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          bedCode =
            req.bedCode
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          doctorId = req.doctorId,
          nurseId = req.nurseId,
          status = "ADMITTED",
          admittedAt = Instant.now(),
          expectedDischargeAt = req.expectedDischargeAt,
        ),
      )
    return IpdFlowCaseDto.from(saved)
  }

  @Transactional
  fun updateCaseStatus(
    id: UUID,
    hospitalId: UUID,
    req: IpdFlowCaseStatusRequest,
  ): IpdFlowCaseDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CASE_STATUSES) { "IPDFLOW_CASE_STATUS_INVALID" }
    val entity =
      caseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IPDFLOW_CASE_NOT_FOUND")
    entity.status = status
    req.ward?.let { entity.ward = it.trim().take(80).ifEmpty { null } }
    req.bedCode?.let { entity.bedCode = it.trim().take(40).ifEmpty { null } }
    return IpdFlowCaseDto.from(caseRepository.save(entity))
  }

  // --- Nursing tasks --------------------------------------------------------
  @Transactional(readOnly = true)
  fun nursingTasks(
    hospitalId: UUID,
    caseId: UUID?,
    status: String?,
  ): List<IpdFlowNursingTaskDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TASK_STATUSES) { "IPDFLOW_TASK_STATUS_INVALID" }
    return nursingTaskRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { caseId == null || it.caseId == caseId }
      .filter { st == null || it.status == st }
      .map { IpdFlowNursingTaskDto.from(it) }
  }

  @Transactional
  fun createNursingTask(
    hospitalId: UUID,
    req: IpdFlowNursingTaskRequest,
  ): IpdFlowNursingTaskDto {
    val taskType =
      req.taskType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(taskType.isNotEmpty() && taskType.length <= 40) { "IPDFLOW_TASK_TYPE_INVALID" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "IPDFLOW_TASK_TITLE_INVALID" }
    val caseId = req.caseId?.also { findCase(hospitalId, it) }
    val saved =
      nursingTaskRepository.save(
        IpdFlowNursingTaskItem(
          hospitalId = hospitalId,
          caseId = caseId,
          taskType = taskType,
          title = title,
          dueAt = req.dueAt,
          status = "OPEN",
          assignedTo = req.assignedTo,
        ),
      )
    return IpdFlowNursingTaskDto.from(saved)
  }

  @Transactional
  fun updateNursingTaskStatus(
    id: UUID,
    hospitalId: UUID,
    req: IpdFlowNursingTaskStatusRequest,
  ): IpdFlowNursingTaskDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TASK_STATUSES) { "IPDFLOW_TASK_STATUS_INVALID" }
    val entity =
      nursingTaskRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IPDFLOW_TASK_NOT_FOUND")
    entity.status = status
    entity.completedAt = if (status == "DONE") Instant.now() else null
    req.assignedTo?.let { entity.assignedTo = it }
    return IpdFlowNursingTaskDto.from(nursingTaskRepository.save(entity))
  }

  // --- eMAR -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun emarDoses(
    hospitalId: UUID,
    caseId: UUID?,
    status: String?,
  ): List<IpdFlowEmarDoseDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in EMAR_STATUSES) { "IPDFLOW_EMAR_STATUS_INVALID" }
    return emarRepository
      .findByHospitalIdOrderByDueAtAsc(hospitalId)
      .filter { caseId == null || it.caseId == caseId }
      .filter { st == null || it.status == st }
      .map { IpdFlowEmarDoseDto.from(it) }
  }

  @Transactional
  fun createEmarDose(
    hospitalId: UUID,
    req: IpdFlowEmarDoseRequest,
  ): IpdFlowEmarDoseDto {
    val drugName = req.drugName?.trim().orEmpty()
    require(drugName.isNotEmpty() && drugName.length <= 160) { "IPDFLOW_EMAR_DRUG_INVALID" }
    val dose = req.dose?.trim().orEmpty()
    require(dose.isNotEmpty() && dose.length <= 80) { "IPDFLOW_EMAR_DOSE_INVALID" }
    val dueAt = req.dueAt ?: throw IllegalArgumentException("IPDFLOW_EMAR_DUE_AT_REQUIRED")
    val caseId = req.caseId?.also { findCase(hospitalId, it) }
    val saved =
      emarRepository.save(
        IpdFlowEmarDose(
          hospitalId = hospitalId,
          caseId = caseId,
          patientId = req.patientId,
          drugName = drugName,
          dose = dose,
          dueAt = dueAt,
          status = "DUE",
        ),
      )
    return IpdFlowEmarDoseDto.from(saved)
  }

  @Transactional
  fun updateEmarStatus(
    id: UUID,
    hospitalId: UUID,
    req: IpdFlowEmarStatusRequest,
  ): IpdFlowEmarDoseDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in EMAR_STATUSES) { "IPDFLOW_EMAR_STATUS_INVALID" }
    val entity =
      emarRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IPDFLOW_EMAR_NOT_FOUND")
    val wasAdministered = entity.status == "ADMINISTERED"
    entity.status = status
    req.barcodeVerified?.let { entity.barcodeVerified = it }
    if (status == "ADMINISTERED") {
      req.administeredBy?.let { entity.administeredBy = it }
      if (entity.administeredAt == null) entity.administeredAt = Instant.now()
    } else {
      entity.administeredAt = null
      entity.administeredBy = null
    }
    val saved = emarRepository.save(entity)
    if (status == "ADMINISTERED" && !wasAdministered) publishEmarAdministered(saved)
    return IpdFlowEmarDoseDto.from(saved)
  }

  private fun publishEmarAdministered(dose: IpdFlowEmarDose) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "ipdflow.med_administered",
        occurredAt = Instant.now(),
        source = "ipdflow",
        entityType = "emar_dose",
        entityId = dose.id,
        hospitalId = dose.hospitalId,
        payload =
          mapOf(
            "emarDoseId" to dose.id,
            "caseId" to dose.caseId,
            "patientId" to dose.patientId,
            "drugName" to dose.drugName,
            "dose" to dose.dose,
            "barcodeVerified" to dose.barcodeVerified,
            "status" to dose.status,
          ),
      ),
    )
  }

  // --- Discharge ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun discharges(
    hospitalId: UUID,
    caseId: UUID?,
    status: String?,
  ): List<IpdFlowDischargeDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DISCHARGE_STATUSES) { "IPDFLOW_DISCHARGE_STATUS_INVALID" }
    return dischargeRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { caseId == null || it.caseId == caseId }
      .filter { st == null || it.status == st }
      .map { IpdFlowDischargeDto.from(it) }
  }

  @Transactional
  fun createDischarge(
    hospitalId: UUID,
    req: IpdFlowDischargeRequest,
  ): IpdFlowDischargeDto {
    val caseId = req.caseId?.also { findCase(hospitalId, it) }
    val saved =
      dischargeRepository.save(
        IpdFlowDischargeWorkflow(
          hospitalId = hospitalId,
          caseId = caseId,
          patientId = req.patientId,
          checklistJson = req.checklistJson?.takeIf { it.isNotBlank() },
          ttoJson = req.ttoJson?.takeIf { it.isNotBlank() },
          finalBillInr = req.finalBillInr,
          status = "PENDING",
        ),
      )
    return IpdFlowDischargeDto.from(saved)
  }

  @Transactional
  fun updateDischargeStatus(
    id: UUID,
    hospitalId: UUID,
    req: IpdFlowDischargeStatusRequest,
  ): IpdFlowDischargeDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DISCHARGE_STATUSES) { "IPDFLOW_DISCHARGE_STATUS_INVALID" }
    val entity =
      dischargeRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IPDFLOW_DISCHARGE_NOT_FOUND")
    val wasCompleted = entity.status == "COMPLETED"
    entity.status = status
    req.checklistJson?.let { entity.checklistJson = it.takeIf { v -> v.isNotBlank() } }
    req.ttoJson?.let { entity.ttoJson = it.takeIf { v -> v.isNotBlank() } }
    req.finalBillInr?.let { entity.finalBillInr = it }
    if (status == "APPROVED" || status == "COMPLETED") {
      req.approvedBy?.let { entity.approvedBy = it }
      if (entity.approvedAt == null) entity.approvedAt = Instant.now()
    }
    val saved = dischargeRepository.save(entity)
    if (status == "COMPLETED" && !wasCompleted) {
      saved.caseId?.let { caseId ->
        caseRepository.findByIdAndHospitalId(caseId, hospitalId)?.let { c ->
          c.status = "DISCHARGED"
          caseRepository.save(c)
        }
      }
      publishDischargeCompleted(saved)
    }
    return IpdFlowDischargeDto.from(saved)
  }

  private fun publishDischargeCompleted(workflow: IpdFlowDischargeWorkflow) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "ipdflow.discharge_completed",
        occurredAt = Instant.now(),
        source = "ipdflow",
        entityType = "discharge_workflow",
        entityId = workflow.id,
        hospitalId = workflow.hospitalId,
        payload =
          mapOf(
            "dischargeId" to workflow.id,
            "caseId" to workflow.caseId,
            "patientId" to workflow.patientId,
            "finalBillInr" to workflow.finalBillInr,
            "status" to workflow.status,
          ),
      ),
    )
  }

  // --- Bed transfers --------------------------------------------------------
  @Transactional(readOnly = true)
  fun transfers(
    hospitalId: UUID,
    caseId: UUID?,
    status: String?,
  ): List<IpdFlowTransferDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TRANSFER_STATUSES) { "IPDFLOW_TRANSFER_STATUS_INVALID" }
    return transferRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { caseId == null || it.caseId == caseId }
      .filter { st == null || it.status == st }
      .map { IpdFlowTransferDto.from(it) }
  }

  @Transactional
  fun createTransfer(
    hospitalId: UUID,
    req: IpdFlowTransferRequest,
  ): IpdFlowTransferDto {
    val toBed =
      req.toBed
        ?.trim()
        ?.take(40)
        ?.ifEmpty { null }
    require(toBed != null) { "IPDFLOW_TRANSFER_TO_BED_REQUIRED" }
    val caseId = req.caseId?.also { findCase(hospitalId, it) }
    val saved =
      transferRepository.save(
        IpdFlowBedTransferEvent(
          hospitalId = hospitalId,
          caseId = caseId,
          fromBed =
            req.fromBed
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          toBed = toBed,
          status = "REQUESTED",
        ),
      )
    return IpdFlowTransferDto.from(saved)
  }

  @Transactional
  fun updateTransferStatus(
    id: UUID,
    hospitalId: UUID,
    req: IpdFlowTransferStatusRequest,
  ): IpdFlowTransferDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TRANSFER_STATUSES) { "IPDFLOW_TRANSFER_STATUS_INVALID" }
    val entity =
      transferRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IPDFLOW_TRANSFER_NOT_FOUND")
    val wasCompleted = entity.status == "COMPLETED"
    entity.status = status
    entity.completedAt = if (status == "COMPLETED") Instant.now() else null
    val saved = transferRepository.save(entity)
    if (status == "COMPLETED" && !wasCompleted) {
      saved.caseId?.let { caseId ->
        caseRepository.findByIdAndHospitalId(caseId, hospitalId)?.let { c ->
          c.status = "TRANSFERRED"
          saved.toBed?.let { c.bedCode = it }
          caseRepository.save(c)
        }
      }
      publishBedTransferred(saved)
    }
    return IpdFlowTransferDto.from(saved)
  }

  private fun publishBedTransferred(transfer: IpdFlowBedTransferEvent) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "ipdflow.bed_transferred",
        occurredAt = Instant.now(),
        source = "ipdflow",
        entityType = "bed_transfer_event",
        entityId = transfer.id,
        hospitalId = transfer.hospitalId,
        payload =
          mapOf(
            "transferId" to transfer.id,
            "caseId" to transfer.caseId,
            "fromBed" to transfer.fromBed,
            "toBed" to transfer.toBed,
            "status" to transfer.status,
          ),
      ),
    )
  }

  // --- Ward round notes -----------------------------------------------------
  @Transactional(readOnly = true)
  fun roundNotes(
    hospitalId: UUID,
    caseId: UUID?,
  ): List<IpdFlowRoundNoteDto> =
    roundNoteRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { caseId == null || it.caseId == caseId }
      .map { IpdFlowRoundNoteDto.from(it) }

  @Transactional
  fun createRoundNote(
    hospitalId: UUID,
    req: IpdFlowRoundNoteRequest,
  ): IpdFlowRoundNoteDto {
    val caseId = req.caseId?.also { findCase(hospitalId, it) }
    val saved =
      roundNoteRepository.save(
        IpdFlowWardRoundNote(
          hospitalId = hospitalId,
          caseId = caseId,
          note = req.note?.trim()?.takeIf { it.isNotEmpty() },
          status = "RECORDED",
          recordedBy = req.recordedBy,
          recordedAt = Instant.now(),
        ),
      )
    return IpdFlowRoundNoteDto.from(saved)
  }

  // --- Summary --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val cases = caseRepository.findByHospitalIdOrderByAdmittedAtDesc(hospitalId)
    val tasks = nursingTaskRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val doses = emarRepository.findByHospitalIdOrderByDueAtAsc(hospitalId)
    val discharges = dischargeRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val transfers = transferRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "admittedCases" to cases.count { it.status == "ADMITTED" },
      "dischargePending" to cases.count { it.status == "DISCHARGE_PENDING" },
      "openNursingTasks" to tasks.count { it.status == "OPEN" || it.status == "IN_PROGRESS" },
      "dueEmarDoses" to doses.count { it.status == "DUE" },
      "pendingDischarges" to discharges.count { it.status == "PENDING" || it.status == "CHECKLIST_DONE" || it.status == "APPROVED" },
      "pendingTransfers" to transfers.count { it.status == "REQUESTED" },
    )
  }

  // --- Helpers --------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("IPDFLOW_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "IPDFLOW_PATIENT_NOT_FOUND" }
    return patient
  }

  private fun findCase(
    hospitalId: UUID,
    caseId: UUID,
  ): IpdFlowAdmissionCase =
    caseRepository.findByIdAndHospitalId(caseId, hospitalId)
      ?: throw IllegalArgumentException("IPDFLOW_CASE_NOT_FOUND")
}
