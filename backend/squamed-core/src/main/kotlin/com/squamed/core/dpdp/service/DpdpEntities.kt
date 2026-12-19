package com.squamed.core.dpdp.service

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

/** A DPDP data-principal request: ACCESS, ERASURE, CORRECTION, WITHDRAWAL or GRIEVANCE. */
@Entity
@Table(name = "request", schema = "dpdp")
class DpdpRequest(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "request_type", nullable = false, length = 20)
  var requestType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECEIVED",
  @Column(name = "note", length = 400)
  var note: String? = null,
  @Column(name = "fulfilled_at")
  var fulfilledAt: Instant? = null,
  @Column(name = "due_at")
  var dueAt: Instant? = null,
  @Column(name = "resolution_note", length = 600)
  var resolutionNote: String? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "details", columnDefinition = "jsonb")
  var details: JsonNode? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "response_payload", columnDefinition = "jsonb")
  var responsePayload: JsonNode? = null,
  @Column(name = "channel", length = 40)
  var channel: String? = "STAFF",
) : BaseEntity()

/** A care handoff between flows (F-G): OPD -> home care, tele -> OPD, day-care -> discharge. */
@Entity
@Table(name = "care_transition", schema = "dpdp")
class CareTransition(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "from_flow", nullable = false, length = 20)
  var fromFlow: String,
  @Column(name = "to_flow", nullable = false, length = 20)
  var toFlow: String,
  @Column(name = "reason", length = 400)
  var reason: String? = null,
) : BaseEntity()
