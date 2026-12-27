package com.squamed.core.ipdflow.api

import com.squamed.core.ipdflow.domain.IpdFlowAdmissionCase
import com.squamed.core.ipdflow.domain.IpdFlowBedTransferEvent
import com.squamed.core.ipdflow.domain.IpdFlowDischargeWorkflow
import com.squamed.core.ipdflow.domain.IpdFlowEmarDose
import com.squamed.core.ipdflow.domain.IpdFlowNursingTaskItem
import com.squamed.core.ipdflow.domain.IpdFlowWardRoundNote
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class IpdFlowCaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val admissionId: UUID?,
  val ward: String?,
  val bedCode: String?,
  val doctorId: UUID?,
  val nurseId: UUID?,
  val status: String,
  val admittedAt: Instant?,
  val expectedDischargeAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: IpdFlowAdmissionCase) =
      IpdFlowCaseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        admissionId = entity.admissionId,
        ward = entity.ward,
        bedCode = entity.bedCode,
        doctorId = entity.doctorId,
        nurseId = entity.nurseId,
        status = entity.status,
        admittedAt = entity.admittedAt,
        expectedDischargeAt = entity.expectedDischargeAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class IpdFlowCaseRequest(
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val ward: String? = null,
  val bedCode: String? = null,
  val doctorId: UUID? = null,
  val nurseId: UUID? = null,
  val expectedDischargeAt: Instant? = null,
)

data class IpdFlowCaseStatusRequest(
  val status: String? = null,
  val ward: String? = null,
  val bedCode: String? = null,
)

data class IpdFlowNursingTaskDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val taskType: String,
  val title: String,
  val dueAt: Instant?,
  val status: String,
  val assignedTo: UUID?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: IpdFlowNursingTaskItem) =
      IpdFlowNursingTaskDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseId = entity.caseId,
        taskType = entity.taskType,
        title = entity.title,
        dueAt = entity.dueAt,
        status = entity.status,
        assignedTo = entity.assignedTo,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class IpdFlowNursingTaskRequest(
  val caseId: UUID? = null,
  val taskType: String? = null,
  val title: String? = null,
  val dueAt: Instant? = null,
  val assignedTo: UUID? = null,
)

data class IpdFlowNursingTaskStatusRequest(
  val status: String? = null,
  val assignedTo: UUID? = null,
)

data class IpdFlowEmarDoseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val patientId: UUID?,
  val drugName: String,
  val dose: String,
  val dueAt: Instant?,
  val barcodeVerified: Boolean,
  val status: String,
  val administeredBy: UUID?,
  val administeredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: IpdFlowEmarDose) =
      IpdFlowEmarDoseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseId = entity.caseId,
        patientId = entity.patientId,
        drugName = entity.drugName,
        dose = entity.dose,
        dueAt = entity.dueAt,
        barcodeVerified = entity.barcodeVerified,
        status = entity.status,
        administeredBy = entity.administeredBy,
        administeredAt = entity.administeredAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class IpdFlowEmarDoseRequest(
  val caseId: UUID? = null,
  val patientId: UUID? = null,
  val drugName: String? = null,
  val dose: String? = null,
  val dueAt: Instant? = null,
)

data class IpdFlowEmarStatusRequest(
  val status: String? = null,
  val barcodeVerified: Boolean? = null,
  val administeredBy: UUID? = null,
)

data class IpdFlowDischargeDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val patientId: UUID?,
  val checklistJson: String?,
  val ttoJson: String?,
  val finalBillInr: BigDecimal?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: IpdFlowDischargeWorkflow) =
      IpdFlowDischargeDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseId = entity.caseId,
        patientId = entity.patientId,
        checklistJson = entity.checklistJson,
        ttoJson = entity.ttoJson,
        finalBillInr = entity.finalBillInr,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class IpdFlowDischargeRequest(
  val caseId: UUID? = null,
  val patientId: UUID? = null,
  val checklistJson: String? = null,
  val ttoJson: String? = null,
  val finalBillInr: BigDecimal? = null,
)

data class IpdFlowDischargeStatusRequest(
  val status: String? = null,
  val checklistJson: String? = null,
  val ttoJson: String? = null,
  val finalBillInr: BigDecimal? = null,
  val approvedBy: UUID? = null,
)

data class IpdFlowTransferDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val fromBed: String?,
  val toBed: String?,
  val status: String,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: IpdFlowBedTransferEvent) =
      IpdFlowTransferDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseId = entity.caseId,
        fromBed = entity.fromBed,
        toBed = entity.toBed,
        status = entity.status,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class IpdFlowTransferRequest(
  val caseId: UUID? = null,
  val fromBed: String? = null,
  val toBed: String? = null,
)

data class IpdFlowTransferStatusRequest(
  val status: String? = null,
)

data class IpdFlowRoundNoteDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val note: String?,
  val status: String,
  val recordedBy: UUID?,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: IpdFlowWardRoundNote) =
      IpdFlowRoundNoteDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseId = entity.caseId,
        note = entity.note,
        status = entity.status,
        recordedBy = entity.recordedBy,
        recordedAt = entity.recordedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class IpdFlowRoundNoteRequest(
  val caseId: UUID? = null,
  val note: String? = null,
  val recordedBy: UUID? = null,
)
