package com.squamed.core.frontdeskflow.service

import com.squamed.core.common.domain.HospitalScopedEntity
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.frontdeskflow.api.FrontDeskFlowAdvanceDto
import com.squamed.core.frontdeskflow.api.FrontDeskFlowAdvanceRequest
import com.squamed.core.frontdeskflow.api.FrontDeskFlowPrintDto
import com.squamed.core.frontdeskflow.api.FrontDeskFlowPrintRequest
import com.squamed.core.frontdeskflow.api.FrontDeskFlowRegistrationDraftDto
import com.squamed.core.frontdeskflow.api.FrontDeskFlowRegistrationDraftRequest
import com.squamed.core.frontdeskflow.api.FrontDeskFlowRegistrationStatusRequest
import com.squamed.core.frontdeskflow.api.FrontDeskFlowSearchLogDto
import com.squamed.core.frontdeskflow.api.FrontDeskFlowSearchLogRequest
import com.squamed.core.frontdeskflow.api.FrontDeskFlowSessionDto
import com.squamed.core.frontdeskflow.api.FrontDeskFlowSessionRequest
import com.squamed.core.frontdeskflow.api.FrontDeskFlowStatusRequest
import com.squamed.core.frontdeskflow.api.FrontDeskFlowTokenDto
import com.squamed.core.frontdeskflow.api.FrontDeskFlowTokenRequest
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowAdvanceCollection
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowCounterPrintJob
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowCounterSession
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowPatientSearchLog
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowRegistrationDraft
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowTokenIssue
import com.squamed.core.frontdeskflow.repository.FrontDeskFlowAdvanceCollectionRepository
import com.squamed.core.frontdeskflow.repository.FrontDeskFlowCounterPrintJobRepository
import com.squamed.core.frontdeskflow.repository.FrontDeskFlowCounterSessionRepository
import com.squamed.core.frontdeskflow.repository.FrontDeskFlowPatientSearchLogRepository
import com.squamed.core.frontdeskflow.repository.FrontDeskFlowRegistrationDraftRepository
import com.squamed.core.frontdeskflow.repository.FrontDeskFlowTokenIssueRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class FrontDeskFlowService(
  private val sessionRepository: FrontDeskFlowCounterSessionRepository,
  private val searchLogRepository: FrontDeskFlowPatientSearchLogRepository,
  private val draftRepository: FrontDeskFlowRegistrationDraftRepository,
  private val tokenRepository: FrontDeskFlowTokenIssueRepository,
  private val advanceRepository: FrontDeskFlowAdvanceCollectionRepository,
  private val printRepository: FrontDeskFlowCounterPrintJobRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val SESSION_STATUSES = setOf("OPEN", "CLOSED")
    val QUERY_TYPES = setOf("PHONE", "ABHA", "NAME", "MRN", "AADHAAR")
    val DRAFT_STATUSES = setOf("DRAFT", "REGISTERED", "ABANDONED")
    val TOKEN_STATUSES = setOf("ISSUED", "CALLED", "COMPLETED", "CANCELLED")
    val ADVANCE_STATUSES = setOf("COLLECTED", "REFUNDED")
    val PRINT_TYPES = setOf("TOKEN", "REGISTRATION", "ADVANCE_RECEIPT", "PASS")
    val PRINT_STATUSES = setOf("QUEUED", "PRINTED", "FAILED")
  }

  // --- Sessions ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun sessions(
    hospitalId: UUID,
    status: String?,
  ): List<FrontDeskFlowSessionDto> {
    val st = normalize(status)
    if (st != null) require(st in SESSION_STATUSES) { "FRONTDESKFLOW_SESSION_STATUS_INVALID" }
    return sessionRepository
      .findByHospitalIdOrderByOpenedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FrontDeskFlowSessionDto.from(it) }
  }

  @Transactional
  fun createSession(
    hospitalId: UUID,
    req: FrontDeskFlowSessionRequest,
  ): FrontDeskFlowSessionDto {
    val counterCode = req.counterCode?.trim().orEmpty()
    require(counterCode.isNotEmpty() && counterCode.length <= 40) { "FRONTDESKFLOW_COUNTER_CODE_REQUIRED" }
    val saved =
      sessionRepository.save(
        FrontDeskFlowCounterSession(
          hospitalId = hospitalId,
          counterCode = counterCode,
          staffId = req.staffId,
        ),
      )
    return FrontDeskFlowSessionDto.from(saved)
  }

  @Transactional
  fun updateSessionStatus(
    id: UUID,
    hospitalId: UUID,
    req: FrontDeskFlowStatusRequest,
  ): FrontDeskFlowSessionDto {
    val status = requireStatus(req.status, SESSION_STATUSES, "FRONTDESKFLOW_SESSION_STATUS_INVALID")
    val session = sessionRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("FRONTDESKFLOW_SESSION_NOT_FOUND")
    session.status = status
    session.closedAt = if (status == "CLOSED") Instant.now() else null
    return FrontDeskFlowSessionDto.from(sessionRepository.save(session))
  }

  // --- Search log ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun searchLog(
    hospitalId: UUID,
    queryType: String?,
  ): List<FrontDeskFlowSearchLogDto> {
    val qt = normalize(queryType)
    if (qt != null) require(qt in QUERY_TYPES) { "FRONTDESKFLOW_QUERY_TYPE_INVALID" }
    return searchLogRepository
      .findByHospitalIdOrderBySearchedAtDesc(hospitalId)
      .filter { qt == null || it.queryType == qt }
      .map { FrontDeskFlowSearchLogDto.from(it) }
  }

  @Transactional
  fun createSearchLog(
    hospitalId: UUID,
    req: FrontDeskFlowSearchLogRequest,
  ): FrontDeskFlowSearchLogDto {
    val queryText = req.queryText?.trim().orEmpty()
    require(queryText.isNotEmpty() && queryText.length <= 200) { "FRONTDESKFLOW_QUERY_TEXT_REQUIRED" }
    val queryType = requireStatus(req.queryType, QUERY_TYPES, "FRONTDESKFLOW_QUERY_TYPE_INVALID")
    val resultCount = req.resultCount ?: 0
    require(resultCount >= 0) { "FRONTDESKFLOW_RESULT_COUNT_INVALID" }
    val saved =
      searchLogRepository.save(
        FrontDeskFlowPatientSearchLog(
          hospitalId = hospitalId,
          queryText = queryText,
          queryType = queryType,
          resultCount = resultCount,
          status = normalize(req.status) ?: "SEARCHED",
        ),
      )
    return FrontDeskFlowSearchLogDto.from(saved)
  }

  // --- Registration drafts -------------------------------------------------
  @Transactional(readOnly = true)
  fun registrationDrafts(
    hospitalId: UUID,
    status: String?,
  ): List<FrontDeskFlowRegistrationDraftDto> {
    val st = normalize(status)
    if (st != null) require(st in DRAFT_STATUSES) { "FRONTDESKFLOW_DRAFT_STATUS_INVALID" }
    return draftRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FrontDeskFlowRegistrationDraftDto.from(it) }
  }

  @Transactional
  fun createRegistrationDraft(
    hospitalId: UUID,
    req: FrontDeskFlowRegistrationDraftRequest,
  ): FrontDeskFlowRegistrationDraftDto {
    val fullName = req.fullName?.trim().orEmpty()
    require(fullName.isNotEmpty() && fullName.length <= 200) { "FRONTDESKFLOW_FULL_NAME_REQUIRED" }
    val ageYears = req.ageYears
    require(ageYears == null || ageYears in 0..150) { "FRONTDESKFLOW_AGE_INVALID" }
    val saved =
      draftRepository.save(
        FrontDeskFlowRegistrationDraft(
          hospitalId = hospitalId,
          fullName = fullName,
          phone =
            req.phone
              ?.trim()
              ?.take(30)
              ?.ifEmpty { null },
          abhaAddress =
            req.abhaAddress
              ?.trim()
              ?.take(100)
              ?.ifEmpty { null },
          gender =
            req.gender
              ?.trim()
              ?.take(20)
              ?.ifEmpty { null },
          ageYears = ageYears,
          address = req.address?.trim()?.ifEmpty { null },
        ),
      )
    return FrontDeskFlowRegistrationDraftDto.from(saved)
  }

  @Transactional
  fun updateRegistrationDraftStatus(
    id: UUID,
    hospitalId: UUID,
    req: FrontDeskFlowRegistrationStatusRequest,
  ): FrontDeskFlowRegistrationDraftDto {
    val status = requireStatus(req.status, DRAFT_STATUSES, "FRONTDESKFLOW_DRAFT_STATUS_INVALID")
    val draft = draftRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("FRONTDESKFLOW_DRAFT_NOT_FOUND")
    val patientId =
      if (status == "REGISTERED") {
        req.patientId
          ?: draft.patientId
          ?: throw IllegalArgumentException("FRONTDESKFLOW_PATIENT_REQUIRED")
      } else {
        req.patientId ?: draft.patientId
      }
    if (patientId != null) findPatient(hospitalId, patientId)
    draft.status = status
    draft.patientId = patientId
    val saved = draftRepository.save(draft)
    if (status == "REGISTERED") {
      publishEvent(
        saved,
        "frontdeskflow.patient_registered",
        "registration_draft",
        mapOf(
          "draftId" to saved.id,
          "patientId" to saved.patientId,
          "fullName" to saved.fullName,
          "status" to saved.status,
        ),
      )
    }
    return FrontDeskFlowRegistrationDraftDto.from(saved)
  }

  // --- Tokens --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun tokens(
    hospitalId: UUID,
    status: String?,
    department: String?,
  ): List<FrontDeskFlowTokenDto> {
    val st = normalize(status)
    if (st != null) require(st in TOKEN_STATUSES) { "FRONTDESKFLOW_TOKEN_STATUS_INVALID" }
    val dept = normalize(department)
    return tokenRepository
      .findByHospitalIdOrderByIssuedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { dept == null || it.department.equals(dept, ignoreCase = true) }
      .map { FrontDeskFlowTokenDto.from(it) }
  }

  @Transactional
  fun createToken(
    hospitalId: UUID,
    req: FrontDeskFlowTokenRequest,
  ): FrontDeskFlowTokenDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val department = req.department?.trim().orEmpty()
    require(department.isNotEmpty() && department.length <= 120) { "FRONTDESKFLOW_DEPARTMENT_REQUIRED" }
    val tokenNo = req.tokenNo?.trim().orEmpty()
    require(tokenNo.isNotEmpty() && tokenNo.length <= 40) { "FRONTDESKFLOW_TOKEN_NO_REQUIRED" }
    val saved =
      tokenRepository.save(
        FrontDeskFlowTokenIssue(
          hospitalId = hospitalId,
          patientId = req.patientId,
          department = department,
          tokenNo = tokenNo,
          counterCode =
            req.counterCode
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
        ),
      )
    return FrontDeskFlowTokenDto.from(saved)
  }

  @Transactional
  fun updateTokenStatus(
    id: UUID,
    hospitalId: UUID,
    req: FrontDeskFlowStatusRequest,
  ): FrontDeskFlowTokenDto {
    val status = requireStatus(req.status, TOKEN_STATUSES, "FRONTDESKFLOW_TOKEN_STATUS_INVALID")
    val token = tokenRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("FRONTDESKFLOW_TOKEN_NOT_FOUND")
    token.status = status
    if (status == "CALLED") token.calledAt = Instant.now()
    val saved = tokenRepository.save(token)
    if (status == "CALLED") {
      publishEvent(
        saved,
        "frontdeskflow.token_called",
        "token_issue",
        mapOf(
          "tokenId" to saved.id,
          "patientId" to saved.patientId,
          "department" to saved.department,
          "tokenNo" to saved.tokenNo,
          "counterCode" to saved.counterCode,
          "status" to saved.status,
        ),
      )
    }
    return FrontDeskFlowTokenDto.from(saved)
  }

  // --- Advances ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun advances(
    hospitalId: UUID,
    status: String?,
  ): List<FrontDeskFlowAdvanceDto> {
    val st = normalize(status)
    if (st != null) require(st in ADVANCE_STATUSES) { "FRONTDESKFLOW_ADVANCE_STATUS_INVALID" }
    return advanceRepository
      .findByHospitalIdOrderByCollectedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FrontDeskFlowAdvanceDto.from(it) }
  }

  @Transactional
  fun createAdvance(
    hospitalId: UUID,
    req: FrontDeskFlowAdvanceRequest,
  ): FrontDeskFlowAdvanceDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val amount = req.amountInr ?: throw IllegalArgumentException("FRONTDESKFLOW_AMOUNT_REQUIRED")
    require(amount >= BigDecimal.ZERO) { "FRONTDESKFLOW_AMOUNT_INVALID" }
    val cash = req.cashInr ?: BigDecimal.ZERO
    val upi = req.upiInr ?: BigDecimal.ZERO
    val card = req.cardInr ?: BigDecimal.ZERO
    require(cash >= BigDecimal.ZERO && upi >= BigDecimal.ZERO && card >= BigDecimal.ZERO) { "FRONTDESKFLOW_AMOUNT_INVALID" }
    require(cash + upi + card == amount) { "FRONTDESKFLOW_TENDER_MISMATCH" }
    val saved =
      advanceRepository.save(
        FrontDeskFlowAdvanceCollection(
          hospitalId = hospitalId,
          patientId = req.patientId,
          amountInr = amount,
          cashInr = cash,
          upiInr = upi,
          cardInr = card,
          receiptRef =
            req.receiptRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
        ),
      )
    publishEvent(
      saved,
      "frontdeskflow.advance_collected",
      "advance_collection",
      mapOf(
        "advanceId" to saved.id,
        "patientId" to saved.patientId,
        "amountInr" to saved.amountInr,
        "receiptRef" to saved.receiptRef,
        "status" to saved.status,
      ),
    )
    return FrontDeskFlowAdvanceDto.from(saved)
  }

  @Transactional
  fun updateAdvanceStatus(
    id: UUID,
    hospitalId: UUID,
    req: FrontDeskFlowStatusRequest,
  ): FrontDeskFlowAdvanceDto {
    val status = requireStatus(req.status, ADVANCE_STATUSES, "FRONTDESKFLOW_ADVANCE_STATUS_INVALID")
    val advance = advanceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("FRONTDESKFLOW_ADVANCE_NOT_FOUND")
    advance.status = status
    return FrontDeskFlowAdvanceDto.from(advanceRepository.save(advance))
  }

  // --- Prints --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun prints(
    hospitalId: UUID,
    status: String?,
  ): List<FrontDeskFlowPrintDto> {
    val st = normalize(status)
    if (st != null) require(st in PRINT_STATUSES) { "FRONTDESKFLOW_PRINT_STATUS_INVALID" }
    return printRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FrontDeskFlowPrintDto.from(it) }
  }

  @Transactional
  fun createPrint(
    hospitalId: UUID,
    req: FrontDeskFlowPrintRequest,
  ): FrontDeskFlowPrintDto {
    val printType = requireStatus(req.printType, PRINT_TYPES, "FRONTDESKFLOW_PRINT_TYPE_INVALID")
    val saved =
      printRepository.save(
        FrontDeskFlowCounterPrintJob(
          hospitalId = hospitalId,
          printType = printType,
          referenceRef =
            req.referenceRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
        ),
      )
    return FrontDeskFlowPrintDto.from(saved)
  }

  @Transactional
  fun updatePrintStatus(
    id: UUID,
    hospitalId: UUID,
    req: FrontDeskFlowStatusRequest,
  ): FrontDeskFlowPrintDto {
    val status = requireStatus(req.status, PRINT_STATUSES, "FRONTDESKFLOW_PRINT_STATUS_INVALID")
    val job = printRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("FRONTDESKFLOW_PRINT_NOT_FOUND")
    job.status = status
    job.printedAt = if (status == "PRINTED") Instant.now() else null
    return FrontDeskFlowPrintDto.from(printRepository.save(job))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val sessions = sessionRepository.findByHospitalIdOrderByOpenedAtDesc(hospitalId)
    val drafts = draftRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val tokens = tokenRepository.findByHospitalIdOrderByIssuedAtDesc(hospitalId)
    val advances = advanceRepository.findByHospitalIdOrderByCollectedAtDesc(hospitalId)
    val prints = printRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "openSessions" to sessions.count { it.status == "OPEN" },
      "searchLogs" to searchLogRepository.findByHospitalIdOrderBySearchedAtDesc(hospitalId).size,
      "draftRegistrations" to drafts.count { it.status == "DRAFT" },
      "activeTokens" to tokens.count { it.status == "ISSUED" || it.status == "CALLED" },
      "collectedAdvances" to advances.count { it.status == "COLLECTED" },
      "queuedPrints" to prints.count { it.status == "QUEUED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun requireStatus(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String {
    val normalized = normalize(value) ?: throw IllegalArgumentException(code)
    require(normalized in allowed) { code }
    return normalized
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("FRONTDESKFLOW_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "FRONTDESKFLOW_PATIENT_NOT_FOUND" }
  }

  private fun publishEvent(
    entity: HospitalScopedEntity,
    eventType: String,
    entityType: String,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "frontdeskflow",
        entityType = entityType,
        entityId = entity.id,
        hospitalId = entity.hospitalId,
        payload = payload + ("location" to "FRONT_DESK"),
      ),
    )
  }
}
