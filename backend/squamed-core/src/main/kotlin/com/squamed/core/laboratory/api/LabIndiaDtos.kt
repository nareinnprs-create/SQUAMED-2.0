package com.squamed.core.laboratory.api

import com.squamed.core.laboratory.domain.AnalyzerCheckLog
import com.squamed.core.laboratory.domain.CriticalResultCommunication
import com.squamed.core.laboratory.domain.LabAmcRecord
import com.squamed.core.laboratory.domain.LabCollectionCenter
import com.squamed.core.laboratory.domain.LabEqasRecord
import com.squamed.core.laboratory.domain.LabNablRecord
import com.squamed.core.laboratory.domain.LabReferral
import com.squamed.core.laboratory.domain.LabSynopticReport
import com.squamed.core.laboratory.domain.LabSynopticTemplate
import com.squamed.core.laboratory.domain.LabTraceabilityRecord
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class CollectionCenterRequest(
  val code: String,
  val name: String,
  val address: String? = null,
  val city: String? = null,
  val pincode: String? = null,
  val phone: String? = null,
  val contactPerson: String? = null,
  val isActive: Boolean = true,
  val hospitalId: UUID? = null,
)

data class CollectionCenterView(
  val id: UUID?,
  val hospitalId: UUID,
  val code: String,
  val name: String,
  val address: String?,
  val city: String?,
  val pincode: String?,
  val phone: String?,
  val contactPerson: String?,
  val isActive: Boolean,
) {
  companion object {
    fun from(entity: LabCollectionCenter) =
      CollectionCenterView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        code = entity.code,
        name = entity.name,
        address = entity.address,
        city = entity.city,
        pincode = entity.pincode,
        phone = entity.phone,
        contactPerson = entity.contactPerson,
        isActive = entity.isActive,
      )
  }
}

data class SpecimenLabelView(
  val orderId: UUID,
  val orderNumber: String,
  val barcode: String,
  val patientId: UUID,
  val patientName: String,
  val patientMrn: String?,
  val testCode: String?,
  val testName: String?,
  val specimenType: String,
  val priority: String,
  val collectionMode: String,
  val collectionCenterName: String?,
  val homeCollectionAddress: String?,
  val homeCollectionAt: Instant?,
  val orderedAt: Instant?,
  val printedAt: Instant?,
)

data class LabReportPrintView(
  val orderId: UUID,
  val orderNumber: String,
  val hospitalName: String,
  val patientName: String,
  val patientMrn: String?,
  val patientDob: String?,
  val patientGender: String?,
  val patientPhone: String?,
  val orderedAt: Instant?,
  val releasedAt: Instant?,
  val language: String,
  val labels: Map<String, String>,
  val tests: List<LabTestRequestView>,
  val amendments: List<LabResultAmendmentView>,
  val reports: List<LabReportView>,
  val footer: String,
)

data class ReferralCreateRequest(
  val externalLabName: String,
  val externalLabCode: String? = null,
  val externalLabNabl: String? = null,
  val reason: String? = null,
  val trackingNo: String? = null,
  val costInr: BigDecimal? = null,
  val notes: String? = null,
)

data class ReferralReceiveRequest(
  val resultSummary: String? = null,
  val results: List<LabTestResultInput> = emptyList(),
  val trackingNo: String? = null,
  val notes: String? = null,
)

data class ReferralView(
  val id: UUID?,
  val hospitalId: UUID,
  val labOrderId: UUID,
  val orderNumber: String?,
  val referralNo: String,
  val externalLabName: String,
  val externalLabCode: String?,
  val externalLabNabl: String?,
  val reason: String?,
  val status: String,
  val trackingNo: String?,
  val sentAt: Instant?,
  val receivedAt: Instant?,
  val resultSummary: String?,
  val costInr: BigDecimal?,
  val notes: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(
      entity: LabReferral,
      orderNumber: String?,
    ) = ReferralView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      labOrderId = entity.labOrderId,
      orderNumber = orderNumber,
      referralNo = entity.referralNo,
      externalLabName = entity.externalLabName,
      externalLabCode = entity.externalLabCode,
      externalLabNabl = entity.externalLabNabl,
      reason = entity.reason,
      status = entity.status,
      trackingNo = entity.trackingNo,
      sentAt = entity.sentAt,
      receivedAt = entity.receivedAt,
      resultSummary = entity.resultSummary,
      costInr = entity.costInr,
      notes = entity.notes,
      createdAt = entity.createdAt,
    )
  }
}

