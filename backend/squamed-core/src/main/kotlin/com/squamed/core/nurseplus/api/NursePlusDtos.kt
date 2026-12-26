package com.squamed.core.nurseplus.api

import com.squamed.core.nurseplus.domain.NursePlusAcuityScore
import com.squamed.core.nurseplus.domain.NursePlusBedTurnoverTask
import com.squamed.core.nurseplus.domain.NursePlusHandoverItem
import com.squamed.core.nurseplus.domain.NursePlusNursingQualityCheck
import com.squamed.core.nurseplus.domain.NursePlusNursingTask
import com.squamed.core.nurseplus.domain.NursePlusPatientAssignment
import com.squamed.core.nurseplus.domain.NursePlusShiftCensus
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class NursePlusShiftCensusDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ward: String,
  val shift: String,
  val censusDate: LocalDate,
  val totalBeds: Int,
  val occupiedBeds: Int,
  val admissions: Int,
  val discharges: Int,
  val transfers: Int,
  val status: String,
  val submittedBy: UUID?,
  val submittedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: NursePlusShiftCensus) =
      NursePlusShiftCensusDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ward = entity.ward,
        shift = entity.shift,
        censusDate = entity.censusDate,
        totalBeds = entity.totalBeds,
        occupiedBeds = entity.occupiedBeds,
        admissions = entity.admissions,
        discharges = entity.discharges,
        transfers = entity.transfers,
        status = entity.status,
        submittedBy = entity.submittedBy,
        submittedAt = entity.submittedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class NursePlusShiftCensusRequest(
  val ward: String? = null,
  val shift: String? = null,
  val censusDate: LocalDate? = null,
  val totalBeds: Int? = null,
  val occupiedBeds: Int? = null,
  val admissions: Int? = null,
  val discharges: Int? = null,
  val transfers: Int? = null,
  val submittedBy: UUID? = null,
)

data class NursePlusShiftCensusStatusRequest(
  val status: String? = null,
  val submittedBy: UUID? = null,
)

data class NursePlusNursingTaskDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val ward: String?,
  val taskType: String,
  val title: String,
  val dueAt: Instant?,
  val priority: String,
  val status: String,
  val assignedTo: UUID?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: NursePlusNursingTask) =
      NursePlusNursingTaskDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        ward = entity.ward,
        taskType = entity.taskType,
        title = entity.title,
        dueAt = entity.dueAt,
        priority = entity.priority,
        status = entity.status,
        assignedTo = entity.assignedTo,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class NursePlusNursingTaskRequest(
  val patientId: UUID? = null,
  val ward: String? = null,
  val taskType: String? = null,
  val title: String? = null,
  val dueAt: Instant? = null,
  val priority: String? = null,
  val assignedTo: UUID? = null,
)

data class NursePlusNursingTaskStatusRequest(
  val status: String? = null,
  val assignedTo: UUID? = null,
)

data class NursePlusPatientAssignmentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val ward: String,
  val bedCode: String?,
  val nurseName: String,
  val shift: String,
  val acuity: String,
  val status: String,
  val assignedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: NursePlusPatientAssignment) =
      NursePlusPatientAssignmentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        ward = entity.ward,
        bedCode = entity.bedCode,
        nurseName = entity.nurseName,
        shift = entity.shift,
        acuity = entity.acuity,
        status = entity.status,
        assignedAt = entity.assignedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class NursePlusPatientAssignmentRequest(
  val patientId: UUID? = null,
  val ward: String? = null,
  val bedCode: String? = null,
  val nurseName: String? = null,
  val shift: String? = null,
  val acuity: String? = null,
)

data class NursePlusPatientAssignmentStatusRequest(
  val status: String? = null,
)

data class NursePlusAcuityScoreDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val ward: String?,
  val score: Int,
  val level: String,
  val status: String,
  val recordedBy: UUID?,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: NursePlusAcuityScore) =
      NursePlusAcuityScoreDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        ward = entity.ward,
        score = entity.score,
        level = entity.level,
        status = entity.status,
        recordedBy = entity.recordedBy,
        recordedAt = entity.recordedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class NursePlusAcuityScoreRequest(
  val patientId: UUID? = null,
  val ward: String? = null,
  val score: Int? = null,
  val level: String? = null,
  val recordedBy: UUID? = null,
)

data class NursePlusAcuityScoreStatusRequest(
  val status: String? = null,
  val recordedBy: UUID? = null,
)

data class NursePlusHandoverItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val ward: String,
  val shift: String,
  val summary: String?,
  val status: String,
  val acceptedBy: UUID?,
  val acceptedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: NursePlusHandoverItem) =
      NursePlusHandoverItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        ward = entity.ward,
        shift = entity.shift,
        summary = entity.summary,
        status = entity.status,
        acceptedBy = entity.acceptedBy,
        acceptedAt = entity.acceptedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class NursePlusHandoverItemRequest(
  val patientId: UUID? = null,
  val ward: String? = null,
  val shift: String? = null,
  val summary: String? = null,
)

data class NursePlusHandoverItemStatusRequest(
  val status: String? = null,
  val acceptedBy: UUID? = null,
)

data class NursePlusBedTurnoverTaskDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ward: String,
  val bedCode: String,
  val priority: String,
  val status: String,
  val assignedTo: UUID?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: NursePlusBedTurnoverTask) =
      NursePlusBedTurnoverTaskDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ward = entity.ward,
        bedCode = entity.bedCode,
        priority = entity.priority,
        status = entity.status,
        assignedTo = entity.assignedTo,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class NursePlusBedTurnoverTaskRequest(
  val ward: String? = null,
  val bedCode: String? = null,
  val priority: String? = null,
  val assignedTo: UUID? = null,
)

data class NursePlusBedTurnoverTaskStatusRequest(
  val status: String? = null,
  val assignedTo: UUID? = null,
)

data class NursePlusNursingQualityCheckDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ward: String,
  val checkType: String,
  val result: String,
  val status: String,
  val checkedBy: UUID?,
  val checkedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: NursePlusNursingQualityCheck) =
      NursePlusNursingQualityCheckDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ward = entity.ward,
        checkType = entity.checkType,
        result = entity.result,
        status = entity.status,
        checkedBy = entity.checkedBy,
        checkedAt = entity.checkedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class NursePlusNursingQualityCheckRequest(
  val ward: String? = null,
  val checkType: String? = null,
  val result: String? = null,
  val checkedBy: UUID? = null,
)

data class NursePlusNursingQualityCheckStatusRequest(
  val status: String? = null,
  val checkedBy: UUID? = null,
)
