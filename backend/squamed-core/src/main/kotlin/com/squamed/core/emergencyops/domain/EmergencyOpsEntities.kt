package com.squamed.core.emergencyops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "ems_dispatch", schema = "emergencyops")
class EmergencyOpsEmsDispatch(
  hospitalId: UUID,
  @Column(name = "patient_name", length = 200)
  var patientName: String? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "caller_phone", length = 40)
  var callerPhone: String? = null,
  @Column(name = "location", columnDefinition = "text")
  var location: String? = null,
  @Column(name = "complaint", columnDefinition = "text")
  var complaint: String? = null,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "MEDIUM",
  @Column(name = "ambulance_code", length = 60)
  var ambulanceCode: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DISPATCHED",
  @Column(name = "dispatched_at", nullable = false)
  var dispatchedAt: Instant = Instant.now(),
  @Column(name = "prearrival_at")
  var prearrivalAt: Instant? = null,
  @Column(name = "handover_at")
  var handoverAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mass_casualty_activation", schema = "emergencyops")
class EmergencyOpsMassCasualtyActivation(
  hospitalId: UUID,
  @Column(name = "activation_code", nullable = false, length = 80)
  var activationCode: String,
  @Column(name = "incident_type", nullable = false, length = 80)
  var incidentType: String,
  @Column(name = "location", columnDefinition = "text")
  var location: String? = null,
  @Column(name = "declared_by")
  var declaredBy: UUID? = null,
  @Column(name = "declared_at", nullable = false)
  var declaredAt: Instant = Instant.now(),
  @Column(name = "total_casualties", nullable = false)
  var totalCasualties: Int = 0,
  @Column(name = "red_count", nullable = false)
  var redCount: Int = 0,
  @Column(name = "yellow_count", nullable = false)
  var yellowCount: Int = 0,
  @Column(name = "green_count", nullable = false)
  var greenCount: Int = 0,
  @Column(name = "black_count", nullable = false)
  var blackCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "deactivated_at")
  var deactivatedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ed_observation", schema = "emergencyops")
class EmergencyOpsEdObservation(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "registration_id")
  var registrationId: UUID? = null,
  @Column(name = "triage_level", length = 20)
  var triageLevel: String? = null,
  @Column(name = "bed_code", length = 40)
  var bedCode: String? = null,
  @Column(name = "observations", columnDefinition = "text")
  var observations: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OBSERVING",
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "disposition", length = 120)
  var disposition: String? = null,
  @Column(name = "disposed_at")
  var disposedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "crash_cart_check", schema = "emergencyops")
class EmergencyOpsCrashCartCheck(
  hospitalId: UUID,
  @Column(name = "cart_code", nullable = false, length = 60)
  var cartCode: String,
  @Column(name = "location", nullable = false, length = 160)
  var location: String,
  @Column(name = "checked_by")
  var checkedBy: UUID? = null,
  @Column(name = "checked_at", nullable = false)
  var checkedAt: Instant = Instant.now(),
  @Column(name = "seal_intact", nullable = false)
  var sealIntact: Boolean = true,
  @Column(name = "defibrillator_ok", nullable = false)
  var defibrillatorOk: Boolean = true,
  @Column(name = "airway_ok", nullable = false)
  var airwayOk: Boolean = true,
  @Column(name = "drugs_ok", nullable = false)
  var drugsOk: Boolean = true,
  @Column(name = "findings", columnDefinition = "text")
  var findings: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PASS",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ed_triage_record", schema = "emergencyops")
class EmergencyOpsEdTriageRecord(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "registration_id")
  var registrationId: UUID? = null,
  @Column(name = "chief_complaint", columnDefinition = "text")
  var chiefComplaint: String? = null,
  @Column(name = "triage_level", nullable = false, length = 20)
  var triageLevel: String,
  @Column(name = "vitals_summary", columnDefinition = "text")
  var vitalsSummary: String? = null,
  @Column(name = "unknown_patient", nullable = false)
  var unknownPatient: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "TRIAGED",
  @Column(name = "triaged_by")
  var triagedBy: UUID? = null,
  @Column(name = "triaged_at", nullable = false)
  var triagedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ed_disposition", schema = "emergencyops")
class EmergencyOpsEdDisposition(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "registration_id")
  var registrationId: UUID? = null,
  @Column(name = "disposition_type", nullable = false, length = 20)
  var dispositionType: String,
  @Column(name = "destination", length = 160)
  var destination: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "decided_by")
  var decidedBy: UUID? = null,
  @Column(name = "decided_at")
  var decidedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
