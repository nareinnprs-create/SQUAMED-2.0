package com.squamed.core.clinicaltele.api

import com.squamed.core.clinicaltele.domain.ClinicalTeleCallback
import com.squamed.core.clinicaltele.domain.ClinicalTeleConsent
import com.squamed.core.clinicaltele.domain.ClinicalTeleMonitoringEnrollment
import com.squamed.core.clinicaltele.domain.ClinicalTeleMonitoringReading
import com.squamed.core.clinicaltele.domain.ClinicalTeleVideoRecording
import com.squamed.core.clinicaltele.domain.ClinicalTeleVideoSession
import com.squamed.core.clinicaltele.domain.ClinicalTelephonyCall
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class VideoSessionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val doctorId: UUID?,
  val sessionType: String,
  val roomRef: String?,
  val status: String,
  val scheduledAt: Instant?,
  val startedAt: Instant?,
  val endedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinicalTeleVideoSession) =
      VideoSessionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        doctorId = entity.doctorId,
        sessionType = entity.sessionType,
        roomRef = entity.roomRef,
        status = entity.status,
        scheduledAt = entity.scheduledAt,
        startedAt = entity.startedAt,
        endedAt = entity.endedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class VideoSessionRequest(
  val patientId: UUID? = null,
  val doctorId: UUID? = null,
  val sessionType: String? = null,
  val roomRef: String? = null,
  val scheduledAt: Instant? = null,
)

data class StatusUpdateRequest(
  val status: String? = null,
)

data class TelephonyCallDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val phone: String,
  val callType: String,
  val languageCode: String,
  val providerRef: String?,
  val status: String,
  val calledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinicalTelephonyCall) =
      TelephonyCallDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        phone = entity.phone,
        callType = entity.callType,
        languageCode = entity.languageCode,
        providerRef = entity.providerRef,
        status = entity.status,
        calledAt = entity.calledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TelephonyCallRequest(
  val patientId: UUID? = null,
  val phone: String? = null,
  val callType: String? = null,
  val languageCode: String? = null,
  val providerRef: String? = null,
)

data class EnrollmentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val conditionName: String,
  val deviceType: String?,
  val status: String,
  val enrolledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinicalTeleMonitoringEnrollment) =
      EnrollmentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        conditionName = entity.conditionName,
        deviceType = entity.deviceType,
        status = entity.status,
        enrolledAt = entity.enrolledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class EnrollmentRequest(
  val patientId: UUID? = null,
  val conditionName: String? = null,
  val deviceType: String? = null,
)

data class ReadingDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val enrollmentId: UUID?,
  val patientId: UUID?,
  val metricName: String,
  val metricValue: BigDecimal,
  val unit: String?,
  val status: String,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinicalTeleMonitoringReading) =
      ReadingDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        enrollmentId = entity.enrollmentId,
        patientId = entity.patientId,
        metricName = entity.metricName,
        metricValue = entity.metricValue,
        unit = entity.unit,
        status = entity.status,
        recordedAt = entity.recordedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ReadingRequest(
  val enrollmentId: UUID? = null,
  val patientId: UUID? = null,
  val metricName: String? = null,
  val metricValue: BigDecimal? = null,
  val unit: String? = null,
  val status: String? = null,
  val recordedAt: Instant? = null,
)

data class RecordingDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val sessionId: UUID?,
  val recordingRef: String?,
  val consentRef: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinicalTeleVideoRecording) =
      RecordingDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        sessionId = entity.sessionId,
        recordingRef = entity.recordingRef,
        consentRef = entity.consentRef,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RecordingRequest(
  val sessionId: UUID? = null,
  val recordingRef: String? = null,
  val consentRef: String? = null,
)

data class CallbackDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val callId: UUID?,
  val callbackRef: String?,
  val status: String,
  val receivedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinicalTeleCallback) =
      CallbackDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        callId = entity.callId,
        callbackRef = entity.callbackRef,
        status = entity.status,
        receivedAt = entity.receivedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CallbackRequest(
  val callId: UUID? = null,
  val callbackRef: String? = null,
)

data class ConsentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val sessionId: UUID?,
  val languageCode: String,
  val status: String,
  val capturedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinicalTeleConsent) =
      ConsentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        sessionId = entity.sessionId,
        languageCode = entity.languageCode,
        status = entity.status,
        capturedAt = entity.capturedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConsentRequest(
  val patientId: UUID? = null,
  val sessionId: UUID? = null,
  val languageCode: String? = null,
)
