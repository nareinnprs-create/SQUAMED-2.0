package com.squamed.core.pharmacycounter.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.pharmacycounter.api.PharmacyCounterBillDto
import com.squamed.core.pharmacycounter.api.PharmacyCounterBillRequest
import com.squamed.core.pharmacycounter.api.PharmacyCounterFefoDto
import com.squamed.core.pharmacycounter.api.PharmacyCounterFefoRequest
import com.squamed.core.pharmacycounter.api.PharmacyCounterItemDto
import com.squamed.core.pharmacycounter.api.PharmacyCounterItemRequest
import com.squamed.core.pharmacycounter.api.PharmacyCounterLabelDto
import com.squamed.core.pharmacycounter.api.PharmacyCounterLabelRequest
import com.squamed.core.pharmacycounter.api.PharmacyCounterNdpsDto
import com.squamed.core.pharmacycounter.api.PharmacyCounterNdpsRequest
import com.squamed.core.pharmacycounter.api.PharmacyCounterQueueDto
import com.squamed.core.pharmacycounter.api.PharmacyCounterQueueRequest
import com.squamed.core.pharmacycounter.api.PharmacyCounterStatusRequest
import com.squamed.core.pharmacycounter.api.PharmacyCounterSubstitutionDto
import com.squamed.core.pharmacycounter.api.PharmacyCounterSubstitutionRequest
import com.squamed.core.pharmacycounter.api.PharmacyCounterWardIndentDto
import com.squamed.core.pharmacycounter.api.PharmacyCounterWardIndentRequest
import com.squamed.core.pharmacycounter.domain.PharmacyCounterBillLink
import com.squamed.core.pharmacycounter.domain.PharmacyCounterDispenseItem
import com.squamed.core.pharmacycounter.domain.PharmacyCounterFefoAllocation
import com.squamed.core.pharmacycounter.domain.PharmacyCounterLabelPrintJob
import com.squamed.core.pharmacycounter.domain.PharmacyCounterNdpsLog
import com.squamed.core.pharmacycounter.domain.PharmacyCounterQueueItem
import com.squamed.core.pharmacycounter.domain.PharmacyCounterSubstitutionPrompt
import com.squamed.core.pharmacycounter.domain.PharmacyCounterWardIndent
import com.squamed.core.pharmacycounter.repository.PharmacyCounterBillLinkRepository
import com.squamed.core.pharmacycounter.repository.PharmacyCounterDispenseItemRepository
import com.squamed.core.pharmacycounter.repository.PharmacyCounterFefoAllocationRepository
import com.squamed.core.pharmacycounter.repository.PharmacyCounterLabelPrintJobRepository
import com.squamed.core.pharmacycounter.repository.PharmacyCounterNdpsLogRepository
import com.squamed.core.pharmacycounter.repository.PharmacyCounterQueueItemRepository
import com.squamed.core.pharmacycounter.repository.PharmacyCounterSubstitutionPromptRepository
import com.squamed.core.pharmacycounter.repository.PharmacyCounterWardIndentRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class PharmacyCounterService(
  private val queueRepository: PharmacyCounterQueueItemRepository,
  private val itemRepository: PharmacyCounterDispenseItemRepository,
  private val fefoRepository: PharmacyCounterFefoAllocationRepository,
  private val substitutionRepository: PharmacyCounterSubstitutionPromptRepository,
  private val labelRepository: PharmacyCounterLabelPrintJobRepository,
  private val billRepository: PharmacyCounterBillLinkRepository,
  private val wardIndentRepository: PharmacyCounterWardIndentRepository,
  private val ndpsRepository: PharmacyCounterNdpsLogRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val QUEUE_STATUSES = setOf("WAITING", "CALLED", "DISPENSING", "COMPLETED")
    val PRIORITIES = setOf("LOW", "NORMAL", "HIGH", "URGENT")
    val ITEM_STATUSES = setOf("PENDING", "DISPENSED", "OUT_OF_STOCK")
    val FEFO_STATUSES = setOf("ALLOCATED", "CONSUMED")
    val SUBSTITUTION_STATUSES = setOf("SUGGESTED", "ACCEPTED", "REJECTED")
    val LABEL_STATUSES = setOf("QUEUED", "PRINTED", "FAILED")
    val BILL_STATUSES = setOf("PENDING", "BILLED", "FAILED")
    val WARD_INDENT_STATUSES = setOf("REQUESTED", "FULFILLED", "CANCELLED")
    val NDPS_STATUSES = setOf("RECORDED", "VERIFIED")
  }

  // --- Queue ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun queue(
    hospitalId: UUID,
    status: String?,
  ): List<PharmacyCounterQueueDto> {
    val st = normalize(status)
    if (st != null) require(st in QUEUE_STATUSES) { "PHARMACYCOUNTER_QUEUE_STATUS_INVALID" }
    return queueRepository
      .findByHospitalIdOrderByQueuedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { PharmacyCounterQueueDto.from(it) }
  }

  @Transactional
  fun createQueue(
    hospitalId: UUID,
    req: PharmacyCounterQueueRequest,
  ): PharmacyCounterQueueDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val priority = normalize(req.priority) ?: "NORMAL"
    require(priority in PRIORITIES) { "PHARMACYCOUNTER_PRIORITY_INVALID" }
    val saved =
      queueRepository.save(
        PharmacyCounterQueueItem(
          hospitalId = hospitalId,
          patientId = req.patientId,
          prescriptionRef =
            req.prescriptionRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          priority = priority,
        ),
      )
    return PharmacyCounterQueueDto.from(saved)
  }

  @Transactional
  fun updateQueueStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyCounterStatusRequest,
  ): PharmacyCounterQueueDto {
    val status = requireStatus(req.status, QUEUE_STATUSES, "PHARMACYCOUNTER_QUEUE_STATUS_INVALID")
    val item = queueRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PHARMACYCOUNTER_QUEUE_NOT_FOUND")
    item.status = status
    if (status == "CALLED" && item.calledAt == null) item.calledAt = Instant.now()
    return PharmacyCounterQueueDto.from(queueRepository.save(item))
  }

  // --- Items ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun items(
    hospitalId: UUID,
    status: String?,
    queueId: UUID?,
    barcode: String?,
  ): List<PharmacyCounterItemDto> {
    val st = normalize(status)
    if (st != null) require(st in ITEM_STATUSES) { "PHARMACYCOUNTER_ITEM_STATUS_INVALID" }
    val code = barcode?.trim()?.ifEmpty { null }
    return itemRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { queueId == null || it.queueId == queueId }
      .filter { code == null || it.barcode == code }
      .map { PharmacyCounterItemDto.from(it) }
  }

  @Transactional
  fun createItem(
    hospitalId: UUID,
    req: PharmacyCounterItemRequest,
  ): PharmacyCounterItemDto {
    val queueId = req.queueId
    if (queueId != null) {
      queueRepository.findByIdAndHospitalId(queueId, hospitalId) ?: throw IllegalArgumentException("PHARMACYCOUNTER_QUEUE_NOT_FOUND")
    }
    req.patientId?.let { findPatient(hospitalId, it) }
    val drugName = req.drugName?.trim().orEmpty()
    require(drugName.isNotEmpty() && drugName.length <= 200) { "PHARMACYCOUNTER_DRUG_NAME_INVALID" }
    val quantity = req.quantity ?: throw IllegalArgumentException("PHARMACYCOUNTER_QUANTITY_REQUIRED")
    require(quantity > BigDecimal.ZERO) { "PHARMACYCOUNTER_QUANTITY_INVALID" }
    val saved =
      itemRepository.save(
        PharmacyCounterDispenseItem(
          hospitalId = hospitalId,
          queueId = queueId,
          patientId = req.patientId,
          drugName = drugName,
          dose =
            req.dose
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          quantity = quantity,
          batchNo =
            req.batchNo
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          expiryDate = req.expiryDate,
          barcode =
            req.barcode
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
        ),
      )
    return PharmacyCounterItemDto.from(saved)
  }

  @Transactional
  fun updateItemStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyCounterStatusRequest,
  ): PharmacyCounterItemDto {
    val status = requireStatus(req.status, ITEM_STATUSES, "PHARMACYCOUNTER_ITEM_STATUS_INVALID")
    val item = itemRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PHARMACYCOUNTER_ITEM_NOT_FOUND")
    item.status = status
    return PharmacyCounterItemDto.from(itemRepository.save(item))
  }

  // --- FEFO ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun fefo(
    hospitalId: UUID,
    status: String?,
    dispenseItemId: UUID?,
  ): List<PharmacyCounterFefoDto> {
    val st = normalize(status)
    if (st != null) require(st in FEFO_STATUSES) { "PHARMACYCOUNTER_FEFO_STATUS_INVALID" }
    return fefoRepository
      .findByHospitalIdOrderByExpiryDateAsc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { dispenseItemId == null || it.dispenseItemId == dispenseItemId }
      .map { PharmacyCounterFefoDto.from(it) }
  }

  @Transactional
  fun createFefo(
    hospitalId: UUID,
    req: PharmacyCounterFefoRequest,
  ): PharmacyCounterFefoDto {
    val itemId = req.dispenseItemId
    if (itemId != null) {
      itemRepository.findByIdAndHospitalId(itemId, hospitalId) ?: throw IllegalArgumentException("PHARMACYCOUNTER_ITEM_NOT_FOUND")
    }
    val batchNo = req.batchNo?.trim().orEmpty()
    require(batchNo.isNotEmpty() && batchNo.length <= 80) { "PHARMACYCOUNTER_BATCH_INVALID" }
    val expiryDate = req.expiryDate ?: throw IllegalArgumentException("PHARMACYCOUNTER_EXPIRY_REQUIRED")
    val quantity = req.quantity ?: throw IllegalArgumentException("PHARMACYCOUNTER_QUANTITY_REQUIRED")
    require(quantity > BigDecimal.ZERO) { "PHARMACYCOUNTER_QUANTITY_INVALID" }
    val saved =
      fefoRepository.save(
        PharmacyCounterFefoAllocation(
          hospitalId = hospitalId,
          dispenseItemId = itemId,
          batchNo = batchNo,
          expiryDate = expiryDate,
          quantity = quantity,
        ),
      )
    return PharmacyCounterFefoDto.from(saved)
  }

  @Transactional
  fun updateFefoStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyCounterStatusRequest,
  ): PharmacyCounterFefoDto {
    val status = requireStatus(req.status, FEFO_STATUSES, "PHARMACYCOUNTER_FEFO_STATUS_INVALID")
    val allocation = fefoRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PHARMACYCOUNTER_FEFO_NOT_FOUND")
    allocation.status = status
    return PharmacyCounterFefoDto.from(fefoRepository.save(allocation))
  }

  // --- Substitutions -------------------------------------------------------
  @Transactional(readOnly = true)
  fun substitutions(
    hospitalId: UUID,
    status: String?,
    dispenseItemId: UUID?,
  ): List<PharmacyCounterSubstitutionDto> {
    val st = normalize(status)
    if (st != null) require(st in SUBSTITUTION_STATUSES) { "PHARMACYCOUNTER_SUBSTITUTION_STATUS_INVALID" }
    return substitutionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { dispenseItemId == null || it.dispenseItemId == dispenseItemId }
      .map { PharmacyCounterSubstitutionDto.from(it) }
  }

  @Transactional
  fun createSubstitution(
    hospitalId: UUID,
    req: PharmacyCounterSubstitutionRequest,
  ): PharmacyCounterSubstitutionDto {
    val itemId = req.dispenseItemId
    if (itemId != null) {
      itemRepository.findByIdAndHospitalId(itemId, hospitalId) ?: throw IllegalArgumentException("PHARMACYCOUNTER_ITEM_NOT_FOUND")
    }
    val original = req.originalDrug?.trim().orEmpty()
    require(original.isNotEmpty() && original.length <= 200) { "PHARMACYCOUNTER_ORIGINAL_DRUG_INVALID" }
    val generic = req.genericDrug?.trim().orEmpty()
    require(generic.isNotEmpty() && generic.length <= 200) { "PHARMACYCOUNTER_GENERIC_DRUG_INVALID" }
    val saved =
      substitutionRepository.save(
        PharmacyCounterSubstitutionPrompt(
          hospitalId = hospitalId,
          dispenseItemId = itemId,
          originalDrug = original,
          genericDrug = generic,
        ),
      )
    return PharmacyCounterSubstitutionDto.from(saved)
  }

  @Transactional
  fun updateSubstitutionStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyCounterStatusRequest,
  ): PharmacyCounterSubstitutionDto {
    val status = requireStatus(req.status, SUBSTITUTION_STATUSES, "PHARMACYCOUNTER_SUBSTITUTION_STATUS_INVALID")
    val prompt = substitutionRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PHARMACYCOUNTER_SUBSTITUTION_NOT_FOUND")
    val wasAccepted = prompt.status == "ACCEPTED"
    prompt.status = status
    if (status == "ACCEPTED") {
      prompt.acceptedBy = req.acceptedBy ?: prompt.acceptedBy
      prompt.acceptedAt = req.acceptedAt ?: prompt.acceptedAt ?: Instant.now()
    } else {
      prompt.acceptedBy = null
      prompt.acceptedAt = null
    }
    val saved = substitutionRepository.save(prompt)
    if (status == "ACCEPTED" && !wasAccepted) publishSubstitutionAccepted(saved)
    return PharmacyCounterSubstitutionDto.from(saved)
  }

  private fun publishSubstitutionAccepted(prompt: PharmacyCounterSubstitutionPrompt) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "pharmacycounter.substitution_accepted",
        occurredAt = Instant.now(),
        source = "pharmacycounter",
        entityType = "substitution_prompt",
        entityId = prompt.id,
        hospitalId = prompt.hospitalId,
        payload =
          mapOf(
            "substitutionId" to prompt.id,
            "dispenseItemId" to prompt.dispenseItemId,
            "originalDrug" to prompt.originalDrug,
            "genericDrug" to prompt.genericDrug,
            "acceptedBy" to prompt.acceptedBy,
            "status" to prompt.status,
            "location" to "PHARMACY_COUNTER",
          ),
      ),
    )
  }

  // --- Labels --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun labels(
    hospitalId: UUID,
    status: String?,
    queueId: UUID?,
  ): List<PharmacyCounterLabelDto> {
    val st = normalize(status)
    if (st != null) require(st in LABEL_STATUSES) { "PHARMACYCOUNTER_LABEL_STATUS_INVALID" }
    return labelRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { queueId == null || it.queueId == queueId }
      .map { PharmacyCounterLabelDto.from(it) }
  }

  @Transactional
  fun createLabel(
    hospitalId: UUID,
    req: PharmacyCounterLabelRequest,
  ): PharmacyCounterLabelDto {
    val queueId = req.queueId
    if (queueId != null) {
      queueRepository.findByIdAndHospitalId(queueId, hospitalId) ?: throw IllegalArgumentException("PHARMACYCOUNTER_QUEUE_NOT_FOUND")
    }
    req.patientId?.let { findPatient(hospitalId, it) }
    val saved =
      labelRepository.save(
        PharmacyCounterLabelPrintJob(
          hospitalId = hospitalId,
          queueId = queueId,
          patientId = req.patientId,
          labelText =
            req.labelText
              ?.trim()
              ?.take(2000)
              ?.ifEmpty { null },
        ),
      )
    return PharmacyCounterLabelDto.from(saved)
  }

  @Transactional
  fun updateLabelStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyCounterStatusRequest,
  ): PharmacyCounterLabelDto {
    val status = requireStatus(req.status, LABEL_STATUSES, "PHARMACYCOUNTER_LABEL_STATUS_INVALID")
    val job = labelRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PHARMACYCOUNTER_LABEL_NOT_FOUND")
    job.status = status
    if (status == "PRINTED") job.printedAt = req.printedAt ?: job.printedAt ?: Instant.now()
    return PharmacyCounterLabelDto.from(labelRepository.save(job))
  }

  // --- Bills ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun bills(
    hospitalId: UUID,
    status: String?,
    queueId: UUID?,
  ): List<PharmacyCounterBillDto> {
    val st = normalize(status)
    if (st != null) require(st in BILL_STATUSES) { "PHARMACYCOUNTER_BILL_STATUS_INVALID" }
    return billRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { queueId == null || it.queueId == queueId }
      .map { PharmacyCounterBillDto.from(it) }
  }

  @Transactional
  fun createBill(
    hospitalId: UUID,
    req: PharmacyCounterBillRequest,
  ): PharmacyCounterBillDto {
    val queueId = req.queueId
    if (queueId != null) {
      queueRepository.findByIdAndHospitalId(queueId, hospitalId) ?: throw IllegalArgumentException("PHARMACYCOUNTER_QUEUE_NOT_FOUND")
    }
    req.patientId?.let { findPatient(hospitalId, it) }
    val amount = req.amountInr ?: throw IllegalArgumentException("PHARMACYCOUNTER_AMOUNT_REQUIRED")
    require(amount >= BigDecimal.ZERO) { "PHARMACYCOUNTER_AMOUNT_INVALID" }
    val saved =
      billRepository.save(
        PharmacyCounterBillLink(
          hospitalId = hospitalId,
          queueId = queueId,
          patientId = req.patientId,
          amountInr = amount,
          invoiceRef =
            req.invoiceRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
        ),
      )
    return PharmacyCounterBillDto.from(saved)
  }

  @Transactional
  fun updateBillStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyCounterStatusRequest,
  ): PharmacyCounterBillDto {
    val status = requireStatus(req.status, BILL_STATUSES, "PHARMACYCOUNTER_BILL_STATUS_INVALID")
    val bill = billRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PHARMACYCOUNTER_BILL_NOT_FOUND")
    val wasBilled = bill.status == "BILLED"
    req.invoiceRef?.let { bill.invoiceRef = it.trim().take(120).ifEmpty { null } }
    bill.status = status
    if (status == "BILLED") {
      bill.billedAt = req.billedAt ?: bill.billedAt ?: Instant.now()
      if (bill.invoiceRef == null) bill.invoiceRef = "PC-INV-${bill.id.toString().take(8).uppercase()}"
    }
    val saved = billRepository.save(bill)
    if (status == "BILLED" && !wasBilled) publishBillCreated(saved)
    return PharmacyCounterBillDto.from(saved)
  }

  private fun publishBillCreated(bill: PharmacyCounterBillLink) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "pharmacycounter.bill_created",
        occurredAt = Instant.now(),
        source = "pharmacycounter",
        entityType = "counter_bill_link",
        entityId = bill.id,
        hospitalId = bill.hospitalId,
        payload =
          mapOf(
            "billId" to bill.id,
            "queueId" to bill.queueId,
            "patientId" to bill.patientId,
            "amountInr" to bill.amountInr,
            "invoiceRef" to bill.invoiceRef,
            "status" to bill.status,
            "location" to "PHARMACY_COUNTER",
          ),
      ),
    )
  }

  // --- Ward indents --------------------------------------------------------
  @Transactional(readOnly = true)
  fun wardIndents(
    hospitalId: UUID,
    status: String?,
    ward: String?,
  ): List<PharmacyCounterWardIndentDto> {
    val st = normalize(status)
    if (st != null) require(st in WARD_INDENT_STATUSES) { "PHARMACYCOUNTER_WARD_INDENT_STATUS_INVALID" }
    val wardFilter = ward?.trim()?.ifEmpty { null }
    return wardIndentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { wardFilter == null || it.ward.equals(wardFilter, ignoreCase = true) }
      .map { PharmacyCounterWardIndentDto.from(it) }
  }

  @Transactional
  fun createWardIndent(
    hospitalId: UUID,
    req: PharmacyCounterWardIndentRequest,
  ): PharmacyCounterWardIndentDto {
    val ward = req.ward?.trim().orEmpty()
    require(ward.isNotEmpty() && ward.length <= 120) { "PHARMACYCOUNTER_WARD_INVALID" }
    val itemName = req.itemName?.trim().orEmpty()
    require(itemName.isNotEmpty() && itemName.length <= 200) { "PHARMACYCOUNTER_ITEM_NAME_INVALID" }
    val quantity = req.quantity ?: throw IllegalArgumentException("PHARMACYCOUNTER_QUANTITY_REQUIRED")
    require(quantity > BigDecimal.ZERO) { "PHARMACYCOUNTER_QUANTITY_INVALID" }
    val saved =
      wardIndentRepository.save(
        PharmacyCounterWardIndent(
          hospitalId = hospitalId,
          ward = ward,
          itemName = itemName,
          quantity = quantity,
        ),
      )
    return PharmacyCounterWardIndentDto.from(saved)
  }

  @Transactional
  fun updateWardIndentStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyCounterStatusRequest,
  ): PharmacyCounterWardIndentDto {
    val status = requireStatus(req.status, WARD_INDENT_STATUSES, "PHARMACYCOUNTER_WARD_INDENT_STATUS_INVALID")
    val indent = wardIndentRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PHARMACYCOUNTER_WARD_INDENT_NOT_FOUND")
    indent.status = status
    if (status == "FULFILLED") indent.fulfilledAt = req.fulfilledAt ?: indent.fulfilledAt ?: Instant.now()
    return PharmacyCounterWardIndentDto.from(wardIndentRepository.save(indent))
  }

  // --- NDPS ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun ndps(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<PharmacyCounterNdpsDto> {
    val st = normalize(status)
    if (st != null) require(st in NDPS_STATUSES) { "PHARMACYCOUNTER_NDPS_STATUS_INVALID" }
    return ndpsRepository
      .findByHospitalIdOrderByDispensedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { patientId == null || it.patientId == patientId }
      .map { PharmacyCounterNdpsDto.from(it) }
  }

  @Transactional
  fun createNdps(
    hospitalId: UUID,
    req: PharmacyCounterNdpsRequest,
  ): PharmacyCounterNdpsDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val drugName = req.drugName?.trim().orEmpty()
    require(drugName.isNotEmpty() && drugName.length <= 200) { "PHARMACYCOUNTER_DRUG_NAME_INVALID" }
    val quantity = req.quantity ?: throw IllegalArgumentException("PHARMACYCOUNTER_QUANTITY_REQUIRED")
    require(quantity > BigDecimal.ZERO) { "PHARMACYCOUNTER_QUANTITY_INVALID" }
    val saved =
      ndpsRepository.save(
        PharmacyCounterNdpsLog(
          hospitalId = hospitalId,
          patientId = req.patientId,
          drugName = drugName,
          quantity = quantity,
          witnessName =
            req.witnessName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          dispensedAt = req.dispensedAt ?: Instant.now(),
        ),
      )
    publishNdpsRecorded(saved)
    return PharmacyCounterNdpsDto.from(saved)
  }

  @Transactional
  fun updateNdpsStatus(
    id: UUID,
    hospitalId: UUID,
    req: PharmacyCounterStatusRequest,
  ): PharmacyCounterNdpsDto {
    val status = requireStatus(req.status, NDPS_STATUSES, "PHARMACYCOUNTER_NDPS_STATUS_INVALID")
    val log = ndpsRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PHARMACYCOUNTER_NDPS_NOT_FOUND")
    log.status = status
    req.witnessName?.let { log.witnessName = it.trim().take(160).ifEmpty { null } }
    req.dispensedAt?.let { log.dispensedAt = it }
    return PharmacyCounterNdpsDto.from(ndpsRepository.save(log))
  }

  private fun publishNdpsRecorded(log: PharmacyCounterNdpsLog) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "pharmacycounter.ndps_recorded",
        occurredAt = Instant.now(),
        source = "pharmacycounter",
        entityType = "ndps_dispense_log",
        entityId = log.id,
        hospitalId = log.hospitalId,
        payload =
          mapOf(
            "ndpsLogId" to log.id,
            "patientId" to log.patientId,
            "drugName" to log.drugName,
            "quantity" to log.quantity,
            "witnessName" to log.witnessName,
            "status" to log.status,
            "location" to "PHARMACY_COUNTER",
          ),
      ),
    )
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val queue = queueRepository.findByHospitalIdOrderByQueuedAtDesc(hospitalId)
    val items = itemRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val fefo = fefoRepository.findByHospitalIdOrderByExpiryDateAsc(hospitalId)
    val substitutions = substitutionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val labels = labelRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val bills = billRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val wardIndents = wardIndentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val ndps = ndpsRepository.findByHospitalIdOrderByDispensedAtDesc(hospitalId)
    return mapOf(
      "waitingQueue" to queue.count { it.status == "WAITING" || it.status == "CALLED" || it.status == "DISPENSING" },
      "calledQueue" to queue.count { it.status == "CALLED" },
      "pendingItems" to items.count { it.status == "PENDING" },
      "dispensedItems" to items.count { it.status == "DISPENSED" },
      "allocatedFefo" to fefo.count { it.status == "ALLOCATED" },
      "suggestedSubstitutions" to substitutions.count { it.status == "SUGGESTED" },
      "queuedLabels" to labels.count { it.status == "QUEUED" },
      "pendingBills" to bills.count { it.status == "PENDING" },
      "requestedWardIndents" to wardIndents.count { it.status == "REQUESTED" },
      "recordedNdps" to ndps.count { it.status == "RECORDED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun requireStatus(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String {
    val status = normalize(value)
    require(status != null && status in allowed) { code }
    return status!!
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("PHARMACYCOUNTER_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "PHARMACYCOUNTER_PATIENT_NOT_FOUND" }
  }
}
