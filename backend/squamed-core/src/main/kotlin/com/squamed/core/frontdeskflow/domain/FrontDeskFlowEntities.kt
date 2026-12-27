package com.squamed.core.frontdeskflow.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "counter_session", schema = "frontdeskflow")
class FrontDeskFlowCounterSession(
  hospitalId: UUID,
  @Column(name = "counter_code", nullable = false, length = 40)
  var counterCode: String,
  @Column(name = "staff_id")
  var staffId: UUID? = null,
  @Column(name = "opened_at", nullable = false)
  var openedAt: Instant = Instant.now(),
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_search_log", schema = "frontdeskflow")
class FrontDeskFlowPatientSearchLog(
  hospitalId: UUID,
  @Column(name = "query_text", nullable = false, length = 200)
  var queryText: String,
  @Column(name = "query_type", nullable = false, length = 20)
  var queryType: String,
  @Column(name = "result_count", nullable = false)
  var resultCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SEARCHED",
  @Column(name = "searched_at", nullable = false)
  var searchedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "registration_draft", schema = "frontdeskflow")
class FrontDeskFlowRegistrationDraft(
  hospitalId: UUID,
  @Column(name = "full_name", nullable = false, length = 200)
  var fullName: String,
  @Column(name = "phone", length = 30)
  var phone: String? = null,
  @Column(name = "abha_address", length = 100)
  var abhaAddress: String? = null,
  @Column(name = "gender", length = 20)
  var gender: String? = null,
  @Column(name = "age_years")
  var ageYears: Int? = null,
  @Column(name = "address", columnDefinition = "text")
  var address: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "patient_id")
  var patientId: UUID? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "token_issue", schema = "frontdeskflow")
class FrontDeskFlowTokenIssue(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "department", nullable = false, length = 120)
  var department: String,
  @Column(name = "token_no", nullable = false, length = 40)
  var tokenNo: String,
  @Column(name = "counter_code", length = 40)
  var counterCode: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ISSUED",
  @Column(name = "issued_at", nullable = false)
  var issuedAt: Instant = Instant.now(),
  @Column(name = "called_at")
  var calledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "advance_collection", schema = "frontdeskflow")
class FrontDeskFlowAdvanceCollection(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "cash_inr", nullable = false, precision = 14, scale = 2)
  var cashInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "upi_inr", nullable = false, precision = 14, scale = 2)
  var upiInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "card_inr", nullable = false, precision = 14, scale = 2)
  var cardInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "receipt_ref", length = 120)
  var receiptRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COLLECTED",
  @Column(name = "collected_at", nullable = false)
  var collectedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "counter_print_job", schema = "frontdeskflow")
class FrontDeskFlowCounterPrintJob(
  hospitalId: UUID,
  @Column(name = "print_type", nullable = false, length = 30)
  var printType: String,
  @Column(name = "reference_ref", length = 120)
  var referenceRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "printed_at")
  var printedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
