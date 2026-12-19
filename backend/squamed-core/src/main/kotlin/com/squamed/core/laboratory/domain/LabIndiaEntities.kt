package com.squamed.core.laboratory.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "collection_center", schema = "laboratory")
class LabCollectionCenter(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 40)
  var code: String,
  @Column(name = "name", nullable = false, length = 150)
  var name: String,
  @Column(name = "address", length = 300)
  var address: String? = null,
  @Column(name = "city", length = 100)
  var city: String? = null,
  @Column(name = "pincode", length = 12)
  var pincode: String? = null,
  @Column(name = "phone", length = 30)
  var phone: String? = null,
  @Column(name = "contact_person", length = 120)
  var contactPerson: String? = null,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "lab_referral", schema = "laboratory")
class LabReferral(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "lab_order_id", nullable = false)
  var labOrderId: UUID,
  @Column(name = "referral_no", nullable = false, length = 50)
  var referralNo: String,
  @Column(name = "external_lab_name", nullable = false, length = 200)
  var externalLabName: String,
  @Column(name = "external_lab_code", length = 60)
  var externalLabCode: String? = null,
  @Column(name = "external_lab_nabl", length = 60)
  var externalLabNabl: String? = null,
  @Column(name = "reason", length = 400)
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CREATED",
  @Column(name = "tracking_no", length = 100)
  var trackingNo: String? = null,
  @Column(name = "sent_at")
  var sentAt: Instant? = null,
  @Column(name = "received_at")
  var receivedAt: Instant? = null,
  @Column(name = "result_summary")
  var resultSummary: String? = null,
  @Column(name = "cost_inr")
  var costInr: BigDecimal? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "compliance_nabl", schema = "laboratory")
class LabNablRecord(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "certificate_no", nullable = false, length = 120)
  var certificateNo: String,
  @Column(name = "scope", length = 400)
  var scope: String? = null,
  @Column(name = "issued_on")
  var issuedOn: LocalDate? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "document_ref", length = 300)
  var documentRef: String? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "compliance_eqas", schema = "laboratory")
class LabEqasRecord(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "test_code", nullable = false, length = 50)
  var testCode: String,
  @Column(name = "programme", nullable = false, length = 120)
  var programme: String,
  @Column(name = "cycle", nullable = false, length = 60)
  var cycle: String,
  @Column(name = "instrument", length = 120)
  var instrument: String? = null,
  @Column(name = "reported_at", nullable = false)
  var reportedAt: Instant = Instant.now(),
  @Column(name = "target_value")
  var targetValue: BigDecimal? = null,
  @Column(name = "observed_value")
  var observedValue: BigDecimal? = null,
  @Column(name = "score")
  var score: Double? = null,
  @Column(name = "result", nullable = false, length = 20)
  var result: String = "PENDING",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "compliance_amc", schema = "laboratory")
class LabAmcRecord(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "equipment_name", nullable = false, length = 150)
  var equipmentName: String,
  @Column(name = "vendor", nullable = false, length = 150)
  var vendor: String,
  @Column(name = "contract_no", nullable = false, length = 100)
  var contractNo: String,
  @Column(name = "start_date", nullable = false)
  var startDate: LocalDate,
  @Column(name = "end_date", nullable = false)
  var endDate: LocalDate,
  @Column(name = "cost_inr")
  var costInr: BigDecimal? = null,
  @Column(name = "service_schedule", length = 120)
  var serviceSchedule: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "last_service_at")
  var lastServiceAt: Instant? = null,
  @Column(name = "next_service_at")
  var nextServiceAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "traceability_record", schema = "laboratory")
class LabTraceabilityRecord(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "lab_order_id", nullable = false)
  var labOrderId: UUID,
  @Column(name = "lab_test_request_id")
  var labTestRequestId: UUID? = null,
  @Column(name = "barcode", length = 80)
  var barcode: String? = null,
  @Column(name = "specimen_type", length = 60)
  var specimenType: String? = null,
  @Column(name = "instrument", length = 120)
  var instrument: String? = null,
  @Column(name = "reagent_lot", length = 80)
  var reagentLot: String? = null,
  @Column(name = "calibrator_lot", length = 80)
  var calibratorLot: String? = null,
  @Column(name = "qc_run_id")
  var qcRunId: UUID? = null,
  @Column(name = "performed_by")
  var performedBy: UUID? = null,
  @Column(name = "performed_at", nullable = false)
  var performedAt: Instant = Instant.now(),
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "synoptic_template", schema = "laboratory")
class LabSynopticTemplate(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "code", nullable = false, length = 60)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "subject_type", nullable = false, length = 10)
  var subjectType: String,
  @Column(name = "cancer_site", length = 120)
  var cancerSite: String? = null,
  @Column(name = "template_version", nullable = false)
  var templateVersion: Int = 1,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "schema_json", columnDefinition = "jsonb", nullable = false)
  var schemaJson: List<Map<String, Any?>> = emptyList(),
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "synoptic_report", schema = "laboratory")
class LabSynopticReport(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "template_code", nullable = false, length = 60)
  var templateCode: String,
  @Column(name = "template_name", nullable = false, length = 200)
  var templateName: String,
  @Column(name = "subject_type", nullable = false, length = 10)
  var subjectType: String,
  @Column(name = "path_specimen_id")
  var pathSpecimenId: UUID? = null,
  @Column(name = "micro_culture_id")
  var microCultureId: UUID? = null,
  @Column(name = "lab_order_id")
  var labOrderId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "data", columnDefinition = "jsonb", nullable = false)
  var data: Map<String, Any?> = emptyMap(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "signed_by")
  var signedBy: UUID? = null,
  @Column(name = "signed_at")
  var signedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "critical_result_communication", schema = "laboratory")
class CriticalResultCommunication(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "critical_result_id", nullable = false)
  var criticalResultId: UUID,
  @Column(name = "recipient_type", nullable = false, length = 20)
  var recipientType: String,
  @Column(name = "recipient_id")
  var recipientId: UUID? = null,
  @Column(name = "recipient_name", length = 200)
  var recipientName: String? = null,
  @Column(name = "channel", nullable = false, length = 20)
  var channel: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "NOTIFIED",
  @Column(name = "message", length = 1000)
  var message: String? = null,
  @Column(name = "attempted_by")
  var attemptedBy: UUID? = null,
  @Column(name = "attempted_at", nullable = false)
  var attemptedAt: Instant = Instant.now(),
  @Column(name = "acknowledged_at")
  var acknowledgedAt: Instant? = null,
  @Column(name = "acknowledged_by")
  var acknowledgedBy: UUID? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "analyzer_check_log", schema = "laboratory")
class AnalyzerCheckLog(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "protocol", nullable = false, length = 20)
  var protocol: String,
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "issues", columnDefinition = "jsonb", nullable = false)
  var issues: List<String> = emptyList(),
  @Column(name = "detail", length = 1000)
  var detail: String? = null,
  @Column(name = "checked_by")
  var checkedBy: UUID? = null,
  @Column(name = "checked_at", nullable = false)
  var checkedAt: Instant = Instant.now(),
) : BaseEntity()
