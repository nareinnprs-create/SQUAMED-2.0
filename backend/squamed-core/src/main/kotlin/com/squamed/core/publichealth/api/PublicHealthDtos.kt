package com.squamed.core.publichealth.api

import com.squamed.core.publichealth.domain.NationalProgramMaster
import com.squamed.core.publichealth.domain.NotifiableCase
import com.squamed.core.publichealth.domain.NotifiableDiseaseMaster
import com.squamed.core.publichealth.domain.OutbreakAlert
import com.squamed.core.publichealth.domain.ProgramEnrollment
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class DiseaseMasterView(
  val code: String,
  val name: String,
  val category: String?,
  val authority: String?,
  val isActive: Boolean,
  val sortOrder: Int,
) {
  companion object {
    fun from(e: NotifiableDiseaseMaster) = DiseaseMasterView(e.code, e.name, e.category, e.authority, e.isActive, e.sortOrder)
  }
}

data class ProgramMasterView(
  val code: String,
  val name: String,
  val authority: String?,
  val description: String?,
  val isActive: Boolean,
  val sortOrder: Int,
) {
  companion object {
    fun from(e: NationalProgramMaster) = ProgramMasterView(e.code, e.name, e.authority, e.description, e.isActive, e.sortOrder)
  }
}

data class CreateNotifiableCaseDto(
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val diseaseCode: String? = null,
  val severity: String? = null,
  val notes: String? = null,
)

data class NotifyCaseDto(
  val idspReference: String? = null,
  val ihihpReference: String? = null,
  val authority: String? = null,
  val notes: String? = null,
)

data class UpdateCaseStatusDto(
  val status: String? = null,
  val outcome: String? = null,
  val notes: String? = null,
)

data class NotifiableCaseView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val encounterId: UUID?,
  val diseaseCode: String,
  val diseaseName: String,
  val severity: String?,
  val status: String,
  val notificationStatus: String,
  val notifiedAt: Instant?,
  val authority: String?,
  val idspReference: String?,
  val ihihpReference: String?,
  val outcome: String?,
  val notes: String?,
  val reportedBy: UUID?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: NotifiableCase) =
      NotifiableCaseView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.encounterId,
        e.diseaseCode,
        e.diseaseName,
        e.severity,
        e.status,
        e.notificationStatus,
        e.notifiedAt,
        e.authority,
        e.idspReference,
        e.ihihpReference,
        e.outcome,
        e.notes,
        e.reportedBy,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class CaseSummaryView(
  val total: Int,
  val byDiseaseCode: Map<String, Int>,
  val byStatus: Map<String, Int>,
  val byNotificationStatus: Map<String, Int>,
)

data class CreateOutbreakDto(
  val diseaseCode: String? = null,
  val title: String? = null,
  val area: String? = null,
  val casesCount: Int? = null,
  val notes: String? = null,
)

data class CloseOutbreakDto(
  val notes: String? = null,
)

data class OutbreakAlertView(
  val id: UUID?,
  val hospitalId: UUID,
  val diseaseCode: String,
  val title: String,
  val area: String?,
  val casesCount: Int,
  val status: String,
  val detectedAt: Instant?,
  val closedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OutbreakAlert) =
      OutbreakAlertView(
        e.id,
        e.hospitalId,
        e.diseaseCode,
        e.title,
        e.area,
        e.casesCount,
        e.status,
        e.detectedAt,
        e.closedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class EnrollProgramDto(
  val patientId: UUID? = null,
  val programCode: String? = null,
  val enrollmentNumber: String? = null,
  val startDate: LocalDate? = null,
  val nextReviewDate: LocalDate? = null,
  val notes: String? = null,
)

data class UpdateEnrollmentStatusDto(
  val status: String? = null,
  val notes: String? = null,
  val nextReviewDate: LocalDate? = null,
)

data class ProgramEnrollmentView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val programCode: String,
  val programName: String,
  val enrollmentNumber: String?,
  val status: String,
  val startDate: LocalDate?,
  val nextReviewDate: LocalDate?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ProgramEnrollment) =
      ProgramEnrollmentView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.programCode,
        e.programName,
        e.enrollmentNumber,
        e.status,
        e.startDate,
        e.nextReviewDate,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}
