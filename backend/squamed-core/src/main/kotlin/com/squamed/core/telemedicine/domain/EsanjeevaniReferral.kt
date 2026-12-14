package com.squamed.core.telemedicine.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.util.UUID

/**
 * H3.5: a referral into eSanjeevani. The national gateway needs institutional onboarding; until then
 * the referral is a tracked record with a status a coordinator moves forward, not a black hole.
 */
@Entity
@Table(name = "esanjeevani_referral", schema = "telemedicine")
class EsanjeevaniReferral(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "consult_id")
  var consultId: UUID? = null,
  @Column(name = "specialty", nullable = false, length = 80)
  var specialty: String,
  @Column(name = "reason", nullable = false, length = 500)
  var reason: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CREATED",
  @Column(name = "external_ref", length = 120)
  var externalRef: String? = null,
  @Column(name = "referred_by")
  var referredBy: UUID? = null,
) : BaseEntity()
