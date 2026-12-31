package com.squamed.core.insurance.domain

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// G6/V272: scheme rate ceilings and state-wise variations (PM-JAY / CGHS / ESIC / state scheme).
@Entity
@Table(name = "scheme_rule", schema = "insurance")
class SchemeRule(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "scheme_code", nullable = false, length = 40)
  var schemeCode: String,
  @Column(name = "state_code", length = 4)
  var stateCode: String? = null,
  @Column(name = "package_code", length = 80)
  var packageCode: String? = null,
  @Column(name = "package_id")
  var packageId: UUID? = null,
  @Column(name = "rate_ceiling_qar", precision = 12, scale = 2)
  var rateCeilingInr: BigDecimal? = null,
  @Column(name = "effective_from")
  var effectiveFrom: LocalDate? = null,
  @Column(name = "effective_to")
  var effectiveTo: LocalDate? = null,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
  @Column(name = "co_pay_pct", nullable = false, precision = 5, scale = 2)
  var coPayPct: BigDecimal = BigDecimal.ZERO,
  @Column(name = "deductible_qar", nullable = false, precision = 12, scale = 2)
  var deductibleInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "sub_limit_qar", precision = 12, scale = 2)
  var subLimitInr: BigDecimal? = null,
  @Column(name = "room_rent_cap_qar", precision = 12, scale = 2)
  var roomRentCapInr: BigDecimal? = null,
) : BaseEntity()

// V272: government scheme portal submission log (sandbox fallback when env is not configured).
@Entity
@Table(name = "portal_submission", schema = "insurance")
class PortalSubmission(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "scheme_code", nullable = false, length = 40)
  var schemeCode: String,
  @Column(name = "state_code", length = 4)
  var stateCode: String? = null,
  @Column(name = "submission_type", nullable = false, length = 20)
  var submissionType: String,
  @Column(name = "preauth_id")
  var preauthId: UUID? = null,
  @Column(name = "claim_id")
  var claimId: UUID? = null,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String = "sandbox",
  @Column(name = "status", nullable = false, length = 30)
  var status: String,
  @Column(name = "portal_reference", length = 120)
  var portalReference: String? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "request_payload", columnDefinition = "jsonb")
  var requestPayload: JsonNode? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "response_payload", columnDefinition = "jsonb")
  var responsePayload: JsonNode? = null,
  @Column(name = "error_message", length = 400)
  var errorMessage: String? = null,
  @Column(name = "submitted_by")
  var submittedBy: UUID? = null,
  @Column(name = "submitted_at", nullable = false)
  var submittedAt: Instant = Instant.now(),
) : BaseEntity()
