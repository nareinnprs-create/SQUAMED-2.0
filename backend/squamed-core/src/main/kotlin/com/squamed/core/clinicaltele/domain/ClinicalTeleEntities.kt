package com.squamed.core.clinicaltele.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "video_session", schema = "clinicaltele")
class ClinicalTeleVideoSession(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "doctor_id")
  var doctorId: UUID? = null,
  @Column(name = "session_type", nullable = false, length = 30)
  var sessionType: String,
  @Column(name = "room_ref", length = 160)
  var roomRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCHEDULED",
  @Column(name = "scheduled_at", nullable = false)
  var scheduledAt: Instant = Instant.now(),
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "ended_at")
  var endedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "telephony_call", schema = "clinicaltele")
class ClinicalTelephonyCall(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "phone", nullable = false, length = 30)
  var phone: String,
  @Column(name = "call_type", nullable = false, length = 30)
  var callType: String,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "provider_ref", length = 160)
  var providerRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "called_at")
  var calledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "remote_monitoring_enrollment", schema = "clinicaltele")
class ClinicalTeleMonitoringEnrollment(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "condition_name", nullable = false, length = 160)
  var conditionName: String,
  @Column(name = "device_type", length = 60)
  var deviceType: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "enrolled_at", nullable = false)
  var enrolledAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "remote_monitoring_reading", schema = "clinicaltele")
class ClinicalTeleMonitoringReading(
  hospitalId: UUID,
  @Column(name = "enrollment_id")
  var enrollmentId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "metric_name", nullable = false, length = 80)
  var metricName: String,
  @Column(name = "metric_value", nullable = false, precision = 12, scale = 3)
  var metricValue: BigDecimal,
  @Column(name = "unit", length = 30)
  var unit: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "video_recording", schema = "clinicaltele")
class ClinicalTeleVideoRecording(
  hospitalId: UUID,
  @Column(name = "session_id")
  var sessionId: UUID? = null,
  @Column(name = "recording_ref", length = 200)
  var recordingRef: String? = null,
  @Column(name = "consent_ref", length = 200)
  var consentRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "AVAILABLE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "call_callback", schema = "clinicaltele")
class ClinicalTeleCallback(
  hospitalId: UUID,
  @Column(name = "call_id")
  var callId: UUID? = null,
  @Column(name = "callback_ref", length = 160)
  var callbackRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "received_at")
  var receivedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "telehealth_consent", schema = "clinicaltele")
class ClinicalTeleConsent(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "session_id")
  var sessionId: UUID? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CAPTURED",
  @Column(name = "captured_at", nullable = false)
  var capturedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
