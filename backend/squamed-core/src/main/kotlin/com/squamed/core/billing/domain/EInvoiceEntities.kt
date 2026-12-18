package com.squamed.core.billing.domain

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "e_invoice_submission", schema = "billing")
class EInvoiceSubmission(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "invoice_id", nullable = false)
  var invoiceId: UUID,
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String = "sandbox",
  @Column(name = "status", nullable = false, length = 30)
  var status: String,
  @Column(name = "irn", length = 80)
  var irn: String? = null,
  @Column(name = "ack_no", length = 80)
  var ackNo: String? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "request_payload", columnDefinition = "jsonb", nullable = false)
  var requestPayload: JsonNode,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "response_payload", columnDefinition = "jsonb")
  var responsePayload: JsonNode? = null,
  @Column(name = "error_message", length = 400)
  var errorMessage: String? = null,
  @Column(name = "submitted_at", nullable = false)
  var submittedAt: Instant = Instant.now(),
) : BaseEntity()
