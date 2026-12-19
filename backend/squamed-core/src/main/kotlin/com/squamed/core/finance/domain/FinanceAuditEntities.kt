package com.squamed.core.finance.domain

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

// V274: per-hospital accounting integration adapter config (Tally / Zoho / SAP live vs sandbox).
@Entity
@Table(name = "accounting_adapter_config", schema = "finance")
class AccountingAdapterConfig(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "provider", nullable = false, length = 20)
  var provider: String,
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String = "SANDBOX",
  @Column(name = "endpoint_url", length = 400)
  var endpointUrl: String? = null,
  @Column(name = "client_id", length = 200)
  var clientId: String? = null,
  @Column(name = "company_code", length = 80)
  var companyCode: String? = null,
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = true,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

// V274: statutory portal submission hooks/status (GST / TDS / E-WAY / IRP).
@Entity
@Table(name = "statutory_submission", schema = "finance")
class StatutorySubmission(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "submission_type", nullable = false, length = 20)
  var submissionType: String,
  @Column(name = "reference_type", length = 40)
  var referenceType: String? = null,
  @Column(name = "reference_id")
  var referenceId: UUID? = null,
  @Column(name = "period", length = 20)
  var period: String? = null,
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String = "SANDBOX",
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
