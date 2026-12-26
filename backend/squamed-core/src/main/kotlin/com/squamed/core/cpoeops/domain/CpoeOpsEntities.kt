package com.squamed.core.cpoeops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "order_set", schema = "cpoeops")
class CpoeOrderSet(
  hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 60)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "specialty", length = 120)
  var specialty: String? = null,
  @Column(name = "description", columnDefinition = "text")
  var description: String? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "order_set_item", schema = "cpoeops")
class CpoeOrderSetItem(
  hospitalId: UUID,
  @Column(name = "order_set_id", nullable = false)
  var orderSetId: UUID,
  @Column(name = "order_type", nullable = false, length = 20)
  var orderType: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "dose", length = 80)
  var dose: String? = null,
  @Column(name = "route", length = 60)
  var route: String? = null,
  @Column(name = "frequency", length = 60)
  var frequency: String? = null,
  @Column(name = "duration_days")
  var durationDays: Int? = null,
  @Column(name = "instructions", columnDefinition = "text")
  var instructions: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cpoe_order", schema = "cpoeops")
class CpoeOrder(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "order_set_id")
  var orderSetId: UUID? = null,
  @Column(name = "order_type", nullable = false, length = 20)
  var orderType: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "dose", length = 80)
  var dose: String? = null,
  @Column(name = "route", length = 60)
  var route: String? = null,
  @Column(name = "frequency", length = 60)
  var frequency: String? = null,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "ROUTINE",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ORDERED",
  @Column(name = "allergy_checked", nullable = false)
  var allergyChecked: Boolean = false,
  @Column(name = "renal_checked", nullable = false)
  var renalChecked: Boolean = false,
  @Column(name = "paediatric_checked", nullable = false)
  var paediatricChecked: Boolean = false,
  @Column(name = "override_reason", columnDefinition = "text")
  var overrideReason: String? = null,
  @Column(name = "ordered_by")
  var orderedBy: UUID? = null,
  @Column(name = "ordered_at", nullable = false)
  var orderedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "emar_administration", schema = "cpoeops")
class CpoeEmarAdministration(
  hospitalId: UUID,
  @Column(name = "cpoe_order_id", nullable = false)
  var cpoeOrderId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "administered_by")
  var administeredBy: UUID? = null,
  @Column(name = "administered_at")
  var administeredAt: Instant? = null,
  @Column(name = "dose", length = 80)
  var dose: String? = null,
  @Column(name = "route", length = 60)
  var route: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DUE",
  @Column(name = "barcode_verified", nullable = false)
  var barcodeVerified: Boolean = false,
  @Column(name = "witness_id")
  var witnessId: UUID? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "bcma_scan", schema = "cpoeops")
class CpoeBcmaScan(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "emar_administration_id")
  var emarAdministrationId: UUID? = null,
  @Column(name = "wristband_code", nullable = false, length = 120)
  var wristbandCode: String,
  @Column(name = "drug_barcode", nullable = false, length = 120)
  var drugBarcode: String = "",
  @Column(name = "result", nullable = false, length = 20)
  var result: String,
  @Column(name = "scanned_by")
  var scannedBy: UUID? = null,
  @Column(name = "scanned_at", nullable = false)
  var scannedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "critical_result_ack", schema = "cpoeops")
class CpoeCriticalResultAck(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "order_type", nullable = false, length = 20)
  var orderType: String,
  @Column(name = "result_summary", nullable = false, columnDefinition = "text")
  var resultSummary: String,
  @Column(name = "critical_value", length = 120)
  var criticalValue: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "acknowledged_by")
  var acknowledgedBy: UUID? = null,
  @Column(name = "acknowledged_at")
  var acknowledgedAt: Instant? = null,
  @Column(name = "read_back_by")
  var readBackBy: UUID? = null,
  @Column(name = "escalated_to")
  var escalatedTo: UUID? = null,
  @Column(name = "escalated_at")
  var escalatedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
