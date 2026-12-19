package com.squamed.core.emergency.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "trauma_registry", schema = "emergency")
class TraumaRegistry(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "registration_id") var registrationId: UUID? = null,
  @Column(name = "mechanism", length = 120) var mechanism: String? = null,
  @Column(name = "injury_type", length = 120) var injuryType: String? = null,
  @Column(name = "body_region", length = 120) var bodyRegion: String? = null,
  @Column(name = "injury_severity_score") var injurySeverityScore: Int? = null,
  @Column(name = "glasgow_coma_scale") var glasgowComaScale: Int? = null,
  @Column(name = "trauma_team_activated", nullable = false) var traumaTeamActivated: Boolean = false,
  @Column(name = "date_of_injury") var dateOfInjury: Instant? = null,
  @Column(name = "arrival_time") var arrivalTime: Instant? = null,
  @Column(name = "outcome", length = 60) var outcome: String? = null,
  @Column(name = "disposition", length = 60) var disposition: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
  @Column(name = "mass_casualty_incident_id") var massCasualtyIncidentId: UUID? = null,
  @Column(name = "triage_color", length = 10) var triageColor: String? = null,
  @Column(name = "bed_id") var bedId: UUID? = null,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "ot_schedule_id") var otScheduleId: UUID? = null,
  @Column(name = "ot_requested", nullable = false) var otRequested: Boolean = false,
  @Column(name = "blood_group", length = 5) var bloodGroup: String? = null,
  @Column(name = "blood_units_required") var bloodUnitsRequired: Int? = null,
  @Column(name = "blood_reservation_id") var bloodReservationId: UUID? = null,
  @Column(name = "billing_activated", nullable = false) var billingActivated: Boolean = false,
  @Column(name = "billing_charge_id") var billingChargeId: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "mass_casualty_incident", schema = "emergency")
class MassCasualtyIncident(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "incident_code", nullable = false, length = 40) var incidentCode: String,
  @Column(name = "title", nullable = false, length = 200) var title: String,
  @Column(name = "incident_type", length = 60) var incidentType: String? = null,
  @Column(name = "declared_at", nullable = false) var declaredAt: Instant = Instant.now(),
  @Column(name = "declared_by") var declaredBy: UUID? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "active",
  @Column(name = "command_lead", length = 150) var commandLead: String? = null,
  @Column(name = "triage_zone", length = 80) var triageZone: String? = null,
  @Column(name = "total_casualties", nullable = false) var totalCasualties: Int = 0,
  @Column(name = "red_count", nullable = false) var redCount: Int = 0,
  @Column(name = "yellow_count", nullable = false) var yellowCount: Int = 0,
  @Column(name = "green_count", nullable = false) var greenCount: Int = 0,
  @Column(name = "black_count", nullable = false) var blackCount: Int = 0,
  @Column(name = "beds_required") var bedsRequired: Int? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "stood_down_at") var stoodDownAt: Instant? = null,
  @Column(name = "stood_down_by") var stoodDownBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "ems_handover", schema = "emergency")
class EmsHandover(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "registration_id") var registrationId: UUID? = null,
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "agency", length = 120) var agency: String? = null,
  @Column(name = "ambulance_unit", length = 60) var ambulanceUnit: String? = null,
  @Column(name = "crew_lead", length = 120) var crewLead: String? = null,
  @Column(name = "eta") var eta: Instant? = null,
  @Column(name = "handover_at") var handoverAt: Instant? = null,
  @Column(name = "prehospital_vitals") var prehospitalVitals: String? = null,
  @Column(name = "interventions") var interventions: String? = null,
  @Column(name = "gcs") var gcs: Int? = null,
  @Column(name = "mechanism", length = 120) var mechanism: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "incoming",
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
  @Column(name = "dispatch_id") var dispatchId: UUID? = null,
  @Column(name = "ambulance_id") var ambulanceId: UUID? = null,
  @Column(name = "emt_id") var emtId: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "mlc_record", schema = "emergency")
class MlcRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "registration_id", nullable = false) var registrationId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "mlc_number", length = 60) var mlcNumber: String? = null,
  @Column(name = "incident_type", length = 80) var incidentType: String? = null,
  @Column(name = "police_station", length = 120) var policeStation: String? = null,
  @Column(name = "fir_number", length = 60) var firNumber: String? = null,
  @Column(name = "informed_officer", length = 120) var informedOfficer: String? = null,
  @Column(name = "informed_at") var informedAt: Instant? = null,
  @Column(name = "injury_description") var injuryDescription: String? = null,
  @Column(name = "samples_collected", nullable = false) var samplesCollected: Boolean = false,
  @Column(name = "samples_handed_over_at") var samplesHandedOverAt: Instant? = null,
  @Column(name = "handed_over_to", length = 120) var handedOverTo: String? = null,
  @Column(name = "court_requisition", nullable = false) var courtRequisition: Boolean = false,
  @Column(name = "status", nullable = false, length = 20) var status: String = "open",
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "police_officer_name", length = 120) var policeOfficerName: String? = null,
  @Column(name = "police_officer_phone", length = 40) var policeOfficerPhone: String? = null,
  @Column(name = "police_station_address", length = 300) var policeStationAddress: String? = null,
  @Column(name = "age_estimation_years") var ageEstimationYears: Int? = null,
  @Column(name = "age_estimation_basis", length = 200) var ageEstimationBasis: String? = null,
  @Column(name = "age_estimation_notes") var ageEstimationNotes: String? = null,
  @Column(name = "age_estimated_by") var ageEstimatedBy: UUID? = null,
  @Column(name = "age_estimated_at") var ageEstimatedAt: Instant? = null,
  @Column(name = "injury_report") var injuryReport: String? = null,
  @Column(name = "injury_report_by") var injuryReportBy: UUID? = null,
  @Column(name = "injury_report_at") var injuryReportAt: Instant? = null,
  @Column(name = "fir_copy_file_name", length = 255) var firCopyFileName: String? = null,
  @Column(name = "fir_copy_content_type", length = 100) var firCopyContentType: String? = null,
  @Column(name = "fir_copy_size_bytes") var firCopySizeBytes: Long? = null,
  @Column(name = "fir_copy_checksum", length = 64) var firCopyChecksum: String? = null,
  @Column(name = "fir_copy_data", columnDefinition = "BYTEA") var firCopyData: ByteArray? = null,
  @Column(name = "fir_copy_uploaded_at") var firCopyUploadedAt: Instant? = null,
  @Column(name = "fir_copy_uploaded_by") var firCopyUploadedBy: UUID? = null,
) : BaseEntity()
