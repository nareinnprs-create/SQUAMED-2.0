package com.squamed.core.complianceplus.api

import com.squamed.core.complianceplus.domain.CompPlusBirthDeathReport
import com.squamed.core.complianceplus.domain.CompPlusComplianceCalendar
import com.squamed.core.complianceplus.domain.CompPlusInspectionEvidence
import com.squamed.core.complianceplus.domain.CompPlusMmCase
import com.squamed.core.complianceplus.domain.CompPlusMtpRecord
import com.squamed.core.complianceplus.domain.CompPlusNabhEvidencePack
import com.squamed.core.complianceplus.domain.CompPlusOutcomeRegistryEntry
import com.squamed.core.complianceplus.domain.CompPlusPcpndtForm
import com.squamed.core.complianceplus.domain.CompPlusPvAdverseEvent
import com.squamed.core.complianceplus.domain.CompPlusRegulatoryAlert
import com.squamed.core.complianceplus.domain.CompPlusRegulatoryRuleVersion
import com.squamed.core.complianceplus.domain.CompPlusStatutorySubmission
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class CompPlusNabhEvidenceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val standardCode: String,
  val chapter: String?,
  val period: String,
  val evidenceRef: String?,
  val status: String,
  val submittedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CompPlusNabhEvidencePack) =
      CompPlusNabhEvidenceDto(
        id = e.id,
        hospitalId = e.hospitalId,
        standardCode = e.standardCode,
        chapter = e.chapter,
        period = e.period,
        evidenceRef = e.evidenceRef,
        status = e.status,
        submittedAt = e.submittedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class CompPlusNabhEvidenceRequest(
  val standardCode: String? = null,
  val chapter: String? = null,
  val period: String? = null,
  val evidenceRef: String? = null,
)

data class CompPlusNabhStatusRequest(
  val status: String? = null,
  val evidenceRef: String? = null,
)

data class CompPlusCalendarDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val complianceCode: String,
  val title: String,
  val dueDate: LocalDate,
  val owner: String?,
  val status: String,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CompPlusComplianceCalendar) =
      CompPlusCalendarDto(
        id = e.id,
        hospitalId = e.hospitalId,
        complianceCode = e.complianceCode,
        title = e.title,
        dueDate = e.dueDate,
        owner = e.owner,
        status = e.status,
        completedAt = e.completedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class CompPlusCalendarRequest(
  val complianceCode: String? = null,
  val title: String? = null,
  val dueDate: LocalDate? = null,
  val owner: String? = null,
)

data class CompPlusCalendarStatusRequest(
  val status: String? = null,
)

data class CompPlusMmCaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val caseDate: LocalDate,
  val diagnosis: String?,
  val discussionSummary: String?,
  val actionItems: String?,
  val status: String,
  val closedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CompPlusMmCase) =
      CompPlusMmCaseDto(
        id = e.id,
        hospitalId = e.hospitalId,
        patientId = e.patientId,
        caseDate = e.caseDate,
        diagnosis = e.diagnosis,
        discussionSummary = e.discussionSummary,
        actionItems = e.actionItems,
        status = e.status,
        closedAt = e.closedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class CompPlusMmCaseRequest(
  val patientId: UUID? = null,
  val caseDate: LocalDate? = null,
  val diagnosis: String? = null,
  val discussionSummary: String? = null,
  val actionItems: String? = null,
)

data class CompPlusMmCaseStatusRequest(
  val status: String? = null,
  val discussionSummary: String? = null,
  val actionItems: String? = null,
)

data class CompPlusOutcomeRegistryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val registryCode: String,
  val patientId: UUID?,
  val procedureOrCondition: String,
  val outcome: String?,
  val recordedAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CompPlusOutcomeRegistryEntry) =
      CompPlusOutcomeRegistryDto(
        id = e.id,
        hospitalId = e.hospitalId,
        registryCode = e.registryCode,
        patientId = e.patientId,
        procedureOrCondition = e.procedureOrCondition,
        outcome = e.outcome,
        recordedAt = e.recordedAt,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class CompPlusOutcomeRegistryRequest(
  val registryCode: String? = null,
  val patientId: UUID? = null,
  val procedureOrCondition: String? = null,
  val outcome: String? = null,
  val recordedAt: Instant? = null,
  val status: String? = null,
)

data class CompPlusPvEventDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val drugOrDevice: String,
  val eventType: String,
  val severity: String,
  val description: String?,
  val status: String,
  val reportedToAuthority: Boolean,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CompPlusPvAdverseEvent) =
      CompPlusPvEventDto(
        id = e.id,
        hospitalId = e.hospitalId,
        patientId = e.patientId,
        drugOrDevice = e.drugOrDevice,
        eventType = e.eventType,
        severity = e.severity,
        description = e.description,
        status = e.status,
        reportedToAuthority = e.reportedToAuthority,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class CompPlusPvEventRequest(
  val patientId: UUID? = null,
  val drugOrDevice: String? = null,
  val eventType: String? = null,
  val severity: String? = null,
  val description: String? = null,
)

data class CompPlusPvEventStatusRequest(
  val status: String? = null,
  val reportedToAuthority: Boolean? = null,
)

data class CompPlusRuleVersionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleCode: String,
  val title: String,
  val effectiveFrom: LocalDate,
  val effectiveTo: LocalDate?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CompPlusRegulatoryRuleVersion) =
      CompPlusRuleVersionDto(
        id = e.id,
        hospitalId = e.hospitalId,
        ruleCode = e.ruleCode,
        title = e.title,
        effectiveFrom = e.effectiveFrom,
        effectiveTo = e.effectiveTo,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class CompPlusRuleVersionRequest(
  val ruleCode: String? = null,
  val title: String? = null,
  val effectiveFrom: LocalDate? = null,
  val effectiveTo: LocalDate? = null,
)

data class CompPlusRuleVersionStatusRequest(
  val status: String? = null,
  val effectiveTo: LocalDate? = null,
)

data class CompPlusAlertDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleCode: String?,
  val title: String,
  val impactAssessment: String?,
  val status: String,
  val acknowledgedBy: UUID?,
  val acknowledgedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CompPlusRegulatoryAlert) =
      CompPlusAlertDto(
        id = e.id,
        hospitalId = e.hospitalId,
        ruleCode = e.ruleCode,
        title = e.title,
        impactAssessment = e.impactAssessment,
        status = e.status,
        acknowledgedBy = e.acknowledgedBy,
        acknowledgedAt = e.acknowledgedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class CompPlusAlertRequest(
  val ruleCode: String? = null,
  val title: String? = null,
  val impactAssessment: String? = null,
)

data class CompPlusAlertStatusRequest(
  val status: String? = null,
  val impactAssessment: String? = null,
)

data class CompPlusStatutorySubmissionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val submissionType: String,
  val period: String,
  val status: String,
  val submittedAt: Instant?,
  val referenceNo: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CompPlusStatutorySubmission) =
      CompPlusStatutorySubmissionDto(
        id = e.id,
        hospitalId = e.hospitalId,
        submissionType = e.submissionType,
        period = e.period,
        status = e.status,
        submittedAt = e.submittedAt,
        referenceNo = e.referenceNo,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class CompPlusStatutorySubmissionRequest(
  val submissionType: String? = null,
  val period: String? = null,
  val referenceNo: String? = null,
)

data class CompPlusStatutorySubmissionStatusRequest(
  val status: String? = null,
  val referenceNo: String? = null,
)

data class CompPlusPcpndtFormDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val formType: String,
  val registrationNo: String?,
  val status: String,
  val submittedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CompPlusPcpndtForm) =
      CompPlusPcpndtFormDto(
        id = e.id,
        hospitalId = e.hospitalId,
        patientId = e.patientId,
        formType = e.formType,
        registrationNo = e.registrationNo,
        status = e.status,
        submittedAt = e.submittedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class CompPlusPcpndtFormRequest(
  val patientId: UUID? = null,
  val formType: String? = null,
  val registrationNo: String? = null,
)

data class CompPlusPcpndtFormStatusRequest(
  val status: String? = null,
  val registrationNo: String? = null,
)

data class CompPlusMtpRecordDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val gestationWeeks: Int?,
  val approvalRef: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CompPlusMtpRecord) =
      CompPlusMtpRecordDto(
        id = e.id,
        hospitalId = e.hospitalId,
        patientId = e.patientId,
        gestationWeeks = e.gestationWeeks,
        approvalRef = e.approvalRef,
        status = e.status,
        approvedBy = e.approvedBy,
        approvedAt = e.approvedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class CompPlusMtpRecordRequest(
  val patientId: UUID? = null,
  val gestationWeeks: Int? = null,
  val approvalRef: String? = null,
)

data class CompPlusMtpRecordStatusRequest(
  val status: String? = null,
  val approvalRef: String? = null,
)

data class CompPlusBirthDeathReportDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val reportType: String,
  val municipalRef: String?,
  val status: String,
  val reportedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CompPlusBirthDeathReport) =
      CompPlusBirthDeathReportDto(
        id = e.id,
        hospitalId = e.hospitalId,
        patientId = e.patientId,
        reportType = e.reportType,
        municipalRef = e.municipalRef,
        status = e.status,
        reportedAt = e.reportedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class CompPlusBirthDeathReportRequest(
  val patientId: UUID? = null,
  val reportType: String? = null,
  val municipalRef: String? = null,
)

data class CompPlusBirthDeathReportStatusRequest(
  val status: String? = null,
  val municipalRef: String? = null,
)

data class CompPlusInspectionEvidenceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val licenceType: String,
  val evidenceRef: String?,
  val validUntil: LocalDate?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CompPlusInspectionEvidence) =
      CompPlusInspectionEvidenceDto(
        id = e.id,
        hospitalId = e.hospitalId,
        licenceType = e.licenceType,
        evidenceRef = e.evidenceRef,
        validUntil = e.validUntil,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class CompPlusInspectionEvidenceRequest(
  val licenceType: String? = null,
  val evidenceRef: String? = null,
  val validUntil: LocalDate? = null,
)

data class CompPlusInspectionEvidenceStatusRequest(
  val status: String? = null,
  val evidenceRef: String? = null,
  val validUntil: LocalDate? = null,
)