data class NablRequest(
  val certificateNo: String,
  val scope: String? = null,
  val issuedOn: LocalDate? = null,
  val validUntil: LocalDate? = null,
  val status: String? = null,
  val documentRef: String? = null,
  val notes: String? = null,
)

data class NablView(
  val id: UUID?,
  val hospitalId: UUID,
  val certificateNo: String,
  val scope: String?,
  val issuedOn: LocalDate?,
  val validUntil: LocalDate?,
  val status: String,
  val documentRef: String?,
  val notes: String?,
) {
  companion object {
    fun from(e: LabNablRecord) = NablView(e.id, e.hospitalId, e.certificateNo, e.scope, e.issuedOn, e.validUntil, e.status, e.documentRef, e.notes)
  }
}

data class EqasRequest(
  val testCode: String,
  val programme: String,
  val cycle: String,
  val instrument: String? = null,
  val reportedAt: Instant? = null,
  val targetValue: BigDecimal? = null,
  val observedValue: BigDecimal? = null,
  val score: Double? = null,
  val result: String? = null,
  val notes: String? = null,
)

data class EqasView(
  val id: UUID?,
  val hospitalId: UUID,
  val testCode: String,
  val programme: String,
  val cycle: String,
  val instrument: String?,
  val reportedAt: Instant?,
  val targetValue: BigDecimal?,
  val observedValue: BigDecimal?,
  val score: Double?,
  val result: String,
  val notes: String?,
) {
  companion object {
    fun from(e: LabEqasRecord) =
      EqasView(e.id, e.hospitalId, e.testCode, e.programme, e.cycle, e.instrument, e.reportedAt, e.targetValue, e.observedValue, e.score, e.result, e.notes)
  }
}

data class AmcRequest(
  val equipmentName: String,
  val vendor: String,
  val contractNo: String,
  val startDate: LocalDate,
  val endDate: LocalDate,
  val costInr: BigDecimal? = null,
  val serviceSchedule: String? = null,
  val status: String? = null,
  val lastServiceAt: Instant? = null,
  val nextServiceAt: Instant? = null,
  val notes: String? = null,
)

data class AmcView(
  val id: UUID?,
  val hospitalId: UUID,
  val equipmentName: String,
  val vendor: String,
  val contractNo: String,
  val startDate: LocalDate,
  val endDate: LocalDate,
  val costInr: BigDecimal?,
  val serviceSchedule: String?,
  val status: String,
  val lastServiceAt: Instant?,
  val nextServiceAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: LabAmcRecord) =
      AmcView(
        e.id,
        e.hospitalId,
        e.equipmentName,
        e.vendor,
        e.contractNo,
        e.startDate,
        e.endDate,
        e.costInr,
        e.serviceSchedule,
        e.status,
        e.lastServiceAt,
        e.nextServiceAt,
        e.notes,
      )
  }
}

data class TraceabilityRequest(
  val labOrderId: UUID,
  val labTestRequestId: UUID? = null,
  val barcode: String? = null,
  val specimenType: String? = null,
  val instrument: String? = null,
  val reagentLot: String? = null,
  val calibratorLot: String? = null,
  val qcRunId: UUID? = null,
  val performedBy: UUID? = null,
  val performedAt: Instant? = null,
  val notes: String? = null,
)

