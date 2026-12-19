package com.squamed.core.radiology.api

import com.squamed.core.radiology.domain.AerbEquipmentRegistration
import com.squamed.core.radiology.domain.AerbLicence
import com.squamed.core.radiology.domain.ConnectorCheckLog
import com.squamed.core.radiology.domain.ContrastConsent
import com.squamed.core.radiology.domain.CriticalFindingCommunication
import com.squamed.core.radiology.domain.TeleradiologistCredential
import com.squamed.core.radiology.domain.TeleradiologyPayout
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class ContrastConsentRequest(
  val contrastAgent: String? = null,
  val signedByName: String? = null,
  val witnessName: String? = null,
  val renalCheckNote: String? = null,
  val allergyScreen: String? = null,
  val signatureData: String? = null,
  val notes: String? = null,
)

data class ContrastConsentSignRequest(
  val signedByName: String,
  val signatureData: String? = null,
  val witnessName: String? = null,
  val renalCheckNote: String? = null,
  val allergyScreen: String? = null,
  val notes: String? = null,
)

data class ContrastConsentDeclineRequest(
  val reason: String,
)

data class ContrastConsentView(
  val id: UUID?,
  val hospitalId: UUID,
  val orderId: UUID,
  val accession: String?,
  val patientId: UUID,
  val contrastAgent: String?,
  val consentId: UUID?,
  val status: String,
  val signedByName: String?,
  val witnessName: String?,
  val renalCheckNote: String?,
  val allergyScreen: String?,
  val signedAt: Instant?,
  val declinedReason: String?,
  val notes: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(
      e: ContrastConsent,
      accession: String? = null,
    ) = ContrastConsentView(
      e.id,
      e.hospitalId,
      e.orderId,
      accession,
      e.patientId,
      e.contrastAgent,
      e.consentId,
      e.status,
      e.signedByName,
      e.witnessName,
      e.renalCheckNote,
      e.allergyScreen,
      e.signedAt,
      e.declinedReason,
      e.notes,
      e.createdAt,
    )
  }
}

data class AerbLicenceRequest(
  val licenceNo: String,
  val facilityName: String,
  val scope: String? = null,
  val issuedOn: LocalDate? = null,
  val validUntil: LocalDate? = null,
  val status: String? = null,
  val documentRef: String? = null,
  val notes: String? = null,
)

data class AerbLicenceView(
  val id: UUID?,
  val hospitalId: UUID,
  val licenceNo: String,
  val facilityName: String,
  val scope: String?,
  val issuedOn: LocalDate?,
  val validUntil: LocalDate?,
  val status: String,
  val documentRef: String?,
  val notes: String?,
  val effectiveStatus: String,
) {
  companion object {
    fun from(e: AerbLicence) =
      AerbLicenceView(
        e.id,
        e.hospitalId,
        e.licenceNo,
        e.facilityName,
        e.scope,
        e.issuedOn,
        e.validUntil,
        e.status,
        e.documentRef,
        e.notes,
        if (e.status == "ACTIVE" && e.validUntil != null && e.validUntil!!.isBefore(LocalDate.now())) "EXPIRED" else e.status,
      )
  }
}

data class AerbEquipmentRequest(
  val licenceId: UUID? = null,
  val equipmentName: String,
  val modality: String,
  val model: String? = null,
  val serialNo: String? = null,
  val aerbRegNo: String,
  val installationDate: LocalDate? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class AerbEquipmentView(
  val id: UUID?,
  val hospitalId: UUID,
  val licenceId: UUID?,
  val equipmentName: String,
  val modality: String,
  val model: String?,
  val serialNo: String?,
  val aerbRegNo: String,
  val installationDate: LocalDate?,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: AerbEquipmentRegistration) =
      AerbEquipmentView(
        e.id,
        e.hospitalId,
        e.licenceId,
        e.equipmentName,
        e.modality,
        e.model,
        e.serialNo,
        e.aerbRegNo,
        e.installationDate,
        e.status,
        e.notes,
      )
  }
}

