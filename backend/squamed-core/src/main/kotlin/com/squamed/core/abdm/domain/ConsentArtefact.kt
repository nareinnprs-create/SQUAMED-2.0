package com.squamed.core.abdm.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/**
 * H3.3: an ABDM consent artefact as the hospital holds it - what was asked, for which data types and
 * window, who asked, and the patient's decision. The gateway handshake is external; this row is the
 * record the hospital must be able to show.
 */
@Entity
@Table(name = "consent_artefact", schema = "abdm")
class ConsentArtefact(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "request_id", nullable = false, length = 80)
  var requestId: String,
  @Column(name = "requester", nullable = false, length = 160)
  var requester: String,
  @Column(name = "purpose", nullable = false, length = 40)
  var purpose: String,
  @Column(name = "hi_types", nullable = false, length = 200)
  var hiTypes: String,
  @Column(name = "date_from", nullable = false)
  var dateFrom: Instant,
  @Column(name = "date_to", nullable = false)
  var dateTo: Instant,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "decided_at")
  var decidedAt: Instant? = null,
  @Column(name = "expires_at")
  var expiresAt: Instant? = null,
  @Column(name = "decision_note", length = 400)
  var decisionNote: String? = null,
  // H3.3: the HIU that asked - the bundle is pushed there, not to a global endpoint.
  @Column(name = "requester_url", length = 400)
  var requesterUrl: String? = null,
  // V226: external consent artefact id returned by the gateway callback.
  @Column(name = "consent_artefact_id", length = 120)
  var consentArtefactId: String? = null,
) : BaseEntity()
