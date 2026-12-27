package com.squamed.core.labflow.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "collection_round", schema = "labflow")
class LabFlowCollectionRound(
  hospitalId: UUID,
  @Column(name = "ward", length = 120)
  var ward: String? = null,
  @Column(name = "collector_id")
  var collectorId: UUID? = null,
  @Column(name = "round_date", nullable = false)
  var roundDate: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "collection_task", schema = "labflow")
class LabFlowCollectionTask(
  hospitalId: UUID,
  @Column(name = "round_id")
  var roundId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "order_ref", length = 120)
  var orderRef: String? = null,
  @Column(name = "sample_type", length = 80)
  var sampleType: String? = null,
  @Column(name = "barcode", length = 120)
  var barcode: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "collected_at")
  var collectedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "accession_record", schema = "labflow")
class LabFlowAccessionRecord(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "barcode", nullable = false, length = 120)
  var barcode: String,
  @Column(name = "sample_type", length = 80)
  var sampleType: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACCESSIONED",
  @Column(name = "accessioned_at", nullable = false)
  var accessionedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "lab_result_entry", schema = "labflow")
class LabFlowResultEntry(
  hospitalId: UUID,
  @Column(name = "accession_id")
  var accessionId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "test_name", nullable = false, length = 160)
  var testName: String,
  @Column(name = "result_value", length = 200)
  var resultValue: String? = null,
  @Column(name = "unit", length = 60)
  var unit: String? = null,
  @Column(name = "flag", length = 20)
  var flag: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "entered_by")
  var enteredBy: UUID? = null,
  @Column(name = "entered_at", nullable = false)
  var enteredAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "critical_callback", schema = "labflow")
class LabFlowCriticalCallback(
  hospitalId: UUID,
  @Column(name = "result_id")
  var resultId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "called_to", length = 160)
  var calledTo: String? = null,
  @Column(name = "read_back_by")
  var readBackBy: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "called_at")
  var calledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "lab_report_release", schema = "labflow")
class LabFlowReportRelease(
  hospitalId: UUID,
  @Column(name = "accession_id")
  var accessionId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "report_ref", length = 120)
  var reportRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "released_by")
  var releasedBy: UUID? = null,
  @Column(name = "released_at")
  var releasedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
