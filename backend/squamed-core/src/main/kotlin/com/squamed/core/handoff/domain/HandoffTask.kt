package com.squamed.core.handoff.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "handoff_task", schema = "workflow")
class HandoffTask(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "source_department", nullable = false, length = 60)
  var sourceDepartment: String,
  @Column(name = "target_department", nullable = false, length = 60)
  var targetDepartment: String,
  @Column(name = "source_type", nullable = false, length = 40)
  var sourceType: String = "OP",
  @Column(name = "target_type", nullable = false, length = 40)
  var targetType: String = "IPD",
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "summary")
  var summary: String? = null,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "ROUTINE",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "payload", nullable = false)
  var payload: Map<String, Any?> = emptyMap(),
  @Column(name = "requested_by")
  var requestedBy: UUID? = null,
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "accepted_by")
  var acceptedBy: UUID? = null,
  @Column(name = "accepted_at")
  var acceptedAt: Instant? = null,
  @Column(name = "rejected_by")
  var rejectedBy: UUID? = null,
  @Column(name = "rejected_at")
  var rejectedAt: Instant? = null,
  @Column(name = "rejection_reason", length = 400)
  var rejectionReason: String? = null,
  @Column(name = "completed_by")
  var completedBy: UUID? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "cancelled_by")
  var cancelledBy: UUID? = null,
  @Column(name = "cancelled_at")
  var cancelledAt: Instant? = null,
  @Column(name = "sla_due_at")
  var slaDueAt: Instant? = null,
) : BaseEntity()
