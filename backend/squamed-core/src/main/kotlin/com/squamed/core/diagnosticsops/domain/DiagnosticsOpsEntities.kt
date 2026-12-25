package com.squamed.core.diagnosticsops.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "eqas_record", schema = "diagnosticsops")
class EqasRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "lab_section", nullable = false, length = 100) var labSection: String,
  @Column(name = "analyte", nullable = false, length = 120) var analyte: String,
  @Column(name = "cycle_period", nullable = false, length = 60) var cyclePeriod: String,
  @Column(name = "result_value") var resultValue: Double? = null,
  @Column(name = "target_value") var targetValue: Double? = null,
  @Column(name = "deviation_pct") var deviationPct: Double? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "PENDING",
  @Column(name = "reviewed_by") var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at") var reviewedAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "home_collection", schema = "diagnosticsops")
class HomeCollection(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "order_id") var orderId: UUID? = null,
  @Column(name = "collector_name", nullable = false, length = 150) var collectorName: String,
  @Column(name = "address", length = 400) var address: String? = null,
  @Column(name = "city", length = 100) var city: String? = null,
  @Column(name = "pincode", length = 12) var pincode: String? = null,
  @Column(name = "scheduled_at") var scheduledAt: Instant? = null,
  @Column(name = "collected_at") var collectedAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "SCHEDULED",
  @Column(name = "specimen_count") var specimenCount: Int? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "outsourced_lab", schema = "diagnosticsops")
class OutsourcedLab(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "order_id") var orderId: UUID? = null,
  @Column(name = "partner_lab_name", nullable = false, length = 200) var partnerLabName: String,
  @Column(name = "test_name", nullable = false, length = 200) var testName: String,
  @Column(name = "sent_at") var sentAt: Instant? = null,
  @Column(name = "expected_at") var expectedAt: Instant? = null,
  @Column(name = "received_at") var receivedAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "SENT",
  @Column(name = "report_reference", length = 200) var reportReference: String? = null,
  @Column(name = "cost_inr") var costInr: Double? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "analyzer_amc", schema = "diagnosticsops")
class AnalyzerAmc(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "analyzer_name", nullable = false, length = 200) var analyzerName: String,
  @Column(name = "serial_number", length = 120) var serialNumber: String? = null,
  @Column(name = "vendor_name", nullable = false, length = 200) var vendorName: String,
  @Column(name = "amc_start") var amcStart: LocalDate? = null,
  @Column(name = "amc_end") var amcEnd: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ACTIVE",
  @Column(name = "last_pm_date") var lastPmDate: LocalDate? = null,
  @Column(name = "next_pm_date") var nextPmDate: LocalDate? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "sample_traceability", schema = "diagnosticsops")
class SampleTraceability(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "barcode", nullable = false, length = 100) var barcode: String,
  @Column(name = "order_id") var orderId: UUID? = null,
  @Column(name = "specimen_type", length = 100) var specimenType: String? = null,
  @Column(name = "collected_by", length = 150) var collectedBy: String? = null,
  @Column(name = "collected_at") var collectedAt: Instant? = null,
  @Column(name = "received_at") var receivedAt: Instant? = null,
  @Column(name = "processed_at") var processedAt: Instant? = null,
  @Column(name = "reported_at") var reportedAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "COLLECTED",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "critical_result_closure", schema = "diagnosticsops")
class CriticalResultClosure(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "order_id") var orderId: UUID? = null,
  @Column(name = "test_name", nullable = false, length = 200) var testName: String,
  @Column(name = "result_value", length = 120) var resultValue: String? = null,
  @Column(name = "critical_flag", nullable = false) var criticalFlag: Boolean = false,
  @Column(name = "called_to", length = 200) var calledTo: String? = null,
  @Column(name = "called_at") var calledAt: Instant? = null,
  @Column(name = "acknowledged_by", length = 200) var acknowledgedBy: String? = null,
  @Column(name = "acknowledged_at") var acknowledgedAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
