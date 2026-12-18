package com.squamed.core.abdm.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/** ABHA link for a patient at a hospital; created by sandbox simulation or the live gateway. */
@Entity
@Table(name = "abha_link", schema = "abdm")
class AbhaLink(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "abha_number", length = 40)
  var abhaNumber: String? = null,
  @Column(name = "abha_address", length = 120)
  var abhaAddress: String? = null,
  @Column(name = "display_name", length = 200)
  var displayName: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "LINKED",
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String = "SANDBOX",
  @Column(name = "verified_at")
  var verifiedAt: Instant? = null,
) : BaseEntity()
