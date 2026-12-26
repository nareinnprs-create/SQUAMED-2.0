package com.squamed.core.clinicalchart.api

import com.squamed.core.clinicalchart.domain.ClinChartAlert
import com.squamed.core.clinicalchart.domain.ClinChartCareTeamMember
import com.squamed.core.clinicalchart.domain.ClinChartDischargeChecklist
import com.squamed.core.clinicalchart.domain.ClinChartDocument
import com.squamed.core.clinicalchart.domain.ClinChartNote
import com.squamed.core.clinicalchart.domain.ClinChartOrder
import com.squamed.core.clinicalchart.domain.ClinChartReferralLetter
import java.time.Instant
import java.util.UUID

data class ClinChartNoteDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val encounterId: UUID?,
  val noteType: String,
  val specialty: String?,
  val content: String?,
  val languageCode: String,
  val status: String,
  val authoredBy: UUID?,
  val authoredAt: Instant?,
  val signedBy: UUID?,
  val signedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinChartNote) =
      ClinChartNoteDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        encounterId = entity.encounterId,
        noteType = entity.noteType,
        specialty = entity.specialty,
        content = entity.content,
        languageCode = entity.languageCode,
        status = entity.status,
        authoredBy = entity.authoredBy,
        authoredAt = entity.authoredAt,
        signedBy = entity.signedBy,
        signedAt = entity.signedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinChartNoteRequest(
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val noteType: String? = null,
  val specialty: String? = null,
  val content: String? = null,
  val languageCode: String? = null,
)

data class ClinChartNoteStatusRequest(
  val status: String? = null,
  val signedBy: UUID? = null,
  val content: String? = null,
)

data class ClinChartOrderDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val encounterId: UUID?,
  val orderType: String,
  val itemName: String,
  val details: String?,
  val priority: String,
  val status: String,
  val orderedBy: UUID?,
  val orderedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinChartOrder) =
      ClinChartOrderDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        encounterId = entity.encounterId,
        orderType = entity.orderType,
        itemName = entity.itemName,
        details = entity.details,
        priority = entity.priority,
        status = entity.status,
        orderedBy = entity.orderedBy,
        orderedAt = entity.orderedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinChartOrderRequest(
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val orderType: String? = null,
  val itemName: String? = null,
  val details: String? = null,
  val priority: String? = null,
  val orderedBy: UUID? = null,
)

data class ClinChartOrderStatusRequest(
  val status: String? = null,
)

data class ClinChartAlertDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val alertType: String,
  val severity: String,
  val description: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinChartAlert) =
      ClinChartAlertDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        alertType = entity.alertType,
        severity = entity.severity,
        description = entity.description,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinChartAlertRequest(
  val patientId: UUID? = null,
  val alertType: String? = null,
  val severity: String? = null,
  val description: String? = null,
)

data class ClinChartAlertStatusRequest(
  val status: String? = null,
)

data class ClinChartCareTeamDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val staffId: UUID?,
  val staffName: String,
  val roleCode: String,
  val specialty: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinChartCareTeamMember) =
      ClinChartCareTeamDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        staffId = entity.staffId,
        staffName = entity.staffName,
        roleCode = entity.roleCode,
        specialty = entity.specialty,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinChartCareTeamRequest(
  val patientId: UUID? = null,
  val staffId: UUID? = null,
  val staffName: String? = null,
  val roleCode: String? = null,
  val specialty: String? = null,
)

data class ClinChartCareTeamStatusRequest(
  val status: String? = null,
)

data class ClinChartDocumentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val documentType: String,
  val title: String,
  val referenceRef: String?,
  val languageCode: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinChartDocument) =
      ClinChartDocumentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        documentType = entity.documentType,
        title = entity.title,
        referenceRef = entity.referenceRef,
        languageCode = entity.languageCode,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinChartDocumentRequest(
  val patientId: UUID? = null,
  val documentType: String? = null,
  val title: String? = null,
  val referenceRef: String? = null,
  val languageCode: String? = null,
)

data class ClinChartDocumentStatusRequest(
  val status: String? = null,
)

data class ClinChartDischargeChecklistDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val admissionId: UUID?,
  val itemName: String,
  val completed: Boolean,
  val status: String,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinChartDischargeChecklist) =
      ClinChartDischargeChecklistDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        admissionId = entity.admissionId,
        itemName = entity.itemName,
        completed = entity.completed,
        status = entity.status,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinChartDischargeChecklistRequest(
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val itemName: String? = null,
)

data class ClinChartDischargeChecklistStatusRequest(
  val status: String? = null,
)

data class ClinChartReferralLetterDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val referredTo: String,
  val reason: String?,
  val languageCode: String,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinChartReferralLetter) =
      ClinChartReferralLetterDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        referredTo = entity.referredTo,
        reason = entity.reason,
        languageCode = entity.languageCode,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinChartReferralLetterRequest(
  val patientId: UUID? = null,
  val referredTo: String? = null,
  val reason: String? = null,
  val languageCode: String? = null,
)

data class ClinChartReferralLetterStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
)

data class ClinChartTimelineItemDto(
  val kind: String,
  val id: UUID?,
  val patientId: UUID,
  val title: String,
  val detail: String?,
  val status: String?,
  val createdAt: Instant?,
)
