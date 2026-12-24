package com.squamed.core.cathlab.service

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.cathlab.api.CathCaseCreateDto
import com.squamed.core.cathlab.api.CathCaseReportDto
import com.squamed.core.cathlab.api.CathCaseStatusDto
import com.squamed.core.cathlab.api.CathCaseView
import com.squamed.core.cathlab.api.CathConsumableCreateDto
import com.squamed.core.cathlab.api.CathConsumableView
import com.squamed.core.cathlab.api.CathProtocolStepDto
import com.squamed.core.cathlab.api.CathProtocolView
import com.squamed.core.cathlab.api.CathSummaryView
import com.squamed.core.cathlab.api.ContrastConsentCreateDto
import com.squamed.core.cathlab.api.ContrastConsentSignDto
import com.squamed.core.cathlab.api.ContrastConsentView
import com.squamed.core.cathlab.domain.CathCase
import com.squamed.core.cathlab.domain.CathConsumableUse
import com.squamed.core.cathlab.domain.CathProtocol
import com.squamed.core.cathlab.domain.ContrastConsent
import com.squamed.core.cathlab.repository.CathCaseRepository
import com.squamed.core.cathlab.repository.CathConsumableUseRepository
import com.squamed.core.cathlab.repository.CathLabContrastConsentRepository
import com.squamed.core.cathlab.repository.CathProtocolRepository
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.pharmacy.service.BillingLinkService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.Year
import java.util.UUID

