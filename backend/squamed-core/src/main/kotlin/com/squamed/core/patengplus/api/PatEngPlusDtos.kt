package com.squamed.core.patengplus.api

import com.squamed.core.patengplus.domain.PatEngPlusAbhaSession
import com.squamed.core.patengplus.domain.PatEngPlusEducationContent
import com.squamed.core.patengplus.domain.PatEngPlusEducationDelivery
import com.squamed.core.patengplus.domain.PatEngPlusFeedbackEntry
import com.squamed.core.patengplus.domain.PatEngPlusHomeCareOrder
import com.squamed.core.patengplus.domain.PatEngPlusIvrCall
import com.squamed.core.patengplus.domain.PatEngPlusPassGateScan
import com.squamed.core.patengplus.domain.PatEngPlusQueueWaitUpdate
import com.squamed.core.patengplus.domain.PatEngPlusUpiPaymentLink
import com.squamed.core.patengplus.domain.PatEngPlusWhatsappMessage
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class PatEngPlusAbhaSessionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val abhaAddress: String?,
  val sessionType: String,
  val status: String,
  val initiatedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatEngPlusAbhaSession) =
      PatEngPlusAbhaSessionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        abhaAddress = entity.abhaAddress,
        sessionType = entity.sessionType,
        status = entity.status,
        initiatedAt = entity.initiatedAt,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatEngPlusAbhaSessionRequest(
  val patientId: UUID? = null,
  val abhaAddress: String? = null,
  val sessionType: String? = null,
)

data class PatEngPlusAbhaStatusRequest(
  val status: String? = null,
  val abhaAddress: String? = null,
)

data class PatEngPlusWhatsappDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val phone: String,
  val templateCode: String?,
  val languageCode: String,
  val body: String?,
  val status: String,
  val sentAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatEngPlusWhatsappMessage) =
      PatEngPlusWhatsappDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        phone = entity.phone,
        templateCode = entity.templateCode,
        languageCode = entity.languageCode,
        body = entity.body,
        status = entity.status,
        sentAt = entity.sentAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatEngPlusWhatsappRequest(
  val patientId: UUID? = null,
  val phone: String? = null,
  val templateCode: String? = null,
  val languageCode: String? = null,
  val body: String? = null,
)

data class PatEngPlusWhatsappStatusRequest(
  val status: String? = null,
)

data class PatEngPlusIvrDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val phone: String,
  val callType: String,
  val languageCode: String,
  val status: String,
  val calledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatEngPlusIvrCall) =
      PatEngPlusIvrDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        phone = entity.phone,
        callType = entity.callType,
        languageCode = entity.languageCode,
        status = entity.status,
        calledAt = entity.calledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatEngPlusIvrRequest(
  val patientId: UUID? = null,
  val phone: String? = null,
  val callType: String? = null,
  val languageCode: String? = null,
)

data class PatEngPlusIvrStatusRequest(
  val status: String? = null,
)

data class PatEngPlusUpiLinkDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val invoiceRef: String?,
  val amountInr: BigDecimal,
  val linkRef: String?,
  val status: String,
  val paidAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatEngPlusUpiPaymentLink) =
      PatEngPlusUpiLinkDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        invoiceRef = entity.invoiceRef,
        amountInr = entity.amountInr,
        linkRef = entity.linkRef,
        status = entity.status,
        paidAt = entity.paidAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatEngPlusUpiLinkRequest(
  val patientId: UUID? = null,
  val invoiceRef: String? = null,
  val amountInr: BigDecimal? = null,
  val linkRef: String? = null,
)

data class PatEngPlusUpiStatusRequest(
  val status: String? = null,
  val paidAt: Instant? = null,
)

data class PatEngPlusGateScanDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val passCode: String,
  val gate: String,
  val scanResult: String,
  val status: String,
  val scannedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatEngPlusPassGateScan) =
      PatEngPlusGateScanDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        passCode = entity.passCode,
        gate = entity.gate,
        scanResult = entity.scanResult,
        status = entity.status,
        scannedAt = entity.scannedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatEngPlusGateScanRequest(
  val passCode: String? = null,
  val gate: String? = null,
  val scanResult: String? = null,
)

data class PatEngPlusGateStatusRequest(
  val status: String? = null,
  val scanResult: String? = null,
)

data class PatEngPlusEducationContentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val topic: String,
  val languageCode: String,
  val content: String?,
  val status: String,
  val publishedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatEngPlusEducationContent) =
      PatEngPlusEducationContentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        topic = entity.topic,
        languageCode = entity.languageCode,
        content = entity.content,
        status = entity.status,
        publishedAt = entity.publishedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatEngPlusEducationContentRequest(
  val topic: String? = null,
  val languageCode: String? = null,
  val content: String? = null,
)

data class PatEngPlusEducationContentStatusRequest(
  val status: String? = null,
)

data class PatEngPlusEducationDeliveryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val contentId: UUID?,
  val patientId: UUID?,
  val channel: String,
  val status: String,
  val deliveredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatEngPlusEducationDelivery) =
      PatEngPlusEducationDeliveryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        contentId = entity.contentId,
        patientId = entity.patientId,
        channel = entity.channel,
        status = entity.status,
        deliveredAt = entity.deliveredAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatEngPlusEducationDeliveryRequest(
  val contentId: UUID? = null,
  val patientId: UUID? = null,
  val channel: String? = null,
)

data class PatEngPlusEducationDeliveryStatusRequest(
  val status: String? = null,
)

data class PatEngPlusQueueWaitDto(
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
    fun from(entity: PatEngPlusQueueWaitUpdate) =
      PatEngPlusQueueWaitDto(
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

data class PatEngPlusQueueWaitRequest(
  val patientId: UUID? = null,
  val tokenNo: String? = null,
  val department: String? = null,
  val estimatedWaitMinutes: Int? = null,
  val channel: String? = null,
)

data class PatEngPlusQueueWaitStatusRequest(
  val status: String? = null,
)

data class PatEngPlusFeedbackDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val rating: Int,
  val comments: String?,
  val status: String,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatEngPlusFeedbackEntry) =
      PatEngPlusFeedbackDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        rating = entity.rating,
        comments = entity.comments,
        status = entity.status,
        resolvedAt = entity.resolvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatEngPlusFeedbackRequest(
  val patientId: UUID? = null,
  val rating: Int? = null,
  val comments: String? = null,
)

data class PatEngPlusFeedbackStatusRequest(
  val status: String? = null,
)

data class PatEngPlusHomeCareDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val serviceType: String,
  val address: String?,
  val status: String,
  val assignedTo: UUID?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatEngPlusHomeCareOrder) =
      PatEngPlusHomeCareDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        serviceType = entity.serviceType,
        address = entity.address,
        status = entity.status,
        assignedTo = entity.assignedTo,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatEngPlusHomeCareRequest(
  val patientId: UUID? = null,
  val serviceType: String? = null,
  val address: String? = null,
)

data class PatEngPlusHomeCareStatusRequest(
  val status: String? = null,
  val assignedTo: UUID? = null,
)
