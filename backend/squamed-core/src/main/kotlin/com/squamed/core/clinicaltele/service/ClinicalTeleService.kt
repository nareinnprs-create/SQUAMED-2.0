package com.squamed.core.clinicaltele.service

import com.squamed.core.clinicaltele.api.CallbackDto
import com.squamed.core.clinicaltele.api.CallbackRequest
import com.squamed.core.clinicaltele.api.ConsentDto
import com.squamed.core.clinicaltele.api.ConsentRequest
import com.squamed.core.clinicaltele.api.EnrollmentDto
import com.squamed.core.clinicaltele.api.EnrollmentRequest
import com.squamed.core.clinicaltele.api.ReadingDto
import com.squamed.core.clinicaltele.api.ReadingRequest
import com.squamed.core.clinicaltele.api.RecordingDto
import com.squamed.core.clinicaltele.api.RecordingRequest
import com.squamed.core.clinicaltele.api.StatusUpdateRequest
import com.squamed.core.clinicaltele.api.TelephonyCallDto
import com.squamed.core.clinicaltele.api.TelephonyCallRequest
import com.squamed.core.clinicaltele.api.VideoSessionDto
import com.squamed.core.clinicaltele.api.VideoSessionRequest
import com.squamed.core.clinicaltele.domain.ClinicalTeleCallback
import com.squamed.core.clinicaltele.domain.ClinicalTeleConsent
import com.squamed.core.clinicaltele.domain.ClinicalTeleMonitoringEnrollment
import com.squamed.core.clinicaltele.domain.ClinicalTeleMonitoringReading
import com.squamed.core.clinicaltele.domain.ClinicalTeleVideoRecording
import com.squamed.core.clinicaltele.domain.ClinicalTeleVideoSession
import com.squamed.core.clinicaltele.domain.ClinicalTelephonyCall
import com.squamed.core.clinicaltele.repository.ClinicalTeleCallbackRepository
import com.squamed.core.clinicaltele.repository.ClinicalTeleConsentRepository
import com.squamed.core.clinicaltele.repository.ClinicalTeleMonitoringEnrollmentRepository
import com.squamed.core.clinicaltele.repository.ClinicalTeleMonitoringReadingRepository
import com.squamed.core.clinicaltele.repository.ClinicalTeleVideoRecordingRepository
import com.squamed.core.clinicaltele.repository.ClinicalTeleVideoSessionRepository
import com.squamed.core.clinicaltele.repository.ClinicalTelephonyCallRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class ClinicalTeleService(
  private val videoSessionRepository: ClinicalTeleVideoSessionRepository,
  private val callRepository: ClinicalTelephonyCallRepository,
  private val enrollmentRepository: ClinicalTeleMonitoringEnrollmentRepository,
  private val readingRepository: ClinicalTeleMonitoringReadingRepository,
  private val recordingRepository: ClinicalTeleVideoRecordingRepository,
  private val callbackRepository: ClinicalTeleCallbackRepository,
  private val consentRepository: ClinicalTeleConsentRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val VIDEO_SESSION_TYPES = setOf("TELECONSULT", "FOLLOW_UP", "REMOTE_REVIEW")
    val VIDEO_STATUSES = setOf("SCHEDULED", "IN_PROGRESS", "COMPLETED", "CANCELLED")
    val CALL_TYPES = setOf("APPOINTMENT", "REMINDER", "RESULT", "EMERGENCY")
    val CALL_STATUSES = setOf("QUEUED", "CALLED", "COMPLETED", "FAILED")
    val ENROLLMENT_STATUSES = setOf("ACTIVE", "PAUSED", "ENDED")
    val READING_STATUSES = setOf("RECORDED", "FLAGGED", "REVIEWED")
    val RECORDING_STATUSES = setOf("AVAILABLE", "DELETED")
    val CALLBACK_STATUSES = setOf("PENDING", "RECEIVED", "FAILED")
    val CONSENT_STATUSES = setOf("CAPTURED", "VERIFIED")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- Video sessions ------------------------------------------------------
  @Transactional(readOnly = true)
  fun videoSessions(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<VideoSessionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in VIDEO_STATUSES) { "CLINICALTELE_VIDEO_STATUS_INVALID" }
    return videoSessionRepository
      .findByHospitalIdOrderByScheduledAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { VideoSessionDto.from(it) }
  }

  @Transactional
  fun createVideoSession(
    hospitalId: UUID,
    req: VideoSessionRequest,
  ): VideoSessionDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val type =
      req.sessionType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in VIDEO_SESSION_TYPES) { "CLINICALTELE_VIDEO_TYPE_INVALID" }
    val saved =
      videoSessionRepository.save(
        ClinicalTeleVideoSession(
          hospitalId = hospitalId,
          patientId = req.patientId,
          doctorId = req.doctorId,
          sessionType = type,
          roomRef =
            req.roomRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null } ?: "room-${UUID.randomUUID()}",
          status = "SCHEDULED",
          scheduledAt = req.scheduledAt ?: Instant.now(),
        ),
      )
    return VideoSessionDto.from(saved)
  }

  @Transactional
  fun updateVideoSessionStatus(
    id: UUID,
    hospitalId: UUID,
    req: StatusUpdateRequest,
  ): VideoSessionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in VIDEO_STATUSES) { "CLINICALTELE_VIDEO_STATUS_INVALID" }
    val session =
      videoSessionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINICALTELE_VIDEO_NOT_FOUND")
    val wasInProgress = session.status == "IN_PROGRESS"
    val now = Instant.now()
    session.status = status
    when (status) {
      "IN_PROGRESS" -> {
        if (session.startedAt == null) session.startedAt = now
      }

      "COMPLETED", "CANCELLED" -> {
        if (session.endedAt == null) session.endedAt = now
      }
    }
    val saved = videoSessionRepository.save(session)
    if (status == "IN_PROGRESS" && !wasInProgress) {
      publish(
        eventType = "clinicaltele.video_started",
        entityType = "video_session",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "sessionId" to saved.id,
            "patientId" to saved.patientId,
            "doctorId" to saved.doctorId,
            "sessionType" to saved.sessionType,
            "roomRef" to saved.roomRef,
            "status" to saved.status,
            "location" to "TELEHEALTH",
          ),
      )
    }
    return VideoSessionDto.from(saved)
  }

  // --- Calls ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun calls(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<TelephonyCallDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CALL_STATUSES) { "CLINICALTELE_CALL_STATUS_INVALID" }
    return callRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { TelephonyCallDto.from(it) }
  }

  @Transactional
  fun createCall(
    hospitalId: UUID,
    req: TelephonyCallRequest,
  ): TelephonyCallDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val phone = req.phone?.trim().orEmpty()
    require(phone.isNotEmpty() && phone.length <= 30) { "CLINICALTELE_CALL_PHONE_INVALID" }
    val type =
      req.callType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in CALL_TYPES) { "CLINICALTELE_CALL_TYPE_INVALID" }
    val language =
      req.languageCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "CLINICALTELE_LANGUAGE_INVALID" }
    val saved =
      callRepository.save(
        ClinicalTelephonyCall(
          hospitalId = hospitalId,
          patientId = req.patientId,
          phone = phone,
          callType = type,
          languageCode = language,
          providerRef =
            req.providerRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null } ?: "call-${UUID.randomUUID()}",
          status = "QUEUED",
        ),
      )
    return TelephonyCallDto.from(saved)
  }

  @Transactional
  fun updateCallStatus(
    id: UUID,
    hospitalId: UUID,
    req: StatusUpdateRequest,
  ): TelephonyCallDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CALL_STATUSES) { "CLINICALTELE_CALL_STATUS_INVALID" }
    val call =
      callRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINICALTELE_CALL_NOT_FOUND")
    val wasCompleted = call.status == "COMPLETED"
    call.status = status
    if (status == "CALLED" || status == "COMPLETED" || status == "FAILED") {
      if (call.calledAt == null) call.calledAt = Instant.now()
    }
    val saved = callRepository.save(call)
    if (status == "COMPLETED" && !wasCompleted) {
      publish(
        eventType = "clinicaltele.call_completed",
        entityType = "telephony_call",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "callId" to saved.id,
            "patientId" to saved.patientId,
            "phone" to saved.phone,
            "callType" to saved.callType,
            "languageCode" to saved.languageCode,
            "status" to saved.status,
            "location" to "TELEHEALTH",
          ),
      )
    }
    return TelephonyCallDto.from(saved)
  }

  // --- Enrollments ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun enrollments(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<EnrollmentDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ENROLLMENT_STATUSES) { "CLINICALTELE_ENROLLMENT_STATUS_INVALID" }
    return enrollmentRepository
      .findByHospitalIdOrderByEnrolledAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { EnrollmentDto.from(it) }
  }

  @Transactional
  fun createEnrollment(
    hospitalId: UUID,
    req: EnrollmentRequest,
  ): EnrollmentDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("CLINICALTELE_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val condition = req.conditionName?.trim().orEmpty()
    require(condition.isNotEmpty() && condition.length <= 160) { "CLINICALTELE_ENROLLMENT_CONDITION_INVALID" }
    val saved =
      enrollmentRepository.save(
        ClinicalTeleMonitoringEnrollment(
          hospitalId = hospitalId,
          patientId = patientId,
          conditionName = condition,
          deviceType =
            req.deviceType
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          status = "ACTIVE",
          enrolledAt = Instant.now(),
        ),
      )
    return EnrollmentDto.from(saved)
  }

  @Transactional
  fun updateEnrollmentStatus(
    id: UUID,
    hospitalId: UUID,
    req: StatusUpdateRequest,
  ): EnrollmentDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ENROLLMENT_STATUSES) { "CLINICALTELE_ENROLLMENT_STATUS_INVALID" }
    val enrollment =
      enrollmentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINICALTELE_ENROLLMENT_NOT_FOUND")
    enrollment.status = status
    return EnrollmentDto.from(enrollmentRepository.save(enrollment))
  }

  // --- Readings ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun readings(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ReadingDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in READING_STATUSES) { "CLINICALTELE_READING_STATUS_INVALID" }
    return readingRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ReadingDto.from(it) }
  }

  @Transactional
  fun createReading(
    hospitalId: UUID,
    req: ReadingRequest,
  ): ReadingDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val enrollment =
      req.enrollmentId?.let {
        enrollmentRepository.findByIdAndHospitalId(it, hospitalId)
          ?: throw IllegalArgumentException("CLINICALTELE_ENROLLMENT_NOT_FOUND")
      }
    val metric = req.metricName?.trim().orEmpty()
    require(metric.isNotEmpty() && metric.length <= 80) { "CLINICALTELE_READING_METRIC_INVALID" }
    val value = req.metricValue ?: throw IllegalArgumentException("CLINICALTELE_READING_VALUE_REQUIRED")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "RECORDED"
    require(status in READING_STATUSES) { "CLINICALTELE_READING_STATUS_INVALID" }
    val saved =
      readingRepository.save(
        ClinicalTeleMonitoringReading(
          hospitalId = hospitalId,
          enrollmentId = enrollment?.id,
          patientId = req.patientId ?: enrollment?.patientId,
          metricName = metric,
          metricValue = value,
          unit =
            req.unit
              ?.trim()
              ?.take(30)
              ?.ifEmpty { null },
          status = status,
          recordedAt = req.recordedAt ?: Instant.now(),
        ),
      )
    if (status == "FLAGGED") publishReadingFlagged(saved)
    return ReadingDto.from(saved)
  }

  @Transactional
  fun updateReadingStatus(
    id: UUID,
    hospitalId: UUID,
    req: StatusUpdateRequest,
  ): ReadingDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in READING_STATUSES) { "CLINICALTELE_READING_STATUS_INVALID" }
    val reading =
      readingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINICALTELE_READING_NOT_FOUND")
    val wasFlagged = reading.status == "FLAGGED"
    reading.status = status
    val saved = readingRepository.save(reading)
    if (status == "FLAGGED" && !wasFlagged) publishReadingFlagged(saved)
    return ReadingDto.from(saved)
  }

  private fun publishReadingFlagged(reading: ClinicalTeleMonitoringReading) {
    publish(
      eventType = "clinicaltele.reading_flagged",
      entityType = "remote_monitoring_reading",
      entityId = reading.id,
      hospitalId = reading.hospitalId,
      payload =
        mapOf(
          "readingId" to reading.id,
          "enrollmentId" to reading.enrollmentId,
          "patientId" to reading.patientId,
          "metricName" to reading.metricName,
          "metricValue" to reading.metricValue,
          "unit" to reading.unit,
          "status" to reading.status,
          "location" to "TELEHEALTH",
        ),
    )
  }

  // --- Recordings ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun recordings(
    hospitalId: UUID,
    status: String?,
  ): List<RecordingDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RECORDING_STATUSES) { "CLINICALTELE_RECORDING_STATUS_INVALID" }
    return recordingRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { RecordingDto.from(it) }
  }

  @Transactional
  fun createRecording(
    hospitalId: UUID,
    req: RecordingRequest,
  ): RecordingDto {
    val session =
      req.sessionId?.let {
        videoSessionRepository.findByIdAndHospitalId(it, hospitalId)
          ?: throw IllegalArgumentException("CLINICALTELE_VIDEO_NOT_FOUND")
      }
    val saved =
      recordingRepository.save(
        ClinicalTeleVideoRecording(
          hospitalId = hospitalId,
          sessionId = session?.id,
          recordingRef =
            req.recordingRef
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          consentRef =
            req.consentRef
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = "AVAILABLE",
        ),
      )
    return RecordingDto.from(saved)
  }

  @Transactional
  fun updateRecordingStatus(
    id: UUID,
    hospitalId: UUID,
    req: StatusUpdateRequest,
  ): RecordingDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RECORDING_STATUSES) { "CLINICALTELE_RECORDING_STATUS_INVALID" }
    val recording =
      recordingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINICALTELE_RECORDING_NOT_FOUND")
    recording.status = status
    return RecordingDto.from(recordingRepository.save(recording))
  }

  // --- Callbacks -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun callbacks(
    hospitalId: UUID,
    status: String?,
  ): List<CallbackDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CALLBACK_STATUSES) { "CLINICALTELE_CALLBACK_STATUS_INVALID" }
    return callbackRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { CallbackDto.from(it) }
  }

  @Transactional
  fun createCallback(
    hospitalId: UUID,
    req: CallbackRequest,
  ): CallbackDto {
    val call =
      req.callId?.let {
        callRepository.findByIdAndHospitalId(it, hospitalId)
          ?: throw IllegalArgumentException("CLINICALTELE_CALL_NOT_FOUND")
      }
    val saved =
      callbackRepository.save(
        ClinicalTeleCallback(
          hospitalId = hospitalId,
          callId = call?.id,
          callbackRef =
            req.callbackRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = "PENDING",
        ),
      )
    return CallbackDto.from(saved)
  }

  @Transactional
  fun updateCallbackStatus(
    id: UUID,
    hospitalId: UUID,
    req: StatusUpdateRequest,
  ): CallbackDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CALLBACK_STATUSES) { "CLINICALTELE_CALLBACK_STATUS_INVALID" }
    val callback =
      callbackRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINICALTELE_CALLBACK_NOT_FOUND")
    callback.status = status
    if (status == "RECEIVED") {
      if (callback.receivedAt == null) callback.receivedAt = Instant.now()
    } else {
      callback.receivedAt = null
    }
    return CallbackDto.from(callbackRepository.save(callback))
  }

  // --- Consents ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun consents(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ConsentDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CONSENT_STATUSES) { "CLINICALTELE_CONSENT_STATUS_INVALID" }
    return consentRepository
      .findByHospitalIdOrderByCapturedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ConsentDto.from(it) }
  }

  @Transactional
  fun createConsent(
    hospitalId: UUID,
    req: ConsentRequest,
  ): ConsentDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val session =
      req.sessionId?.let {
        videoSessionRepository.findByIdAndHospitalId(it, hospitalId)
          ?: throw IllegalArgumentException("CLINICALTELE_VIDEO_NOT_FOUND")
      }
    val language =
      req.languageCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "CLINICALTELE_LANGUAGE_INVALID" }
    val saved =
      consentRepository.save(
        ClinicalTeleConsent(
          hospitalId = hospitalId,
          patientId = req.patientId ?: session?.patientId,
          sessionId = session?.id,
          languageCode = language,
          status = "CAPTURED",
          capturedAt = Instant.now(),
        ),
      )
    return ConsentDto.from(saved)
  }

  @Transactional
  fun updateConsentStatus(
    id: UUID,
    hospitalId: UUID,
    req: StatusUpdateRequest,
  ): ConsentDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CONSENT_STATUSES) { "CLINICALTELE_CONSENT_STATUS_INVALID" }
    val consent =
      consentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINICALTELE_CONSENT_NOT_FOUND")
    consent.status = status
    return ConsentDto.from(consentRepository.save(consent))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val sessions = videoSessionRepository.findByHospitalIdOrderByScheduledAtDesc(hospitalId)
    val calls = callRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val enrollments = enrollmentRepository.findByHospitalIdOrderByEnrolledAtDesc(hospitalId)
    val readings = readingRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val recordings = recordingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val callbacks = callbackRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val consents = consentRepository.findByHospitalIdOrderByCapturedAtDesc(hospitalId)
    return mapOf(
      "scheduledVideoSessions" to sessions.count { it.status == "SCHEDULED" },
      "inProgressVideoSessions" to sessions.count { it.status == "IN_PROGRESS" },
      "completedCalls" to calls.count { it.status == "COMPLETED" },
      "activeEnrollments" to enrollments.count { it.status == "ACTIVE" },
      "flaggedReadings" to readings.count { it.status == "FLAGGED" },
      "availableRecordings" to recordings.count { it.status == "AVAILABLE" },
      "pendingCallbacks" to callbacks.count { it.status == "PENDING" },
      "verifiedConsents" to consents.count { it.status == "VERIFIED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("CLINICALTELE_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "CLINICALTELE_PATIENT_NOT_FOUND" }
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "clinicaltele",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
