package com.squamed.core.opdflow.api

import com.squamed.core.opdflow.domain.OpdFollowup
import com.squamed.core.opdflow.domain.OpdNote
import com.squamed.core.opdflow.domain.OpdOrder
import com.squamed.core.opdflow.domain.OpdPrescription
import com.squamed.core.opdflow.domain.OpdResultLink
import com.squamed.core.opdflow.domain.OpdVisit
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class VisitDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val doctorId: UUID?,
  val visitDate: LocalDate,
  val tokenNo: String?,
  val chiefComplaint: String?,
  val status: String,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OpdVisit) =
      VisitDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        doctorId = entity.doctorId,
        visitDate = entity.visitDate,
        tokenNo = entity.tokenNo,
        chiefComplaint = entity.chiefComplaint,
        status = entity.status,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class VisitRequest(
  val patientId: UUID? = null,
  val doctorId: UUID? = null,
  val visitDate: LocalDate? = null,
  val tokenNo: String? = null,
  val chiefComplaint: String? = null,
  val status: String? = null,
)

data class VisitStatusRequest(
  val status: String? = null,
)

data class NoteDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val visitId: UUID?,
  val patientId: UUID?,
  val subjective: String?,
  val objective: String?,
  val assessment: String?,
  val plan: String?,
  val languageCode: String,
  val status: String,
  val signedBy: UUID?,
  val signedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OpdNote) =
      NoteDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        visitId = entity.visitId,
        patientId = entity.patientId,
        subjective = entity.subjective,
        objective = entity.objective,
        assessment = entity.assessment,
        plan = entity.plan,
        languageCode = entity.languageCode,
        status = entity.status,
        signedBy = entity.signedBy,
        signedAt = entity.signedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class NoteRequest(
  val visitId: UUID? = null,
  val patientId: UUID? = null,
  val subjective: String? = null,
  val objective: String? = null,
  val assessment: String? = null,
  val plan: String? = null,
  val languageCode: String? = null,
  val status: String? = null,
)

data class NoteStatusRequest(
  val status: String? = null,
  val signedBy: UUID? = null,
)

data class OrderDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val visitId: UUID?,
  val patientId: UUID?,
  val orderType: String,
  val itemName: String,
  val details: String?,
  val status: String,
  val orderedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OpdOrder) =
      OrderDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        visitId = entity.visitId,
        patientId = entity.patientId,
        orderType = entity.orderType,
        itemName = entity.itemName,
        details = entity.details,
        status = entity.status,
        orderedAt = entity.orderedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OrderRequest(
  val visitId: UUID? = null,
  val patientId: UUID? = null,
  val orderType: String? = null,
  val itemName: String? = null,
  val details: String? = null,
  val status: String? = null,
)

data class OrderStatusRequest(
  val status: String? = null,
)

data class ResultDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val visitId: UUID?,
  val orderId: UUID?,
  val resultSummary: String?,
  val status: String,
  val reviewedBy: UUID?,
  val reviewedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OpdResultLink) =
      ResultDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        visitId = entity.visitId,
        orderId = entity.orderId,
        resultSummary = entity.resultSummary,
        status = entity.status,
        reviewedBy = entity.reviewedBy,
        reviewedAt = entity.reviewedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ResultRequest(
  val visitId: UUID? = null,
  val orderId: UUID? = null,
  val resultSummary: String? = null,
  val status: String? = null,
  val reviewedBy: UUID? = null,
)

data class ResultStatusRequest(
  val status: String? = null,
  val reviewedBy: UUID? = null,
  val resultSummary: String? = null,
)

data class PrescriptionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val visitId: UUID?,
  val patientId: UUID?,
  val drugName: String,
  val dose: String?,
  val frequency: String?,
  val durationDays: Int?,
  val languageCode: String,
  val status: String,
  val issuedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OpdPrescription) =
      PrescriptionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        visitId = entity.visitId,
        patientId = entity.patientId,
        drugName = entity.drugName,
        dose = entity.dose,
        frequency = entity.frequency,
        durationDays = entity.durationDays,
        languageCode = entity.languageCode,
        status = entity.status,
        issuedAt = entity.issuedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PrescriptionRequest(
  val visitId: UUID? = null,
  val patientId: UUID? = null,
  val drugName: String? = null,
  val dose: String? = null,
  val frequency: String? = null,
  val durationDays: Int? = null,
  val languageCode: String? = null,
  val status: String? = null,
)

data class PrescriptionStatusRequest(
  val status: String? = null,
)

data class FollowupDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val visitId: UUID?,
  val patientId: UUID?,
  val followUpDate: LocalDate?,
  val instructions: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OpdFollowup) =
      FollowupDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        visitId = entity.visitId,
        patientId = entity.patientId,
        followUpDate = entity.followUpDate,
        instructions = entity.instructions,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FollowupRequest(
  val visitId: UUID? = null,
  val patientId: UUID? = null,
  val followUpDate: LocalDate? = null,
  val instructions: String? = null,
  val status: String? = null,
)

data class FollowupStatusRequest(
  val status: String? = null,
)
