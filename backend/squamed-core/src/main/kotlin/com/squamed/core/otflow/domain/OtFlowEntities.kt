package com.squamed.core.otflow.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "theatre_board_case", schema = "otflow")
class OtFlowTheatreBoardCase(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "theatre", nullable = false, length = 120)
  var theatre: String,
  @Column(name = "procedure_name", nullable = false, length = 200)
  var procedureName: String,
  @Column(name = "surgeon_name", length = 160)
  var surgeonName: String? = null,
  @Column(name = "anaesthetist_name", length = 160)
  var anaesthetistName: String? = null,
  @Column(name = "scheduled_start", nullable = false)
  var scheduledStart: Instant,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCHEDULED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "pac_queue_item", schema = "otflow")
class OtFlowPacQueueItem(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "asa_grade", length = 10)
  var asaGrade: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "assessed_by")
  var assessedBy: UUID? = null,
  @Column(name = "assessed_at")
  var assessedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "who_signoff", schema = "otflow")
class OtFlowWhoSignoff(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "sign_in", nullable = false)
  var signIn: Boolean = false,
  @Column(name = "time_out", nullable = false)
  var timeOut: Boolean = false,
  @Column(name = "sign_out", nullable = false)
  var signOut: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "IN_PROGRESS",
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "recovery_bed_log", schema = "otflow")
class OtFlowRecoveryBedLog(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "aldrete_score")
  var aldreteScore: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "IN_RECOVERY",
  @Column(name = "admitted_at", nullable = false)
  var admittedAt: Instant = Instant.now(),
  @Column(name = "discharged_at")
  var dischargedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ot_implant_billing", schema = "otflow")
class OtFlowImplantBilling(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "implant_code", nullable = false, length = 80)
  var implantCode: String,
  @Column(name = "serial_no", length = 120)
  var serialNo: String? = null,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "theatre_utilization", schema = "otflow")
class OtFlowTheatreUtilization(
  hospitalId: UUID,
  @Column(name = "theatre", nullable = false, length = 120)
  var theatre: String,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "utilization_pct", nullable = false, precision = 5, scale = 2)
  var utilizationPct: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "MEASURED",
  @Column(name = "measured_at", nullable = false)
  var measuredAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
