package com.squamed.core.abdm.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/** ABDM facility onboarding / HFR registration record. */
@Entity
@Table(name = "facility_onboarding", schema = "abdm")
class AbdmFacilityOnboarding(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "facility_name", nullable = false, length = 200)
  var facilityName: String,
  @Column(name = "hfr_facility_id", length = 120)
  var hfrFacilityId: String? = null,
  @Column(name = "hip_id", length = 120)
  var hipId: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String = "SANDBOX",
  @Column(name = "registration_no", length = 120)
  var registrationNo: String? = null,
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
  @Column(name = "verified_at")
  var verifiedAt: Instant? = null,
  @Column(name = "response_detail", columnDefinition = "text")
  var responseDetail: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

/** Linked ABDM care context (visit / encounter) for a patient's ABHA. */
@Entity
@Table(name = "care_context_link", schema = "abdm")
class AbdmCareContextLink(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "abha_link_id")
  var abhaLinkId: UUID? = null,
  @Column(name = "care_context_id", nullable = false, length = 120)
  var careContextId: String,
  @Column(name = "display", nullable = false, length = 200)
  var display: String,
  @Column(name = "link_type", nullable = false, length = 30)
  var linkType: String = "OPD",
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String = "SANDBOX",
  @Column(name = "linked_at")
  var linkedAt: Instant? = null,
  @Column(name = "last_synced_at")
  var lastSyncedAt: Instant? = null,
  @Column(name = "detail", length = 600)
  var detail: String? = null,
) : BaseEntity()

/** Consent exchange connector audit trail (HIU request, HIP decision, callback, data transfer). */
@Entity
@Table(name = "consent_exchange", schema = "abdm")
class AbdmConsentExchange(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "artefact_id")
  var artefactId: UUID? = null,
  @Column(name = "direction", nullable = false, length = 30)
  var direction: String,
  @Column(name = "action", nullable = false, length = 40)
  var action: String,
  @Column(name = "target_url", length = 500)
  var targetUrl: String? = null,
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String = "SANDBOX",
  @Column(name = "status", nullable = false, length = 30)
  var status: String = "PENDING",
  @Column(name = "http_status")
  var httpStatus: Int? = null,
  @Column(name = "request_payload", columnDefinition = "text")
  var requestPayload: String? = null,
  @Column(name = "response_detail", columnDefinition = "text")
  var responseDetail: String? = null,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : BaseEntity()
