package com.squamed.core.edflow.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "ed_board_entry", schema = "edflow")
class EdFlowBoardEntry(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "patient_name", length = 200)
  var patientName: String? = null,
  @Column(name = "triage_color", nullable = false, length = 20)
  var triageColor: String,
  @Column(name = "cubicle_or_bed", length = 80)
  var cubicleOrBed: String? = null,
  @Column(name = "doctor_id")
  var doctorId: UUID? = null,
  @Column(name = "nurse_id")
  var nurseId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "WAITING",
  @Column(name = "arrived_at", nullable = false)
  var arrivedAt: Instant = Instant.now(),
  @Column(name = "disposition_at")
  var dispositionAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ed_assessment", schema = "edflow")
class EdFlowAssessment(
  hospitalId: UUID,
  @Column(name = "entry_id")
  var entryId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "chief_complaint", columnDefinition = "text")
  var chiefComplaint: String? = null,
  @Column(name = "vitals_json", columnDefinition = "text")
  var vitalsJson: String? = null,
  @Column(name = "esi_level")
  var esiLevel: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "assessed_by")
  var assessedBy: UUID? = null,
  @Column(name = "assessed_at", nullable = false)
  var assessedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ed_order", schema = "edflow")
class EdFlowOrder(
  hospitalId: UUID,
  @Column(name = "entry_id")
  var entryId: UUID? = null,
  @Column(name = "order_type", nullable = false, length = 20)
  var orderType: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ORDERED",
  @Column(name = "ordered_at", nullable = false)
  var orderedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ed_disposition_action", schema = "edflow")
class EdFlowDispositionAction(
  hospitalId: UUID,
  @Column(name = "entry_id")
  var entryId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "disposition", nullable = false, length = 20)
  var disposition: String,
  @Column(name = "destination", length = 200)
  var destination: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "decided_by")
  var decidedBy: UUID? = null,
  @Column(name = "decided_at", nullable = false)
  var decidedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ed_crash_cart_item", schema = "edflow")
class EdFlowCrashCartItem(
  hospitalId: UUID,
  @Column(name = "cart_code", nullable = false, length = 60)
  var cartCode: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "quantity", nullable = false)
  var quantity: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OK",
  @Column(name = "checked_at", nullable = false)
  var checkedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ed_mlc_detail", schema = "edflow")
class EdFlowMlcDetail(
  hospitalId: UUID,
  @Column(name = "entry_id")
  var entryId: UUID? = null,
  @Column(name = "mlc_no", nullable = false, length = 80)
  var mlcNo: String,
  @Column(name = "police_station", length = 160)
  var policeStation: String? = null,
  @Column(name = "fir_no", length = 80)
  var firNo: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REGISTERED",
  @Column(name = "reported_at", nullable = false)
  var reportedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ed_ems_handover", schema = "edflow")
class EdFlowEmsHandover(
  hospitalId: UUID,
  @Column(name = "entry_id")
  var entryId: UUID? = null,
  @Column(name = "ambulance_code", length = 60)
  var ambulanceCode: String? = null,
  @Column(name = "prearrival_notes", columnDefinition = "text")
  var prearrivalNotes: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECEIVED",
  @Column(name = "handover_at", nullable = false)
  var handoverAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