@Service
class CathLabService(
  private val protocolRepository: CathProtocolRepository,
  private val caseRepository: CathCaseRepository,
  private val consentRepository: CathLabContrastConsentRepository,
  private val consumableRepository: CathConsumableUseRepository,
  private val billingLinkService: BillingLinkService,
  private val eventPublisher: DomainEventPublisher,
  private val objectMapper: ObjectMapper,
) {
  @Transactional(readOnly = true)
  fun listProtocols(): List<CathProtocolView> = protocolRepository.findActive().map { toProtocolView(it) }

  @Transactional(readOnly = true)
  fun getProtocol(code: String): CathProtocolView = toProtocolView(findProtocol(code))

  @Transactional
  fun createCase(
    dto: CathCaseCreateDto,
    actorId: UUID,
    hospitalId: UUID,
  ): CathCaseView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("CATH_PATIENT_REQUIRED")
    val procedureName = dto.procedureName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CATH_PROCEDURE_REQUIRED")
    val priority =
      (
        dto.priority
          ?.trim()
          ?.uppercase()
          ?.ifEmpty { null }
      ) ?: "ROUTINE"
    if (priority !in PRIORITIES) throw IllegalArgumentException("CATH_INVALID_PRIORITY")
    val row =
      caseRepository.save(
        CathCase(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = dto.encounterId,
          caseNumber = nextCaseNumber(hospitalId),
          procedureCode = dto.procedureCode?.trim()?.ifEmpty { null },
          procedureName = procedureName,
          priority = priority,
          status = STATUS_SCHEDULED,
          scheduledAt = dto.scheduledAt,
          diagnosis = dto.diagnosis?.trim()?.ifEmpty { null },
          operatorName = dto.operatorName?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    publishEvent(
      eventType = "cathlab.case_created",
      entityType = "cath_case",
      entityId = row.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "caseId" to row.id,
          "caseNumber" to row.caseNumber,
          "patientId" to row.patientId,
          "priority" to row.priority,
          "procedureName" to row.procedureName,
          "location" to "CATH_LAB",
          "actorId" to actorId,
        ),
    )
    return CathCaseView.from(row)
  }

  @Transactional(readOnly = true)
  fun listCases(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<CathCaseView> {
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in STATUSES) throw IllegalArgumentException("CATH_INVALID_STATUS")
    return caseRepository.search(hospitalId, normalizedStatus, patientId).map { CathCaseView.from(it) }
  }

  @Transactional(readOnly = true)
  fun getCase(
    id: UUID,
    hospitalId: UUID?,
  ): CathCaseView = CathCaseView.from(findCase(id, hospitalId))

  @Transactional
  fun updateStatus(
    id: UUID,
    dto: CathCaseStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): CathCaseView {
    val row = findCase(id, hospitalId)
    val target =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("CATH_STATUS_REQUIRED")
    if (target !in STATUSES) throw IllegalArgumentException("CATH_INVALID_STATUS")
    val allowed =
      when (row.status) {
        STATUS_SCHEDULED -> setOf(STATUS_IN_PROGRESS, STATUS_CANCELLED)
        STATUS_IN_PROGRESS -> setOf(STATUS_COMPLETED, STATUS_CANCELLED)
        else -> emptySet()
      }
    if (target !in allowed) throw IllegalArgumentException("CATH_STATUS_TRANSITION_INVALID")
    val previous = row.status
    val now = Instant.now()
    when (target) {
      STATUS_IN_PROGRESS -> {
        row.startedAt = row.startedAt ?: now
      }

      STATUS_COMPLETED -> {
        row.startedAt = row.startedAt ?: now
        row.completedAt = now
      }
    }
    row.status = target
    row.updatedBy = actorId
    caseRepository.save(row)
    publishEvent(
      eventType = "cathlab.case_status_changed",
      entityType = "cath_case",
      entityId = row.id,
      hospitalId = row.hospitalId,
      payload =
        mapOf(
          "caseId" to row.id,
          "caseNumber" to row.caseNumber,
          "patientId" to row.patientId,
          "previousStatus" to previous,
          "status" to target,
          "location" to "CATH_LAB",
          "actorId" to actorId,
        ),
    )
    return CathCaseView.from(row)
  }

  @Transactional
  fun reportCase(
    id: UUID,
    dto: CathCaseReportDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): CathCaseView {
    val row = findCase(id, hospitalId)
    if (dto.findings != null) row.findings = dto.findings.trim().ifEmpty { null }
    if (dto.complication != null) row.complication = dto.complication.trim().ifEmpty { null }
    if (dto.notes != null) row.notes = dto.notes.trim().ifEmpty { null }
    row.updatedBy = actorId
    caseRepository.save(row)
    publishEvent(
      eventType = "cathlab.case_reported",
      entityType = "cath_case",
      entityId = row.id,
      hospitalId = row.hospitalId,
      payload =
        mapOf(
          "caseId" to row.id,
          "caseNumber" to row.caseNumber,
          "patientId" to row.patientId,
          "status" to row.status,
          "hasComplication" to !row.complication.isNullOrBlank(),
          "location" to "CATH_LAB",
          "actorId" to actorId,
        ),
    )
    return CathCaseView.from(row)
  }

  @Transactional(readOnly = true)
  fun listConsents(
    patientId: UUID?,
    caseId: UUID?,
    hospitalId: UUID?,
  ): List<ContrastConsentView> = consentRepository.search(hospitalId, patientId, caseId).map { ContrastConsentView.from(it) }

  @Transactional
  fun createConsent(
    dto: ContrastConsentCreateDto,
    actorId: UUID,
    hospitalId: UUID,
  ): ContrastConsentView {
    val linkedCase = dto.cathCaseId?.let { findCase(it, hospitalId) }
    val patientId = dto.patientId ?: linkedCase?.patientId ?: throw IllegalArgumentException("CATH_PATIENT_REQUIRED")
    if (linkedCase != null && dto.patientId != null && dto.patientId != linkedCase.patientId) {
      throw IllegalArgumentException("CATH_CONSENT_PATIENT_MISMATCH")
    }
    val status =
      (
        dto.consentStatus
          ?.trim()
          ?.uppercase()
          ?.ifEmpty { null }
      ) ?: CONSENT_PENDING
    if (status !in CONSENT_STATUSES) throw IllegalArgumentException("CATH_INVALID_CONSENT_STATUS")
    if (dto.egfr != null && dto.egfr < BigDecimal.ZERO) throw IllegalArgumentException("CATH_EGFR_INVALID")
    if (dto.contrastVolumeMl != null && dto.contrastVolumeMl < 0) throw IllegalArgumentException("CATH_CONTRAST_VOLUME_INVALID")
    val row =
      consentRepository.save(
        ContrastConsent(
          hospitalId = linkedCase?.hospitalId ?: hospitalId,
          cathCaseId = linkedCase?.id ?: dto.cathCaseId,
          patientId = patientId,
          consentStatus = status,
          consentedBy = dto.consentedBy?.trim()?.ifEmpty { null },
          witnessName = dto.witnessName?.trim()?.ifEmpty { null },
          egfr = dto.egfr,
          allergyHistory = dto.allergyHistory?.trim()?.ifEmpty { null },
          contrastType = dto.contrastType?.trim()?.ifEmpty { null },
          contrastVolumeMl = dto.contrastVolumeMl,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ContrastConsentView.from(row)
  }

  @Transactional
  fun signConsent(
    id: UUID,
    dto: ContrastConsentSignDto?,
    actorId: UUID,
    hospitalId: UUID?,
  ): ContrastConsentView {
    val row = findConsent(id, hospitalId)
    if (row.consentStatus == CONSENT_REFUSED) throw IllegalStateException("CATH_CONSENT_REFUSED")
    val now = Instant.now()
    row.consentStatus = CONSENT_SIGNED
    row.signedAt = row.signedAt ?: now
    dto
      ?.consentedBy
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.consentedBy = it }
    dto
      ?.witnessName
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.witnessName = it }
    row.updatedBy = actorId
    consentRepository.save(row)
    publishEvent(
      eventType = "cathlab.consent_signed",
      entityType = "contrast_consent",
      entityId = row.id,
      hospitalId = row.hospitalId,
      payload =
        mapOf(
          "consentId" to row.id,
          "caseId" to row.cathCaseId,
          "patientId" to row.patientId,
          "signedAt" to row.signedAt,
          "location" to "CATH_LAB",
          "actorId" to actorId,
        ),
    )
    return ContrastConsentView.from(row)
  }

  @Transactional(readOnly = true)
  fun listConsumables(
    caseId: UUID?,
    hospitalId: UUID?,
  ): List<CathConsumableView> = consumableRepository.search(hospitalId, caseId).map { CathConsumableView.from(it) }

  @Transactional
  fun addConsumable(
    dto: CathConsumableCreateDto,
    actorId: UUID,
    hospitalId: UUID,
  ): CathConsumableView {
    val caseId = dto.cathCaseId ?: throw IllegalArgumentException("CATH_CASE_REQUIRED")
    val cathCase = findCase(caseId, hospitalId)
    val itemName = dto.itemName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CATH_CONSUMABLE_NAME_REQUIRED")
    val quantity = dto.quantity ?: 1
    if (quantity <= 0) throw IllegalArgumentException("CATH_CONSUMABLE_QUANTITY_INVALID")
    val unitPrice = dto.unitPriceInr ?: BigDecimal.ZERO
    if (unitPrice < BigDecimal.ZERO) throw IllegalArgumentException("CATH_CONSUMABLE_PRICE_INVALID")
    val gstRate = dto.gstRate ?: BigDecimal.ZERO
    if (gstRate < BigDecimal.ZERO) throw IllegalArgumentException("CATH_CONSUMABLE_GST_INVALID")
    val row =
      consumableRepository.save(
        CathConsumableUse(
          hospitalId = cathCase.hospitalId,
          cathCaseId = caseId,
          itemCode = dto.itemCode?.trim()?.ifEmpty { null },
          itemName = itemName,
          batchNumber = dto.batchNumber?.trim()?.ifEmpty { null },
          serialNumber = dto.serialNumber?.trim()?.ifEmpty { null },
          quantity = quantity,
          unitPriceInr = unitPrice.setScale(2, RoundingMode.HALF_UP),
          gstRate = gstRate.setScale(2, RoundingMode.HALF_UP),
          usedAt = dto.usedAt ?: Instant.now(),
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return CathConsumableView.from(row)
  }

  @Transactional
  fun billConsumable(
    id: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): CathConsumableView {
    val row = consumableRepository.findById(id).orElseThrow { IllegalArgumentException("CATH_CONSUMABLE_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (row.billed) throw IllegalStateException("CATH_CONSUMABLE_ALREADY_BILLED")
    val cathCase = caseRepository.findById(row.cathCaseId).orElseThrow { IllegalArgumentException("CATH_CASE_NOT_FOUND") }
    requireSameHospital(hospitalId, cathCase.hospitalId)
    val consumableId = row.id ?: throw IllegalStateException("CATH_CONSUMABLE_ID_MISSING")
    val taxCategory =
      when {
        row.gstRate.compareTo(BigDecimal("12")) == 0 -> "GOODS_GST_12"
        row.gstRate.compareTo(BigDecimal("5")) == 0 -> "GOODS_GST_5"
        else -> "EXEMPT_SERVICE"
      }
    val result =
      billingLinkService.postCharge(
        hospitalId = cathCase.hospitalId,
        patientId = cathCase.patientId,
        visitId = null,
        encounterId = cathCase.encounterId,
        chargeCode = row.itemCode,
        chargeName = row.itemName,
        category = "CARDIOLOGY",
        quantity = row.quantity,
        unitPrice = row.unitPriceInr,
        taxCategory = taxCategory,
        hsnCode = "9018",
        referenceType = "cath_consumable",
        referenceId = consumableId,
        actorId = actorId,
        sourceEventId = consumableId,
      )
    row.billed = true
    row.chargeId = result.chargeId
    row.updatedBy = actorId
    consumableRepository.save(row)
    publishEvent(
      eventType = "cathlab.consumable_billed",
      entityType = "cath_consumable_use",
      entityId = consumableId,
      hospitalId = row.hospitalId,
      payload =
        mapOf(
          "consumableId" to consumableId,
          "caseId" to row.cathCaseId,
          "chargeId" to result.chargeId,
          "invoiceId" to result.invoiceId,
          "itemName" to row.itemName,
          "quantity" to row.quantity,
          "location" to "CATH_LAB",
          "actorId" to actorId,
        ),
    )
    return CathConsumableView.from(row)
  }

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): CathSummaryView {
    val cases = caseRepository.search(hospitalId, null, null)
    val consents = consentRepository.search(hospitalId, null, null)
    val unbilled = consumableRepository.search(hospitalId, null).filter { !it.billed }
    val unbilledValue =
      unbilled
        .fold(BigDecimal.ZERO) { acc, row -> acc.add(row.unitPriceInr.multiply(BigDecimal.valueOf(row.quantity.toLong()))) }
        .setScale(2, RoundingMode.HALF_UP)
    return CathSummaryView(
      totalCases = cases.size,
      byStatus = STATUSES.associateWith { status -> cases.count { it.status == status } },
      byPriority = PRIORITIES.associateWith { priority -> cases.count { it.priority == priority } },
      pendingConsents = consents.count { it.consentStatus == CONSENT_PENDING },
      unbilledConsumablesCount = unbilled.size,
      unbilledConsumablesValue = unbilledValue,
    )
  }

  private fun nextCaseNumber(hospitalId: UUID): String {
    val prefix = "CATH-${Year.now().value}-"
    val last = caseRepository.findTopByHospitalIdAndCaseNumberStartingWithOrderByCaseNumberDesc(hospitalId, prefix)
    val next = (last?.caseNumber?.removePrefix(prefix)?.toIntOrNull() ?: 0) + 1
    return prefix + String.format("%04d", next)
  }

  private fun findProtocol(code: String): CathProtocol {
    val normalized = code.trim().uppercase()
    val protocol =
      protocolRepository.findById(normalized).orElseThrow { IllegalArgumentException("CATH_PROTOCOL_NOT_FOUND") }
    if (!protocol.isActive) throw IllegalArgumentException("CATH_PROTOCOL_NOT_FOUND")
    return protocol
  }

  private fun findCase(
    id: UUID,
    hospitalId: UUID?,
  ): CathCase {
    val row = caseRepository.findById(id).orElseThrow { IllegalArgumentException("CATH_CASE_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    return row
  }

  private fun findConsent(
    id: UUID,
    hospitalId: UUID?,
  ): ContrastConsent {
    val row = consentRepository.findById(id).orElseThrow { IllegalArgumentException("CATH_CONSENT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    return row
  }

  private fun toProtocolView(protocol: CathProtocol): CathProtocolView =
    CathProtocolView.from(
      protocol,
      steps = parseList(protocol.steps, object : TypeReference<List<CathProtocolStepDto>>() {}),
      drugs = parseList(protocol.firstLineDrugs, object : TypeReference<List<String>>() {}),
    )

  private fun <T> parseList(
    node: JsonNode,
    type: TypeReference<List<T>>,
  ): List<T> = runCatching { objectMapper.convertValue<List<T>>(node, type) }.getOrDefault(emptyList())

  private fun publishEvent(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "cath-lab-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  companion object {
    val PRIORITIES = listOf("ROUTINE", "URGENT", "EMERGENCY", "STEMI")
    val STATUSES = listOf("SCHEDULED", "IN_PROGRESS", "COMPLETED", "CANCELLED")
    val CONSENT_STATUSES = listOf("PENDING", "SIGNED", "REFUSED")

    private const val STATUS_SCHEDULED = "SCHEDULED"
    private const val STATUS_IN_PROGRESS = "IN_PROGRESS"
    private const val STATUS_COMPLETED = "COMPLETED"
    private const val STATUS_CANCELLED = "CANCELLED"
    private const val CONSENT_PENDING = "PENDING"
    private const val CONSENT_SIGNED = "SIGNED"
    private const val CONSENT_REFUSED = "REFUSED"
  }
}
