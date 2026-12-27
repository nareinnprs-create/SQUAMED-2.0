package com.squamed.core.chargeengine.service

import com.squamed.core.chargeengine.api.ChargeEngineEventDto
import com.squamed.core.chargeengine.api.ChargeEngineEventRequest
import com.squamed.core.chargeengine.api.ChargeEngineEventTypeDto
import com.squamed.core.chargeengine.api.ChargeEngineEventTypeRequest
import com.squamed.core.chargeengine.api.ChargeEnginePostingDto
import com.squamed.core.chargeengine.api.ChargeEnginePostingRequest
import com.squamed.core.chargeengine.api.ChargeEngineReconciliationDto
import com.squamed.core.chargeengine.api.ChargeEngineReconciliationRequest
import com.squamed.core.chargeengine.api.ChargeEngineReversalDto
import com.squamed.core.chargeengine.api.ChargeEngineReversalRequest
import com.squamed.core.chargeengine.api.ChargeEngineRuleDto
import com.squamed.core.chargeengine.api.ChargeEngineRuleRequest
import com.squamed.core.chargeengine.api.ChargeEngineStatusRequest
import com.squamed.core.chargeengine.domain.ChargeEngineBillableEventType
import com.squamed.core.chargeengine.domain.ChargeEngineChargeEvent
import com.squamed.core.chargeengine.domain.ChargeEngineChargePosting
import com.squamed.core.chargeengine.domain.ChargeEngineChargeReconciliation
import com.squamed.core.chargeengine.domain.ChargeEngineChargeReversal
import com.squamed.core.chargeengine.domain.ChargeEngineChargeRule
import com.squamed.core.chargeengine.repository.ChargeEngineBillableEventTypeRepository
import com.squamed.core.chargeengine.repository.ChargeEngineChargeEventRepository
import com.squamed.core.chargeengine.repository.ChargeEngineChargePostingRepository
import com.squamed.core.chargeengine.repository.ChargeEngineChargeReconciliationRepository
import com.squamed.core.chargeengine.repository.ChargeEngineChargeReversalRepository
import com.squamed.core.chargeengine.repository.ChargeEngineChargeRuleRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class ChargeEngineService(
  private val eventTypeRepository: ChargeEngineBillableEventTypeRepository,
  private val eventRepository: ChargeEngineChargeEventRepository,
  private val postingRepository: ChargeEngineChargePostingRepository,
  private val reversalRepository: ChargeEngineChargeReversalRepository,
  private val ruleRepository: ChargeEngineChargeRuleRepository,
  private val reconciliationRepository: ChargeEngineChargeReconciliationRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val EVENT_TYPE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val EVENT_STATUSES = setOf("CAPTURED", "POSTED", "REVERSED")
    val POSTING_STATUSES = setOf("POSTED", "FAILED")
    val REVERSAL_STATUSES = setOf("POSTED", "FAILED")
    val RULE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val RECONCILIATION_STATUSES = setOf("OPEN", "RECONCILED", "VARIANCE")
  }

  // --- Event types ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun eventTypes(
    hospitalId: UUID,
    status: String?,
  ): List<ChargeEngineEventTypeDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in EVENT_TYPE_STATUSES) { "CHARGEENGINE_EVENT_TYPE_STATUS_INVALID" }
    return eventTypeRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ChargeEngineEventTypeDto.from(it) }
  }

  @Transactional
  fun createEventType(
    hospitalId: UUID,
    req: ChargeEngineEventTypeRequest,
  ): ChargeEngineEventTypeDto {
    val eventCode =
      req.eventCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(eventCode.isNotEmpty() && eventCode.length <= 60) { "CHARGEENGINE_EVENT_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "CHARGEENGINE_EVENT_TYPE_NAME_INVALID" }
    val defaultPrice = req.defaultPriceInr?.let { money(it, "CHARGEENGINE_DEFAULT_PRICE_INVALID") }
    val taxPct = (req.taxPct ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    require(taxPct >= BigDecimal.ZERO && taxPct <= BigDecimal("100")) { "CHARGEENGINE_TAX_PCT_INVALID" }
    require(
      eventTypeRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).none { it.eventCode == eventCode },
    ) { "CHARGEENGINE_EVENT_CODE_DUPLICATE" }
    val saved =
      eventTypeRepository.save(
        ChargeEngineBillableEventType(
          hospitalId = hospitalId,
          eventCode = eventCode,
          name = name,
          defaultPriceInr = defaultPrice,
          taxPct = taxPct,
          status = "ACTIVE",
        ),
      )
    return ChargeEngineEventTypeDto.from(saved)
  }

  @Transactional
  fun updateEventTypeStatus(
    id: UUID,
    hospitalId: UUID,
    req: ChargeEngineStatusRequest,
  ): ChargeEngineEventTypeDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in EVENT_TYPE_STATUSES) { "CHARGEENGINE_EVENT_TYPE_STATUS_INVALID" }
    val eventType =
      eventTypeRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CHARGEENGINE_EVENT_TYPE_NOT_FOUND")
    eventType.status = status
    return ChargeEngineEventTypeDto.from(eventTypeRepository.save(eventType))
  }

  // --- Charge events -------------------------------------------------------
  @Transactional(readOnly = true)
  fun events(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    eventCode: String?,
  ): List<ChargeEngineEventDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in EVENT_STATUSES) { "CHARGEENGINE_EVENT_STATUS_INVALID" }
    val code = eventCode?.trim()?.uppercase()?.ifEmpty { null }
    return eventRepository
      .findByHospitalIdOrderByCapturedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { code == null || it.eventCode == code }
      .map { ChargeEngineEventDto.from(it) }
  }

  @Transactional
  fun createEvent(
    hospitalId: UUID,
    req: ChargeEngineEventRequest,
  ): ChargeEngineEventDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("CHARGEENGINE_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val eventCode =
      req.eventCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(eventCode.isNotEmpty() && eventCode.length <= 60) { "CHARGEENGINE_EVENT_CODE_INVALID" }
    val quantity = (req.quantity ?: BigDecimal.ONE).setScale(2, RoundingMode.HALF_UP)
    require(quantity > BigDecimal.ZERO) { "CHARGEENGINE_QUANTITY_INVALID" }
    val unitPrice = money(req.unitPriceInr ?: throw IllegalArgumentException("CHARGEENGINE_UNIT_PRICE_REQUIRED"), "CHARGEENGINE_UNIT_PRICE_INVALID")
    val total = quantity.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP)
    val saved =
      eventRepository.save(
        ChargeEngineChargeEvent(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = req.encounterId,
          eventCode = eventCode,
          sourceRef =
            req.sourceRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          quantity = quantity,
          unitPriceInr = unitPrice,
          totalInr = total,
          status = "CAPTURED",
          capturedAt = Instant.now(),
        ),
      )
    return ChargeEngineEventDto.from(saved)
  }

  @Transactional
  fun updateEventStatus(
    id: UUID,
    hospitalId: UUID,
    req: ChargeEngineStatusRequest,
  ): ChargeEngineEventDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in EVENT_STATUSES) { "CHARGEENGINE_EVENT_STATUS_INVALID" }
    val event =
      eventRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CHARGEENGINE_EVENT_NOT_FOUND")
    val previous = event.status
    event.status = status
    val saved = eventRepository.save(event)
    if (status == "POSTED" && previous != "POSTED") publishChargePosted(saved)
    return ChargeEngineEventDto.from(saved)
  }

  private fun publishChargePosted(event: ChargeEngineChargeEvent) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "chargeengine.charge_posted",
        occurredAt = Instant.now(),
        source = "chargeengine",
        entityType = "charge_event",
        entityId = event.id,
        hospitalId = event.hospitalId,
        payload =
          mapOf(
            "chargeEventId" to event.id,
            "patientId" to event.patientId,
            "eventCode" to event.eventCode,
            "totalInr" to event.totalInr,
            "status" to event.status,
            "location" to "CHARGE_ENGINE",
          ),
      ),
    )
  }

  // --- Postings ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun postings(
    hospitalId: UUID,
    status: String?,
    chargeEventId: UUID?,
  ): List<ChargeEnginePostingDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in POSTING_STATUSES) { "CHARGEENGINE_POSTING_STATUS_INVALID" }
    return postingRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { chargeEventId == null || it.chargeEventId == chargeEventId }
      .filter { st == null || it.status == st }
      .map { ChargeEnginePostingDto.from(it) }
  }

  @Transactional
  fun createPosting(
    hospitalId: UUID,
    req: ChargeEnginePostingRequest,
  ): ChargeEnginePostingDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "POSTED"
    require(status in POSTING_STATUSES) { "CHARGEENGINE_POSTING_STATUS_INVALID" }
    val event =
      req.chargeEventId?.let { eventId ->
        eventRepository.findByIdAndHospitalId(eventId, hospitalId)
          ?: throw IllegalArgumentException("CHARGEENGINE_EVENT_NOT_FOUND")
      }
    val saved =
      postingRepository.save(
        ChargeEngineChargePosting(
          hospitalId = hospitalId,
          chargeEventId = req.chargeEventId,
          invoiceRef =
            req.invoiceRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = status,
          postedAt = if (status == "POSTED") Instant.now() else null,
        ),
      )
    if (status == "POSTED" && event != null) publishChargePosted(event)
    return ChargeEnginePostingDto.from(saved)
  }

  @Transactional
  fun updatePostingStatus(
    id: UUID,
    hospitalId: UUID,
    req: ChargeEngineStatusRequest,
  ): ChargeEnginePostingDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in POSTING_STATUSES) { "CHARGEENGINE_POSTING_STATUS_INVALID" }
    val posting =
      postingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CHARGEENGINE_POSTING_NOT_FOUND")
    posting.status = status
    posting.postedAt = if (status == "POSTED") posting.postedAt ?: Instant.now() else null
    return ChargeEnginePostingDto.from(postingRepository.save(posting))
  }

  // --- Reversals -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun reversals(
    hospitalId: UUID,
    status: String?,
    chargeEventId: UUID?,
  ): List<ChargeEngineReversalDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in REVERSAL_STATUSES) { "CHARGEENGINE_REVERSAL_STATUS_INVALID" }
    return reversalRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { chargeEventId == null || it.chargeEventId == chargeEventId }
      .filter { st == null || it.status == st }
      .map { ChargeEngineReversalDto.from(it) }
  }

  @Transactional
  fun createReversal(
    hospitalId: UUID,
    req: ChargeEngineReversalRequest,
  ): ChargeEngineReversalDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "POSTED"
    require(status in REVERSAL_STATUSES) { "CHARGEENGINE_REVERSAL_STATUS_INVALID" }
    val event =
      req.chargeEventId?.let { eventId ->
        eventRepository.findByIdAndHospitalId(eventId, hospitalId)
          ?: throw IllegalArgumentException("CHARGEENGINE_EVENT_NOT_FOUND")
      }
    val saved =
      reversalRepository.save(
        ChargeEngineChargeReversal(
          hospitalId = hospitalId,
          chargeEventId = req.chargeEventId,
          reason = req.reason?.trim()?.ifEmpty { null },
          status = status,
          reversedAt = if (status == "POSTED") Instant.now() else null,
        ),
      )
    if (status == "POSTED" && event != null) {
      event.status = "REVERSED"
      eventRepository.save(event)
    }
    return ChargeEngineReversalDto.from(saved)
  }

  @Transactional
  fun updateReversalStatus(
    id: UUID,
    hospitalId: UUID,
    req: ChargeEngineStatusRequest,
  ): ChargeEngineReversalDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in REVERSAL_STATUSES) { "CHARGEENGINE_REVERSAL_STATUS_INVALID" }
    val reversal =
      reversalRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CHARGEENGINE_REVERSAL_NOT_FOUND")
    reversal.status = status
    reversal.reversedAt = if (status == "POSTED") reversal.reversedAt ?: Instant.now() else null
    return ChargeEngineReversalDto.from(reversalRepository.save(reversal))
  }

  // --- Charge rules --------------------------------------------------------
  @Transactional(readOnly = true)
  fun chargeRules(
    hospitalId: UUID,
    status: String?,
    eventCode: String?,
  ): List<ChargeEngineRuleDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RULE_STATUSES) { "CHARGEENGINE_RULE_STATUS_INVALID" }
    val code = eventCode?.trim()?.uppercase()?.ifEmpty { null }
    return ruleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { code == null || it.eventCode == code }
      .map { ChargeEngineRuleDto.from(it) }
  }

  @Transactional
  fun createChargeRule(
    hospitalId: UUID,
    req: ChargeEngineRuleRequest,
  ): ChargeEngineRuleDto {
    val eventCode =
      req.eventCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(eventCode.isNotEmpty() && eventCode.length <= 60) { "CHARGEENGINE_EVENT_CODE_INVALID" }
    val price = money(req.priceInr ?: throw IllegalArgumentException("CHARGEENGINE_RULE_PRICE_REQUIRED"), "CHARGEENGINE_RULE_PRICE_INVALID")
    val saved =
      ruleRepository.save(
        ChargeEngineChargeRule(
          hospitalId = hospitalId,
          eventCode = eventCode,
          payerCode =
            req.payerCode
              ?.trim()
              ?.uppercase()
              ?.take(60)
              ?.ifEmpty { null },
          priceInr = price,
          status = "ACTIVE",
        ),
      )
    return ChargeEngineRuleDto.from(saved)
  }

  @Transactional
  fun updateChargeRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: ChargeEngineStatusRequest,
  ): ChargeEngineRuleDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RULE_STATUSES) { "CHARGEENGINE_RULE_STATUS_INVALID" }
    val rule =
      ruleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CHARGEENGINE_RULE_NOT_FOUND")
    rule.status = status
    return ChargeEngineRuleDto.from(ruleRepository.save(rule))
  }

  // --- Reconciliation ------------------------------------------------------
  @Transactional(readOnly = true)
  fun reconciliation(
    hospitalId: UUID,
    status: String?,
    businessDate: LocalDate?,
  ): List<ChargeEngineReconciliationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RECONCILIATION_STATUSES) { "CHARGEENGINE_RECONCILIATION_STATUS_INVALID" }
    return reconciliationRepository
      .findByHospitalIdOrderByBusinessDateDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { businessDate == null || it.businessDate == businessDate }
      .map { ChargeEngineReconciliationDto.from(it) }
  }

  @Transactional
  fun createReconciliation(
    hospitalId: UUID,
    req: ChargeEngineReconciliationRequest,
  ): ChargeEngineReconciliationDto {
    val businessDate = req.businessDate ?: throw IllegalArgumentException("CHARGEENGINE_BUSINESS_DATE_REQUIRED")
    val charges = money(req.totalChargesInr ?: BigDecimal.ZERO, "CHARGEENGINE_TOTAL_CHARGES_INVALID")
    val billed = money(req.totalBilledInr ?: BigDecimal.ZERO, "CHARGEENGINE_TOTAL_BILLED_INVALID")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "OPEN"
    require(status in RECONCILIATION_STATUSES) { "CHARGEENGINE_RECONCILIATION_STATUS_INVALID" }
    val variance = charges.subtract(billed).setScale(2, RoundingMode.HALF_UP)
    val saved =
      reconciliationRepository.save(
        ChargeEngineChargeReconciliation(
          hospitalId = hospitalId,
          businessDate = businessDate,
          totalChargesInr = charges,
          totalBilledInr = billed,
          varianceInr = variance,
          status = status,
          reconciledAt = if (status == "RECONCILED") Instant.now() else null,
        ),
      )
    if (status == "VARIANCE") publishReconciliationVariance(saved)
    return ChargeEngineReconciliationDto.from(saved)
  }

  @Transactional
  fun updateReconciliationStatus(
    id: UUID,
    hospitalId: UUID,
    req: ChargeEngineStatusRequest,
  ): ChargeEngineReconciliationDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RECONCILIATION_STATUSES) { "CHARGEENGINE_RECONCILIATION_STATUS_INVALID" }
    val rec =
      reconciliationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CHARGEENGINE_RECONCILIATION_NOT_FOUND")
    val previous = rec.status
    rec.status = status
    rec.reconciledAt = if (status == "RECONCILED") rec.reconciledAt ?: Instant.now() else null
    val saved = reconciliationRepository.save(rec)
    if (status == "VARIANCE" && previous != "VARIANCE") publishReconciliationVariance(saved)
    return ChargeEngineReconciliationDto.from(saved)
  }

  private fun publishReconciliationVariance(rec: ChargeEngineChargeReconciliation) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "chargeengine.reconciliation_variance",
        occurredAt = Instant.now(),
        source = "chargeengine",
        entityType = "charge_reconciliation",
        entityId = rec.id,
        hospitalId = rec.hospitalId,
        payload =
          mapOf(
            "reconciliationId" to rec.id,
            "businessDate" to rec.businessDate,
            "totalChargesInr" to rec.totalChargesInr,
            "totalBilledInr" to rec.totalBilledInr,
            "varianceInr" to rec.varianceInr,
            "status" to rec.status,
            "location" to "CHARGE_ENGINE",
          ),
      ),
    )
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val eventTypes = eventTypeRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val events = eventRepository.findByHospitalIdOrderByCapturedAtDesc(hospitalId)
    val postings = postingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val reversals = reversalRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val rules = ruleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val reconciliations = reconciliationRepository.findByHospitalIdOrderByBusinessDateDesc(hospitalId)
    return mapOf(
      "activeEventTypes" to eventTypes.count { it.status == "ACTIVE" },
      "capturedEvents" to events.count { it.status == "CAPTURED" },
      "postedEvents" to events.count { it.status == "POSTED" },
      "reversedEvents" to events.count { it.status == "REVERSED" },
      "postedPostings" to postings.count { it.status == "POSTED" },
      "failedPostings" to postings.count { it.status == "FAILED" },
      "postedReversals" to reversals.count { it.status == "POSTED" },
      "activeRules" to rules.count { it.status == "ACTIVE" },
      "openReconciliations" to reconciliations.count { it.status == "OPEN" },
      "varianceReconciliations" to reconciliations.count { it.status == "VARIANCE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("CHARGEENGINE_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "CHARGEENGINE_PATIENT_NOT_FOUND" }
    return patient
  }

  private fun money(
    value: BigDecimal,
    code: String,
  ): BigDecimal {
    require(value >= BigDecimal.ZERO) { code }
    return value.setScale(2, RoundingMode.HALF_UP)
  }
}
