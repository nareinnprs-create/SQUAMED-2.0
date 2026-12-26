package com.squamed.core.patientplus.api

import com.squamed.core.patientplus.domain.PatientPlusAttendantPass
import com.squamed.core.patientplus.domain.PatientPlusHomeCareRequest
import com.squamed.core.patientplus.domain.PatientPlusInternationalDeskCase
import com.squamed.core.patientplus.domain.PatientPlusPatientEducationItem
import com.squamed.core.patientplus.domain.PatientPlusPriceTransparencyItem
import com.squamed.core.patientplus.domain.PatientPlusQueueWaitCommunication
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class PatientPlusAttendantPassDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val attendantName: String,
  val relation: String?,
  val phone: String?,
  val passCode: String,
  val ward: String?,
  val validFrom: Instant?,
  val validUntil: Instant,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientPlusAttendantPass) =
      PatientPlusAttendantPassDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        attendantName = entity.attendantName,
        relation = entity.relation,
        phone = entity.phone,
        passCode = entity.passCode,
        ward = entity.ward,
        validFrom = entity.validFrom,
        validUntil = entity.validUntil,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatientPlusAttendantPassRequest(
  val patientId: UUID? = null,
  val attendantName: String? = null,
  val relation: String? = null,
  val phone: String? = null,
  val passCode: String? = null,
  val ward: String? = null,
  val validFrom: Instant? = null,
  val validUntil: Instant? = null,
)

data class PatientPlusAttendantPassStatusRequest(
  val status: String? = null,
)

data class PatientPlusInternationalDeskCaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientName: String,
  val country: String,
  val passportNo: String?,
  val languageCode: String,
  val serviceRequested: String?,
  val coordinatorId: UUID?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientPlusInternationalDeskCase) =
      PatientPlusInternationalDeskCaseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientName = entity.patientName,
        country = entity.country,
        passportNo = entity.passportNo,
        languageCode = entity.languageCode,
        serviceRequested = entity.serviceRequested,
        coordinatorId = entity.coordinatorId,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatientPlusInternationalDeskRequest(
  val patientName: String? = null,
  val country: String? = null,
  val passportNo: String? = null,
  val languageCode: String? = null,
  val serviceRequested: String? = null,
  val coordinatorId: UUID? = null,
)

data class PatientPlusInternationalDeskStatusRequest(
  val status: String? = null,
  val coordinatorId: UUID? = null,
)

data class PatientPlusPriceTransparencyItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val itemOrPackage: String,
  val category: String?,
  val indicativePriceInr: BigDecimal,
  val notes: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientPlusPriceTransparencyItem) =
      PatientPlusPriceTransparencyItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        itemOrPackage = entity.itemOrPackage,
        category = entity.category,
        indicativePriceInr = entity.indicativePriceInr,
        notes = entity.notes,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatientPlusPriceTransparencyRequest(
  val itemOrPackage: String? = null,
  val category: String? = null,
  val indicativePriceInr: BigDecimal? = null,
  val notes: String? = null,
)

data class PatientPlusPriceTransparencyStatusRequest(
  val status: String? = null,
)

data class PatientPlusQueueWaitCommunicationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val tokenNo: String?,
  val department: String,
  val estimatedWaitMinutes: Int,
  val channel: String,
  val status: String,
  val notifiedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientPlusQueueWaitCommunication) =
      PatientPlusQueueWaitCommunicationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        tokenNo = entity.tokenNo,
        department = entity.department,
        estimatedWaitMinutes = entity.estimatedWaitMinutes,
        channel = entity.channel,
        status = entity.status,
        notifiedAt = entity.notifiedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatientPlusQueueWaitRequest(
  val patientId: UUID? = null,
  val tokenNo: String? = null,
  val department: String? = null,
  val estimatedWaitMinutes: Int? = null,
  val channel: String? = null,
)

data class PatientPlusQueueWaitStatusRequest(
  val status: String? = null,
  val notifiedAt: Instant? = null,
)

data class PatientPlusPatientEducationItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val topic: String,
  val languageCode: String,
  val channel: String,
  val status: String,
  val sentAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientPlusPatientEducationItem) =
      PatientPlusPatientEducationItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        topic = entity.topic,
        languageCode = entity.languageCode,
        channel = entity.channel,
        status = entity.status,
        sentAt = entity.sentAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatientPlusEducationRequest(
  val patientId: UUID? = null,
  val topic: String? = null,
  val languageCode: String? = null,
  val channel: String? = null,
)

data class PatientPlusEducationStatusRequest(
  val status: String? = null,
)

data class PatientPlusHomeCareRequestDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val serviceType: String,
  val address: String?,
  val requestedAt: Instant?,
  val status: String,
  val assignedTo: UUID?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientPlusHomeCareRequest) =
      PatientPlusHomeCareRequestDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        serviceType = entity.serviceType,
        address = entity.address,
        requestedAt = entity.requestedAt,
        status = entity.status,
        assignedTo = entity.assignedTo,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatientPlusHomeCareCreateRequest(
  val patientId: UUID? = null,
  val serviceType: String? = null,
  val address: String? = null,
)

data class PatientPlusHomeCareStatusRequest(
  val status: String? = null,
  val assignedTo: UUID? = null,
  val completedAt: Instant? = null,
)