data class TeleradCredentialRequest(
  val userId: UUID,
  val radiologistName: String,
  val registrationNo: String,
  val council: String? = null,
  val qualification: String? = null,
  val validUntil: LocalDate? = null,
  val status: String? = null,
  val payoutRateInr: BigDecimal? = null,
  val payoutMode: String? = null,
  val notes: String? = null,
)

data class TeleradCredentialView(
  val id: UUID?,
  val hospitalId: UUID,
  val userId: UUID,
  val radiologistName: String,
  val registrationNo: String,
  val council: String?,
  val qualification: String?,
  val validUntil: LocalDate?,
  val status: String,
  val payoutRateInr: BigDecimal?,
  val payoutMode: String?,
  val notes: String?,
  val effectiveStatus: String,
) {
  companion object {
    fun from(e: TeleradiologistCredential) =
      TeleradCredentialView(
        e.id,
        e.hospitalId,
        e.userId,
        e.radiologistName,
        e.registrationNo,
        e.council,
        e.qualification,
        e.validUntil,
        e.status,
        e.payoutRateInr,
        e.payoutMode,
        e.notes,
        if (e.status == "ACTIVE" && e.validUntil != null && e.validUntil!!.isBefore(LocalDate.now())) "EXPIRED" else e.status,
      )
  }
}

data class PayoutCreateRequest(
  val assignmentId: UUID,
  val amountInr: BigDecimal? = null,
  val periodStart: LocalDate? = null,
  val periodEnd: LocalDate? = null,
  val notes: String? = null,
)

data class PayoutStatusRequest(
  val status: String,
  val paymentReference: String? = null,
  val notes: String? = null,
)

data class PayoutView(
  val id: UUID?,
  val hospitalId: UUID,
  val assignmentId: UUID,
  val credentialId: UUID?,
  val teleradiologistUserId: UUID,
  val amountInr: BigDecimal,
  val status: String,
  val periodStart: LocalDate?,
  val periodEnd: LocalDate?,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val paidAt: Instant?,
  val paymentReference: String?,
  val notes: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: TeleradiologyPayout) =
      PayoutView(
        e.id,
        e.hospitalId,
        e.assignmentId,
        e.credentialId,
        e.teleradiologistUserId,
        e.amountInr,
        e.status,
        e.periodStart,
        e.periodEnd,
        e.approvedBy,
        e.approvedAt,
        e.paidAt,
        e.paymentReference,
        e.notes,
        e.createdAt,
      )
  }
}

data class CriticalFindingCommunicationRequest(
  val recipientType: String,
  val recipientId: UUID? = null,
  val recipientName: String? = null,
  val channel: String,
  val status: String? = null,
  val message: String? = null,
  val notes: String? = null,
  val treatingConsultantId: UUID? = null,
)

data class CriticalFindingCommunicationView(
  val id: UUID?,
  val hospitalId: UUID,
  val criticalFindingId: UUID,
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
    fun from(e: CriticalFindingCommunication) =
      CriticalFindingCommunicationView(
        e.id,
        e.hospitalId,
        e.criticalFindingId,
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

data class CriticalFindingCloseRequest(
  val documentationNote: String,
)

data class ConnectorValidateRequest(
  val connectorType: String,
  val aeTitle: String? = null,
  val host: String? = null,
  val port: Int? = null,
  val pacsUrl: String? = null,
  val tlsEnabled: Boolean? = null,
)

data class ConnectorCheckView(
  val id: UUID?,
  val hospitalId: UUID?,
  val connectorType: String,
  val mode: String,
  val status: String,
  val issues: List<String>,
  val detail: String?,
  val checkedBy: UUID?,
  val checkedAt: Instant?,
) {
  companion object {
    fun from(e: ConnectorCheckLog) = ConnectorCheckView(e.id, e.hospitalId, e.connectorType, e.mode, e.status, e.issues, e.detail, e.checkedBy, e.checkedAt)
  }
}