data class TraceabilityView(
  val id: UUID?,
  val hospitalId: UUID,
  val labOrderId: UUID,
  val labTestRequestId: UUID?,
  val barcode: String?,
  val specimenType: String?,
  val instrument: String?,
  val reagentLot: String?,
  val calibratorLot: String?,
  val qcRunId: UUID?,
  val performedBy: UUID?,
  val performedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: LabTraceabilityRecord) =
      TraceabilityView(
        e.id,
        e.hospitalId,
        e.labOrderId,
        e.labTestRequestId,
        e.barcode,
        e.specimenType,
        e.instrument,
        e.reagentLot,
        e.calibratorLot,
        e.qcRunId,
        e.performedBy,
        e.performedAt,
        e.notes,
      )
  }
}

data class SynopticTemplateRequest(
  val code: String,
  val name: String,
  val subjectType: String,
  val cancerSite: String? = null,
  val schemaJson: List<Map<String, Any?>>,
  val isActive: Boolean = true,
)

data class SynopticTemplateView(
  val id: UUID?,
  val hospitalId: UUID?,
  val code: String,
  val name: String,
  val subjectType: String,
  val cancerSite: String?,
  val templateVersion: Int,
  val schemaJson: List<Map<String, Any?>>,
  val isActive: Boolean,
) {
  companion object {
    fun from(e: LabSynopticTemplate) =
      SynopticTemplateView(e.id, e.hospitalId, e.code, e.name, e.subjectType, e.cancerSite, e.templateVersion, e.schemaJson, e.isActive)
  }
}

data class SynopticReportRequest(
  val templateCode: String,
  val subjectType: String? = null,
  val pathSpecimenId: UUID? = null,
  val microCultureId: UUID? = null,
  val labOrderId: UUID? = null,
  val patientId: UUID? = null,
  val data: Map<String, Any?> = emptyMap(),
)

data class SynopticReportView(
  val id: UUID?,
  val hospitalId: UUID,
  val templateCode: String,
  val templateName: String,
  val subjectType: String,
  val pathSpecimenId: UUID?,
  val microCultureId: UUID?,
  val labOrderId: UUID?,
  val patientId: UUID?,
  val data: Map<String, Any?>,
  val status: String,
  val signedBy: UUID?,
  val signedAt: Instant?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: LabSynopticReport) =
      SynopticReportView(
        e.id,
        e.hospitalId,
        e.templateCode,
        e.templateName,
        e.subjectType,
        e.pathSpecimenId,
        e.microCultureId,
        e.labOrderId,
        e.patientId,
        e.data,
        e.status,
        e.signedBy,
        e.signedAt,
        e.createdAt,
      )
  }
}

data class CriticalCommunicationRequest(
  val recipientType: String,
  val recipientId: UUID? = null,
  val recipientName: String? = null,
  val channel: String,
  val status: String? = null,
  val message: String? = null,
  val notes: String? = null,
  val treatingConsultantId: UUID? = null,
)

data class CriticalCommunicationView(
  val id: UUID?,
  val hospitalId: UUID,
  val criticalResultId: UUID,
  val recipientType: String,
  val recipientId: UUID?,
  val recipientName: String?,
  val channel: String,
  val status: String,
  val message: String?,
  val attemptedBy: UUID?,
  val attemptedAt: Instant?,
  val acknowledgedAt: Instant?,
  val acknowledgedBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: CriticalResultCommunication) =
      CriticalCommunicationView(
        e.id,
        e.hospitalId,
        e.criticalResultId,
        e.recipientType,
        e.recipientId,
        e.recipientName,
        e.channel,
        e.status,
        e.message,
        e.attemptedBy,
        e.attemptedAt,
        e.acknowledgedAt,
        e.acknowledgedBy,
        e.notes,
      )
  }
}

data class CriticalCloseRequest(
  val documentationNote: String,
)

data class AnalyzerCheckView(
  val id: UUID?,
  val hospitalId: UUID?,
  val protocol: String,
  val mode: String,
  val status: String,
  val issues: List<String>,
  val detail: String?,
  val checkedBy: UUID?,
  val checkedAt: Instant?,
) {
  companion object {
    fun from(e: AnalyzerCheckLog) = AnalyzerCheckView(e.id, e.hospitalId, e.protocol, e.mode, e.status, e.issues, e.detail, e.checkedBy, e.checkedAt)
  }
}
