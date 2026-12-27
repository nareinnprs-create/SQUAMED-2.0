package com.squamed.core.labflow.api

import com.squamed.core.labflow.domain.LabFlowAccessionRecord
import com.squamed.core.labflow.domain.LabFlowCollectionRound
import com.squamed.core.labflow.domain.LabFlowCollectionTask
import com.squamed.core.labflow.domain.LabFlowCriticalCallback
import com.squamed.core.labflow.domain.LabFlowReportRelease
import com.squamed.core.labflow.domain.LabFlowResultEntry
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class LabFlowRoundDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ward: String?,
  val collectorId: UUID?,
  val roundDate: LocalDate,
  val status: String,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LabFlowCollectionRound) =
      LabFlowRoundDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ward = entity.ward,
        collectorId = entity.collectorId,
        roundDate = entity.roundDate,
        status = entity.status,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LabFlowRoundRequest(
  val ward: String? = null,
  val collectorId: UUID? = null,
  val roundDate: LocalDate? = null,
)

data class LabFlowTaskDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val roundId: UUID?,
  val patientId: UUID?,
  val orderRef: String?,
  val sampleType: String?,
  val barcode: String?,
  val status: String,
  val collectedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LabFlowCollectionTask) =
      LabFlowTaskDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        roundId = entity.roundId,
        patientId = entity.patientId,
        orderRef = entity.orderRef,
        sampleType = entity.sampleType,
        barcode = entity.barcode,
        status = entity.status,
        collectedAt = entity.collectedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LabFlowTaskRequest(
  val roundId: UUID? = null,
  val patientId: UUID? = null,
  val orderRef: String? = null,
  val sampleType: String? = null,
  val barcode: String? = null,
)

data class LabFlowAccessionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val barcode: String,
  val sampleType: String?,
  val status: String,
  val accessionedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LabFlowAccessionRecord) =
      LabFlowAccessionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        barcode = entity.barcode,
        sampleType = entity.sampleType,
        status = entity.status,
        accessionedAt = entity.accessionedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LabFlowAccessionRequest(
  val patientId: UUID? = null,
  val barcode: String? = null,
  val sampleType: String? = null,
)

data class LabFlowResultDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val accessionId: UUID?,
  val patientId: UUID?,
  val testName: String,
  val resultValue: String?,
  val unit: String?,
  val flag: String?,
  val status: String,
  val enteredBy: UUID?,
  val enteredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LabFlowResultEntry) =
      LabFlowResultDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        accessionId = entity.accessionId,
        patientId = entity.patientId,
        testName = entity.testName,
        resultValue = entity.resultValue,
        unit = entity.unit,
        flag = entity.flag,
        status = entity.status,
        enteredBy = entity.enteredBy,
        enteredAt = entity.enteredAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LabFlowResultRequest(
  val accessionId: UUID? = null,
  val patientId: UUID? = null,
  val testName: String? = null,
  val resultValue: String? = null,
  val unit: String? = null,
  val flag: String? = null,
  val enteredBy: UUID? = null,
)

data class LabFlowCallbackDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val resultId: UUID?,
  val patientId: UUID?,
  val calledTo: String?,
  val readBackBy: UUID?,
  val status: String,
  val calledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LabFlowCriticalCallback) =
      LabFlowCallbackDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        resultId = entity.resultId,
        patientId = entity.patientId,
        calledTo = entity.calledTo,
        readBackBy = entity.readBackBy,
        status = entity.status,
        calledAt = entity.calledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LabFlowCallbackRequest(
  val resultId: UUID? = null,
  val patientId: UUID? = null,
  val calledTo: String? = null,
  val readBackBy: UUID? = null,
)

data class LabFlowReportDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val accessionId: UUID?,
  val patientId: UUID?,
  val reportRef: String?,
  val status: String,
  val releasedBy: UUID?,
  val releasedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LabFlowReportRelease) =
      LabFlowReportDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        accessionId = entity.accessionId,
        patientId = entity.patientId,
        reportRef = entity.reportRef,
        status = entity.status,
        releasedBy = entity.releasedBy,
        releasedAt = entity.releasedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LabFlowReportRequest(
  val accessionId: UUID? = null,
  val patientId: UUID? = null,
  val reportRef: String? = null,
)

data class LabFlowStatusRequest(
  val status: String? = null,
  val flag: String? = null,
  val calledTo: String? = null,
  val readBackBy: UUID? = null,
  val releasedBy: UUID? = null,
  val collectorId: UUID? = null,
)
