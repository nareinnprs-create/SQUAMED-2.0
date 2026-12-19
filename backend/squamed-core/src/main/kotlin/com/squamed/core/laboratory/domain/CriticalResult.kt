package com.squamed.core.laboratory.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "critical_result", schema = "laboratory")
class CriticalResult(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "lab_order_id", nullable = false)
  var labOrderId: UUID,
  @Column(name = "lab_test_request_id", nullable = false)
  var labTestRequestId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "test_code", nullable = false, length = 50)
  var testCode: String,
  @Column(name = "test_name", nullable = false, length = 255)
  var testName: String,
  @Column(name = "result_value", length = 50)
  var resultValue: String? = null,
  /** CRITICAL_LOW | CRITICAL_HIGH */
  @Column(name = "criticality", nullable = false, length = 20)
  var criticality: String,
  /** OPEN | ACKNOWLEDGED */
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  // H2.4: the highest escalation level already pushed to a task, so each step fires once.
  @Column(name = "escalated_level", nullable = false)
  var escalatedLevel: Int = 0,
  @Column(name = "sla_minutes", nullable = false)
  var slaMinutes: Int,
  @Column(name = "acked_by")
  var ackedBy: UUID? = null,
  @Column(name = "acked_at")
  var ackedAt: Instant? = null,
  @Column(name = "treating_consultant_id")
  var treatingConsultantId: UUID? = null,
  @Column(name = "consultant_notified_at")
  var consultantNotifiedAt: Instant? = null,
  @Column(name = "patient_informed_at")
  var patientInformedAt: Instant? = null,
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
  @Column(name = "closed_by")
  var closedBy: UUID? = null,
  @Column(name = "documentation_note", length = 1000)
  var documentationNote: String? = null,
) : BaseEntity()
