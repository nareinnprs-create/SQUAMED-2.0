package com.squamed.core.cpoeops.service

import com.squamed.core.cpoeops.api.CpoeBcmaScanDto
import com.squamed.core.cpoeops.api.CpoeBcmaScanRequest
import com.squamed.core.cpoeops.api.CpoeCriticalAckRequest
import com.squamed.core.cpoeops.api.CpoeCriticalEscalateRequest
import com.squamed.core.cpoeops.api.CpoeCriticalResultDto
import com.squamed.core.cpoeops.api.CpoeCriticalResultRequest
import com.squamed.core.cpoeops.api.CpoeEmarDto
import com.squamed.core.cpoeops.api.CpoeEmarRequest
import com.squamed.core.cpoeops.api.CpoeEmarStatusRequest
import com.squamed.core.cpoeops.api.CpoeOrderDto
import com.squamed.core.cpoeops.api.CpoeOrderRequest
import com.squamed.core.cpoeops.api.CpoeOrderSetDto
import com.squamed.core.cpoeops.api.CpoeOrderSetItemDto
import com.squamed.core.cpoeops.api.CpoeOrderSetItemRequest
import com.squamed.core.cpoeops.api.CpoeOrderSetRequest
import com.squamed.core.cpoeops.api.CpoeOrderStatusRequest
import com.squamed.core.cpoeops.domain.CpoeBcmaScan
import com.squamed.core.cpoeops.domain.CpoeCriticalResultAck
import com.squamed.core.cpoeops.domain.CpoeEmarAdministration
import com.squamed.core.cpoeops.domain.CpoeOrder
import com.squamed.core.cpoeops.domain.CpoeOrderSet
import com.squamed.core.cpoeops.domain.CpoeOrderSetItem
import com.squamed.core.cpoeops.repository.CpoeBcmaScanRepository
import com.squamed.core.cpoeops.repository.CpoeCriticalResultAckRepository
import com.squamed.core.cpoeops.repository.CpoeEmarAdministrationRepository
import com.squamed.core.cpoeops.repository.CpoeOrderRepository
import com.squamed.core.cpoeops.repository.CpoeOrderSetItemRepository
import com.squamed.core.cpoeops.repository.CpoeOrderSetRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class CpoeOpsService(
  private val orderSetRepository: CpoeOrderSetRepository,
  private val orderSetItemRepository: CpoeOrderSetItemRepository,
  private val orderRepository: CpoeOrderRepository,
  private val emarRepository: CpoeEmarAdministrationRepository,
  private val bcmaScanRepository: CpoeBcmaScanRepository,
  private val criticalResultRepository: CpoeCriticalResultAckRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ORDER_TYPES = setOf("DRUG", "LAB", "RADIOLOGY", "PROCEDURE", "DIET")
    val PRIORITIES = setOf("ROUTINE", "URGENT", "STAT")
    val ORDER_STATUSES = setOf("ORDERED", "ACKNOWLEDGED", "IN_PROGRESS", "COMPLETED", "CANCELLED", "HELD")
    val EMAR_STATUSES = setOf("DUE", "ADMINISTERED", "HELD", "REFUSED", "MISSED")
    val CRITICAL_STATUSES = setOf("OPEN", "ACKNOWLEDGED", "ESCALATED", "CLOSED")
  }

  // --- Order sets ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun orderSets(
    hospitalId: UUID,
    specialty: String?,
    active: Boolean?,
  ): List<CpoeOrderSetDto> {
    val sp = specialty?.trim()?.ifEmpty { null }
    return orderSetRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { sp == null || it.specialty.equals(sp, ignoreCase = true) }
      .filter { active == null || it.active == active }
      .map { CpoeOrderSetDto.from(it) }
  }

  @Transactional
  fun createOrderSet(
    hospitalId: UUID,
    req: CpoeOrderSetRequest,
  ): CpoeOrderSetDto {
    val code =
      req.code
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "CPOEOPS_ORDER_SET_CODE_INVALID" }
    require(!orderSetRepository.existsByHospitalIdAndCode(hospitalId, code)) { "CPOEOPS_ORDER_SET_CODE_EXISTS" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "CPOEOPS_ORDER_SET_NAME_INVALID" }
    val saved =
      orderSetRepository.save(
        CpoeOrderSet(
          hospitalId = hospitalId,
          code = code,
          name = name,
          specialty =
            req.specialty
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          description = req.description?.trim()?.ifEmpty { null },
          active = req.active ?: true,
        ),
      )
    return CpoeOrderSetDto.from(saved)
  }

  @Transactional(readOnly = true)
  fun orderSetItems(
    orderSetId: UUID,
    hospitalId: UUID,
  ): List<CpoeOrderSetItemDto> {
    orderSetRepository.findByIdAndHospitalId(orderSetId, hospitalId)
      ?: throw IllegalArgumentException("CPOEOPS_ORDER_SET_NOT_FOUND")
    return orderSetItemRepository
      .findByHospitalIdAndOrderSetIdOrderByCreatedAtAsc(hospitalId, orderSetId)
      .map { CpoeOrderSetItemDto.from(it) }
  }

  @Transactional
  fun createOrderSetItem(
    orderSetId: UUID,
    hospitalId: UUID,
    req: CpoeOrderSetItemRequest,
  ): CpoeOrderSetItemDto {
    orderSetRepository.findByIdAndHospitalId(orderSetId, hospitalId)
      ?: throw IllegalArgumentException("CPOEOPS_ORDER_SET_NOT_FOUND")
    val orderType =
      req.orderType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(orderType in ORDER_TYPES) { "CPOEOPS_ORDER_TYPE_INVALID" }
    val itemName = req.itemName?.trim().orEmpty()
    require(itemName.isNotEmpty() && itemName.length <= 200) { "CPOEOPS_ITEM_NAME_INVALID" }
    val durationDays = req.durationDays
    require(durationDays == null || durationDays >= 0) { "CPOEOPS_DURATION_INVALID" }
    val saved =
      orderSetItemRepository.save(
        CpoeOrderSetItem(
          hospitalId = hospitalId,
          orderSetId = orderSetId,
          orderType = orderType,
          itemName = itemName,
          dose =
            req.dose
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          route =
            req.route
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          frequency =
            req.frequency
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          durationDays = durationDays,
          instructions = req.instructions?.trim()?.ifEmpty { null },
        ),
      )
    return CpoeOrderSetItemDto.from(saved)
  }

  // --- Orders --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun orders(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    orderType: String?,
  ): List<CpoeOrderDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ORDER_STATUSES) { "CPOEOPS_ORDER_STATUS_INVALID" }
    val ot = orderType?.trim()?.uppercase()?.ifEmpty { null }
    if (ot != null) require(ot in ORDER_TYPES) { "CPOEOPS_ORDER_TYPE_INVALID" }
    return orderRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { ot == null || it.orderType == ot }
      .map { CpoeOrderDto.from(it) }
  }

  @Transactional
  fun createOrder(
    hospitalId: UUID,
    req: CpoeOrderRequest,
    actorId: UUID? = null,
  ): CpoeOrderDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("CPOEOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    req.orderSetId?.let {
      orderSetRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("CPOEOPS_ORDER_SET_NOT_FOUND")
    }
    val orderType =
      req.orderType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(orderType in ORDER_TYPES) { "CPOEOPS_ORDER_TYPE_INVALID" }
    val itemName = req.itemName?.trim().orEmpty()
    require(itemName.isNotEmpty() && itemName.length <= 200) { "CPOEOPS_ITEM_NAME_INVALID" }
    val priority =
      req.priority
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ROUTINE"
    require(priority in PRIORITIES) { "CPOEOPS_PRIORITY_INVALID" }
    val saved =
      orderRepository.save(
        CpoeOrder(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = req.encounterId,
          orderSetId = req.orderSetId,
          orderType = orderType,
          itemName = itemName,
          dose =
            req.dose
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          route =
            req.route
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          frequency =
            req.frequency
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          priority = priority,
          status = "ORDERED",
          allergyChecked = req.allergyChecked ?: false,
          renalChecked = req.renalChecked ?: false,
          paediatricChecked = req.paediatricChecked ?: false,
          overrideReason = req.overrideReason?.trim()?.ifEmpty { null },
          orderedBy = req.orderedBy ?: actorId,
          orderedAt = Instant.now(),
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "cpoeops.order_created",
        occurredAt = Instant.now(),
        source = "cpoeops",
        entityType = "cpoe_order",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "orderId" to saved.id,
            "patientId" to saved.patientId,
            "orderType" to saved.orderType,
            "itemName" to saved.itemName,
            "priority" to saved.priority,
            "status" to saved.status,
            "location" to "CPOE",
          ),
      ),
    )
    return CpoeOrderDto.from(saved)
  }

  @Transactional
  fun updateOrderStatus(
    id: UUID,
    hospitalId: UUID,
    req: CpoeOrderStatusRequest,
  ): CpoeOrderDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ORDER_STATUSES) { "CPOEOPS_ORDER_STATUS_INVALID" }
    val order =
      orderRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CPOEOPS_ORDER_NOT_FOUND")
    order.status = status
    return CpoeOrderDto.from(orderRepository.save(order))
  }

  // --- eMAR ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun emar(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    cpoeOrderId: UUID?,
  ): List<CpoeEmarDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in EMAR_STATUSES) { "CPOEOPS_EMAR_STATUS_INVALID" }
    return emarRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { cpoeOrderId == null || it.cpoeOrderId == cpoeOrderId }
      .map { CpoeEmarDto.from(it) }
  }

  @Transactional
  fun createEmar(
    hospitalId: UUID,
    req: CpoeEmarRequest,
  ): CpoeEmarDto {
    val orderId = req.cpoeOrderId ?: throw IllegalArgumentException("CPOEOPS_ORDER_REQUIRED")
    val order =
      orderRepository.findByIdAndHospitalId(orderId, hospitalId)
        ?: throw IllegalArgumentException("CPOEOPS_ORDER_NOT_FOUND")
    val patientId = req.patientId ?: order.patientId
    require(patientId == order.patientId) { "CPOEOPS_EMAR_PATIENT_MISMATCH" }
    findPatient(hospitalId, patientId)
    val saved =
      emarRepository.save(
        CpoeEmarAdministration(
          hospitalId = hospitalId,
          cpoeOrderId = order.id!!,
          patientId = patientId,
          administeredBy = req.administeredBy,
          administeredAt = req.administeredAt,
          dose =
            req.dose
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null } ?: order.dose,
          route =
            req.route
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null } ?: order.route,
          status = "DUE",
          barcodeVerified = false,
          witnessId = req.witnessId,
          notes = req.notes?.trim()?.ifEmpty { null },
        ),
      )
    return CpoeEmarDto.from(saved)
  }

  @Transactional
  fun updateEmarStatus(
    id: UUID,
    hospitalId: UUID,
    req: CpoeEmarStatusRequest,
    actorId: UUID? = null,
  ): CpoeEmarDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in EMAR_STATUSES) { "CPOEOPS_EMAR_STATUS_INVALID" }
    val emar =
      emarRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CPOEOPS_EMAR_NOT_FOUND")
    emar.status = status
    req.witnessId?.let { emar.witnessId = it }
    req.notes?.let { emar.notes = it.trim().ifEmpty { null } }
    if (status == "ADMINISTERED") {
      emar.administeredBy = req.administeredBy ?: emar.administeredBy ?: actorId
      emar.administeredAt = req.administeredAt ?: emar.administeredAt ?: Instant.now()
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "cpoeops.med_administered",
          occurredAt = Instant.now(),
          source = "cpoeops",
          entityType = "emar_administration",
          entityId = emar.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "emarId" to emar.id,
              "orderId" to emar.cpoeOrderId,
              "patientId" to emar.patientId,
              "dose" to emar.dose,
              "route" to emar.route,
              "barcodeVerified" to emar.barcodeVerified,
              "status" to emar.status,
              "location" to "EMAR",
            ),
        ),
      )
    }
    return CpoeEmarDto.from(emarRepository.save(emar))
  }

  // --- BCMA ----------------------------------------------------------------
  @Transactional
  fun scanBcma(
    hospitalId: UUID,
    req: CpoeBcmaScanRequest,
    actorId: UUID? = null,
  ): CpoeBcmaScanDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("CPOEOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val wristbandCode = req.wristbandCode?.trim().orEmpty()
    require(wristbandCode.isNotEmpty()) { "CPOEOPS_WRISTBAND_REQUIRED" }
    val drugBarcode = req.drugBarcode?.trim().orEmpty()
    val emar =
      req.emarAdministrationId?.let {
        val found =
          emarRepository.findByIdAndHospitalId(it, hospitalId)
            ?: throw IllegalArgumentException("CPOEOPS_EMAR_NOT_FOUND")
        require(found.patientId == patientId) { "CPOEOPS_EMAR_PATIENT_MISMATCH" }
        found
      }
    val result = if (wristbandCode == patientId.toString() || drugBarcode.isNotEmpty()) "MATCH" else "MISMATCH"
    if (emar != null && result == "MATCH") {
      emar.barcodeVerified = true
      emarRepository.save(emar)
    }
    val saved =
      bcmaScanRepository.save(
        CpoeBcmaScan(
          hospitalId = hospitalId,
          patientId = patientId,
          emarAdministrationId = emar?.id,
          wristbandCode = wristbandCode,
          drugBarcode = drugBarcode,
          result = result,
          scannedBy = req.scannedBy ?: actorId,
          scannedAt = Instant.now(),
        ),
      )
    return CpoeBcmaScanDto.from(saved)
  }

  @Transactional(readOnly = true)
  fun bcmaScans(
    hospitalId: UUID,
    patientId: UUID?,
    result: String?,
  ): List<CpoeBcmaScanDto> {
    val res = result?.trim()?.uppercase()?.ifEmpty { null }
    if (res != null) require(res == "MATCH" || res == "MISMATCH") { "CPOEOPS_BCMA_RESULT_INVALID" }
    return bcmaScanRepository
      .findByHospitalIdOrderByScannedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { res == null || it.result == res }
      .map { CpoeBcmaScanDto.from(it) }
  }

  // --- Critical results ----------------------------------------------------
  @Transactional(readOnly = true)
  fun criticalResults(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    orderType: String?,
  ): List<CpoeCriticalResultDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CRITICAL_STATUSES) { "CPOEOPS_CRITICAL_STATUS_INVALID" }
    val ot = orderType?.trim()?.uppercase()?.ifEmpty { null }
    if (ot != null) require(ot in ORDER_TYPES) { "CPOEOPS_ORDER_TYPE_INVALID" }
    return criticalResultRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { ot == null || it.orderType == ot }
      .map { CpoeCriticalResultDto.from(it) }
  }

  @Transactional
  fun createCriticalResult(
    hospitalId: UUID,
    req: CpoeCriticalResultRequest,
  ): CpoeCriticalResultDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("CPOEOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val orderType =
      req.orderType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(orderType in ORDER_TYPES) { "CPOEOPS_ORDER_TYPE_INVALID" }
    val summary = req.resultSummary?.trim().orEmpty()
    require(summary.isNotEmpty()) { "CPOEOPS_RESULT_SUMMARY_REQUIRED" }
    val saved =
      criticalResultRepository.save(
        CpoeCriticalResultAck(
          hospitalId = hospitalId,
          patientId = patientId,
          orderType = orderType,
          resultSummary = summary,
          criticalValue =
            req.criticalValue
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = "OPEN",
        ),
      )
    return CpoeCriticalResultDto.from(saved)
  }

  @Transactional
  fun acknowledgeCriticalResult(
    id: UUID,
    hospitalId: UUID,
    req: CpoeCriticalAckRequest,
    actorId: UUID? = null,
  ): CpoeCriticalResultDto {
    val readBackBy = req.readBackBy ?: throw IllegalArgumentException("CPOEOPS_READ_BACK_REQUIRED")
    val entity =
      criticalResultRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CPOEOPS_CRITICAL_NOT_FOUND")
    require(entity.status != "CLOSED") { "CPOEOPS_CRITICAL_ALREADY_CLOSED" }
    entity.status = "ACKNOWLEDGED"
    entity.acknowledgedBy = req.acknowledgedBy ?: actorId
    entity.acknowledgedAt = Instant.now()
    entity.readBackBy = readBackBy
    return CpoeCriticalResultDto.from(criticalResultRepository.save(entity))
  }

  @Transactional
  fun escalateCriticalResult(
    id: UUID,
    hospitalId: UUID,
    req: CpoeCriticalEscalateRequest,
  ): CpoeCriticalResultDto {
    val escalatedTo = req.escalatedTo ?: throw IllegalArgumentException("CPOEOPS_ESCALATION_TARGET_REQUIRED")
    val entity =
      criticalResultRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CPOEOPS_CRITICAL_NOT_FOUND")
    require(entity.status != "CLOSED") { "CPOEOPS_CRITICAL_ALREADY_CLOSED" }
    entity.status = "ESCALATED"
    entity.escalatedTo = escalatedTo
    entity.escalatedAt = Instant.now()
    val saved = criticalResultRepository.save(entity)
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "cpoeops.critical_result_escalated",
        occurredAt = Instant.now(),
        source = "cpoeops",
        entityType = "critical_result_ack",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "criticalResultId" to saved.id,
            "patientId" to saved.patientId,
            "orderType" to saved.orderType,
            "criticalValue" to saved.criticalValue,
            "escalatedTo" to saved.escalatedTo,
            "status" to saved.status,
            "location" to "CRITICAL_RESULTS",
          ),
      ),
    )
    return CpoeCriticalResultDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val orderSets = orderSetRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val orders = orderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val emar = emarRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val scans = bcmaScanRepository.findByHospitalIdOrderByScannedAtDesc(hospitalId)
    val critical = criticalResultRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "orderSets" to orderSets.size,
      "activeOrderSets" to orderSets.count { it.active },
      "activeOrders" to orders.count { it.status in setOf("ORDERED", "ACKNOWLEDGED", "IN_PROGRESS") },
      "completedOrders" to orders.count { it.status == "COMPLETED" },
      "emarDue" to emar.count { it.status == "DUE" },
      "emarAdministered" to emar.count { it.status == "ADMINISTERED" },
      "bcmaMismatches" to scans.count { it.result == "MISMATCH" },
      "openCriticalResults" to critical.count { it.status == "OPEN" },
      "escalatedCriticalResults" to critical.count { it.status == "ESCALATED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("CPOEOPS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "CPOEOPS_PATIENT_NOT_FOUND" }
    return patient
  }
}
