package com.squamed.core.patientaccess.api

import com.squamed.core.patientaccess.domain.CaregiverAccess
import com.squamed.core.patientaccess.domain.PatientAccessAbhaLink
import com.squamed.core.patientaccess.domain.PatientAppointment
import com.squamed.core.patientaccess.domain.PatientConsentPref
import com.squamed.core.patientaccess.domain.PatientDocumentAccess
import com.squamed.core.patientaccess.domain.PatientGrievance
import com.squamed.core.patientaccess.domain.PatientPayment
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class AbhaLinkDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val abhaNumber: String,
  val abhaAddress: String?,
  val linkStatus: String,
  val verifiedAt: Instant?,
  val linkedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientAccessAbhaLink) =
      AbhaLinkDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        abhaNumber = entity.abhaNumber,
        abhaAddress = entity.abhaAddress,
        linkStatus = entity.linkStatus,
        verifiedAt = entity.verifiedAt,
        linkedAt = entity.linkedAt,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AbhaLinkRequest(
  val patientId: UUID? = null,
  val abhaNumber: String? = null,
  val abhaAddress: String? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class AbhaStatusRequest(
  val status: String? = null,
  val abhaAddress: String? = null,
)

data class AppointmentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val department: String,
  val doctorName: String?,
  val appointmentDate: LocalDate,
  val slot: String?,
  val status: String,
  val source: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientAppointment) =
      AppointmentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        department = entity.department,
        doctorName = entity.doctorName,
        appointmentDate = entity.appointmentDate,
        slot = entity.slot,
        status = entity.status,
        source = entity.source,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AppointmentRequest(
  val patientId: UUID? = null,
  val department: String? = null,
  val doctorName: String? = null,
  val appointmentDate: LocalDate? = null,
  val slot: String? = null,
  val source: String? = null,
  val notes: String? = null,
)

data class AppointmentStatusRequest(
  val status: String? = null,
)

data class PaymentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val invoiceId: UUID?,
  val amountInr: BigDecimal,
  val method: String,
  val upiIntentReference: String?,
  val status: String,
  val paidAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientPayment) =
      PaymentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        invoiceId = entity.invoiceId,
        amountInr = entity.amountInr,
        method = entity.method,
        upiIntentReference = entity.upiIntentReference,
        status = entity.status,
        paidAt = entity.paidAt,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PaymentRequest(
  val patientId: UUID? = null,
  val invoiceId: UUID? = null,
  val amountInr: BigDecimal? = null,
  val method: String? = null,
  val notes: String? = null,
)

data class PaymentStatusRequest(
  val status: String? = null,
  val paidAt: Instant? = null,
)

data class CaregiverDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val caregiverName: String,
  val relation: String,
  val phone: String,
  val accessLevel: String,
  val status: String,
  val consentRecorded: Boolean,
  val grantedAt: Instant?,
  val revokedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: CaregiverAccess) =
      CaregiverDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        caregiverName = entity.caregiverName,
        relation = entity.relation,
        phone = entity.phone,
        accessLevel = entity.accessLevel,
        status = entity.status,
        consentRecorded = entity.consentRecorded,
        grantedAt = entity.grantedAt,
        revokedAt = entity.revokedAt,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CaregiverRequest(
  val patientId: UUID? = null,
  val caregiverName: String? = null,
  val relation: String? = null,
  val phone: String? = null,
  val accessLevel: String? = null,
  val consentRecorded: Boolean? = null,
  val notes: String? = null,
)

data class GrievanceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val category: String,
  val subject: String,
  val description: String,
  val priority: String,
  val status: String,
  val assignedTo: UUID?,
  val resolvedAt: Instant?,
  val resolutionNotes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientGrievance) =
      GrievanceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        category = entity.category,
        subject = entity.subject,
        description = entity.description,
        priority = entity.priority,
        status = entity.status,
        assignedTo = entity.assignedTo,
        resolvedAt = entity.resolvedAt,
        resolutionNotes = entity.resolutionNotes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class GrievanceRequest(
  val patientId: UUID? = null,
  val category: String? = null,
  val subject: String? = null,
  val description: String? = null,
  val priority: String? = null,
)

data class GrievanceStatusRequest(
  val status: String? = null,
  val assignedTo: UUID? = null,
  val resolutionNotes: String? = null,
)

data class DocumentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val documentType: String,
  val documentReference: String,
  val status: String,
  val requestedAt: Instant?,
  val deliveredAt: Instant?,
  val languageCode: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientDocumentAccess) =
      DocumentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        documentType = entity.documentType,
        documentReference = entity.documentReference,
        status = entity.status,
        requestedAt = entity.requestedAt,
        deliveredAt = entity.deliveredAt,
        languageCode = entity.languageCode,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DocumentRequest(
  val patientId: UUID? = null,
  val documentType: String? = null,
  val documentReference: String? = null,
  val status: String? = null,
  val languageCode: String? = null,
  val notes: String? = null,
)

data class DocumentStatusRequest(
  val status: String? = null,
  val deliveredAt: Instant? = null,
  val languageCode: String? = null,
)

data class ConsentPrefDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val languageCode: String,
  val channelPref: String,
  val dataSharingConsent: Boolean,
  val marketingConsent: Boolean,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientConsentPref) =
      ConsentPrefDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        languageCode = entity.languageCode,
        channelPref = entity.channelPref,
        dataSharingConsent = entity.dataSharingConsent,
        marketingConsent = entity.marketingConsent,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConsentPrefRequest(
  val patientId: UUID? = null,
  val languageCode: String? = null,
  val channelPref: String? = null,
  val dataSharingConsent: Boolean? = null,
  val marketingConsent: Boolean? = null,
)
