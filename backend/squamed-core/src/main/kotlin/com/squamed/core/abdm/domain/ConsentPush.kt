package com.squamed.core.abdm.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.util.UUID

/** What the HIU answered when a consented bundle was pushed to it. */
@Entity
@Table(name = "push_log", schema = "abdm")
class ConsentPush(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "consent_id", nullable = false)
  var consentId: UUID,
  @Column(name = "target_url", nullable = false, length = 400)
  var targetUrl: String,
  @Column(name = "http_status")
  var httpStatus: Int? = null,
  @Column(name = "ok", nullable = false)
  var ok: Boolean = false,
  @Column(name = "detail", length = 500)
  var detail: String? = null,
) : BaseEntity()
